import { execFileSync } from 'node:child_process';
import { readFileSync } from 'node:fs';
import { basename, join } from 'node:path';
import { fileURLToPath } from 'node:url';

import { beforeEach, describe, expect, test } from 'vitest';

import { ANNOTATION_CHECKERS, ANNOTATIONS_WITHOUT_CHECK } from '../src/checks/index.js';
import { isDefinitionModule } from '../src/generated/ast.js';
import { CONSTRAINTS, coreDefinitions } from './core-definitions.js';
import { describeDiagnostic, Workspace, type Diagnostic } from './workspace.js';

/** The URL of the folder of the modules and plugins of EvoAl. */
const EVOAL_URL = new URL('../../../evoal/', import.meta.url);

/** The folder of the modules and plugins of EvoAl. */
const EVOAL = fileURLToPath(EVOAL_URL);

/** Data of each representation, scale and kind of boundary. */
const DATA = `
    import "definitions" from 'de.evoal.core.constraints';
    import "definitions" from 'types';
    module 'data' {
        types:
            @LowerBoundary { boundary := -273.15; }
            @UpperBoundary { boundary := 1000; inclusive := false; }
            quotient type 'temperature';
            cardinal type 'free';
            ordinal enum 'size' ('small', 'large');
        data:
            real data 'plain';
            ordinal integer data 'level';
            real data 'celsius' of type 'temperature';
            integer data 'whole' of type 'temperature';
            real data 'typed' of type 'free';
            boolean data 'flag';
            string data 'word';
            data 'size' of enum 'size';
            data 'structure' of instance 'plain';
            @LowerBoundary { boundary := 0; }
            real data 'lower';
            @LowerBoundary { boundary := 2000; }
            real data 'hot' of type 'temperature';
            @LowerBoundary { boundary := 1; inclusive := false; }
            @UpperBoundary { boundary := 1; }
            real data 'empty';
    }`;

let workspace: Workspace;

beforeEach(() => {
    workspace = new Workspace().write(CONSTRAINTS)
                               .write({ 'data.ddl': DATA, 'types.dl': "module 'types' { type 'plain' {} }" });
});

/**
 * @returns The diagnostics of a DL module `test` with the text inside, which imports the annotation types.
 */
async function diagnosticsOf(text: string): Promise<string[]> {
    const path = 'test.dl';
    const module = `import "definitions" from 'de.evoal.core.constraints'; module 'test' { ${text} }`;
    const diagnostics = await workspace.write({ [path]: module }).validate(path);

    return diagnostics.map(describeDiagnostic);
}

/**
 * @returns The diagnostics of a generator step with the instance, whose type has the annotations. The `features` of the
 *   instance are data, its `children` other instances of the type `part` or `other-part`.
 */
async function stepDiagnostics(annotations: string, instance: string): Promise<string[]> {
    workspace.write({
        'steps.dl': `
            import "definitions" from 'de.evoal.core.constraints';
            module 'steps' {
                type 'part' {}
                type 'other-part' extends 'part' {}
                ${annotations}
                type 'component' {
                    'features' : optional array data;
                    'feature' : optional data;
                    'children' : optional array instance 'part';
                    'n' : integer := 3;
                    'm' : optional integer;
                    'text' : optional string;
                }
                type 'sub-component' extends 'component' {}
            }`,
        'test.generator': `
            import "definitions" from 'steps';
            import "data" from 'data';
            module 'test' {
                pipeline 'p' [ step { component ${instance} } ]
                begin
                end
            }`
    });
    const diagnostics = await workspace.validate('test.generator');

    return diagnostics.map(describeDiagnostic);
}

describe('given a @MultiVariateConstraint', () => {
    /**
     * @returns The annotation with the condition.
     */
    function condition(text: string): string {
        return `@MultiVariateConstraint { 'expression' := ${text}; }`;
    }

    test.each([
        ["self.'n' < 4", "'component' {}"],
        ["'n' < 4", "'component' {}"],
        ["count(path \"children\") = 2", "'component' { 'children' := ['part' {}, 'other-part' {}]; }"],
        ["!exists(path \"children[other-part]\")", "'component' { 'children' := ['part' {}]; }"],
        // the value is missing, or only known during the run
        ["self.'m' < 4", "'component' {}"],
        ["min(path \"m\") < 4", "'component' {}"]
    ])('the condition %s accepts %s', async (text, instance) => {
        // when
        const diagnostics = await stepDiagnostics(condition(text), instance);

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        ["self.'n' < 4", "'component' { 'n' := 4; }", "'component' violates 'self.'n' < 4'"],
        ["self.'n'<4", "'sub-component' { 'n' := 4; }", "'sub-component' violates 'self.'n'<4'"],
        ["self.'n' /* three */\n   > 3", "'component' {}", "'component' violates 'self.'n' > 3'"],
        ["max(path \"n\") > 3", "'component' {}", "'component' violates 'max(path \"n\") > 3'"],
        ["exists(path \"children[missing]\")", "'component' {}",
         "'component' has an invalid constraint 'exists(path \"children[missing]\")': "
         + "Invalid path \"children[missing]\" at position 10: unknown type 'missing'"]
    ])('the condition %s rejects %s', async (text, instance, message) => {
        // when
        const diagnostics = await stepDiagnostics(condition(text), instance);

        // then
        expect(diagnostics).toEqual([`error: ${message}.`]);
    });

    test('a default is not used if a misspelled name can be the one of its attribute', async () => {
        // when
        const diagnostics = await stepDiagnostics(condition("self.'n' > 3"), "'component' { 'nn' := 4; }");

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toContain('Could not resolve');
    });

    test('a condition that is no boolean is an error where it is written', async () => {
        // when
        const diagnostics = await diagnosticsOf(`${condition("self.'n' + 1")} type 'T' { 'n' : integer; }`);

        // then
        expect(diagnostics).toEqual(["error: 'expression' expects a boolean, but the value is a number."]);
    });

    test.each([
        ["self.'n' + 1", "'expression' expects a boolean, but the value is a number."],
        ["self.'n' > \"a\"", "The operator '>' expects a number, but the value is the string \"a\"."],
        ["1 < self.'n' < 3", "The operator '<' expects a number, but the value on its left is the boolean of the "
                             + 'comparison before it.'],
        ["count() > 1", "'count' expects 1 argument, but gets 0. Missing: 'selection' (a path)."]
    ])('the condition %s with a wrong type is no error at the instances', async (text, message) => {
        // given
        const uses = "const instance 'T' 'i' := 'T' { 'n' := 4; }; const instance 'T' 'j' := 'T' { 'n' := 5; };";

        // when
        const diagnostics = await diagnosticsOf(`${condition(text)} type 'T' { 'n' : integer; } ${uses}`);

        // then
        expect(diagnostics).toEqual([`error: ${message}`]);
    });

    test('an instance with a wrong type in a value has only the error of the type', async () => {
        // given
        const text = `${condition("self.'n' < 4")} type 'T' { 'n' : integer; }
                      const instance 'T' 'i' := 'T' { 'n' := "a"; }; const instance 'T' 'j' := 'T' { 'n' := 4.5; };`;

        // when
        const diagnostics = await diagnosticsOf(text);

        // then
        expect(diagnostics).toEqual([
            'error: \'n\' expects an integer, but the value is the string "a".',
            "error: 'n' expects an integer, but the value is 4.5."
        ]);
    });

    test.each([
        ["self.'n' = 2", []],
        ["self.'n' = 2.5", ["error: 'T' violates 'self.'n' = 2.5'."]],
        ["self.'r' = 2.5", []]
    ])('the condition %s reads the integer result of 5 / 2 in an integer and the real one in a real',
       async (text, expected) => {
           // given
           const types = "type 'T' { 'n' : integer; 'r' : real; }";
           const instance = "const instance 'T' 'i' := 'T' { 'n' := 5 / 2; 'r' := 5 / 2; };";

           // when
           const diagnostics = await diagnosticsOf(`${condition(text)} ${types} ${instance}`);

           // then
           expect(diagnostics).toEqual(expected);
       });

    test('a path with a syntax error is an error where it is written, not at the instances', async () => {
        // given
        const text = `${condition('exists(path "a[")')} type 'T' {} const instance 'T' 'i' := 'T' {};`;

        // when
        const diagnostics = await diagnosticsOf(text);

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toContain('error: The annotation @MultiVariateConstraint is invalid: Invalid path "a["');
    });
});

describe('given @Requires and @Excludes', () => {
    test.each([
        ['@Requires { selection := path "children[part]"; }', "'component' { 'children' := ['other-part' {}]; }"],
        ['@Excludes { selection := path "children[other-part]"; }', "'component' { 'children' := ['part' {}]; }"],
        ['@Requires { selection := path "../steps"; }', "'component' {}"]
    ])('%s accepts %s', async (annotation, instance) => {
        // when
        const diagnostics = await stepDiagnostics(annotation, instance);

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        ['@Requires { selection := path "children[other-part]"; }', "'component' { 'children' := ['part' {}]; }",
         'requires path "children[other-part]" to select something, but it selects nothing'],
        ['@Excludes { selection := path "children | features | n"; }',
         "'component' { 'children' := ['part' {}]; 'features' := [data 'plain']; }",
         'excludes path "children | features | n", but it selects \'part\', data \'plain\', 3'],
        ['@Requires { selection := path "[missing]"; }', "'component' {}",
         "has an invalid 'selection' path: Invalid path \"[missing]\" at position 2: unknown type 'missing'"]
    ])('%s rejects %s', async (annotation, instance, message) => {
        // when
        const diagnostics = await stepDiagnostics(annotation, instance);

        // then
        expect(diagnostics).toEqual([`error: 'component' ${message}.`]);
    });

    test.each([
        "'component' { 'children' := ['missing' {}]; }",
        "'component' { 'childen' := ['other-part' {}]; }"
    ])('a name that links to nothing gives no second error in %s', async instance => {
        // when
        const diagnostics = await stepDiagnostics('@Requires { selection := path "children[other-part]"; }', instance);

        // then
        expect(diagnostics.every(diagnostic => diagnostic.includes('Could not resolve'))).toBe(true);
        expect(diagnostics.length).toBeGreaterThan(0);
    });

    test('a path with a syntax error is an error where it is written', async () => {
        // when
        const diagnostics = await diagnosticsOf('@Requires { selection := path "a["; } type \'T\' {}');

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toContain('error: The annotation @Requires is invalid: Invalid path "a["');
    });

    test('a selection that is no path has only the error of its type', async () => {
        // when
        const diagnostics = await diagnosticsOf('@Requires { selection := "a"; } type \'T\' {}');

        // then
        expect(diagnostics).toEqual(['error: \'selection\' expects a path, but the value is the string "a".']);
    });
});

/**
 * The DL files of EvoAl with the operators of the evolutionary algorithm and the kernels of smile, by their paths. The
 *   pipeline modules make the type 'model-learner' in the paths of the smile models known.
 */
const OPERATORS_AND_KERNELS = Object.fromEntries([
    ['core/de.evoal.core.main', 'de/evoal/core/base.dl'],
    ['plugins/de.evoal.optimisation.api', 'de/evoal/optimisation/core.dl'],
    ['plugins/de.evoal.optimisation.ea', 'de/evoal/optimisation/ea/optimisation.dl'],
    ['plugins/de.evoal.generator.main', 'de/evoal/pipeline/base.dl'],
    ['plugins/de.evoal.surrogate.api', 'de/evoal/surrogate/ml.dl'],
    ['plugins/de.evoal.surrogate.api', 'de/evoal/surrogate/pipeline.dl'],
    ['plugins/de.evoal.surrogate.smile', 'de/evoal/surrogate/smile/ml.dl']
].map(([folder, path]) => [path, coreDefinitions(folder, path)]));

describe('given a path with a position that finds no value', () => {
    /** The instance with two children and one data. */
    const instance = "'component' { 'children' := ['part' {}, 'part' {}]; 'features' := [data 'plain']; }";

    test.each([
        ["@RequiresScale { minimum := 'measurement-scale.nominal'; features := path \"features[2]\"; }",
         "has a 'features' path \"features[2]\" that selects nothing: [2] finds no value, the step finds 1"],
        ['@MultiVariateConstraint { \'expression\' := max(path "children[3]/n") > 0; }',
         'has a constraint with a path "children[3]/n" that selects nothing: [3] finds no value, the step finds 2']
    ])('%s gives a warning at the instance', async (annotation, warning) => {
        // when
        const diagnostics = await stepDiagnostics(annotation, instance);

        // then
        expect(diagnostics).toContain(`warning: 'component' ${warning}.`);
    });

    test.each([
        '@Excludes { selection := path "children[3]"; }',
        '@Requires { selection := path "children[2]"; }',
        '@MultiVariateConstraint { \'expression\' := !exists(path "children[3]"); }',
        '@MultiVariateConstraint { \'expression\' := count(path "children[3]") = 0; }',
        '@MultiVariateConstraint { \'expression\' := exists(path "children[3] otherwise children"); }'
    ])('%s gives no warning, since its path may select nothing', async annotation => {
        // when
        const diagnostics = await stepDiagnostics(annotation, instance);

        // then
        expect(diagnostics).toEqual([]);
    });
});

