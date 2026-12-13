import { readFileSync } from 'node:fs';

/** The URL of the folder of the modules and plugins of EvoAl, three folders above the package. */
const EVOAL_URL = new URL('../../../evoal/', import.meta.url);

/**
 * @param folder The folder of the module or plugin, e.g. `core/de.evoal.core.main`.
 * @param path The path of the file in its resources, e.g. `de/evoal/core/constraints.dl`.
 * @returns The text of the DL file, so that the tests use the types of EvoAl and not copies of them.
 */
export function coreDefinitions(folder: string, path: string): string {
    const url = new URL(`${folder}/src/main/resources/${path}`, EVOAL_URL);

    return readFileSync(url, 'utf-8');
}

/** The files with the annotation types of core, by their paths. */
export const CONSTRAINTS = {
    'de/evoal/core/constraints.dl': coreDefinitions('core/de.evoal.core.main', 'de/evoal/core/constraints.dl')
};
