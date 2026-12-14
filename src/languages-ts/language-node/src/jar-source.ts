import { resolve } from 'node:path';
import { buffer } from 'node:stream/consumers';

import { IMPORT_EXTENSIONS, JAR_SCHEME, type DefinitionFile, type DefinitionSource } from '@evoal/language';
import { URI } from 'langium';
import yauzl from 'yauzl';

export { JAR_SCHEME };

/**
 * How many tables of contents are read at the same time. Each read keeps its jar open, and a process can only
 *   open a limited number of files.
 */
const MAX_READS = 16;

/** The codes of the errors of a process or a system that has too many open files. */
const TOO_MANY_FILES: ReadonlySet<string | undefined> = new Set(['EMFILE', 'ENFILE']);

/** How many tables of contents are read now. */
let reads = 0;

/** The reads that wait until another one ends, in their order. */
const waitingReads: (() => void)[] = [];

/** The extensions of the files that an import can name, with their dot, e.g. `.dl`. */
const IMPORTABLE_EXTENSIONS = [...IMPORT_EXTENSIONS.values()].map(extension => `.${extension}`);

/**
 * An entry of a jar.
 */
export interface JarEntry {
    /** The path of the jar in the file system. */
    readonly jar: string;
    /** The path of the entry in the jar, e.g. `de/evoal/core/math.dl`. */
    readonly entry: string;
}

/**
 * @param jar The path of the jar in the file system.
 * @param entry The path of the entry in the jar, e.g. `de/evoal/core/math.dl`.
 * @returns The URI of the entry, e.g. `evoal-jar:/opt/evoal/modules/core.jar!de/evoal/core/math.dl`. Its
 *   path is the path of the jar's file URI, with forward slashes and a leading slash also on
 *   Windows, then `!` and the entry. As a string, the URI is encoded, e.g. `!` is `%21`.
 */
export function jarEntryUri(jar: string, entry: string): URI {
    const jarUri = URI.file(jar);

    return URI.from({ scheme: JAR_SCHEME, path: `${jarUri.path}!${entry}` });
}

/**
 * @param uri The URI of an entry, as {@link jarEntryUri} builds it. A string has to be parsed with
 *   `URI.parse`, which decodes it.
 * @returns The jar and the entry of the URI, or `undefined` if it is not the URI of an entry of a jar.
 */
export function jarEntryOf(uri: URI): JarEntry | undefined {
    const separator = uri.path.lastIndexOf('!');
    if(uri.scheme !== JAR_SCHEME || separator < 0) {
        return undefined;
    }

    const jarPath = uri.path.substring(0, separator);
    const jarUri = URI.from({ scheme: 'file', path: jarPath });
    const entry = uri.path.substring(separator + 1);

    return { jar: jarUri.fsPath, entry };
}

/**
 * The DL, DDL and OL files in a jar, e.g. those of a module or a plugin of an installation. When
 *   the first file is searched, it reads the jar's table of contents once, to know the paths of these
 *   files. The text of a file is read only when it is asked for: each read opens the jar again and
 *   finds the entry in its table of contents, so that no jar stays open. A jar that is missing,
 *   unreadable or corrupt holds no files.
 */
export class JarSource implements DefinitionSource {
    /** The paths of the DL, DDL and OL files in the jar, read when the first file is searched or by {@link read}. */
    private entries: Promise<ReadonlySet<string>> | undefined;
    private readonly jar: string;

    /**
     * @param jar The jar, absolute or relative to the working folder.
     */
    constructor(jar: string) {
        this.jar = resolve(jar);
    }

    /**
     * Finds the file in the jar. The jar holds the same files for every importing document.
     *
     * @param path The path of the file in the jar, e.g. `de/evoal/core/math.dl`.
     * @returns The file, or `undefined` if the jar does not hold it.
     */
    async find(path: string): Promise<DefinitionFile | undefined> {
        const entries = await this.read();
        if(!entries.has(path)) {
            return undefined;
        }

        const jar = this.jar;
        const uri = jarEntryUri(jar, path);

        return { uri, text: () => readText(jar, path) };
    }

    /**
     * Reads the jar's table of contents, unless it is read already. A caller that searches several jars
     *   calls it for all of them, so that up to {@link MAX_READS} are read at the same time.
     *
     * @returns The paths of the DL, DDL and OL files in the jar, none if the jar is missing, unreadable or
     *   corrupt.
     * @throws Error If too many files are open. The next call reads the jar again.
     */
    read(): Promise<ReadonlySet<string>> {
        this.entries ??= inTurn(() => importableEntriesOf(this.jar)).catch((error: unknown) => {
            this.entries = undefined;

            throw error;
        });

        return this.entries;
    }
}

/**
 * Reads when fewer than {@link MAX_READS} other reads run, the reads that came before first.
 *
 * @returns What the read returns.
 */
async function inTurn<T>(read: () => Promise<T>): Promise<T> {
    if(reads < MAX_READS) {
        reads++;
    } else {
        // the read that ends leaves its place to this one
        await new Promise<void>(resolve => waitingReads.push(resolve));
    }

    try {
        return await read();
    } finally {
        const next = waitingReads.shift();
        if(next === undefined) {
            reads--;
        } else {
            next();
        }
    }
}

/**
 * Reads the table of contents of the jar, without the content of its entries.
 *
 * @returns The paths of the DL, DDL and OL files in the jar, none if the jar is missing,
 *   unreadable or corrupt.
 * @throws Error If too many files are open, which says nothing about the jar.
 */
async function importableEntriesOf(jar: string): Promise<ReadonlySet<string>> {
    const entries = new Set<string>();
    try {
        const zipFile = await yauzl.openPromise(jar, { lazyEntries: true });
        for await (const entry of zipFile.eachEntry()) {
            if(isImportable(entry.fileName)) {
                entries.add(entry.fileName);
            }
        }
    } catch(error) {
        if(TOO_MANY_FILES.has((error as NodeJS.ErrnoException).code)) {
            throw error;
        }

        return new Set();
    }

    return entries;
}

/**
 * @returns Whether an import can name the entry, e.g. `de/evoal/core/math.dl`.
 */
function isImportable(entry: string): boolean {
    return IMPORTABLE_EXTENSIONS.some(extension => entry.endsWith(extension));
}

/**
 * Reads the content of an entry of a jar. The jar is opened and its table of contents read to find
 *   the entry, since no jar is kept open between the reads. The jar is closed afterwards.
 *
 * @param jar The path of the jar in the file system.
 * @param path The path of the entry in the jar, e.g. `de/evoal/core/math.dl`.
 * @returns The content of the entry, or `undefined` if the jar has no such entry.
 * @throws Error If the jar is missing, unreadable or corrupt.
 */
export async function readJarEntry(jar: string, path: string): Promise<Buffer | undefined> {
    const zipFile = await yauzl.openPromise(jar, { lazyEntries: true, autoClose: false });
    try {
        for await (const entry of zipFile.eachEntry()) {
            if(entry.fileName === path) {
                const content = await zipFile.openReadStreamPromise(entry);

                return await buffer(content);
            }
        }
    } finally {
        zipFile.close();
    }

    return undefined;
}

/**
 * Reads the text of the entry, see {@link readJarEntry}.
 *
 * @returns The text of the entry in UTF-8.
 * @throws Error If the jar has no such entry or cannot be read.
 */
async function readText(jar: string, path: string): Promise<string> {
    const content = await readJarEntry(jar, path);
    if(content === undefined) {
        throw new Error(`The jar ${jar} has no entry ${path}.`);
    }

    return content.toString('utf-8');
}
