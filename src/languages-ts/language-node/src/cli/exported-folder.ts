import { mkdir, readdir, writeFile } from 'node:fs/promises';
import { join } from 'node:path';

import { JAR_SCHEME } from '@evoal/language';
import type { ExportedModel } from '@evoal/language/export';
import type { URI } from 'langium';

/** The version of the folder's format, which changes when a reader has to change. */
export const FORMAT_VERSION = 1;

/** The name of the file that lists the files of the configuration. */
export const INDEX_FILE = 'index.json';

/**
 * A file of the configuration in the {@link ExportedIndex}.
 */
export interface ExportedFile {
    /** The name of the XMI file, e.g. `0.xmi`. */
    readonly model: string;

    /** The name of the file with the lines and the texts of the elements, e.g. `0.json`. */
    readonly texts: string;

    /** Where the file comes from, see {@link sourceOf}. */
    readonly source: string;

    /** The `model` of each file that its imports name, in the order of the imports. */
    readonly imports: readonly string[];
}

/**
 * The content of {@link INDEX_FILE}.
 */
export interface ExportedIndex {
    /** The {@link FORMAT_VERSION}. */
    readonly version: number;

    /**
     * The files, each after the files that it imports, as far as cycles allow. The configuration is the last
     *   one, unless a module of `--module` imports it.
     */
    readonly files: readonly ExportedFile[];
}

/**
 * @param uri The URI of a file, or of an entry of a jar with the scheme `evoal-jar`.
 * @returns Where the file comes from, as an encoded URI that EMF and `java.net.URI` read, e.g.
 *   `file:/opt/a%20b/search.ol` or `jar:file:/opt/evoal/modules/core.main.jar!/de/evoal/core/math.dl`.
 */
export function sourceOf(uri: URI): string {
    if(uri.scheme !== JAR_SCHEME) {
        const host = uri.authority === '' ? '' : `//${uri.authority}`;

        return `${uri.scheme}:${host}${encodePath(uri.path)}`;
    }

    const separator = uri.path.lastIndexOf('!');
    const jar = uri.path.substring(0, separator);
    const entry = uri.path.substring(separator + 1);

    return `jar:file:${encodePath(jar)}!/${encodePath(entry)}`;
}

/**
 * @returns The path encoded for a URI. The colon of a drive of Windows stays, and `!` is encoded, since it
 *   separates a jar from its entry.
 */
function encodePath(path: string): string {
    return path.split('/')
               .map(encodeURIComponent)
               .join('/')
               .replaceAll('%3A', ':')
               .replaceAll('!', '%21');
}

/**
 * @param folder The output folder of an export.
 * @returns Whether the folder is missing or empty, so that no file of an earlier export stays in it.
 * @throws Error If the path is no folder or cannot be read.
 */
export async function isMissingOrEmpty(folder: string): Promise<boolean> {
    try {
        const entries = await readdir(folder);

        return entries.length === 0;
    } catch(error) {
        if((error as NodeJS.ErrnoException).code === 'ENOENT') {
            return true;
        }

        throw error;
    }
}

/**
 * Writes the models into the folder: for each model its XMI and a file with the lines and the texts of its
 *   elements, and then {@link INDEX_FILE}, which lists them.
 *
 * @param models The models, the configuration last.
 * @param folder The folder, which is created if it is missing.
 */
export async function writeExportedFolder(models: readonly ExportedModel[], folder: string): Promise<void> {
    await mkdir(folder, { recursive: true });
    const files = models.map(model => ({
        model: model.name,
        texts: model.name.replace(/\.xmi$/, '.json'),
        source: sourceOf(model.uri),
        imports: model.imports
    }));
    for(const [index, { model, texts }] of files.entries()) {
        await writeFile(join(folder, model), models[index].xmi);
        await writeFile(join(folder, texts), JSON.stringify(models[index].elements));
    }

    // the index comes last, so that a folder with an index is complete
    const content: ExportedIndex = { version: FORMAT_VERSION, files };
    await writeFile(join(folder, INDEX_FILE), `${JSON.stringify(content, undefined, 4)}\n`);
}
