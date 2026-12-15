import { realpathSync, symlinkSync } from 'node:fs';
import { dirname, join } from 'node:path';

import { afterAll, beforeAll, describe, expect, test, vi } from 'vitest';

import { resolvedPathOf } from '../src/file-entries.js';
import { TestFolder } from './files.js';

/** The name of a symbolic link whose text cannot be read, e.g. one that vanishes after `lstat`. */
const UNREADABLE_LINK = 'unreadable-link';

// readlink fails for the unreadable link, as for a Windows reparse point that it rejects
vi.mock('node:fs', async importOriginal => {
    const fs = await importOriginal<typeof import('node:fs')>();
    function readlinkSync(path: string): string {
        if(path.endsWith(UNREADABLE_LINK)) {
            throw Object.assign(new Error('invalid argument'), { code: 'EINVAL' });
        }

        return fs.readlinkSync(path);
    }

    return { ...fs, readlinkSync };
});

let folder: TestFolder;

/** The real path of the folder `real` below the test folder, which every link leads to. */
let realFolder: string;

beforeAll(() => {
    folder = new TestFolder();
    folder.write({ 'real/README': '' });
    realFolder = realpathSync(folder.pathOf('real'));
});

afterAll(() => {
    folder.remove();
});

// The real paths have the letter case of the file system (realpathSync.native), which only a
// case-insensitive file system can show, e.g. on macOS or Windows, not the container of the tests.
describe('given paths that need not exist', () => {
    test('a path that exists is its real path', () => {
        // given
        folder.linkFolder('existing-link', 'real');

        // when
        const resolved = resolvedPathOf(folder.pathOf('existing-link/README'));

        // then
        expect(resolved).toBe(join(realFolder, 'README'));
    });

    test('the rest of the path after the first name that does not exist is kept', () => {
        // when
        const resolved = resolvedPathOf(folder.pathOf('real/missing/deeper/x.jar'));

        // then
        expect(resolved).toBe(join(realFolder, 'missing', 'deeper', 'x.jar'));
    });

    test('.. in the text of a link goes to the folder above the real folder of the link', () => {
        // given
        folder.write({ 'real/plugins/README': '' });
        folder.linkFolder('dots-home/plugins', 'real/plugins');
        folder.linkFolder('real/plugins/coffee', 'real/build/coffee');

        // when
        const resolved = resolvedPathOf(folder.pathOf('dots-home/plugins/coffee'));

        // then
        // a textual resolution of the link text against dots-home/plugins gives dots-home/build/coffee
        expect(resolved).toBe(join(realFolder, 'build', 'coffee'));
    });

    test('an absolute text of a link is followed from the root', () => {
        // given
        folder.linkFolder('absolute-alias', 'real');
        const target = folder.pathOf('absolute-alias/missing/target');
        symlinkSync(target, folder.pathOf('absolute-link'), 'junction');

        // when
        const resolved = resolvedPathOf(folder.pathOf('absolute-link'));

        // then
        expect(resolved).toBe(join(realFolder, 'missing', 'target'));
    });

    test('a chain of links is followed to its end', () => {
        // given
        folder.linkFolder('chain-1', 'chain-2');
        folder.linkFolder('chain-2', 'chain-3');
        folder.linkFolder('chain-3', 'real/missing');

        // when
        const resolved = resolvedPathOf(folder.pathOf('chain-1/m.jar'));

        // then
        expect(resolved).toBe(join(realFolder, 'missing', 'm.jar'));
    });

    test('a link whose text cannot be read is kept as it is, as a name that does not exist', () => {
        // given
        folder.linkFolder(UNREADABLE_LINK, 'real');
        const realTestFolder = realpathSync(dirname(folder.pathOf(UNREADABLE_LINK)));

        // when
        const resolved = resolvedPathOf(folder.pathOf(`${UNREADABLE_LINK}/m.jar`));

        // then
        expect(resolved).toBe(join(realTestFolder, UNREADABLE_LINK, 'm.jar'));
    });

    test('a cycle of links ends without a path', () => {
        // given
        folder.linkFolder('cycle-a', 'cycle-b');
        folder.linkFolder('cycle-b', 'cycle-a');

        // when
        const resolved = resolvedPathOf(folder.pathOf('cycle-a/m.jar'));

        // then
        expect(resolved).toBeUndefined();
    });
});