describe("given 'crowded-comparator' outside an evolutionary algorithm (de.evoal.optimisation.ea.optimisation)", () => {
    /** The error of a crowded comparator without 'nsga2-selection' in the replacement of an evolutionary algorithm. */
    const WITHOUT_SELECTION = "error: 'crowded-comparator' requires path "
                              + "\"..[evolutionary-algorithm]/replacement/selection[nsga2-selection]\"";

    /**
     * @returns The errors of an algorithm of another type with the comparator, each up to the end of the path.
     */
    async function otherAlgorithmErrors(comparator: string): Promise<string[]> {
        workspace.write({
            ...OPERATORS_AND_KERNELS,
            'other.dl': `
                import "definitions" from 'de.evoal.optimisation.core';
                module 'other' {
                    type 'other-algorithm' extends algorithm {}
                }`,
            'search.ddl': `
                import "definitions" from 'de.evoal.core.constraints';
                module 'search' {
                    data:
                        @LowerBoundary { boundary := 0.0; }
                        @UpperBoundary { boundary := 1.0; }
                        quotient real data 'x';
                        quotient real data 'f';
                        quotient real data 'g';
                }`,
            'test.ol': `
                import "definitions" from 'de.evoal.optimisation.core';
                import "definitions" from 'de.evoal.optimisation.ea.optimisation';
                import "definitions" from 'other';
                import "data" from 'search';
                module 'test' {
                    specify problem 'p' {
                        search for data 'x'
                        map with 'unknown-function' {}
                        and minimise data 'f', minimise data 'g'
                    }
                    configure 'other-algorithm' for 'p' {
                        'comparator' := ${comparator};
                        'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 1; } ];
                        'initialisation' := 'random-population' {};
                        'optimisation-function' := 'problem-function' {};
                    }
                }`
        });
        const diagnostics = await workspace.validate('test.ol');

        return diagnostics.map(describeDiagnostic)
                          .filter(diagnostic => diagnostic.startsWith('error'))
                          .map(error => error.split(' to select something')[0]);
    }

    test("another algorithm with 'hierarchical-comparator' is accepted", async () => {
        // when
        const errors = await otherAlgorithmErrors("'hierarchical-comparator' { order := [data 'f', data 'g']; }");

        // then
        expect(errors).toEqual([]);
    });

    test("another algorithm with 'crowded-comparator' is rejected", async () => {
        // when
        const errors = await otherAlgorithmErrors("'crowded-comparator' {}");

        // then
        expect(errors).toEqual([WITHOUT_SELECTION]);
    });
});

describe("given the @Excludes of the structural mutations (de.evoal.optimisation.ea.optimisation)", () => {
    /** The tree method of the mutations that build trees. */
    const METHOD = "method := grow { 'maximum-depth' := 3; };";

    /**
     * @returns The errors of an evolutionary algorithm whose model chromosome has the mutation, each up to what the
     *   path selects.
     */
    async function mutationErrors(mutation: string): Promise<string[]> {
        workspace.write({
            ...OPERATORS_AND_KERNELS,
            'models.dl': "module 'models' { type 'tree' {} }",
            'search.ddl': `
                import "definitions" from 'models';
                module 'search' {
                    data:
                        data 'tree' of instance 'tree';
                        quotient real data 'y';
                }`,
            'test.ol': `
                import "definitions" from 'de.evoal.optimisation.core';
                import "definitions" from 'de.evoal.optimisation.ea.optimisation';
                import "data" from 'search';
                module 'test' {
                    specify problem 'p' {
                        search for data 'tree'
                        map with 'unknown-function' {}
                        and minimise data 'y'
                    }
                    configure 'evolutionary-algorithm' for 'p' {
                        'size-of-population' := 4;
                        'number-of-offspring' := 4;
                        'parent-selection' := 'tournament-selection' { size := 2; };
                        genotype := genotype {
                            chromosomes := [
                                'model-chromosome' {
                                    features := [data 'tree'];
                                    recombination := [];
                                    mutation := [ ${mutation} ];
                                }
                            ];
                        };
                        replacement := 'plus-replacement' {
                            selection := 'elite-selection' { count := 4; rest := 'random-selection' {}; };
                        };
                        'comparator' := 'numeric-comparator' {};
                        'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 1; } ];
                        'initialisation' := 'random-population' {};
                        'optimisation-function' := 'problem-function' {};
                    }
                }`
        });
        const diagnostics = await workspace.validate('test.ol');

        return diagnostics.map(describeDiagnostic)
                          .filter(diagnostic => diagnostic.startsWith('error'))
                          .map(error => error.split(', but it selects')[0]);
    }

    test.each([
        ['subtree-mutation', METHOD],
        ['array-size-mutation', METHOD],
        ['array-reorder-mutation', '']
    ])("'%s' without a 'gene-probability' is accepted", async (type, attributes) => {
        // when
        const errors = await mutationErrors(`'${type}' { ${attributes} }`);

        // then
        expect(errors).toEqual([]);
    });

    test.each([
        ['subtree-mutation', METHOD],
        ['array-size-mutation', METHOD],
        ['array-reorder-mutation', '']
    ])("'%s' with a 'gene-probability' is rejected", async (type, attributes) => {
        // when
        const errors = await mutationErrors(`'${type}' { ${attributes} 'gene-probability' := 0.5; }`);

        // then
        expect(errors).toEqual([`error: '${type}' excludes path "gene-probability"`]);
    });
});

describe("given the @Requires of the correlation-aware operators (de.evoal.optimisation.ea.optimisation)", () => {
    /**
     * @returns The errors of an evolutionary algorithm whose only chromosome is of the type, with the features, a
     *   'linkage-crossover' and a 'correlation-aware-mutation', also inside a 'single-choice-mutation'.
     */
    async function chromosomeErrors(chromosome: string, features: string, mutation: string): Promise<string[]> {
        workspace.write({
            ...OPERATORS_AND_KERNELS,
            'models.dl': "module 'models' { type 'tree' {} }",
            'search.ddl': `
                import "definitions" from 'de.evoal.core.constraints';
                import "definitions" from 'models';
                module 'search' {
                    data:
                        @LowerBoundary { boundary := 0.0; }
                        @UpperBoundary { boundary := 1.0; }
                        quotient real data 'x';
                        @LowerBoundary { boundary := 0; }
                        @UpperBoundary { boundary := 10; }
                        quotient integer data 'n';
                        data 'tree' of instance 'tree';
                        quotient real data 'y';
                }`,
            'test.ol': `
                import "definitions" from 'de.evoal.optimisation.core';
                import "definitions" from 'de.evoal.optimisation.ea.optimisation';
                import "data" from 'search';
                module 'test' {
                    specify problem 'p' {
                        search for ${features}
                        map with 'unknown-function' {}
                        and minimise data 'y'
                    }
                    configure 'evolutionary-algorithm' for 'p' {
                        'size-of-population' := 4;
                        'number-of-offspring' := 4;
                        'parent-selection' := 'tournament-selection' { size := 2; };
                        genotype := genotype {
                            chromosomes := [
                                '${chromosome}' {
                                    features := [${features}];
                                    recombination := [
                                        'linkage-crossover' {
                                            crossover := 'single-point-crossover' { probability := 0.9; };
                                        }
                                    ];
                                    mutation := [
                                        'correlation-aware-mutation' { mutation := ${mutation}; },
                                        'single-choice-mutation' {
                                            children := [ 'correlation-aware-mutation' { mutation := ${mutation}; } ];
                                            weights := [1.0];
                                        }
                                    ];
                                }
                            ];
                        };
                        replacement := 'plus-replacement' {
                            selection := 'elite-selection' { count := 4; rest := 'random-selection' {}; };
                        };
                        'comparator' := 'numeric-comparator' {};
                        'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 1; } ];
                        'initialisation' := 'random-population' {};
                        'optimisation-function' := 'problem-function' {};
                    }
                }`
        });
        const diagnostics = await workspace.validate('test.ol');

        return diagnostics.map(describeDiagnostic)
                          .filter(diagnostic => diagnostic.startsWith('error'));
    }

    test.each([
        ['double-chromosome', "data 'x'", "'gaussian-mutation' { sigma := 0.1; }"],
        ['integer-chromosome', "data 'n'", "'random-reset-mutation' {}"],
        ['bit-chromosome', "data 'x'", "'bit-flip-mutation' {}"],
        ['gray-chromosome', "data 'x'", "'bit-flip-mutation' {}"]
    ])("they apply to a '%s' of %s", async (chromosome, features, mutation) => {
        // when
        const errors = await chromosomeErrors(chromosome, features, mutation);

        // then
        expect(errors).toEqual([]);
    });

    test('they are rejected on a model chromosome, also inside a \'single-choice-mutation\'', async () => {
        // when
        const errors = await chromosomeErrors('model-chromosome', "data 'tree'", "'random-reset-mutation' {}");

        // then
        expect(errors.map(error => error.substring(0, error.indexOf(' requires path')))).toEqual([
            "error: 'linkage-crossover'",
            "error: 'correlation-aware-mutation'",
            "error: 'correlation-aware-mutation'"
        ]);
    });
});

describe("given the @Requires of NSGA-II (de.evoal.optimisation.ea.optimisation)", () => {
    /** The NSGA-II selection of a plus or comma replacement. */
    const NSGA2 = "'nsga2-selection' {}";

    /** A binary tournament. */
    const TOURNAMENT = "'tournament-selection' { size := 2; }";

    /** The crowded comparator. */
    const CROWDED = "'crowded-comparator' {}";

    /** The error of a selection that is not directly in a plus or comma replacement. */
    const NOT_IN_REPLACEMENT = "error: 'nsga2-selection' requires path "
                               + "\"..[plus-replacement] | ..[comma-replacement]\"";

    /** The error of a selection without the crowded comparator of the algorithm. */
    const WITHOUT_COMPARATOR = "error: 'nsga2-selection' requires path "
                               + "\"../..[evolutionary-algorithm]/comparator[crowded-comparator]\"";

    /** The error of a crowded comparator without 'nsga2-selection' in the replacement. */
    const WITHOUT_SELECTION = "error: 'crowded-comparator' requires path "
                              + "\"..[evolutionary-algorithm]/replacement/selection[nsga2-selection]\"";

    /**
     * @returns The errors of an evolutionary algorithm with the parent selection, the replacement and the comparator,
     *   each up to the end of the path.
     */
    async function algorithmErrors(parentSelection: string, replacement: string,
                                   comparator: string): Promise<string[]> {
        workspace.write({
            ...OPERATORS_AND_KERNELS,
            'search.ddl': `
                import "definitions" from 'de.evoal.core.constraints';
                module 'search' {
                    data:
                        @LowerBoundary { boundary := 0.0; }
                        @UpperBoundary { boundary := 1.0; }
                        quotient real data 'x';
                        quotient real data 'f';
                        quotient real data 'g';
                }`,
            'test.ol': `
                import "definitions" from 'de.evoal.optimisation.core';
                import "definitions" from 'de.evoal.optimisation.ea.optimisation';
                import "data" from 'search';
                module 'test' {
                    specify problem 'p' {
                        search for data 'x'
                        map with 'unknown-function' {}
                        and minimise data 'f', minimise data 'g'
                    }
                    configure 'evolutionary-algorithm' for 'p' {
                        'size-of-population' := 4;
                        'number-of-offspring' := 4;
                        'parent-selection' := ${parentSelection};
                        genotype := genotype {
                            chromosomes := [
                                'double-chromosome' {
                                    features := [data 'x'];
                                    recombination := [ 'sbx-crossover' { probability := 0.9; } ];
                                    mutation := [ 'polynomial-mutation' {} ];
                                }
                            ];
                        };
                        replacement := ${replacement};
                        'comparator' := ${comparator};
                        'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 1; } ];
                        'initialisation' := 'random-population' {};
                        'optimisation-function' := 'problem-function' {};
                    }
                }`
        });
        const diagnostics = await workspace.validate('test.ol');

        return diagnostics.map(describeDiagnostic)
                          .filter(diagnostic => diagnostic.startsWith('error'))
                          .map(error => error.substring(0, error.indexOf(' to select something')));
    }

    test.each([
        ['plus-replacement'],
        ['comma-replacement']
    ])("NSGA-II with the crowded comparator and 'nsga2-selection' in a '%s' is accepted", async replacement => {
        // when
        const errors = await algorithmErrors(TOURNAMENT, `'${replacement}' { selection := ${NSGA2}; }`, CROWDED);

        // then
        expect(errors).toEqual([]);
    });

    test("the crowded comparator without 'nsga2-selection' is rejected", async () => {
        // when
        const errors = await algorithmErrors(TOURNAMENT, `'plus-replacement' { selection := ${TOURNAMENT}; }`, CROWDED);

        // then
        expect(errors).toEqual([WITHOUT_SELECTION]);
    });

    test("'nsga2-selection' without the crowded comparator is rejected", async () => {
        // when
        const errors = await algorithmErrors(TOURNAMENT, `'plus-replacement' { selection := ${NSGA2}; }`,
                                             "'hierarchical-comparator' { order := [data 'f', data 'g']; }");

        // then
        expect(errors).toEqual([WITHOUT_COMPARATOR]);
    });

    test("'nsga2-selection' as parent selection is rejected", async () => {
        // when
        const errors = await algorithmErrors(NSGA2, `'plus-replacement' { selection := ${NSGA2}; }`, CROWDED);

        // then
        expect(errors).toEqual([NOT_IN_REPLACEMENT, WITHOUT_COMPARATOR]);
    });

    test("'nsga2-selection' nested in another selection is rejected", async () => {
        // given
        const elite = `'elite-selection' { count := 1; rest := ${NSGA2}; }`;

        // when
        const errors = await algorithmErrors(TOURNAMENT, `'plus-replacement' { selection := ${elite}; }`, CROWDED);

        // then
        expect(errors).toEqual([NOT_IN_REPLACEMENT, WITHOUT_COMPARATOR, WITHOUT_SELECTION]);
    });

    test("'nsga2-selection' in the survivor replacement is rejected", async () => {
        // when
        const errors = await algorithmErrors(TOURNAMENT, `'survivor-replacement' { selection := ${NSGA2}; }`, CROWDED);

        // then
        expect(errors).toEqual([NOT_IN_REPLACEMENT]);
    });
});

