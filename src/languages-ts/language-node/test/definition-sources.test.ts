import {
    createEvoalServices,
    isModule,
    isTypeDefinitionReference,
    type DefinitionModule,
    type EvoalServices,
    type TypeDefinitionReference
} from '@evoal/language';
import { AstUtils, URI, type AstNode, type LangiumDocument, type Reference } from 'langium';
import { NodeFileSystem } from 'langium/node';
import { afterAll, beforeAll, describe, expect, test } from 'vitest';

import {
    createDefinitionSource,
    jarEntryUri,
    searchPathOf,
    type DefinitionSourceSettings
} from '../src/index.js';
import { TestFolder } from './files.js';

const PATH = 'de/x/m.dl';

/** A module that imports `de.x.m` and extends its type `A`. */
const IMPORTS_M = "import \"definitions\" from 'de.x.m'; module 'test' { type 'T' extends 'A' {} }";

/**
 * The options of a build as in the language server, which validates the documents. Langium's
 *   `update` builds again every document whose last build did not validate it.
 */
const VALIDATED = { validation: true };

/** A module `de.x.m` with a type `A`, e.g. one that shadows the module of the jar. */
const SHADOWING_M = "module 'de.x.m' { type 'A' {} }";

let folder: TestFolder;

beforeAll(async () => {
    folder = new TestFolder();

    await folder.writeJar('home/modules/core.jar', {
        'META-INF/MANIFEST.MF': 'Manifest-Version: 1.0\n',
        [PATH]: "module 'de.x.m' { type 'A' {} }",
        'de/x/n.dl': "module 'de.x.n' {}"
    });
    await folder.writeJar('home/plugins/p/p.jar', {
        'de/x/p.dl': "import \"definitions\" from 'de.x.m'; module 'de.x.p' { type 'P' extends 'A' {} }"
    });
    folder.write({
        'jar-workspace/test.dl': "import \"definitions\" from 'de.x.p'; module 'test' { type 'T' extends 'P' {} }",
        [`one/${PATH}`]: "module 'de.x.m' {}",
        [`one/sub/${PATH}`]: "module 'de.x.m' {}",
        [`one/lib/${PATH}`]: "module 'de.x.m' {}",
        'one/lib/de/x/n.dl': "module 'de.x.n' {}",
        [`two/${PATH}`]: "module 'de.x.m' {}",
        [`search-path/${PATH}`]: "module 'de.x.m' {}",
        'one/search.ddl': "module 'search' { data: real data 'x'; }",
        'one/problem.ol': problem('one'),
        'two/search.ddl': "module 'search' { data: real data 'x'; }",
        'two/problem.ol': problem('two'),
        'chain/workspace/test.dl': "import \"data\" from 'lib'; module 'test' {}",
        'chain/shared/lib.ddl': "import \"definitions\" from 'types';"
                                + "module 'lib' { data: data 'c' of enum 'colour'; }",
        'chain/shared/types.dl': "module 'types' { nominal enum 'colour' ('red'); }",
        'override/test.dl': "import \"definitions\" from 'de.x.p'; module 'test' { type 'T' extends 'P' {} }",
        [`override/${PATH}`]: SHADOWING_M,
        'created/test.dl': IMPORTS_M,
        'rebuilt/test.dl': IMPORTS_M,
        'deleted/test.dl': IMPORTS_M,
        [`deleted/${PATH}`]: SHADOWING_M,
        'deleted-unused/test.dl': "import \"definitions\" from 'de.x.m'; module 'test' {}",
        [`deleted-unused/${PATH}`]: SHADOWING_M
    });
});

afterAll(() => {
    folder.remove();
});

/**
 * @returns An optimisation problem that imports the module `search` and searches for its data `x`.
 */
function problem(name: string): string {
    return `import "data" from 'search';
            module '${name}' {
                specify 'p' 'p' {
                    search for data 'x'
                    map with 'p' {}
                    and minimise data 'x'
                }
            }`;
}

/**
 * @returns The URI of the file at the path below the test folder.
 */
