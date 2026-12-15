import { lstatSync, readlinkSync, realpathSync, statSync, type Dirent, type Stats } from 'node:fs';
import { stat } from 'node:fs/promises';
import { dirname, isAbsolute, join, parse, relative, resolve, sep } from 'node:path';

import type { FileSystemNode } from 'langium';

/**
 * Whether an entry of a folder is a file, a folder or a symbolic link. For a symbolic link,
 *   `isDirectory` and `isFile` are the kind of what the link points to, and neither for a link that
 *   points to nothing, a cyclic link or one that cannot be read.
 */
export interface EntryKind {
    readonly isDirectory: boolean;
    readonly isFile: boolean;
    readonly isSymbolicLink: boolean;
}

/**
 * The kind of an entry of a folder, see {@link EntryKind}, and for a symbolic link that cannot be
 *   followed why, from one `stat` of the link.
 */
export interface EntryStatus extends EntryKind {
    /**
     * The code of the error of `stat` of a symbolic link, e.g. `ENOENT` for a link that points to
     *   nothing or `ELOOP` for a cyclic link, `undefined` for a link that can be followed and for an
     *   entry that is no link.
     */
    readonly linkError: string | undefined;
}

/**
 * A node of the file system that says whether it is a symbolic link. For a link, `isDirectory` and
 *   `isFile` are the kind of what it points to.
 */
export interface EvoalFileSystemNode extends FileSystemNode {
    readonly isSymbolicLink: boolean;
}

/** The kind of a symbolic link that points to nothing, a cyclic link or one that cannot be read. */
const BROKEN_LINK: EntryKind = { isDirectory: false, isFile: false, isSymbolicLink: true };

/** The separators of the text of a symbolic link: Windows accepts both. */
const LINK_TEXT_SEPARATORS = sep === '\\' ? /[\\/]/ : /\//;

/**
 * How many symbolic links {@link resolvedPathOf} follows for one path at most, as Linux does
 *   (`MAXSYMLINKS`), so that it ends for a cycle.
 */
const MAX_LINKS = 40;

/**
 * @returns The code of the error of a call of the file system, e.g. `ENOENT`, or the error as text
 *   if it has none.
 */
export function errorCodeOf(error: unknown): string {
    return (error as NodeJS.ErrnoException).code ?? String(error);
}

/**
 * @param path A path below a workspace folder, or outside every workspace folder.
 * @returns The folders above the path, from its own folder up to the workspace folder that contains
 *   it, or up to the root of the file system.
 */
function foldersAbove(path: string, workspaceFolders: readonly string[]): string[] {
    const folders: string[] = [];
    let folder = dirname(path);
    for(;;) {
        folders.push(folder);
        const parent = dirname(folder);
        const current = folder;
        const isRoot = parent === folder;
        const isWorkspaceFolder = workspaceFolders.some(workspaceFolder => relative(workspaceFolder, current) === '');
        if(isRoot || isWorkspaceFolder) {
            return folders;
        }

        folder = parent;
    }
}

/**
 * A walk of the workspace follows a symbolic link to a folder or a file only if its target, by its
 *   real path, lies outside every workspace folder and holds none of them, since the files of a
 *   workspace folder are read under their own paths anyway. It does not follow a link whose target is
 *   a folder of the path that leads to the link or a folder above one, e.g. a link to the folder
 *   above it, since the walk would not end. The rule needs nothing but the paths, so it is the same
 *   at the start and for a link that is created later. A link that points to nothing, a cyclic link
 *   and one that cannot be read are not followed.
 *
 * @param link The path of the symbolic link.
 * @param workspaceFolders The paths of the workspace folders.
 * @returns Whether the walk follows the link.
 */
export function followsLink(link: string, workspaceFolders: readonly string[]): boolean {
    try {
        const target = realpathSync.native(link);
        const realWorkspaceFolders = workspaceFolders.map(realPathOf);
        const intoWorkspace = realWorkspaceFolders.some(folder => isSameOrBelow(folder, target));
        const holdsWorkspace = realWorkspaceFolders.some(folder => isSameOrBelow(target, folder));
        const foldersOnPath = foldersAbove(link, workspaceFolders);
        const closesCycle = foldersOnPath.map(folder => realpathSync.native(folder))
                                         .some(folder => isSameOrBelow(target, folder));
        const meetsWorkspace = intoWorkspace || holdsWorkspace;

        return !meetsWorkspace && !closesCycle;
    } catch {
        // a link that points to nothing (ENOENT), a cyclic link (ELOOP) or one that cannot be read (EACCES)
        return false;
    }
}

/**
 * @returns Whether the path is below the folder, not the folder itself.
 */
export function isBelow(folder: string, path: string): boolean {
    const relativePath = relative(folder, path);
    const [first] = relativePath.split(sep);

    return relativePath !== '' && first !== '..' && !isAbsolute(relativePath);
}

/**
 * @param path The path of a file or a folder.
 * @returns Whether the path is a folder or a symbolic link to a folder, false if it does not exist
 *   or cannot be read.
 */
export function isFolder(path: string): boolean {
    try {
        return statSync(path).isDirectory();
    } catch {
        return false;
    }
}

/**
 * @returns Whether the path is the folder or below it.
 */
export function isSameOrBelow(folder: string, path: string): boolean {
    const isSame = relative(folder, path) === '';

    return isSame || isBelow(folder, path);
}

/**
 * @param path The path of a file or a folder.
 * @returns Whether the path is a symbolic link, false if it does not exist or cannot be read.
 */
