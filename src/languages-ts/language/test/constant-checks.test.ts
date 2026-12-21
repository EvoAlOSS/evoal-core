import { beforeEach, describe, expect, test } from 'vitest';

import { coreDefinitions } from './core-definitions.js';
import { describeDiagnostic, Workspace } from './workspace.js';

const DEFINITIONS = `
    import "definitions" from 'de.evoal.optimisation.core';
    module 'types' {
        type 'problem' {}
        type 'function' extends 'optimisation-function' {}
        type 'measure' extends 'target-distance' {}
        const integer 'minus' := -1;
        const integer 'endless' := 'endless' + 1;
        def real 'unknown'();
    }`;

let workspace: Workspace;

beforeEach(() => {
    const data = "module 'data' { data: real data 'x'; real data 'y'; }";
    workspace = new Workspace().write({
        'types.dl': DEFINITIONS,
        'data.ddl': data,
        'de/evoal/core/base.dl': coreDefinitions('core/de.evoal.core.main', 'de/evoal/core/base.dl'),
        'de/evoal/core/constraints.dl': coreDefinitions('core/de.evoal.core.main', 'de/evoal/core/constraints.dl'),
        'de/evoal/optimisation/core.dl': coreDefinitions('plugins/de.evoal.optimisation.api',
                                                         'de/evoal/optimisation/core.dl')
    });
});

/**
 * @returns The diagnostics of the file with the text.
 */
async function diagnosticsOf(path: string, text: string): Promise<string[]> {
    const diagnostics = await workspace.write({ [path]: text }).validate(path);

    return diagnostics.map(describeDiagnostic);
}