describe("given the chromosomes of 'evolutionary-algorithm' (de.evoal.optimisation.ea.optimisation)", () => {
    /** The error of a search variable in no chromosome. */
    const MISSING = "error: 'evolutionary-algorithm' needs an entry in 'chromosomes' of 'genotype' for 'y'.";

    /** The error of a search variable in two chromosomes. */
    const TWICE = "error: 'evolutionary-algorithm' has more than one entry in 'chromosomes' of 'genotype' for 'x'.";

    /** The error of a feature of a chromosome that is no search variable. */
    const NOT_SEARCHED = "error: 'evolutionary-algorithm' has an entry in 'chromosomes' of 'genotype' for 'z', "
                         + "but path \"/algorithm/problem/searchSpace\" does not select it.";

    /**
     * @returns The errors of an evolutionary algorithm that searches for the data and has a double chromosome with each
     *   of the lists of features.
     */
    async function genotypeErrors(search: string, features: string[]): Promise<string[]> {
        const chromosomes = features.map(list => `'double-chromosome' { features := [${list}]; recombination := []; `
                                                 + "mutation := [ 'polynomial-mutation' {} ]; }")
                                    .join(', ');
        workspace.write({
            ...OPERATORS_AND_KERNELS,
            'search.ddl': `
                import "definitions" from 'de.evoal.core.constraints';
                module 'search' {
                    data:
                        @LowerBoundary { boundary := 0.0; }
                        @UpperBoundary { boundary := 1.0; }
                        quotient real data 'x';
                        @LowerBoundary { boundary := 0.0; }
                        @UpperBoundary { boundary := 1.0; }
                        quotient real data 'y';
                        @LowerBoundary { boundary := 0.0; }
                        @UpperBoundary { boundary := 1.0; }
                        quotient real data 'z';
                        quotient real data 'f';
                }`,
            'test.ol': `
                import "definitions" from 'de.evoal.optimisation.core';
                import "definitions" from 'de.evoal.optimisation.ea.optimisation';
                import "data" from 'search';
                module 'test' {
                    specify problem 'p' {
                        search for ${search}
                        map with 'unknown-function' {}
                        and minimise data 'f'
                    }
                    configure 'evolutionary-algorithm' for 'p' {
                        'size-of-population' := 4;
                        'number-of-offspring' := 4;
                        'parent-selection' := 'tournament-selection' { size := 2; };
                        genotype := genotype { chromosomes := [ ${chromosomes} ]; };
                        replacement := 'plus-replacement' {
                            selection := 'elite-selection' { count := 4; rest := 'random-selection' {}; };
                        };
                        'comparator' := 'numeric-comparator' {};
                        'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 1; } ];
                        'initialisation' := 'random-population' {};
                        'optimisation-function' := 'problem-function' {};
                    }
                }`
        });
        const diagnostics = await workspace.validate('test.ol');

        return diagnostics.map(describeDiagnostic)
                          .filter(diagnostic => diagnostic.startsWith('error'));
    }

    test('every search variable in exactly one chromosome is accepted', async () => {
        // when
        const errors = await genotypeErrors("data 'x', data 'y'", ["data 'x'", "data 'y'"]);

        // then
        expect(errors).toEqual([]);
    });

    test('a search variable in no chromosome is rejected', async () => {
        // when
        const errors = await genotypeErrors("data 'x', data 'y'", ["data 'x'"]);

        // then
        expect(errors).toEqual([MISSING]);
    });

    test('a search variable in two chromosomes is rejected', async () => {
        // when
        const errors = await genotypeErrors("data 'x', data 'y'", ["data 'x', data 'y'", "data 'x'"]);

        // then
        expect(errors).toEqual([TWICE]);
    });

    test('a feature of a chromosome that is no search variable is rejected', async () => {
        // when
        const errors = await genotypeErrors("data 'x'", ["data 'x', data 'z'"]);

        // then
        expect(errors).toEqual([NOT_SEARCHED]);
    });

    test('a feature twice in one chromosome counts once and is left to the start of the algorithm', async () => {
        // when
        const errors = await genotypeErrors("data 'x'", ["data 'x', data 'x'"]);

        // then
        expect(errors).toEqual([]);
    });
});

describe('given the kernels of smile (de.evoal.surrogate.smile.ml)', () => {
    /**
     * @returns The diagnostics of an MLL module with the model, whose input 'x' is of the scale, and with the outputs.
     */
    async function modelDiagnostics(model: string, inputScale = 'quotient', outputs = "'y'"): Promise<string[]> {
        workspace.write({
            ...OPERATORS_AND_KERNELS,
            'kernels.ddl': `module 'kernels' { data: ${inputScale} real data 'x'; quotient real data 'y'; `
                           + "quotient real data 'z'; }",
            'test.mll': `
                import "definitions" from 'de.evoal.surrogate.ml';
                import "definitions" from 'de.evoal.surrogate.smile.ml';
                import "data" from 'kernels';
                module 'test' {
                    specify learning-task {
                        input features 'x'
                        output features ${outputs}
                        learning from [ "training.csv" ]
                        serialise to "model.pson"
                    }
                    specify model ${model}
                }`
        });
        const diagnostics = await workspace.validate('test.mll');

        return diagnostics.map(describeDiagnostic);
    }

    /**
     * @returns A 'gaussian-process' with the kernel, the iterations and the noise.
     */
    function process(kernel: string, iterations: number, noise = '0.01'): string {
        return `'gaussian-process' { 'kernel' := ${kernel}; 'noise' := ${noise}; 'tolerance' := 1e-5; `
               + `'iterations' := ${iterations}; }`;
    }

    /**
     * @returns An 'epsilon-svr' with the kernel.
     */
    function svr(kernel: string): string {
        return `'epsilon-svr' { 'soft-margin' := 1.0; 'tolerance' := 0.001; 'ε' := 0.1; kernel := ${kernel}; }`;
    }

    /**
     * @returns The warning of the fit about the scale and the offset of a polynomial or hyperbolic tangent kernel.
     */
    function scaleAndOffset(type: string): string {
        return `warning: '${type}' violates a constraint: the fit of the 'gaussian-process' moves 'scale' into `
               + "[0.01, 100] and 'offset' into [1e-5, 1e5].";
    }

    /** The warning about a negative offset of a hyperbolic tangent kernel in a 'gaussian-process'. */
    const NEGATIVE_OFFSET = "warning: 'hyperbolic-tangent' violates a constraint: with a negative 'offset' the kernel "
                            + "matrix of the 'gaussian-process' is likely indefinite.";

    /**
     * @returns The messages of the warnings of the diagnostics.
     */
    function warnings(diagnostics: string[]): string[] {
        return diagnostics.filter(diagnostic => diagnostic.startsWith('warning'));
    }

    test.each([
        'linear {}',
        "polynomial { 'degree' := 2; 'scale' := 0.5; 'offset' := 1.0; }",
        "gaussian { 'σ' := 0.2; }",
        "'matérn' { 'σ' := 0.2; 'ν' := 2.5; }",
        "laplacian { 'σ' := 0.2; }",
        "'hyperbolic-tangent' { scale := 0.5; offset := 1.0; }",
        "pearson { 'σ' := 0.2; 'ω' := 1.0; }",
        'hellinger {}',
        "sum { 'kernel-1' := linear {}; 'kernel-2' := gaussian { 'σ' := 0.2; }; }",
        "product { 'kernel-1' := linear {}; 'kernel-2' := gaussian { 'σ' := 0.2; }; }"
    ])("%s with starting values inside the bounds of the fit has no diagnostic in a 'gaussian-process' and an "
       + "'epsilon-svr'", async kernel => {
        // when
        const inProcess = await modelDiagnostics(process(kernel, 100));
        const inSvr = await modelDiagnostics(svr(kernel));

        // then
        expect(inProcess).toEqual([]);
        expect(inSvr).toEqual([]);
    });

    test.each([
        ['polynomial', "polynomial { 'degree' := 2; 'scale' := 200.0; 'offset' := 1.0; }"],
        ['polynomial', "polynomial { 'degree' := 2; 'scale' := 0.5; 'offset' := 0.0; }"],
        ['hyperbolic-tangent', "'hyperbolic-tangent' { scale := 0.001; offset := 1.0; }"],
        ['hyperbolic-tangent', "'hyperbolic-tangent' { scale := 0.5; offset := 0.0; }"]
    ])("a %s kernel %s warns in a 'gaussian-process' with 'iterations' > 0", async (type, kernel) => {
        // when
        const diagnostics = await modelDiagnostics(process(kernel, 100));

        // then
        expect(warnings(diagnostics)).toEqual([scaleAndOffset(type)]);
    });

    test.each([
        ['gaussian', "gaussian { 'σ' := 1e-6; }"],
        ['laplacian', "laplacian { 'σ' := 2e5; }"],
        ['matérn', "'matérn' { 'σ' := 1e-6; 'ν' := 2.5; }"],
        ['pearson', "pearson { 'σ' := 2e5; 'ω' := 1.0; }"]
    ])("a %s kernel %s warns about 'σ' in a 'gaussian-process' with 'iterations' > 0", async (type, kernel) => {
        // when
        const diagnostics = await modelDiagnostics(process(kernel, 100));

        // then
        expect(warnings(diagnostics)).toEqual([`warning: '${type}' violates a constraint: the fit of the `
                                               + "'gaussian-process' moves 'σ' into [1e-5, 1e5]."]);
    });

    test.each([
        "gaussian { 'σ' := 1e-6; }",
        "laplacian { 'σ' := 2e5; }",
        "'matérn' { 'σ' := 1e-6; 'ν' := 2.5; }",
        "pearson { 'σ' := 2e5; 'ω' := 1.0; }"
    ])("%s does not warn about 'σ' in a 'gaussian-process' with 'iterations' 0 and in an 'epsilon-svr'",
       async kernel => {
        // when
        const withoutFit = await modelDiagnostics(process(kernel, 0));
        const inSvr = await modelDiagnostics(svr(kernel));

        // then
        expect(withoutFit).toEqual([]);
        expect(inSvr).toEqual([]);
    });

    test.each([
        "polynomial { 'degree' := 2; 'scale' := 200.0; 'offset' := 1.0; }",
        "'hyperbolic-tangent' { scale := 0.001; offset := 1.0; }"
    ])("%s does not warn in a 'gaussian-process' with 'iterations' 0 and in an 'epsilon-svr'", async kernel => {
        // when
        const withoutFit = await modelDiagnostics(process(kernel, 0));
        const inSvr = await modelDiagnostics(svr(kernel));

        // then
        expect(withoutFit).toEqual([]);
        expect(inSvr).toEqual([]);
    });

    test("a starting value outside the bounds of the fit warns inside a 'sum'", async () => {
        // given
        const kernel = "sum { 'kernel-1' := gaussian { 'σ' := 0.2; }; "
                       + "'kernel-2' := polynomial { 'degree' := 2; 'scale' := 200.0; 'offset' := 1.0; }; }";

        // when
        const diagnostics = await modelDiagnostics(process(kernel, 100));

        // then
        expect(warnings(diagnostics)).toEqual([scaleAndOffset('polynomial')]);
    });

    test("a polynomial 'scale' of 0 is an error", async () => {
        // given
        const kernel = "polynomial { 'degree' := 2; 'scale' := 0.0; 'offset' := 1.0; }";

        // when
        const diagnostics = await modelDiagnostics(svr(kernel));

        // then
        expect(diagnostics).toEqual(["error: 'scale' is 0.0, but must be > 0.0."]);
    });

    test.each([0, 100])("a negative tanh 'offset' warns once in a 'gaussian-process' with %d iterations",
                        async iterations => {
        // when
        const diagnostics = await modelDiagnostics(process("'hyperbolic-tangent' { scale := 0.5; offset := -1.0; }",
                                                           iterations));

        // then
        expect(warnings(diagnostics)).toEqual([NEGATIVE_OFFSET]);
    });

    test("a negative tanh 'offset' does not warn in an 'epsilon-svr'", async () => {
        // when
        const diagnostics = await modelDiagnostics(svr("'hyperbolic-tangent' { scale := 0.5; offset := -1.0; }"));

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        ['-2.0e5', "warning: 'offset' is -200000.0, but must be >= -100000.0."],
        ['2.0e5', "warning: 'offset' is 200000.0, but must be <= 100000.0."]
    ])("a tanh 'offset' of %s warns in an 'epsilon-svr'", async (offset, warning) => {
        // when
        const diagnostics = await modelDiagnostics(svr(`'hyperbolic-tangent' { scale := 0.5; offset := ${offset}; }`));

        // then
        expect(warnings(diagnostics)).toEqual([warning]);
    });

    test.each([
        ['1e-12', 100, 1],
        ['2e5', 100, 1],
        ['1e-12', 0, 0]
    ])("a 'noise' of %s with %d iterations gives %d warnings", async (noise, iterations, count) => {
        // when
        const diagnostics = await modelDiagnostics(process("gaussian { 'σ' := 0.2; }", iterations, noise));

        // then
        expect(warnings(diagnostics)).toEqual(Array(count).fill("warning: 'gaussian-process' violates a constraint: "
                                                                + "the fit moves 'noise' into [1e-10, 1e5]."));
    });

    test("a 'gaussian-process' on an ordinal input is an error", async () => {
        // when
        const diagnostics = await modelDiagnostics(process("gaussian { 'σ' := 0.2; }", 100), 'ordinal');

        // then
        expect(diagnostics).toEqual(["error: 'gaussian-process' needs data of at least cardinal scale, but 'x' is "
                                     + 'ordinal.']);
    });

    test("a 'gaussian-process' with two outputs is an error", async () => {
        // when
        const diagnostics = await modelDiagnostics(process("gaussian { 'σ' := 0.2; }", 100), 'quotient', "'y', 'z'");

        // then
        expect(diagnostics).toEqual(["error: 'gaussian-process' violates a constraint: it predicts exactly one "
                                     + 'output.']);
    });
});

