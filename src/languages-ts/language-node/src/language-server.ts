import { existsSync } from 'node:fs';
import { basename, dirname, join, relative, resolve, sep } from 'node:path';
import { isDeepStrictEqual } from 'node:util';

import {
    createEvoalLspServices,
    EvoalLspLanguageServer,
    type DefinitionSource,
    type EvoalLspServices,
    type EvoalLspSharedServices
} from '@evoal/language';
import {
    Cancellation,
    DefaultConfigurationProvider,
    DefaultWorkspaceManager,
    URI,
    type ConfigurationInitializedParams,
    type FileSystemNode
} from 'langium';
import { startLanguageServer } from 'langium/lsp';
import {
    createConnection,
    DidChangeWatchedFilesNotification,
    FileChangeType,
    ProposedFeatures,
    type ClientCapabilities,
    type Connection,
    type DidChangeConfigurationParams,
    type DidChangeWatchedFilesParams,
    type Disposable,
    type FileEvent,
    type FileSystemWatcher,
    type InitializedParams,
    type InitializeParams,
    type InitializeResult,
    type WorkspaceFolder
} from 'vscode-languageserver/node';

import {
    createWorkspaceDefinitionSourceWith,
    type SearchPathSettings,
    type WorkspaceFolderSettings
} from './definition-sources.js';
import {
    errorCodeOf,
    followsLink,
    isBelow,
    isFolder,
    isSameOrBelow,
    isSymbolicLink,
    isSymbolicLinkNode,
    realPathOf,
    resolvedPathOf
} from './file-entries.js';
import { EvoalFileSystemProvider } from './file-system.js';
import {
    isJarOf,
    isPluginName,
    pluginEntryOf,
    scanInstallation,
    type InstallationRealPaths,
    type InstallationScan
} from './installation.js';
import { VERSION } from './generated/version.js';
import { SETTINGS, searchPathSettingsOf } from './settings.js';

/**
 * The files of an installation that the server watches, relative to it: its jars, the entries of
 *   `plugins/`, and `modules` and `plugins` themselves. Clients do not watch behind symbolic links.
 */
const INSTALLATION_PATTERN = '{modules,modules/*.jar,plugins,plugins/*,plugins/*/*.jar}';

/** What the server does if the client does not give the settings during a reload, for the client's log. */
const KEPT_SETTINGS = 'The current settings are kept.';

/** The section of the settings that the client sends when one of the {@link SETTINGS} changes. */
const SECTION = 'evoal';

/** The name of the language server, as it reports itself to the client. */
export const SERVER_NAME = 'EvoAl language server';

/** Why the definition source is built again if the settings of the search path changed, for the client's log. */
const SETTINGS_CHANGED = 'The settings of the search path changed.';

/**
 * How long the server waits for the client's answer to a request for the settings, in milliseconds.
 *   Without an answer, it goes on as if the client rejected the request.
 */
export const SETTINGS_TIMEOUT = 10_000;

/**
 * Where an installation is, as the watchers of its files are registered for it.
 */
interface RealHome {
    /** Whether the installation exists, since a client may not watch a folder that does not. */
    readonly exists: boolean;
    /** The real path of the installation, see {@link resolvedPathOf}, as far as it exists. */
    readonly path: string;
}

/**
 * Why the definition source is built again, see {@link EvoalWorkspaceManager.reload}.
 */
interface ReloadReason {
    /**
     * Whether the reason counts only if the settings differ from those of the definition source. The
     *   log then names the change of the settings that the write action finds, not the reason.
     */
    readonly onlyIfChanged: boolean;
    /**
     * The reason, for the client's log. For a reason that counts only if the settings changed, the
     *   text only tells it apart from the others when it joins a reload, and the log writes
     *   {@link SETTINGS_CHANGED} instead if the write action finds the settings changed.
     */
    readonly text: string;
}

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
 * The language server of `@evoal/language`, which announces the kinds of the code actions, and
 *   which reports its version to the client: in its answer to `initialize` and in a message to its
 *   log. The version is EvoAl's version that CI builds, or the version of the package in a local
 *   build (see `scripts/write-version.ts`).
 */
