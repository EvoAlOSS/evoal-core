import { readdirSync, realpathSync, symlinkSync, type Dirent } from 'node:fs';
import { homedir } from 'node:os';
import { join } from 'node:path';

import {
    createEvoalServices,
    isModule,
    isTypeDefinitionReference,
    type DefinitionModule,
    type DefinitionSource,
    type EvoalServices,
    type TypeDefinitionReference
} from '@evoal/language';
import { AstUtils, URI, type AstNode, type LangiumDocument, type Reference } from 'langium';
import { NodeFileSystem } from 'langium/node';
import { afterAll, beforeAll, describe, expect, test, vi } from 'vitest';

import {
    createDefinitionSource,
    createWorkspaceDefinitionSource,
    isJarOf,
    jarEntryUri,
    searchPathOf,
    searchPathSettingsOf,
    type DefinitionSourceSettings,
    type SearchPathSettings
} from '../src/index.js';
import { createJarSource } from '../src/definition-sources.js';
import { pluginEntryOf, scanInstallation } from '../src/installation.js';
import { JarSource } from '../src/jar-source.js';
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

    test('a file in several jars is found in the first one, also if this jar is read more slowly', async () => {
        // given
        const manyFiles = Object.fromEntries(Array.from({ length: 2000 }, (_, index) => [`de/y/m${index}.dl`, '']));
        await folder.writeJar('several/modules/first.jar', { ...manyFiles, [PATH]: "module 'de.x.m' {}" });
        await folder.writeJar('several/modules/second.jar', { [PATH]: "module 'de.x.m' {}" });
        await folder.writeJar('several/plugins/a/a.jar', { [PATH]: "module 'de.x.m' {}" });
        const firstJar = folder.pathOf('several/modules/first.jar');

        // when
        const found = await find({ home: folder.pathOf('several') }, PATH, 'one/test.dl');

        // then
        expect(found).toBe(jarEntryUri(firstJar, PATH).toString());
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

describe('given a list of jars, as of --jar', () => {
    test('a file in several jars is found in the first one, also if this jar is read more slowly', async () => {
        // given
        const manyFiles = Object.fromEntries(Array.from({ length: 2000 }, (_, index) => [`de/y/m${index}.dl`, '']));
        await folder.writeJar('listed/first.jar', { ...manyFiles, [PATH]: "module 'de.x.m' {}" });
        await folder.writeJar('listed/second.jar', { [PATH]: "module 'de.x.m' {}" });
        const firstJar = folder.pathOf('listed/first.jar');
        const secondJar = folder.pathOf('listed/second.jar');
        const source = createJarSource([firstJar, secondJar]);
        const importer = uriOf('one/test.dl');

        // when
        const found = await source.find(PATH, importer);

        // then
        expect(found?.uri.toString()).toBe(jarEntryUri(firstJar, PATH).toString());
    });

    test('the tables of contents of all jars are read when the first file is searched', async () => {
        // given
        await folder.writeJar('read/first.jar', { [PATH]: "module 'de.x.m' {}" });
        await folder.writeJar('read/second.jar', { 'de/x/n.dl': "module 'de.x.n' {}" });
        const jars = ['read/first.jar', 'read/second.jar'].map(jar => folder.pathOf(jar));
        const source = createJarSource(jars);
        const importer = uriOf('one/test.dl');
        const read = vi.spyOn(JarSource.prototype, 'read');

        // when
        const readJars = await source.find(PATH, importer)
                                     .then(() => new Set(read.mock.contexts))
                                     .finally(() => read.mockRestore());

        // then
        expect(readJars.size).toBe(2);
    });
});

describe('given an installation with symbolic links', () => {
    /** A module in a plugin that extends the type `A` of `de.x.m` in `modules/`. */
    const COFFEE_DL = "import \"definitions\" from 'de.x.m'; module 'de.x.coffee' { type 'C' extends 'A' {} }";

    /** A module that imports `de.x.coffee` and extends its type `C`. */
    const IMPORTS_COFFEE = "import \"definitions\" from 'de.x.coffee'; module 'test' { type 'T' extends 'C' {} }";

    test('a module in a jar of a plugin folder that is a link is found and its names link', async () => {
        // given
        await folder.writeJar('linked-plugin-home/modules/core.jar', { [PATH]: "module 'de.x.m' { type 'A' {} }" });
        await folder.writeJar('linked-plugin-build/coffee/coffee.jar', { 'de/x/coffee.dl': COFFEE_DL });
        folder.linkFolder('linked-plugin-home/plugins/coffee', 'linked-plugin-build/coffee');
        folder.write({ 'linked-plugin/test.dl': IMPORTS_COFFEE });
        const services = servicesFor({ workspaceFolders: ['linked-plugin'], home: 'linked-plugin-home' });
        const document = await documentAt(services, 'linked-plugin/test.dl');
        const pluginJar = folder.pathOf('linked-plugin-home/plugins/coffee/coffee.jar');
        const coreJar = folder.pathOf('linked-plugin-home/modules/core.jar');

        // when
        await services.shared.workspace.DocumentBuilder.build([document], VALIDATED);
        const plugin = (document.parseResult.value as DefinitionModule).types[0].superType?.ref;
        const core = plugin?.superType?.ref;

        // then
        expect(plugin?.name).toBe('C');
        expect(documentUriOf(plugin)).toBe(jarEntryUri(pluginJar, 'de/x/coffee.dl').toString());
        expect(core?.name).toBe('A');
        expect(documentUriOf(core)).toBe(jarEntryUri(coreJar, PATH).toString());
        expect(document.diagnostics).toEqual([]);
    });

    test('a module in a jar in modules/ that is a link is found with the path of the link', async context => {
        // given
        await folder.writeJar('linked-module-build/core.jar', { [PATH]: "module 'de.x.m' {}" });
        // Windows allows links to files only with rights or in the developer mode
        context.skip(!folder.linkFile('linked-module-home/modules/core.jar', 'linked-module-build/core.jar'),
                     'links to files are not allowed');
        const jar = folder.pathOf('linked-module-home/modules/core.jar');

        // when
        const found = await find({ home: folder.pathOf('linked-module-home') }, PATH, 'one/test.dl');

        // then
        expect(found).toBe(jarEntryUri(jar, PATH).toString());
    });

    test('a module in a linked jar inside a plain plugin folder is found with the path of the link', async context => {
        // given
        await folder.writeJar('linked-jar-build/p.jar', { 'de/x/p.dl': "module 'de.x.p' {}" });
        // Windows allows links to files only with rights or in the developer mode
        context.skip(!folder.linkFile('linked-jar-home/plugins/p/p.jar', 'linked-jar-build/p.jar'),
                     'links to files are not allowed');
        const jar = folder.pathOf('linked-jar-home/plugins/p/p.jar');

        // when
        const found = await find({ home: folder.pathOf('linked-jar-home') }, 'de/x/p.dl', 'one/test.dl');

        // then
        expect(found).toBe(jarEntryUri(jar, 'de/x/p.dl').toString());
    });

    test('broken and cyclic links in plugins/ and modules/ are left out and the other jars are found', async () => {
        // given
        await folder.writeJar('broken-links-home/modules/core.jar', { [PATH]: "module 'de.x.m' {}" });
        await folder.writeJar('broken-links-home/plugins/p/p.jar', { 'de/x/p.dl': "module 'de.x.p' {}" });
        folder.linkFolder('broken-links-home/modules/a-broken.jar', 'broken-links-home/modules/missing.jar');
        folder.linkFolder('broken-links-home/modules/b-cyclic.jar', 'broken-links-home/modules/b-cyclic.jar');
        folder.linkFolder('broken-links-home/plugins/a-broken', 'broken-links-home/plugins/missing');
        folder.linkFolder('broken-links-home/plugins/b-cyclic', 'broken-links-home/plugins/b-cyclic');
        folder.linkFolder('broken-links-home/plugins/p/a-broken.jar', 'broken-links-home/plugins/p/missing.jar');
        folder.linkFolder('broken-links-home/plugins/p/b-cyclic.jar', 'broken-links-home/plugins/p/b-cyclic.jar');
        const home = folder.pathOf('broken-links-home');
        const coreJar = folder.pathOf('broken-links-home/modules/core.jar');
        const pluginJar = folder.pathOf('broken-links-home/plugins/p/p.jar');

        // when
        const core = await find({ home }, PATH, 'one/test.dl');
        const plugin = await find({ home }, 'de/x/p.dl', 'one/test.dl');
        const scan = scanInstallation(home);

        // then
        expect(core).toBe(jarEntryUri(coreJar, PATH).toString());
        expect(plugin).toBe(jarEntryUri(pluginJar, 'de/x/p.dl').toString());
        expect([...scan.pluginFolderNames]).toEqual(['p']);
        expect(scan.jars).toEqual([coreJar, pluginJar]);
        const cyclicJars = ['modules', 'plugins/p'].map(jarFolder => join(home, jarFolder, 'b-cyclic.jar'));
        // a run skips a jar link that points to nothing, but stops at a cyclic one
        expect(scan.problems).toEqual(cyclicJars.map(link => cyclicJarProblem(link)));
    });

    test('the targets of links that point to nothing are kept, resolved as far as they exist', async () => {
        // given
        await folder.writeJar('targets-home/plugins/p/p.jar', {});
        folder.write({ 'targets-build/README': '' });
        folder.linkFolder('targets-alias', 'targets-build');
        // relative link texts
        folder.linkFolder('targets-home/plugins/relative', 'targets-build/relative/target');
        folder.linkFolder('targets-home/modules/m.jar', 'targets-build/m/target/m.jar');
        folder.linkFolder('targets-home/plugins/p/j.jar', 'targets-alias/j.jar');
        // an absolute link text through a link
        const absoluteTarget = folder.pathOf('targets-alias/absolute/target');
        symlinkSync(absoluteTarget, folder.pathOf('targets-home/plugins/absolute'), 'junction');
        // left out: a hidden plugin folder and a cyclic link
        folder.linkFolder('targets-home/plugins/.old', 'targets-build/old');
        folder.linkFolder('targets-home/plugins/cyclic', 'targets-home/plugins/cyclic');
        const home = folder.pathOf('targets-home');
        const realBuild = realpathSync(folder.pathOf('targets-build'));
        const targets = ['absolute/target', 'j.jar', 'm/target/m.jar', 'relative/target'];
        const expectedTargets = targets.map(target => join(realBuild, target));

        // when
        const scan = scanInstallation(home);

        // then
        expect(scan.realPaths.pendingTargets.toSorted()).toEqual(expectedTargets);
        expect(scan.problems).toEqual([]);
    });

    test('links in a linked plugins/ lead from its real folder, missing modules/ and plugins/ are kept', () => {
        // given
        folder.write({ 'shared/plugins/README': '' });
        folder.linkFolder('shared-home/plugins', 'shared/plugins');
        // the link text is ../build/coffee, relative to the real folder shared/plugins
        folder.linkFolder('shared/plugins/coffee', 'shared/build/coffee');
        folder.linkFolder('shared-home/modules', 'shared/evoal/modules');
        // an installation that is a link to nothing
        folder.linkFolder('linked-home', 'shared/home');
        const realShared = realpathSync(folder.pathOf('shared'));
        const sharedTargets = ['build/coffee', 'evoal/modules'].map(target => join(realShared, target));
        const linkedHomeTargets = ['home/modules', 'home/plugins'].map(target => join(realShared, target));

        // when
        const sharedScan = scanInstallation(folder.pathOf('shared-home'));
        const linkedHomeScan = scanInstallation(folder.pathOf('linked-home'));

        // then
        expect(sharedScan.realPaths.pendingTargets.toSorted()).toEqual(sharedTargets);
        expect(linkedHomeScan.realPaths.pendingTargets.toSorted()).toEqual(linkedHomeTargets);
        expect([...sharedScan.problems, ...linkedHomeScan.problems]).toEqual([]);
    });

    test('a plugin folder that cannot be read is left out and named in the problems', async () => {
        // given
        await folder.writeJar('unreadable-home/modules/core.jar', { [PATH]: "module 'de.x.m' {}" });
        await folder.writeJar('unreadable-home/plugins/p/p.jar', { 'de/x/p.dl': "module 'de.x.p' {}" });
        const home = folder.pathOf('unreadable-home');
        const pluginFolder = join(home, 'plugins', 'p');
        // as root, e.g. in CI, a folder without rights can still be read, so the reader fails instead
        function readFolder(path: string): Dirent[] {
            if(path === pluginFolder) {
                const error = new Error('permission denied');
                throw Object.assign(error, { code: 'EACCES' });
            }

            return readdirSync(path, { withFileTypes: true });
        }

        // when
        const scan = scanInstallation(home, readFolder);

        // then
        expect(scan.jars).toEqual([join(home, 'modules', 'core.jar')]);
        expect(scan.problems).toEqual([
            `The plugin folder ${pluginFolder} cannot be read (EACCES) and is left out. A run stops at it.`
        ]);
    });

    test('a modules/ that exists but cannot be read is named in the problems, a missing one is not', async () => {
        // given
        await folder.writeJar('modules-unreadable-home/plugins/p/p.jar', {});
        folder.write({ 'modules-file-home/modules': 'no folder' });
        folder.linkFolder('modules-cyclic-home/modules', 'modules-cyclic-home/modules');
        folder.write({ 'modules-missing-home/README': '' });
        const unreadableModules = folder.pathOf('modules-unreadable-home/modules');
        // as root, e.g. in CI, a folder without rights can still be read, so the reader fails instead
        function readFolder(path: string): Dirent[] {
            if(path === unreadableModules) {
                const error = new Error('permission denied');
                throw Object.assign(error, { code: 'EACCES' });
            }

            return readdirSync(path, { withFileTypes: true });
        }
        function problemOf(home: string, code: string): string {
            const modules = join(folder.pathOf(home), 'modules');

            return `The folder ${modules} cannot be read (${code}) and is left out. A run stops at it.`;
        }
        const missingModules = join(realpathSync(folder.pathOf('modules-missing-home')), 'modules');

        // when
        const unreadable = scanInstallation(folder.pathOf('modules-unreadable-home'), readFolder);
        const file = scanInstallation(folder.pathOf('modules-file-home'));
        const cyclic = scanInstallation(folder.pathOf('modules-cyclic-home'));
        const missing = scanInstallation(folder.pathOf('modules-missing-home'));

        // then
        expect(unreadable.problems).toEqual([problemOf('modules-unreadable-home', 'EACCES')]);
        expect(unreadable.jars).toEqual([folder.pathOf('modules-unreadable-home/plugins/p/p.jar')]);
        expect(file.problems).toEqual([problemOf('modules-file-home', 'ENOTDIR')]);
        expect(cyclic.problems).toEqual([problemOf('modules-cyclic-home', 'ELOOP')]);
        expect(missing.problems).toEqual([]);
        expect(missing.realPaths.pendingTargets).toContain(missingModules);
    });
});

describe('given names that start with a dot', () => {
    test('a plugin folder whose name starts with . is left out, a jar whose name starts with . is found', async () => {
        // given
        await folder.writeJar('dot-home/plugins/.old-p/p.jar', { 'de/x/old.dl': "module 'de.x.old' {}" });
        await folder.writeJar('dot-home/plugins/p/.p.jar', { 'de/x/p.dl': "module 'de.x.p' {}" });
        await folder.writeJar('dot-home/modules/.core.jar', { [PATH]: "module 'de.x.m' {}" });
        folder.linkFolder('dot-home/plugins/.linked-p', 'dot-home/plugins/.old-p');
        const home = folder.pathOf('dot-home');
        const pluginJar = folder.pathOf('dot-home/plugins/p/.p.jar');
        const coreJar = folder.pathOf('dot-home/modules/.core.jar');

        // when
        const old = await find({ home }, 'de/x/old.dl', 'one/test.dl');
        const plugin = await find({ home }, 'de/x/p.dl', 'one/test.dl');
        const core = await find({ home }, PATH, 'one/test.dl');

        // then
        expect(old).toBeUndefined();
        expect(plugin).toBe(jarEntryUri(pluginJar, 'de/x/p.dl').toString());
        expect(core).toBe(jarEntryUri(coreJar, PATH).toString());
        expect([...scanInstallation(home).pluginFolderNames]).toEqual(['p']);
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

    test('a folder of the editor that starts with ~ is in the home folder of the user', () => {
        // given
        const { folders } = searchPathSettingsOf([undefined, ['~/shared']]);
        const settings = settingsWith({ folders });
        const importer = uriOf('one/test.dl');

        // when
        const entries = searchPathOf(settings, importer);

        // then
        expect(entries).toEqual([folder.pathOf('one'), join(homedir(), 'shared')]);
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

describe('given the settings of each workspace folder', () => {
    /**
     * @returns The path below the test folder of the file that the source of the workspace folders
     *   finds for the importing file, the URI if it is not a file, or `undefined` if it finds none.
     */
    async function findInWorkspace(folders: Record<string, SearchPathSettings>,
                                   outside: SearchPathSettings,
                                   importer: string): Promise<string | undefined> {
        const home = folder.pathOf('home');
        const folderSettings = Object.entries(folders).map(([path, settings]) => ({
            folder: folder.pathOf(path),
            settings: { home, ...settings }
        }));
        const source = createWorkspaceDefinitionSource(folderSettings, { home, ...outside });
        const file = await source.find(PATH, uriOf(importer));
        if(file?.uri.scheme !== 'file') {
            return file?.uri.toString();
        }

        return file.uri.fsPath.replace(`${folder.root}/`, '');
    }

    test('a file is found with the settings of the workspace folder of the importing file', async () => {
        // given
        const searchPath = folder.pathOf('search-path');
        const folders = { one: { ignoreRoot: true, folders: [searchPath] }, two: {} };

        // when
        const inOne = await findInWorkspace(folders, {}, 'one/test.dl');
        const inTwo = await findInWorkspace(folders, {}, 'two/test.dl');

        // then
        expect(inOne).toBe(`search-path/${PATH}`);
        expect(inTwo).toBe(`two/${PATH}`);
    });

    test('of nested workspace folders, the settings of the innermost one apply', async () => {
        // given
        const folders = { one: {}, 'one/sub': { mainFileDirectory: true, ignoreRoot: true } };

        // when
        const inSub = await findInWorkspace(folders, {}, 'one/sub/test.dl');
        const inOne = await findInWorkspace(folders, {}, 'one/test.dl');

        // then
        expect(inSub).toBe(`one/sub/${PATH}`);
        expect(inOne).toBe(`one/${PATH}`);
    });

    test('a file outside every workspace folder is found with the settings outside them', async () => {
        // given
        const searchPath = folder.pathOf('search-path');
        const folders = { one: {} };

        // when
        const outside = await findInWorkspace(folders, { folders: [searchPath] }, 'outside/test.dl');
        const inOne = await findInWorkspace(folders, { folders: [searchPath] }, 'one/test.dl');

        // then
        expect(outside).toBe(`search-path/${PATH}`);
        expect(inOne).toBe(`one/${PATH}`);
    });
});

describe('given a definition source that is replaced', () => {
    /** A module that imports `de.x.r` and extends its type `B`. */
    const IMPORTS_R = "import \"definitions\" from 'de.x.r'; module 'test' { type 'T' extends 'B' {} }";

    test('a replaced jar is read again', async () => {
        // given
        await folder.writeJar('replaced-home/modules/r.jar', { 'de/x/r.dl': "module 'de.x.r' { type 'A' {} }" });
        folder.write({ 'replaced/test.dl': IMPORTS_R });
        const settings = { workspaceFolders: ['replaced'], home: 'replaced-home' };
        const services = servicesFor(settings);
        const document = await documentAt(services, 'replaced/test.dl');
        const builder = services.shared.workspace.DocumentBuilder;
        await builder.build([document], VALIDATED);
        const linkedBefore = linkedDocumentsOf(document);
        await folder.writeJar('replaced-home/modules/r.jar', { 'de/x/r.dl': "module 'de.x.r' { type 'B' {} }" });
        const jar = folder.pathOf('replaced-home/modules/r.jar');
        const entry = jarEntryUri(jar, 'de/x/r.dl').toString();

        // when
        await builder.update([], []);
        const linkedWithOldSource = linkedDocumentsOf(document);
        await builder.replaceDefinitionSource(sourceFor(settings));
        const linkedAfter = linkedDocumentsOf(document);

        // then
        expect(linkedBefore).toEqual(['(none)']);
        expect(linkedWithOldSource).toEqual(['(none)']);
        expect(linkedAfter).toEqual([entry]);
    });

    test('a jar that is added to the installation is found', async () => {
        // given
        folder.write({ 'added/test.dl': IMPORTS_R, 'added-home/modules/README': 'no jar yet' });
        const settings = { workspaceFolders: ['added'], home: 'added-home' };
        const services = servicesFor(settings);
        const document = await documentAt(services, 'added/test.dl');
        const builder = services.shared.workspace.DocumentBuilder;
        await builder.build([document], VALIDATED);
        const importedBefore = importedDocumentsOf(services, document);
        await folder.writeJar('added-home/plugins/r/r.jar', { 'de/x/r.dl': "module 'de.x.r' { type 'B' {} }" });
        const jar = folder.pathOf('added-home/plugins/r/r.jar');
        const entry = jarEntryUri(jar, 'de/x/r.dl').toString();

        // when
        await builder.replaceDefinitionSource(sourceFor(settings));
        const linkedAfter = linkedDocumentsOf(document);

        // then
        expect(importedBefore).toEqual([]);
        expect(linkedAfter).toEqual([entry]);
    });
});

describe('given the files of an installation', () => {
    test.each([
        ['modules/core.jar', true],
        ['plugins/arff/arff.jar', true],
        ['plugins/arff/lib/x.jar', false],
        ['plugins/.old-arff/arff.jar', false],
        ['modules/.hidden.jar', true],
        ['plugins/x.jar', false],
        ['modules/core.txt', false],
        ['bin/launcher.jar', false],
        ['../other/modules/core.jar', false]
    ])('%s is a jar of the installation: %s', (file, expected) => {
        // given
        const home = folder.pathOf('home');
        const path = `${home}/${file}`;

        // when
        const isJar = isJarOf(home, path);

        // then
        expect(isJar).toBe(expected);
    });

    test.each([
        ['plugins/coffee', 'coffee'],
        ['plugins/x.jar', 'x.jar'],
        ['plugins/coffee/coffee.jar', undefined],
        ['plugins/.old-coffee', undefined],
        ['plugins', undefined],
        ['modules/core.jar', undefined],
        ['../other/plugins/coffee', undefined]
    ])('%s is the entry %s of plugins/', (file, expected) => {
        // given
        const home = folder.pathOf('home');
        const path = `${home}/${file}`;

        // when
        const entry = pluginEntryOf(home, path);

        // then
        expect(entry).toBe(expected);
    });
});

/**
 * @returns The problem of a jar that is a cyclic symbolic link, as the scan of an installation names it.
 */
function cyclicJarProblem(link: string): string {
    return `The jar ${link} is a symbolic link that cannot be followed (ELOOP) and is left out. A run stops at it.`;
}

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
    const source = sourceFor(settings);

    return createEvoalServices({ ...NodeFileSystem, definitionSource: source });
}

/**
 * @returns A definition source of the settings, whose folders and home are paths below the test
 *   folder, except absolute and relative folders of the search path. The list of the jars is read
 *   now.
 */
function sourceFor(settings: DefinitionSourceSettings): DefinitionSource {
    const workspaceFolders = settings.workspaceFolders?.map(workspaceFolder => folder.pathOf(workspaceFolder));
    const home = settings.home === undefined ? undefined : folder.pathOf(settings.home);

    return createDefinitionSource({ ...settings, workspaceFolders, home });
}

/**
 * @returns The URI of the document as a string.
 */
function uriStringOf(document: LangiumDocument): string {
    return document.uri.toString();
}
