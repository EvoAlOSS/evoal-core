import { readdirSync, type Dirent } from 'node:fs';
import { dirname, isAbsolute, join, relative, resolve, sep } from 'node:path';

import { firstOf, type DefinitionFile, type DefinitionSource } from '@evoal/language';
import type { URI } from 'langium';

import { FolderSource } from './folder-source.js';
import { JarSource } from './jar-source.js';

/**
 * Where the files of imported modules are searched, as the settings of the editor say.
 */
export interface DefinitionSourceSettings {
    /** The workspace folders, e.g. the folder of an example. */
    workspaceFolders?: string[];
    /**
     * The folders of the search path, `evoal.search-path.folders`. A relative folder is resolved
     *   against the workspace folder of the importing document.
     */
    folders?: string[];
    /**
     * Whether the workspace folder of the importing document is left out of the search path,
     *   `evoal.search-path.ignore-root`.
     */
    ignoreRoot?: boolean;
    /**
     * Whether the folder of the importing document comes first in the search path,
     *   `evoal.search-path.main-file-directory`.
     */
    mainFileDirectory?: boolean;
    /** The installation of EvoAl, `evoal.home`. */
    home?: string;
}

/**
 * @returns A source that finds a file in the search path of the importing document (see
 *   {@link searchPathOf}), then in the jars of the installation, each in their order. For a file
 *   that an import loaded, e.g. from a jar or from a folder outside the workspace, the importing
 *   document is the one that started the import chain, so its imports are found with the search
 *   path of that document.
 */
export function createDefinitionSource(settings: DefinitionSourceSettings): DefinitionSource {
    const jarPaths = settings.home === undefined ? [] : jarsOf(settings.home);
    const jarSources = jarPaths.map(jar => new JarSource(jar));
    const jars = firstOf(...jarSources);

    return {
        async find(path: string, importer: URI): Promise<DefinitionFile | undefined> {
            const folders = searchPathOf(settings, importer);
            const folderSources = folders.map(folder => new FolderSource(folder));
            const source = firstOf(...folderSources, jars);

            return source.find(path, importer);
        }
    };
}

/**
 * The search path of an importing document has these folders, in this order:
 *
 * 1. the folder of the document, if `mainFileDirectory` is on and the document is a file,
 * 2. the workspace folder that contains the document, unless `ignoreRoot` is on,
 * 3. the `folders`, relative ones resolved against that workspace folder.
 *
 * Other workspace folders are never searched. A document outside every workspace folder, e.g. a
 *   file in a jar, has no workspace folder and only the absolute `folders`. This applies only to
 *   such a document that was opened itself: a file that an import loaded finds its imports with the
 *   search path of the document that started the import chain.
 *
 * @param settings The settings of the search path.
 * @param importer The URI of the importing document.
 * @returns The folders of the search path, each once.
 */
export function searchPathOf(settings: DefinitionSourceSettings, importer: URI): string[] {
    const file = importer.scheme === 'file' ? importer.fsPath : undefined;
    const workspaceFolders = settings.workspaceFolders ?? [];
    const root = file === undefined ? undefined : workspaceFolderOf(file, workspaceFolders);
    const entries: string[] = [];
    if(settings.mainFileDirectory && file !== undefined) {
        const fileDirectory = dirname(file);
        entries.push(fileDirectory);
    }

    if(root !== undefined && !settings.ignoreRoot) {
        entries.push(root);
    }

    for(const folder of settings.folders ?? []) {
        if(isAbsolute(folder)) {
            entries.push(folder);
        } else if(root !== undefined) {
            const resolvedFolder = resolve(root, folder);
            entries.push(resolvedFolder);
        }
    }

    return [...new Set(entries)];
}

/**
 * @returns Whether the file is below the folder.
 */
function contains(folder: string, file: string): boolean {
    const path = relative(folder, file);
    const [first] = path.split(sep);

    return path !== '' && first !== '..' && !isAbsolute(path);
}

/**
 * @returns The entries of the folder, none if it does not exist.
 */
function entriesOf(folder: string): Dirent[] {
    try {
        return readdirSync(folder, { withFileTypes: true });
    } catch {
        return [];
    }
}

/**
 * @returns The folders in the folder, in the order of their paths.
 */
function foldersIn(folder: string): string[] {
    return entriesOf(folder).filter(entry => entry.isDirectory())
                            .map(entry => join(folder, entry.name))
                            .toSorted();
}

/**
 * @returns The jars of the installation, `modules/*.jar` and `plugins/<plugin>/*.jar`, in the order
 *   of their paths.
 */
function jarsOf(home: string): string[] {
    const modulesFolder = join(home, 'modules');
    const pluginsFolder = join(home, 'plugins');
    const modules = jarsIn(modulesFolder);
    const plugins = foldersIn(pluginsFolder).flatMap(jarsIn);

    return [...modules, ...plugins];
}

/**
 * @returns The jars in the folder, in the order of their paths.
 */
function jarsIn(folder: string): string[] {
    return entriesOf(folder).filter(entry => entry.isFile() && entry.name.endsWith('.jar'))
                            .map(entry => join(folder, entry.name))
                            .toSorted();
}

/**
 * @returns The workspace folder that contains the file, the innermost one if they are nested, or
 *   `undefined` if none contains it.
 */
function workspaceFolderOf(file: string, workspaceFolders: string[]): string | undefined {
    return workspaceFolders.map(folder => resolve(folder))
                           .filter(folder => contains(folder, file))
                           .toSorted((first, second) => second.length - first.length)
                           .at(0);
}