export class EvoalLanguageServer extends EvoalLspLanguageServer {
    /**
     * @returns The answer of `@evoal/language`, with the name and version of the server.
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
 *   It builds the definition source again when these settings change or when jars or plugin folders
 *   are added, replaced or deleted in an installation, so that the list of the jars and their tables
 *   of contents are read again. The documents of other files are built again then. A change of the
 *   section `evoal` that leaves these settings as they are, e.g. of another setting or the one
 *   that the client sends when the server registers the section, changes nothing.
 *
 * The client reports a change of a jar if the installation is in a workspace folder, or if it can
 *   watch files outside the workspace (relative patterns), for which the server registers. A jar
 *   behind a symbolic link of an installation counts at its real path as well, which the client
 *   reports if the real path is in a workspace folder, through Langium's watcher of the workspace.
 *
 * The walk of a workspace folder follows a symbolic link to a folder or a file as {@link followsLink}
 *   says: only to targets outside every workspace folder, and not in a cycle.
 */
export class EvoalWorkspaceManager extends DefaultWorkspaceManager {
    private capabilities: ClientCapabilities = {};
    /** The installations of the current settings, whose jars count. */
    private homes: readonly string[] = [];
    /** The registration of the watcher of the files of the {@link watchedHomes}. */
    private installationWatcher: Promise<Disposable> | undefined;
    /**
     * The problems of the installations that the server wrote to the client's log last, so that the
     *   same problems are not written again with each reload.
     */
    private loggedProblems: readonly string[] = [];
    /**
     * The names in the {@link InstallationRealPaths.pendingTargets} that do not exist, in lower case,
     *   so that a created file none of whose names is one of them is passed over without reading the
     *   file system.
     */
    private pendingNames: ReadonlySet<string> = new Set();
    /**
     * The names of the real paths of `plugins/` of the {@link homes}, in lower case, so that an entry
     *   of such a folder is not passed over by the names of {@link changesJarFolder}.
     */
    private pluginsFolderNames: ReadonlySet<string> = new Set();
    /** The real paths of the files of the {@link scans}, which the watched files are compared with. */
    private realPaths: InstallationRealPaths = { jarFolders: [], jars: [], pendingTargets: [], pluginsFolders: [] };
    /**
     * The names in the {@link realPaths} of the folders with jars and of the jars, in lower case, so
     *   that an event whose name is none of them is passed over without reading the file system.
     */
    private recordedNames: ReadonlySet<string> = new Set();
    /** The scans of the {@link homes}, from which the current definition source was built. */
    private scans: ReadonlyMap<string, InstallationScan> = new Map();
    private readonly services: EvoalLspSharedServices;
    /** The settings from which the current definition source was built. */
    private settings: WorkspaceSettings | undefined;
    /** How long the server waits for the client's answer to a request for the settings, in milliseconds. */
    private readonly settingsTimeout: number;
    /**
     * The reasons of the reload that a later reload joins, until the settings are fetched for it, see
     *   {@link reload}.
     */
    private waitingReload: ReloadReason[] | undefined;
    /**
     * Whether the walk of the workspace at the start runs, which stops at a symbolic link that it does
     *   not follow, so that the folders above an entry need not be read again.
     */
    private walkingAtStart = false;
    /**
     * The installations whose files the client watches, or for which the registration is pending.
     *   None again if the registration fails, so that the next definition source tries it again.
     */
    private watchedHomes: readonly string[] = [];
    /**
     * Where the {@link watchedHomes} are, so that the watchers are registered again when a home is
     *   pointed elsewhere or appears, e.g. for a client that resolves the base of a watcher once.
     */
    private watchedRealHomes: readonly RealHome[] = [];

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
     * @returns Whether the event names one of the {@link homes} itself, e.g. a symbolic link that
     *   `ln -sfn` points to another installation, see {@link changesEntryOf}.
     */
    private changesHome(event: FileEvent): boolean {
        return changesEntryOf(event, this.homes);
    }

    /**
     * @returns Whether the event names `modules/` or `plugins/` of one of the {@link homes} itself,
     *   see {@link changesEntryOf}.
     */
    private changesInstallationFolder(event: FileEvent): boolean {
        const modulesFolders = this.homes.map(home => join(home, 'modules'));
        const pluginsFolders = this.homes.map(home => join(home, 'plugins'));
        const installationFolders = [...modulesFolders, ...pluginsFolders];

        return changesEntryOf(event, installationFolders);
    }