export function isSymbolicLink(path: string): boolean {
    try {
        return lstatSync(path).isSymbolicLink();
    } catch {
        return false;
    }
}

/**
 * @returns Whether the node is a symbolic link of the file system, as the file system provider of
 *   the language server reports it (see {@link EvoalFileSystemNode}).
 */
export function isSymbolicLinkNode(node: FileSystemNode): boolean {
    return 'isSymbolicLink' in node && node.isSymbolicLink === true;
}

/**
 * @param target The status of what a symbolic link points to.
 * @returns The kind of the link.
 */
function kindOfLinkTarget(target: Stats): EntryKind {
    return { isDirectory: target.isDirectory(), isFile: target.isFile(), isSymbolicLink: true };
}

/**
 * @returns The kind of an entry that is no symbolic link.
 */
function kindOfPlainEntry(entry: Dirent): EntryKind {
    return { isDirectory: entry.isDirectory(), isFile: entry.isFile(), isSymbolicLink: false };
}

/**
 * @returns The text of the symbolic link, `undefined` if it cannot be read.
 */
function linkTextOf(link: string): string | undefined {
    try {
        return readlinkSync(link);
    } catch {
        return undefined;
    }
}

/**
 * @returns The status of the path itself, not of what a symbolic link points to, `undefined` if it
 *   does not exist or cannot be read.
 */
function lstatOf(path: string): Stats | undefined {
    try {
        return lstatSync(path);
    } catch {
        return undefined;
    }
}

/**
 * @param folder The folder of the entry.
 * @param entry An entry that `readdir` with `withFileTypes` gave for the folder.
 * @returns The kind of the entry as {@link statusOfEntry} gives it, read asynchronously.
 */
export async function readKindOfEntry(folder: string, entry: Dirent): Promise<EntryKind> {
    if(!entry.isSymbolicLink()) {
        return kindOfPlainEntry(entry);
    }

    try {
        const path = join(folder, entry.name);
        const target = await stat(path);

        return kindOfLinkTarget(target);
    } catch {
        // a link that points to nothing (ENOENT), a cyclic link (ELOOP) or one that cannot be read (EACCES)
        return BROKEN_LINK;
    }
}

/**
 * @returns The real path of the path, the path itself if it does not exist or cannot be read. The
 *   native variant gives the letter case of the file system, e.g. on macOS and Windows.
 */
export function realPathOf(path: string): string {
    try {
        return realpathSync.native(path);
    } catch {
        return path;
    }
}

/**
 * Resolves a path that need not exist as the system does, e.g. the target of a symbolic link that
 *   points to nothing: name by name, each symbolic link on the way is followed, a relative text of a
 *   link against the real folder of the link, and `..` goes to the folder above the real folder. At
 *   the first name that does not exist, or cannot be read, the rest of the path is kept as it is.
 *
 * @param path The path, relative ones against the current folder.
 * @returns The path in which every symbolic link that exists is followed, with the letter case of
 *   the file system for the part that exists, e.g. `/shared/build/coffee` for
 *   `home/plugins/coffee` if `home/plugins` leads to `/shared/plugins` and `coffee` there to the
 *   missing `../build/coffee`. `undefined` if more than {@link MAX_LINKS} links are met, e.g. in a
 *   cycle.
 */
export function resolvedPathOf(path: string): string | undefined {
    const absolutePath = resolve(path);
    const { root } = parse(absolutePath);
    const names = absolutePath.slice(root.length).split(sep);
    let folder = root;
    let links = 0;
    while(names.length > 0) {
        const name = names.shift()!;
        const isCurrentFolder = name === '' || name === '.';
        if(isCurrentFolder) {
            continue;
        }

        if(name === '..') {
            folder = dirname(folder);
            continue;
        }

        const entry = join(folder, name);
        const status = lstatOf(entry);
        const isLink = status?.isSymbolicLink() ?? false;
        // a link that vanishes after lstat, or a Windows reparse point that readlink rejects
        const text = isLink ? linkTextOf(entry) : undefined;
        const isUnreadable = status === undefined || (isLink && text === undefined);
        if(isUnreadable) {
            const realFolder = realPathOf(folder);

            // join resolves a .. in the rest by the text, as the system does once a missing name appears
            //   as a plain folder, but not if it appears as a link, and not for a link that cannot be read
            return join(realFolder, name, ...names);
        }

        if(text === undefined) {
            folder = entry;
            continue;
        }

        links += 1;
        if(links > MAX_LINKS) {
            return undefined;
        }

        const textRoot = parse(text).root;
        const textNames = text.slice(textRoot.length).split(LINK_TEXT_SEPARATORS);
        names.unshift(...textNames);
        if(textRoot !== '') {
            folder = textRoot;
        }
    }

    return realPathOf(folder);
}

/**
 * @param folder The folder of the entry.
 * @param entry An entry that `readdir` with `withFileTypes` gave for the folder.
 * @returns The kind of the entry, see {@link EntryStatus}. Only a symbolic link is read again, with
 *   one `stat` of its path.
 */
export function statusOfEntry(folder: string, entry: Dirent): EntryStatus {
    if(!entry.isSymbolicLink()) {
        const kind = kindOfPlainEntry(entry);

        return { ...kind, linkError: undefined };
    }

    try {
        const path = join(folder, entry.name);
        const target = statSync(path);
        const kind = kindOfLinkTarget(target);

        return { ...kind, linkError: undefined };
    } catch(error) {
        // a link that points to nothing (ENOENT), a cyclic link (ELOOP) or one that cannot be read (EACCES)
        const linkError = errorCodeOf(error);

        return { ...BROKEN_LINK, linkError };
    }
}