describe("given the bounds of 'prediction-interval' (de.evoal.surrogate.adaption.interval.optimisation)", () => {
    /**
     * @returns The diagnostics of a search whose fitness pipeline adapts the prediction with the confidence level.
     */
    async function searchDiagnostics(confidenceLevel: string): Promise<string[]> {
        workspace.write({
            ...OPERATORS_AND_KERNELS,
            'de/evoal/surrogate/optimisation.dl':
                coreDefinitions('plugins/de.evoal.surrogate.api', 'de/evoal/surrogate/optimisation.dl'),
            'de/evoal/surrogate/adaption/optimisation.dl':
                coreDefinitions('plugins/de.evoal.surrogate.adaption', 'de/evoal/surrogate/adaption/optimisation.dl'),
            'de/evoal/surrogate/adaption/interval/optimisation.dl':
                coreDefinitions('plugins/de.evoal.surrogate.adaption',
                                'de/evoal/surrogate/adaption/interval/optimisation.dl'),
            'other.dl': `
                import "definitions" from 'de.evoal.optimisation.core';
                module 'other' {
                    type 'other-algorithm' extends algorithm {}
                }`,
            'interval.ddl': `
                import "definitions" from 'de.evoal.core.constraints';
                module 'interval' {
                    data:
                        @LowerBoundary { boundary := 0.0; }
                        @UpperBoundary { boundary := 1.0; }
                        quotient real data 'x';
                        quotient real data 'y';
                }`,
            'test.ol': `
                import "definitions" from 'de.evoal.optimisation.core';
                import "definitions" from 'de.evoal.surrogate.optimisation';
                import "definitions" from 'de.evoal.surrogate.adaption.interval.optimisation';
                import "definitions" from 'other';
                import "data" from 'interval';
                module 'test' {
                    specify problem 'p' {
                        search for data 'x'
                        map with surrogate {
                            'model-file' := "model.pson";
                            'input-space' := [data 'x'];
                            'output-space' := [data 'y'];
                        }
                        and minimise data 'y'
                    }
                    configure 'other-algorithm' for 'p' {
                        'comparator' := 'numeric-comparator' {};
                        'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 1; } ];
                        'initialisation' := 'random-population' {};
                        'optimisation-function' := 'problem-function' {};
                        'fitness-pipeline' := ['prediction-interval' { 'confidence-level' := ${confidenceLevel}; }];
                    }
                }`
        });
        const diagnostics = await workspace.validate('test.ol');

        return diagnostics.map(describeDiagnostic);
    }

    test.each(['0.95', '1.0e-9', '0.999999999'])("the 'confidence-level' %s is accepted", async confidenceLevel => {
        // when
        const diagnostics = await searchDiagnostics(confidenceLevel);

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        ['0.0', "error: 'confidence-level' is 0.0, but must be > 0.0."],
        ['1.0', "error: 'confidence-level' is 1.0, but must be < 1.0."]
    ])("the 'confidence-level' %s is rejected", async (confidenceLevel, error) => {
        // when
        const diagnostics = await searchDiagnostics(confidenceLevel);

        // then
        expect(diagnostics).toEqual([error]);
    });
});

describe('given data without a name', () => {
    test.each([
        '@MultiVariateConstraint { \'expression\' := !exists(path "features"); }',
        '@Excludes { selection := path "features"; }',
        '@Requires { selection := path "features/scale"; }',
        "@RequiresScale { minimum := 'measurement-scale.cardinal'; features := path \"features\"; }"
    ])('%s reports nothing besides the syntax error', async annotation => {
        // when
        const diagnostics = await stepDiagnostics(annotation, "'component' { 'features' := [data ]; }");

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toContain('Expecting');
    });
});

describe('given requirements on data', () => {
    const scale = "@RequiresScale { minimum := 'measurement-scale.cardinal'; features := path \"features\"; }";
    const representation = "@RequiresRepresentation { representations := ['representation.real', "
                           + "'representation.integer']; features := path \"features\"; }";
    const both = '@RequiresBoundaries { lower := true; upper := true; features := path "features"; }';
    const upper = '@RequiresBoundaries { upper := true; features := path "features"; }';

    /**
     * @returns The diagnostics of a component with the data as its features.
     */
    function featureDiagnostics(annotation: string, data: string[]): Promise<string[]> {
        const features = data.map(name => `data '${name}'`).join(', ');

        return stepDiagnostics(annotation, `'component' { 'features' := [${features}]; }`);
    }

    test.each([
        ['a scale', scale, ['celsius', 'typed', 'structure']],
        ['a representation', representation, ['plain', 'level', 'celsius']],
        ['two boundaries', both, ['celsius', 'whole', 'flag', 'size', 'structure']],
        ['nothing without data', scale, []]
    ])('the requirement of %s accepts the data that meets it', async (_, annotation, data) => {
        // when
        const diagnostics = await featureDiagnostics(annotation, data);

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        [scale, 'plain', "needs data of at least cardinal scale, but 'plain' is nominal"],
        [scale, 'level', "needs data of at least cardinal scale, but 'level' is ordinal"],
        [scale, 'size', "needs data of at least cardinal scale, but 'size' is ordinal"],
        [representation, 'word', "needs real or integer data, but 'word' is string data"],
        [representation, 'size', "needs real or integer data, but 'size' is enum data"],
        [representation, 'structure', "needs real or integer data, but 'structure' is structured data"],
        [both, 'plain',
         "needs a lower and an upper boundary for its data, but 'plain' has neither a lower nor an upper boundary"],
        [both, 'lower', "needs a lower and an upper boundary for its data, but 'lower' has no upper boundary"],
        [upper, 'lower', "needs an upper boundary for its data, but 'lower' has no upper boundary"],
        [both, 'hot',
         "needs a lower and an upper boundary for its data, but The boundaries of data 'hot' are contradicting: lower "
         + 'Bound[value=2000.0, inclusive=true], upper Bound[value=1000.0, inclusive=false]'],
        [both, 'empty',
         "needs a lower and an upper boundary for its data, but The boundaries of data 'empty' are contradicting: "
         + 'lower Bound[value=1.0, inclusive=false], upper Bound[value=1.0, inclusive=true]']
    ])('%s rejects the data %s', async (annotation, data, message) => {
        // when
        const diagnostics = await featureDiagnostics(annotation, ['celsius', data].slice(annotation === both ? 1 : 0));

        // then
        expect(diagnostics).toContain(`error: 'component' ${message}.`);
        expect(diagnostics).toHaveLength(1);
    });

    test('a path that selects no data is an error', async () => {
        // when
        const diagnostics = await stepDiagnostics(scale.replace('"features"', '"n"'), "'component' {}");

        // then
        expect(diagnostics).toEqual([
            "error: 'component' selects 3 with 'features' path \"n\", which is no data."
        ]);
    });

    test('data that links to nothing gives no second error', async () => {
        // when
        const diagnostics = await featureDiagnostics(scale, ['missing']);

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toContain('Could not resolve');
    });

    test.each([
        ["'one'(data 'word')", "The parameter 'feature' of 'one' needs data of at least ordinal scale, but 'word' is "
                               + 'nominal'],
        ["'all'([data 'level', data 'word'])",
         "The parameter 'features' of 'all' needs data of at least ordinal scale, but 'word' is nominal"]
    ])('the path of a parameter starts at the data of the argument in %s', async (call, message) => {
        // given
        const annotation = "@RequiresScale { minimum := 'measurement-scale.ordinal'; features := path \".\"; }";
        workspace.write({
            'functions.dl': `
                import "definitions" from 'de.evoal.core.constraints';
                module 'functions' {
                    def void 'one'(${annotation} data 'feature');
                    def void 'all'(${annotation} array data 'features');
                }`,
            'calls.ddl': `
                import "definitions" from 'functions';
                import "data" from 'data';
                module 'calls' { constraints: 'one'(data 'level'); 'all'([]); ${call}; }`
        });

        // when
        const diagnostics = await workspace.validate('calls.ddl');

        // then
        expect(diagnostics.map(describeDiagnostic)).toEqual([`error: ${message}.`]);
    });
});

describe('given @RequiresProperInterval', () => {
    const annotation = '@RequiresProperInterval { features := path "features"; }';

    /** Data with few values, next to the data of `data.ddl`. */
    const INTERVALS = `
        import "definitions" from 'de.evoal.core.constraints';
        import "definitions" from 'functions';
        module 'intervals' {
            types:
                @UpperBoundary { boundary := 10; }
                cardinal type 'capped';
                ordinal enum 'single' ('only');
            data:
                @LowerBoundary { boundary := 1; }
                @UpperBoundary { boundary := 1; }
                real data 'point';
                @LowerBoundary { boundary := 10; }
                real data 'at-cap' of type 'capped';
                @LowerBoundary { boundary := 3; }
                @UpperBoundary { boundary := 3; }
                integer data 'three';
                @LowerBoundary { boundary := 1; inclusive := false; }
                @UpperBoundary { boundary := 2; inclusive := false; }
                integer data 'between';
                @LowerBoundary { boundary := 1; inclusive := false; }
                @UpperBoundary { boundary := 2; inclusive := false; }
                real data 'open';
                @LowerBoundary { boundary := 1; inclusive := false; }
                @UpperBoundary { boundary := 1.0000000000000002; inclusive := false; }
                real data 'gap';
                @LowerBoundary { boundary := 'one'(); }
                @UpperBoundary { boundary := 'one'(); }
                real data 'called';
                data 'one-literal' of enum 'single';
        }`;

    /** The function of the boundaries of `'called'` and a function whose parameter has the annotation. */
    const FUNCTIONS = `
        import "definitions" from 'de.evoal.core.constraints';
        module 'functions' {
            def real 'one'();
            def void 'proper'(@RequiresProperInterval { features := path "."; } data 'feature');
        }`;

    /**
     * @returns The diagnostics of a component with the annotation and the data of both modules as its features.
     */
    async function intervalDiagnostics(text: string, data: string[]): Promise<string[]> {
        const features = data.map(name => `data '${name}'`).join(', ');
        workspace.write({
            'functions.dl': FUNCTIONS,
            'intervals.ddl': INTERVALS,
            'steps.dl': `
                import "definitions" from 'de.evoal.core.constraints';
                module 'steps' {
                    ${text}
                    type 'component' { 'features' : optional array data; }
                }`,
            'test.generator': `
                import "definitions" from 'steps';
                import "data" from 'data';
                import "data" from 'intervals';
                module 'test' {
                    pipeline 'p' [ step { component 'component' { 'features' := [${features}]; } } ]
                    begin
                    end
                }`
        });
        const diagnostics = await workspace.validate('test.generator');

        return diagnostics.map(describeDiagnostic);
    }

    test.each([
        ['two different boundaries', ['celsius', 'whole', 'open']],
        ['one boundary', ['lower']],
        ['no boundary', ['plain', 'level', 'typed']],
        ['boolean, string and structured data', ['flag', 'word', 'structure']],
        ['an enum with two literals', ['size']]
    ])('it accepts data with %s', async (_, data) => {
        // when
        const diagnostics = await intervalDiagnostics(annotation, data);

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        ['equal included boundaries', 'point', "'point' has only the value 1.0 between its boundaries"],
        ['a lower boundary equal to the upper boundary of its type', 'at-cap',
         "'at-cap' has only the value 10.0 between its boundaries"],
        ['integer boundaries around a single whole number', 'three',
         "'three' has only the value 3 between its boundaries"],
        ['integer boundaries without a whole number between them', 'between',
         "'between' has no whole number between its boundaries"],
        ['real boundaries without a double between them', 'gap', "'gap' has no value between its boundaries"],
        ['an enum with a single literal', 'one-literal', "the enum 'single' of 'one-literal' has only one literal"]
    ])('it rejects data with %s', async (_, data, message) => {
        // when
        const diagnostics = await intervalDiagnostics(annotation, ['celsius', data]);

        // then
        expect(diagnostics).toEqual([`error: 'component' needs data with more than one value, but ${message}.`]);
    });

    test('boundaries computed by a call are left to the run', async () => {
        // when
        const diagnostics = await intervalDiagnostics(annotation, ['called']);

        // then
        expect(diagnostics).toEqual([]);
    });

    test('on a parameter of a function it checks the data of the argument', async () => {
        // given
        workspace.write({
            'functions.dl': FUNCTIONS,
            'intervals.ddl': INTERVALS,
            'calls.ddl': `
                import "definitions" from 'functions';
                import "data" from 'data';
                import "data" from 'intervals';
                module 'calls' { constraints: 'proper'(data 'celsius'); 'proper'(data 'point'); }`
        });

        // when
        const diagnostics = await workspace.validate('calls.ddl');

        // then
        expect(diagnostics.map(describeDiagnostic)).toEqual([
            "error: The parameter 'feature' of 'proper' needs data with more than one value, but 'point' has only the "
            + 'value 1.0 between its boundaries.'
        ]);
    });

    test('contradicting boundaries are reported with their message', async () => {
        // when
        const diagnostics = await intervalDiagnostics(annotation, ['empty']);

        // then
        expect(diagnostics).toEqual([
            "error: 'component' needs data with more than one value, but The boundaries of data 'empty' are "
            + 'contradicting: lower Bound[value=1.0, inclusive=false], upper Bound[value=1.0, inclusive=true].'
        ]);
    });

    test("'applies-to' leaves out data of another representation", async () => {
        // given
        const integers = annotation.replace('}', "'applies-to' := ['representation.integer']; }");

        // when
        const diagnostics = await intervalDiagnostics(integers, ['point', 'one-literal', 'three']);

        // then
        expect(diagnostics).toEqual([
            "error: 'component' needs data with more than one value, but 'three' has only the value 3 between its "
            + 'boundaries.'
        ]);
    });

    test('the severity of the annotation counts', async () => {
        // given
        const warning = annotation.replace('{', "{ severity := 'Severity.warning';");

        // when
        const diagnostics = await intervalDiagnostics(warning, ['point']);

        // then
        expect(diagnostics).toEqual([
            "warning: 'component' needs data with more than one value, but 'point' has only the value 1.0 between its "
            + 'boundaries.'
        ]);
    });
});

