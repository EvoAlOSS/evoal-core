import { mkdirSync, readdirSync, readFileSync } from 'node:fs';

import { createEvoalServices } from '@evoal/language';
import { exportModels } from '@evoal/language/export';
import { URI } from 'langium';
import { afterEach, beforeEach, describe, expect, test } from 'vitest';

import { isMissingOrEmpty, sourceOf, writeExportedFolder, type ExportedIndex } from '../src/cli/exported-folder.js';
import { createDefinitionSource, EvoalFileSystemProvider, jarEntryUri } from '../src/index.js';
import { TestFolder } from './files.js';

let folder: TestFolder;

beforeEach(() => {
    folder = new TestFolder();
});

afterEach(() => {
    folder.remove();
});

/**
 * Exports the file below the test folder into `output`. Its imports are searched in the workspace folder and
 *   in the installation below the test folder.
 *
 * @returns The content of `output/index.json`.
 */
async function exportFile(file: string, workspaceFolder: string, home: string): Promise<ExportedIndex> {
    const definitionSource = createDefinitionSource({
        workspaceFolders: [folder.pathOf(workspaceFolder)],
        home: folder.pathOf(home)
    });
    const { shared } = createEvoalServices({
        fileSystemProvider: () => new EvoalFileSystemProvider(),
        definitionSource
    });
    const uri = URI.file(folder.pathOf(file));
    const document = await shared.workspace.LangiumDocuments.getOrCreateDocument(uri);
    await shared.workspace.DocumentBuilder.build([document]);
    const models = await exportModels(document, shared.imports.ImportedModules);
    await writeExportedFolder(models, folder.pathOf('output'));

    return JSON.parse(readOutput('index.json')) as ExportedIndex;
}

/**
 * @returns The text of the file in `output`.
 */
function readOutput(name: string): string {
    return readFileSync(folder.pathOf(`output/${name}`), 'utf-8');
}

describe('given the URI of a file', () => {
    test.each([
        ['a path', URI.file('/opt/evoal/search.ol'), 'file:/opt/evoal/search.ol'],
        ['a path with a space, an umlaut and special characters', URI.file('/a b/ä%/c#d?e/search.ol'),
         'file:/a%20b/%C3%A4%25/c%23d%3Fe/search.ol'],
        ['a path of Windows', URI.parse('file:///c%3A/Users/a%20b/search.ol'), 'file:/c:/Users/a%20b/search.ol'],
        ['a path of a Windows share', URI.parse('file://server/share/search.ol'), 'file://server/share/search.ol'],
        ['an entry of a jar', jarEntryUri('/opt/core.main.jar', 'de/evoal/core/math.dl'),
         'jar:file:/opt/core.main.jar!/de/evoal/core/math.dl'],
        ['an entry of a jar in a folder with special characters', jarEntryUri('/a b/ä%!/core.jar', 'de/x/m.dl'),
         'jar:file:/a%20b/%C3%A4%25%21/core.jar!/de/x/m.dl'],
        ['an entry of a jar of Windows', URI.from({ scheme: 'evoal-jar', path: '/c:/a b/core.jar!de/x/m.dl' }),
         'jar:file:/c:/a%20b/core.jar!/de/x/m.dl']
    ])('%s has a source that Java reads', (_, uri, expected) => {
        expect(sourceOf(uri)).toBe(expected);
    });
});

describe('given a configuration', () => {
    const SPECIAL = 'a b/ä%';

    beforeEach(async () => {
        folder.write({
            [`${SPECIAL}/first/data.ddl`]: "module 'first.data' { data: real data 'x'; }",
            [`${SPECIAL}/second/data.ddl`]: `
                import "data" from 'first.data';
                module 'second.data' { data: real data 'y'; }`,
            [`${SPECIAL}/main.dl`]: `
                import "data" from 'second.data';
                import "definitions" from 'de.x.m';
                import "data" from 'first.data';
                module 'main' { type 'T' extends 'A' { 't' : real := 1.0; } }`
        });
        await folder.writeJar(`${SPECIAL}/home/modules/core.jar`, {
            'de/x/m.dl': "module 'de.x.m' { type 'A' {} }"
        });
    });

    test('the index has the files in the order of their imports, with their sources', async () => {
        // when
        const index = await exportFile(`${SPECIAL}/main.dl`, SPECIAL, `${SPECIAL}/home`);

        // then
        const root = `file:${folder.root}/a%20b/%C3%A4%25`;
        const inJar = `jar:${root}/home/modules/core.jar!/de/x/m.dl`;
        expect(index).toEqual({
            version: 1,
            files: [
                { model: '0.xmi', texts: '0.json', source: `${root}/first/data.ddl`, imports: [] },
                { model: '1.xmi', texts: '1.json', source: `${root}/second/data.ddl`, imports: ['0.xmi'] },
                { model: '2.xmi', texts: '2.json', source: inJar, imports: [] },
                { model: '3.xmi', texts: '3.json', source: `${root}/main.dl`, imports: ['1.xmi', '2.xmi', '0.xmi'] }
            ]
        });
    });

    test('each file has its XMI, and its lines and texts', async () => {
        // when
        const { files } = await exportFile(`${SPECIAL}/main.dl`, SPECIAL, `${SPECIAL}/home`);

        // then
        const names = files.flatMap(({ model, texts }) => [model, texts]);
        expect(readdirSync(folder.pathOf('output'))).toEqual([...names, 'index.json'].toSorted());
        expect(readOutput('3.xmi')).toContain('<superType href="2.xmi#//@types.0"/>');
        expect(JSON.parse(readOutput('3.json'))).toMatchObject({
            '/': [2],
            '//@types.0': [5],
            '//@types.0/@attributes.0/@initialisation': [5, '1.0']
        });
    });
});

describe('given an output folder', () => {
    test('a missing folder and an empty one can be written', async () => {
        // given
        mkdirSync(folder.pathOf('empty'));

        // when
        const missing = await isMissingOrEmpty(folder.pathOf('missing'));
        const empty = await isMissingOrEmpty(folder.pathOf('empty'));

        // then
        expect([missing, empty]).toEqual([true, true]);
    });

    test('a folder with a file cannot be written', async () => {
        // given
        folder.write({ 'full/0.xmi': '' });

        // when
        const full = await isMissingOrEmpty(folder.pathOf('full'));

        // then
        expect(full).toBe(false);
    });

    test('a file is no output folder', async () => {
        // given
        folder.write({ file: '' });

        // when, then
        await expect(isMissingOrEmpty(folder.pathOf('file'))).rejects.toThrow('ENOTDIR');
    });
});