    /**
     * @returns Whether the event names a folder with jars of one of the {@link homes}: an entry of
     *   `plugins/` that {@link isPluginFolderOf} accepts, a folder or a link with a plugin name in the
     *   real path of `plugins/` or one that was a plugin folder (see {@link wasPluginFolderIn}),
     *   `modules/` or a plugin folder by its real path, or a deleted folder that holds such a real
     *   path or that of a jar. The paths are compared as {@link pathsOfEntry} gives them. A change
     *   counts only for a symbolic link.
     */
    private changesJarFolder(event: FileEvent): boolean {
        const uri = URI.parse(event.uri);
        if(uri.scheme !== 'file') {
            return false;
        }

        // Langium's watcher reports every saved file of the workspace: the names first, no real paths
        const path = uri.fsPath;
        const isPluginEntry = this.homes.some(home => pluginEntryOf(home, path) !== undefined);
        const name = basename(path).toLowerCase();
        const folderName = basename(dirname(path)).toLowerCase();
        const mayBeRecorded = this.recordedNames.has(name) || this.pluginsFolderNames.has(folderName);
        if(!isPluginEntry && !mayBeRecorded) {
            return false;
        }

        const paths = pathsOfEntry(path);
        const isRealPluginsEntry = paths.some(candidate => isPluginEntryIn(candidate, this.realPaths.pluginsFolders));
        const isRecordedFolder = containsPath(this.realPaths.jarFolders, paths);
        const recordedPaths = [...this.realPaths.jarFolders, ...this.realPaths.jars];
        const isDeletion = event.type === FileChangeType.Deleted;
        const holdsRecordedPath = isDeletion && holdsPath(paths, recordedPaths);
        const concernsJarFolder = isPluginEntry || isRealPluginsEntry || isRecordedFolder || holdsRecordedPath;
        if(!concernsJarFolder) {
            return false;
        }

        const isPluginFolder = this.homes.some(home => this.isPluginFolderOf(home, path));
        // the file checks only for an entry of a real plugins/
        const isRealPluginFolder = isRealPluginsEntry
                                   && (isFolder(path) || isSymbolicLink(path) || this.wasPluginFolderIn(paths));
        const isJarFolder = isPluginFolder || isRealPluginFolder || isRecordedFolder || holdsRecordedPath;
        const countsKind = event.type !== FileChangeType.Changed || isSymbolicLink(path);

        return isJarFolder && countsKind;
    }

    /**
     * Builds the definition source again if the settings of the search path changed.
     */
    private configurationChanged(): void {
        this.reload(SETTINGS_CHANGED, true);
    }

    /**
     * @returns Whether the event names a created file or folder that is the target of a symbolic link
     *   of one of the {@link homes} that points to nothing (see
     *   {@link InstallationRealPaths.pendingTargets}), lies below it or holds it, since clients report
     *   only the topmost folder of a created tree, e.g. `target/` of a linked plugin that
     *   `mvn package` builds again after `mvn clean`. The paths are compared as {@link changesJarFolder}
     *   compares them, after a test of the {@link pendingNames}.
     */
    private createsLinkTarget(event: FileEvent): boolean {
        const uri = URI.parse(event.uri);
        const pendingTargets = this.realPaths.pendingTargets;
        const isCreation = event.type === FileChangeType.Created;
        const mayMeetTarget = isCreation && uri.scheme === 'file' && pendingTargets.length > 0;
        if(!mayMeetTarget) {
            return false;
        }

        const names = uri.fsPath.split(sep).map(name => name.toLowerCase());
        const hasPendingName = names.some(name => this.pendingNames.has(name));
        if(!hasPendingName) {
            return false;
        }

        const paths = pathsOfEntry(uri.fsPath);
        const holdsTarget = holdsPath(paths, pendingTargets);
        const liesBelowTarget = holdsPath(pendingTargets, paths);

        return holdsTarget || liesBelowTarget;
    }

    /**
     * @returns The definition source of the settings, from one scan of each installation, which the
     *   watched files are compared with later. Reports the problems of the settings to the client's
     *   log, and those of the installations if they differ from the ones it reported last or the
     *   settings changed, and registers the watcher of the files of the installations if they or
     *   where they are, their real paths, changed (see {@link watchInstallations}).
     */
    private definitionSourceOf(settings: WorkspaceSettings): DefinitionSource {
        const log = this.services.lsp.Connection?.console;
        const settingsChanged = !isDeepStrictEqual(settings, this.settings);
        this.settings = settings;
        settings.problems.forEach(problem => log?.warn(problem));
        const searchPaths = [...settings.folders.map(entry => entry.settings), settings.outside];
        // e.g. /opt/evoal for /opt/evoal/. or /opt/evoal/, so that the watchers and events agree
        const homes = searchPaths.map(entry => entry.home)
                                 .filter(home => home !== undefined)
                                 .map(home => resolve(home));
        const sortedHomes = [...new Set(homes)].toSorted();
        this.watchInstallations(sortedHomes);
        const scans = scansOf(sortedHomes);
        this.scans = scans;
        this.realPaths = realPathsOf(scans);
        const installationProblems = [...scans.values()].flatMap(scan => scan.problems);
        this.recordedNames = recordedNamesOf(this.realPaths);
        this.pendingNames = pendingNamesOf(this.realPaths.pendingTargets);
        const pluginsFolderNames = this.realPaths.pluginsFolders.map(folder => basename(folder).toLowerCase());
        this.pluginsFolderNames = new Set(pluginsFolderNames);
        // the same problems once, again after a change of the settings, e.g. of evoal.home
        const problemsChanged = !isDeepStrictEqual(installationProblems, this.loggedProblems);
        if(settingsChanged || problemsChanged) {
            installationProblems.forEach(problem => log?.warn(problem));
        }

        this.loggedProblems = installationProblems;
        const scanOf = (home: string) => scans.get(resolve(home)) ?? scanOrProblemOf(home);

        return createWorkspaceDefinitionSourceWith(settings.folders, settings.outside, scanOf);
    }

