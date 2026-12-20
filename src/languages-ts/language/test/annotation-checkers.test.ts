import { execFileSync } from 'node:child_process';
import { readFileSync } from 'node:fs';
import { basename, join } from 'node:path';
import { fileURLToPath } from 'node:url';

import { beforeEach, describe, expect, test } from 'vitest';

import { ANNOTATION_CHECKERS, ANNOTATIONS_WITHOUT_CHECK } from '../src/checks/index.js';
import { isDefinitionModule } from '../src/generated/ast.js';
import { CONSTRAINTS, coreDefinitions } from './core-definitions.js';
import { describeDiagnostic, Workspace } from './workspace.js';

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
                    'n' : int := 3;
                    'm' : optional int;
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
        const diagnostics = await diagnosticsOf(`${condition("self.'n' + 1")} type 'T' { 'n' : int; }`);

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
        const diagnostics = await diagnosticsOf(`${condition(text)} type 'T' { 'n' : int; } ${uses}`);

        // then
        expect(diagnostics).toEqual([`error: ${message}`]);
    });

    test('an instance with a wrong type in a value has only the error of the type', async () => {
        // given
        const text = `${condition("self.'n' < 4")} type 'T' { 'n' : int; }
                      const instance 'T' 'i' := 'T' { 'n' := "a"; }; const instance 'T' 'j' := 'T' { 'n' := 4.5; };`;

        // when
        const diagnostics = await diagnosticsOf(text);

        // then
        expect(diagnostics).toEqual([
            'error: \'n\' expects an int, but the value is the string "a".',
            "error: 'n' expects an int, but the value is 4.5."
        ]);
    });

    test.each([
        ["self.'n' = 2", []],
        ["self.'n' = 2.5", ["error: 'T' violates 'self.'n' = 2.5'."]],
        ["self.'r' = 2.5", []]
    ])('the condition %s reads the integer result of 5 / 2 in an int and the real one in a real',
       async (text, expected) => {
           // given
           const types = "type 'T' { 'n' : int; 'r' : real; }";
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

/** The DL files of EvoAl with the operators of the evolutionary algorithm and the kernels of smile, by their paths. */
const OPERATORS_AND_KERNELS = Object.fromEntries([
    ['core/de.evoal.core.main', 'de/evoal/core/base.dl'],
    ['plugins/de.evoal.optimisation.api', 'de/evoal/optimisation/core.dl'],
    ['plugins/de.evoal.optimisation.ea', 'de/evoal/optimisation/ea/optimisation.dl'],
    ['plugins/de.evoal.surrogate.api', 'de/evoal/surrogate/ml.dl'],
    ['plugins/de.evoal.surrogate.smile', 'de/evoal/surrogate/smile/ml.dl']
].map(([folder, path]) => [path, coreDefinitions(folder, path)]));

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

describe("given the @Requires of the kernel 'hellinger' (de.evoal.surrogate.smile.ml)", () => {
    /**
     * @returns The errors of an MLL module with the model.
     */
    async function modelErrors(model: string): Promise<string[]> {
        workspace.write({
            ...OPERATORS_AND_KERNELS,
            'kernels.ddl': "module 'kernels' { data: quotient real data 'x'; quotient real data 'y'; }",
            'test.mll': `
                import "definitions" from 'de.evoal.surrogate.ml';
                import "definitions" from 'de.evoal.surrogate.smile.ml';
                import "data" from 'kernels';
                module 'test' {
                    specify learning-task {
                        input features 'x'
                        output features 'y'
                        learning from [ "training.csv" ]
                        serialise to "model.pson"
                    }
                    specify model ${model}
                }`
        });
        const diagnostics = await workspace.validate('test.mll');

        return diagnostics.map(describeDiagnostic)
                          .filter(diagnostic => diagnostic.startsWith('error'));
    }

    /** The attributes of a 'gaussian-process' apart from its kernel. */
    const PROCESS = "'noise' := 0.01; 'normalize' := true; 'tolerance' := 1e-5; 'iterations' := 0;";

    test.each([
        'hellinger {}',
        "product { 'kernel-1' := hellinger {}; 'kernel-2' := gaussian { 'σ' := 0.2; }; }",
        "sum { 'kernel-1' := gaussian { 'σ' := 0.2; }; 'kernel-2' := hellinger {}; }"
    ])("a 'gaussian-process' allows it: %s", async kernel => {
        // when
        const errors = await modelErrors(`'gaussian-process' { 'kernel' := ${kernel}; ${PROCESS} }`);

        // then
        expect(errors).toEqual([]);
    });

    test.each([
        'hellinger {}',
        "sum { 'kernel-1' := gaussian { 'σ' := 0.2; }; 'kernel-2' := hellinger {}; }"
    ])("an 'epsilon-svr' rejects it: %s", async kernel => {
        // when
        const errors = await modelErrors(`'epsilon-svr' { 'soft-margin' := 1.0; 'tolerance' := 0.001; 'ε' := 0.1; `
                                         + `kernel := ${kernel}; }`);

        // then
        expect(errors).toEqual([
            "error: 'hellinger' requires path \"(..)+[gaussian-process]\" to select something, but it selects nothing."
        ]);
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

describe('given @InvertibleOnOutputs', () => {
    /**
     * @returns The diagnostics of an MLL module with a preparation step of the type.
     */
    async function preparationDiagnostics(type: string, feature: string): Promise<string[]> {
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
                    specify learning-task {
                        input features 'plain'
                        output features 'lower'
                        learning from [ "data.csv" ]
                        serialise to "model.pson"
                    }
                    specify preparation steps [ step { component '${type}' { 'features' := [data '${feature}']; } } ]
                    specify model 'model' {}
                }`
        });
        const diagnostics = await workspace.validate('test.mll');

        return diagnostics.map(describeDiagnostic);
    }

    test.each([['preparation-step', 'plain'], ['invertible-preparation-step', 'lower']])(
        "a '%s' of '%s' has no error", async (type, feature) => {
            // when
            const diagnostics = await preparationDiagnostics(type, feature);

            // then
            expect(diagnostics).toEqual([]);
        });

    test('a step of an output feature that cannot be undone is an error', async () => {
        // when
        const diagnostics = await preparationDiagnostics('preparation-step', 'lower');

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