describe('given the target of a goal', () => {
    /**
     * @returns The diagnostics of a problem with the target for the data `y`.
     */
    function targetDiagnostics(target: string): Promise<string[]> {
        return diagnosticsOf('test.ol', `
            import "definitions" from 'types';
            import "data" from 'data';
            module 'test' {
                specify 'problem' 'p' {
                    search for data 'x'
                    map with 'function' {}
                    and optimise data 'y' towards ${target} with 'measure' {}
                }
            }`);
    }

    test.each(['1.5', "2 * 'minus'", 'target'])('%s can be used', async target => {
        // when
        const diagnostics = await targetDiagnostics(target);

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each(['1.0 / 0', '1 / 0', '5 % 0', "'unknown'()", "data 'x' + 1"])('%s is no finite number', async target => {
        // when
        const diagnostics = await targetDiagnostics(target);

        // then
        expect(diagnostics).toEqual([
            `error: The target of 'y' cannot be used: '${target}' is no finite number.`
        ]);
    });

    test.each(['"a"', 'true', 'true + 1', "data 'y'", "'function' {}", "'missing'", '1.0e999'])(
        '%s has only the error of another check', async target => {
            // when
            const diagnostics = await targetDiagnostics(target);

            // then
            expect(diagnostics).toHaveLength(1);
            expect(diagnostics[0]).not.toContain('cannot be used');
        });
});

describe('given the number of samples of a write', () => {
    /**
     * @returns The diagnostics of a generator that writes the number of samples.
     */
    function samplesDiagnostics(count: string): Promise<string[]> {
        return diagnosticsOf('test.generator', `
            import "definitions" from 'types';
            module 'test' {
                pipeline 'p' []
                begin
                    write "a.csv" with ${count} samples from executing ['p'];
                end
            }`);
    }

    test.each(['0', '2147483647', "0 - 2 * 'minus'", 'all'])('%s can be used', async count => {
        // when
        const diagnostics = await samplesDiagnostics(count);

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([["'minus'", '-1'], ['-2.0', '-2.0']])('%s is negative', async (count, value) => {
        // when
        const diagnostics = await samplesDiagnostics(count);

        // then
        expect(diagnostics).toEqual([
            "error: The number of samples of 'write \"a.csv\"' has to be a whole number from 0 to 2147483647, "
            + `but it is '${value}'.`
        ]);
    });

    test('a negative number after the cut of a division is an error', async () => {
        // when
        const diagnostics = await samplesDiagnostics('0 - 3 / 2');

        // then
        expect(diagnostics.filter(diagnostic => diagnostic.startsWith('error'))).toEqual([
            "error: The number of samples of 'write \"a.csv\"' has to be a whole number from 0 to 2147483647, "
            + "but it is '-1'."
        ]);
    });

    test.each(['0 - 1 / 2', '5 / 2'])('%s is cut without a message', async count => {
        // when
        const diagnostics = await samplesDiagnostics(count);

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each(['-2.5', '2 ^ 31.0', 'true', '"x"'])('%s has only the error of its type', async count => {
        // when
        const diagnostics = await samplesDiagnostics(count);

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toContain('The number of samples expects an integer');
    });
});

describe('given constants that use others', () => {
    /**
     * @returns The diagnostics of a DL module with the text inside, which can use the constants of `other`.
     */
    function definitionDiagnostics(text: string): Promise<string[]> {
        return diagnosticsOf('test.dl', `import "definitions" from 'other'; module 'test' { ${text} }`);
    }

    beforeEach(() => {
        workspace.write({
            'other.dl': "import \"definitions\" from 'test'; module 'other' { const integer 'far' := 'near' + 1; }"
        });
    });

    test.each([
        ["const integer 'a' := 'a' + 1; const integer 'near' := 1;", ["The constant 'a' uses itself: a, a."]],
        ["const integer 'b' := 'c'; const integer 'c' := 2 * 'b'; const integer 'near' := 1;",
         ["The constant 'b' uses itself: b, c, b.", "The constant 'c' uses itself: c, b, c."]],
        ["const integer 'near' := 'far';", ["The constant 'near' uses itself: near, far, near."]],
        // the division and the real would be information, and a chain that meets a cycle is no part of it
        ["const real 'r' := 'r' + 0.5; const integer 'u' := 'r'; const integer 'v' := 'u' / 2; "
         + "const integer 'near' := 1;",
         ["The constant 'r' uses itself: r, r."]]
    ])('%s has an error at each constant of the cycle', async (text, messages) => {
        // when
        const diagnostics = await definitionDiagnostics(text);

        // then
        expect(diagnostics).toEqual(messages.map(message => `error: ${message}`));
    });

    test('a cycle over two files is an error in both', async () => {
        // given
        await definitionDiagnostics("const integer 'near' := 'far';");

        // when
        const diagnostics = await workspace.validate('other.dl');

        // then
        expect(diagnostics.map(describeDiagnostic)).toEqual([
            "error: The constant 'far' uses itself: far, near, far."
        ]);
    });

    test('constants that use others without a cycle have no error', async () => {
        // when
        const diagnostics = await definitionDiagnostics(
            "const integer 'c' := 'a' + 'b'; const integer 'b' := 'a'; const integer 'a' := 1; "
            + "const integer 'near' := 'b';");

        // then
        expect(diagnostics).toEqual([]);
    });

    test('a target that uses a constant of a cycle has no error of its own', async () => {
        // when
        const diagnostics = await diagnosticsOf('test.ol', `
            import "definitions" from 'types';
            import "data" from 'data';
            module 'test' {
                specify 'problem' 'p' {
                    search for data 'x'
                    map with 'function' {}
                    and optimise data 'y' towards 'endless' with 'measure' {}
                }
            }`);

        // then
        expect(diagnostics).toEqual([]);
    });
});

describe('given a real number', () => {
    test.each(['1.0e308', '1.0e300 M', '1.0e-999', '0.0 Y'])('%s is in the range of a double', async number => {
        // when
        const diagnostics = await diagnosticsOf('test.dl', `module 'test' { const real 'r' := ${number}; }`);

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each(['1.0e309', '1.0e300 G', '2e999'])('%s is too large', async number => {
        // when
        const diagnostics = await diagnosticsOf('test.dl', `module 'test' { const real 'r' := ${number}; }`);

        // then
        expect(diagnostics).toEqual([
            `error: The number ${number} is too large. The largest real is 1.7976931348623157E308.`
        ]);
    });
});
