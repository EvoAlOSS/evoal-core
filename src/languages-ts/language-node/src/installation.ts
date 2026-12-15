import { readdirSync, type Dirent } from 'node:fs';
import { join, relative, sep } from 'node:path';

import { errorCodeOf, realPathOf, resolvedPathOf, statusOfEntry, type EntryStatus } from './file-entries.js';

/**
 * The entries of a folder that a scan read, or why it could not read them.
 */
interface FolderEntries {
    /** The entries, none if the folder cannot be read. */
    readonly entries: readonly ScannedEntry[];
    /**
     * The code of the error of reading the folder, e.g. `ENOENT` if it does not exist, also if a
     *   symbolic link on its path points to nothing, `undefined` if it was read.
     */
    readonly error: string | undefined;
    /** The path of the folder. */
    readonly folder: string;
}

/**
 * The jars that a definition source reads in a folder, and the messages about the folder or its jars
 *   at which a run stops.
 */
interface FolderJars {
    /** The jars, symbolic links to jars included, in the order of their paths. */
    readonly jars: readonly string[];
    /** The targets of the jar links that point to nothing, see {@link InstallationRealPaths.pendingTargets}. */
    readonly pendingTargets: readonly string[];
    /** The messages about the folder or its jars at which a run stops. */
    readonly problems: readonly string[];
}

/**
 * Reads the entries of a folder, as `readdir` with `withFileTypes` does.
 *
 * @throws Error If the folder does not exist or cannot be read.
 */
export type FolderReader = (folder: string) => Dirent[];

/**
 * The real paths of the files of an installation whose jars a definition source reads, in which
 *   symbolic links are resolved, e.g. the folder of a built plugin that `plugins/<plugin>` links to.
 */
export interface InstallationRealPaths {
    /** The real paths of `modules/` and of the plugin folders. */
    readonly jarFolders: readonly string[];
    /** The real paths of the jars. */
    readonly jars: readonly string[];
    /**
     * Where the files that a definition source would read but that do not exist would be, resolved
     *   as the system does (see {@link resolvedPathOf}), so that the definition source can be built
     *   again when they are created: the targets of plugin folders and jars that are symbolic links to
     *   nothing, e.g. the `target/` folder of a linked plugin that `mvn clean` deleted, and `modules/`
     *   and `plugins/` if they do not exist, e.g. if they or the installation are links to nothing.
     */
    readonly pendingTargets: readonly string[];
    /**
     * The real path of `plugins/` if it exists, e.g. a folder in a workspace folder that `plugins/`
     *   links to, so that a plugin folder that is added to it or deleted from it is seen.
     */
    readonly pluginsFolders: readonly string[];
}

/**
 * What a definition source reads of an installation, from one scan of its folders, so that the
 *   jars, the plugin folders and their real paths belong together.
 */
export interface InstallationScan {
    /**
     * The jars, `modules/*.jar` and `plugins/<plugin>/*.jar`, in the order of their paths. Plugin
     *   folders and jars can be symbolic links, as in a run, and their paths are those of the links.
     */
    readonly jars: readonly string[];
    /** The names of the plugin folders, e.g. `coffee` for `plugins/coffee`. */
    readonly pluginFolderNames: ReadonlySet<string>;
    /**
     * The messages about files that are left out but at which a run stops: a jar that is a symbolic
     *   link that cannot be followed for another reason than a missing target, and `modules/` or a
     *   plugin folder that exists but cannot be read.
     */
    readonly problems: readonly string[];
    /** The real paths of `modules/`, of the plugin folders and of the jars. */
    readonly realPaths: InstallationRealPaths;
}

/**
 * An entry of a folder with its kind, from one `stat` of a symbolic link (see {@link statusOfEntry}).
 */
interface ScannedEntry {
    /** The name of the entry. */
    readonly name: string;
    /** The path of the entry. */
    readonly path: string;
    /** The kind of the entry. */
    readonly status: EntryStatus;
}

/**
 * @returns The entries of the folder, none if it does not exist or cannot be read, and why.
 */
function entriesOf(folder: string, readFolder: FolderReader): FolderEntries {
    try {
        const entries = readFolder(folder).map(entry => scannedEntryOf(folder, entry));

        return { entries, error: undefined, folder };
    } catch(error) {
        const code = errorCodeOf(error);

        return { entries: [], error: code, folder };
    }
}

