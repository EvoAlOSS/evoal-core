import { describe, expect, test } from 'vitest';

import { checkedLicenceOf, knownLicenceIdsOf } from '../scripts/licences.ts';

/** The SPDX ids for which core.main has a licence text. */
const KNOWN_IDS = knownLicenceIdsOf();

/** The end of the message of each rejected licence. */
const CHOOSE = /EvoAl has to choose the licence under which it uses the package explicitly/;

describe('given the licence texts of core.main', () => {
    test('the known licences are the texts of core.main', () => {
        // then
        expect(KNOWN_IDS).toContain('Apache-2.0');
        expect(KNOWN_IDS).toContain('MIT');
        expect(KNOWN_IDS).not.toContain('UNLICENSED');
    });

    test('an SPDX id with a licence text is accepted', () => {
        // when
        const licence = checkedLicenceOf('langium', '4.5.0', 'MIT', KNOWN_IDS);

        // then
        expect(licence).toBe('MIT');
    });

    test('a licence expression is rejected', () => {
        // when
        const check = () => checkedLicenceOf('dual', '1.0.0', 'MIT OR Apache-2.0', KNOWN_IDS);

        // then
        expect(check).toThrow(/^The npm package dual 1\.0\.0 states the licence expression 'MIT OR Apache-2\.0'\./);
        expect(check).toThrow(CHOOSE);
    });

    test('a licence in parentheses is rejected as an expression', () => {
        // when
        const check = () => checkedLicenceOf('dual', '1.0.0', '(MIT)', KNOWN_IDS);

        // then
        expect(check).toThrow(/licence expression '\(MIT\)'/);
    });

    test('a missing licence is rejected', () => {
        // when
        const check = () => checkedLicenceOf('none', '1.0.0', undefined, KNOWN_IDS);

        // then
        expect(check).toThrow(/^The npm package none 1\.0\.0 states no licence in its package\.json\./);
        expect(check).toThrow(CHOOSE);
    });

    test('a licence object of an old package is rejected as not one SPDX id string', () => {
        // when
        const check = () => checkedLicenceOf('old', '0.1.0', { type: 'MIT', url: 'https://example.org' }, KNOWN_IDS);

        // then
        expect(check).toThrow('The npm package old 0.1.0 does not give its licence as one SPDX id string in its '
                              + 'package.json, but as {"type":"MIT","url":"https://example.org"}.');
        expect(check).toThrow(CHOOSE);
    });

    test('a licence by name is rejected', () => {
        // when
        const check = () => checkedLicenceOf('named', '2.0.0', 'Apache License 2.0', KNOWN_IDS);

        // then
        expect(check).toThrow(/^The npm package named 2\.0\.0 states the licence 'Apache License 2\.0' by name/);
        expect(check).toThrow(CHOOSE);
    });

    test('an SPDX id without a licence text in core.main is rejected', () => {
        // when
        const check = () => checkedLicenceOf('other', '3.0.0', 'Other-1.0', KNOWN_IDS);

        // then
        expect(check).toThrow(/^The npm package other 3\.0\.0 states the licence 'Other-1\.0', for which core\.main /);
        expect(check).toThrow(/core\.main has no licence text\./);
        expect(check).toThrow(CHOOSE);
    });
});
