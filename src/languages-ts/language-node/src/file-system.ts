import { lstatSync, readdirSync, type Dirent } from 'node:fs';
import { lstat, readdir } from 'node:fs/promises';

import { UriUtils, type FileSystemNode, type URI } from 'langium';
import { NodeFileSystemProvider } from 'langium/node';

import { readKindOfEntry, statusOfEntry, type EntryKind, type EvoalFileSystemNode } from './file-entries.js';
import { JAR_SCHEME, jarEntryOf, readJarEntry, type JarEntry } from './jar-source.js';

/**
 * Gives Langium the files of the file system and the files in jars, whose URIs have the scheme
 *   `evoal-jar` (see {@link jarEntryOf}). Langium reads a document through it when the document has
 *   to be read again and is not open in an editor, e.g. a file of a jar that an import loaded. A
 *   file in a jar can only be read asynchronously, and a jar has no folders for Langium. A symbolic
 *   link in the file system has the kind of what it points to and says that it is a link (see
 *   {@link EvoalFileSystemNode}), so that the walk of the workspace can follow it.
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
     * @returns The entries of the folder, none for a file in a jar. In a folder of the file system, a
     *   symbolic link is a folder if it points to a folder and a file if it points to a file, with
     *   the URI of the link. A link that points to nothing, a cyclic link or one that cannot be read
     *   is neither, so that Langium's walk of the workspace skips it.
     */
    override async readDirectory(uri: URI): Promise<FileSystemNode[]> {
        if(uri.scheme !== 'file') {
            return uri.scheme === JAR_SCHEME ? [] : super.readDirectory(uri);
        }

        const entries = await readdir(uri.fsPath, { withFileTypes: true });
        const nodes = entries.map(entry => readNodeOf(uri, entry));

        return Promise.all(nodes);
    }

    /**
     * @returns The entries of the folder as {@link readDirectory} gives them, read synchronously.
     */
    override readDirectorySync(uri: URI): FileSystemNode[] {
        if(uri.scheme !== 'file') {
            return uri.scheme === JAR_SCHEME ? [] : super.readDirectorySync(uri);
        }

        const entries = readdirSync(uri.fsPath, { withFileTypes: true });

        return entries.map(entry => nodeOf(uri, entry));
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
     * @returns The kind of the node, a file for an entry of a jar. A node of the file system says
     *   whether it is a symbolic link.
     * @throws Error If the file or the entry of the jar does not exist.
     */
    override async stat(uri: URI): Promise<FileSystemNode> {
        if(uri.scheme === 'file') {
            const targetStatus = super.stat(uri);
            const linkStatus = lstat(uri.fsPath);
            const [target, link] = await Promise.all([targetStatus, linkStatus]);
            const node: EvoalFileSystemNode = { ...target, isSymbolicLink: link.isSymbolicLink() };

            return node;
        }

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
        const target = super.statSync(uri);
        if(uri.scheme !== 'file') {
            return target;
        }

        const link = lstatSync(uri.fsPath);
        const node: EvoalFileSystemNode = { ...target, isSymbolicLink: link.isSymbolicLink() };

        return node;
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
 * @param folder The URI of the folder of the entry, a folder of the file system.
 * @param entry An entry that `readdir` with `withFileTypes` gave for the folder.
 * @returns The node of the entry, see {@link statusOfEntry}.
 */
function nodeOf(folder: URI, entry: Dirent): EvoalFileSystemNode {
    const kind = statusOfEntry(folder.fsPath, entry);

    return nodeWith(kind, folder, entry);
}

/**
 * @returns The node of the entry of the folder with the kind.
 */
function nodeWith(kind: EntryKind, folder: URI, entry: Dirent): EvoalFileSystemNode {
    const uri = UriUtils.joinPath(folder, entry.name);

    return { isDirectory: kind.isDirectory, isFile: kind.isFile, isSymbolicLink: kind.isSymbolicLink, uri };
}

/**
 * @param folder The URI of the folder of the entry, a folder of the file system.
 * @param entry An entry that `readdir` with `withFileTypes` gave for the folder.
 * @returns The node of the entry as {@link nodeOf} gives it, read asynchronously.
 */
async function readNodeOf(folder: URI, entry: Dirent): Promise<EvoalFileSystemNode> {
    const kind = await readKindOfEntry(folder.fsPath, entry);

    return nodeWith(kind, folder, entry);
}

/**
 * @throws Error If the URI names a file in a jar, which can only be read asynchronously.
 */
function rejectJar(uri: URI): void {
    if(uri.scheme === JAR_SCHEME) {
        throw new Error(`The file ${uri.toString()} in a jar can only be read asynchronously.`);
    }
}