function uriOf(path: string): URI {
    const file = folder.pathOf(path);

    return URI.file(file);
}

/**
 * @returns The path below the test folder of the file that the source finds for the importing
 *   file, e.g. `one/de/x/m.dl`, the URI if it is not a file, or `undefined` if it finds none.
 */
async function find(settings: DefinitionSourceSettings,
                    path: string,
                    importer: string): Promise<string | undefined> {
    const source = createDefinitionSource(settings);
    const importerUri = uriOf(importer);
    const file = await source.find(path, importerUri);
    if(file?.uri.scheme !== 'file') {
        return file?.uri.toString();
    }

    const root = `${folder.root}/`;

    return file.uri.fsPath.replace(root, '');
}

/**
 * @returns The settings with the workspace folders `one` and `two`, the folders and the jars.
 */
function settingsWith(settings: DefinitionSourceSettings = {}): DefinitionSourceSettings {
    const workspaceFolders = ['one', 'two'].map(workspaceFolder => folder.pathOf(workspaceFolder));
    const home = folder.pathOf('home');

    return { workspaceFolders, home, ...settings };
}

describe('given the jars of an installation', () => {
    test('a DL file in a jar is loaded and its names link', async () => {
        // given
        const workspaceFolder = folder.pathOf('jar-workspace');
        const home = folder.pathOf('home');
        const source = createDefinitionSource({ workspaceFolders: [workspaceFolder], home });
        const services = createEvoalServices({ ...NodeFileSystem, definitionSource: source });
        const uri = uriOf('jar-workspace/test.dl');
        const document = await services.shared.workspace.LangiumDocuments.getOrCreateDocument(uri);

        const pluginJar = folder.pathOf('home/plugins/p/p.jar');
        const coreJar = folder.pathOf('home/modules/core.jar');
        const pluginUri = jarEntryUri(pluginJar, 'de/x/p.dl').toString();
        const coreUri = jarEntryUri(coreJar, PATH).toString();

        // when
        await services.shared.workspace.DocumentBuilder.build([document]);
        const plugin = (document.parseResult.value as DefinitionModule).types[0].superType?.ref;
        const core = plugin?.superType?.ref;
        const pluginDocument = documentUriOf(plugin);
        const coreDocument = documentUriOf(core);

        // then
        expect(plugin?.name).toBe('P');
        expect(pluginDocument).toBe(pluginUri);
        expect(core?.name).toBe('A');
        expect(coreDocument).toBe(coreUri);
    });

    test('a file that is in no folder is found in the jars', async () => {
        // given
        const settings = settingsWith();
        const coreJar = folder.pathOf('home/modules/core.jar');
        const expected = jarEntryUri(coreJar, 'de/x/n.dl').toString();

        // when
        const found = await find(settings, 'de/x/n.dl', 'two/test.dl');

        // then
        expect(found).toBe(expected);
    });

    test('a file that is nowhere is not found', async () => {
        // given
        const searchPath = folder.pathOf('search-path');
        const settings = settingsWith({ folders: [searchPath] });

        // when
        const unknownFile = await find(settings, 'de/x/unknown.dl', 'one/test.dl');
        const unknownFolder = await find(settings, 'de/x', 'one/test.dl');

        // then
        expect(unknownFile).toBeUndefined();
        expect(unknownFolder).toBeUndefined();
    });
});

describe('given two workspace folders with the same file', () => {
    test.each([
        ['one/test.dl', `one/${PATH}`],
        ['two/test.dl', `two/${PATH}`]
    ])('%s finds the file of its own workspace folder', async (importer, expected) => {
        // given
        const settings = settingsWith();

        // when
        const found = await find(settings, PATH, importer);

        // then
        expect(found).toBe(expected);
    });

    test('the names of each document link to the file of its own workspace folder', async () => {
        // given
        const settings = settingsWith();
        const source = createDefinitionSource(settings);
        const services = createEvoalServices({ ...NodeFileSystem, definitionSource: source });
        const documents = services.shared.workspace.LangiumDocuments;
        const one = await documents.getOrCreateDocument(uriOf('one/problem.ol'));
        const two = await documents.getOrCreateDocument(uriOf('two/problem.ol'));
        const searchOfOne = uriOf('one/search.ddl').toString();
        const searchOfTwo = uriOf('two/search.ddl').toString();

        // when
        await services.shared.workspace.DocumentBuilder.build([one, two]);
        const linkedByOne = dataDocumentsOf(one);
        const linkedByTwo = dataDocumentsOf(two);

        // then
        expect(linkedByOne).toEqual([searchOfOne]);
        expect(linkedByTwo).toEqual([searchOfTwo]);
    });
});

