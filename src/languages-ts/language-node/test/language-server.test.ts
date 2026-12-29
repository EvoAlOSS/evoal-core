import { execFileSync, spawn, type ChildProcessWithoutNullStreams } from 'node:child_process';
import { once } from 'node:events';
import { existsSync, readFileSync, rmSync } from 'node:fs';
import { basename, dirname, join, sep } from 'node:path';
import { PassThrough } from 'node:stream';
import { fileURLToPath } from 'node:url';

import { ADD_MEMORY_MODEL_KIND } from '@evoal/language';
import { build } from 'esbuild';
import { URI } from 'langium';
import { startLanguageServer } from 'langium/lsp';
import { afterAll, afterEach, beforeAll, describe, expect, test } from 'vitest';
import {
    ConfigurationRequest,
    createConnection,
    createProtocolConnection,
    DidChangeConfigurationNotification,
    DidChangeTextDocumentNotification,
    DidChangeWatchedFilesNotification,
    DidOpenTextDocumentNotification,
    ExitNotification,
    FileChangeType,
    InitializedNotification,
    InitializeRequest,
    LogMessageNotification,
    ProposedFeatures,
    PublishDiagnosticsNotification,
    RegistrationRequest,
    ShutdownRequest,
    StreamMessageReader,
    StreamMessageWriter,
    UnregistrationRequest,
    WorkspaceSymbolRequest,
    type ConfigurationItem,
    type Diagnostic,
    type InitializeResult,
    type MessageReader,
    type MessageWriter,
    type ProtocolConnection,
    type Registration,
    type SymbolInformation,
    type Unregistration,
    type WorkspaceSymbol
} from 'vscode-languageserver/node';

import { ENTRY_POINTS } from '../scripts/entry-points.ts';
import { createEvoalLanguageServices, SERVER_NAME, VERSION } from '../src/index.js';
import { TestFolder } from './files.js';

/** A file of the export of the models, of the models or of a package that only the export uses. */
const EXPORT_FILE = /(language\/out\/export|models\/out)\/|@typemf\/|@xmldom\//;

/** The message of the server when it builds the definition source again for a changed installation itself. */
const HOME_CHANGED = 'The installation itself changed. The imports are searched again.';

/** The start of the message of the server when it cannot register the watcher of the installations. */
const INSTALLATIONS_NOT_WATCHED = 'The installations cannot be watched';

/** The message of the server when it builds the definition source again for a changed `modules/` or `plugins/`. */
const INSTALLATION_FOLDER_CHANGED = 'The folder modules/ or plugins/ of the installation changed. '
                                    + 'The imports are searched again.';

/** The pattern of the watcher of the files of an installation. */
const INSTALLATION_PATTERN = '{modules,modules/*.jar,plugins,plugins/*,plugins/*/*.jar}';

/** The message of the server when it builds the definition source again for a changed jar. */
const JAR_CHANGED = 'A jar of the installation changed. The imports are searched again.';

/**
 * The message of the server when it builds the definition source again for the created target of a
 *   symbolic link of an installation that pointed to nothing.
 */
const LINK_TARGET_CREATED = 'The target of a symbolic link of the installation was created. '
                            + 'The imports are searched again.';

/** The folder of the package, where the bundle script is. */
const PACKAGE_FOLDER = join(dirname(fileURLToPath(import.meta.url)), '..');

/** The message of the server when it builds the definition source again for a changed plugin folder. */
const PLUGIN_FOLDER_CHANGED = 'A plugin folder of the installation changed. The imports are searched again.';

/** The start of the message of the server when it builds the definition source again for new settings. */
const SETTINGS_CHANGED = 'The settings of the search path changed.';

/** The start of the message of the server when it cannot read the settings of the search path. */
const SETTINGS_NOT_READ = 'The settings evoal.home, evoal.search-path.folders, evoal.search-path.ignore-root, '
                          + 'evoal.search-path.main-file-directory cannot be read: ';

/**
 * How long a test gives the server to handle a notification of which nothing can be seen, in
 *   milliseconds.
 */
const SETTLE_TIME = 500;

/**
 * How long the client waits for the server to answer `shutdown` and for its process to end, in
 *   milliseconds, so that a server that hangs cannot stall the tests.
 */
const SHUTDOWN_TIME = 5_000;

/** A module that imports `de.x.r` and extends its type `B`. */
const TEST_DL = "import \"definitions\" from 'de.x.r'; module 'test' { type 'T' extends 'B' {} }";

/** How long the test waits for a message of the server, in milliseconds. */
const TIMEOUT = 20_000;

/**
 * A connection to a server as its client, the bundled server in a process of its own or the
 *   server in the process of the test. The client answers the server's requests for settings and
 *   registrations and keeps what the server sends.
 */
class Client {
    /** Closes the connection and the streams of a server in the process of the test. */
    private readonly closeServer: (() => void) | undefined;
    /** The items of each request for settings. */
    readonly configurationRequests: ConfigurationItem[][] = [];
    readonly connection: ProtocolConnection;
    /** The last diagnostics of each document, by URI. */
    readonly diagnostics = new Map<string, Diagnostic[]>();
    /** The next request for settings, which is answered once it is released. */
    private heldConfiguration: { arrived: () => void, released: Promise<void> } | undefined;
    readonly logMessages: string[] = [];
    /** The listeners of the notifications of the server. */
    private readonly notificationListeners: (() => void)[] = [];
    /** The process of the server, none if the server runs in the process of the test. */
    private readonly process: ChildProcessWithoutNullStreams | undefined;
    readonly registrations: Registration[] = [];
    /** How many requests for the settings of the search path the client still rejects. */
    rejectedConfigurations = 0;
    /** How many registrations of a watcher of the files of an installation the client still rejects. */
    rejectedInstallationRegistrations = 0;
    /** The values of the settings, by scope URI (`''` without one) and section. */
    readonly settings = new Map<string, Record<string, unknown>>();
    stderr = '';
    /** How many requests for the settings of the search path the client still leaves unanswered. */
    unansweredConfigurations = 0;
    /** The registrations that the server removed. */
    readonly unregistrations: Unregistration[] = [];

    /**
     * @param reader Reads the messages of the server.
     * @param writer Writes the messages to the server.
     * @param serverProcess The process of the server, none if it runs in the process of the test.
     * @param closeServer Closes the connection and the streams of a server in the process of the test.
     */
    constructor(reader: MessageReader,
                writer: MessageWriter,
                serverProcess?: ChildProcessWithoutNullStreams,
                closeServer?: () => void) {
        this.process = serverProcess;
        this.closeServer = closeServer;
        serverProcess?.stderr.on('data', (chunk: Buffer) => this.stderr += chunk.toString('utf-8'));
        this.connection = createProtocolConnection(reader, writer);
        this.connection.onRequest(ConfigurationRequest.type, async params => {
            this.configurationRequests.push(params.items);
            const readsSearchPath = params.items.some(item => item.section === 'evoal.home');
            if(readsSearchPath && this.rejectedConfigurations > 0) {
                this.rejectedConfigurations--;
                throw new Error('The client rejects the request for settings.');
            }

            if(readsSearchPath && this.unansweredConfigurations > 0) {
                this.unansweredConfigurations--;
                await new Promise<never>(() => undefined);
            }

            const held = this.heldConfiguration;
            this.heldConfiguration = undefined;
            if(held !== undefined) {
                held.arrived();
                await held.released;
            }

            return params.items.map(item => this.settings.get(item.scopeUri ?? '')?.[item.section ?? ''] ?? null);
        });
        this.connection.onRequest(RegistrationRequest.type, params => {
            const registersInstallations = installationWatchersOf(params.registrations).length > 0;
            if(registersInstallations && this.rejectedInstallationRegistrations > 0) {
                this.rejectedInstallationRegistrations--;
                throw new Error('The client rejects the watcher of the installations.');
            }

            this.registrations.push(...params.registrations);
            this.notifyListeners();
        });
        this.connection.onRequest(UnregistrationRequest.type, params => {
            this.unregistrations.push(...params.unregisterations);
            this.notifyListeners();
        });
        this.connection.onNotification(LogMessageNotification.type, params => {
            this.logMessages.push(params.message);
            this.notifyListeners();
        });
        this.connection.onNotification(PublishDiagnosticsNotification.type, params => {
            this.diagnostics.set(params.uri, params.diagnostics);
            this.notifyListeners();
        });
        this.connection.listen();
    }

    /**
     * Starts the server in the process of the test.
     *
     * @param settingsTimeout How long the server waits for the answer to a request for settings, in
     *   milliseconds.
     */
    static inProcess(settingsTimeout: number): Client {
        const toServer = new PassThrough();
        const toClient = new PassThrough();
        const serverReader = new StreamMessageReader(toServer);
        const serverWriter = new StreamMessageWriter(toClient);
        const connection = createConnection(ProposedFeatures.all, serverReader, serverWriter);
        const services = createEvoalLanguageServices(connection, settingsTimeout);
        startLanguageServer(services.shared);
        const reader = new StreamMessageReader(toClient);
        const writer = new StreamMessageWriter(toServer);
        function closeServer(): void {
            connection.dispose();
            toServer.end();
            toClient.end();
        }

        return new Client(reader, writer, undefined, closeServer);
    }

    /**
     * Holds the answer to the next request for settings until it is released. The answer has the
     *   settings at that time.
     *
     * @returns A promise that is fulfilled when the request arrives, and the function that releases
     *   the answer.
     */
    holdNextConfiguration(): { arrived: Promise<void>, release: () => void } {
        let arrived: () => void = () => undefined;
        let release: () => void = () => undefined;
        const arrival = new Promise<void>(resolve => arrived = resolve);
        const released = new Promise<void>(resolve => release = resolve);
        this.heldConfiguration = { arrived, released };

        return { arrived: arrival, release };
    }

    private notifyListeners(): void {
        [...this.notificationListeners].forEach(listener => listener());
    }

    /**
     * Starts the bundled server in a process of its own.
     *
     * @param server The file of the bundled server.
     */
    static spawn(server: string): Client {
        const serverProcess = spawn(process.execPath, [server, '--stdio']);
        const reader = new StreamMessageReader(serverProcess.stdout);
        const writer = new StreamMessageWriter(serverProcess.stdin);

        return new Client(reader, writer, serverProcess);
    }

