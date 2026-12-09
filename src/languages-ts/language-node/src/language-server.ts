import { isDeepStrictEqual } from 'node:util';

import {
    createEvoalLspServices,
    type DefinitionSource,
    type EvoalLspServices,
    type EvoalLspSharedServices
} from '@evoal/language';
import {
    Cancellation,
    DefaultConfigurationProvider,
    DefaultWorkspaceManager,
    URI,
    type ConfigurationInitializedParams
} from 'langium';
import { DefaultLanguageServer, startLanguageServer } from 'langium/lsp';
import {
    createConnection,
    DidChangeWatchedFilesNotification,
    ProposedFeatures,
    type ClientCapabilities,
    type Connection,
    type DidChangeConfigurationParams,
    type DidChangeWatchedFilesParams,
    type Disposable,
    type InitializedParams,
    type InitializeParams,
    type InitializeResult,
    type WorkspaceFolder
} from 'vscode-languageserver/node';

import {
    createWorkspaceDefinitionSource,
    isJarOf,
    type SearchPathSettings,
    type WorkspaceFolderSettings
} from './definition-sources.js';
import { EvoalFileSystemProvider } from './file-system.js';
import { VERSION } from './generated/version.js';
import { SETTINGS, searchPathSettingsOf } from './settings.js';

/** The jars of an installation, relative to it: `modules/*.jar` and `plugins/<plugin>/*.jar`. */
const JAR_PATTERN = '{modules/*.jar,plugins/*/*.jar}';

/** What the server does if the client does not give the settings during a reload, for the client's log. */
const KEPT_SETTINGS = 'The current settings are kept.';

/** The section of the settings that the client sends when one of the {@link SETTINGS} changes. */
const SECTION = 'evoal';

/** The name of the language server, as it reports itself to the client. */
export const SERVER_NAME = 'EvoAl language server';

/**
 * How long the server waits for the client's answer to a request for the settings, in milliseconds.
 *   Without an answer, it goes on as if the client rejected the request.
 */
export const SETTINGS_TIMEOUT = 10_000;

/**
 * The settings of the search path of the workspace, from which the definition source is built.
 */
interface WorkspaceSettings {
    /** The settings of each workspace folder. */
    readonly folders: WorkspaceFolderSettings[];
    /** The settings of documents outside every workspace folder. */
    readonly outside: SearchPathSettings;
    /** The messages about values that count as not set, e.g. a relative `evoal.home`. */
    readonly problems: string[];
}

/**
 * Langium's configuration provider, which also registers the section `evoal`, so that the client
 *   reports a change of the {@link SETTINGS}. A change without settings, which the client sends
 *   when the server has to ask for them, counts as a change of the section `evoal` as well.
 */
export class EvoalConfigurationProvider extends DefaultConfigurationProvider {
    /**
     * Registers the sections of the languages and the section `evoal` with the client.
     */
    override async initialized(params: ConfigurationInitializedParams): Promise<void> {
        const register = params.register;
        const withSection: ConfigurationInitializedParams = {
            ...params,
            register: register === undefined ? undefined : options => {
                const sections = [options.section ?? []].flat();
                register({ ...options, section: [...sections, SECTION] });
            }
        };

        await super.initialized(withSection);
    }

    /**
     * Stores the changed settings and reports the change of each section, as Langium does. A change
     *   without settings is reported as a change of the section `evoal`.
     */
    override updateConfiguration(change: DidChangeConfigurationParams): void {
        if(typeof change.settings !== 'object' || change.settings === null) {
            this.onConfigurationSectionUpdateEmitter.fire({ section: SECTION, configuration: undefined });

            return;
        }

        super.updateConfiguration(change);
    }
}

/**
 * Langium's language server, which reports its version to the client: in its answer to
 *   `initialize` and in a message to its log. The version is EvoAl's version that CI builds, or
 *   the version of the package in a local build (see `scripts/write-version.ts`).
 */
export class EvoalLanguageServer extends DefaultLanguageServer {
    /**
     * @returns Langium's answer, with the name and version of the server.
     */
    protected override buildInitializeResult(params: InitializeParams): InitializeResult {
        return { ...super.buildInitializeResult(params), serverInfo: { name: SERVER_NAME, version: VERSION } };
    }

    /**
     * Writes the version of the server to the client's log and initialises the services.
     */
    override initialized(params: InitializedParams): void {
        this.services.lsp.Connection?.console.info(`${SERVER_NAME} ${VERSION}`);
        super.initialized(params);
    }
}

