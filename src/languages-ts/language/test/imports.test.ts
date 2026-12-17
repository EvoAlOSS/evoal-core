import { describe, expect, test } from 'vitest';

import { pathOfModule } from '../src/imports.js';

describe('given the name of a module', () => {
    test('its path is the path of a DL file without a language', () => {
        // when
        const path = pathOfModule('de.evoal.core.math');

        // then
        expect(path).toBe('de/evoal/core/math.dl');
    });

    test('its path has the extension of the language of an import', () => {
        // when
        const paths = ['definitions', 'data', 'optimisation'].map(language => pathOfModule('a.b', language));

        // then
        expect(paths).toEqual(['a/b.dl', 'a/b.ddl', 'a/b.ol']);
    });

    test('a language that no import can name gives no path', () => {
        // when
        const path = pathOfModule('a.b', 'generator');

        // then
        expect(path).toBeUndefined();
    });
});
