import type { FileSystemNode, FileSystemProvider, URI } from 'langium';

/** The encoder of UTF-8 of Node and of the browsers, which the ES library of TypeScript does not declare. */
declare const TextEncoder: new() => { encode(text: string): Uint8Array };

/**
 * Gives Langium the files of another file system provider, but the text of an overridden file from memory, so that a
 *   document is parsed again from the text that the overrides changed while the file stays as it is. It needs neither
 *   Node nor a file system of its own.
 */
export class TextOverlayFileSystemProvider implements FileSystemProvider {
    /** The texts that replace those of the files, by the URIs of the files. */
    private readonly texts = new Map<string, string>();

    /**
     * @param files The provider of the files.
     */
    constructor(private readonly files: FileSystemProvider) {
    }

    exists(uri: URI): Promise<boolean> {
        return this.texts.has(uri.toString()) ? Promise.resolve(true) : this.files.exists(uri);
    }

    existsSync(uri: URI): boolean {
        return this.texts.has(uri.toString()) || this.files.existsSync(uri);
    }

    readBinary(uri: URI): Promise<Uint8Array> {
        const text = this.texts.get(uri.toString());

        return text === undefined ? this.files.readBinary(uri) : Promise.resolve(new TextEncoder().encode(text));
    }

    readBinarySync(uri: URI): Uint8Array {
        const text = this.texts.get(uri.toString());

        return text === undefined ? this.files.readBinarySync(uri) : new TextEncoder().encode(text);
    }

    readDirectory(uri: URI): Promise<FileSystemNode[]> {
        return this.files.readDirectory(uri);
    }

    readDirectorySync(uri: URI): FileSystemNode[] {
        return this.files.readDirectorySync(uri);
    }

    readFile(uri: URI): Promise<string> {
        const text = this.texts.get(uri.toString());

        return text === undefined ? this.files.readFile(uri) : Promise.resolve(text);
    }

    readFileSync(uri: URI): string {
        return this.texts.get(uri.toString()) ?? this.files.readFileSync(uri);
    }

    /**
     * Replaces the text of the file. Langium reads it when the document is updated.
     */
    replaceText(uri: URI, text: string): void {
        this.texts.set(uri.toString(), text);
    }

    stat(uri: URI): Promise<FileSystemNode> {
        return this.files.stat(uri);
    }

    statSync(uri: URI): FileSystemNode {
        return this.files.statSync(uri);
    }
}