    /**
     * Stops the server and closes the connections, within {@link SHUTDOWN_TIME} for each step. A server
     *   in the process of the test gets no `exit`, since it would end the process, and its connection
     *   is closed instead. The process of a server is killed if it does not end.
     */
    async stop(): Promise<void> {
        const shutdown = this.connection.sendRequest(ShutdownRequest.type).catch(() => undefined);
        await withinShutdownTime(shutdown);
        if(this.process !== undefined) {
            await this.connection.sendNotification(ExitNotification.type).catch(() => undefined);
        }

        this.connection.dispose();
        this.closeServer?.();
        const serverProcess = this.process;
        const isRunning = serverProcess !== undefined && serverProcess.exitCode === null
                          && serverProcess.signalCode === null;
        if(isRunning) {
            const exit = once(serverProcess, 'exit');
            const exited = await withinShutdownTime(exit);
            if(!exited) {
                serverProcess.kill('SIGKILL');
            }
        }
    }

    /**
     * @param result The result once the notifications fulfil a condition, `undefined` before.
     * @param failure The message if they do not within {@link TIMEOUT}.
     */
    private waitFor<T>(result: () => T | undefined, failure: () => string): Promise<T> {
        return new Promise((resolve, reject) => {
            const check = () => {
                const value = result();
                if(value !== undefined) {
                    clearTimeout(timer);
                    this.notificationListeners.splice(this.notificationListeners.indexOf(check), 1);
                    resolve(value);
                }
            };
            const timer = setTimeout(() => {
                this.notificationListeners.splice(this.notificationListeners.indexOf(check), 1);
                reject(new Error(`${failure()}\n${this.stderr}`));
            }, TIMEOUT);
            this.notificationListeners.push(check);
            check();
        });
    }

    /**
     * @returns The messages of the diagnostics of the document, once they fulfil the condition.
     * @throws Error If they do not within {@link TIMEOUT}.
     */
    waitForDiagnostics(uri: string, condition: (messages: string[]) => boolean): Promise<string[]> {
        const messagesOf = () => (this.diagnostics.get(uri) ?? []).map(diagnostic => String(diagnostic.message));

        return this.waitFor(() => condition(messagesOf()) ? messagesOf() : undefined,
                            () => `No expected diagnostics for ${uri}, the last: ${JSON.stringify(messagesOf())}`);
    }

    /**
     * @param minimum How many watchers there are at least, e.g. 4 for an installation that is
     *   registered twice.
     * @returns The watchers of the files of installations that the server registered, once there are
     *   at least as many as the minimum.
     * @throws Error If there are fewer within {@link TIMEOUT}.
     */
    waitForInstallationWatchers(minimum = 1): Promise<unknown[]> {
        const watchers = () => installationWatchersOf(this.registrations);

        return this.waitFor(() => watchers().length >= minimum ? watchers() : undefined,
                            () => `No watchers of installations, registrations: ${JSON.stringify(this.registrations)}`);
    }

    /**
     * @returns The messages of the server's log, once they fulfil the condition.
     * @throws Error If they do not within {@link TIMEOUT}.
     */
    waitForLog(condition: (messages: string[]) => boolean): Promise<string[]> {
        return this.waitFor(() => condition(this.logMessages) ? this.logMessages : undefined,
                            () => `No expected log messages, the last: ${JSON.stringify(this.logMessages)}`);
    }

    /**
     * @returns The registrations that the server removed, once they include those with the ids.
     * @throws Error If they do not within {@link TIMEOUT}.
     */
    waitForUnregistrations(ids: readonly string[]): Promise<Unregistration[]> {
        const removedIds = () => this.unregistrations.map(unregistration => unregistration.id);
        const isRemoved = () => ids.every(id => removedIds().includes(id));

        return this.waitFor(() => isRemoved() ? this.unregistrations : undefined,
                            () => `Not removed: ${JSON.stringify(ids)}, removed: ${JSON.stringify(removedIds())}`);
    }

    /**
     * @returns The symbols of the workspace that match the query, which the server gives once the
     *   names of the workspace are indexed.
     * @throws Error If the server does not give them within {@link TIMEOUT}.
     */
    async workspaceSymbols(query: string): Promise<(SymbolInformation | WorkspaceSymbol)[]> {
        let timer: NodeJS.Timeout | undefined;
        const timeout = new Promise<never>((_, reject) => {
            const failure = () => new Error(`No workspace symbols, the workspace is not built.\n${this.stderr}`);
            timer = setTimeout(() => reject(failure()), TIMEOUT);
        });
        try {
            const request = this.connection.sendRequest(WorkspaceSymbolRequest.type, { query });
            const symbols = await Promise.race([request, timeout]);

            return symbols ?? [];
        } finally {
            clearTimeout(timer);
        }
    }
}

/** The started server of the current test. */
let client: Client | undefined;
let folder: TestFolder;

beforeAll(() => {
    folder = new TestFolder();
    execFileSync(process.execPath, ['scripts/bundle-server.ts', folder.pathOf('server')], { cwd: PACKAGE_FOLDER });
}, 60_000);

afterEach(async () => {
    await client?.stop();
    client = undefined;
});

afterAll(() => {
    folder.remove();
});

/**
 * @returns The files that each file of the bundle contains, by the name of the file, e.g. `main.cjs`. The two
 *   files are bundled in memory with the entry points of `scripts/entry-points.ts`, as `scripts/bundle-server.ts`
 *   bundles them.
 */
async function bundledInputs(): Promise<Record<string, string[]>> {
    const { metafile } = await build({
        absWorkingDir: PACKAGE_FOLDER,
        bundle: true,
        entryPoints: ENTRY_POINTS,
        format: 'cjs',
        logLevel: 'silent',
        metafile: true,
        outdir: folder.pathOf('in-memory'),
        outExtension: { '.js': '.cjs' },
        platform: 'node',
        write: false
    });

    return Object.fromEntries(Object.entries(metafile.outputs).map(([file, output]) => [basename(file),
                                                                                         Object.keys(output.inputs)]));
}

/**
 * @returns How often the message is among the messages.
 */
function countOf(messages: readonly string[], message: string): number {
    return messages.filter(current => current === message).length;
}

/**
 * Sends the client's notification that the files at the paths below the test folder changed.
 */
async function filesChanged(server: Client, type: FileChangeType, ...paths: string[]): Promise<void> {
    const changes = paths.map(path => ({ uri: fileUriOf(path), type }));
    await server.connection.sendNotification(DidChangeWatchedFilesNotification.type, { changes });
}

/**
 * @returns The URI of the file at the path below the test folder.
 */
function fileUriOf(path: string): string {
    return URI.file(folder.pathOf(path)).toString();
}

/**
 * @returns The ids of the registrations that watch the files of an installation.
 */
function installationRegistrationIdsOf(registrations: Registration[]): string[] {
    const isOfInstallations = (registration: Registration) => installationWatchersOf([registration]).length > 0;

    return registrations.filter(isOfInstallations).map(registration => registration.id);
}

/**
 * @returns The watchers of the registrations that watch the files of an installation, i.e. with a
 *   relative pattern.
 */
function installationWatchersOf(registrations: Registration[]): unknown[] {
    return registrations.filter(registration => registration.method === 'workspace/didChangeWatchedFiles')
                        .flatMap(registration => registration.registerOptions?.watchers ?? [])
                        .filter((watcher: { globPattern: unknown }) => typeof watcher.globPattern === 'object');
}

/**
 * Sends the client's notification that the jar `modules/r.jar` of the installation changed.
 *
 * @param name The name of the workspace folder. The installation is `<name>-home`.
 */
async function jarChanged(server: Client, name: string): Promise<void> {
    const jar = folder.pathOf(`${name}-home/modules/r.jar`);
    await server.connection.sendNotification(DidChangeWatchedFilesNotification.type, {
        changes: [{ uri: URI.file(jar).toString(), type: FileChangeType.Changed }]
    });
}

/**
 * Opens `test.dl` of the workspace folder in the client.
 *
 * @returns Its URI.
 */
async function openTestFile(server: Client, name: string): Promise<string> {
    return openTestFileWith(server, name, TEST_DL);
}

/**
 * Opens `test.dl` of the workspace folder in the client with the text.
 *
 * @returns Its URI.
 */
async function openTestFileWith(server: Client, name: string, text: string): Promise<string> {
    const uri = testFileUriOf(name);
    await server.connection.sendNotification(DidOpenTextDocumentNotification.type, {
        textDocument: { uri, languageId: 'definition-language', version: 1, text }
    });

    return uri;
}

/**
 * Sends the client's notification that an entry of `plugins/` of the installation changed.
 *
 * @param name The name of the workspace folder. The installation is `<name>-home`.
 * @param entry The name of the entry in `plugins/`.
 */
async function pluginEntryChanged(server: Client, name: string, entry: string, type: FileChangeType): Promise<void> {
    const path = folder.pathOf(`${name}-home/plugins/${entry}`);
    await server.connection.sendNotification(DidChangeWatchedFilesNotification.type, {
        changes: [{ uri: URI.file(path).toString(), type }]
    });
}

/**
 * How the test starts the server and how its client behaves.
 */
interface ServerOptions {
    /** The names of further workspace folders, whose files the test writes. */
    readonly otherWorkspaceFolders?: readonly string[];
    /** How many registrations of a watcher of the files of an installation the client rejects. */
    readonly rejectedInstallationRegistrations?: number;
    /**
     * How long the server waits for the answer to a request for settings, in milliseconds. If it is
     *   given, the server runs in the process of the test, otherwise the bundled server runs in a
     *   process of its own.
     */
    readonly settingsTimeout?: number;
    /** How many requests for the settings of the search path the client leaves unanswered. */
    readonly unansweredConfigurations?: number;
}

/**
 * Starts the server with a workspace folder of its own, which holds `test.dl`, and an installation
 *   of its own, whose jar holds `de.x.r` with the type `A`. The settings of the client are given
 *   before the server reads them.
 *
 * @param name The name of the workspace folder, e.g. `version`. The installation is `<name>-home`.
 * @param settings The settings of the workspace folder.
 * @returns The answer of the server to `initialize`.
 */
async function startServer(name: string,
                           settings: Record<string, unknown> = {},
                           options: ServerOptions = {}): Promise<InitializeResult> {
    await folder.writeJar(`${name}-home/modules/r.jar`, { 'de/x/r.dl': "module 'de.x.r' { type 'A' {} }" });
    folder.write({ [`${name}/test.dl`]: TEST_DL });
    const workspace = workspaceUriOf(name);
    const inProcess = options.settingsTimeout !== undefined;
    client = inProcess ? Client.inProcess(options.settingsTimeout) : Client.spawn(folder.pathOf('server/main.cjs'));
    client.settings.set(workspace, settings);
    client.rejectedInstallationRegistrations = options.rejectedInstallationRegistrations ?? 0;
    client.unansweredConfigurations = options.unansweredConfigurations ?? 0;
    const result = await client.connection.sendRequest(InitializeRequest.type, {
        // a server in the process of the test would watch its own process
        processId: inProcess ? null : process.pid,
        rootUri: workspace,
        workspaceFolders: [name, ...options.otherWorkspaceFolders ?? []].map(folderName => ({
            uri: workspaceUriOf(folderName),
            name: folderName
        })),
        capabilities: {
            workspace: {
                configuration: true,
                didChangeConfiguration: { dynamicRegistration: true },
                didChangeWatchedFiles: { dynamicRegistration: true, relativePatternSupport: true },
                workspaceFolders: true
            }
        }
    });
    await client.connection.sendNotification(InitializedNotification.type, {});

    return result;
}

