import { homedir } from 'node:os';
import { isAbsolute, join } from 'node:path';

import type { SearchPathSettings } from './definition-sources.js';

/** The start of a path in the user's home folder, `~` followed by a separator, e.g. `~/bin/evoal`. */
const HOME_FOLDER_PREFIX = /^~[/\\]/;

/**
 * The settings of the editor that the language server reads for each workspace folder, in the
 *   order of {@link searchPathSettingsOf}.
 */
export const SETTINGS = [
    'evoal.home',
    'evoal.search-path.folders',
    'evoal.search-path.ignore-root',
    'evoal.search-path.main-file-directory'
] as const;

/**
 * @param values The values of the {@link SETTINGS}, in their order, as the editor gives them. A value
 *   of the wrong type counts as not set, e.g. the old array `evoal.search-path`.
 * @param report Receives a message for each value that counts as not set although it is given, e.g.
 *   a relative `evoal.home`.
 * @returns The settings of the search path. A leading `~` of `evoal.home` is the user's home folder.
 */
export function searchPathSettingsOf(values: readonly unknown[],
                                     report?: (message: string) => void): SearchPathSettings {
    const [home, folders, ignoreRoot, mainFileDirectory] = values;

    return {
        home: homeOf(home, report),
        folders: Array.isArray(folders) ? folders.filter(isFolder) : undefined,
        ignoreRoot: ignoreRoot === true,
        mainFileDirectory: mainFileDirectory === true
    };
}

/**
 * @returns The installation that `evoal.home` names, with a leading `~` replaced by the user's home
 *   folder, or `undefined` if it is not set or relative. A relative one is reported.
 */
function homeOf(value: unknown, report?: (message: string) => void): string | undefined {
    if(typeof value !== 'string' || value.trim() === '') {
        return undefined;
    }

    const home = value.trim();
    const expanded = home === '~' || HOME_FOLDER_PREFIX.test(home) ? join(homedir(), home.substring(1)) : home;
    if(!isAbsolute(expanded)) {
        report?.(`The setting evoal.home '${home}' is a relative path and counts as not set. `
                 + 'Give an absolute path or one that starts with ~.');

        return undefined;
    }

    return expanded;
}

/**
 * @returns Whether the entry of `evoal.search-path.folders` names a folder.
 */
function isFolder(entry: unknown): entry is string {
    return typeof entry === 'string' && entry.trim() !== '';
}
