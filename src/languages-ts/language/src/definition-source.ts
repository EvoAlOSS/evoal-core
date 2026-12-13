import type { URI } from 'langium';

/**
 * The scheme of the URIs of files in jars, e.g. `evoal-jar:/opt/evoal/modules/core.jar!de/evoal/core/math.dl`.
 *   The VS Code extension shows these files.
 */
export const JAR_SCHEME = 'evoal-jar';

/**
 * A file that a definition source holds.
 */
export interface DefinitionFile {
    /** The URI of the file. It is also the URI of the file's document. */
    readonly uri: URI;

    /**
     * @returns The text of the file.
     */
    text(): Promise<string>;
}

/**
 * Where the files of imported modules come from, e.g. a folder or a jar. An import names a file
 *   by its path below the source, e.g. `import "definitions" from 'de.evoal.core.math';` names
 *   `de/evoal/core/math.dl`. Where a source looks can depend on the importing document, e.g. on its
 *   workspace folder.
 */
export interface DefinitionSource {
    /**
     * @param path The path of the file below the source, with `/` between the folders.
     * @param importer The URI of the document that imports the file. For a file that an import
     *   loaded, it is the document that started the import chain, as at run time, where every file
     *   of a run finds its imports with the same search path.
     * @returns The file, or `undefined` if the source does not hold it.
     */
    find(path: string, importer: URI): Promise<DefinitionFile | undefined>;
}

/**
 * @param sources The sources in the order in which they are asked.
 * @returns A source that holds the files of all sources: a file comes from the first source
 *   that holds it.
 */
export function firstOf(...sources: DefinitionSource[]): DefinitionSource {
    return {
        async find(path: string, importer: URI): Promise<DefinitionFile | undefined> {
            for(const source of sources) {
                const file = await source.find(path, importer);
                if(file !== undefined) {
                    return file;
                }
            }

            return undefined;
        }
    };
}