/**
 * Langium's workspace manager, which reads the settings of the search path for each workspace
 *   folder and builds the definition source from them, before the files of the workspace are read.
 *   It builds the definition source again when these settings change or when jars are added,
 *   replaced or deleted in an installation, so that the list of the jars and their tables of
 *   contents are read again. The documents of other files are built again then. A change of the
 *   section `evoal` that leaves these settings as they are, e.g. of another setting or the one
 *   that the client sends when the server registers the section, changes nothing.
 *
 * The client reports a change of a jar if the installation is in a workspace folder, or if it can
 *   watch files outside the workspace (relative patterns), for which the server registers.
 */
export class EvoalWorkspaceManager extends DefaultWorkspaceManager {
    private capabilities: ClientCapabilities = {};
    /** The installations of the current settings, whose jars count. */
    private homes: readonly string[] = [];
    /** The registration of the watcher of the jars of {@link watchedHomes}. */
    private jarWatcher: Promise<Disposable> | undefined;
    private readonly services: EvoalLspSharedServices;
    /** The settings from which the current definition source was built. */
    private settings: WorkspaceSettings | undefined;
    /** How long the server waits for the client's answer to a request for the settings, in milliseconds. */
    private readonly settingsTimeout: number;
    /**
     * The installations whose jars the client watches, or for which the registration is pending.
     *   None again if the registration fails, so that the next definition source tries it again.
     */
    private watchedHomes: readonly string[] = [];

    /**
     * @param settingsTimeout How long the server waits for the client's answer to a request for the
     *   settings, in milliseconds.
     */
    constructor(services: EvoalLspSharedServices, settingsTimeout = SETTINGS_TIMEOUT) {
        super(services);
        this.services = services;
        this.settingsTimeout = settingsTimeout;
    }

    /**
     * Builds the definition source again if the settings of the search path changed.
     */
    private configurationChanged(): void {
        this.reload('The settings of the search path changed.', true);
    }

    /**
     * @returns The definition source of the settings. Reports the problems of the settings to the
     *   client and registers the watcher of the jars of the installations if they changed.
     */
    private definitionSourceOf(settings: WorkspaceSettings): DefinitionSource {
        this.settings = settings;
        settings.problems.forEach(problem => this.services.lsp.Connection?.console.warn(problem));
        const searchPaths = [...settings.folders.map(entry => entry.settings), settings.outside];
        const homes = searchPaths.map(entry => entry.home)
                                 .filter(home => home !== undefined);
        this.watchJars([...new Set(homes)].toSorted());

        return createWorkspaceDefinitionSource(settings.folders, settings.outside);
    }

    /**
     * @param whenUnread What the server does if the client does not answer, for the client's log.
     * @returns The settings of the workspace folders and of documents outside every workspace
     *   folder, the defaults if the client cannot give them, i.e. lacks the capability, and
     *   `undefined` if it rejects the request or does not answer it within the timeout.
     */
    private async fetchSettings(folders: readonly WorkspaceFolder[],
                                whenUnread: string): Promise<WorkspaceSettings | undefined> {
        const paths = filePathsOf(folders);
        const scopes = [...paths.map(path => URI.file(path).toString()), undefined];
        const items = scopes.flatMap(scopeUri => SETTINGS.map(section => ({ scopeUri, section })));
        const values = await this.fetchValues(items, whenUnread);

        return values === undefined ? undefined : settingsOf(paths, values);
    }

    /**
     * Asks the client for the values of the settings. A rejected request or one without an answer
     *   within the timeout is reported as a warning in the client's log.
     *
     * @param whenUnread What the server does if the client does not answer, for the client's log.
     * @returns The values of the settings, none if the client cannot give them, and `undefined` if
     *   it rejects the request or does not answer it within the timeout.
     */
    private async fetchValues(items: { scopeUri?: string, section: string }[],
                              whenUnread: string): Promise<unknown[] | undefined> {
        const connection = this.services.lsp.Connection;
        if(connection === undefined || !this.capabilities.workspace?.configuration) {
            return [];
        }

        let timer: NodeJS.Timeout | undefined;
        const timeout = new Promise<never>((_, reject) => {
            const failure = () => new Error(`The client did not answer within ${this.settingsTimeout} ms.`);
            timer = setTimeout(() => reject(failure()), this.settingsTimeout);
        });
        try {
            const request = connection.workspace.getConfiguration(items);
            const values: unknown = await Promise.race([request, timeout]);

            return Array.isArray(values) ? values : [];
        } catch(error) {
            const settings = SETTINGS.join(', ');
            connection.console.warn(`The settings ${settings} cannot be read: ${String(error)} ${whenUnread}`);

            return undefined;
        } finally {
            clearTimeout(timer);
        }
    }

