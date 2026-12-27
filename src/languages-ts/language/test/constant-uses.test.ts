import { beforeEach, describe, expect, test } from 'vitest';

import { CONSTRAINTS, coreDefinitions } from './core-definitions.js';
import { describeDiagnostic, Workspace, type Diagnostic } from './workspace.js';

const BASE = 'de/evoal/core/base.dl';
const LOCAL_SEARCH = 'de/evoal/optimisation/local_search/optimisation.dl';
const OPERATORS = 'de/evoal/optimisation/ea/optimisation.dl';
const OPTIMISATION = 'de/evoal/optimisation/core.dl';

/** Types whose annotations have paths that leave an instance or walk through its values. */
const PARTS = `
    import "definitions" from 'de.evoal.core.constraints';
    module 'parts' {
        type 'part' {}
        type 'leaf' extends 'part' {}
        type 'group' extends 'part' { 'children' : array instance 'part' := []; }
        type 'big-group' extends 'group' {}

        @Requires { selection := path "..[big-group]"; }
        type 'needs-parent' extends 'part' {}

        @Requires { selection := path "(..)+[big-group]"; }
        type 'needs-ancestor' extends 'part' {}

        @Requires { selection := path "/pipelines/steps/instance[big-group]"; }
        type 'needs-root' extends 'part' {}

        @Requires { selection := path "../children[leaf]"; }
        type 'needs-sibling' extends 'part' {}

        @Requires { selection := path "children[group]/children[leaf]"; }
        type 'needs-grandchild' extends 'group' {}

        @Excludes { selection := path "children[group]/..[big-group]"; }
        type 'no-way-back' extends 'big-group' {}

        @MultiVariateConstraint { 'expression' := count(path "children") = 2; }
        type 'pair' extends 'group' {}

        @MultiVariateConstraint { 'expression' := count(path "(children)*[leaf]") = 2; }
        type 'deep-pair' extends 'group' {}

        const path 'to-leaf' := path "children[leaf]";
        @Requires { selection := 'to-leaf'; }
        type 'needs-leaf' extends 'group' {}

        const path 'wrong' := path "children[";
    }`;

let workspace: Workspace;

beforeEach(() => {
    workspace = new Workspace().write(CONSTRAINTS).write({ 'parts.dl': PARTS });
});

/**
 * @returns The diagnostics, each with the text that it is at.
 */
function describeWithPlaces(diagnostics: readonly Diagnostic[], text: string): string[] {
    const lines = text.split('\n');

    return diagnostics.map(diagnostic => {
        const { start, end } = diagnostic.range;
        const place = start.line === end.line ? lines[start.line]?.slice(start.character, end.character) : '(lines)';

        return `${describeDiagnostic(diagnostic)} at ${place}`;
    });
}

