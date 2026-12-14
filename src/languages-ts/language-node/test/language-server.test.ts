import { execFileSync, spawn, type ChildProcessWithoutNullStreams } from 'node:child_process';
import { existsSync, readFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { PassThrough } from 'node:stream';
import { fileURLToPath } from 'node:url';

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
    WorkspaceSymbolRequest,
    type ConfigurationItem,
    type Diagnostic,
    type InitializeResult,
    type MessageReader,
    type MessageWriter,
    type ProtocolConnection,
    type Registration,
    type SymbolInformation,
    type WorkspaceSymbol
} from 'vscode-languageserver/node';

import { createEvoalLanguageServices, SERVER_NAME, VERSION } from '../src/index.js';
import { TestFolder } from './files.js';

/** The message of the server when it builds the definition source again for a changed jar. */
const JAR_CHANGED = 'A jar of the installation changed. The imports are searched again.';

/** The start of the message of the server when it cannot register the watcher of the jars. */
const JARS_NOT_WATCHED = 'The jars cannot be watched';

/** The folder of the package, where the bundle script is. */
const PACKAGE_FOLDER = join(dirname(fileURLToPath(import.meta.url)), '..');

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
    readonly connection: ProtocolConnection;
    /** The items of each request for settings. */
    readonly configurationRequests: ConfigurationItem[][] = [];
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
    /** How many registrations of a watcher of the jars of an installation the client still rejects. */
    rejectedJarRegistrations = 0;
    /** The values of the settings, by scope URI (`''` without one) and section. */
    readonly settings = new Map<string, Record<string, unknown>>();
    stderr = '';
    /** How many requests for the settings of the search path the client still leaves unanswered. */
    unansweredConfigurations = 0;

    /**
     * @param reader Reads the messages of the server.
     * @param writer Writes the messages to the server.
     * @param serverProcess The process of the server, none if it runs in the process of the test.
     */
    constructor(reader: MessageReader, writer: MessageWriter, serverProcess?: ChildProcessWithoutNullStreams) {
        this.process = serverProcess;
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
            const registersJars = jarWatchersOf(params.registrations).length > 0;
            if(registersJars && this.rejectedJarRegistrations > 0) {
                this.rejectedJarRegistrations--;
                throw new Error('The client rejects the watcher of the jars.');
            }

            this.registrations.push(...params.registrations);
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

        return new Client(reader, writer);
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
     * Stops the server. A server in the process of the test gets no `exit`, since it would end the
     *   process.
     */
    async stop(): Promise<void> {
        await this.connection.sendRequest(ShutdownRequest.type);
        if(this.process !== undefined) {
            await this.connection.sendNotification(ExitNotification.type);
        }

        this.connection.dispose();
        this.process?.kill();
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
     * @returns The watchers of the jars of installations that the server registered, once there are
     *   some.
     * @throws Error If there are none within {@link TIMEOUT}.
     */
    waitForJarWatchers(): Promise<unknown[]> {
        const watchers = () => jarWatchersOf(this.registrations);

        return this.waitFor(() => watchers().length > 0 ? watchers() : undefined,
                            () => `No watchers of jars, the registrations: ${JSON.stringify(this.registrations)}`);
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
 * @returns The watchers of the registrations that watch the jars of an installation, i.e. with a
 *   relative pattern.
 */
function jarWatchersOf(registrations: Registration[]): unknown[] {
    return registrations.filter(registration => registration.method === 'workspace/didChangeWatchedFiles')
                        .flatMap(registration => registration.registerOptions?.watchers ?? [])
                        .filter((watcher: { globPattern: unknown }) => typeof watcher.globPattern === 'object');
}

/**
 * Opens `test.dl` of the workspace folder in the client.
 *
 * @returns Its URI.
 */
async function openTestFile(server: Client, name: string): Promise<string> {
    const uri = testFileUriOf(name);
    await server.connection.sendNotification(DidOpenTextDocumentNotification.type, {
        textDocument: { uri, languageId: 'definition-language', version: 1, text: TEST_DL }
    });

    return uri;
}

/**
 * How the test starts the server and how its client behaves.
 */
interface ServerOptions {
    /** How many registrations of a watcher of the jars the client rejects. */
    readonly rejectedJarRegistrations?: number;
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
    client.rejectedJarRegistrations = options.rejectedJarRegistrations ?? 0;
    client.unansweredConfigurations = options.unansweredConfigurations ?? 0;
    const result = await client.connection.sendRequest(InitializeRequest.type, {
        // a server in the process of the test would watch its own process
        processId: inProcess ? null : process.pid,
        rootUri: workspace,
        workspaceFolders: [{ uri: workspace, name }],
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
 * @returns The URI of `test.dl` of the workspace folder.
 */
function testFileUriOf(name: string): string {
    return URI.file(folder.pathOf(`${name}/test.dl`)).toString();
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

    test('the bundle does not contain the export of the models', () => {
        // when
        const server = readFileSync(folder.pathOf('server/main.cjs'), 'utf-8');
        const sbom = readFileSync(folder.pathOf('server.cdx.json'), 'utf-8');

        // then
        expect(server).toContain('is not allowed in');
        expect(server).not.toContain('http://www.omg.org/XMI');
        expect(server).not.toContain('links into a file that is not exported');
        expect(sbom).not.toContain('typemf');
    });

    test('it reports its version and has no rename', async () => {
        // when
        const initializeResult = await startServer('version');
        const logMessages = await client!.waitForLog(messages => messages.includes(`${SERVER_NAME} ${VERSION}`));

        // then
        expect(initializeResult.serverInfo).toEqual({ name: SERVER_NAME, version: VERSION });
        expect(initializeResult.capabilities.renameProvider).toBeUndefined();
        expect(initializeResult.capabilities.completionProvider).toBeDefined();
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
        expect(jarWatchersOf(client!.registrations)).toEqual([]);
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

    test('the server registers for the section evoal and for the jars of the installation', async () => {
        // given
        await startServer('registrations', { 'evoal.home': folder.pathOf('registrations-home') });
        const server = client!;
        const home = URI.file(folder.pathOf('registrations-home')).toString();
        const uri = await openTestFile(server, 'registrations');

        // when
        await server.waitForDiagnostics(uri, messages => messages.length === 1);
        const method = DidChangeConfigurationNotification.method;
        const sections = server.registrations.filter(registration => registration.method === method)
                                             .flatMap(registration => [registration.registerOptions?.section].flat());
        const jarWatchers = jarWatchersOf(server.registrations);

        // then
        expect(sections).toContain('evoal');
        expect(jarWatchers).toEqual([{ globPattern: { baseUri: home, pattern: '{modules/*.jar,plugins/*/*.jar}' } }]);
    }, 2 * TIMEOUT);

    test('a rejected watcher of the jars is registered again with the next definition source', async () => {
        // given
        await startServer('retry', { 'evoal.home': folder.pathOf('retry-home') }, { rejectedJarRegistrations: 1 });
        const server = client!;
        const home = URI.file(folder.pathOf('retry-home')).toString();
        await server.waitForLog(messages => messages.some(message => message.startsWith(JARS_NOT_WATCHED)));

        // when
        await jarChanged(server, 'retry');
        const jarWatchers = await server.waitForJarWatchers();

        // then
        expect(jarWatchers).toEqual([{ globPattern: { baseUri: home, pattern: '{modules/*.jar,plugins/*/*.jar}' } }]);
        expect(server.logMessages).toContain(JAR_CHANGED);
    }, 2 * TIMEOUT);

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
