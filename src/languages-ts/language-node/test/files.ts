import { createWriteStream, mkdirSync, mkdtempSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { dirname, join } from 'node:path';
import { pipeline } from 'node:stream/promises';

import yazl from 'yazl';

/**
 * A temporary folder with files and jars for a test.
 */
export class TestFolder {
    /** The path of the folder. */
    readonly root: string;

    constructor() {
        const prefix = join(tmpdir(), 'evoal-language-node-');
        this.root = mkdtempSync(prefix);
    }

    /**
     * Deletes the file at the path below the folder.
     */
    delete(path: string): void {
        const file = this.pathOf(path);
        rmSync(file);
    }

    /**
     * @returns The absolute path of the path below the folder.
     */
    pathOf(path: string): string {
        return join(this.root, path);
    }

    /**
     * Deletes the folder with its content.
     */
    remove(): void {
        rmSync(this.root, { recursive: true, force: true });
    }

    /**
     * Writes the files below the folder, by their paths.
     */
    write(files: Record<string, string>): void {
        for(const [path, text] of Object.entries(files)) {
            const file = this.pathOf(path);
            const folder = dirname(file);
            mkdirSync(folder, { recursive: true });
            writeFileSync(file, text);
        }
    }

    /**
     * Writes a jar below the folder with the files, by their paths in the jar.
     */
    async writeJar(path: string, files: Record<string, string>): Promise<void> {
        const jar = new yazl.ZipFile();
        for(const [entry, text] of Object.entries(files)) {
            const content = Buffer.from(text, 'utf-8');
            jar.addBuffer(content, entry);
        }

        jar.end();

        const file = this.pathOf(path);
        const folder = dirname(file);
        mkdirSync(folder, { recursive: true });
        const output = createWriteStream(file);
        await pipeline(jar.outputStream, output);
    }
}
