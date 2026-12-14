import { homedir } from 'node:os';
import { join } from 'node:path';

import { describe, expect, test } from 'vitest';

import { SETTINGS, searchPathSettingsOf } from '../src/index.js';

/** Values of `evoal.home` that are relative paths. */
const RELATIVE_HOMES = ['bin/evoal', './evoal', '~evoal/bin'];

describe('given the values of the settings', () => {
    test('the settings are read in the order of SETTINGS', () => {
        // given
        const values = ['/opt/evoal', ['lib', '/shared'], true, true];

        // when
        const settings = searchPathSettingsOf(values);

        // then
        expect(SETTINGS).toEqual(['evoal.home',
                                  'evoal.search-path.folders',
                                  'evoal.search-path.ignore-root',
                                  'evoal.search-path.main-file-directory']);
        expect(settings).toEqual({
            home: '/opt/evoal',
            folders: ['lib', '/shared'],
            ignoreRoot: true,
            mainFileDirectory: true
        });
    });

    test('missing values are the defaults', () => {
        // given
        const values: unknown[] = [];

        // when
        const settings = searchPathSettingsOf(values);

        // then
        expect(settings).toEqual({ home: undefined, folders: undefined, ignoreRoot: false, mainFileDirectory: false });
    });

    test.each([
        ['an empty home', ['  ', undefined, undefined, undefined]],
        ['values of the wrong type', [42, 'lib', 'true', 1]],
        ['nulls', [null, null, null, null]]
    ])('%s count as not set', (_, values) => {
        // when
        const settings = searchPathSettingsOf(values);

        // then
        expect(settings).toEqual({ home: undefined, folders: undefined, ignoreRoot: false, mainFileDirectory: false });
    });

    test('entries of the folders that are no folders are left out', () => {
        // given
        const values = [undefined, ['lib', '', 7, null, '/shared']];

        // when
        const settings = searchPathSettingsOf(values);

        // then
        expect(settings.folders).toEqual(['lib', '/shared']);
    });

    test.each([
        ['~', homedir()],
        ['~/shared', join(homedir(), 'shared')],
        ['~\\shared', join(homedir(), '\\shared')],
        ['  ~/shared  ', join(homedir(), 'shared')]
    ])('the folder %s starts in the home folder of the user', (folder, expected) => {
        // given
        const values = [undefined, ['lib', folder]];

        // when
        const settings = searchPathSettingsOf(values);

        // then
        expect(settings.folders).toEqual(['lib', expected]);
    });

    test.each(['~name/x', 'lib', './lib', '../lib', 'lib/~', '/shared'])('the folder %s stays as it is', folder => {
        // given
        const values = [undefined, [folder]];

        // when
        const settings = searchPathSettingsOf(values);

        // then
        expect(settings.folders).toEqual([folder]);
    });

    test('white space around a folder is left out', () => {
        // given
        const values = [undefined, ['  lib ', ' /shared  ']];

        // when
        const settings = searchPathSettingsOf(values);

        // then
        expect(settings.folders).toEqual(['lib', '/shared']);
    });

    test.each([
        ['~/bin/evoal', join(homedir(), 'bin/evoal')],
        ['~', homedir()],
        ['  ~/evoal  ', join(homedir(), 'evoal')]
    ])('the home %s starts in the home folder of the user', (home, expected) => {
        // given
        const problems: string[] = [];

        // when
        const settings = searchPathSettingsOf([home], problem => problems.push(problem));

        // then
        expect(settings.home).toBe(expected);
        expect(problems).toEqual([]);
    });

    test.each(RELATIVE_HOMES)('the relative home %s counts as not set and is reported', home => {
        // given
        const problems: string[] = [];

        // when
        const settings = searchPathSettingsOf([home], problem => problems.push(problem));

        // then
        expect(settings.home).toBeUndefined();
        expect(problems).toEqual([`The setting evoal.home '${home}' is a relative path and counts as not set. `
                                  + 'Give an absolute path or one that starts with ~.']);
    });
});