    /**
     * Ends the joining of the reload with the reasons, so that the next reload starts on its own.
     */
    private endJoining(reasons: readonly ReloadReason[]): void {
        if(this.waitingReload === reasons) {
            this.waitingReload = undefined;
        }
    }

    /**
     * Ends the joining of the reload with the reasons when its write action starts, before the
     *   settings are fetched, and builds the definition source again. The reasons of the reloads that
     *   joined it are written to the client's log together.
     */
    private endJoiningAndReplace(reasons: readonly ReloadReason[],
                                 token: Cancellation.CancellationToken): Promise<void> {
        this.endJoining(reasons);

        return this.replaceDefinitionSource(reasons, token);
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
        try {
            const source = this.definitionSourceOf(settings);
            this.services.imports.ImportedModules.replaceSource(source);
        } catch(error) {
            // the workspace is read anyway, so that Langium becomes ready
            this.services.lsp.Connection?.console.error(`The search path cannot be read: ${String(error)}`);
        }

        this.walkingAtStart = true;
        try {
            await super.initializeWorkspace(folders, cancelToken);
        } finally {
            this.walkingAtStart = false;
        }
    }

    /**
     * @returns Whether the file is a jar of one of the {@link homes}, by the path in the installation
     *   or by the real path: a jar whose real path is that of a jar of the current definition source,
     *   or a jar directly in the real path of `modules/` or of a plugin folder, e.g. a jar that is
     *   rebuilt in the folder that a plugin folder links to. The paths are compared as the client
     *   names them and as real paths, see {@link pathsOfEntry}.
     */
    private isJarOfInstallation(uri: URI): boolean {
        if(uri.scheme !== 'file') {
            return false;
        }

        const path = uri.fsPath;
        const isInstalledJar = this.homes.some(home => isJarOf(home, path));
        if(isInstalledJar) {
            return true;
        }

        if(!path.endsWith('.jar')) {
            return false;
        }

        const paths = pathsOfEntry(path);
        const folder = dirname(path);
        const realFolder = realPathOf(folder);
        const isRecordedJar = containsPath(this.realPaths.jars, paths);
        const isInRecordedFolder = containsPath(this.realPaths.jarFolders, [folder, realFolder]);

        return isRecordedJar || isInRecordedFolder;
    }

    /**
     * @returns Whether the path is a direct entry of `plugins/` of the installation that is a folder
     *   or a symbolic link now, also one to nothing, e.g. a link to a plugin that is not built yet, or
     *   that was a plugin folder when the current definition source was built, e.g. a plugin folder
     *   that was deleted. Other entries of `plugins/`, e.g. `plugins/x.jar`, `plugins/README` or
     *   `plugins/.old`, do not count.
     */
    private isPluginFolderOf(home: string, path: string): boolean {
        const name = pluginEntryOf(home, path);
        if(name === undefined) {
            return false;
        }

        const wasPluginFolder = this.scans.get(home)?.pluginFolderNames.has(name) ?? false;

        return wasPluginFolder || isFolder(path) || isSymbolicLink(path);
    }

    /**
     * @returns Whether a walk that starts at the folder reads it: the folder is in a workspace folder,
     *   it is no symbolic link or one that {@link followsLink} follows, and no folder above it in the
     *   workspace folder is a link that the walk does not follow. So a plugin folder that the watcher
     *   of an installation outside the workspace reports is not read, nor a link that is created
     *   inside a workspace folder and points into one, nor a folder below such a link.
     */
    private isWalkedFolder(uri: URI): boolean {
        const workspaceFolders = filePathsOf(this.folders ?? []);
        const path = uri.fsPath;
        const isOutside = !isInWorkspaceByAnyPath(path, workspaceFolders);
        if(isOutside || isBehindUnfollowedLink(path, workspaceFolders)) {
            return false;
        }

        return !isSymbolicLink(path) || followsLink(path, workspaceFolders);
    }