    /**
     * @returns Whether the current settings of the client differ from those of the current
     *   definition source. Settings that the client does not give count as unchanged.
     */
    private async hasNewSettings(): Promise<boolean> {
        const settings = await this.fetchSettings(this.folders ?? [], KEPT_SETTINGS);

        return settings !== undefined && !isDeepStrictEqual(settings, this.settings);
    }

    /**
     * Remembers the capabilities of the client and listens to changes of the settings and of the
     *   files.
     */
    override initialize(params: InitializeParams): void {
        super.initialize(params);
        this.capabilities = params.capabilities;
        this.services.workspace.ConfigurationProvider.onConfigurationSectionUpdate(update => {
            if(update.section === SECTION) {
                this.configurationChanged();
            }
        });
        this.services.lsp.DocumentUpdateHandler.onWatchedFilesChange(change => this.watchedFilesChanged(change));
    }

    /**
     * Reads the settings and builds the definition source from them, then reads and builds the
     *   files of the workspace as Langium does. If the client rejects the request for the settings
     *   or does not answer it within the timeout, the defaults are used.
     */
    override async initializeWorkspace(folders: WorkspaceFolder[],
                                       cancelToken = Cancellation.CancellationToken.None): Promise<void> {
        const fetched = await this.fetchSettings(folders, 'The defaults are used.');
        const defaults = settingsOf(filePathsOf(folders), []);
        const settings = fetched ?? defaults;
        const source = this.definitionSourceOf(settings);
        this.services.imports.ImportedModules.replaceSource(source);
        await super.initializeWorkspace(folders, cancelToken);
    }

    /**
     * @returns Whether the file is a jar of one of the {@link homes}.
     */
    private isJarOfInstallation(uri: URI): boolean {
        return uri.scheme === 'file' && this.homes.some(home => isJarOf(home, uri.fsPath));
    }

    /**
     * Builds the definition source again from the current settings of the client, once the workspace
     *   is read, and builds the documents again whose imports name other files then. If only a change
     *   of the settings counts, they are compared first, and the write lock is taken only if they
     *   differ from those of the current definition source, since it cancels the build of the
     *   previous write action. If the client rejects the request for the settings or does not answer
     *   it within the timeout, the current settings are kept.
     *
     * @param reason Why, for the client's log.
     * @param onlyIfChanged Whether the definition source is built again only if the settings differ
     *   from those of the current definition source.
     */
    private reload(reason: string, onlyIfChanged: boolean): void {
        const connection = this.services.lsp.Connection;
        this.ready.then(async () => {
            const changed = !onlyIfChanged || await this.hasNewSettings();
            if(changed) {
                await this.mutex.write(token => this.replaceDefinitionSource(reason, onlyIfChanged, token));
            }
        }).catch(error => connection?.console.error(`The search path cannot be read again: ${String(error)}`));
    }

    /**
     * Builds the definition source again from the current settings of the client, inside a write
     *   action, and builds the documents again whose imports name other files then. The settings are
     *   fetched and compared again, so that the settings fetched last win: a change that is reverted
     *   before the write action runs leaves the definition source as it is. The documents are built
     *   then anyway, since taking the write lock cancelled the build of the previous write action. If
     *   the client rejects the request or does not answer it within the timeout, the current settings
     *   are kept.
     *
     * @param reason Why, for the client's log.
     * @param onlyIfChanged Whether the definition source is built again only if the settings differ
     *   from those of the current definition source.
     * @param token The cancellation token of the write action.
     */
    private async replaceDefinitionSource(reason: string,
                                          onlyIfChanged: boolean,
                                          token: Cancellation.CancellationToken): Promise<void> {
        const builder = this.services.workspace.DocumentBuilder;
        const fetched = await this.fetchSettings(this.folders ?? [], KEPT_SETTINGS);
        const settings = fetched ?? this.settings;
        if(settings === undefined || (onlyIfChanged && isDeepStrictEqual(settings, this.settings))) {
            await builder.update([], [], token);

            return;
        }

        this.services.lsp.Connection?.console.info(`${reason} The imports are searched again.`);
        const source = this.definitionSourceOf(settings);
        await builder.replaceDefinitionSource(source, token);
    }

