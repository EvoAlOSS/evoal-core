import { createEvoalServices, isModule } from '@evoal/language';
import { URI, type FileSystemNode } from 'langium';
import { afterAll, beforeAll, describe, expect, test } from 'vitest';

import { EvoalFileSystemProvider, jarEntryUri } from '../src/index.js';
import { TestFolder } from './files.js';

const PATH = 'de/x/m.dl';

const TEXT = "module 'de.x.m' { type 'A' {} }";

let folder: TestFolder;

const provider = new EvoalFileSystemProvider();

beforeAll(async () => {
    folder = new TestFolder();

    await folder.writeJar('core.jar', { [PATH]: TEXT });
    folder.write({ 'test.dl': "module 'test' {}", 'corrupt.jar': 'not a jar' });
});

afterAll(() => {
    folder.remove();
});

/**
 * @returns The kinds of the entries by their URIs, in the order of the URIs.
 */
function kindsOf(entries: FileSystemNode[]): [string, { isDirectory: boolean, isFile: boolean }][] {
    return entries.map(entry => ({ uri: entry.uri.toString(), isDirectory: entry.isDirectory, isFile: entry.isFile }))
                  .toSorted((first, second) => first.uri.localeCompare(second.uri))
                  .map(({ uri, isDirectory, isFile }) => [uri, { isDirectory, isFile }]);
}

/**
 * @returns The URI of the entry of the jar below the test folder.
 */
function entryUri(jar: string, entry: string): URI {
    const jarPath = folder.pathOf(jar);

    return jarEntryUri(jarPath, entry);
}

describe('given a file in a jar', () => {
    test('its text is read', async () => {
        // given
        const uri = entryUri('core.jar', PATH);

        // when
        const text = await provider.readFile(uri);
        const content = await provider.readBinary(uri);

        // then
        expect(text).toBe(TEXT);
        expect(Buffer.from(content).toString('utf-8')).toBe(TEXT);
    });

    test('it exists and is a file', async () => {
        // given
        const uri = entryUri('core.jar', PATH);

        // when
        const exists = await provider.exists(uri);
        const node = await provider.stat(uri);

        // then
        expect(exists).toBe(true);
        expect(node).toEqual({ isFile: true, isDirectory: false, uri });
    });

    test('a document is read from it', async () => {
        // given
        const services = createEvoalServices({ fileSystemProvider: () => new EvoalFileSystemProvider() });
        const uri = entryUri('core.jar', PATH);

        // when
        const document = await services.shared.workspace.LangiumDocuments.getOrCreateDocument(uri);
        const root = document.parseResult.value;

        // then
        expect(isModule(root) ? root.name : undefined).toBe('de.x.m');
    });

    test('a jar has no folders', async () => {
        // given
        const uri = entryUri('core.jar', 'de/x');

        // when
        const entries = await provider.readDirectory(uri);

        // then
        expect(entries).toEqual([]);
    });

    test('it cannot be read synchronously', () => {
        // given
        const uri = entryUri('core.jar', PATH);

        // then
        expect(() => provider.readFileSync(uri)).toThrow(/only be read asynchronously/);
        expect(() => provider.existsSync(uri)).toThrow(/only be read asynchronously/);
    });
});

describe('given a file that is not in the jar', () => {
    test('it does not exist and cannot be read', async () => {
        // given
        const uri = entryUri('core.jar', 'de/x/missing.dl');

        // when
        const exists = await provider.exists(uri);

        // then
        expect(exists).toBe(false);
        await expect(provider.readFile(uri)).rejects.toThrow(/has no entry de\/x\/missing.dl/);
        await expect(provider.stat(uri)).rejects.toThrow(/has no entry/);
    });

    test.each(['corrupt.jar', 'missing.jar'])('a file in %s does not exist and cannot be read', async jar => {
        // given
        const uri = entryUri(jar, PATH);

        // when
        const exists = await provider.exists(uri);

        // then
        expect(exists).toBe(false);
        await expect(provider.readFile(uri)).rejects.toThrow();
    });
});

describe('given a file in the file system', () => {
    test('it is read as by Langium', async () => {
        // given
        const path = folder.pathOf('test.dl');
        const uri = URI.file(path);

        // when
        const text = await provider.readFile(uri);
        const syncText = provider.readFileSync(uri);
        const exists = await provider.exists(uri);

        // then
        expect(text).toBe("module 'test' {}");
        expect(syncText).toBe(text);
        expect(exists).toBe(true);
    });
});

describe('given symbolic links in a folder of the file system', () => {
    const FOLDER = { isDirectory: true, isFile: false };
    const FILE = { isDirectory: false, isFile: true };
    const NEITHER = { isDirectory: false, isFile: false };

    test('a link to a folder is a folder with its URI, a broken and a cyclic link are neither', async () => {
        // given
        folder.write({ 'folder-links/real/x.dl': "module 'x' {}" });
        folder.linkFolder('folder-links/linked', 'folder-links/real');
        folder.linkFolder('folder-links/broken', 'folder-links/missing');
        folder.linkFolder('folder-links/cyclic', 'folder-links/cyclic');
        const uri = URI.file(folder.pathOf('folder-links'));
        const uriOf = (name: string) => URI.file(folder.pathOf(`folder-links/${name}`)).toString();
        const expected = [
            [uriOf('broken'), NEITHER],
            [uriOf('cyclic'), NEITHER],
            [uriOf('linked'), FOLDER],
            [uriOf('real'), FOLDER]
        ];

        // when
        const entries = await provider.readDirectory(uri);
        const syncEntries = provider.readDirectorySync(uri);
        const linkedEntries = await provider.readDirectory(URI.file(folder.pathOf('folder-links/linked')));

        // then
        expect(kindsOf(entries)).toEqual(expected);
        expect(kindsOf(syncEntries)).toEqual(expected);
        expect(kindsOf(linkedEntries)).toEqual([[uriOf('linked/x.dl'), FILE]]);
    });

    test('a link to a DSL file is a file with the URI of the link', async context => {
        // given
        folder.write({ 'file-links/real/x.dl': "module 'x' {}" });
        // Windows allows links to files only with rights or in the developer mode
        const linked = folder.linkFile('file-links/linked.dl', 'file-links/real/x.dl');
        context.skip(!linked, 'links to files are not allowed');
        const uri = URI.file(folder.pathOf('file-links'));
        const uriOf = (name: string) => URI.file(folder.pathOf(`file-links/${name}`)).toString();
        const expected = [[uriOf('linked.dl'), FILE], [uriOf('real'), FOLDER]];

        // when
        const entries = await provider.readDirectory(uri);
        const syncEntries = provider.readDirectorySync(uri);

        // then
        expect(kindsOf(entries)).toEqual(expected);
        expect(kindsOf(syncEntries)).toEqual(expected);
    });
});
