import type { FileSystemNode, URI } from 'langium';
import { NodeFileSystemProvider } from 'langium/node';

import { JAR_SCHEME, jarEntryOf, readJarEntry, type JarEntry } from './jar-source.js';

/**
 * Gives Langium the files of the file system and the files in jars, whose URIs have the scheme
 *   `evoal-jar` (see {@link jarEntryOf}). Langium reads a document through it when the document has
 *   to be read again and is not open in an editor, e.g. a file of a jar that an import loaded. A
 *   file in a jar can only be read asynchronously, and a jar has no folders for Langium.
 */
export class EvoalFileSystemProvider extends NodeFileSystemProvider {
    /**
     * @returns Whether the file exists, for a file in a jar whether the jar has the entry.
     */
    override async exists(uri: URI): Promise<boolean> {
        const entry = jarEntryOf(uri);
        if(entry === undefined) {
            return super.exists(uri);
        }

        const content = await contentOf(entry).catch(() => undefined);

        return content !== undefined;
    }

    /**
     * @throws Error For a file in a jar, which can only be read asynchronously.
     */
    override existsSync(uri: URI): boolean {
        rejectJar(uri);

        return super.existsSync(uri);
    }

    /**
     * @returns The content of the file.
     * @throws Error If the file or the entry of the jar does not exist.
     */
    override async readBinary(uri: URI): Promise<Uint8Array> {
        const entry = jarEntryOf(uri);
        if(entry === undefined) {
            return super.readBinary(uri);
        }

        return existingContentOf(entry);
    }

    /**
     * @throws Error For a file in a jar, which can only be read asynchronously.
     */
    override readBinarySync(uri: URI): Uint8Array {
        rejectJar(uri);

        return super.readBinarySync(uri);
    }

    /**
     * @returns The entries of the folder, none for a file in a jar.
     */
    override async readDirectory(uri: URI): Promise<FileSystemNode[]> {
        return uri.scheme === JAR_SCHEME ? [] : super.readDirectory(uri);
    }

    /**
     * @returns The entries of the folder, none for a file in a jar.
     */
    override readDirectorySync(uri: URI): FileSystemNode[] {
        return uri.scheme === JAR_SCHEME ? [] : super.readDirectorySync(uri);
    }

    /**
     * @returns The text of the file in UTF-8.
     * @throws Error If the file or the entry of the jar does not exist.
     */
    override async readFile(uri: URI): Promise<string> {
        const entry = jarEntryOf(uri);
        if(entry === undefined) {
            return super.readFile(uri);
        }

        const content = await existingContentOf(entry);

        return content.toString('utf-8');
    }

    /**
     * @throws Error For a file in a jar, which can only be read asynchronously.
     */
    override readFileSync(uri: URI): string {
        rejectJar(uri);

        return super.readFileSync(uri);
    }

    /**
     * @returns The kind of the node, a file for an entry of a jar.
     * @throws Error If the file or the entry of the jar does not exist.
     */
    override async stat(uri: URI): Promise<FileSystemNode> {
        const entry = jarEntryOf(uri);
        if(entry === undefined) {
            return super.stat(uri);
        }

        await existingContentOf(entry);

        return { isFile: true, isDirectory: false, uri };
    }

    /**
     * @throws Error For a file in a jar, which can only be read asynchronously.
     */
    override statSync(uri: URI): FileSystemNode {
        rejectJar(uri);

        return super.statSync(uri);
    }
}

/**
 * @returns The content of the entry, or `undefined` if the jar has no such entry.
 * @throws Error If the jar is missing, unreadable or corrupt.
 */
function contentOf(entry: JarEntry): Promise<Buffer | undefined> {
    return readJarEntry(entry.jar, entry.entry);
}

/**
 * @returns The content of the entry.
 * @throws Error If the jar has no such entry or cannot be read.
 */
async function existingContentOf(entry: JarEntry): Promise<Buffer> {
    const content = await contentOf(entry);
    if(content === undefined) {
        throw new Error(`The jar ${entry.jar} has no entry ${entry.entry}.`);
    }

    return content;
}

/**
 * @throws Error If the URI names a file in a jar, which can only be read asynchronously.
 */
function rejectJar(uri: URI): void {
    if(uri.scheme === JAR_SCHEME) {
        throw new Error(`The file ${uri.toString()} in a jar can only be read asynchronously.`);
    }
}
