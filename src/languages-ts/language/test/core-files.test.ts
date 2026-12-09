import { execFileSync } from 'node:child_process';
import { readFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

import { describe, expect, test } from 'vitest';

import { syntaxErrorsOf } from './syntax-errors.js';

const REPOSITORY = join(dirname(fileURLToPath(import.meta.url)), '../../../..');

/** The files of core.junit that have syntax errors on purpose. */
const BROKEN_ON_PURPOSE =
    /\/de\.evoal\.core\.junit\/src\/test\/resources\/de\/evoal\/core\/junit\/dsl\/syntax\/syntax\./;

const dslFiles = execFileSync('git', ['ls-files', '--', '*.dl', '*.ddl', '*.ol', '*.generator', '*.mll'],
                              { cwd: REPOSITORY, encoding: 'utf-8' })
    .split('\n')
    .filter(file => file !== '');
const validFiles = dslFiles.filter(file => !BROKEN_ON_PURPOSE.test(file));
const brokenFiles = dslFiles.filter(file => BROKEN_ON_PURPOSE.test(file));

function syntaxErrorsOfFile(file: string): string[] {
    const text = readFileSync(join(REPOSITORY, file), 'utf-8');

    return syntaxErrorsOf(file, text);
}

describe('given a DSL file of core', () => {
    test.each(validFiles)('%s has no syntax error', file => {
        expect(syntaxErrorsOfFile(file)).toEqual([]);
    });
});

describe('given a DSL file with syntax errors on purpose', () => {
    test('there is one in each language', () => {
        expect(brokenFiles).toHaveLength(5);
    });

    test.each(brokenFiles)('%s has a syntax error', file => {
        expect(syntaxErrorsOfFile(file)).not.toEqual([]);
    });
});