describe('given an instance in a constant', () => {
    /**
     * @param constants The constants of the DL module.
     * @param components The components of the steps of the pipeline that uses them.
     * @returns The diagnostics of the pipeline, each with the text that it is at.
     */
    async function useDiagnostics(constants: string, ...components: string[]): Promise<string[]> {
        const steps = components.map(component => `step { component ${component} }`).join(' ');
        const text = `
            import "definitions" from 'constants';
            import "definitions" from 'parts';
            module 'test' {
                pipeline 'p' [ ${steps} ]
                begin
                end
            }`;
        workspace.write({ 'constants.dl': constantsModule(constants), 'test.generator': text });

        return describeWithPlaces(await workspace.validate('test.generator'), text);
    }

    /**
     * @returns The diagnostics of the DL module with the constants, each with the text that it is at.
     */
    async function constantDiagnostics(constants: string): Promise<string[]> {
        const text = constantsModule(constants);
        workspace.write({ 'constants.dl': text });

        return describeWithPlaces(await workspace.validate('constants.dl'), text);
    }

    function constantsModule(constants: string): string {
        return `
            import "definitions" from 'parts';
            module 'constants' {
                ${constants}
            }`;
    }

    /**
     * @returns The error of a path of an instance in the constant that selects nothing.
     */
    function selectsNothing(constant: string, type: string, path: string): string {
        return `error: In the constant '${constant}': '${type}' requires path "${path}" to select something, but it `
               + `selects nothing. at '${constant}'`;
    }

    test.each([
        ['needs-parent', '..[big-group]', "'group' { 'children' := ['c']; }"],
        ['needs-ancestor', '(..)+[big-group]', "'group' { 'children' := ['group' { 'children' := ['c']; }]; }"],
        ['needs-root', '/pipelines/steps/instance[big-group]', "'group' { 'children' := ['c']; }"]
    ])("the path of a '%s' leads to the place of the use", async (type, path, invalid) => {
        // given
        const constants = `const instance '${type}' 'c' := '${type}' {};`;
        const valid = invalid.replace("'group'", "'big-group'")
                             .replace("['group'", "['big-group'");

        // when
        const errors = await useDiagnostics(constants, invalid);
        const none = await useDiagnostics(constants, valid);

        // then
        expect(errors).toEqual([selectsNothing('c', type, path)]);
        expect(none).toEqual([]);
    });

    test('two uses of a constant have different results', async () => {
        // given
        const constants = "const instance 'needs-parent' 'c' := 'needs-parent' {};";

        // when
        const errors = await useDiagnostics(constants,
                                            "'big-group' { 'children' := ['c']; }",
                                            "'group' { 'children' := ['c']; }");

        // then
        expect(errors).toEqual([selectsNothing('c', 'needs-parent', '..[big-group]')]);
    });

    test('a path that leaves the constant gives no message in the DL file', async () => {
        // when
        const diagnostics = await constantDiagnostics(`
            const instance 'needs-parent' 'c' := 'needs-parent' {};
            const instance 'needs-ancestor' 'd' := 'needs-ancestor' {};
            const instance 'needs-root' 'e' := 'needs-root' {};
            const instance 'needs-ancestor' 'other' := 'd';
            const instance 'group' 'around' := 'group' { 'children' := ['d']; };
            type 'with-default' { 'part' : instance 'part' := 'needs-ancestor' {}; }`);

        // then
        expect(diagnostics).toEqual([]);
    });

    test('a path that stays inside of the constant is an error in the DL file only', async () => {
        // given
        const constants = `
            const instance 'group' 'c' := 'group' { 'children' := ['needs-parent' {}]; };
            const instance 'needs-grandchild' 'd' := 'needs-grandchild' {};`;

        // when
        const inFile = await constantDiagnostics(constants);
        const atUse = await useDiagnostics(constants, "'group' { 'children' := ['c', 'd']; }");

        // then
        expect(inFile).toEqual([
            "error: 'needs-parent' requires path \"..[big-group]\" to select something, but it selects nothing. "
            + "at 'needs-parent'",
            "error: 'needs-grandchild' requires path \"children[group]/children[leaf]\" to select something, but it "
            + "selects nothing. at 'needs-grandchild'"
        ]);
        expect(atUse).toEqual([]);
    });

    test('an instance deep in a constant is checked at the use', async () => {
        // given
        const constants = "const instance 'group' 'c' := 'group' { 'children' := ['needs-ancestor' {}]; };";

        // when
        const errors = await useDiagnostics(constants,
                                            "'big-group' { 'children' := ['c']; }",
                                            "'group' { 'children' := ['c']; }");

        // then
        expect(errors).toEqual([selectsNothing('c', 'needs-ancestor', '(..)+[big-group]')]);
    });

    test('a list in a constant is checked at the use, a repeated mistake once', async () => {
        // given
        const constants = "const array instance 'part' 'c' := ['needs-parent' {}, 'needs-parent' {}, 'leaf' {}];";

        // when
        const errors = await useDiagnostics(constants,
                                            "'big-group' { 'children' := 'c'; }",
                                            "'group' { 'children' := 'c'; }");

        // then
        expect(errors).toEqual([selectsNothing('c', 'needs-parent', '..[big-group]')]);
    });

    test('a constant in another one is checked where the outer one is used', async () => {
        // given
        const constants = `
            const instance 'needs-ancestor' 'inner' := 'needs-ancestor' {};
            const instance 'group' 'middle' := 'group' { 'children' := ['inner']; };
            const instance 'group' 'outer' := 'group' { 'children' := ['middle']; };`;

        // when
        const errors = await useDiagnostics(constants,
                                            "'big-group' { 'children' := ['outer']; }",
                                            "'group' { 'children' := ['outer']; }");

        // then
        expect(errors).toEqual([selectsNothing('outer', 'needs-ancestor', '(..)+[big-group]')]);
    });

    test('what is wrong with a constant in another one is an error there, not at each use', async () => {
        // given
        const constants = `
            const instance 'needs-parent' 'inner' := 'needs-parent' {};
            const instance 'group' 'outer' := 'group' { 'children' := ['inner']; };`;

        // when
        const inFile = await constantDiagnostics(constants);
        const atUse = await useDiagnostics(constants, "'group' { 'children' := ['outer']; }");

        // then
        expect(inFile).toEqual([selectsNothing('inner', 'needs-parent', '..[big-group]')]);
        expect(atUse).toEqual([]);
    });

    test('a constant that only names another one is checked at its use, with its own name', async () => {
        // given
        const constants = `
            const instance 'needs-parent' 'inner' := 'needs-parent' {};
            const instance 'needs-parent' 'middle' := 'inner';
            const instance 'needs-parent' 'outer' := 'middle';`;

        // when
        const inFile = await constantDiagnostics(constants);
        const none = await useDiagnostics(constants, "'big-group' { 'children' := ['outer']; }");
        const errors = await useDiagnostics(constants, "'group' { 'children' := ['outer']; }");

        // then
        expect(inFile).toEqual([]);
        expect(none).toEqual([]);
        expect(errors).toEqual([selectsNothing('outer', 'needs-parent', '..[big-group]')]);
    });

    test('a constant sees what is next to its use', async () => {
        // given
        const constants = `
            const instance 'needs-sibling' 'c' := 'needs-sibling' {};
            const instance 'leaf' 'd' := 'leaf' {};`;

        // when
        const errors = await useDiagnostics(constants,
                                            "'group' { 'children' := ['c', 'd']; }",
                                            "'group' { 'children' := ['c']; }");

        // then
        expect(errors).toEqual([selectsNothing('c', 'needs-sibling', '../children[leaf]')]);
    });

    test('a path that starts outside goes through a constant and back to the use', async () => {
        // given
        const constants = `
            const instance 'group' 'c' := 'group' { 'children' := ['leaf' {}]; };
            const instance 'group' 'empty' := 'group' {};`;

        // when
        const none = await useDiagnostics(constants, "'needs-grandchild' { 'children' := ['c']; }");
        const errors = await useDiagnostics(constants,
                                            "'needs-grandchild' { 'children' := ['empty']; }",
                                            "'no-way-back' { 'children' := ['c']; }");

        // then
        expect(none).toEqual([]);
        expect(errors).toEqual([
            "error: 'needs-grandchild' requires path \"children[group]/children[leaf]\" to select something, but it "
            + "selects nothing. at 'needs-grandchild'",
            "error: 'no-way-back' excludes path \"children[group]/..[big-group]\", but it selects 'no-way-back'. "
            + "at 'no-way-back'"
        ]);
    });

    test.each([
        ["'pair' { 'children' := ['c', 'c']; }"],
        ["'pair' { 'children' := 'both'; }"],
        ["'pair' { 'children' := ['pair' { 'children' := ['c', 'c']; }, 'c']; }"],
        ["'deep-pair' { 'children' := ['c', 'c']; }"],
        ["'deep-pair' { 'children' := ['nested', 'nested']; }"]
    ])('each use of a constant is an object of its own in %s', async component => {
        // given
        const constants = `
            const instance 'leaf' 'c' := 'leaf' {};
            const array instance 'part' 'both' := ['c', 'c'];
            const instance 'group' 'nested' := 'group' { 'children' := ['c']; };`;

        // when
        const errors = await useDiagnostics(constants, component);

        // then
        expect(errors).toEqual([]);
    });

    test('one use of a constant is one object', async () => {
        // given
        const constants = "const instance 'leaf' 'c' := 'leaf' {};";

        // when
        const errors = await useDiagnostics(constants, "'deep-pair' { 'children' := ['c']; }");

        // then
        expect(errors).toEqual([
            "error: 'deep-pair' violates 'count(path \"(children)*[leaf]\") = 2'. at 'deep-pair'"
        ]);
    });

    test('a constant that uses itself is only an error in the DL file', async () => {
        // given
        const constants = `
            const instance 'group' 'c' := 'group' { 'children' := ['d', 'needs-ancestor' {}]; };
            const instance 'group' 'd' := 'group' { 'children' := ['c']; };`;

        // when
        const inFile = await constantDiagnostics(constants);
        const atUse = await useDiagnostics(constants, "'big-group' { 'children' := ['c']; }");

        // then
        expect(inFile.map(error => error.split(':')[1])).toEqual([
            " The constant 'c' uses itself", " The constant 'd' uses itself"
        ]);
        expect(atUse).toEqual([]);
    });

    test('constants that only name each other are an error in the DL file only', async () => {
        // given
        const constants = `
            const instance 'group' 'c' := 'd';
            const instance 'group' 'd' := 'c';`;

        // when
        const inFile = await constantDiagnostics(constants);
        const atUse = await useDiagnostics(constants, "'deep-pair' { 'children' := ['c']; }");

        // then
        expect(inFile.map(error => error.split(':')[1])).toEqual([
            " The constant 'c' uses itself", " The constant 'd' uses itself"
        ]);
        expect(atUse).toEqual([]);
    });

    test('a changed constant is checked again', async () => {
        // given
        const component = "'group' { 'children' := ['c']; }";
        const wrong = await useDiagnostics("const instance 'part' 'c' := 'needs-parent' {};", component);

        // when
        workspace.write({ 'constants.dl': constantsModule("const instance 'part' 'c' := 'leaf' {};") });
        await workspace.update('constants.dl');
        const fixed = await workspace.validate('test.generator');

        // then
        expect(wrong).toEqual([selectsNothing('c', 'needs-parent', '..[big-group]')]);
        expect(fixed).toEqual([]);
    });

    test('many uses of a constant with many instances are checked fast', async () => {
        // given
        const leaves = Array.from({ length: 200 }, () => "'leaf' {}").join(', ');
        const constants = `const instance 'group' 'c' := 'group' { 'children' := [${leaves}, 'needs-ancestor' {}]; };`;
        const uses = Array.from({ length: 200 }, () => "'c'").join(', ');

        // when
        const start = performance.now();
        const errors = await useDiagnostics(constants, `'big-group' { 'children' := [${uses}]; }`);

        // then
        expect(errors).toEqual([]);
        expect(performance.now() - start).toBeLessThan(5000);
    });
});

