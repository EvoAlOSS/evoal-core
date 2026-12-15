import { createWriteStream, mkdirSync, mkdtempSync, rmSync, symlinkSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { dirname, join, relative } from 'node:path';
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
     * Creates a symbolic link below the folder, and the folders above it.
     */
    private link(path: string, target: string, type: 'file' | 'junction'): void {
        const link = this.pathOf(path);
        const folder = dirname(link);
        mkdirSync(folder, { recursive: true });
        const relativeTarget = relative(folder, this.pathOf(target)) || '.';
        symlinkSync(relativeTarget, link, type);
    }

    /**
     * Creates a symbolic link below the folder to a file.
     *
     * @param path The path of the link below the folder.
     * @param target The path below the folder that the link points to. The link holds it relative to
     *   its own folder, so that it also points to it in a container that mounts the test folder
     *   elsewhere.
     * @returns Whether the link was created, false if the system does not allow links to files
     *   (`EPERM`), as Windows without the rights or the developer mode.
     */
    linkFile(path: string, target: string): boolean {
        try {
            this.link(path, target, 'file');

            return true;
        } catch(error) {
            if((error as NodeJS.ErrnoException).code === 'EPERM') {
                return false;
            }

            throw error;
        }
    }

    /**
     * Creates a symbolic link below the folder to a folder, or to something that does not exist. It is
     *   a junction on Windows, which needs no rights there and which Node reports as a symbolic link.
     *
     * @param path The path of the link below the folder.
     * @param target The path below the folder that the link points to. The link holds it relative to
     *   its own folder, so that it also points to it in a container that mounts the test folder
     *   elsewhere. A junction on Windows holds it as an absolute path, since Node makes it absolute.
     */
    linkFolder(path: string, target: string): void {
        this.link(path, target, 'junction');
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
