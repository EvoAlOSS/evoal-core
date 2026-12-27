import { execFile, execFileSync } from 'node:child_process';
import { chmodSync, existsSync, mkdirSync, readdirSync, readFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

import { afterAll, beforeAll, describe, expect, test } from 'vitest';

import type { ExportedIndex } from '../src/cli/exported-folder.js';
import { TestFolder } from './files.js';
import { RELEASE_SEARCH_PATH, REPOSITORY } from './repository.js';

/** The folder of the package, where the bundle script is. */
const PACKAGE_FOLDER = join(dirname(fileURLToPath(import.meta.url)), '..');

/** The tool as `npm run build` writes it. */
const TOOL = join(PACKAGE_FOLDER, 'out/cli/main.js');

/** How long a start of the tool may take, in milliseconds. */
const TIMEOUT = 20_000;

/** What the tool printed, and its exit code. */
interface Result {
    readonly code: number;
    readonly stderr: string;
    readonly stdout: string[];
}

let folder: TestFolder;

beforeAll(async () => {
    folder = new TestFolder();
    folder.write({
        'work/valid.dl': `
            import "definitions" from 'de.x.m';
            module 'valid' { type 'T' extends 'A' {} }`,
        'work/search.dl': [
            "import \"definitions\" from 'lib.wrong';",
            "module 'search' {",
            "    const real 'b' := \"text\"; const integer 'a' := true;",
            '}'
        ].join('\n'),
        'work/lib/wrong.dl': "module 'wrong' { const string 'c' := 1; }",
        'work/shared.dl': "import \"definitions\" from 'both'; module 'shared' { type 'T' extends 'First' {} }",
        'work/warning.dl': `
            import "definitions" from 'de.x.w';
            module 'warning' {
                type 'T' { 'a' : optional real := 1.0; }
                def real 'ratio'();
                const integer 'i' := 'ratio'();
            }`,
        'work/deprecated.dl': "module 'deprecated' { type 'T' { 'a' : array int; 'b' : integer; } }",
        'work/text.txt': '',
        'first/both.dl': "module 'both' { type 'First' {} }",
        'second/both.dl': "module 'both' { type 'Second' {} }",
        'outside/main.dl': "import \"definitions\" from 'local'; module 'main' { type 'T' extends 'Local' {} }",
        'work/local.dl': "module 'local' { type 'Local' {} }",
        'work/unreadable/secret.dl': "module 'secret' {}",
        'work/full/note.txt': 'stays'
    });
    mkdirSync(folder.pathOf('empty'));
    await folder.writeJar('home/modules/core.jar', {
        'de/x/m.dl': "module 'de.x.m' { type 'A' {} }",
        'de/x/w.dl': "module 'de.x.w' { type 'W' { 'a' : optional real := 1.0; } }"
    });
    await folder.writeJar('home/plugins/p/p.jar', { 'de/x/p.dl': "module 'de.x.p' { const real 'v' := \"text\"; }" });
    await folder.writeJar('jars/a.jar', {
        'de/x/j.dl': "module 'de.x.j' { type 'A' {} }",
        'de/x/i.dl': "import \"definitions\" from 'de.x.j'; module 'de.x.i' { type 'I' extends 'A' {} }"
    });
    await folder.writeJar('jars/b.jar', { 'de/x/j.dl': "module 'de.x.j' { type 'B' {} }" });
    folder.write({ 'work/jar-user.dl': "import \"definitions\" from 'de.x.j'; module 'jar-user' { type 'T' extends 'A' {} }" });
});

afterAll(() => {
    folder.remove();
});

/**
 * Starts the built tool in a process of its own, with the folder `work` of the test folder as its current folder.
 */
function run(...args: string[]): Promise<Result> {
    return runFile(TOOL, args);
}

/**
 * Starts the tool of the file in a process of its own, with the folder `work` of the test folder as its current
 *   folder.
 */
function runFile(tool: string, args: readonly string[]): Promise<Result> {
    return new Promise(resolve => {
        execFile(process.execPath, [tool, ...args], { cwd: folder.pathOf('work') }, (error, stdout, stderr) => {
            const code = error === null ? 0 : Number(error.code);
            resolve({ code, stderr, stdout: stdout.split('\n').filter(line => line !== '') });
        });
    });
}

describe('given a configuration to check', () => {
    test('one without errors prints nothing, its imports come from the installation', async () => {
        // when
        const result = await run('check', 'valid.dl', '--home', folder.pathOf('home'));

        // then
        expect(result).toEqual({ code: 0, stderr: '', stdout: [] });
    }, TIMEOUT);

    test('of two --home, the last is used, so that a --home of the user wins over evoal-lang.sh', async () => {
        // when
        const result = await run('check', 'valid.dl', '--home', '../first', '--home', '../home');

        // then
        expect(result).toEqual({ code: 0, stderr: '', stdout: [] });
    }, TIMEOUT);

    test('without an installation, only the folders are searched', async () => {
        // when
        const { code, stdout } = await run('check', 'valid.dl');

        // then
        expect(code).toBe(1);
        expect(stdout[0]).toMatch(/^valid\.dl:2:\d+: error: The module 'de\.x\.m' /);
    }, TIMEOUT);

    test('errors in the file and in an imported file are sorted by file, line and column', async () => {
        // when
        const { code, stderr, stdout } = await run('check', 'search.dl');

        // then
        expect(stdout).toEqual([
            "lib/wrong.dl:1:38: error: 'c' expects a string, but the value is a number.",
            "search.dl:3:23: error: 'b' expects a real, but the value is the string \"text\".",
            "search.dl:3:52: error: 'a' expects an integer, but the value is a boolean."
        ]);
        expect({ code, stderr }).toEqual({ code: 1, stderr: '' });
    }, TIMEOUT);

    test('an error in a file of a jar is printed with the jar and the path in it', async () => {
        // given
        folder.write({ 'work/plugin.dl': "import \"definitions\" from 'de.x.p'; module 'plugin' {}" });

        // when
        const { code, stdout } = await run('check', 'plugin.dl', '--home', '../home');

        // then
        const jar = folder.pathOf('home/plugins/p/p.jar');
        expect(stdout).toEqual([
            `${jar}!/de/x/p.dl:1:37: error: 'v' expects a real, but the value is the string "text".`
        ]);
        expect(code).toBe(1);
    }, TIMEOUT);

    test.skipIf(process.platform === 'win32')('an installation can have more jars than files can be open', async () => {
        // given
        const module = { 'de/x/m.dl': "module 'de.x.m' { type 'A' {} }" };
        for(let index = 0; index < 100; index++) {
            await folder.writeJar(`many/modules/${String(index).padStart(3, '0')}.jar`, index === 99 ? module : {});
        }

        // when
        const command = 'ulimit -n 64 && exec "$0" "$@"';
        const args = [TOOL, 'check', 'valid.dl', '--home', '../many'];
        const output = execFileSync('sh', ['-c', command, process.execPath, ...args], {
            cwd: folder.pathOf('work'),
            encoding: 'utf-8'
        });

        // then
        expect(output).toBe('');
    }, TIMEOUT);

    test('a warning is no error, and warnings of jars and information are not printed', async () => {
        // when
        const { code, stdout } = await run('check', 'warning.dl', '--home', '../home');

        // then
        expect(stdout).toEqual([
            "warning.dl:4:34: warning: The optional attribute 'a' has a default value, which is used when no value "
            + 'is given.'
        ]);
        expect(code).toBe(0);
    }, TIMEOUT);

    test('the old name of the type integer is a warning', async () => {
        // when
        const { code, stdout } = await run('check', 'deprecated.dl');

        // then
        expect(stdout).toEqual(["deprecated.dl:1:46: warning: 'int' is deprecated, use 'integer'."]);
        expect(code).toBe(0);
    }, TIMEOUT);

    test('the folders of --search-path are searched in their order', async () => {
        // when
        const first = await run('check', 'shared.dl', '--search-path', '../first', '--search-path', '../second');
        const second = await run('check', 'shared.dl', '--search-path', '../second', '--search-path', '../first');

        // then
        expect(first).toEqual({ code: 0, stderr: '', stdout: [] });
        expect(second.code).toBe(1);
        expect(second.stdout).toHaveLength(1);
        expect(second.stdout[0]).toContain('First');
    }, 2 * TIMEOUT);

    test('a file outside the current folder finds its imports in the current folder', async () => {
        // when
        const result = await run('check', '../outside/main.dl');

        // then
        expect(result).toEqual({ code: 0, stderr: '', stdout: [] });
    }, TIMEOUT);

    test('a jar link at which a run stops is named once on the standard error, the check goes on', async () => {
        // given
        await folder.writeJar('warn-home/modules/core.jar', { 'de/x/m.dl': "module 'de.x.m' { type 'A' {} }" });
        folder.linkFolder('warn-home/modules/cyclic.jar', 'warn-home/modules/cyclic.jar');
        folder.linkFolder('warn-home/modules/broken.jar', 'warn-home/modules/missing.jar');
        const cyclicJar = folder.pathOf('warn-home/modules/cyclic.jar');
        const warning = `The jar ${cyclicJar} is a symbolic link that cannot be followed (ELOOP) and is left out. `
                        + 'A run stops at it.';

        // when
        const result = await run('check', 'valid.dl', '--home', '../warn-home');

        // then
        expect(result).toEqual({ code: 0, stderr: `evoal-lang: ${warning}\n`, stdout: [] });
    }, TIMEOUT);

    test('a module of a plugin folder that is a symbolic link is found, as in a run', async () => {
        // given
        await folder.writeJar('linked-home/modules/core.jar', { 'de/x/m.dl': "module 'de.x.m' { type 'A' {} }" });
        await folder.writeJar('coffee-build/coffee/coffee.jar', {
            'de/x/coffee.dl': "import \"definitions\" from 'de.x.m'; module 'de.x.coffee' { type 'C' extends 'A' {} }"
        });
        folder.linkFolder('linked-home/plugins/coffee', 'coffee-build/coffee');
        folder.write({
            'work/coffee.dl': "import \"definitions\" from 'de.x.coffee'; module 'coffee' { type 'T' extends 'C' {} }"
        });

        // when
        const result = await run('check', 'coffee.dl', '--home', '../linked-home');

        // then
        expect(result).toEqual({ code: 0, stderr: '', stdout: [] });
    }, TIMEOUT);
});

describe('given the tool bundled into one file, as the release has it', () => {
    /** The bundled tool. */
    let bundledTool: string;

    beforeAll(() => {
        execFileSync(process.execPath, ['scripts/bundle-server.ts', folder.pathOf('bundle')], { cwd: PACKAGE_FOLDER });
        bundledTool = folder.pathOf('bundle/evoal-lang.cjs');
    }, 3 * TIMEOUT);

    test('a configuration without errors has the exit code 0', async () => {
        // when
        const result = await runFile(bundledTool, ['check', 'valid.dl', '--home', '../home']);

        // then
        expect(result).toEqual({ code: 0, stderr: '', stdout: [] });
    }, TIMEOUT);

    test('a configuration with errors has the exit code 1, and the errors are printed', async () => {
        // when
        const result = await runFile(bundledTool, ['check', 'search.dl']);

        // then
        expect(result.stdout).toHaveLength(3);
        expect(result.stdout[0]).toMatch(/^lib\/wrong\.dl:1:38: error: /);
        expect(result.code).toBe(1);
    }, TIMEOUT);
});

describe('given a configuration to export', () => {
    test('the output folder has its files, and the missing folders above it are created', async () => {
        // when
        const result = await run('export', 'valid.dl', '--home', '../home', '--output', '../output/valid');

        // then
        const index = JSON.parse(readFileSync(folder.pathOf('output/valid/index.json'), 'utf-8')) as ExportedIndex;
        expect(result).toEqual({ code: 0, stderr: '', stdout: [] });
        const names = readdirSync(folder.pathOf('output/valid'));
        expect(names).toEqual(['0.json', '0.xmi', '1.json', '1.xmi', 'index.json']);
        expect(index.files.map(({ source }) => source)).toEqual([
            `jar:file:${folder.pathOf('home/modules/core.jar')}!/de/x/m.dl`,
            `file:${folder.pathOf('work/valid.dl')}`
        ]);
    }, TIMEOUT);

    test('an empty output folder can be used', async () => {
        // when
        const { code } = await run('export', 'local.dl', '--output', folder.pathOf('empty'));

        // then
        expect(code).toBe(0);
        expect(existsSync(folder.pathOf('empty/index.json'))).toBe(true);
    }, TIMEOUT);

    test('one with errors prints them and writes nothing', async () => {
        // when
        const { code, stdout } = await run('export', 'search.dl', '--output', '../output/errors');

        // then
        expect(code).toBe(1);
        expect(stdout).toHaveLength(3);
        expect(existsSync(folder.pathOf('output/errors'))).toBe(false);
    }, TIMEOUT);

    test('an output folder with files in it stays as it is', async () => {
        // when
        const { code, stderr } = await run('export', 'valid.dl', '--home', '../home', '--output', 'full');

        // then
        expect(code).toBe(2);
        expect(stderr).toBe('evoal-lang: The output folder full is not empty.\n');
        expect(readdirSync(folder.pathOf('work/full'))).toEqual(['note.txt']);
    }, TIMEOUT);
});

describe('given jars of --jar', () => {
    test('the imports come from the jars, without an installation', async () => {
        // when
        const result = await run('check', 'valid.dl', '--jar', '../home/modules/core.jar');

        // then
        expect(result).toEqual({ code: 0, stderr: '', stdout: [] });
    }, TIMEOUT);

    test.each([
        ['the first jar has the file', ['../jars/a.jar', '../jars/b.jar'], 0],
        ['the second jar has the file', ['../jars/b.jar', '../jars/a.jar'], 1]
    ])('the jars are searched in their order: %s', async (_, jars, expected) => {
        // when
        const { code } = await run('check', 'jar-user.dl', ...jars.flatMap(jar => ['--jar', jar]));

        // then
        expect(code).toBe(expected);
    }, TIMEOUT);

    test('the jars come after the jars of the installation', async () => {
        // given
        folder.write({ 'work/both-jars.dl': "import \"definitions\" from 'de.x.m'; module 'both-jars' { type 'T' extends 'A' {} }" });
        await folder.writeJar('jars/m.jar', { 'de/x/m.dl': "module 'de.x.m' { type 'Other' {} }" });

        // when
        const result = await run('check', 'both-jars.dl', '--home', '../home', '--jar', '../jars/m.jar');

        // then
        expect(result).toEqual({ code: 0, stderr: '', stdout: [] });
    }, TIMEOUT);

    test('the folders of the search path come before the jars', async () => {
        // given
        folder.write({ 'jar-folder/de/x/j.dl': "module 'de.x.j' { type 'Other' {} }" });

        // when
        const { code } = await run('check', 'jar-user.dl', '--search-path', '../jar-folder', '--jar', '../jars/a.jar');

        // then
        expect(code).toBe(1);
    }, TIMEOUT);
});

describe('given modules of --module', () => {
    test('a module is exported without a file, each module once and after its imports', async () => {
        // when
        const result = await run('export', '--module', 'de.x.i', '--module', 'de.x.j', '--jar', '../jars/a.jar',
                                 '--output', '../output/modules');

        // then
        const index = JSON.parse(readFileSync(folder.pathOf('output/modules/index.json'), 'utf-8')) as ExportedIndex;
        const jar = folder.pathOf('jars/a.jar');
        expect(result).toEqual({ code: 0, stderr: '', stdout: [] });
        expect(index.files.map(({ source }) => source)).toEqual([`jar:file:${jar}!/de/x/j.dl`,
                                                                 `jar:file:${jar}!/de/x/i.dl`]);
        expect(index.files[1].imports).toEqual(['0.xmi']);
    }, TIMEOUT);

    test('the modules come before the file, and a module that the file imports is exported once', async () => {
        // when
        const result = await run('export', 'valid.dl', '--module', 'de.x.w', '--module', 'de.x.m', '--home', '../home',
                                 '--output', '../output/with-file');

        // then
        const index = JSON.parse(readFileSync(folder.pathOf('output/with-file/index.json'), 'utf-8')) as ExportedIndex;
        const jar = folder.pathOf('home/modules/core.jar');
        expect(result).toEqual({ code: 0, stderr: '', stdout: [] });
        expect(index.files.map(({ source }) => source)).toEqual([
            `jar:file:${jar}!/de/x/w.dl`,
            `jar:file:${jar}!/de/x/m.dl`,
            `file:${folder.pathOf('work/valid.dl')}`
        ]);
    }, TIMEOUT);

    test('a module is found in the current folder first, as an import', async () => {
        // when
        const { code } = await run('export', '--module', 'local', '--output', '../output/local-module');

        // then
        const index = JSON.parse(readFileSync(folder.pathOf('output/local-module/index.json'), 'utf-8')) as ExportedIndex;
        expect(code).toBe(0);
        expect(index.files.map(({ source }) => source)).toEqual([`file:${folder.pathOf('work/local.dl')}`]);
    }, TIMEOUT);

    test('a module that is the file itself is exported once', async () => {
        // when
        const result = await run('export', 'local.dl', '--module', 'local', '--output', '../output/own-module');

        // then
        const index = JSON.parse(readFileSync(folder.pathOf('output/own-module/index.json'), 'utf-8')) as ExportedIndex;
        const models = readdirSync(folder.pathOf('output/own-module')).filter(file => file.endsWith('.xmi'));
        expect(result).toEqual({ code: 0, stderr: '', stdout: [] });
        expect(index.files.map(({ source }) => source)).toEqual([`file:${folder.pathOf('work/local.dl')}`]);
        expect(models).toEqual(['0.xmi']);
    }, TIMEOUT);

    test.each([
        ['the current folder comes before the search path and the jars', 'de.x.first', 'work/de/x/first.dl'],
        ['the search path comes before the jars', 'de.x.second', 'module-path/de/x/second.dl']
    ])('a module is found where an import finds it: %s', async (_, name, expected) => {
        // given
        folder.write({
            'work/de/x/first.dl': "module 'de.x.first' {}",
            'module-path/de/x/first.dl': "module 'de.x.first' {}",
            'module-path/de/x/second.dl': "module 'de.x.second' {}"
        });
        await folder.writeJar('jars/modules.jar', {
            'de/x/first.dl': "module 'de.x.first' {}",
            'de/x/second.dl': "module 'de.x.second' {}"
        });

        // when
        const result = await run('export', '--module', name, '--search-path', '../module-path',
                                 '--jar', '../jars/modules.jar', '--output', `../output/${name}`);

        // then
        const index = JSON.parse(readFileSync(folder.pathOf(`output/${name}/index.json`), 'utf-8')) as ExportedIndex;
        expect(result).toEqual({ code: 0, stderr: '', stdout: [] });
        expect(index.files.map(({ source }) => source)).toEqual([`file:${folder.pathOf(expected)}`]);
    }, TIMEOUT);

    test('an error in a module is printed and has the exit code 1', async () => {
        // when
        const { code, stdout } = await run('check', '--module', 'de.x.p', '--home', '../home');

        // then
        const jar = folder.pathOf('home/plugins/p/p.jar');
        expect(stdout).toEqual([
            `${jar}!/de/x/p.dl:1:37: error: 'v' expects a real, but the value is the string "text".`
        ]);
        expect(code).toBe(1);
    }, TIMEOUT);

    // DefinitionModules.java of core.main recognises the message with its exit code 2, and its test
    //   DefinitionModulesTest uses the same wording (MODULE_NOT_FOUND of StubTool.java)
    test('a module that is not found is named', async () => {
        // when
        const { code, stderr, stdout } = await run('check', '--module', 'de.x.none', '--home', '../home');

        // then
        expect(stderr).toBe('evoal-lang: The module de.x.none of --module is not found: no folder and no jar has '
                            + 'de/x/none.dl.\n');
        expect({ code, stdout }).toEqual({ code: 2, stdout: [] });
    }, TIMEOUT);
});

describe('given overrides of --override and --override-file', () => {
    /** The example of the stopping criteria, whose configuration the overrides change. */
    const EXAMPLE = join(REPOSITORY, 'src/evoal/plugins/de.evoal.optimisation.api/src/main/examples/stopping-criteria');

    /**
     * The folder of the example, for its DDL file, and the folders of main resources of the repository as the search
     *   path, instead of the jars of a release.
     */
    const SEARCH_PATH = ['stopping', ...RELEASE_SEARCH_PATH].flatMap(path => ['--search-path', path]);

    /** The override of the evaluation budget of the example. */
    const BUDGET = "/algorithm/'stopping-criteria'[evaluation-budget]/'maximum-evaluations' := 150";

    beforeAll(() => {
        const configuration = readFileSync(join(EXAMPLE, 'search.ol'), 'utf-8');
        folder.write({
            'work/stopping/search.ol': configuration,
            'work/stopping/search.ddl': readFileSync(join(EXAMPLE, 'search.ddl'), 'utf-8'),
            'work/wrong/search.ol': configuration.replace("'c1' := 2.0;", "'c1' := true;"),
            'work/overrides/valid.json': JSON.stringify([BUDGET, "/algorithm/'stopping-criteria' -= [iteration-count]"]),
            'work/overrides/unknown.json': JSON.stringify(['/algorithm/unknown := 1']),
            'work/overrides/invalid.json': '["/algorithm/unknown := 1"',
            'work/overrides/object.json': '{ "override": "/algorithm/unknown := 1" }',
            'work/overrides/number.json': '["/algorithm/unknown := 1", 2]'
        });
    });

    test.each([
        ['--override', BUDGET],
        [`--override=${BUDGET}`]
    ])('a valid override in %s gives no message', async (...override) => {
        // when
        const result = await run('check', 'stopping/search.ol', ...override, ...SEARCH_PATH);

        // then
        expect(result).toEqual({ code: 0, stderr: '', stdout: [] });
    }, TIMEOUT);

    test('the messages of the file keep their lines after an override over several lines', async () => {
        // when
        const result = await run('check', 'wrong/search.ol',
                                 "--override=/algorithm/'size-of-population' := 2 *\n\n10",
                                 "--override=/algorithm/'size-of-population' := 2.5", ...SEARCH_PATH);

        // then
        expect(result).toEqual({
            code: 1,
            stderr: '',
            stdout: [
                "wrong/search.ol:37:21: error: 'c1' expects a real, but the value is a boolean.",
                "wrong/search.ol (override 2):1:36: error: 'size-of-population' expects an integer, but the value is 2.5."
            ]
        });
    }, TIMEOUT);

    test('an override that cannot be applied is an error, the overrides after it still apply', async () => {
        // when
        const result = await run('check', 'stopping/search.ol', '--override', '/algorithm/unknown := 1',
                                 '--override', "/algorithm/'stopping-criteria' -= [iteration-count]", ...SEARCH_PATH);

        // then
        expect(result).toEqual({
            code: 1,
            stderr: '',
            stdout: ['stopping/search.ol (override 1):1:12: error: The path "/algorithm/unknown" selects no place: '
                     + "'unknown' is no attribute of 'particle-swarm-optimisation'."]
        });
    }, TIMEOUT);

    test('the overrides of a file apply after those of --override and are numbered after them', async () => {
        // when
        const valid = await run('check', 'stopping/search.ol', '--override-file', 'overrides/valid.json', ...SEARCH_PATH);
        const unknown = await run('check', 'stopping/search.ol', '--override', BUDGET, '--override-file',
                                  'overrides/unknown.json', ...SEARCH_PATH);

        // then
        expect(valid).toEqual({ code: 0, stderr: '', stdout: [] });
        expect(unknown).toEqual({
            code: 1,
            stderr: '',
            stdout: ['stopping/search.ol (override 2):1:12: error: The path "/algorithm/unknown" selects no place: '
                     + "'unknown' is no attribute of 'particle-swarm-optimisation'."]
        });
    }, TIMEOUT);

    test.each([
        ['missing.json', 'The file overrides/missing.json of --override-file cannot be read.'],
        ['invalid.json', 'The file overrides/invalid.json of --override-file is no valid JSON: '],
        ['object.json', 'The file overrides/object.json of --override-file has no JSON array of strings.'],
        ['number.json', 'The element 2 of the file overrides/number.json of --override-file is no string.']
    ])('the file %s of --override-file is named', async (name, message) => {
        // when
        const { code, stderr, stdout } = await run('check', 'stopping/search.ol', '--override-file', `overrides/${name}`,
                                                   ...SEARCH_PATH);

        // then
        expect(stderr).toContain(`evoal-lang: ${message}`);
        expect(stderr).not.toContain('Usage:');
        expect({ code, stdout }).toEqual({ code: 2, stdout: [] });
    }, TIMEOUT);

    test('the export has the overridden values, the index names the file as without overrides', async () => {
        // when
        const plain = await run('export', 'stopping/search.ol', '--output', '../output/plain', ...SEARCH_PATH);
        const overridden = await run('export', 'stopping/search.ol', '--output', '../output/overridden',
                                     '--override', BUDGET, '--override',
                                     "/algorithm/'stopping-criteria' -= [iteration-count]", ...SEARCH_PATH);

        // then
        expect(plain.code).toBe(0);
        expect(overridden).toEqual({ code: 0, stderr: '', stdout: [] });
        const index = readFileSync(folder.pathOf('output/overridden/index.json'), 'utf-8');
        expect(index).toBe(readFileSync(folder.pathOf('output/plain/index.json'), 'utf-8'));
        const configuration = (JSON.parse(index) as ExportedIndex).files.at(-1)!.texts;
        const sources = JSON.parse(readFileSync(folder.pathOf(`output/overridden/${configuration}`), 'utf-8')) as object;
        const texts = Object.values(sources as Record<string, unknown[]>).filter(source => source.length === 2);
        expect(texts).toContainEqual([52, '150']);
        expect(texts).not.toContainEqual([50, '1000']);
        expect(texts).toContainEqual([37, '2.0']);
    }, TIMEOUT);
});

describe('given the option --help', () => {
    test.each([
        ['alone', ['--help']],
        ['with a command and no file', ['check', '--help']],
        ['with a complete call', ['export', 'local.dl', '--output', '../output/help', '--help']],
        ['with wrong arguments', ['build', '--hom', '--output', '--help']]
    ])('%s, it only prints how the tool is called', async (_, args) => {
        // when
        const result = await run(...args);

        // then
        expect(result).toEqual({
            code: 0,
            stderr: '',
            stdout: [
                'Usage:',
                '  evoal-lang check [<file>] [<options>]',
                '  evoal-lang export [<file>] --output <folder> [<options>]',
                '  evoal-lang --help',
                'Options:',
                '  --home <folder>         an installation of EvoAl, whose jars are searched for imported files',
                '  --search-path <folder>  a folder that is searched for imported files, after the current folder',
                '  --jar <file>            a jar that is searched for imported files, after the installation',
                '  --module <name>         a DL module that is checked or exported as well, found as an import finds it',
                '  --override <text>       changes a value of the file before its checks, e.g. '
                + '"/algorithm/\'size-of-population\' := 40"',
                '  --override-file <file>  a JSON array of strings, each an override, applied after those of --override',
                'Each option except --home and --override-file can be repeated, the overrides apply in their order.',
                'With --module and without overrides, the file can be left out.'
            ]
        });
        expect(existsSync(folder.pathOf('output/help'))).toBe(false);
    }, TIMEOUT);
});

describe('given wrong arguments', () => {
    test('an empty output folder name does not write into the current folder', async () => {
        // given
        folder.write({ 'work/index.json': 'stays' });
        const before = readdirSync(folder.pathOf('work'));

        // when
        const { code, stderr, stdout } = await run('export', 'local.dl', '--output', '');

        // then
        expect(stderr).toContain('evoal-lang: The folder of --output is empty.\n');
        expect({ code, stdout }).toEqual({ code: 2, stdout: [] });
        expect(readdirSync(folder.pathOf('work'))).toEqual(before);
        expect(readFileSync(folder.pathOf('work/index.json'), 'utf-8')).toBe('stays');
    }, TIMEOUT);

    test.each([
        ['a missing file', ['check', 'missing.dl'], 'The file missing.dl cannot be read.'],
        ['a folder as the file', ['check', 'lib'], 'The file lib cannot be read.'],
        ['a file of another language', ['check', 'text.txt'],
         "text.txt has no extension of EvoAl's languages."],
        ['an installation without modules', ['check', 'valid.dl', '--home', '../first'],
         'The folder ../first of --home is no installation of EvoAl: it has no folder modules.'],
        ['a missing folder of the search path', ['check', 'valid.dl', '--search-path', 'nowhere'],
         'The folder nowhere of --search-path is missing or no folder.'],
        ['a missing jar', ['check', 'valid.dl', '--jar', 'nowhere.jar'], 'The jar nowhere.jar of --jar cannot be read.'],
        ['a file as the output folder', ['export', 'valid.dl', '--output', 'text.txt'],
         'The output text.txt is no folder or cannot be read.']
    ])('%s is named', async (_, args, message) => {
        // when
        const { code, stderr, stdout } = await run(...args);

        // then
        expect(stderr).toContain(message);
        expect(stderr).not.toContain('Usage:');
        expect({ code, stdout }).toEqual({ code: 2, stdout: [] });
    }, TIMEOUT);

    // root reads every file, e.g. in the CI image
    test.skipIf(process.getuid?.() === 0)('a file without the right to read it is named', async () => {
        // given
        chmodSync(folder.pathOf('work/unreadable/secret.dl'), 0o000);

        // when
        const { code, stderr } = await run('check', 'unreadable/secret.dl');

        // then
        expect(code).toBe(2);
        expect(stderr).toBe('evoal-lang: The file unreadable/secret.dl cannot be read.\n');
    }, TIMEOUT);

    test.each([
        ['no command', [], 'The command is missing.'],
        ['an unknown command', ['build', 'valid.dl'], "Unknown command 'build'."],
        ['no file', ['check'], 'The file is missing.'],
        ['two files', ['check', 'valid.dl', 'search.dl'], "Only one file can be given, but there is also 'search.dl'."],
        ['an empty file', ['check', ''], 'The file is empty.'],
        ['an empty installation', ['check', 'valid.dl', '--home', ''], 'The folder of --home is empty.'],
        ['an empty folder of the search path', ['check', 'valid.dl', '--search-path', '../first', '--search-path', ''],
         'A folder of --search-path is empty.'],
        ['an empty jar', ['check', 'valid.dl', '--jar', ''], 'A file of --jar is empty.'],
        ['an empty module', ['check', '--module', ''], 'A name of --module is empty.'],
        ['no file and no module', ['export', '--output', 'x', '--jar', '../jars/a.jar'], 'The file is missing.'],
        ['an override without a file', ['check', '--module', 'de.x.m', '--override', "/algorithm/'a' := 1"],
         'The file is missing: --override changes a value of the file.'],
        ['an override file without a file', ['check', '--module', 'de.x.m', '--override-file', 'o.json'],
         'The file is missing: --override-file changes a value of the file.'],
        ['an empty override file', ['check', 'valid.dl', '--override-file', ''], 'The file of --override-file is empty.'],
        ['an unknown option', ['check', 'valid.dl', '--hom', 'x'], "Unknown option '--hom'"],
        ['an export without an output folder', ['export', 'valid.dl'], 'The command export needs --output.'],
        ['a check with an output folder', ['check', 'valid.dl', '--output', 'x'], 'Only export has --output.']
    ])('%s prints how the tool is called', async (_, args, message) => {
        // when
        const { code, stderr, stdout } = await run(...args);

        // then
        expect(stderr).toContain(`evoal-lang: ${message}`);
        expect(stderr).toContain('Usage:\n  evoal-lang check [<file>]');
        expect({ code, stdout }).toEqual({ code: 2, stdout: [] });
    }, TIMEOUT);
});