describe('given a path in a constant', () => {
    /**
     * @returns The diagnostics of the DL module with the type and its annotation.
     */
    async function typeDiagnostics(annotation: string): Promise<string[]> {
        workspace.write({
            'types.dl': `
                import "definitions" from 'de.evoal.core.constraints';
                import "definitions" from 'parts';
                module 'types' {
                    const path 'other-name' := 'to-leaf';
                    ${annotation}
                    type 'annotated' extends 'group' {}
                    const instance 'annotated' 'c' := 'annotated' {};
                }`
        });
        const diagnostics = await workspace.validate('types.dl');

        return diagnostics.map(describeDiagnostic);
    }

    test.each(["'to-leaf'", "'other-name'"])('an annotation uses the path of %s', async constant => {
        // when
        const errors = await typeDiagnostics(`@Requires { selection := ${constant}; }`);

        // then
        expect(errors).toEqual([
            "error: 'annotated' requires path \"children[leaf]\" to select something, but it selects nothing."
        ]);
    });

    test.each([
        "@Requires { selection := 'wrong'; }",
        "@MultiVariateConstraint { 'expression' := count('wrong') = 0; }"
    ])('%s is invalid, since the path has a syntax error', async annotation => {
        // when
        const errors = await typeDiagnostics(annotation);

        // then
        expect(errors).toHaveLength(1);
        expect(errors[0]).toMatch(/^error: The annotation @\w+ is invalid: /);
    });

    test('each instance counts what the path of the constant selects from it', async () => {
        // given
        workspace.write({
            'types.dl': `
                import "definitions" from 'de.evoal.core.constraints';
                import "definitions" from 'parts';
                module 'types' {
                    @MultiVariateConstraint { 'expression' := count('to-leaf') = 1; message := "not one leaf"; }
                    type 'one-leaf' extends 'group' {}
                    const instance 'one-leaf' 'one' := 'one-leaf' { 'children' := ['leaf' {}]; };
                    const instance 'one-leaf' 'two' := 'one-leaf' { 'children' := ['leaf' {}, 'leaf' {}]; };
                }`
        });

        // when
        const diagnostics = await workspace.validate('types.dl');

        // then
        expect(diagnostics.map(describeDiagnostic)).toEqual(["error: 'one-leaf' violates a constraint: not one leaf."]);
        expect(diagnostics[0].range.start.line).toBe(7);
    });
});