describe('given the settings of the search path', () => {
    test('the folder of the importing file comes first with mainFileDirectory', async () => {
        // given
        const settings = settingsWith({ mainFileDirectory: true });

        // when
        const found = await find(settings, PATH, 'one/sub/test.dl');

        // then
        expect(found).toBe(`one/sub/${PATH}`);
    });

    test('the folder of the importing file is not searched without mainFileDirectory', async () => {
        // given
        const settings = settingsWith();

        // when
        const found = await find(settings, PATH, 'one/sub/test.dl');

        // then
        expect(found).toBe(`one/${PATH}`);
    });

    test('the workspace folder is not searched with ignoreRoot', async () => {
        // given
        const searchPath = folder.pathOf('search-path');
        const settings = settingsWith({ ignoreRoot: true, folders: [searchPath] });

        // when
        const found = await find(settings, PATH, 'one/test.dl');

        // then
        expect(found).toBe(`search-path/${PATH}`);
    });

    test('a relative folder is resolved against the workspace folder of the importing file', async () => {
        // given
        const settings = settingsWith({ folders: ['lib'] });

        // when
        const inOne = await find(settings, 'de/x/n.dl', 'one/test.dl');
        const inTwo = await find(settings, 'de/x/n.dl', 'two/test.dl');

        // then
        expect(inOne).toBe('one/lib/de/x/n.dl');
        expect(inTwo).toMatch(/^evoal-jar:/);
    });

    test('an absolute folder is searched for every importing file', async () => {
        // given
        const searchPath = folder.pathOf('search-path');
        const settings = settingsWith({ ignoreRoot: true, folders: [searchPath] });

        // when
        const inOne = await find(settings, PATH, 'one/test.dl');
        const outside = await find(settings, PATH, 'outside/test.dl');

        // then
        expect(inOne).toBe(`search-path/${PATH}`);
        expect(outside).toBe(`search-path/${PATH}`);
    });

    test('the entries are the folder of the file, the workspace folder and the folders, in this order', () => {
        // given
        const absolute = folder.pathOf('search-path');
        const settings = settingsWith({ mainFileDirectory: true, folders: ['lib', absolute, 'other'] });
        const importer = uriOf('one/sub/test.dl');

        // when
        const entries = searchPathOf(settings, importer);

        // then
        expect(entries).toEqual([
            folder.pathOf('one/sub'),
            folder.pathOf('one'),
            folder.pathOf('one/lib'),
            absolute,
            folder.pathOf('one/other')
        ]);
    });

    test('a file outside every workspace folder has its folder and the absolute folders', () => {
        // given
        const absolute = folder.pathOf('search-path');
        const settings = settingsWith({ mainFileDirectory: true, folders: ['lib', absolute] });
        const importer = uriOf('outside/test.dl');

        // when
        const entries = searchPathOf(settings, importer);

        // then
        expect(entries).toEqual([folder.pathOf('outside'), absolute]);
    });

    test('a file in a jar has only the absolute folders', () => {
        // given
        const absolute = folder.pathOf('search-path');
        const settings = settingsWith({ mainFileDirectory: true, folders: ['lib', absolute] });
        const coreJar = folder.pathOf('home/modules/core.jar');
        const importer = jarEntryUri(coreJar, PATH);

        // when
        const entries = searchPathOf(settings, importer);

        // then
        expect(entries).toEqual([absolute]);
    });
});