describe("given a requirement with 'applies-to'", () => {
    const numbers = "'applies-to' := ['representation.real', 'representation.integer'];";

    /**
     * @returns The diagnostics of a component with the data as its features and with the annotation.
     */
    function featureDiagnostics(annotation: string, data: string[]): Promise<string[]> {
        const features = data.map(name => `data '${name}'`).join(', ');

        return stepDiagnostics(annotation, `'component' { 'features' := [${features}]; }`);
    }

    /** The annotations with their settings apart from `features` and `'applies-to'`. */
    const annotations = [
        ['RequiresScale', "minimum := 'measurement-scale.cardinal';"],
        ['RequiresRepresentation', "representations := ['representation.integer'];"],
        ['RequiresBoundaries', 'lower := true; upper := true;']
    ];

    test.each(annotations)('@%s accepts data of another representation', async (type, settings) => {
        // given
        const annotation = `@${type} { ${settings} features := path "features"; ${numbers} }`;

        // when
        const diagnostics = await featureDiagnostics(annotation, ['whole', 'word', 'structure', 'size', 'flag']);

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        ...annotations.map(([type, settings]) => [type, settings, numbers]),
        ...annotations.map(([type, settings]) => [type, settings, ''])
    ])("@%s { %s %s } rejects the data that it is for", async (type, settings, appliesTo) => {
        // given
        const annotation = `@${type} { ${settings} features := path "features"; ${appliesTo} }`;

        // when
        const diagnostics = await featureDiagnostics(annotation, ['whole', 'plain']);

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toContain("but 'plain' ");
    });

    test('data of an enum is selected by its representation', async () => {
        // given
        const annotation = "@RequiresScale { minimum := 'measurement-scale.cardinal'; features := path \"features\"; "
                           + "'applies-to' := ['representation.enum']; }";

        // when
        const diagnostics = await featureDiagnostics(annotation, ['plain', 'size']);

        // then
        expect(diagnostics).toEqual([
            "error: 'component' needs data of at least cardinal scale, but 'size' is ordinal."
        ]);
    });

    test('a parameter respects it', async () => {
        // given
        workspace.write({
            'functions.dl': `
                import "definitions" from 'de.evoal.core.constraints';
                module 'functions' {
                    def void 'all'(@RequiresScale {
                        minimum := 'measurement-scale.ordinal'; features := path "."; ${numbers}
                    } array data 'features');
                }`,
            'calls.ddl': `
                import "definitions" from 'functions';
                import "data" from 'data';
                module 'calls' { constraints: 'all'([data 'level', data 'word']); 'all'([data 'plain']); }`
        });

        // when
        const diagnostics = await workspace.validate('calls.ddl');

        // then
        expect(diagnostics.map(describeDiagnostic)).toEqual([
            "error: The parameter 'features' of 'all' needs data of at least ordinal scale, but 'plain' is nominal."
        ]);
    });

    test.each([
        ...annotations,
        ['RequiresOneEntryPerData', 'entries := path "m"; \'data\' := path "var";'],
        ['RequiresProperInterval', '']
    ])('an empty list of @%s is the only error, where it is written', async (type, settings) => {
        // given
        const annotation = `@${type} { ${settings} features := path "n"; 'applies-to' := []; }`;

        // when
        const diagnostics = await diagnosticsOf(`${annotation} type 'T' { 'n' : integer := 3; 'm' : optional integer; }
                                                 const instance 'T' 'i' := 'T' {};`);

        // then
        expect(diagnostics).toEqual(["error: 'applies-to' has 0 elements, but needs at least 1."]);
    });
});

/** The types of the tests of lists with an entry for each data. */
const LISTS = `
    abstract type 'steps' {}
    type 'fixed' extends 'steps' { 'sizes' : array instance 'entry'; }
    type 'random' extends 'steps' {}
    type 'entry' { 'var' : data; 'val' : optional literal; }
    type 'other' { 'var' : data; }
    def array instance 'entry' 'made'();
    def instance 'entry' 'made-entry'();`;

/**
 * @returns The diagnostics of a generator step with the instance, each with the text that it is at. The type of the
 *   instance has the annotations. Its default for `'steps'` is a list without entries.
 *
 * @param constants Constants of the module that the instance can use.
 */
async function listDiagnostics(annotations: string, instance: string, constants = ''): Promise<string[]> {
    const text = `
        import "definitions" from 'lists';
        import "definitions" from 'types';
        import "data" from 'data';
        module 'test' {
            ${constants}
            pipeline 'p' [ step { component ${instance} } ]
            begin
            end
        }`;
    workspace.write({
        'lists.dl': `
            import "definitions" from 'de.evoal.core.constraints';
            module 'lists' {
                ${LISTS}
                ${annotations}
                type 'component' {
                    'features' : optional array data;
                    'entries' : optional array instance 'entry';
                    'steps' : instance 'steps' := 'fixed' { 'sizes' := []; };
                }
            }`,
        'test.generator': text
    });
    const diagnostics = await workspace.validate('test.generator');

    return diagnostics.map(diagnostic => `${describeDiagnostic(diagnostic)} at ${textAt(diagnostic, text)}`);
}

/**
 * @returns The part of the text that the diagnostic is at. It is in one line.
 */
function textAt({ range }: Diagnostic, text: string): string {
    const line = text.split('\n')[range.start.line];

    return line.substring(range.start.character, range.end.character);
}

/**
 * @returns An array of entries for the data, e.g. `['entry' { 'var' := data 'plain'; }]`.
 */
function entriesFor(...data: string[]): string {
    const entries = data.map(name => `'entry' { 'var' := data '${name}'; }`);

    return `[${entries.join(', ')}]`;
}

describe('given @RequiresOneEntryPerData', () => {
    const paths = 'features := path "features"; entries := path "entries"; \'data\' := path "var";';
    const annotation = `@RequiresOneEntryPerData { ${paths} }`;
    const forNumbers = `@RequiresOneEntryPerData {
        ${paths} 'applies-to' := ['representation.real', 'representation.integer'];
    }`;
    const ofSteps = '@RequiresOneEntryPerData { features := path "features"; entries := path "steps/sizes"; '
                    + '\'data\' := path "var"; when := path "steps[fixed]"; }';

    test.each([
        [annotation, `'features' := [data 'plain', data 'word']; 'entries' := ${entriesFor('word', 'plain')};`],
        [annotation, `'features' := [data 'structure']; 'entries' := ${entriesFor('structure')};`],
        [forNumbers,
         `'features' := [data 'plain', data 'word', data 'structure']; 'entries' := ${entriesFor('plain')};`],
        [forNumbers, "'features' := [data 'word'];"],
        // the features are not known
        [annotation, `'entries' := ${entriesFor('plain')};`],
        [ofSteps, `'features' := [data 'plain']; 'steps' := 'fixed' { 'sizes' := ${entriesFor('plain')}; };`],
        // the annotation is only checked for fixed steps
        [ofSteps, "'features' := [data 'plain']; 'steps' := 'random' {};"]
    ])('%s accepts { %s }', async (requirement, attributes) => {
        // when
        const diagnostics = await listDiagnostics(requirement, `'component' { ${attributes} }`);

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        [annotation, `'features' := [data 'plain', data 'word']; 'entries' := ${entriesFor('word')};`,
         "needs an entry in 'entries' for 'plain'", "'component'"],
        [annotation, "'features' := [data 'plain', data 'word', data 'level'];",
         "needs an entry in 'entries' for 'plain', 'word' and 'level'", "'component'"],
        [annotation, `'features' := [data 'plain']; 'entries' := ${entriesFor('plain', 'plain')};`,
         "has more than one entry in 'entries' for 'plain'", "'entry' { 'var' := data 'plain'; }"],
        [annotation, `'features' := [data 'plain']; 'entries' := ${entriesFor('plain', 'word')};`,
         "has an entry in 'entries' for 'word', but path \"features\" does not select it",
         "'entry' { 'var' := data 'word'; }"],
        [annotation, `'features' := [data 'plain', data 'level']; 'entries' := ${entriesFor('word')};`,
         "has an entry in 'entries' for 'word', but path \"features\" does not select it",
         "'entry' { 'var' := data 'word'; }"],
        [forNumbers, `'features' := [data 'plain', data 'word']; 'entries' := ${entriesFor('plain', 'word')};`,
         "has an entry in 'entries' for 'word', but only real and integer data needs one",
         "'entry' { 'var' := data 'word'; }"],
        [forNumbers.replace("'representation.integer'", "'representation.integer', 'representation.boolean'"),
         `'features' := [data 'plain', data 'word']; 'entries' := ${entriesFor('plain', 'word')};`,
         "has an entry in 'entries' for 'word', but only real, integer and boolean data needs one",
         "'entry' { 'var' := data 'word'; }"],
        [forNumbers, "'features' := [data 'word', data 'plain', data 'size', data 'level'];",
         "needs an entry in 'entries' for 'plain' and 'level'", "'component'"],
        // the list of the default is empty
        [ofSteps, "'features' := [data 'plain'];", "needs an entry in 'sizes' of 'steps' for 'plain'", "'component'"],
        [annotation.replace('"entries"', '"steps[fixed]/sizes | entries"'), "'features' := [data 'plain'];",
         "needs an entry in path \"steps[fixed]/sizes | entries\" for 'plain'", "'component'"]
    ])('%s rejects { %s }', async (requirement, attributes, message, place) => {
        // when
        const diagnostics = await listDiagnostics(requirement, `'component' { ${attributes} }`);

        // then
        expect(diagnostics).toEqual([`error: 'component' ${message}. at ${place}`]);
    });

    test.each([
        [[], "needs an entry in 'entries' for 'plain' and 'level'"],
        [['plain'], "needs an entry in 'entries' for 'level'"]
    ])('a constant list with entries for %j is rejected at the instance with the type', async (data, message) => {
        // given
        const constants = `const array instance 'entry' 'listed' := ${entriesFor(...data)};`;
        const instance = "'component' { 'features' := [data 'plain', data 'level']; 'entries' := 'listed'; }";

        // when
        const diagnostics = await listDiagnostics(annotation, instance, constants);

        // then
        expect(diagnostics).toEqual([`error: 'component' ${message}. at 'component'`]);
    });

    test.each([
        [['plain', 'plain', 'level'], "has more than one entry in 'entries' for 'plain'"],
        [['plain', 'word'], "has an entry in 'entries' for 'word', but path \"features\" does not select it"]
    ])('a wrong entry of a constant list with entries for %j is rejected at the constant', async (data, message) => {
        // given
        const constants = `const array instance 'entry' 'listed' := ${entriesFor(...data)};`;
        const instance = "'component' { 'features' := [data 'plain', data 'level']; 'entries' := 'listed'; }";

        // when
        const diagnostics = await listDiagnostics(annotation, instance, constants);

        // then
        expect(diagnostics).toEqual([`error: In the constant 'listed': 'component' ${message}. at 'listed'`]);
    });

    test('a constant list with one entry for each data has no error', async () => {
        // given
        const constants = `const array instance 'entry' 'listed' := ${entriesFor('level', 'plain')};`;
        const instance = "'component' { 'features' := [data 'plain', data 'level']; 'entries' := 'listed'; }";

        // when
        const diagnostics = await listDiagnostics(annotation, instance, constants);

        // then
        expect(diagnostics).toEqual([]);
    });

    test('a constant entry that a constant list has twice is repeated', async () => {
        // given
        const constants = `const instance 'entry' 'one' := 'entry' { 'var' := data 'plain'; };
                           const array instance 'entry' 'listed' := ['one', 'one'];`;
        const instance = "'component' { 'features' := [data 'plain']; 'entries' := 'listed'; }";

        // when
        const diagnostics = await listDiagnostics(annotation, instance, constants);

        // then
        expect(diagnostics).toEqual([
            "error: In the constant 'listed': 'component' has more than one entry in 'entries' for 'plain'. at 'listed'"
        ]);
    });

    test.each([
        [['plain', 'level'], []],
        [['plain'], ["error: 'component' needs an entry in 'entries' for 'level'. at 'component'"]]
    ])('the data of a constant list needs entries, with entries for %j', async (data, expected) => {
        // given
        const constants = "const array data 'known' := [data 'plain', data 'level'];";
        const instance = `'component' { 'features' := 'known'; 'entries' := ${entriesFor(...data)}; }`;

        // when
        const diagnostics = await listDiagnostics(annotation, instance, constants);

        // then
        expect(diagnostics).toEqual(expected);
    });

    test('the severity of the annotation counts', async () => {
        // given
        const warning = annotation.replace('{', "{ severity := 'Severity.warning';");

        // when
        const diagnostics = await listDiagnostics(warning, "'component' { 'features' := [data 'plain']; }");

        // then
        expect(diagnostics).toEqual(["warning: 'component' needs an entry in 'entries' for 'plain'. at 'component'"]);
    });

    test.each([
        ["'features' := [data 'plain', data 'word']; 'entries' := ['entry' { 'var' := data 'missing'; }];",
         'Could not resolve'],
        ["'features' := [data 'plain', data 'missing']; 'entries' := ['entry' { 'var' := data 'word'; }];",
         'Could not resolve'],
        ["'features' := [data 'plain']; 'entries' := ['missing' { }];", 'Could not resolve'],
        ["'features' := [data 'plain']; 'entrys' := [];", 'Could not resolve'],
        ["'features' := [data 'plain']; 'entries' := ['entry' { 'var' := 3; }];", "'var' expects data"],
        ["'features' := [data 'plain']; 'entries' := ['entry' { }];", "'var'"],
        ["'features' := [data 'plain']; 'entries' := [3];", "'entries' expects an instance of 'entry'"],
        ["'features' := [data 'plain', 3];", "'features' expects data"]
    ])('another mistake in { %s } gives no second error', async (attributes, message) => {
        // when
        const diagnostics = await listDiagnostics(annotation, `'component' { ${attributes} }`);

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toContain(message);
    });

    test.each(["'made'()", `['made-entry'(), ${entriesFor('plain').slice(1)}`])(
        'the list %s, which is only known during the run, has no error', async entries => {
            // when
            const diagnostics = await listDiagnostics(
                annotation, `'component' { 'features' := [data 'plain', data 'word']; 'entries' := ${entries}; }`);

            // then
            expect(diagnostics).toEqual([]);
        });

    test.each([
        ['entries', 'a['],
        ['data', 'a['],
        ['when', 'a[']
    ])('a syntax error in %s is an error where it is written', async (attribute, path) => {
        // given
        const others = ['features', 'entries', 'data'].filter(name => name !== attribute)
                                                      .map(name => `'${name}' := path "a";`);
        const text = `@RequiresOneEntryPerData { ${others.join(' ')} '${attribute}' := path "${path}"; } type 'T' {}
                      const instance 'T' 'i' := 'T' {};`;

        // when
        const diagnostics = await diagnosticsOf(text);

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toContain('error: The annotation @RequiresOneEntryPerData is invalid: '
                                         + 'Invalid path "a["');
    });
});

