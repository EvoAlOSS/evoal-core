import type { DefinitionFile } from '@evoal/language';
import { URI } from 'langium';
import { afterAll, beforeAll, describe, expect, test } from 'vitest';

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