    /**
     * Builds the definition source again from the current settings of the client, once the workspace
     *   is read, and builds the documents again whose imports name other files then. If only a change
     *   of the settings counts, they are compared first, and the write lock is taken only if they
     *   differ from those of the current definition source, since it cancels the build of the
     *   previous write action. If the client rejects the request for the settings or does not answer
     *   it within the timeout, the current settings are kept. A reload that comes while another one
     *   waits for its turn joins it instead (see {@link joinReason}), so that a build that changes
     *   many jars reloads once or twice and not once for each jar. The joining ends when the settings
     *   are fetched for the waiting reload: for a reload for the settings alone before they are
     *   compared, so that a change during that request does not wait for its answer, and otherwise
     *   when its write action starts, so that a change during the request of that write action waits
     *   for its answer, or its timeout, in the queue of the write lock.
     *
     * @param reason Why, for the client's log, see {@link ReloadReason.text}: for a reason that counts
     *   only if the settings changed, the log writes {@link SETTINGS_CHANGED} if they did.
     * @param onlyIfChanged Whether the definition source is built again only if the settings differ
     *   from those of the current definition source.
     */
    private reload(reason: string, onlyIfChanged: boolean): void {
        const added = { onlyIfChanged, text: reason };
        const waiting = this.waitingReload;
        if(waiting !== undefined) {
            joinReason(waiting, added);

            return;
        }

        const connection = this.services.lsp.Connection;
        const reasons = [added];
        this.waitingReload = reasons;
        this.ready.then(async () => {
            if(!isForced(reasons)) {
                // a later reload starts on its own instead of waiting for the comparison
                this.endJoining(reasons);
                const hasNewSettings = await this.hasNewSettings();
                if(!hasNewSettings) {
                    return;
                }
            }

            await this.mutex.write(token => this.endJoiningAndReplace(reasons, token));
        }).catch(error => {
            this.endJoining(reasons);
            connection?.console.error(`The search path cannot be read again: ${String(error)}`);
        });
    }

    /**
     * Builds the definition source again from the current settings of the client, inside a write
     *   action, and builds the documents again whose imports name other files then. The settings are
     *   fetched and compared again, so that the settings fetched last win: a change that is reverted
     *   before the write action runs leaves the definition source as it is. The documents are built
     *   then anyway, since taking the write lock cancelled the build of the previous write action. If
     *   the client rejects the request or does not answer it within the timeout, the current settings
     *   are kept. The log names a change of the settings if the settings fetched here differ from
     *   those of the current definition source, whichever reload fetched them, e.g. a reload for a jar
     *   that runs before the one for the change of the settings, which then finds nothing changed.
     *
     * @param reasons Why, for the client's log, of which only those count that do not depend on a
     *   change of the settings, see {@link ReloadReason.onlyIfChanged}.
     * @param token The cancellation token of the write action.
     */
    private async replaceDefinitionSource(reasons: readonly ReloadReason[],
                                          token: Cancellation.CancellationToken): Promise<void> {
        const builder = this.services.workspace.DocumentBuilder;
        const fetched = await this.fetchSettings(this.folders ?? [], KEPT_SETTINGS);
        const settings = fetched ?? this.settings;
        const settingsChanged = !isDeepStrictEqual(settings, this.settings);
        const forcedReasons = reasons.filter(reason => !reason.onlyIfChanged);
        const forcedTexts = forcedReasons.map(reason => reason.text);
        const texts = settingsChanged ? [SETTINGS_CHANGED, ...forcedTexts] : forcedTexts;
        if(settings === undefined || texts.length === 0) {
            // the documents are built anyway, since taking the write lock cancelled the previous build
            await builder.update([], [], token);

            return;
        }

        const reason = texts.join(' ');
        this.services.lsp.Connection?.console.info(`${reason} The imports are searched again.`);
        const source = this.definitionSourceOf(settings);
        await builder.replaceDefinitionSource(source, token);
    }

    /**
     * @returns The files below the folder as Langium finds them, e.g. for a folder that is created
     *   while the server runs, none if the walk does not read the folder (see {@link isWalkedFolder}).
     */
    override async searchFolder(uri: URI): Promise<URI[]> {
        if(uri.scheme === 'file' && !this.isWalkedFolder(uri)) {
            return [];
        }

        return super.searchFolder(uri);
    }