describe('given @FitsRepresentation', () => {
    const annotation = '@FitsRepresentation { entries := path "entries"; \'data\' := path "var"; '
                       + 'value := path "val"; }';

    /**
     * @returns An entry for the data with the value.
     */
    function entry(data: string, value: string): string {
        return `'entry' { 'var' := data '${data}'; 'val' := ${value}; }`;
    }

    beforeEach(() => {
        workspace.write({ 'types.dl': `
            module 'types' {
                type 'plain' {}
                ordinal enum 'other-size' ('small', 'huge');
            }` });
    });

    test.each([
        ['level', '3'], ['level', '-2147483647 - 1'], ['level', '1.0'], ['level', '4 / 2'], ['level', '5k'],
        ['plain', '1.5'], ['plain', '3'], ['celsius', '3.0E9'],
        ['flag', 'true'], ['flag', 'false'], ['word', '"red"'], ['size', "'size.small'"],
        // structured data accepts every value
        ['structure', '3']
    ])("the data '%s' accepts %s", async (data, value) => {
        // when
        const diagnostics = await listDiagnostics(annotation, `'component' { 'entries' := [${entry(data, value)}]; }`);

        // then
        expect(diagnostics).toEqual([]);
    });

    const integer = 'integer data needs a whole number in the range of a Java int';
    const size = "data of the enum 'size' needs one of its literals";

    test.each([
        ['level', '1.5', '1.5', integer],
        ['level', '5 / 2', '2.5', integer],
        ['level', '3.0E9', '3.0E9', integer],
        ['whole', '5G', '5.0E9', integer],
        ['level', 'true', 'true', integer],
        ['level', '"3"', '"3"', integer],
        ['plain', '"a"', '"a"', 'real data needs a number'],
        ['plain', 'false', 'false', 'real data needs a number'],
        ['plain', "'size.small'", "'size.small'", 'real data needs a number'],
        ['flag', '1', '1', 'boolean data needs true or false'],
        ['flag', '"true"', '"true"', 'boolean data needs true or false'],
        ['word', '3', '3', 'string data needs a string'],
        ['word', "'size.small'", "'size.small'", 'string data needs a string'],
        ['size', '0', '0', size],
        ['size', '"small"', '"small"', size],
        ['size', "'other-size.small'", "'other-size.small'", size]
    ])("the data '%s' rejects %s", async (data, value, text, expectation) => {
        // given
        const wrong = entry(data, value);

        // when
        const diagnostics = await listDiagnostics(
            annotation, `'component' { 'entries' := [${entry('plain', '1')}, ${wrong}, ${entry('flag', '2')}]; }`);

        // then
        expect(diagnostics).toEqual([
            `error: 'component' has the value ${text} in 'entries' for '${data}', but ${expectation}. at ${wrong}`
        ]);
    });

    test('a constant list with a wrong value is rejected at the constant', async () => {
        // given
        const entries = [entry('plain', '1'), entry('level', '0.5')].join(', ');
        const constants = `const array instance 'entry' 'listed' := [${entries}];`;

        // when
        const diagnostics = await listDiagnostics(annotation, "'component' { 'entries' := 'listed'; }", constants);

        // then
        expect(diagnostics).toEqual([
            `error: In the constant 'listed': 'component' has the value 0.5 in 'entries' for 'level', but ${integer}. `
            + "at 'listed'"
        ]);
    });

    test('a wrong value in the default of a type is rejected at the instance with the type', async () => {
        // given
        const type = `type 'half' extends 'entry' { 'val' : literal := 0.5; } ${annotation}`;
        const wrong = "'half' { 'var' := data 'level'; }";

        // when
        const diagnostics = await listDiagnostics(type, `'component' { 'entries' := [${wrong}]; }`);

        // then
        expect(diagnostics).toEqual([
            `error: 'component' has the value 0.5 in 'entries' for 'level', but ${integer}. at ${wrong}`
        ]);
    });

    test("with 'applies-to', only the values of data with one of the representations are checked", async () => {
        // given
        const forNumbers = annotation.replace(/}$/, "'applies-to' := ['representation.integer']; }");
        const wrong = entry('level', '0.5');
        const entries = [entry('word', '1'), entry('size', '1'), entry('structure', '1'), wrong];

        // when
        const diagnostics = await listDiagnostics(forNumbers, `'component' { 'entries' := [${entries.join(', ')}]; }`);

        // then
        expect(diagnostics).toEqual([
            `error: 'component' has the value 0.5 in 'entries' for 'level', but ${integer}. at ${wrong}`
        ]);
    });

    test("an empty 'applies-to' is the only error, where it is written", async () => {
        // given
        const text = `@FitsRepresentation { 'data' := path "n"; value := path "n"; 'applies-to' := []; }
                      type 'T' { 'n' : integer := 3; } const instance 'T' 'i' := 'T' {};`;

        // when
        const diagnostics = await diagnosticsOf(text);

        // then
        expect(diagnostics).toEqual(["error: 'applies-to' has 0 elements, but needs at least 1."]);
    });

    test('without entries, the annotated instance has the value and its data', async () => {
        // given
        workspace.write({
            'step.dl': `
                import "definitions" from 'de.evoal.core.constraints';
                module 'step' {
                    @FitsRepresentation { 'data' := path "var"; value := path "size"; }
                    type 'size-step' { 'var' : data; 'size' : real; }
                }`,
            'test.generator': `
                import "definitions" from 'step';
                import "data" from 'data';
                module 'test' {
                    pipeline 'p' [
                        step { component 'size-step' { 'var' := data 'level'; 'size' := 2; } }
                        step { component 'size-step' { 'var' := data 'level'; 'size' := 0.5; } }
                    ]
                    begin
                    end
                }`
        });

        // when
        const diagnostics = await workspace.validate('test.generator');

        // then
        expect(diagnostics.map(describeDiagnostic)).toEqual([
            `error: 'size-step' has the value 0.5 for 'level', but ${integer}.`
        ]);
        const { start, end } = diagnostics[0].range;
        expect(end.character - start.character).toBe("'size-step'".length);
    });

    test.each([
        ["'entry' { 'var' := data 'missing'; 'val' := 1; }", 'Could not resolve'],
        ["'entry' { 'var' := data 'level'; 'val' := 'size.huge'; }", 'Could not resolve'],
        ["'entry' { 'var' := data 'level'; 'vale' := 1.5; }", 'Could not resolve'],
        ["'entry' { 'var' := 3; 'val' := 1.5; }", "'var' expects data"],
        ["'entry' { 'var' := data 'level'; 'val' := [1.5]; }", "'val' expects a literal"],
        ["'entry' { 'var' := data 'level'; 'val' := data 'plain'; }", "'val' expects a literal"],
        ["'entry' { 'val' := 1.5; }", "'var'"],
        ["'entry' { 'var' := data 'level'; 'val' := 3000000000; }", '3000000000'],
        ["'other' { 'var' := data 'level'; }", "'entries' expects an instance of 'entry'"],
        ['3', "'entries' expects an instance of 'entry'"]
    ])('another mistake in %s gives no second error', async (wrong, message) => {
        // when
        const diagnostics = await listDiagnostics(annotation, `'component' { 'entries' := [${wrong}]; }`);

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toContain(message);
    });

    test('a value that is not set has no error', async () => {
        // when
        const diagnostics = await listDiagnostics(
            annotation, `'component' { 'entries' := ${entriesFor('level')}; }`);

        // then
        expect(diagnostics).toEqual([]);
    });

    test('a violation in another file is reported at the type of the instance', async () => {
        // given
        const problem = `
            import "definitions" from 'de.evoal.optimisation.core';
            import "definitions" from 'functions';
            import "data" from 'data';
            module 'problem' {
                specify problem 'p' {
                    search for data 'level'
                    map with 'listed' { 'entries' := ['entry' { 'var' := data 'level'; 'val' := 0.5; }]; }
                    and minimise data 'plain'
                }
            }`;
        workspace.write({
            ...OPERATORS_AND_KERNELS,
            'functions.dl': `
                import "definitions" from 'de.evoal.core.constraints';
                import "definitions" from 'de.evoal.core.base';
                import "definitions" from 'de.evoal.optimisation.core';
                module 'functions' {
                    type 'entry' { 'var' : data; 'val' : literal; }
                    type 'listed' extends 'optimisation-function' { 'entries' : array instance 'entry'; }
                    ${annotation.replace('"entries"', '"/algorithm/problem/optimisationFunction/entries"')}
                    type 'search' extends configuration {}
                }`,
            'problem.ol': problem,
            'test.ol': "import \"definitions\" from 'functions';\nimport \"optimisation\" from 'problem';\n"
                       + "module 'test' { configure 'search' for 'p' {} }"
        });

        // when
        const diagnostics = await workspace.validate('test.ol');

        // then
        expect(diagnostics.map(describeDiagnostic)).toEqual([
            "error: 'search' has the value 0.5 in path \"/algorithm/problem/optimisationFunction/entries\" for "
            + `'level', but ${integer}.`
        ]);
        expect(diagnostics[0].range).toMatchObject({
            start: { line: 2, character: 26 }, end: { line: 2, character: 34 }
        });
    });
});

