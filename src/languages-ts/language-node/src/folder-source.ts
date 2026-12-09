import { readFile, stat } from 'node:fs/promises';
import { join, resolve } from 'node:path';

import type { DefinitionFile, DefinitionSource } from '@evoal/language';
import { URI } from 'langium';

/**
 * The files below a folder, e.g. a workspace folder or a folder of the search path.
 */
export class FolderSource implements DefinitionSource {
    private readonly folder: string;

    /**
     * @param folder The folder, absolute or relative to the working folder.
     */
    constructor(folder: string) {
        this.folder = resolve(folder);
    }

    /**
     * Finds the file below the folder. The folder holds the same files for every importing
     *   document.
     *
     * @param path The path of the file below the folder, e.g. `de/evoal/core/math.dl`.
     * @returns The file, or `undefined` if there is no such file below the folder.
     */
    async find(path: string): Promise<DefinitionFile | undefined> {
        const segments = path.split('/');
        const file = join(this.folder, ...segments);
        const isFile = await stat(file).then(stats => stats.isFile(), () => false);
        if(!isFile) {
            return undefined;
        }

        const uri = URI.file(file);

        return { uri, text: () => readFile(file, 'utf-8') };
    }
}