describe('given a constant in an optimisation', () => {
    /** The step sizes for the data of the search. */
    const STEPS = `
        'number-neighbours' := 'fixed-steps' {
            'step-size' := ['step' { var := data 'x'; size := 0.1; }, 'step' { var := data 'n'; size := 1; }];
        };`;

    const NOISE = "const instance mutation 'noise' := 'gaussian-mutation' { sigma := 0.1; };";

    /**
     * @param constants The constants, in the OL module or in a DL module that it imports. A DL module cannot name data.
     * @param algorithm The algorithm and its attributes.
     * @returns The diagnostics of the OL module, each with the text that it is at.
     */
    async function searchDiagnostics({ inModule = '', imported = '' }: { inModule?: string, imported?: string },
                                     algorithm: string): Promise<string[]> {
        const text = `
            import "definitions" from 'de.evoal.optimisation.core';
            import "definitions" from 'de.evoal.optimisation.ea.optimisation';
            import "definitions" from 'de.evoal.optimisation.local_search.optimisation';
            import "definitions" from 'constants';
            import "data" from 'search';
            module 'test' {
                ${inModule}
                specify problem 'p' {
                    search for data 'x', data 'n'
                    map with 'unknown-function' {}
                    and minimise data 'y', minimise data 'z'
                }
                configure ${algorithm}
            }`;
        workspace.write({
            [BASE]: coreDefinitions('core/de.evoal.core.main', BASE),
            [LOCAL_SEARCH]: coreDefinitions('plugins/de.evoal.optimisation.local_search', LOCAL_SEARCH),
            [OPERATORS]: coreDefinitions('plugins/de.evoal.optimisation.ea', OPERATORS),
            [OPTIMISATION]: coreDefinitions('plugins/de.evoal.optimisation.api', OPTIMISATION),
            'constants.dl': `
                import "definitions" from 'de.evoal.optimisation.core';
                import "definitions" from 'de.evoal.optimisation.ea.optimisation';
                module 'constants' { ${imported} }`,
            'search.ddl': `
                import "definitions" from 'de.evoal.core.constraints';
                module 'search' {
                    data:
                        @LowerBoundary { boundary := 0.0; }
                        @UpperBoundary { boundary := 1.0; }
                        quotient real data 'x';
                        @LowerBoundary { boundary := 0; }
                        @UpperBoundary { boundary := 10; }
                        quotient integer data 'n';
                        quotient real data 'y';
                        quotient real data 'z';
                }`,
            'test.ol': text
        });

        return describeWithPlaces(await workspace.validate('test.ol'), text);
    }

    /**
     * @returns An evolutionary algorithm with a chromosome of the type and the mutation for the feature, and an integer
     *   chromosome for 'n'.
     */
    function evolution(chromosome: string, feature: string, mutation: string): string {
        return `'evolutionary-algorithm' for 'p' {
            'size-of-population' := 4;
            'number-of-offspring' := 4;
            'parent-selection' := 'tournament-selection' { size := 2; };
            genotype := genotype {
                chromosomes := [
                    '${chromosome}' {
                        features := [data '${feature}'];
                        recombination := ['uniform-crossover' { probability := 0.9; }];
                        mutation := [${mutation}];
                    },
                    'integer-chromosome' {
                        features := [data 'n'];
                        recombination := [];
                        mutation := ['random-reset-mutation' {}];
                    }
                ];
            };
            replacement := 'plus-replacement' {
                selection := 'elite-selection' { count := 4; rest := 'random-selection' {}; };
            };
            'comparator' := 'hierarchical-comparator' { order := [data 'y', data 'z']; };
            'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 1; } ];
            'initialisation' := 'random-population' {};
            'optimisation-function' := 'problem-function' {};
        }`;
    }

    /**
     * @returns A local search with the neighbourhood.
     */
    function localSearch(neighbourhood: string, evaluated = "'problem-function' {}"): string {
        return `'local-search' for 'p' {
            'neighbour-choosing-strategy' := ${neighbourhood};
            'accepting-strategy' := 'hill-climber' {};
            'initialisation' := 'random-population' {};
            'comparator' := 'hierarchical-comparator' { order := [data 'y', data 'z']; };
            'optimisation-function' := ${evaluated};
            'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 1; } ];
        }`;
    }

    test.each([
        ['of an imported module', { imported: NOISE }],
        ['of the module', { inModule: NOISE }]
    ])('a mutation %s fits the chromosome that uses it', async (_, constants) => {
        // when
        const none = await searchDiagnostics(constants, evolution('double-chromosome', 'x', "'noise'"));
        const errors = await searchDiagnostics(constants, evolution('bit-chromosome', 'x', "'noise'"));

        // then
        expect(none).toEqual([]);
        expect(errors).toEqual([
            "error: In the constant 'noise': 'gaussian-mutation' requires path \"(..)+[double-chromosome] | "
            + "(..)+[model-chromosome]\" to select something, but it selects nothing. at 'noise'"
        ]);
    });

    test('a neighbourhood needs the step sizes of the problem that uses it', async () => {
        // given
        const constants = {
            inModule: `
                const instance 'choosing-strategy' 'without-steps' := 'one-exchange-neighbourhood' {};
                const instance 'choosing-strategy' 'with-steps' := 'one-exchange-neighbourhood' {
                    ${STEPS}
                };`
        };

        // when
        const none = await searchDiagnostics(constants, localSearch("'with-steps'"));
        const errors = await searchDiagnostics(constants, localSearch("'without-steps'"));

        // then
        expect(none).toEqual([]);
        expect(errors).toEqual([
            "error: In the constant 'without-steps': 'one-exchange-neighbourhood' needs an entry in 'step-size' of "
            + "'number-neighbours' for 'x' and 'n'. at 'without-steps'"
        ]);
    });

    test("the parts of a 'mixed-function' fit the problem that uses it", async () => {
        // given
        const part = (name: string, outputs: string) =>
            `const instance 'mixed-function' '${name}' := 'mixed-function' {
                parts := ['function-part' { function := 'unknown-function' {};
                                            writes := [${outputs}]; }];
            };`;
        const parts = [part('all', "data 'y', data 'z'"), part('one', "data 'y'"), part('other', "data 'n'")];
        const constants = { inModule: parts.join('\n') };
        const start = "The parts of the 'mixed-function' do not fit the optimisation space.";
        const neighbourhood = `'one-exchange-neighbourhood' { ${STEPS} }`;

        // when
        const none = await searchDiagnostics(constants, localSearch(neighbourhood, "'all'"));
        const missing = await searchDiagnostics(constants, localSearch(neighbourhood, "'one'"));
        const wrong = await searchDiagnostics(constants, localSearch(neighbourhood, "'other'"));

        // then
        expect(none).toEqual([]);
        expect(missing).toEqual([`error: In the constant 'one': ${start} No part writes 'z'. at 'one'`]);
        expect(wrong).toEqual([
            `error: In the constant 'other': ${start} Part 1 writes 'n', which is no output of the optimisation `
            + "space. at 'other'",
            `error: In the constant 'other': ${start} No part writes 'y', 'z'. at 'other'`
        ]);
    });
});