/**
 * @returns The URIs of the symbols of the workspace with the name, once the names of the workspace
 *   are indexed.
 */
async function symbolUrisOf(server: Client, name: string): Promise<string[]> {
    const symbols = await server.workspaceSymbols(name);

    return symbols.filter(symbol => symbol.name === name)
                  .map(symbol => symbol.location.uri)
                  .toSorted();
}

/**
 * @returns The URI of `test.dl` of the workspace folder.
 */
function testFileUriOf(name: string): string {
    return URI.file(folder.pathOf(`${name}/test.dl`)).toString();
}

/**
 * Waits until the client has written the answers that the test released before, e.g. with
 *   {@link Client.holdNextConfiguration}, since the client writes an answer only in the microtasks
 *   after its release. A message that the test sends afterwards reaches the server after them.
 */
function untilAnswersWritten(): Promise<void> {
    return new Promise(resolve => setImmediate(resolve));
}

/**
 * @returns The URIs of the symbols of the workspace with the name, once there are some, none if
 *   there are none within {@link TIMEOUT}.
 */
async function waitForSymbolUris(server: Client, name: string): Promise<string[]> {
    const end = Date.now() + TIMEOUT;
    for(;;) {
        const uris = await symbolUrisOf(server, name);
        if(uris.length > 0 || Date.now() > end) {
            return uris;
        }

        await new Promise(resolve => setTimeout(resolve, 100));
    }
}

/**
 * @param home The path of the installation below the test folder.
 * @returns The watchers that the server registers for the installation: of its files and of the
 *   installation itself, in the folder that holds it.
 */
function watchersOfHome(home: string): unknown[] {
    const path = folder.pathOf(home);
    const parent = URI.file(dirname(path)).toString();

    return [
        { globPattern: { baseUri: URI.file(path).toString(), pattern: INSTALLATION_PATTERN } },
        { globPattern: { baseUri: parent, pattern: basename(path) } }
    ];
}

/**
 * @returns Whether the promise is settled within {@link SHUTDOWN_TIME}.
 */
async function withinShutdownTime(promise: Promise<unknown>): Promise<boolean> {
    let timer: NodeJS.Timeout | undefined;
    const timeout = new Promise<boolean>(resolve => timer = setTimeout(() => resolve(false), SHUTDOWN_TIME));
    const settled = promise.then(() => true, () => true);
    const result = await Promise.race([settled, timeout]);
    clearTimeout(timer);

    return result;
}

/**
 * @returns The URI of the workspace folder.
 */
function workspaceUriOf(name: string): string {
    return URI.file(folder.pathOf(name)).toString();
}