describe('given an annotation whose paths start at an instance', () => {
    const annotations = [
        ['RequiresOneEntryPerData', 'features := path "."; entries := path "."; \'data\' := path ".";'],
        ['FitsRepresentation', '\'data\' := path "."; value := path ".";']
    ];

    /**
     * @returns The error of the annotation in a place that is no type.
     */
    function invalid(type: string): string {
        return `error: The annotation @${type} is invalid: It has to be on a type, since its paths start at an `
               + 'instance of the type.';
    }

    test.each(annotations)('@%s is invalid on a parameter, and only there', async (type, settings) => {
        // given
        workspace.write({
            'functions.dl': `
                import "definitions" from 'de.evoal.core.constraints';
                module 'functions' { def void 'one'(@${type} { ${settings} } data 'feature'); }`,
            'calls.ddl': `
                import "definitions" from 'functions';
                import "data" from 'data';
                module 'calls' { constraints: 'one'(data 'level'); }`
        });

        // when
        const definitions = await workspace.validate('functions.dl');
        const calls = await workspace.validate('calls.ddl');

        // then
        expect(definitions.map(describeDiagnostic)).toEqual([invalid(type)]);
        expect(calls).toEqual([]);
    });

    test.each(annotations)('@%s is invalid on an attribute', async (type, settings) => {
        // when
        const diagnostics = await diagnosticsOf(`type 'T' { @${type} { ${settings} } 'n' : integer; }`);

        // then
        expect(diagnostics).toEqual([invalid(type)]);
    });
});

describe('given the lists of an optimisation with values of data', () => {
    /** The attributes of a local search apart from its neighbourhood and its start. */
    const LOCAL_SEARCH = `
        'accepting-strategy' := 'hill-climber' {};
        'comparator' := 'numeric-comparator' {};
        'optimisation-function' := 'problem-function' {};
        'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 1; } ];`;

    /** Entries that fit the data of the search. */
    const VALID = {
        values: ["data 'n'; val := 3;", "data 'x'; val := 1;", "data 'b'; val := true;",
                 "data 'c'; val := 'colour.red';", "data 's'; val := \"a\";"],
        steps: ["data 'n'; val := 1;", "data 'x'; val := 0.5;", "data 'b'; val := 0;", "data 'c'; val := 0;",
                "data 's'; val := 0;"],
        target: ["data 'n'; val := 1.0;", "data 'x'; val := 1;", "data 'b'; val := false;",
                 "data 'c'; val := 'colour.red';", "data 's'; val := \"a\";"]
    };

    /**
     * @returns The errors of a local search with the lists, each with the text that it is at.
     */
    async function searchErrors(lists: Partial<typeof VALID>): Promise<string[]> {
        const { values, steps, target } = { ...VALID, ...lists };
        const list = (entries: string[]) => `[${entries.map(entry => `variable { var := ${entry} }`).join(', ')}]`;
        const text = `
            import "definitions" from 'de.evoal.optimisation.core';
            import "definitions" from 'de.evoal.optimisation.local_search.optimisation';
            import "data" from 'search';
            module 'test' {
                specify problem 'p' {
                    search for data 'n', data 'x', data 'b', data 'c', data 's'
                    map with 'search-space-distance' {
                        'target' := ${list(target)};
                        mapping := [ mapping { input := data 'x'; output := data 'y'; } ];
                    }
                    and minimise data 'y'
                }
                configure 'local-search' for 'p' {
                    'neighbour-choosing-strategy' := 'moore-neighbourhood' { 'step-size' := ${list(steps)}; };
                    'initialisation' := 'specify-candidates' {
                        'candidate-list' := [ candidate { 'values' := ${list(values)}; } ];
                    };
                    ${LOCAL_SEARCH}
                }
            }`;
        workspace.write({
            ...OPERATORS_AND_KERNELS,
            'de/evoal/optimisation/local_search/optimisation.dl':
                coreDefinitions('plugins/de.evoal.optimisation.local_search',
                                'de/evoal/optimisation/local_search/optimisation.dl'),
            'search.ddl': `
                import "definitions" from 'de.evoal.core.constraints';
                module 'search' {
                    types: nominal enum 'colour' (red, green);
                    data:
                        quotient integer data 'n';
                        quotient real data 'x';
                        boolean data 'b';
                        data 'c' of enum 'colour';
                        string data 's';
                        quotient integer data 'y';
                }`,
            'test.ol': text
        });
        const diagnostics = await workspace.validate('test.ol');

        return diagnostics.map(diagnostic => `${describeDiagnostic(diagnostic)} at ${textAt(diagnostic, text)}`);
    }

    /**
     * @returns The entries with another one in the place of the data.
     */
    function replaced(entries: string[], entry: string): string[] {
        const data = entry.substring(0, entry.indexOf(';'));

        return entries.map(current => current.startsWith(`${data};`) ? entry : current);
    }

    test('values that fit their data have no error', async () => {
        // when
        const errors = await searchErrors({});

        // then
        expect(errors).toEqual([]);
    });

    const integer = 'integer data needs a whole number in the range of a Java int';

    test.each([
        ["data 'n'; val := 0.5;", '0.5', integer],
        ["data 'x'; val := \"1\";", '"1"', 'real data needs a number'],
        ["data 'b'; val := 1;", '1', 'boolean data needs true or false'],
        ["data 'c'; val := \"red\";", '"red"', "data of the enum 'colour' needs one of its literals"],
        ["data 's'; val := 1;", '1', 'string data needs a string']
    ])("a target and a candidate reject %s", async (wrong, value, expectation) => {
        // given
        const name = wrong.substring(5, 8);
        const message = `for ${name}, but ${expectation}. at variable { var := ${wrong} }`;

        // when
        const errorsOfTarget = await searchErrors({ target: replaced(VALID.target, wrong) });
        const errorsOfCandidate = await searchErrors({ values: replaced(VALID.values, wrong) });

        // then
        expect(errorsOfTarget).toEqual([
            `error: 'search-space-distance' has the value ${value} in 'target' ${message}`
        ]);
        expect(errorsOfCandidate).toEqual([`error: 'candidate' has the value ${value} in 'values' ${message}`]);
    });

    test('a value of a candidate for data outside the search space has to fit as well', async () => {
        // when
        const errors = await searchErrors({ values: [...VALID.values, "data 'y'; val := 0.5;"] });

        // then
        expect(errors).toEqual([
            `error: 'candidate' has the value 0.5 in 'values' for 'y', but ${integer}. at `
            + "variable { var := data 'y'; val := 0.5; }"
        ]);
    });

    test.each([
        ["data 'n'; val := 0.5;", `'moore-neighbourhood' has the value 0.5 in 'step-size' for 'n', but ${integer}`],
        ["data 'x'; val := true;",
         "'moore-neighbourhood' has the value true in 'step-size' for 'x', but real data needs a number"]
    ])('a step size rejects %s', async (wrong, message) => {
        // when
        const errors = await searchErrors({ steps: replaced(VALID.steps, wrong) });

        // then
        expect(errors).toEqual([`error: ${message}. at variable { var := ${wrong} }`]);
    });

    test.each([
        [VALID.steps.slice(2), "needs an entry in 'step-size' for 'n' and 'x'", "'moore-neighbourhood'"],
        [[...VALID.steps, "data 'x'; val := 0.1;"], "has more than one entry in 'step-size' for 'x'",
         "variable { var := data 'x'; val := 0.1; }"],
        [[...VALID.steps, "data 'y'; val := 1;"],
         "has an entry in 'step-size' for 'y', but path \"/algorithm/problem/searchSpace\" does not select it",
         "variable { var := data 'y'; val := 1; }"]
    ])('the step sizes %j are rejected', async (steps, message, place) => {
        // when
        const errors = await searchErrors({ steps });

        // then
        expect(errors).toEqual([`error: 'moore-neighbourhood' ${message}. at ${place}`]);
    });
});

describe("given a 'one-exchange-neighbourhood'", () => {
    /** The name of the neighbourhood, where the mistakes of the whole search space are reported. */
    const NEIGHBOURHOOD = "'one-exchange-neighbourhood'";

    /**
     * @returns The errors of a local search over the data with the attributes of the neighbourhood, each with the text
     *   that it is at.
     */
    async function neighbourhoodErrors(data: string[], attributes: string): Promise<string[]> {
        const searchSpace = data.map(name => `data '${name}'`).join(', ');
        const text = `
            import "definitions" from 'de.evoal.optimisation.core';
            import "definitions" from 'de.evoal.optimisation.local_search.optimisation';
            import "data" from 'search';
            module 'test' {
                specify problem 'p' {
                    search for ${searchSpace}
                    map with 'unknown-function' {}
                    and minimise data 'y'
                }
                configure 'local-search' for 'p' {
                    'neighbour-choosing-strategy' := ${NEIGHBOURHOOD} { ${attributes} };
                    'accepting-strategy' := 'hill-climber' {};
                    'initialisation' := 'random-population' {};
                    'comparator' := 'numeric-comparator' {};
                    'optimisation-function' := 'problem-function' {};
                    'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 1; } ];
                }
            }`;
        workspace.write({
            ...OPERATORS_AND_KERNELS,
            'de/evoal/optimisation/local_search/optimisation.dl':
                coreDefinitions('plugins/de.evoal.optimisation.local_search',
                                'de/evoal/optimisation/local_search/optimisation.dl'),
            'types.dl': "module 'types' { type 'plain' {} }",
            'search.ddl': `
                import "definitions" from 'de.evoal.core.constraints';
                import "definitions" from 'types';
                module 'search' {
                    types:
                        nominal enum 'colour' (red, green, blue);
                        ordinal enum 'size' (small, medium, large);
                        @LowerBoundary { boundary := 0; }
                        @UpperBoundary { boundary := 10; }
                        quotient type 'bounded';
                    data:
                        integer data 'n' of type 'bounded';
                        real data 'x' of type 'bounded';
                        boolean data 'b';
                        data 'c' of enum 'colour';
                        data 's' of enum 'size';
                        string data 'word';
                        data 'structure' of instance 'plain';
                        @LowerBoundary { boundary := 0; }
                        @UpperBoundary { boundary := 10; }
                        integer data 'nominal';
                        @LowerBoundary { boundary := 0; }
                        @UpperBoundary { boundary := 10; }
                        ordinal integer data 'level';
                        @LowerBoundary { boundary := 0; }
                        quotient real data 'half-open';
                        quotient integer data 'y';
                }`,
            'test.ol': text
        });
        const diagnostics = await workspace.validate('test.ol');

        return diagnostics.map(diagnostic => `${describeDiagnostic(diagnostic)} at ${textAt(diagnostic, text)}`);
    }

    /**
     * @param entries The attributes of the steps, e.g. `var := data 'n'; size := 1;`.
     */
    function fixedSteps(...entries: string[]): string {
        const steps = entries.map(entry => `'step' { ${entry} }`).join(', ');

        return `'number-neighbours' := 'fixed-steps' { 'step-size' := [${steps}]; };`;
    }

    /**
     * @param attributes The attributes of the samples.
     */
    function gaussianSamples(attributes = ''): string {
        return `'number-neighbours' := 'gaussian-samples' { ${attributes} };`;
    }

    test.each([
        ['no numbers and no setting', ['b', 'c', 's'], ''],
        ['a step for each number', ['n', 'x', 'b', 'c', 's'],
         fixedSteps("var := data 'n'; size := 1;", "var := data 'x'; size := 0.5;")],
        ['a step for an ordinal number', ['level', 'c'], fixedSteps("var := data 'level'; size := 2.0;")],
        ['samples of numbers', ['n', 'x', 'b', 'c', 's'], gaussianSamples()],
        ['samples without numbers', ['b', 'c'], gaussianSamples("count := 1; 'standard-deviation' := 1.0;")]
    ])('%s have no error', async (_, data, attributes) => {
        // when
        const errors = await neighbourhoodErrors(data, attributes);

        // then
        expect(errors).toEqual([]);
    });

    test.each([
        ['a string', ['b', 'word'], '',
         "needs real or integer or boolean or enum data, but 'word' is string data", NEIGHBOURHOOD],
        ['structured data', ['b', 'structure'], '',
         "needs real or integer or boolean or enum data, but 'structure' is structured data", NEIGHBOURHOOD],
        ['numbers without the setting', ['n', 'x', 'c'], '',
         "needs an entry in 'step-size' of 'number-neighbours' for 'n' and 'x'", NEIGHBOURHOOD],
        ['a missing step', ['n', 'x', 'c'], fixedSteps("var := data 'x'; size := 0.5;"),
         "needs an entry in 'step-size' of 'number-neighbours' for 'n'", NEIGHBOURHOOD],
        ['a repeated step', ['x'], fixedSteps("var := data 'x'; size := 0.5;", "var := data 'x'; size := 1;"),
         "has more than one entry in 'step-size' of 'number-neighbours' for 'x'",
         "'step' { var := data 'x'; size := 1; }"],
        ['a step for data outside the search space', ['b'], fixedSteps("var := data 'n'; size := 1;"),
         "has an entry in 'step-size' of 'number-neighbours' for 'n', but path \"/algorithm/problem/searchSpace\" does "
         + 'not select it', "'step' { var := data 'n'; size := 1; }"],
        ['a step for a nominal enum', ['c'], fixedSteps("var := data 'c'; size := 1;"),
         "has an entry in 'step-size' of 'number-neighbours' for 'c', but only real and integer data needs one",
         "'step' { var := data 'c'; size := 1; }"],
        ['a step for an ordinal enum', ['s'], fixedSteps("var := data 's'; size := 1.5;"),
         "has an entry in 'step-size' of 'number-neighbours' for 's', but only real and integer data needs one",
         "'step' { var := data 's'; size := 1.5; }"]
    ])('%s is rejected', async (_, data, attributes, message, place) => {
        // when
        const errors = await neighbourhoodErrors(data, attributes);

        // then
        expect(errors).toEqual([`error: ${NEIGHBOURHOOD} ${message}. at ${place}`]);
    });

    test.each([
        ['0', "'size' is 0, but must be > 0.0", '0'],
        ['-0.5', "'size' is -0.5, but must be > 0.0", '-0.5']
    ])('the step %s is rejected', async (size, message, place) => {
        // when
        const errors = await neighbourhoodErrors(['x'], fixedSteps(`var := data 'x'; size := ${size};`));

        // then
        expect(errors).toEqual([`error: ${message}. at ${place}`]);
    });

    test('a step of an integer that is no whole number is rejected', async () => {
        // when
        const errors = await neighbourhoodErrors(['n'], fixedSteps("var := data 'n'; size := 0.5;"));

        // then
        expect(errors).toEqual([
            "error: 'step' has the value 0.5 for 'n', but integer data needs a whole number "
            + "in the range of a Java int. at 'step'"
        ]);
    });

    test.each([
        ['a nominal number with steps', 'nominal', fixedSteps("var := data 'nominal'; size := 1;"),
         "'fixed-steps' needs data of at least ordinal scale, but 'nominal' is nominal", "'fixed-steps'"],
        ['a nominal number with samples', 'nominal', gaussianSamples(),
         "'gaussian-samples' needs data of at least cardinal scale, but 'nominal' is nominal", "'gaussian-samples'"],
        ['an ordinal number with samples', 'level', gaussianSamples(),
         "'gaussian-samples' needs data of at least cardinal scale, but 'level' is ordinal", "'gaussian-samples'"],
        ['a number without an upper boundary with samples', 'half-open', gaussianSamples(),
         "'gaussian-samples' needs a lower and an upper boundary for its data, but 'half-open' has no upper boundary",
         "'gaussian-samples'"],
        ['no sample', 'x', gaussianSamples('count := 0;'), "'count' is 0, but must be >= 1", '0'],
        ['the standard deviation 0', 'x', gaussianSamples("'standard-deviation' := 0.0;"),
         "'standard-deviation' is 0.0, but must be > 0.0", '0.0'],
        ['a standard deviation above 1', 'x', gaussianSamples("'standard-deviation' := 1.5;"),
         "'standard-deviation' is 1.5, but must be <= 1.0", '1.5']
    ])('%s is rejected', async (_, data, attributes, message, place) => {
        // when: the enums need neither a cardinal scale nor boundaries
        const errors = await neighbourhoodErrors(['c', 's', 'b', data], attributes);

        // then
        expect(errors).toEqual([`error: ${message}. at ${place}`]);
    });

    test('a nominal number without the setting has only the error of its missing step', async () => {
        // when
        const errors = await neighbourhoodErrors(['nominal'], '');

        // then
        expect(errors).toEqual([
            `error: ${NEIGHBOURHOOD} needs an entry in 'step-size' of 'number-neighbours' for 'nominal'. at `
            + NEIGHBOURHOOD
        ]);
    });
});