/**
 * @returns Whether the entry is a symbolic link that points to nothing.
 */
function isBrokenLink(entry: ScannedEntry): boolean {
    return entry.status.linkError === 'ENOENT';
}

/**
 * @param home The installation of EvoAl, `evoal.home`.
 * @param file The path of a file.
 * @returns Whether the file is a jar of the installation whose files a definition source finds:
 *   `modules/*.jar` or `plugins/<plugin>/*.jar`, where the name of the plugin folder does not start
 *   with `.` (see {@link scanInstallation}). A plugin folder and a jar can be symbolic links, and the
 *   path of a jar is then the path of the link, e.g. `plugins/coffee/coffee.jar` for a linked plugin
 *   folder `plugins/coffee`, as the definition source names it.
 */
export function isJarOf(home: string, file: string): boolean {
    if(!file.endsWith('.jar')) {
        return false;
    }

    const parts = relative(home, file).split(sep);
    const isModuleJar = parts.length === 2 && parts[0] === 'modules';
    const isPluginJar = parts.length === 3 && parts[0] === 'plugins' && isPluginName(parts[1]);

    return isModuleJar || isPluginJar;
}

/**
 * @returns Whether an entry of `plugins/` with the name can be a plugin folder: its name does not
 *   start with `.`.
 */
export function isPluginName(name: string): boolean {
    return !name.startsWith('.');
}

/**
 * @param entries The entries of the folder.
 * @returns The jars in the folder, symbolic links to jars included, in the order of their paths, the
 *   targets of jar links that point to nothing, and the messages about jar links at which a run
 *   stops. The path of a link is the path of the link, not of the file it points to.
 */
function jarsIn(entries: readonly ScannedEntry[]): FolderJars {
    const jarEntries = entries.filter(entry => entry.name.endsWith('.jar'));
    const jars = jarEntries.filter(entry => entry.status.isFile)
                           .map(entry => entry.path);
    const problems = jarEntries.flatMap(unfollowedJarProblemsOf);
    const pendingTargets = jarEntries.filter(isBrokenLink)
                                     .flatMap(entry => pendingTargetsOf(entry.path));

    return { jars: jars.toSorted(), pendingTargets, problems };
}

/**
 * @returns The jars in the plugin folder, the targets of jar links that point to nothing and the
 *   messages about jar links at which a run stops, see {@link jarsIn}, or no jars and a message
 *   about the folder if it cannot be read.
 */
function jarsInPluginFolder(folder: string, readFolder: FolderReader): FolderJars {
    const { entries, error } = entriesOf(folder, readFolder);
    if(error !== undefined) {
        const problem = `The plugin folder ${folder} cannot be read (${error}) and is left out. A run stops at it.`;

        return { jars: [], pendingTargets: [], problems: [problem] };
    }

    return jarsIn(entries);
}

/**
 * @param path The path of a file or a folder that does not exist, e.g. a symbolic link to nothing.
 * @returns Where the path leads, see {@link resolvedPathOf}, none if the links on it form a cycle.
 */
function pendingTargetsOf(path: string): string[] {
    const target = resolvedPathOf(path);

    return target === undefined ? [] : [target];
}

/**
 * @returns Where the folder would be if it does not exist, see {@link pendingTargetsOf}, otherwise
 *   none.
 */
function pendingTargetsOfFolder(folderEntries: FolderEntries): string[] {
    const isMissing = folderEntries.error === 'ENOENT';

    return isMissing ? pendingTargetsOf(folderEntries.folder) : [];
}

/**
 * @param home The installation of EvoAl, `evoal.home`.
 * @param file The path of a file or a folder.
 * @returns The name of the entry if the path is a direct entry of `plugins/` of the installation
 *   whose name does not start with `.`, e.g. `coffee` for `plugins/coffee`, otherwise `undefined`.
 */
export function pluginEntryOf(home: string, file: string): string | undefined {
    const parts = relative(home, file).split(sep);
    const isPluginEntry = parts.length === 2 && parts[0] === 'plugins' && isPluginName(parts[1]);

    return isPluginEntry ? parts[1] : undefined;
}

/**
 * @returns The entries of the folder.
 * @throws Error If the folder does not exist or cannot be read.
 */
function readEntries(folder: string): Dirent[] {
    return readdirSync(folder, { withFileTypes: true });
}