    /**
     * @returns Whether the walk of the workspace reads the entry, as Langium decides, for a symbolic
     *   link only if {@link followsLink} follows it, and for a file only if its path, the path of the
     *   link for a file in a linked folder, is in a workspace folder. So a DSL file that the watcher of
     *   an installation outside the workspace reports, e.g. in `plugins/`, is not read. After the start,
     *   a file below a link that the walk does not follow is not read either.
     */
    override shouldIncludeEntry(entry: FileSystemNode): boolean {
        const included = super.shouldIncludeEntry(entry);
        if(!included || entry.uri.scheme !== 'file') {
            return included;
        }

        const workspaceFolders = filePathsOf(this.folders ?? []);
        const path = entry.uri.fsPath;
        const isFileOutside = entry.isFile && !isInWorkspaceByAnyPath(path, workspaceFolders);
        const isReported = entry.isFile && !this.walkingAtStart;
        const isFileBehindLink = isReported && isBehindUnfollowedLink(path, workspaceFolders);
        if(isFileOutside || isFileBehindLink) {
            return false;
        }

        return !isSymbolicLinkNode(entry) || followsLink(path, workspaceFolders);
    }

    /**
     * @param paths The paths of an entry, see {@link pathsOfEntry}.
     * @returns Whether one of the paths is an entry of the real path of `plugins/` of an installation
     *   with a name that was a plugin folder of the installation when the current definition source
     *   was built, e.g. a link to a plugin that is deleted, which is neither a folder nor a link any
     *   more.
     */
    private wasPluginFolderIn(paths: readonly string[]): boolean {
        const scans = [...this.scans.values()];

        return paths.some(path => scans.some(scan => wasPluginFolderOf(path, scan)));
    }

    /**
     * Registers a watcher of the files of the installations with the client, if they or where they are
     *   (see {@link realHomeOf}) differ from the {@link watchedHomes} and the client can watch files
     *   outside the workspace. The previous watcher is removed. A rejected registration is tried again
     *   with the next definition source.
     */
    private watchInstallations(homes: readonly string[]): void {
        this.homes = homes;
        const realHomes = homes.map(realHomeOf);
        const sameHomes = isDeepStrictEqual(homes, this.watchedHomes);
        const sameRealHomes = isDeepStrictEqual(realHomes, this.watchedRealHomes);
        const unchanged = sameHomes && sameRealHomes;
        const watchedFiles = this.capabilities.workspace?.didChangeWatchedFiles;
        const connection = this.services.lsp.Connection;
        if(unchanged || connection === undefined || !watchedFiles?.dynamicRegistration
           || !watchedFiles.relativePatternSupport) {
            return;
        }

        const previous = this.installationWatcher;
        previous?.then(registration => registration.dispose()).catch(() => undefined);
        this.watchedHomes = homes;
        this.watchedRealHomes = realHomes;
        this.installationWatcher = undefined;
        if(homes.length === 0) {
            return;
        }

        const watchers = homes.flatMap(watchersOf);
        const registration = connection.client.register(DidChangeWatchedFilesNotification.type, { watchers });
        this.installationWatcher = registration;
        registration.catch(error => {
            if(this.installationWatcher === registration) {
                this.installationWatcher = undefined;
                this.watchedHomes = [];
                this.watchedRealHomes = [];
            }

            connection.console.error(`The installations cannot be watched: ${String(error)}`);
        });
    }

