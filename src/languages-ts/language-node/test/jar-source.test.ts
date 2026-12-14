import type { DefinitionFile } from '@evoal/language';
import { URI } from 'langium';
import { afterAll, afterEach, beforeAll, describe, expect, test, vi } from 'vitest';
import yauzl from 'yauzl';

import { JAR_SCHEME, jarEntryOf, jarEntryUri, JarSource } from '../src/index.js';
import { TestFolder } from './files.js';

const PATH = 'de/x/m.dl';

const TEXT = "module 'de.x.m' { type 'A' {} }";

let folder: TestFolder;

beforeAll(async () => {
    folder = new TestFolder();

    await folder.writeJar('core.jar', {
        'META-INF/MANIFEST.MF': 'Manifest-Version: 1.0\n',
        [PATH]: TEXT,
        'de/x/d.ddl': "module 'de.x.d' {}",
        'de/x/o.ol': "module 'de.x.o' {}",
        'de/x/g.generator': "module 'de.x.g' {}"
    });
    await folder.writeJar('classes.jar', {
        'META-INF/MANIFEST.MF': 'Manifest-Version: 1.0\n',
        'de/x/C.class': 'not a class'
    });
    folder.write({ 'corrupt.jar': 'not a jar' });
});

afterAll(() => {
    folder.remove();
});

/**
 * @returns The file at the path in the jar below the test folder, or `undefined` if the jar does
 *   not hold it.
 */
async function findIn(jar: string, path: string): Promise<DefinitionFile | undefined> {
    const jarPath = folder.pathOf(jar);
    const source = new JarSource(jarPath);

    return source.find(path);
}

describe('given a jar with DL, DDL and OL files', () => {
    test('the text of a file is read', async () => {
        // given
        const file = await findIn('core.jar', PATH);

        // when
        const text = await file?.text();

        // then
        expect(text).toBe(TEXT);
    });

    test('the URI of a file names the jar and the entry', async () => {
        // given
        const jar = folder.pathOf('core.jar');

        // when
        const file = await findIn('core.jar', PATH);
        const entry = file === undefined ? undefined : jarEntryOf(file.uri);

        // then
        expect(file?.uri.scheme).toBe(JAR_SCHEME);
        expect(entry).toEqual({ jar, entry: PATH });
    });

    test.each(['de/x/d.ddl', 'de/x/o.ol'])('%s is found', async path => {
        // when
        const file = await findIn('core.jar', path);

        // then
        expect(file).toBeDefined();
    });

    test.each([
        'de/x/g.generator',
        'META-INF/MANIFEST.MF',
        'de/x/unknown.dl',
        'de/x'
    ])('%s is not found', async path => {
        // when
        const file = await findIn('core.jar', path);

        // then
        expect(file).toBeUndefined();
    });
});

describe('given a jar that holds no file of an import', () => {
    test.each([
        ['a missing jar', 'missing.jar'],
        ['a corrupt jar', 'corrupt.jar'],
        ['a jar without DSL files', 'classes.jar']
    ])('%s is empty', async (_jar, jar) => {
        // when
        const file = await findIn(jar, PATH);
        const manifest = await findIn(jar, 'META-INF/MANIFEST.MF');

        // then
        expect(file).toBeUndefined();
        expect(manifest).toBeUndefined();
    });
});

describe('given many jars that are read at the same time', () => {
    afterEach(() => {
        vi.restoreAllMocks();
    });

    test('at most 16 jars are open, and the others follow in their order', async () => {
        // given
        const jars = Array.from({ length: 40 }, (_, index) => folder.pathOf(`missing-${index}.jar`));
        const opened: string[] = [];
        const ends: (() => void)[] = [];
        vi.spyOn(yauzl, 'openPromise').mockImplementation(jar => new Promise((_, reject) => {
            opened.push(jar);
            ends.push(() => reject(new Error('The jar is missing.')));
        }));

        // when
        const reads = jars.map(jar => new JarSource(jar).read());
        const openedAtOnce = [...opened];
        ends[3]();
        await reads[3];
        const openedAfterOne = [...opened];
        for(let index = 0; index < jars.length; index++) {
            await vi.waitFor(() => expect(ends.length).toBeGreaterThan(index));
            ends[index]();
        }

        const entries = await Promise.all(reads);

        // then
        expect(openedAtOnce).toEqual(jars.slice(0, 16));
        expect(openedAfterOne).toEqual(jars.slice(0, 17));
        expect(opened).toEqual(jars);
        expect(entries.every(({ size }) => size === 0)).toBe(true);
    });

    test.each(['EMFILE', 'ENFILE'])('a jar is not empty after the error %s, and is read again', async code => {
        // given
        const error = Object.assign(new Error(`${code}: too many open files`), { code });
        vi.spyOn(yauzl, 'openPromise').mockRejectedValueOnce(error);
        const source = new JarSource(folder.pathOf('core.jar'));

        // when
        const failed = source.find(PATH);

        // then
        await expect(failed).rejects.toThrow(`${code}: too many open files`);
        expect(await source.find(PATH)).toBeDefined();
    });
});

describe('given the URI of an entry of a jar', () => {
    test('the jar and the entry are read back from its encoded string', () => {
        // given
        const jar = folder.pathOf('with space!/core.jar');
        const uri = jarEntryUri(jar, PATH);

        // when
        const encoded = uri.toString();
        const parsed = URI.parse(encoded);
        const entry = jarEntryOf(parsed);

        // then
        expect(encoded).toMatch(/^evoal-jar:\/.*with%20space%21\/core\.jar%21de\/x\/m\.dl$/);
        expect(entry).toEqual({ jar, entry: PATH });
    });

    test('its path is the path of the jar as a file URI, then ! and the entry', () => {
        // given
        const jar = folder.pathOf('core.jar');
        const jarUri = URI.file(jar);

        // when
        const uri = jarEntryUri(jar, PATH);

        // then
        expect(uri.path).toBe(`${jarUri.path}!${PATH}`);
    });

    test('a URI of another scheme is no entry of a jar', () => {
        // given
        const path = folder.pathOf('core.jar!de/x/m.dl');
        const uri = URI.file(path);

        // when
        const entry = jarEntryOf(uri);

        // then
        expect(entry).toBeUndefined();
    });
});