describe('given a file that an import loaded', () => {
    test('a relative folder finds its imports with the workspace folder of the document that imports it', async () => {
        // given
        const services = servicesFor({ workspaceFolders: ['chain/workspace'], folders: ['../shared'] });
        const document = await documentAt(services, 'chain/workspace/test.dl');
        const libUri = uriOf('chain/shared/lib.ddl').toString();
        const typesUri = uriOf('chain/shared/types.dl').toString();

        // when
        await services.shared.workspace.DocumentBuilder.build([document]);
        const lib = importedDocumentsOf(services, document);
        const types = lib.flatMap(libDocument => importedDocumentsOf(services, libDocument))
                         .map(uriStringOf);
        const linkedByLib = lib.flatMap(linkedDocumentsOf);
        const libUris = lib.map(uriStringOf);

        // then
        expect(libUris).toEqual([libUri]);
        expect(types).toEqual([typesUri]);
        expect(linkedByLib).toEqual([typesUri]);
    });

    test('a module in a jar links to the file of its import in the workspace folder, as at run time', async () => {
        // given
        const services = servicesFor({ workspaceFolders: ['override'], home: 'home' });
        const document = await documentAt(services, 'override/test.dl');
        const overrideUri = uriOf(`override/${PATH}`).toString();

        // when
        await services.shared.workspace.DocumentBuilder.build([document]);
        const plugin = (document.parseResult.value as DefinitionModule).types[0].superType?.ref;
        const core = plugin?.superType?.ref;
        const coreDocument = documentUriOf(core);

        // then
        expect(plugin?.name).toBe('P');
        expect(core?.name).toBe('A');
        expect(coreDocument).toBe(overrideUri);
    });
});

describe('given an import whose file changes after the first build', () => {
    test('a created file that shadows the file of a jar is linked after the update', async () => {
        // given
        const services = servicesFor({ workspaceFolders: ['created'], home: 'home' });
        const document = await documentAt(services, 'created/test.dl');
        await services.shared.workspace.DocumentBuilder.build([document], VALIDATED);
        const linkedBefore = linkedDocumentsOf(document);
        folder.write({ [`created/${PATH}`]: SHADOWING_M });
        const createdUri = uriOf(`created/${PATH}`);
        const created = createdUri.toString();
        const coreJar = folder.pathOf('home/modules/core.jar');
        const coreUri = jarEntryUri(coreJar, PATH).toString();

        // when
        await services.shared.workspace.DocumentBuilder.update([createdUri], []);
        const linkedAfter = linkedDocumentsOf(document);
        const imported = importedDocumentsOf(services, document).map(uriStringOf);

        // then
        expect(linkedBefore).toEqual([coreUri]);
        expect(linkedAfter).toEqual([created]);
        expect(imported).toEqual([created]);
    });

    test('a created file that shadows the file of a jar is linked when the document is built again', async () => {
        // given
        const services = servicesFor({ workspaceFolders: ['rebuilt'], home: 'home' });
        const document = await documentAt(services, 'rebuilt/test.dl');
        await services.shared.workspace.DocumentBuilder.build([document], VALIDATED);
        folder.write({ [`rebuilt/${PATH}`]: SHADOWING_M });
        const created = uriOf(`rebuilt/${PATH}`).toString();

        // when
        await services.shared.workspace.DocumentBuilder.build([document], VALIDATED);
        const linked = linkedDocumentsOf(document);
        const imported = importedDocumentsOf(services, document).map(uriStringOf);

        // then
        expect(linked).toEqual([created]);
        expect(imported).toEqual([created]);
    });

    test('after the file is deleted, the import finds the file of the jar', async () => {
        // given
        const services = servicesFor({ workspaceFolders: ['deleted'], home: 'home' });
        const document = await documentAt(services, 'deleted/test.dl');
        await services.shared.workspace.DocumentBuilder.build([document], VALIDATED);
        const shadowing = uriOf(`deleted/${PATH}`);
        const shadowingUri = shadowing.toString();
        const linkedBefore = linkedDocumentsOf(document);
        folder.delete(`deleted/${PATH}`);
        const coreJar = folder.pathOf('home/modules/core.jar');
        const coreUri = jarEntryUri(coreJar, PATH).toString();

        // when
        await services.shared.workspace.DocumentBuilder.update([], [shadowing]);
        const linkedAfter = linkedDocumentsOf(document);
        const imported = importedDocumentsOf(services, document).map(uriStringOf);

        // then
        expect(linkedBefore).toEqual([shadowingUri]);
        expect(linkedAfter).toEqual([coreUri]);
        expect(imported).toEqual([coreUri]);
    });

    test('after the file is deleted, an import without names that link to it finds the file of the jar', async () => {
        // given
        const services = servicesFor({ workspaceFolders: ['deleted-unused'], home: 'home' });
        const document = await documentAt(services, 'deleted-unused/test.dl');
        await services.shared.workspace.DocumentBuilder.build([document], VALIDATED);
        const shadowing = uriOf(`deleted-unused/${PATH}`);
        const shadowingUri = shadowing.toString();
        const importedBefore = importedDocumentsOf(services, document).map(uriStringOf);
        folder.delete(`deleted-unused/${PATH}`);
        const coreJar = folder.pathOf('home/modules/core.jar');
        const coreUri = jarEntryUri(coreJar, PATH).toString();

        // when
        await services.shared.workspace.DocumentBuilder.update([], [shadowing]);
        const importedAfter = importedDocumentsOf(services, document).map(uriStringOf);

        // then
        expect(importedBefore).toEqual([shadowingUri]);
        expect(importedAfter).toEqual([coreUri]);
    });
});