describe('given the language server', () => {
    test('the bundle has the licences of the bundled packages and their SBOM', () => {
        // given
        const sbomFile = folder.pathOf('server.cdx.json');

        // when
        const sbom = JSON.parse(readFileSync(sbomFile, 'utf-8')) as { components: { name: string, purl: string }[] };
        const names = sbom.components.map(component => component.name);
        const licence = readFileSync(folder.pathOf('server/licenses/langium.txt'), 'utf-8');

        // then
        expect(names).toContain('langium');
        expect(names).toContain('vscode-languageserver');
        expect(names.filter(name => name.startsWith('@evoal/'))).toEqual([]);
        expect(names.every(name => existsSync(folder.pathOf(`server/licenses/${name}.txt`)))).toBe(true);
        expect(licence).toMatch(/^Package: langium\nVersion: 4\.5\.0\nLicence: MIT\n\n/);
    });

    test('the bundle has evoal-lang next to the server, and the SBOM has the packages of the export', () => {
        // when
        const sbomText = readFileSync(folder.pathOf('server.cdx.json'), 'utf-8');
        const sbom = JSON.parse(sbomText) as { components: { name: string }[] };
        const names = sbom.components.map(component => component.name);

        // then
        expect(existsSync(folder.pathOf('server/evoal-lang.cjs'))).toBe(true);
        expect(names).toContain('@typemf/xmi');
        expect(names).toContain('@xmldom/xmldom');
    });

    test('the server does not contain the export of the models, only evoal-lang does', async () => {
        // when
        const server = readFileSync(folder.pathOf('server/main.cjs'), 'utf-8');
        const inputs = await bundledInputs();

        // then
        expect(server).toContain('is not allowed in');
        expect(server).not.toContain('http://www.omg.org/XMI');
        expect(server).not.toContain('links into a file that is not exported');
        expect(inputs['main.cjs'].filter(input => EXPORT_FILE.test(input))).toEqual([]);
        expect(inputs['evoal-lang.cjs'].filter(input => EXPORT_FILE.test(input))).not.toEqual([]);
    }, TIMEOUT);

    test('it reports its version, has no rename and offers the code actions of their kinds', async () => {
        // when
        const initializeResult = await startServer('version');
        const logMessages = await client!.waitForLog(messages => messages.includes(`${SERVER_NAME} ${VERSION}`));

        // then
        expect(initializeResult.serverInfo).toEqual({ name: SERVER_NAME, version: VERSION });
        expect(initializeResult.capabilities.renameProvider).toBeUndefined();
        expect(initializeResult.capabilities.completionProvider).toBeDefined();
        expect(initializeResult.capabilities.codeActionProvider).toEqual({ codeActionKinds: [ADD_MEMORY_MODEL_KIND] });
        expect(logMessages).toContain(`${SERVER_NAME} ${VERSION}`);
    }, 2 * TIMEOUT);

    test('the import is found after the settings change and the names link after the jar is replaced', async () => {
        // given
        await startServer('change');
        const server = client!;
        const uri = await openTestFile(server, 'change');
        const home = folder.pathOf('change-home');
        const withoutHome = await server.waitForDiagnostics(uri, messages => messages.length > 0);

        // when
        server.settings.set(workspaceUriOf('change'), { 'evoal.home': home });
        await server.connection.sendNotification(DidChangeConfigurationNotification.type, { settings: null });
        const withHome = await server.waitForDiagnostics(uri, messages => !messages.some(isNotFound));
        await folder.writeJar('change-home/modules/r.jar', { 'de/x/r.dl': "module 'de.x.r' { type 'B' {} }" });
        await jarChanged(server, 'change');
        const withNewJar = await server.waitForDiagnostics(uri, messages => messages.length === 0);

        // then
        expect(withoutHome).toContain("The module 'de.x.r' is not found: the search path has no file de/x/r.dl.");
        expect(withHome).toHaveLength(1);
        expect(withHome[0]).toMatch(/'B'/);
        expect(withNewJar).toEqual([]);
        expect(server.logMessages.filter(isSettingsChanged)).toHaveLength(1);
        expect(server.logMessages).toContain(JAR_CHANGED);
    }, 4 * TIMEOUT);

    test('a change of the section evoal that leaves the search path as it is builds nothing again', async () => {
        // given
        await startServer('unchanged', { 'evoal.home': folder.pathOf('unchanged-home') });
        const server = client!;
        // as vscode-languageclient does when the server registers the section
        await server.connection.sendNotification(DidChangeConfigurationNotification.type, { settings: null });
        const uri = await openTestFile(server, 'unchanged');
        await server.waitForDiagnostics(uri, messages => messages.length === 1);

        // when
        await server.connection.sendNotification(DidChangeConfigurationNotification.type, {
            settings: { evoal: { logging: 'DEBUG' } }
        });
        server.settings.set(workspaceUriOf('unchanged'), {
            'evoal.home': folder.pathOf('unchanged-home'),
            'evoal.search-path.folders': ['lib']
        });
        await server.connection.sendNotification(DidChangeConfigurationNotification.type, { settings: null });
        const logMessages = await server.waitForLog(messages => messages.some(isSettingsChanged));

        // then
        expect(logMessages.filter(isSettingsChanged)).toHaveLength(1);
        expect(server.configurationRequests.length).toBeGreaterThanOrEqual(4);
    }, 3 * TIMEOUT);

    test('a relative home counts as not set and is reported to the client', async () => {
        // when
        await startServer('relative', { 'evoal.home': 'bin/evoal' });
        const mentionsHome = (messages: string[]) => messages.some(message => message.includes('evoal.home'));
        const logMessages = await client!.waitForLog(mentionsHome);

        // then
        expect(logMessages).toContain("The setting evoal.home 'bin/evoal' is a relative path and counts as not set. "
                                      + 'Give an absolute path or one that starts with ~.');
        expect(installationWatchersOf(client!.registrations)).toEqual([]);
    }, 2 * TIMEOUT);

    test('the settings are read for the workspace folder and outside it', async () => {
        // given
        await startServer('settings');
        const workspace = workspaceUriOf('settings');

        // when
        const uri = await openTestFile(client!, 'settings');
        await client!.waitForDiagnostics(uri, messages => messages.length > 0);
        const requests = client!.configurationRequests;
        const [items] = requests.filter(request => request.some(item => item.section === 'evoal.home'));

        // then
        expect(items).toEqual([workspace, undefined].flatMap(scopeUri => [
            'evoal.home',
            'evoal.search-path.folders',
            'evoal.search-path.ignore-root',
            'evoal.search-path.main-file-directory'
        ].map(section => ({ scopeUri, section }))));
    }, 2 * TIMEOUT);

    test('the server registers for the section evoal and for the files of the installation', async () => {
        // given
        await startServer('registrations', { 'evoal.home': folder.pathOf('registrations-home') });
        const server = client!;
        const uri = await openTestFile(server, 'registrations');

        // when
        await server.waitForDiagnostics(uri, messages => messages.length === 1);
        const method = DidChangeConfigurationNotification.method;
        const sections = server.registrations.filter(registration => registration.method === method)
                                             .flatMap(registration => [registration.registerOptions?.section].flat());
        const installationWatchers = installationWatchersOf(server.registrations);

        // then
        expect(sections).toContain('evoal');
        expect(installationWatchers).toEqual(watchersOfHome('registrations-home'));
    }, 2 * TIMEOUT);

    test('a rejected watcher of the installations is registered again with the next definition source', async () => {
        // given
        const settings = { 'evoal.home': folder.pathOf('retry-home') };
        await startServer('retry', settings, { rejectedInstallationRegistrations: 1 });
        const server = client!;
        await server.waitForLog(messages => messages.some(message => message.startsWith(INSTALLATIONS_NOT_WATCHED)));

        // when
        await jarChanged(server, 'retry');
        const installationWatchers = await server.waitForInstallationWatchers();

        // then
        expect(installationWatchers).toEqual(watchersOfHome('retry-home'));
        expect(server.logMessages).toContain(JAR_CHANGED);
    }, 2 * TIMEOUT);

    test('an added or deleted plugin folder builds the definition source again, other entries do not', async () => {
        // given
        const coffee = { 'de/x/coffee.dl': "module 'de.x.coffee' { type 'C' {} }" };
        await folder.writeJar('plugin-folders-build/coffee/coffee.jar', coffee);
        folder.write({ 'plugin-folders-home/plugins/plain/README': 'a plugin folder without jars' });
        await startServer('plugin-folders', { 'evoal.home': folder.pathOf('plugin-folders-home') });
        const server = client!;
        const text = "import \"definitions\" from 'de.x.coffee'; module 'test' { type 'T' extends 'C' {} }";
        const uri = await openTestFileWith(server, 'plugin-folders', text);
        const before = await server.waitForDiagnostics(uri, messages => messages.some(isNotFound));

        // when
        folder.write({
            'plugin-folders-home/plugins/README': 'no plugin',
            'plugin-folders-home/plugins/x.jar': 'no plugin'
        });
        await pluginEntryChanged(server, 'plugin-folders', 'README', FileChangeType.Created);
        await pluginEntryChanged(server, 'plugin-folders', 'x.jar', FileChangeType.Created);
        await pluginEntryChanged(server, 'plugin-folders', 'gone', FileChangeType.Deleted);
        // as some watchers report a folder when a file inside it changes
        await pluginEntryChanged(server, 'plugin-folders', 'plain', FileChangeType.Changed);
        folder.linkFolder('plugin-folders-home/plugins/.old-coffee', 'plugin-folders-build/coffee');
        await pluginEntryChanged(server, 'plugin-folders', '.old-coffee', FileChangeType.Created);
        folder.linkFolder('plugin-folders-home/plugins/coffee', 'plugin-folders-build/coffee');
        await pluginEntryChanged(server, 'plugin-folders', 'coffee', FileChangeType.Created);
        const added = await server.waitForDiagnostics(uri, messages => messages.length === 0);
        folder.delete('plugin-folders-home/plugins/coffee');
        await pluginEntryChanged(server, 'plugin-folders', 'coffee', FileChangeType.Deleted);
        const deleted = await server.waitForDiagnostics(uri, messages => messages.some(isNotFound));

        // then
        expect(before).toContain("The module 'de.x.coffee' is not found: the search path has no file de/x/coffee.dl.");
        expect(added).toEqual([]);
        expect(deleted).toEqual(before);
        expect(server.logMessages.filter(message => message === PLUGIN_FOLDER_CHANGED)).toHaveLength(2);
        expect(server.logMessages).not.toContain(JAR_CHANGED);
    }, 4 * TIMEOUT);

    test('a jar rebuilt at the real path of a linked plugin folder builds the definition source again', async () => {
        // given
        const typeC = { 'de/x/coffee.dl': "module 'de.x.coffee' { type 'C' {} }" };
        const typeD = { 'de/x/coffee.dl': "module 'de.x.coffee' { type 'D' {} }" };
        await folder.writeJar('real-jar-build/coffee/coffee.jar', typeC);
        await folder.writeJar('real-jar-elsewhere/coffee.jar', typeD);
        folder.linkFolder('real-jar-home/plugins/coffee', 'real-jar-build/coffee');
        await startServer('real-jar', { 'evoal.home': folder.pathOf('real-jar-home') });
        const server = client!;
        const text = "import \"definitions\" from 'de.x.coffee'; module 'test' { type 'T' extends 'D' {} }";
        const uri = await openTestFileWith(server, 'real-jar', text);
        const before = await server.waitForDiagnostics(uri, messages => messages.length === 1);
        const jarChanges = (count: number) => (messages: string[]) => countOf(messages, JAR_CHANGED) === count;

        // when
        await filesChanged(server, FileChangeType.Changed, 'real-jar-elsewhere/coffee.jar');
        await folder.writeJar('real-jar-build/coffee/coffee.jar', typeD);
        // as Langium's watcher of the workspace reports it, if the build folder is in a workspace folder
        await filesChanged(server, FileChangeType.Changed, 'real-jar-build/coffee/coffee.jar');
        const rebuilt = await server.waitForDiagnostics(uri, messages => messages.length === 0);
        // as some watchers report a folder when a file inside it changes
        await filesChanged(server, FileChangeType.Changed, 'real-jar-build/coffee');
        await folder.writeJar('real-jar-build/coffee/coffee-1.1.jar', {});
        await filesChanged(server, FileChangeType.Created, 'real-jar-build/coffee/coffee-1.1.jar');
        await server.waitForLog(jarChanges(2));
        folder.linkFolder('real-jar-alias', 'real-jar-build/coffee');
        await filesChanged(server, FileChangeType.Changed, 'real-jar-alias/coffee.jar');
        await server.waitForLog(jarChanges(3));
        rmSync(folder.pathOf('real-jar-build/coffee'), { recursive: true });
        await filesChanged(server, FileChangeType.Deleted, 'real-jar-build/coffee');
        // the reload before can already miss the deleted jar, the diagnostics of an edit come after both reloads
        await server.connection.sendNotification(DidChangeTextDocumentNotification.type, {
            textDocument: { uri, version: 2 },
            contentChanges: [{ text: text.replace("'D'", "'E'") }]
        });
        const isOfEdit = (message: string) => message.includes("'E'");
        const deleted = await server.waitForDiagnostics(uri, messages => messages.some(isOfEdit));

        // then
        expect(before[0]).toMatch(/'D'/);
        expect(rebuilt).toEqual([]);
        expect(deleted).toContain("The module 'de.x.coffee' is not found: the search path has no file de/x/coffee.dl.");
        expect(countOf(server.logMessages, JAR_CHANGED)).toBe(3);
        expect(countOf(server.logMessages, PLUGIN_FOLDER_CHANGED)).toBe(1);
    }, 4 * TIMEOUT);

    test('paths through a link count by their real paths, also a deleted folder above a jar folder', async context => {
        // given
        await folder.writeJar('linked-jar-build/coffee/target/coffee.jar', {
            'de/x/coffee.dl': "module 'de.x.coffee' { type 'C' {} }"
        });
        await folder.writeJar('linked-jar-build/m/target/m.jar', {});
        await folder.writeJar('linked-jar-build/n/target/n.jar', {});
        folder.write({ 'linked-jar-build/other/README': '' });
        folder.linkFolder('linked-jar-home/plugins/coffee', 'linked-jar-build/coffee/target');
        // Windows allows links to files only with rights or in the developer mode
        const linkedJar = folder.linkFile('linked-jar-home/modules/m.jar', 'linked-jar-build/m/target/m.jar');
        context.skip(!linkedJar, 'links to files are not allowed');
        folder.linkFile('linked-jar-home/modules/n.jar', 'linked-jar-build/n/target/n.jar');
        // the workspace, the installation and the build folders are reached through a link to the test folder
        folder.linkFolder('linked-jar-root', '.');
        const name = 'linked-jar-root/linked-jar';
        await startServer(name, { 'evoal.home': folder.pathOf('linked-jar-root/linked-jar-home') });
        const server = client!;
        // only the type is missing once the import is found
        const text = "import \"definitions\" from 'de.x.coffee'; module 'test' { type 'T' extends 'D' {} }";
        const uri = await openTestFileWith(server, name, text);
        await server.waitForDiagnostics(uri, messages => messages.length === 1 && !messages.some(isNotFound));
        const folderChanges = (total: number) => (log: string[]) => countOf(log, PLUGIN_FOLDER_CHANGED) === total;

        // when
        await filesChanged(server, FileChangeType.Created, 'linked-jar-root/linked-jar-build/coffee/target');
        await server.waitForLog(folderChanges(1));
        rmSync(folder.pathOf('linked-jar-build/other'), { recursive: true });
        await filesChanged(server, FileChangeType.Deleted, 'linked-jar-root/linked-jar-build/other');
        folder.delete('linked-jar-build/n/target/n.jar');
        await filesChanged(server, FileChangeType.Deleted, 'linked-jar-root/linked-jar-build/n/target/n.jar');
        await server.waitForLog(messages => countOf(messages, JAR_CHANGED) === 1);
        // as clients report only the topmost folder of a deleted tree
        rmSync(folder.pathOf('linked-jar-build/m'), { recursive: true });
        await filesChanged(server, FileChangeType.Deleted, 'linked-jar-root/linked-jar-build/m');
        await server.waitForLog(folderChanges(2));
        rmSync(folder.pathOf('linked-jar-build/coffee'), { recursive: true });
        await filesChanged(server, FileChangeType.Deleted, 'linked-jar-root/linked-jar-build/coffee');
        // the reload before can already miss the deleted jar, the diagnostics of an edit come after both reloads
        await server.connection.sendNotification(DidChangeTextDocumentNotification.type, {
            textDocument: { uri, version: 2 },
            contentChanges: [{ text: text.replace("'D'", "'E'") }]
        });
        const isOfEdit = (message: string) => message.includes("'E'");
        const deleted = await server.waitForDiagnostics(uri, messages => messages.some(isOfEdit));

        // then
        expect(deleted).toContain("The module 'de.x.coffee' is not found: the search path has no file de/x/coffee.dl.");
        expect(countOf(server.logMessages, JAR_CHANGED)).toBe(1);
        expect(countOf(server.logMessages, PLUGIN_FOLDER_CHANGED)).toBe(3);
    }, 4 * TIMEOUT);

    test('the created target of a link that points to nothing builds the definition source again', async context => {
        // given
        const typeC = { 'de/x/coffee.dl': "module 'de.x.coffee' { type 'C' {} }" };
        folder.write({ 'pending-build/coffee/README': '' });
        folder.linkFolder('pending-home/plugins/coffee', 'pending-build/coffee/target');
        folder.linkFolder('pending-home/plugins/tea', 'pending-build/tea/target');
        // Windows allows links to files only with rights or in the developer mode
        const linkedJar = folder.linkFile('pending-home/modules/m.jar', 'pending-build/m/target/m.jar');
        context.skip(!linkedJar, 'links to files are not allowed');
        // the workspace, the installation and the build folders are reached through a link to the test folder
        folder.linkFolder('pending-root', '.');
        const name = 'pending-root/pending';
        await startServer(name, { 'evoal.home': folder.pathOf('pending-root/pending-home') });
        const server = client!;
        // only the type is missing once the import is found
        const text = "import \"definitions\" from 'de.x.coffee'; module 'test' { type 'T' extends 'D' {} }";
        const uri = await openTestFileWith(server, name, text);
        const isFound = (messages: string[]) => messages.length === 1 && !messages.some(isNotFound);
        const missingAtStart = await server.waitForDiagnostics(uri, messages => messages.some(isNotFound));
        const targetCreations = (total: number) => (log: string[]) => countOf(log, LINK_TARGET_CREATED) === total;

        // when
        folder.write({ 'pending-build/other/README': '' });
        await filesChanged(server, FileChangeType.Created, 'pending-root/pending-build/other');
        // the target itself
        folder.write({ 'pending-build/coffee/target/README': '' });
        await filesChanged(server, FileChangeType.Created, 'pending-root/pending-build/coffee/target');
        await server.waitForLog(targetCreations(1));
        await folder.writeJar('pending-build/coffee/target/coffee.jar', typeC);
        await filesChanged(server, FileChangeType.Created, 'pending-root/pending-build/coffee/target/coffee.jar');
        const found = await server.waitForDiagnostics(uri, isFound);
        // a folder above the target, as clients report only the topmost folder of a created tree
        folder.write({ 'pending-build/m/README': '' });
        await filesChanged(server, FileChangeType.Created, 'pending-root/pending-build/m');
        await server.waitForLog(targetCreations(2));
        // a file below the target
        await folder.writeJar('pending-build/tea/target/tea.jar', {});
        await filesChanged(server, FileChangeType.Created, 'pending-root/pending-build/tea/target/tea.jar');
        await server.waitForLog(targetCreations(3));
        // mvn clean package
        rmSync(folder.pathOf('pending-build/coffee/target'), { recursive: true });
        await filesChanged(server, FileChangeType.Deleted, 'pending-root/pending-build/coffee/target');
        const cleaned = await server.waitForDiagnostics(uri, messages => messages.some(isNotFound));
        // the reload before can already miss the deleted jar, so wait for the one of the deletion before the rebuild
        await server.waitForLog(messages => countOf(messages, PLUGIN_FOLDER_CHANGED) === 1);
        await folder.writeJar('pending-build/coffee/target/coffee.jar', typeC);
        await filesChanged(server, FileChangeType.Created, 'pending-root/pending-build/coffee/target');
        const rebuilt = await server.waitForDiagnostics(uri, isFound);

        // then
        expect(missingAtStart.some(isNotFound)).toBe(true);
        expect(found[0]).toMatch(/'D'/);
        expect(cleaned.some(isNotFound)).toBe(true);
        expect(rebuilt[0]).toMatch(/'D'/);
        expect(countOf(server.logMessages, LINK_TARGET_CREATED)).toBe(4);
        expect(countOf(server.logMessages, JAR_CHANGED)).toBe(1);
        expect(countOf(server.logMessages, PLUGIN_FOLDER_CHANGED)).toBe(1);
    }, 4 * TIMEOUT);

    test('a modules/ link to nothing counts when its target is created, so does a link pointed elsewhere', async () => {
        // given
        const typeC = { 'de/x/core.dl': "module 'de.x.core' { type 'C' {} }" };
        const typeD = { 'de/x/core.dl': "module 'de.x.core' { type 'D' {} }" };
        folder.write({ 'modules-link-build/README': '' });
        folder.linkFolder('modules-link-install/modules', 'modules-link-build/evoal/modules');
        // the workspace, the installation and the build folders are reached through a link to the test folder
        folder.linkFolder('modules-link-root', '.');
        const name = 'modules-link-root/modules-link';
        await startServer(name, { 'evoal.home': folder.pathOf('modules-link-root/modules-link-install') });
        const server = client!;
        // only the type is missing once the import is found
        const text = "import \"definitions\" from 'de.x.core'; module 'test' { type 'T' extends 'D' {} }";
        const uri = await openTestFileWith(server, name, text);
        const isFound = (messages: string[]) => messages.length === 1 && !messages.some(isNotFound);
        const missingAtStart = await server.waitForDiagnostics(uri, messages => messages.some(isNotFound));

        // when
        // as a script that deletes and builds the installation of a workspace folder again
        await folder.writeJar('modules-link-build/evoal/modules/core.jar', typeC);
        await filesChanged(server, FileChangeType.Created, 'modules-link-root/modules-link-build/evoal');
        const found = await server.waitForDiagnostics(uri, isFound);
        rmSync(folder.pathOf('modules-link-build/evoal'), { recursive: true });
        await filesChanged(server, FileChangeType.Deleted, 'modules-link-root/modules-link-build/evoal');
        const deleted = await server.waitForDiagnostics(uri, messages => messages.some(isNotFound));
        await folder.writeJar('modules-link-build/evoal/modules/core.jar', typeC);
        await filesChanged(server, FileChangeType.Created, 'modules-link-root/modules-link-build/evoal');
        const rebuilt = await server.waitForDiagnostics(uri, isFound);
        // as ln -sfn points the link elsewhere
        await folder.writeJar('modules-link-build/other/modules/core.jar', typeD);
        rmSync(folder.pathOf('modules-link-install/modules'));
        folder.linkFolder('modules-link-install/modules', 'modules-link-build/other/modules');
        await filesChanged(server, FileChangeType.Changed, 'modules-link-root/modules-link-install/modules');
        const pointedElsewhere = await server.waitForDiagnostics(uri, messages => messages.length === 0);

        // then
        expect(missingAtStart.some(isNotFound)).toBe(true);
        expect(found[0]).toMatch(/'D'/);
        expect(deleted.some(isNotFound)).toBe(true);
        expect(rebuilt[0]).toMatch(/'D'/);
        expect(pointedElsewhere).toEqual([]);
        expect(countOf(server.logMessages, LINK_TARGET_CREATED)).toBe(2);
        expect(countOf(server.logMessages, PLUGIN_FOLDER_CHANGED)).toBe(1);
        expect(countOf(server.logMessages, INSTALLATION_FOLDER_CHANGED)).toBe(1);
    }, 4 * TIMEOUT);

    test('an installation that is a link to nothing counts when its target is created', async () => {
        // given
        folder.write({ 'home-link-build/README': '' });
        folder.linkFolder('home-link-install', 'home-link-build/home');
        // the workspace, the installation and the build folders are reached through a link to the test folder
        folder.linkFolder('home-link-root', '.');
        const name = 'home-link-root/home-link';
        await startServer(name, { 'evoal.home': folder.pathOf('home-link-root/home-link-install') });
        const server = client!;
        // only the type is missing once the import is found
        const text = "import \"definitions\" from 'de.x.core'; module 'test' { type 'T' extends 'D' {} }";
        const uri = await openTestFileWith(server, name, text);
        await server.waitForDiagnostics(uri, messages => messages.some(isNotFound));
        await server.waitForInstallationWatchers();
        const firstIds = installationRegistrationIdsOf(server.registrations);

        // when
        await folder.writeJar('home-link-build/home/modules/core.jar', {
            'de/x/core.dl': "module 'de.x.core' { type 'C' {} }"
        });
        await filesChanged(server, FileChangeType.Created, 'home-link-root/home-link-build/home');
        const isFound = (messages: string[]) => messages.length === 1 && !messages.some(isNotFound);
        const found = await server.waitForDiagnostics(uri, isFound);
        // as a client may not watch a folder that does not exist
        const registeredAgain = await server.waitForInstallationWatchers(4);
        const removed = await server.waitForUnregistrations(firstIds);

        // then
        const homeWatchers = watchersOfHome('home-link-root/home-link-install');
        expect(found[0]).toMatch(/'D'/);
        expect(countOf(server.logMessages, LINK_TARGET_CREATED)).toBe(1);
        expect(registeredAgain).toEqual([...homeWatchers, ...homeWatchers]);
        expect(removed.map(unregistration => unregistration.id)).toEqual(firstIds);
    }, 3 * TIMEOUT);

    test('an installation that is a link pointed to another installation counts', async () => {
        // given
        await folder.writeJar('home-a/modules/core.jar', { 'de/x/core.dl': "module 'de.x.core' { type 'C' {} }" });
        await folder.writeJar('home-b/modules/core.jar', { 'de/x/core.dl': "module 'de.x.core' { type 'D' {} }" });
        folder.linkFolder('repointed-home', 'home-a');
        await startServer('repointed', { 'evoal.home': folder.pathOf('repointed-home') });
        const server = client!;
        const text = "import \"definitions\" from 'de.x.core'; module 'test' { type 'T' extends 'D' {} }";
        const uri = await openTestFileWith(server, 'repointed', text);
        const isFound = (messages: string[]) => messages.length === 1 && !messages.some(isNotFound);
        const before = await server.waitForDiagnostics(uri, isFound);
        const installationWatchers = await server.waitForInstallationWatchers();
        const firstIds = installationRegistrationIdsOf(server.registrations);

        // when
        // as ln -sfn points the link to another installation
        rmSync(folder.pathOf('repointed-home'));
        folder.linkFolder('repointed-home', 'home-b');
        await filesChanged(server, FileChangeType.Changed, 'repointed-home');
        const after = await server.waitForDiagnostics(uri, messages => messages.length === 0);
        // as a client that resolves the base of a watcher once still watches home-a
        const registeredAgain = await server.waitForInstallationWatchers(4);
        const removed = await server.waitForUnregistrations(firstIds);

        // then
        expect(before[0]).toMatch(/'D'/);
        expect(installationWatchers).toEqual(watchersOfHome('repointed-home'));
        expect(after).toEqual([]);
        expect(registeredAgain).toEqual([...watchersOfHome('repointed-home'), ...watchersOfHome('repointed-home')]);
        expect(removed.map(unregistration => unregistration.id)).toEqual(firstIds);
        expect(countOf(server.logMessages, HOME_CHANGED)).toBe(1);
    }, 3 * TIMEOUT);

    test('a plugin link to nothing that is created while the server runs counts, its target later too', async () => {
        // given
        folder.write({ 'late-plugin-home/plugins/README': '', 'late-plugin-build/README': '' });
        await startServer('late-plugin', { 'evoal.home': folder.pathOf('late-plugin-home') });
        const server = client!;
        const text = "import \"definitions\" from 'de.x.tea'; module 'test' { type 'T' extends 'D' {} }";
        const uri = await openTestFileWith(server, 'late-plugin', text);
        await server.waitForDiagnostics(uri, messages => messages.some(isNotFound));

        // when
        // linked before mvn package builds the plugin
        folder.linkFolder('late-plugin-home/plugins/tea', 'late-plugin-build/tea/target');
        await filesChanged(server, FileChangeType.Created, 'late-plugin-home/plugins/tea');
        await server.waitForLog(messages => countOf(messages, PLUGIN_FOLDER_CHANGED) === 1);
        await folder.writeJar('late-plugin-build/tea/target/tea.jar', {
            'de/x/tea.dl': "module 'de.x.tea' { type 'C' {} }"
        });
        await filesChanged(server, FileChangeType.Created, 'late-plugin-build/tea');
        const isFound = (messages: string[]) => messages.length === 1 && !messages.some(isNotFound);
        const found = await server.waitForDiagnostics(uri, isFound);

        // then
        expect(found[0]).toMatch(/'D'/);
        expect(countOf(server.logMessages, LINK_TARGET_CREATED)).toBe(1);
    }, 3 * TIMEOUT);

    test('a plugin folder copied into the real folder of a linked plugins/ counts, other entries do not', async () => {
        // given
        folder.write({ 'linked-plugins/shared-plugins/README': '' });
        folder.linkFolder('linked-plugins-home/plugins', 'linked-plugins/shared-plugins');
        await startServer('linked-plugins', { 'evoal.home': folder.pathOf('linked-plugins-home') });
        const server = client!;
        const text = "import \"definitions\" from 'de.x.coffee'; module 'test' { type 'T' extends 'D' {} }";
        const uri = await openTestFileWith(server, 'linked-plugins', text);
        const isFound = (messages: string[]) => messages.length === 1 && !messages.some(isNotFound);
        await server.waitForDiagnostics(uri, messages => messages.some(isNotFound));

        // when
        folder.write({
            'linked-plugins/shared-plugins/.old/README': '',
            'linked-plugins/shared-plugins/plain/README': ''
        });
        await filesChanged(server, FileChangeType.Created, 'linked-plugins/shared-plugins/.old');
        // as some watchers report a folder when a file inside it changes
        await filesChanged(server, FileChangeType.Changed, 'linked-plugins/shared-plugins/plain');
        // as cp -r reports the copied plugin folder
        await folder.writeJar('linked-plugins/shared-plugins/coffee/coffee.jar', {
            'de/x/coffee.dl': "module 'de.x.coffee' { type 'C' {} }"
        });
        await filesChanged(server, FileChangeType.Created, 'linked-plugins/shared-plugins/coffee');
        const found = await server.waitForDiagnostics(uri, isFound);
        rmSync(folder.pathOf('linked-plugins/shared-plugins/coffee'), { recursive: true });
        await filesChanged(server, FileChangeType.Deleted, 'linked-plugins/shared-plugins/coffee');
        const deleted = await server.waitForDiagnostics(uri, messages => messages.some(isNotFound));

        // then
        expect(found[0]).toMatch(/'D'/);
        expect(deleted.some(isNotFound)).toBe(true);
        expect(countOf(server.logMessages, PLUGIN_FOLDER_CHANGED)).toBe(2);
    }, 3 * TIMEOUT);

    test('a plugin link deleted from the real folder of a linked plugins/ counts', async () => {
        // given
        await folder.writeJar('plugin-link/coffee/target/coffee/coffee.jar', {
            'de/x/coffee.dl': "module 'de.x.coffee' { type 'C' {} }"
        });
        folder.linkFolder('plugin-link/shared-plugins/coffee', 'plugin-link/coffee/target/coffee');
        folder.linkFolder('plugin-link-home/plugins', 'plugin-link/shared-plugins');
        await startServer('plugin-link', { 'evoal.home': folder.pathOf('plugin-link-home') });
        const server = client!;
        const text = "import \"definitions\" from 'de.x.coffee'; module 'test' { type 'T' extends 'D' {} }";
        const uri = await openTestFileWith(server, 'plugin-link', text);
        const isFound = (messages: string[]) => messages.length === 1 && !messages.some(isNotFound);
        const found = await server.waitForDiagnostics(uri, isFound);

        // when
        // as the client reports the deleted link, which is neither a folder nor a link any more
        rmSync(folder.pathOf('plugin-link/shared-plugins/coffee'));
        await filesChanged(server, FileChangeType.Deleted, 'plugin-link/shared-plugins/coffee');
        await server.waitForLog(messages => countOf(messages, PLUGIN_FOLDER_CHANGED) === 1);
        const deleted = await server.waitForDiagnostics(uri, messages => messages.some(isNotFound));

        // then
        expect(found[0]).toMatch(/'D'/);
        expect(deleted).toContain("The module 'de.x.coffee' is not found: the search path has no file de/x/coffee.dl.");
        expect(countOf(server.logMessages, PLUGIN_FOLDER_CHANGED)).toBe(1);
    }, 3 * TIMEOUT);

    test('the watcher of the installation itself has a normalised folder and an escaped name', async () => {
        // given
        const home = folder.pathOf('glob[2027]-home');

        // when
        await startServer('glob[2027]', { 'evoal.home': `${home}${sep}.` });
        const server = client!;
        const installationWatchers = await server.waitForInstallationWatchers();
        await filesChanged(server, FileChangeType.Created, 'glob[2027]-home');
        await server.waitForLog(messages => messages.includes(HOME_CHANGED));

        // then
        expect(installationWatchers).toEqual([
            { globPattern: { baseUri: URI.file(home).toString(), pattern: INSTALLATION_PATTERN } },
            { globPattern: { baseUri: URI.file(dirname(home)).toString(), pattern: 'glob[[]2027]-home' } }
        ]);
    }, 2 * TIMEOUT);

    test('files that the watcher of an installation outside the workspace reports are not read', async () => {
        // given
        await folder.writeJar('outside-files-build/coffee/coffee.jar', {
            'de/x/coffee.dl': "module 'de.x.coffee' { type 'C' {} }"
        });
        folder.write({ 'outside-files-build/coffee/notes.dl': "module 'linkednotes' { type 'N' {} }" });
        await startServer('outside-files', { 'evoal.home': folder.pathOf('outside-files-home') });
        const server = client!;
        const text = "import \"definitions\" from 'de.x.coffee'; module 'test' { type 'T' extends 'C' {} }";
        const uri = await openTestFileWith(server, 'outside-files', text);
        await server.waitForDiagnostics(uri, messages => messages.some(isNotFound));

        // when
        folder.linkFolder('outside-files-home/plugins/coffee', 'outside-files-build/coffee');
        folder.write({ 'outside-files-home/plugins/notes.dl': "module 'pluginnotes' { type 'P' {} }" });
        await filesChanged(server, FileChangeType.Created, 'outside-files-home/plugins/coffee',
                           'outside-files-home/plugins/notes.dl');
        await server.waitForDiagnostics(uri, messages => messages.length === 0);
        // an edit is built after the update for the created files
        await server.connection.sendNotification(DidChangeTextDocumentNotification.type, {
            textDocument: { uri, version: 2 },
            contentChanges: [{ text: text.replace("'C'", "'Cx'") }]
        });
        await server.waitForDiagnostics(uri, messages => messages.some(message => message.includes("'Cx'")));
        const linkedNotes = await symbolUrisOf(server, 'linkednotes.N');
        const pluginNotes = await symbolUrisOf(server, 'pluginnotes.P');

        // then
        expect(linkedNotes).toEqual([]);
        expect(pluginNotes).toEqual([]);
    }, 3 * TIMEOUT);

    test('a jar link at which a run stops is named in the log, one that points to nothing is not', async () => {
        // given
        await folder.writeJar('warnings-home/plugins/p/p.jar', {});
        folder.linkFolder('warnings-home/plugins/p/cyclic.jar', 'warnings-home/plugins/p/cyclic.jar');
        folder.linkFolder('warnings-home/plugins/p/broken.jar', 'warnings-home/plugins/p/missing.jar');
        const cyclicJar = folder.pathOf('warnings-home/plugins/p/cyclic.jar');
        const warning = `The jar ${cyclicJar} is a symbolic link that cannot be followed (ELOOP) and is left out. `
                        + 'A run stops at it.';

        // when
        await startServer('warnings', { 'evoal.home': folder.pathOf('warnings-home') });
        const logMessages = await client!.waitForLog(messages => messages.includes(warning));

        // then
        expect(logMessages.filter(message => message.startsWith('The jar '))).toEqual([warning]);
    }, 2 * TIMEOUT);

    test('the same problems of an installation are logged once, again after a change of the settings', async () => {
        // given
        await folder.writeJar('repeated-home/plugins/p/p.jar', {});
        folder.linkFolder('repeated-home/plugins/p/cyclic.jar', 'repeated-home/plugins/p/cyclic.jar');
        const cyclicJar = folder.pathOf('repeated-home/plugins/p/cyclic.jar');
        const warning = `The jar ${cyclicJar} is a symbolic link that cannot be followed (ELOOP) and is left out. `
                        + 'A run stops at it.';
        const settings = { 'evoal.home': folder.pathOf('repeated-home') };
        await startServer('repeated', settings);
        const server = client!;
        const uri = await openTestFile(server, 'repeated');
        await server.waitForLog(messages => messages.includes(warning));

        // when
        await jarChanged(server, 'repeated');
        await server.waitForLog(messages => countOf(messages, JAR_CHANGED) === 1);
        await jarChanged(server, 'repeated');
        await server.waitForLog(messages => countOf(messages, JAR_CHANGED) === 2);
        server.settings.set(workspaceUriOf('repeated'), { ...settings, 'evoal.search-path.ignore-root': true });
        await server.connection.sendNotification(DidChangeConfigurationNotification.type, { settings: null });
        await server.waitForLog(messages => messages.some(isSettingsChanged));
        // the diagnostics of an edit come after the warnings of the reloads before it
        await server.connection.sendNotification(DidChangeTextDocumentNotification.type, {
            textDocument: { uri, version: 2 },
            contentChanges: [{ text: TEST_DL.replace("'B'", "'C'") }]
        });
        await server.waitForDiagnostics(uri, messages => messages.some(message => message.includes("'C'")));

        // then
        expect(server.logMessages.filter(isSettingsChanged)).toHaveLength(1);
        expect(countOf(server.logMessages, warning)).toBe(2);
    }, 3 * TIMEOUT);

    test('the workspace walk follows links out of the workspace folders, not into them and not in cycles', async () => {
        // given
        folder.write({
            'walk/real/real.dl': "module 'real' { type 'R' {} }",
            'walk/sub/sub.dl': "module 'sub' { type 'S' {} }",
            'walk-group/other/shared/shared.dl': "module 'shared' { type 'H' {} }",
            'walk-group/extra.dl': "module 'group' { type 'G' {} }",
            'walk-outside/linked/linked.dl': "module 'linked' { type 'L' extends 'Missing' {} }",
            'walk-outside/next/next.dl': "module 'next' { type 'N' {} }",
            'walk-outside/twice/twice.dl': "module 'twice' { type 'W' {} }"
        });
        folder.linkFolder('walk/inside', 'walk/real');
        folder.linkFolder('walk/sub/up', 'walk');
        folder.linkFolder('walk/into-other', 'walk-group/other/shared');
        folder.linkFolder('walk/group', 'walk-group');
        folder.linkFolder('walk/outside', 'walk-outside/linked');
        folder.linkFolder('walk-outside/linked/itself', 'walk-outside/linked');
        folder.linkFolder('walk-outside/linked/parent', 'walk-outside');
        folder.linkFolder('walk-outside/linked/next', 'walk-outside/next');
        folder.linkFolder('walk-outside/next/back', 'walk-outside/linked');
        folder.linkFolder('walk/twice-1', 'walk-outside/twice');
        folder.linkFolder('walk/twice-2', 'walk-outside/twice');
        folder.linkFolder('walk/broken', 'walk/missing');
        folder.linkFolder('walk/broken.dl', 'walk/missing.dl');
        folder.linkFolder('walk/cyclic', 'walk/cyclic');
        await startServer('walk', {}, { otherWorkspaceFolders: ['walk-group/other'] });
        const server = client!;
        const linkedUri = fileUriOf('walk/outside/linked.dl');

        // when
        const tests = await symbolUrisOf(server, 'test.T');
        const reals = await symbolUrisOf(server, 'real.R');
        const subs = await symbolUrisOf(server, 'sub.S');
        const shared = await symbolUrisOf(server, 'shared.H');
        const group = await symbolUrisOf(server, 'group.G');
        const linked = await symbolUrisOf(server, 'linked.L');
        const next = await symbolUrisOf(server, 'next.N');
        const twice = await symbolUrisOf(server, 'twice.W');
        // the first change after the start validates the documents that are not open
        await openTestFile(server, 'walk');
        const problems = await server.waitForDiagnostics(linkedUri, messages => messages.length > 0);

        // then
        expect(tests).toEqual([testFileUriOf('walk')]);
        expect(reals).toEqual([fileUriOf('walk/real/real.dl')]);
        expect(subs).toEqual([fileUriOf('walk/sub/sub.dl')]);
        expect(shared).toEqual([fileUriOf('walk-group/other/shared/shared.dl')]);
        expect(group).toEqual([]);
        expect(linked).toEqual([linkedUri]);
        expect(next).toEqual([fileUriOf('walk/outside/next/next.dl')]);
        expect(twice).toEqual([fileUriOf('walk/twice-1/twice.dl'), fileUriOf('walk/twice-2/twice.dl')]);
        expect(problems.some(message => message.includes('Missing'))).toBe(true);
    }, 3 * TIMEOUT);

    test('a link into the workspace folder that is created while the server runs reads nothing twice', async () => {
        // given
        folder.write({ 'late/real/real.dl': "module 'late' { type 'R' {} }" });
        await startServer('late');
        const server = client!;
        await symbolUrisOf(server, 'test.T');

        // when
        folder.linkFolder('late/link', 'late/real');
        folder.write({ 'late/marker.dl': "module 'marker' { type 'M' {} }" });
        await server.connection.sendNotification(DidChangeWatchedFilesNotification.type, {
            changes: [
                { uri: fileUriOf('late/link'), type: FileChangeType.Created },
                { uri: fileUriOf('late/marker.dl'), type: FileChangeType.Created }
            ]
        });
        const markers = await waitForSymbolUris(server, 'marker.M');
        const reals = await symbolUrisOf(server, 'late.R');

        // then
        expect(markers).toEqual([fileUriOf('late/marker.dl')]);
        expect(reals).toEqual([fileUriOf('late/real/real.dl')]);
    }, 3 * TIMEOUT);

    test('a file reported at its real path counts for a workspace folder reached through a link', async () => {
        // given
        folder.linkFolder('real-report-root', '.');
        const name = 'real-report-root/real-report';
        await startServer(name);
        const server = client!;
        await symbolUrisOf(server, 'test.T');

        // when
        folder.write({ 'real-report/late.dl': "module 'late' { type 'L' {} }" });
        await filesChanged(server, FileChangeType.Created, 'real-report/late.dl');
        const lates = await waitForSymbolUris(server, 'late.L');

        // then
        expect(lates).toEqual([fileUriOf('real-report/late.dl')]);
    }, 2 * TIMEOUT);

    test('a file reported through an outside link into the workspace folder is not read twice', async () => {
        // given
        folder.write({ 'link-report/sub/README': '' });
        folder.linkFolder('link-report-outside', 'link-report/sub');
        await startServer('link-report');
        const server = client!;
        await symbolUrisOf(server, 'test.T');

        // when
        folder.write({ 'link-report/sub/new.dl': "module 'linkreport' { type 'N' {} }" });
        await filesChanged(server, FileChangeType.Created, 'link-report-outside/new.dl', 'link-report/sub/new.dl');
        const news = await waitForSymbolUris(server, 'linkreport.N');

        // then
        expect(news).toEqual([fileUriOf('link-report/sub/new.dl')]);
    }, 2 * TIMEOUT);

    test('a folder or a file reported below a link into the workspace folder is not read under the link', async () => {
        // given
        folder.write({ 'below/sub/README': '' });
        folder.linkFolder('below/link', 'below/sub');
        await startServer('below');
        const server = client!;
        await symbolUrisOf(server, 'test.T');

        // when
        folder.write({
            'below/sub/new/new.dl': "module 'belownew' { type 'N' {} }",
            'below/sub/file.dl': "module 'belowfile' { type 'F' {} }",
            'below/marker.dl': "module 'marker' { type 'M' {} }"
        });
        await filesChanged(server, FileChangeType.Created, 'below/link/new', 'below/link/file.dl', 'below/sub/new',
                           'below/sub/file.dl', 'below/marker.dl');
        const markers = await waitForSymbolUris(server, 'marker.M');
        const news = await symbolUrisOf(server, 'belownew.N');
        const files = await symbolUrisOf(server, 'belowfile.F');

        // then
        expect(markers).toEqual([fileUriOf('below/marker.dl')]);
        expect(news).toEqual([fileUriOf('below/sub/new/new.dl')]);
        expect(files).toEqual([fileUriOf('below/sub/file.dl')]);
    }, 3 * TIMEOUT);

    test('the workspace walk reads a link to a DSL file outside the workspace, not one inside it', async context => {
        // given
        folder.write({
            'walk-file/real.dl': "module 'realfile' { type 'R' {} }",
            'walk-file-target/linked.dl': "module 'linkedfile' { type 'F' extends 'Missing' {} }"
        });
        // Windows allows links to files only with rights or in the developer mode
        const linkedOutside = folder.linkFile('walk-file/linked.dl', 'walk-file-target/linked.dl');
        context.skip(!linkedOutside, 'links to files are not allowed');
        folder.linkFile('walk-file/inside.dl', 'walk-file/real.dl');
        await startServer('walk-file');
        const server = client!;
        const linkedUri = fileUriOf('walk-file/linked.dl');

        // when
        const linked = await symbolUrisOf(server, 'linkedfile.F');
        const reals = await symbolUrisOf(server, 'realfile.R');
        // the first change after the start validates the documents that are not open
        await openTestFile(server, 'walk-file');
        const problems = await server.waitForDiagnostics(linkedUri, messages => messages.length > 0);

        // then
        expect(linked).toEqual([linkedUri]);
        expect(reals).toEqual([fileUriOf('walk-file/real.dl')]);
        expect(problems.some(message => message.includes('Missing'))).toBe(true);
    }, 3 * TIMEOUT);

    test('a change of the settings that is reverted before its reload runs keeps the definition source', async () => {
        // given
        const settings = { 'evoal.home': folder.pathOf('reverted-home') };
        await startServer('reverted', settings);
        const server = client!;
        const workspace = workspaceUriOf('reverted');
        const uri = await openTestFile(server, 'reverted');
        await server.waitForDiagnostics(uri, messages => messages.length === 1);
        // the reload for the changed jar waits for the answer to its request for settings, so the
        //   reloads for the changes of the settings queue up behind it
        const held = server.holdNextConfiguration();
        await jarChanged(server, 'reverted');
        await held.arrived;

        // when
        server.settings.set(workspace, {});
        await server.connection.sendNotification(DidChangeConfigurationNotification.type, { settings: null });
        await new Promise(resolve => setTimeout(resolve, SETTLE_TIME));
        server.settings.set(workspace, settings);
        await server.connection.sendNotification(DidChangeConfigurationNotification.type, { settings: null });
        held.release();
        // an edit is built after the queued reloads, with the definition source that they leave
        await server.connection.sendNotification(DidChangeTextDocumentNotification.type, {
            textDocument: { uri, version: 2 },
            contentChanges: [{ text: TEST_DL.replace("'B'", "'C'") }]
        });
        const namesC = (current: string[]) => current.some(message => message.includes("'C'"));
        const messages = await server.waitForDiagnostics(uri, namesC);

        // then
        expect(messages).toHaveLength(1);
        expect(messages.some(isNotFound)).toBe(false);
        expect(server.logMessages.filter(isSettingsChanged)).toEqual([]);
        expect(server.logMessages).toContain(JAR_CHANGED);
    }, 3 * TIMEOUT);

    test('changes that come while a reload waits for its turn join it, the reload that runs does not', async () => {
        // given
        await startServer('joined', { 'evoal.home': folder.pathOf('joined-home') });
        const server = client!;
        const uri = await openTestFile(server, 'joined');
        await server.waitForDiagnostics(uri, messages => messages.length === 1);
        // the reload for the first changed jar runs and waits for the answer to its request for
        //   settings, so the reload for the next change waits for its turn
        const held = server.holdNextConfiguration();
        await jarChanged(server, 'joined');
        await held.arrived;
        const joined = 'A jar of the installation changed. The installation itself changed. '
                       + 'The imports are searched again.';
        const isSearchedAgain = (message: string) => message.endsWith('The imports are searched again.');

        // when
        // as a build writes several jars and the installation
        await jarChanged(server, 'joined');
        await new Promise(resolve => setTimeout(resolve, SETTLE_TIME));
        await jarChanged(server, 'joined');
        await filesChanged(server, FileChangeType.Created, 'joined-home');
        held.release();
        await server.waitForLog(messages => messages.includes(joined));
        await new Promise(resolve => setTimeout(resolve, SETTLE_TIME));

        // then
        expect(server.logMessages.filter(isSearchedAgain)).toEqual([JAR_CHANGED, joined]);
    }, 3 * TIMEOUT);

    test('a jar changed while the settings are compared reloads without waiting for their answer', async () => {
        // given
        await startServer('forced', { 'evoal.home': folder.pathOf('forced-home') });
        const server = client!;
        const uri = await openTestFile(server, 'forced');
        await server.waitForDiagnostics(uri, messages => messages.length === 1);
        // the reload for the notification waits for the answer that compares the settings, which the
        //   client holds until the jar reload is logged
        const held = server.holdNextConfiguration();
        await server.connection.sendNotification(DidChangeConfigurationNotification.type, { settings: null });
        await held.arrived;
        const isNotReadWarning = (message: string) => message.startsWith(SETTINGS_NOT_READ);

        // when
        await jarChanged(server, 'forced');
        const untilJarReload = await server.waitForLog(messages => messages.includes(JAR_CHANGED));
        // a reload that waited for the held answer would come only after the timeout of the request
        const timedOutBefore = untilJarReload.filter(isNotReadWarning);
        held.release();
        await untilAnswersWritten();
        // the server compares the settings of the answer before it reads the edit, whose diagnostics
        //   come after a reload that the comparison would start
        await server.connection.sendNotification(DidChangeTextDocumentNotification.type, {
            textDocument: { uri, version: 2 },
            contentChanges: [{ text: TEST_DL.replace("'B'", "'C'") }]
        });
        await server.waitForDiagnostics(uri, messages => messages.some(message => message.includes("'C'")));

        // then
        const isSearchedAgain = (message: string) => message.endsWith('The imports are searched again.');
        expect(timedOutBefore).toEqual([]);
        expect(server.logMessages.filter(isSearchedAgain)).toEqual([JAR_CHANGED]);
    }, 3 * TIMEOUT);

    test('a change of the settings while the settings are compared for another one asks for them again', async () => {
        // given
        const settings = { 'evoal.home': folder.pathOf('own-fetch-home') };
        await startServer('own-fetch', settings);
        const server = client!;
        const workspace = workspaceUriOf('own-fetch');
        const uri = await openTestFile(server, 'own-fetch');
        await server.waitForDiagnostics(uri, messages => messages.length === 1);
        const held = server.holdNextConfiguration();
        await server.connection.sendNotification(DidChangeConfigurationNotification.type, { settings: null });
        await held.arrived;
        const readsSearchPath = (items: ConfigurationItem[]) => items.some(item => item.section === 'evoal.home');
        const requestsBefore = server.configurationRequests.filter(readsSearchPath).length;

        // when
        server.settings.set(workspace, { ...settings, 'evoal.search-path.ignore-root': true });
        await server.connection.sendNotification(DidChangeConfigurationNotification.type, { settings: null });
        // the reload for the second change does not wait for the held answer
        await server.waitForLog(messages => messages.some(isSettingsChanged));
        const requests = server.configurationRequests.filter(readsSearchPath).length - requestsBefore;
        held.release();
        await untilAnswersWritten();
        // the server compares the settings of the late answer before it reads the edit, whose
        //   diagnostics come after a reload that the comparison would start
        await server.connection.sendNotification(DidChangeTextDocumentNotification.type, {
            textDocument: { uri, version: 2 },
            contentChanges: [{ text: TEST_DL.replace("'B'", "'C'") }]
        });
        await server.waitForDiagnostics(uri, messages => messages.some(message => message.includes("'C'")));

        // then
        // the request that compares the settings and the one of the write action
        expect(requests).toBe(2);
        // the late answer holds the settings of the current definition source
        expect(server.logMessages.filter(isSettingsChanged)).toHaveLength(1);
    }, 3 * TIMEOUT);

    test('a change of the settings that a reload for a jar fetches first is named in its log', async () => {
        // given
        const settings = { 'evoal.home': folder.pathOf('settings-first-home') };
        await startServer('settings-first', settings);
        const server = client!;
        const uri = await openTestFile(server, 'settings-first');
        await server.waitForDiagnostics(uri, messages => messages.length === 1);
        server.settings.set(workspaceUriOf('settings-first'), { ...settings, 'evoal.search-path.ignore-root': true });
        const comparison = server.holdNextConfiguration();
        await server.connection.sendNotification(DidChangeConfigurationNotification.type, { settings: null });
        await comparison.arrived;

        // when
        // the reload for the jar takes the write lock first and fetches the changed settings
        const jarFetch = server.holdNextConfiguration();
        await jarChanged(server, 'settings-first');
        await jarFetch.arrived;
        comparison.release();
        jarFetch.release();
        const both = `${SETTINGS_CHANGED} A jar of the installation changed. The imports are searched again.`;
        await server.waitForLog(messages => messages.includes(both));
        // the diagnostics of an edit come after the reload for the settings, which finds them unchanged
        await server.connection.sendNotification(DidChangeTextDocumentNotification.type, {
            textDocument: { uri, version: 2 },
            contentChanges: [{ text: TEST_DL.replace("'B'", "'C'") }]
        });
        await server.waitForDiagnostics(uri, messages => messages.some(message => message.includes("'C'")));

        // then
        const isSearchedAgain = (message: string) => message.endsWith('The imports are searched again.');
        expect(server.logMessages.filter(isSearchedAgain)).toEqual([both]);
    }, 3 * TIMEOUT);

    test('a reload for a changed jar does not register the watchers of the installation again', async () => {
        // given
        await startServer('ordinary', { 'evoal.home': folder.pathOf('ordinary-home') });
        const server = client!;
        const uri = await openTestFile(server, 'ordinary');
        await server.waitForDiagnostics(uri, messages => messages.length === 1);
        await server.waitForInstallationWatchers();

        // when
        await jarChanged(server, 'ordinary');
        await server.waitForLog(messages => messages.includes(JAR_CHANGED));
        // the diagnostics of an edit come after a registration of the reload before it
        await server.connection.sendNotification(DidChangeTextDocumentNotification.type, {
            textDocument: { uri, version: 2 },
            contentChanges: [{ text: TEST_DL.replace("'B'", "'C'") }]
        });
        await server.waitForDiagnostics(uri, messages => messages.some(message => message.includes("'C'")));

        // then
        expect(installationWatchersOf(server.registrations)).toEqual(watchersOfHome('ordinary-home'));
        expect(server.unregistrations).toEqual([]);
    }, 3 * TIMEOUT);

    test('an unchanged section evoal during the initial build leaves the workspace built', async () => {
        // given
        await startServer('initial', { 'evoal.home': folder.pathOf('initial-home') });
        const server = client!;

        // when
        // as vscode-languageclient does when the server registers the section, before the workspace
        //   is built
        await server.connection.sendNotification(DidChangeConfigurationNotification.type, { settings: null });
        const symbols = await server.workspaceSymbols('test.T');

        // then
        expect(symbols.map(symbol => symbol.location.uri)).toContain(testFileUriOf('initial'));
        expect(server.logMessages.filter(isSettingsChanged)).toEqual([]);
    }, 2 * TIMEOUT);

    test('a change of the settings that is reverted before its reload runs finishes the cancelled build', async () => {
        // given
        const settings = { 'evoal.home': folder.pathOf('cancelled-home') };
        await startServer('cancelled', settings);
        const server = client!;
        const workspace = workspaceUriOf('cancelled');
        const uri = testFileUriOf('cancelled');
        await server.workspaceSymbols('test.T');
        // the reload for the changed jar waits for the answer to its request for settings, so that
        //   the reload for the change of the settings cancels its build
        const held = server.holdNextConfiguration();
        await jarChanged(server, 'cancelled');
        await held.arrived;

        // when
        server.settings.set(workspace, {});
        await server.connection.sendNotification(DidChangeConfigurationNotification.type, { settings: null });
        await new Promise(resolve => setTimeout(resolve, SETTLE_TIME));
        server.settings.set(workspace, settings);
        held.release();
        const messages = await server.waitForDiagnostics(uri, current => current.length > 0);

        // then
        expect(messages).toHaveLength(1);
        expect(messages[0]).toMatch(/'B'/);
        expect(messages.some(isNotFound)).toBe(false);
        expect(server.logMessages.filter(isSettingsChanged)).toEqual([]);
        expect(server.logMessages).toContain(JAR_CHANGED);
    }, 3 * TIMEOUT);

    test('a rejected request for settings after the start keeps the current settings', async () => {
        // given
        await startServer('rejected', { 'evoal.home': folder.pathOf('rejected-home') });
        const server = client!;
        const uri = await openTestFile(server, 'rejected');
        await server.waitForDiagnostics(uri, messages => messages.length === 1);
        const notRead = (messages: string[]) => messages.filter(isNotRead);
        const isKept = (message: string) => message.includes('The client rejects the request for settings.')
                                            && message.endsWith(' The current settings are kept.');

        // when
        // the request after the change of the settings, and the one of the reload for the changed jar
        server.rejectedConfigurations = 2;
        await server.connection.sendNotification(DidChangeConfigurationNotification.type, { settings: null });
        await server.waitForLog(messages => notRead(messages).length === 1);
        await jarChanged(server, 'rejected');
        await server.waitForLog(messages => notRead(messages).length === 2);
        // an edit is built after the reload for the changed jar, with the definition source that it leaves
        await server.connection.sendNotification(DidChangeTextDocumentNotification.type, {
            textDocument: { uri, version: 2 },
            contentChanges: [{ text: TEST_DL.replace("'B'", "'C'") }]
        });
        const namesC = (current: string[]) => current.some(message => message.includes("'C'"));
        const messages = await server.waitForDiagnostics(uri, namesC);

        // then
        expect(messages).toHaveLength(1);
        expect(messages.some(isNotFound)).toBe(false);
        expect(notRead(server.logMessages).filter(isKept)).toHaveLength(2);
        expect(server.logMessages.filter(isSettingsChanged)).toEqual([]);
        expect(server.logMessages).toContain(JAR_CHANGED);
    }, 3 * TIMEOUT);

    test('a client that does not answer the request for settings at the start gets the defaults', async () => {
        // given
        const settingsTimeout = 100;

        // when
        await startServer('silent', { 'evoal.home': folder.pathOf('silent-home') }, {
            settingsTimeout,
            unansweredConfigurations: 1
        });
        const server = client!;
        const symbols = await server.workspaceSymbols('test.T');
        const uri = await openTestFile(server, 'silent');
        const messages = await server.waitForDiagnostics(uri, current => current.length > 0);

        // then
        expect(symbols.map(symbol => symbol.location.uri)).toContain(testFileUriOf('silent'));
        expect(messages).toContain("The module 'de.x.r' is not found: the search path has no file de/x/r.dl.");
        expect(server.logMessages.filter(isNotRead))
            .toEqual([`${SETTINGS_NOT_READ}Error: The client did not answer within ${settingsTimeout} ms. `
                      + 'The defaults are used.']);
    }, 2 * TIMEOUT);
});

/**
 * @returns Whether the message says that the file of an import is not found.
 */
function isNotFound(message: string): boolean {
    return message.includes('is not found');
}

/**
 * @returns Whether the message says that the settings of the search path cannot be read.
 */
function isNotRead(message: string): boolean {
    return message.startsWith(SETTINGS_NOT_READ);
}

/**
 * @returns Whether the message says that the definition source is built again for new settings.
 */
function isSettingsChanged(message: string): boolean {
    return message.startsWith(SETTINGS_CHANGED);
}
