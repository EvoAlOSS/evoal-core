import { execFileSync } from 'node:child_process';
import { join } from 'node:path';
import { fileURLToPath } from 'node:url';

/** The repository, four folders above this file. */
export const REPOSITORY = fileURLToPath(new URL('../../../../', import.meta.url));

/** The folder of main resources, the root of the paths of the DL files in a jar of a release. */
const MAIN_RESOURCES_FOLDER = /^(.*\/src\/main\/resources)\//;

/**
 * @param patterns The patterns of the files, as git reads them, e.g. `*.dl`.
 * @returns The files of the repository that git knows and that match one of the patterns, relative to the
 *   repository, e.g. `src/evoal/core/de.evoal.core.main/src/main/resources/de/evoal/core/math.dl`.
 */
export function filesOfRepository(...patterns: string[]): string[] {
    return execFileSync('git', ['ls-files', '--', ...patterns], { cwd: REPOSITORY, encoding: 'utf-8' })
        .split('\n')
        .filter(file => file !== '');
}

/** The DSL files of the repository, relative to it. */
export const DSL_FILES = filesOfRepository('*.dl', '*.ddl', '*.ol', '*.generator', '*.mll');

/**
 * The search path of the jars of a release: the folders of main resources of the modules and plugins, as
 *   absolute paths, since the CI job has the source tree only.
 */
export const RELEASE_SEARCH_PATH = DSL_FILES.map(file => file.match(MAIN_RESOURCES_FOLDER)?.[1])
                                            .filter(folder => folder !== undefined)
                                            .filter((folder, index, folders) => folders.indexOf(folder) === index)
                                            .map(folder => join(REPOSITORY, folder));
