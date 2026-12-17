import { dirname, isAbsolute, resolve } from 'node:path';

import { firstOf, type DefinitionFile, type DefinitionSource } from '@evoal/language';
import type { URI } from 'langium';

import { isBelow } from './file-entries.js';
import { FolderSource } from './folder-source.js';
import { scanInstallation, type InstallationScan } from './installation.js';
import { JarSource } from './jar-source.js';

export { isJarOf } from './installation.js';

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
 * The settings of the search path of one workspace folder, without the workspace folders.
 */
export type SearchPathSettings = Omit<DefinitionSourceSettings, 'workspaceFolders'>;

/**
 * The settings of a workspace folder.
 */
export interface WorkspaceFolderSettings {
    /** The path of the workspace folder. */
    readonly folder: string;
    readonly settings: SearchPathSettings;
}

/**
 * @returns A source that finds a file in the search path of the importing document (see
 *   {@link searchPathOf}), then in the jars of the installation, each in their order. For a file
 *   that an import loaded, e.g. from a jar or from a folder outside the workspace, the importing
 *   document is the one that started the import chain, so its imports are found with the search
 *   path of that document. The list of the jars is read now, their tables of contents when
 *   the first file is searched in them.
 */
export function createDefinitionSource(settings: DefinitionSourceSettings): DefinitionSource {
    return createDefinitionSourceWith(settings, scanInstallation);
}

/**
 * Internal, not exported by the package.
 *
 * @param scanOf Reads the jars of an installation, e.g. a scan that the caller has already made.
 * @returns A source as {@link createDefinitionSource} gives it.
 */
export function createDefinitionSourceWith(settings: DefinitionSourceSettings,
                                           scanOf: (home: string) => InstallationScan): DefinitionSource {
    return definitionSourceOf(settings, home => jarSourceOfScan(home, scanOf));
}

/**
 * @param folders The workspace folders with their settings.
 * @param outside The settings of a document outside every workspace folder.
 * @returns A source that finds a file as {@link createDefinitionSource} does, with the settings of
 *   the workspace folder that contains the importing document, the innermost one if they are
 *   nested, or with the settings outside every workspace folder. The settings of each workspace
 *   folder can differ, e.g. in a workspace with several folders. Workspace folders with the same
 *   installation share the jars, whose tables of contents are read once.
 */
export function createWorkspaceDefinitionSource(folders: readonly WorkspaceFolderSettings[],
                                                outside: SearchPathSettings): DefinitionSource {
    return createWorkspaceDefinitionSourceWith(folders, outside, scanInstallation);
}

/**
 * Internal, not exported by the package.
 *
 * @param scanOf Reads the jars of an installation, e.g. a scan that the caller has already made.
 * @returns A source as {@link createWorkspaceDefinitionSource} gives it.
 */
export function createWorkspaceDefinitionSourceWith(folders: readonly WorkspaceFolderSettings[],
                                                    outside: SearchPathSettings,
                                                    scanOf: (home: string) => InstallationScan): DefinitionSource {
    const jarsByHome = new Map<string, DefinitionSource>();
    const sharedJarSourceOf = (home: string) => {
        const jars = jarsByHome.get(home) ?? jarSourceOfScan(home, scanOf);
        jarsByHome.set(home, jars);

        return jars;
    };
    const workspaceFolders = folders.map(entry => entry.folder);
    const sourceOf = (settings: SearchPathSettings) => definitionSourceOf({ ...settings, workspaceFolders },
                                                                          sharedJarSourceOf);
    const sources = new Map(folders.map(entry => [resolve(entry.folder), sourceOf(entry.settings)]));
    const outsideSource = sourceOf(outside);

    return {
        find(path: string, importer: URI): Promise<DefinitionFile | undefined> {
            const file = importer.scheme === 'file' ? importer.fsPath : undefined;
            const folder = file === undefined ? undefined : workspaceFolderOf(file, workspaceFolders);
            const source = folder === undefined ? outsideSource : sources.get(folder) ?? outsideSource;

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
 * @param jarSourceOf The source of the jars of an installation.
 * @returns A source that finds a file as {@link createDefinitionSource} does.
 */
function definitionSourceOf(settings: DefinitionSourceSettings,
                            jarSourceOf: (home: string) => DefinitionSource): DefinitionSource {
    const jars = settings.home === undefined ? firstOf() : jarSourceOf(settings.home);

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
 * Internal, not exported by the package.
 *
 * @param jars The jars, absolute or relative to the working folder, e.g. those of an installation in the
 *   order of their paths (see {@link scanInstallation}) or those of `--jar`.
 * @returns A source of the jars, each asked in their order. The tables of contents of all jars are read
 *   when the first file is searched, several at the same time, since reading them one after another takes
 *   most of the time of a check.
 */
export function createJarSource(jars: readonly string[]): DefinitionSource {
    const jarSources = jars.map(jar => new JarSource(jar));
    const source = firstOf(...jarSources);

    return {
        find(path: string, importer: URI): Promise<DefinitionFile | undefined> {
            // an error is not lost: the search reads this jar again if no jar before it has the file
            jarSources.forEach(jarSource => jarSource.read().catch(() => undefined));

            return source.find(path, importer);
        }
    };
}

/**
 * @returns The source of the jars of the installation, from its scan.
 */
function jarSourceOfScan(home: string, scanOf: (home: string) => InstallationScan): DefinitionSource {
    const scan = scanOf(home);

    return createJarSource(scan.jars);
}

/**
 * @returns The workspace folder that contains the file, the innermost one if they are nested, or
 *   `undefined` if none contains it.
 */
function workspaceFolderOf(file: string, workspaceFolders: string[]): string | undefined {
    return workspaceFolders.map(folder => resolve(folder))
                           .filter(folder => isBelow(folder, file))
                           .toSorted((first, second) => second.length - first.length)
                           .at(0);
}