    /**
     * Builds the definition source again if a jar or a folder with jars of an installation changed: a
     *   jar if {@link isJarOfInstallation} says so, whatever the kind of the change, the installation
     *   itself if {@link changesHome} says so, `modules/` or `plugins/` if
     *   {@link changesInstallationFolder} says so, a folder if {@link changesJarFolder} says so, and
     *   the target of a link that pointed to nothing if {@link createsLinkTarget} says so.
     *   The events come from the watcher of the installations and from Langium's watcher of every file
     *   of the workspace, since the client sends the events of all watchers in one notification.
     */
    private watchedFilesChanged(change: DidChangeWatchedFilesParams): void {
        const uris = change.changes.map(fileEvent => URI.parse(fileEvent.uri));
        if(uris.some(uri => this.isJarOfInstallation(uri))) {
            this.reload('A jar of the installation changed.', false);
        } else if(change.changes.some(fileEvent => this.changesHome(fileEvent))) {
            this.reload('The installation itself changed.', false);
        } else if(change.changes.some(fileEvent => this.changesInstallationFolder(fileEvent))) {
            this.reload('The folder modules/ or plugins/ of the installation changed.', false);
        } else if(change.changes.some(fileEvent => this.changesJarFolder(fileEvent))) {
            this.reload('A plugin folder of the installation changed.', false);
        } else if(change.changes.some(fileEvent => this.createsLinkTarget(fileEvent))) {
            this.reload('The target of a symbolic link of the installation was created.', false);
        }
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
 * @param paths The paths of files or folders, e.g. of the installations.
 * @returns Whether the event names one of the paths. A creation and a deletion count, a change only
 *   for a symbolic link, i.e. a link that points elsewhere now, since some clients report a change of
 *   a folder when a file inside it changes.
 */
function changesEntryOf(event: FileEvent, paths: readonly string[]): boolean {
    const uri = URI.parse(event.uri);
    if(uri.scheme !== 'file') {
        return false;
    }

    const path = uri.fsPath;
    const isEntry = containsPath(paths, [path]);
    if(!isEntry) {
        return false;
    }

    const countsKind = event.type !== FileChangeType.Changed || isSymbolicLink(path);

    return countsKind;
}

/**
 * @param paths Real paths.
 * @param candidates The paths of a file, e.g. as the client names it and its real path.
 * @returns Whether one of the candidates is one of the paths.
 */
function containsPath(paths: readonly string[], candidates: readonly string[]): boolean {
    return paths.some(path => candidates.some(candidate => relative(path, candidate) === ''));
}

/**
 * @returns The name with each character that a glob pattern reads in a special way in brackets, e.g.
 *   `evoal[[]2027]` for `evoal[2027]`, so that the pattern names just this entry.
 */
function escapedGlobOf(name: string): string {
    return name.replace(/[*?[{}]/g, character => `[${character}]`);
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
 * @param folders The paths of folders, e.g. of a deleted folder as the client names it and its real path.
 * @param paths The paths of files or folders, e.g. real paths of the installation.
 * @returns Whether one of the folders is one of the paths or holds one.
 */
function holdsPath(folders: readonly string[], paths: readonly string[]): boolean {
    return folders.some(folder => paths.some(path => isSameOrBelow(folder, path)));
}

/**
 * @returns Whether a folder between a workspace folder that contains the path and the path is a
 *   symbolic link that {@link followsLink} does not follow, e.g. `ws/link` for `ws/link/new` if
 *   `ws/link` leads to `ws/sub`. The walk at the start stops at such a link, but the client can report
 *   a path below it.
 */
function isBehindUnfollowedLink(path: string, workspaceFolders: readonly string[]): boolean {
    const containingFolders = workspaceFolders.filter(workspaceFolder => isBelow(workspaceFolder, path));
    let folder = dirname(path);
    while(containingFolders.some(workspaceFolder => isBelow(workspaceFolder, folder))) {
        const isUnfollowedLink = isSymbolicLink(folder) && !followsLink(folder, workspaceFolders);
        if(isUnfollowedLink) {
            return true;
        }

        folder = dirname(folder);
    }

    return false;
}

/**
 * @returns Whether one of the reasons builds the definition source again even if the settings did
 *   not change, e.g. a changed jar.
 */
function isForced(reasons: readonly ReloadReason[]): boolean {
    return reasons.some(reason => !reason.onlyIfChanged);
}

/**
 * @returns Whether the path is in one of the workspace folders, by the path, not the real path.
 */
function isInWorkspace(path: string, workspaceFolders: readonly string[]): boolean {
    return workspaceFolders.some(folder => isSameOrBelow(folder, path));
}

/**
 * @returns Whether the path, as it is, is in one of the workspace folders or in the real path of
 *   one, e.g. `/private/tmp/ws/x.dl` for the workspace folder `/tmp/ws`. The real path of the path
 *   itself does not count, so a file reported through a link outside the workspace into a workspace
 *   folder is not read under the path of the link. The real paths of the workspace folders are read
 *   only for a path that is not in a workspace folder as it is, so the walk at the start reads none.
 */
function isInWorkspaceByAnyPath(path: string, workspaceFolders: readonly string[]): boolean {
    if(isInWorkspace(path, workspaceFolders)) {
        return true;
    }

    const realWorkspaceFolders = workspaceFolders.map(realPathOf);

    return isInWorkspace(path, realWorkspaceFolders);
}

/**
 * @param folders The real paths of `plugins/` of the installations.
 * @returns Whether the path is an entry of one of the folders with a plugin name, see
 *   {@link isPluginName}.
 */
function isPluginEntryIn(path: string, folders: readonly string[]): boolean {
    const folder = dirname(path);
    const name = basename(path);

    return isPluginName(name) && containsPath(folders, [folder]);
}

/**
 * Joins the reason of a later reload to the reasons of the waiting reload, each text once.
 */
function joinReason(reasons: ReloadReason[], added: ReloadReason): void {
    const isNew = !reasons.some(reason => reason.text === added.text);
    if(isNew) {
        reasons.push(added);
    }
}

/**
 * @param path The path of a file or a folder, as the client names it.
 * @returns The path, its real path, and its path in the real path of its folder, which an entry that
 *   is deleted still has, e.g. if a symbolic link leads to the temporary folder. A path that cannot be
 *   read stays as it is (see {@link realPathOf}).
 */
function pathsOfEntry(path: string): string[] {
    const realPath = realPathOf(path);
    const folder = dirname(path);
    const realFolder = realPathOf(folder);
    const name = basename(path);
    const pathInRealFolder = join(realFolder, name);

    return [path, realPath, pathInRealFolder];
}

/**
 * @returns The names in the paths that do not exist, from the end of each path up to its deepest
 *   folder that exists, in lower case.
 */
function pendingNamesOf(paths: readonly string[]): ReadonlySet<string> {
    const names: string[] = [];
    for(const path of paths) {
        let current = path;
        for(;;) {
            const parent = dirname(current);
            const isMissing = parent !== current && !existsSync(current);
            if(!isMissing) {
                break;
            }

            const name = basename(current).toLowerCase();
            names.push(name);
            current = parent;
        }
    }

    return new Set(names);
}

/**
 * @param home The path of the installation, normalised.
 * @returns Whether it exists and its real path, for a link to nothing the path of the target that
 *   the link names.
 */
function realHomeOf(home: string): RealHome {
    const exists = existsSync(home);
    const path = resolvedPathOf(home) ?? home;

    return { exists, path };
}

/**
 * @returns The real paths of the files of the installations.
 */
function realPathsOf(scans: ReadonlyMap<string, InstallationScan>): InstallationRealPaths {
    const allScans = [...scans.values()];
    const jarFolders = allScans.flatMap(scan => scan.realPaths.jarFolders);
    const jars = allScans.flatMap(scan => scan.realPaths.jars);
    const pendingTargets = allScans.flatMap(scan => scan.realPaths.pendingTargets);
    const pluginsFolders = allScans.flatMap(scan => scan.realPaths.pluginsFolders);

    return { jarFolders, jars, pendingTargets, pluginsFolders };
}

/**
 * @returns The names in the paths of the folders with jars and of the jars, in lower case.
 */
function recordedNamesOf(realPaths: InstallationRealPaths): ReadonlySet<string> {
    const paths = [...realPaths.jarFolders, ...realPaths.jars];
    const names = paths.flatMap(path => path.split(sep))
                       .filter(name => name !== '')
                       .map(name => name.toLowerCase());

    return new Set(names);
}

/**
 * @returns The scan of the installation, see {@link scanInstallation}, or one without files whose
 *   problem names the error if the scan fails, so that the server goes on.
 */
function scanOrProblemOf(home: string): InstallationScan {
    try {
        return scanInstallation(home);
    } catch(error) {
        const code = errorCodeOf(error);
        const problem = `The installation ${home} cannot be read (${code}) and is left out.`;
        const realPaths = { jarFolders: [], jars: [], pendingTargets: [], pluginsFolders: [] };

        return { jars: [], pluginFolderNames: new Set(), problems: [problem], realPaths };
    }
}

/**
 * @returns The scans of the installations, by their paths.
 */
function scansOf(homes: readonly string[]): ReadonlyMap<string, InstallationScan> {
    const scans = new Map<string, InstallationScan>();
    for(const home of homes) {
        const scan = scanOrProblemOf(home);
        scans.set(home, scan);
    }

    return scans;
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

/**
 * @returns Whether the path is an entry of the real path of `plugins/` of the installation with a
 *   name that was a plugin folder of the installation in the scan.
 */
function wasPluginFolderOf(path: string, scan: InstallationScan): boolean {
    const folder = dirname(path);
    const name = basename(path);
    const isInPluginsFolder = containsPath(scan.realPaths.pluginsFolders, [folder]);

    return isInPluginsFolder && scan.pluginFolderNames.has(name);
}

/**
 * @param home The path of the installation, normalised, i.e. without a trailing `/` or `/.`.
 * @returns The watchers of the installation: of its files, see {@link INSTALLATION_PATTERN}, and of
 *   the installation itself, in the folder that holds it, e.g. a symbolic link that is pointed to
 *   another installation.
 */
function watchersOf(home: string): FileSystemWatcher[] {
    const homeUri = URI.file(home).toString();
    const filesWatcher = { globPattern: { baseUri: homeUri, pattern: INSTALLATION_PATTERN } };
    const parent = dirname(home);
    if(parent === home) {
        return [filesWatcher];
    }

    const name = basename(home);
    const pattern = escapedGlobOf(name);
    const parentUri = URI.file(parent).toString();
    const homeWatcher = { globPattern: { baseUri: parentUri, pattern } };

    return [filesWatcher, homeWatcher];
}