    /**
     * Builds the definition source again if a jar of an installation changed.
     */
    private watchedFilesChanged(change: DidChangeWatchedFilesParams): void {
        const changesJars = change.changes.some(fileEvent => this.isJarOfInstallation(URI.parse(fileEvent.uri)));
        if(changesJars) {
            this.reload('A jar of the installation changed.', false);
        }
    }

    /**
     * Registers a watcher of the jars of the installations with the client, if they differ from the
     *   {@link watchedHomes} and the client can watch files outside the workspace. The previous
     *   watcher is removed. A rejected registration is tried again with the next definition source.
     */
    private watchJars(homes: readonly string[]): void {
        this.homes = homes;
        const watched = this.watchedHomes;
        const unchanged = homes.length === watched.length && homes.every((home, index) => home === watched[index]);
        const watchedFiles = this.capabilities.workspace?.didChangeWatchedFiles;
        const connection = this.services.lsp.Connection;
        if(unchanged || connection === undefined || !watchedFiles?.dynamicRegistration
           || !watchedFiles.relativePatternSupport) {
            return;
        }

        const previous = this.jarWatcher;
        previous?.then(registration => registration.dispose()).catch(() => undefined);
        this.watchedHomes = homes;
        this.jarWatcher = undefined;
        if(homes.length === 0) {
            return;
        }

        const watchers = homes.map(home => ({
            globPattern: { baseUri: URI.file(home).toString(), pattern: JAR_PATTERN }
        }));
        const registration = connection.client.register(DidChangeWatchedFilesNotification.type, { watchers });
        this.jarWatcher = registration;
        registration.catch(error => {
            if(this.jarWatcher === registration) {
                this.jarWatcher = undefined;
                this.watchedHomes = [];
            }

            connection.console.error(`The jars cannot be watched: ${String(error)}`);
        });
    }
}

/**
 * Creates the services of the languages for a language server: the settings of the search path
 *   are read from the client, the files of imported modules come from folders and from the jars of
 *   an installation, and documents in jars are read through {@link EvoalFileSystemProvider}.
 *
 * @param connection The connection to the client.
 * @param settingsTimeout How long the server waits for the client's answer to a request for the
 *   settings, in milliseconds.
 */
export function createEvoalLanguageServices(connection: Connection,
                                            settingsTimeout = SETTINGS_TIMEOUT): EvoalLspServices {
    return createEvoalLspServices({ connection, fileSystemProvider: () => new EvoalFileSystemProvider() }, {
        lsp: {
            LanguageServer: services => new EvoalLanguageServer(services)
        },
        workspace: {
            ConfigurationProvider: services => new EvoalConfigurationProvider(services),
            WorkspaceManager: services => new EvoalWorkspaceManager(services, settingsTimeout)
        }
    });
}

/**
 * Starts the language server on the connection that the arguments of the process name, e.g.
 *   `--stdio`.
 */
export function startEvoalLanguageServer(): void {
    const connection = createConnection(ProposedFeatures.all);
    const services = createEvoalLanguageServices(connection);
    startLanguageServer(services.shared);
}

/**
 * @returns The paths of the workspace folders that are folders of the file system.
 */
function filePathsOf(folders: readonly WorkspaceFolder[]): string[] {
    return folders.map(folder => URI.parse(folder.uri))
                  .filter(uri => uri.scheme === 'file')
                  .map(uri => uri.fsPath);
}

/**
 * @param paths The paths of the workspace folders.
 * @param values The values of the {@link SETTINGS} for each workspace folder and then for documents
 *   outside every workspace folder, in this order. A missing value counts as not set.
 * @returns The settings of the workspace folders and of documents outside every workspace folder.
 */
function settingsOf(paths: readonly string[], values: readonly unknown[]): WorkspaceSettings {
    const problems = new Set<string>();
    const settings = [...paths, undefined].map((_, index) => {
        const start = index * SETTINGS.length;

        return searchPathSettingsOf(values.slice(start, start + SETTINGS.length), problem => problems.add(problem));
    });
    const folderSettings = paths.map((folder, index) => ({ folder, settings: settings[index] }));

    return { folders: folderSettings, outside: settings[paths.length], problems: [...problems] };
}