describe("given a local search with a 'neighbour-evaluation'", () => {
    /** The accepting strategies, by name. */
    const ACCEPTING = {
        'hill-climber': "'hill-climber' {}",
        'threshold-accepting': `'threshold-accepting' {
            'initial-threshold' := 1.0;
            'decreasing-function' := 'geometric-decrease' { 'decrease-rate' := 0.9; };
        }`,
        'simulated-annealing': `'simulated-annealing' {
            'initial-temperature' := 1.0;
            'decreasing-function' := 'geometric-decrease' { 'decrease-rate' := 0.9; };
            'acceptance-probability' := 'metropolis-criterion' {};
        }`
    };

    /** The warning for a 'block-size' of 1. */
    const BLOCK_SIZE_ONE = "warning: 'block-evaluation' violates a constraint: a 'block-size' of 1 evaluates like "
                           + "'sequential-evaluation', with the cost of a batch.";

    /** The warning for blocks with simulated annealing. */
    const WITH_SIMULATED_ANNEALING = "warning: 'block-evaluation' violates a constraint: 'simulated-annealing' tests "
                                     + 'one neighbour per iteration, so a block holds one and gains nothing.';

    /**
     * @param accepting The name of the accepting strategy.
     * @param evaluation The attribute 'neighbour-evaluation', or nothing.
     * @returns The diagnostics of a local search with the accepting strategy and the neighbour evaluation.
     */
    async function searchDiagnostics(accepting: keyof typeof ACCEPTING, evaluation: string): Promise<string[]> {
        const text = `
            import "definitions" from 'de.evoal.optimisation.core';
            import "definitions" from 'de.evoal.optimisation.local_search.optimisation';
            import "data" from 'search';
            module 'test' {
                specify problem 'p' {
                    search for data 'x'
                    map with 'unknown-function' {}
                    and minimise data 'y'
                }
                configure 'local-search' for 'p' {
                    'neighbour-choosing-strategy' := 'moore-neighbourhood' {
                        'step-size' := [ variable { var := data 'x'; val := 1.0; } ];
                    };
                    'accepting-strategy' := ${ACCEPTING[accepting]};
                    ${evaluation}
                    'initialisation' := 'random-population' {};
                    'comparator' := 'numeric-comparator' {};
                    'optimisation-function' := 'problem-function' {};
                    'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 1; } ];
                }
            }`;
        workspace.write({
            ...OPERATORS_AND_KERNELS,
            'de/evoal/optimisation/local_search/optimisation.dl':
                coreDefinitions('plugins/de.evoal.optimisation.local_search',
                                'de/evoal/optimisation/local_search/optimisation.dl'),
            'search.ddl': `
                import "definitions" from 'de.evoal.core.constraints';
                module 'search' {
                    data:
                        @LowerBoundary { boundary := 0; }
                        @UpperBoundary { boundary := 10; }
                        quotient real data 'x';
                        quotient real data 'y';
                }`,
            'test.ol': text
        });
        const diagnostics = await workspace.validate('test.ol');

        return diagnostics.map(describeDiagnostic);
    }

    /**
     * @returns The attribute 'neighbour-evaluation' with blocks of the size.
     */
    function blocks(size: string): string {
        return `'neighbour-evaluation' := 'block-evaluation' { 'block-size' := ${size}; };`;
    }

    test('a local search without it has no diagnostic', async () => {
        // when
        const diagnostics = await searchDiagnostics('hill-climber', '');

        // then
        expect(diagnostics).toEqual([]);
    });

    test("'sequential-evaluation' has no diagnostic", async () => {
        // when
        const diagnostics = await searchDiagnostics('hill-climber',
                                                    "'neighbour-evaluation' := 'sequential-evaluation' {};");

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each(['hill-climber', 'threshold-accepting'] as const)("blocks of 2 with '%s' have no diagnostic",
        async accepting => {
            // when
            const diagnostics = await searchDiagnostics(accepting, blocks('2'));

            // then
            expect(diagnostics).toEqual([]);
        });

    test("blocks with 'simulated-annealing' give a warning", async () => {
        // when
        const diagnostics = await searchDiagnostics('simulated-annealing', blocks('2'));

        // then
        expect(diagnostics).toEqual([WITH_SIMULATED_ANNEALING]);
    });

    test("a 'block-size' of 1 gives a warning", async () => {
        // when
        const diagnostics = await searchDiagnostics('hill-climber', blocks('1'));

        // then
        expect(diagnostics).toEqual([BLOCK_SIZE_ONE]);
    });

    test("a 'block-size' of 0 is only an error", async () => {
        // when
        const diagnostics = await searchDiagnostics('hill-climber', blocks('0'));

        // then
        expect(diagnostics).toEqual(["error: 'block-size' is 0, but must be >= 1."]);
    });

    test("a missing 'block-size' is an error", async () => {
        // when
        const diagnostics = await searchDiagnostics('hill-climber',
                                                    "'neighbour-evaluation' := 'block-evaluation' {};");

        // then
        expect(diagnostics).toEqual(["error: The attribute 'block-size' of 'block-evaluation' needs a value."]);
    });

    test("'single-evaluation' is no neighbour evaluation", async () => {
        // when
        const diagnostics = await searchDiagnostics('hill-climber',
                                                    "'neighbour-evaluation' := 'single-evaluation' {};");

        // then
        expect(diagnostics).toEqual(["error: 'neighbour-evaluation' expects an instance of 'neighbour-evaluation', but "
                                     + "'single-evaluation' is not a subtype of it."]);
    });
});

describe('given @InvertibleOnOutputs', () => {
    /**
     * @returns The diagnostics of an MLL module with a preparation step of the type. Its features are the feature or a
     *   constant list of the module.
     */
    async function preparationDiagnostics(type: string, feature: string): Promise<string[]> {
        const features = feature.startsWith('constant') ? `'${feature}'` : `[data '${feature}']`;
        workspace.write({
            'de/evoal/surrogate/pipeline.dl': `
                module 'de.evoal.surrogate.pipeline' {
                    type InvertibleOnOutputs {}
                    @InvertibleOnOutputs {}
                    type 'preparation-step' { 'features' : array data; }
                    type 'invertible-preparation-step' extends 'preparation-step' {}
                    type 'model' {}
                }`,
            'test.mll': `
                import "definitions" from 'de.evoal.surrogate.pipeline';
                import "data" from 'data';
                module 'test' {
                    const data 'one' := data 'lower';
                    const array data 'constant-input' := [data 'plain'];
                    const array data 'constant-output' := [data 'plain', 'one'];

                    specify learning-task {
                        input features 'plain'
                        output features 'lower'
                        learning from [ "data.csv" ]
                        serialise to "model.pson"
                    }
                    specify preparation steps [ step { component '${type}' { 'features' := ${features}; } } ]
                    specify model 'model' {}
                }`
        });
        const diagnostics = await workspace.validate('test.mll');

        return diagnostics.map(describeDiagnostic);
    }

    test.each([
        ['preparation-step', 'plain'],
        ['preparation-step', 'constant-input'],
        ['invertible-preparation-step', 'lower'],
        ['invertible-preparation-step', 'constant-output']
    ])(
        "a '%s' of '%s' has no error", async (type, feature) => {
            // when
            const diagnostics = await preparationDiagnostics(type, feature);

            // then
            expect(diagnostics).toEqual([]);
        });

    test.each(['lower', 'constant-output'])('a step of %s that cannot be undone is an error', async feature => {
        // when
        const diagnostics = await preparationDiagnostics('preparation-step', feature);

        // then
        expect(diagnostics).toEqual([
            "error: 'preparation-step' transforms the output feature 'lower' but cannot be undone after the "
            + 'prediction; use an invertible preparation step.'
        ]);
    });
});

/** A Java class and what it says about its checks. */
interface JavaClass {
    readonly name: string;
    readonly text: string;
}

/**
 * @returns The Java classes of the checkers in the sources of the modules and plugins.
 */
function checkerClasses(): JavaClass[] {
    const files = execFileSync('git', ['ls-files', '--', '*/src/main/java/*Checker.java'],
                               { cwd: EVOAL, encoding: 'utf-8' })
        .split('\n')
        .filter(file => file !== '');

    return files.map(file => ({ name: basename(file, '.java'), text: readFileSync(join(EVOAL, file), 'utf-8') }));
}

describe('given the registered annotation types', () => {
    const registered = ANNOTATION_CHECKERS.map(checker => checker.annotation);

    test('every annotation with a checker in Java has one here', () => {
        // given
        const classes = checkerClasses();

        // when
        const names = classes.map(checker => checker.text.match(/@Named\("([^"]+)"\)/)?.[1])
                             .filter(name => name !== undefined);

        // then
        expect(names.toSorted()).toEqual(registered.toSorted());
    });

    test.each([...registered, ...ANNOTATIONS_WITHOUT_CHECK])('%s is a DL type of EvoAl', async annotation => {
        // given
        const separator = annotation.lastIndexOf('.');
        const module = annotation.substring(0, separator);
        const path = `${module.replaceAll('.', '/')}.dl`;
        const [file] = execFileSync('git', ['ls-files', '--', `*/src/main/resources/${path}`],
                                    { cwd: EVOAL, encoding: 'utf-8' }).split('\n');
        const folder = file.substring(0, file.indexOf('/src/main/resources/'));
        workspace.write({ [path]: coreDefinitions(folder, path) });

        // when
        const document = await workspace.build(path);

        // then
        const root = document.parseResult.value;
        const types = isDefinitionModule(root) ? root.types.map(type => type.name) : [];
        expect(types).toContain(annotation.substring(separator + 1));
    });
});