/**
 * Reads the jars and the plugin folders of an installation. A plugin folder is a folder in
 *   `plugins/` or a symbolic link to one, whose name does not start with `.`, as the launcher's
 *   `"${EVOAL_HOME}/plugins"/*` leaves such names out, while jars whose names start with `.` count, as
 *   Java reads them. A link that points to nothing, a cyclic link and a link that cannot be read are
 *   left out, and so are `modules/` and a plugin folder that cannot be read. Those at which a run
 *   stops are named in the {@link InstallationScan.problems}. Where the links that point to nothing
 *   would lead, and where `modules/` and `plugins/` would be if they do not exist, is kept in the
 *   {@link InstallationRealPaths.pendingTargets}.
 *
 * @param home The installation of EvoAl, `evoal.home`.
 * @param readFolder Reads the entries of a folder, e.g. one that fails for a test.
 * @returns What the definition source reads of the installation.
 */
export function scanInstallation(home: string, readFolder: FolderReader = readEntries): InstallationScan {
    const modulesFolder = join(home, 'modules');
    const pluginsFolder = join(home, 'plugins');
    const moduleEntries = entriesOf(modulesFolder, readFolder);
    const pluginsEntries = entriesOf(pluginsFolder, readFolder);
    const pluginEntries = pluginsEntries.entries.filter(entry => isPluginName(entry.name));
    const pluginFolders = pluginEntries.filter(entry => entry.status.isDirectory)
                                       .map(entry => entry.path)
                                       .toSorted();
    const moduleJars = jarsIn(moduleEntries.entries);
    const pluginJars = pluginFolders.map(folder => jarsInPluginFolder(folder, readFolder));
    const folderJars = [moduleJars, ...pluginJars];
    const jars = folderJars.flatMap(entry => entry.jars);
    const modulesProblems = unreadableModulesProblemsOf(moduleEntries);
    const jarProblems = folderJars.flatMap(entry => entry.problems);
    const problems = [...modulesProblems, ...jarProblems];
    const installationFolderTargets = [moduleEntries, pluginsEntries].flatMap(pendingTargetsOfFolder);
    const pluginLinkTargets = pluginEntries.filter(isBrokenLink)
                                           .flatMap(entry => pendingTargetsOf(entry.path));
    const jarLinkTargets = folderJars.flatMap(entry => entry.pendingTargets);
    const pendingTargets = [...installationFolderTargets, ...pluginLinkTargets, ...jarLinkTargets];
    const jarFolders = [modulesFolder, ...pluginFolders];
    const pluginFolderNames = pluginFolders.map(folder => relative(pluginsFolder, folder));
    const pluginsFolders = pluginsEntries.error === undefined ? [realPathOf(pluginsFolder)] : [];
    const realPaths = {
        jarFolders: jarFolders.map(realPathOf),
        jars: jars.map(realPathOf),
        pendingTargets,
        pluginsFolders
    };

    return { jars, pluginFolderNames: new Set(pluginFolderNames), problems, realPaths };
}

/**
 * @returns The entry with its kind, see {@link statusOfEntry}.
 */
function scannedEntryOf(folder: string, entry: Dirent): ScannedEntry {
    const path = join(folder, entry.name);
    const status = statusOfEntry(folder, entry);

    return { name: entry.name, path, status };
}

/**
 * @returns A message about the jar entry if it is a symbolic link at which a run stops, i.e. one
 *   that cannot be followed for another reason than a missing target: Java's module path skips a
 *   jar that vanishes, but stops at any other error. None otherwise.
 */
function unfollowedJarProblemsOf(entry: ScannedEntry): string[] {
    const code = entry.status.linkError;
    const stopsRun = code !== undefined && code !== 'ENOENT';

    return stopsRun
        ? [`The jar ${entry.path} is a symbolic link that cannot be followed (${code}) and is left out. `
           + 'A run stops at it.']
        : [];
}

/**
 * @returns A message about `modules/` if it exists but cannot be read, e.g. a file (`ENOTDIR`), a
 *   cyclic link (`ELOOP`) or a folder without rights (`EACCES`), since a run stops at it. None if it
 *   was read or does not exist, which counts as a pending target instead.
 */
function unreadableModulesProblemsOf(moduleEntries: FolderEntries): string[] {
    const code = moduleEntries.error;
    const stopsRun = code !== undefined && code !== 'ENOENT';

    return stopsRun
        ? [`The folder ${moduleEntries.folder} cannot be read (${code}) and is left out. A run stops at it.`]
        : [];
}