/**
 * @returns The URI of the document of the node.
 */
function documentUriOf(node: AstNode | undefined): string | undefined {
    if(node === undefined) {
        return undefined;
    }

    const document = AstUtils.getDocument(node);

    return document.uri.toString();
}

/**
 * @returns The URIs of the documents that the references `data '…'` of the problem link to.
 */
function dataDocumentsOf(document: LangiumDocument): string[] {
    const root = document.parseResult.value;
    const references: TypeDefinitionReference[] = AstUtils.streamAst(root)
                                                          .filter(isTypeDefinitionReference)
                                                          .toArray();
    const uris = references.map(reference => documentUriOf(reference.definition?.ref));

    return [...new Set(uris)].filter(uri => uri !== undefined);
}

/**
 * @returns The document of the file at the path below the test folder.
 */
async function documentAt(services: EvoalServices, path: string): Promise<LangiumDocument> {
    const uri = uriOf(path);

    return services.shared.workspace.LangiumDocuments.getOrCreateDocument(uri);
}

/**
 * @returns The documents that the imports of the document name, as the services found them.
 */
function importedDocumentsOf(services: EvoalServices, document: LangiumDocument): LangiumDocument[] {
    const root = document.parseResult.value;
    const imports = isModule(root) ? root.imports : [];

    return imports.map(importStatement => services.shared.imports.ImportedModules.documentOf(importStatement))
                  .filter(imported => imported !== undefined);
}

/**
 * @returns The URIs of the documents that the names of the document link to, `(none)` for a name
 *   that does not link.
 */
function linkedDocumentsOf(document: LangiumDocument): string[] {
    return (document.references as Reference[]).map(reference => documentUriOf(reference.ref) ?? '(none)');
}

/**
 * @returns The services with a definition source of the settings, whose folders and home are paths
 *   below the test folder, except absolute and relative folders of the search path.
 */
function servicesFor(settings: DefinitionSourceSettings): EvoalServices {
    const workspaceFolders = settings.workspaceFolders?.map(workspaceFolder => folder.pathOf(workspaceFolder));
    const home = settings.home === undefined ? undefined : folder.pathOf(settings.home);
    const source = createDefinitionSource({ ...settings, workspaceFolders, home });

    return createEvoalServices({ ...NodeFileSystem, definitionSource: source });
}

/**
 * @returns The URI of the document as a string.
 */
function uriStringOf(document: LangiumDocument): string {
    return document.uri.toString();
}
