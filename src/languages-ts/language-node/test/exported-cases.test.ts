import { execFile } from 'node:child_process';
import { mkdtempSync, readFileSync, rmSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { dirname, join, relative } from 'node:path';
import { fileURLToPath } from 'node:url';

import { afterAll, describe, expect, test } from 'vitest';

import { describeModel, loadModels } from '../../language/test/exported-models.js';
import { INDEX_FILE, type ExportedIndex } from '../src/cli/exported-folder.js';
import { filesOfRepository, RELEASE_SEARCH_PATH, REPOSITORY } from './repository.js';

/** The tool as `npm run build` writes it. */
const TOOL = join(dirname(fileURLToPath(import.meta.url)), '..', 'out/cli/main.js');

/** How long an export of a case may take, in milliseconds. */
const TIMEOUT = 60_000;

/** The folder of test resources of a module, the root of the working folder in `arguments`. */
const TEST_RESOURCES_FOLDER = /^(.*\/src\/test\/resources)\//;

/**
 * The checked-in exported folders of the Java tests (`ci/export-test-models.md`), each a folder with the
 *   file `arguments` and the folder `export`, relative to the repository.
 */
const CASES = filesOfRepository('src/evoal/*/src/test/resources/*/exported/*/arguments').map(dirname);

/** A model of an exported folder, without the file it comes from. */
interface ExportedModelDescription {
    /** The name of its XMI file, e.g. `0.xmi`. */
    readonly model: string;
    /** The names of the models of its imports. */
    readonly imports: readonly string[];
    /** The lines and texts of its elements, as in `N.json`. */
    readonly texts: unknown;
    /** Its objects with their values, see {@link describeModel}. */
    readonly objects: readonly string[];
}

const temporary = mkdtempSync(join(tmpdir(), 'evoal-exported-cases-'));

afterAll(() => {
    rmSync(temporary, { recursive: true, force: true });
});

/**
 * Exports the case again as `ci/export-test-models.sh` does, but with the folders of main resources of the
 *   repository as the search path instead of the jars of a release.
 *
 * @param caseFolder The folder of the case, relative to the repository.
 * @returns The output folder.
 */
function exportAgain(caseFolder: string): Promise<string> {
    const [workingFolder, line] = readFileSync(join(REPOSITORY, caseFolder, 'arguments'), 'utf-8').split('\n');
    const resources = caseFolder.match(TEST_RESOURCES_FOLDER)?.[1] ?? '';
    const cwd = join(REPOSITORY, resources, workingFolder);
    const output = join(temporary, relative('src/evoal', caseFolder));
    const searchPath = RELEASE_SEARCH_PATH.flatMap(folder => ['--search-path', folder]);
    const args = [TOOL, 'export', ...line.trim().split(/\s+/), '--output', output, ...searchPath];

    return new Promise((resolve, reject) => {
        execFile(process.execPath, args, { cwd }, (error, stdout, stderr) => {
            if(error !== null) {
                reject(new Error(`The export of ${caseFolder} failed: ${stdout}${stderr}`));
            } else {
                resolve(output);
            }
        });
    });
}

/**
 * @param folder An exported folder.
 * @returns Its models in the order of its index, without the files that they come from.
 */
async function modelsIn(folder: string): Promise<ExportedModelDescription[]> {
    const index = JSON.parse(readFileSync(join(folder, INDEX_FILE), 'utf-8')) as ExportedIndex;
    const files = index.files.map(file => ({ name: file.model, xmi: readFileSync(join(folder, file.model)) }));
    const roots = await loadModels(files);

    return index.files.map((file, position) => ({
        model: file.model,
        imports: file.imports,
        texts: JSON.parse(readFileSync(join(folder, file.texts), 'utf-8')),
        objects: describeModel(roots[position])
    }));
}

describe('given the checked-in exported folders of the Java tests', () => {
    test('there are some', () => {
        // then
        expect(CASES.length).toBeGreaterThan(0);
    });

    test.each(CASES)('%s is what evoal-lang exports from its arguments now', async caseFolder => {
        // given
        const checkedIn = await modelsIn(join(REPOSITORY, caseFolder, 'export'));

        // when
        const output = await exportAgain(caseFolder);
        const exported = await modelsIn(output);

        // then
        expect(exported).toEqual(checkedIn);
    }, TIMEOUT);
});
