import { beforeEach, describe, expect, test } from 'vitest';

import { DEFINITION_CHECKERS, TYPE_CHECKERS } from '../src/checks/index.js';
import { isDefinitionModule } from '../src/generated/ast.js';
import { CONSTRAINTS, coreDefinitions } from './core-definitions.js';
import { describeDiagnostic, Workspace } from './workspace.js';

const BASE = 'de/evoal/core/base.dl';
const OPTIMISATION = 'de/evoal/optimisation/core.dl';
const SURROGATE = 'de/evoal/surrogate/optimisation.dl';
const SURROGATE_PIPELINE = 'de/evoal/surrogate/pipeline.dl';
const GENETIC_PROGRAMMING = 'de/evoal/optimisation/gp/genetic-programming.dl';

/** An algorithm, and a criterion and a function that the checks do not know. */
const PLUGIN = `
    import "definitions" from 'de.evoal.optimisation.core';
    module 'plugin' {
        type 'algorithm' extends 'de.evoal.optimisation.core'.algorithm {}
        type 'criterion' extends 'stopping-criterion' {}
        type 'formula' extends 'fitness-function' {}
    }`;

const SURROGATE_FUNCTION =
    "surrogate { 'model-file' := \"m.pson\"; 'input-space' := [data 'x']; 'output-space' := [data 'y']; }";

let workspace: Workspace;

beforeEach(() => {
    const optimisation = coreDefinitions('plugins/de.evoal.optimisation.api', OPTIMISATION);
    workspace = new Workspace().write(CONSTRAINTS).write({
        [BASE]: coreDefinitions('core/de.evoal.core.main', BASE),
        [OPTIMISATION]: optimisation,
        [SURROGATE]: coreDefinitions('plugins/de.evoal.surrogate.api', SURROGATE),
        'plugin.dl': PLUGIN,
        'data.ddl': "module 'data' { data: real data 'x'; real data 'y'; real data 'z'; }"
    });
});

/** What a configuration of a search consists of, the rest is the same for all. */
interface Search {
    /** The function of the problem. */
    readonly mapping?: string;

    /** The function of the algorithm. */
    readonly evaluated?: string;

    readonly criteria?: string;

    /** Further attributes of the algorithm. */
    readonly attributes?: string;
}

/**
 * @returns The diagnostics of an algorithm whose problem is in another file, and those of the problem.
 */
async function searchDiagnostics({
    mapping = "'formula' {}",
    evaluated = "'problem-function' {}",
    criteria = "'iteration-count' { 'maximum-iterations' := 5; }",
    attributes = ''
}: Search): Promise<string[]> {
    const imports = `
        import "definitions" from 'de.evoal.optimisation.core';
        import "definitions" from 'de.evoal.surrogate.optimisation';
        import "definitions" from 'plugin';
        import "data" from 'data';`;
    workspace.write({
        'problem.ol': `${imports}
            module 'problem' {
                specify problem 'p' {
                    search for data 'x'
                    map with ${mapping}
                    and minimise data 'y', minimise data 'z'
                }
            }`,
        'test.ol': `${imports}
            import "optimisation" from 'problem';
            module 'test' {
                configure 'plugin'.'algorithm' for 'p' {
                    'initialisation' := 'random-population' {};
                    'comparator' := 'hierarchical-comparator' { order := [data 'y', data 'z']; };
                    'optimisation-function' := ${evaluated};
                    'stopping-criteria' := [${criteria}];
                    ${attributes}
                }
            }`
    });
    const diagnostics = [...await workspace.validate('problem.ol'), ...await workspace.validate('test.ol')];

    return diagnostics.map(describeDiagnostic);
}

/**
 * @returns A part of a `'mixed-function'`.
 */
function part(evaluated: string, writes: string, countedAs?: string): string {
    const source = countedAs === undefined ? '' : `'counted-as' := 'evaluation-source'.'${countedAs}';`;

    return `'function-part' { function := ${evaluated}; writes := [${writes}]; ${source} }`;
}

describe("given the parts of a 'mixed-function'", () => {
    const start = "error: The parts of the 'mixed-function' do not fit the optimisation space.";

    /**
     * @returns The function with the parts.
     */
    function mixed(...parts: string[]): string {
        return `'mixed-function' { parts := [${parts.join(', ')}]; }`;
    }

    const formula = "'formula' {}";

    test.each([
        [mixed(part(formula, "data 'y'"), part(formula, "data 'z'"))],
        [mixed(part(formula, "data 'z', data 'y'"))]
    ])('%s writes each output once', async mapping => {
        // when
        const diagnostics = await searchDiagnostics({ mapping });

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        [mixed(part(formula, "data 'y'")), ["No part writes 'z'."]],
        [mixed(part(formula, "data 'y', data 'z'"), part(formula, "data 'z'")),
         ["'z' is written by part 1 and part 2."]],
        [mixed(part(formula, "data 'y', data 'z', data 'x'")),
         ["Part 1 writes 'x', which is no output of the optimisation space."]],
        [mixed(part(formula, "data 'x'")),
         ["Part 1 writes 'x', which is no output of the optimisation space.", "No part writes 'y', 'z'."]]
    ])('%s does not fit the goals', async (mapping, problems) => {
        // when
        const diagnostics = await searchDiagnostics({ mapping });

        // then
        expect(diagnostics.toSorted()).toEqual(problems.map(problem => `${start} ${problem}`).toSorted());
    });

    test('the function of the algorithm has to fit the goals of its problem', async () => {
        // when
        const diagnostics = await searchDiagnostics({ evaluated: mixed(part(formula, "data 'y'")) });

        // then
        expect(diagnostics).toEqual([`${start} No part writes 'z'.`]);
    });

    test('a name that links to nothing gives no second error', async () => {
        // when
        const diagnostics = await searchDiagnostics({ mapping: mixed(part(formula, "data 'y', data 'missing'")) });

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toContain('Could not resolve');
    });

    test("a part that is a 'mixed-function' itself is an error", async () => {
        // given
        const outputs = "data 'y', data 'z'";

        // when
        const diagnostics = await searchDiagnostics({ mapping: mixed(part(mixed(part(formula, outputs)), outputs)) });

        // then
        expect(diagnostics).toEqual([
            "error: 'mixed-function' excludes path \"parts/function[mixed-function]\", but it selects 'mixed-function'."
        ]);
    });
});

describe('given a search that evaluates no real function', () => {
    const realBudget = "'evaluation-budget' { 'maximum-evaluations' := 9; }";
    const surrogateBudget = "'evaluation-budget' { 'maximum-evaluations' := 9; "
                            + "'counted-evaluations' := 'evaluation-count'.'surrogate'; }";
    const allBudget = "'evaluation-budget' { 'maximum-evaluations' := 9; "
                      + "'counted-evaluations' := 'evaluation-count'.'all'; }";
    const iterations = "'iteration-count' { 'maximum-iterations' := 5; }";
    const start = 'warning: No stopping criterion can stop this search:';
    const onlySurrogate = `${start} it evaluates only predictions of a surrogate model, which its budget does not `
                          + "count. Set 'counted-evaluations' to 'evaluation-count.surrogate', or add another "
                          + 'criterion.';
    const notCounted = `${start} its evaluations are not counted, so its budget never runs out. Add another `
                       + "criterion, e.g. 'iteration-count'.";
    const noisy = `'noisy-function' { function := ${SURROGATE_FUNCTION}; 'standard-deviation' := 0.1; }`;

    test.each([
        surrogateBudget,
        allBudget,
        iterations,
        "'criterion' {}",
        `${realBudget}, 'file-check' {}`,
        `'any-of' { criteria := [${realBudget}, ${iterations}]; }`,
        `'all-of' { criteria := [${surrogateBudget}, ${iterations}]; }`
    ])('%s can stop it', async criteria => {
        // when
        const diagnostics = await searchDiagnostics({ mapping: SURROGATE_FUNCTION, criteria });

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        realBudget,
        `'any-of' { criteria := [${realBudget}]; }`,
        `'all-of' { criteria := [${realBudget}, ${iterations}]; }`
    ])('%s cannot stop it', async criteria => {
        // when
        const diagnostics = await searchDiagnostics({ mapping: SURROGATE_FUNCTION, criteria });

        // then
        expect(diagnostics).toEqual([onlySurrogate]);
    });

    test.each([
        ['the surrogate in the algorithm', { evaluated: SURROGATE_FUNCTION }],
        ['a surrogate with noise', { mapping: noisy }],
        ['a part that is not counted next to a surrogate', {
            mapping: `'mixed-function' { parts := [${part(SURROGATE_FUNCTION, "data 'y'")}, `
                     + `${part("'formula' {}", "data 'z'", 'none')}]; }`
        }],
        ['a function that is stated as surrogate', {
            mapping: `'mixed-function' { parts := [${part("'formula' {}", "data 'y', data 'z'", 'surrogate')}]; }`
        }]
    ])('%s gives no real evaluation', async (_, search) => {
        // when
        const diagnostics = await searchDiagnostics({ ...search, criteria: realBudget });

        // then
        expect(diagnostics).toEqual([onlySurrogate]);
    });

    test.each([
        ['a budget', { mapping: SURROGATE_FUNCTION,
                       criteria: surrogateBudget.replace('counted-evaluations', 'counted-evaluation') }],
        ['a part', { mapping: `'mixed-function' { parts := [${part(SURROGATE_FUNCTION, "data 'y', data 'z'", 'real')
                                  .replace('counted-as', 'counted')}]; }`,
                     criteria: realBudget }]
    ])('a misspelled attribute of %s gives no warning', async (_, search) => {
        // when
        const diagnostics = await searchDiagnostics(search);

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toContain('Could not resolve');
    });

    test('no budget can stop a search whose evaluations are not counted', async () => {
        // given
        const mapping = `'mixed-function' { parts := [${part("'formula' {}", "data 'y', data 'z'", 'none')}]; }`;

        // when
        const diagnostics = await searchDiagnostics({ mapping, criteria: allBudget });

        // then
        expect(diagnostics).toEqual([notCounted]);
    });

    test.each([
        ['a function that the checks do not know', "'formula' {}"],
        ['a problem that names its own function', "'problem-function' {}"],
        ['a real part next to a surrogate',
         `'mixed-function' { parts := [${part(SURROGATE_FUNCTION, "data 'y'")}, `
         + `${part("'formula' {}", "data 'z'")}]; }`]
    ])('%s counts as a real evaluation', async (_, mapping) => {
        // when
        const diagnostics = await searchDiagnostics({ mapping, criteria: realBudget });

        // then
        expect(diagnostics).toEqual([]);
    });
});

describe("given the 'minimum-samples' of the best candidate so far", () => {
    const tooFewSamples = "violates a constraint: no candidate ever has the 'minimum-samples', since 'resampling' "
                          + "takes fewer 'samples'.";

    /**
     * @returns The attribute of the algorithm with the strategy.
     */
    function strategy(type: string, samples: number, bestSoFar: string): string {
        return `'evaluation-strategy' := '${type}' { samples := ${samples}; 'best-so-far' := ${bestSoFar}; };`;
    }

    test.each([
        strategy('resampling', 3, "'best-current-estimate' { 'minimum-samples' := 3; }"),
        strategy('resampling', 2, "'best-confidence-bound' { weight := 1.0; }"),
        // the number of samples grows during the run
        strategy('re-evaluation', 1, "'best-current-estimate' { 'minimum-samples' := 4; }")
    ])('a candidate can have them with %s', async attributes => {
        // when
        const diagnostics = await searchDiagnostics({ attributes });

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        ['best-current-estimate', "'best-current-estimate' { 'minimum-samples' := 4; }"],
        ['best-confidence-bound', "'best-confidence-bound' { weight := 1.0; 'minimum-samples' := 4; }"]
    ])("'%s' warns if 'resampling' takes fewer", async (type, bestSoFar) => {
        // when
        const diagnostics = await searchDiagnostics({ attributes: strategy('resampling', 3, bestSoFar) });

        // then
        expect(diagnostics).toEqual([`warning: '${type}' ${tooFewSamples}`]);
    });
});

describe("given the 'model-file' of a surrogate", () => {
    test.each(['m', 'out.put/m'])('"%s" without an extension is an error', async file => {
        // given
        const evaluated = SURROGATE_FUNCTION.replace('m.pson', file);

        // when
        const diagnostics = await searchDiagnostics({ mapping: evaluated.replaceAll("'y'", "'y', data 'z'") });

        // then
        expect(diagnostics).toContain(`error: The name of the model file '${file}' has no extension that names its `
                                      + "format. Add one, e.g. '.pson' or '.onnx'.");
    });

    test.each(['m.pson', 'out.put/m.ONNX'])('"%s" has no error', async file => {
        // given
        const evaluated = SURROGATE_FUNCTION.replace('m.pson', file);

        // when
        const diagnostics = await searchDiagnostics({ mapping: evaluated.replaceAll("'y'", "'y', data 'z'") });

        // then
        expect(diagnostics.filter(diagnostic => diagnostic.includes('model file'))).toEqual([]);
    });
});

describe('given the types of genetic programming', () => {
    beforeEach(() => {
        workspace.write({
            [GENETIC_PROGRAMMING]: coreDefinitions('plugins/de.evoal.optimisation.gp', GENETIC_PROGRAMMING),
            'trees.dl': `
                import "definitions" from 'de.evoal.optimisation.gp.genetic-programming';
                module 'trees' {
                    type 'other' {}
                }`,
            'tree-data.ddl': `
                import "definitions" from 'de.evoal.optimisation.gp.genetic-programming';
                import "definitions" from 'trees';
                module 'tree-data' {
                    data:
                        data 'f' of instance 'expression';
                        data 'sum' of instance plus;
                        data 'g' of instance 'other';
                        real data 'r';
                }`
        });
    });

    /**
     * @returns The diagnostics of a DL file with the constant type 'c', whose 'value' has the annotations, and its
     *   subtype 'd', which inherits the 'value'.
     */
    async function constantDiagnostics(annotations: string): Promise<string[]> {
        workspace.write({
            'constants.dl': `
                import "definitions" from 'de.evoal.core.constraints';
                import "definitions" from 'de.evoal.optimisation.gp.genetic-programming';
                module 'constants' {
                    type 'c' extends constant {
                        @Scale { scale := 'measurement-scale.cardinal'; }
                        ${annotations}
                        'value' : real;
                    }
                    type 'd' extends 'c' {}
                }`
        });

        return (await workspace.validate('constants.dl')).map(describeDiagnostic);
    }

    test('a constant type with both boundaries on its value has no error', async () => {
        // when
        const diagnostics = await constantDiagnostics('@LowerBoundary { boundary := -1.0; } '
                                                      + '@UpperBoundary { boundary := 1.0; }');

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        ['@LowerBoundary { boundary := -1.0; }', 'no @UpperBoundary'],
        ['@UpperBoundary { boundary := 1.0; }', 'no @LowerBoundary'],
        ['', 'no @LowerBoundary and no @UpperBoundary']
    ])('a constant type with the annotations "%s" on its value is reported once', async (annotations, missing) => {
        // when
        const diagnostics = await constantDiagnostics(annotations);

        // then
        expect(diagnostics).toEqual([
            `error: The 'value' of the constant type 'c' has ${missing}, so its values would be drawn from the whole `
            + "range of real: add @LowerBoundary and @UpperBoundary to its 'value', equal boundaries for a fixed "
            + 'constant.'
        ]);
    });

    test("a type that is no constant needs no boundaries on its 'value'", async () => {
        // given
        workspace.write({
            'values.dl': `
                import "definitions" from 'de.evoal.optimisation.gp.genetic-programming';
                module 'values' {
                    type 'v' extends 'expression' {
                        'value' : real;
                    }
                }`
        });

        // when
        const diagnostics = await workspace.validate('values.dl');

        // then
        expect(diagnostics.map(describeDiagnostic)).toEqual([]);
    });

    /**
     * @returns The diagnostics of a DL file with the types, which imports the constraints and genetic programming.
     */
    async function typeDiagnostics(types: string): Promise<string[]> {
        workspace.write({
            'types.dl': `
                import "definitions" from 'de.evoal.core.constraints';
                import "definitions" from 'de.evoal.optimisation.gp.genetic-programming';
                module 'types' {
                    ${types}
                }`
        });

        return (await workspace.validate('types.dl')).map(describeDiagnostic);
    }

    /**
     * @returns The error of the constant type with the problem.
     */
    function constantValueError(type: string, problem: string): string {
        return `error: The constant type '${type}' needs exactly one real attribute 'value', but ${problem}.`;
    }

    test.each([
        ["'value' : integer", "@LowerBoundary { boundary := -1; } @UpperBoundary { boundary := 1; } 'value' : integer;",
         "its 'value' is integer"],
        ["'value' : array real", "@LowerBoundary { boundary := -1.0; } @UpperBoundary { boundary := 1.0; } "
                                 + "'value' : array real;", "its 'value' is no single real"],
        ['a second attribute', "@LowerBoundary { boundary := -1.0; } @UpperBoundary { boundary := 1.0; } "
                               + "'value' : real; 'offset' : real;", "it has the attribute 'offset'"]
    ])('a constant type with %s is reported once', async (_, attributes, problem) => {
        // when
        const types = `type 'c' extends constant { ${attributes} } type 'd' extends 'c' {}`;
        const diagnostics = await typeDiagnostics(types);

        // then
        expect(diagnostics).toEqual([constantValueError('c', problem)]);
    });

    test("a constant type without a 'value' is reported once, not its subtype", async () => {
        // when
        const diagnostics = await typeDiagnostics("type 'c' extends constant {} type 'd' extends 'c' {}");

        // then
        expect(diagnostics).toEqual([constantValueError('c', 'it has none')]);
    });

    test("an abstract constant type needs no 'value', its concrete subtype does", async () => {
        // when
        const diagnostics = await typeDiagnostics("abstract type 'a' extends constant {} type 'b' extends 'a' {}");

        // then
        expect(diagnostics).toEqual([constantValueError('b', 'it has none')]);
    });

    test("a constant type that inherits its 'value' from an abstract type has no error", async () => {
        // when
        const diagnostics = await typeDiagnostics(`
            abstract type 'a' extends constant {
                @LowerBoundary { boundary := -1.0; }
                @UpperBoundary { boundary := 1.0; }
                'value' : real;
            }
            type 'b' extends 'a' {}`);

        // then
        expect(diagnostics).toEqual([]);
    });

    test('a subtype of the final type variable is reported once, not its subtype, with the reason', async () => {
        // when
        const diagnostics = await typeDiagnostics('type x0 extends variable {} type x1 extends x0 {}');

        // then
        expect(diagnostics).toEqual([
            "error: The type 'x0' extends 'variable', which is final: no type can extend it. The inputs are no "
            + "subtypes of variable any more: declare them as attributes of the type of the 'inputs' of the problem "
            + "data 'symbolic-regression' ('given' in the OL file), and the variable names its input by its 'input'."
        ]);
    });

    /**
     * @returns The diagnostics of a 'uses-variable' on the model and a 'symbolic-regression-fitness' on the function.
     */
    async function expressionDiagnostics(model: string, fn: string): Promise<string[]> {
        workspace.write({
            'checks.ol': `
                import "definitions" from 'de.evoal.optimisation.core';
                import "definitions" from 'de.evoal.optimisation.gp.genetic-programming';
                import "data" from 'tree-data';
                module 'checks' {
                    const instance 'candidate-check' 'check' := 'uses-variable' {
                        model := data '${model}';
                        reaction := 'check-reaction.warn';
                        'replacement-source' := 'random-population' {};
                    };
                    const instance 'fitness-function' 'fitness' := 'symbolic-regression-fitness' {
                        function := data '${fn}';
                        error := data 'r';
                        measure := 'regression-error.mean-squared-error';
                    };
                }`
        });

        return (await workspace.validate('checks.ol')).map(describeDiagnostic);
    }

    test.each(['f', 'sum'])("data of instance '%s' is an expression of both", async name => {
        // when
        const diagnostics = await expressionDiagnostics(name, name);

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        ['g', "data of instance 'other'"],
        ['r', 'no structured data']
    ])("the data '%s' is no expression of both", async (name, actual) => {
        // when
        const diagnostics = await expressionDiagnostics(name, name);

        // then
        expect(diagnostics).toEqual([
            `error: The 'model' of 'uses-variable' has to be data of instance 'expression' or of a subtype, but '${name}' `
            + `is ${actual}.`,
            `error: The 'function' of 'symbolic-regression-fitness' has to be data of instance 'expression' or of a `
            + `subtype, but '${name}' is ${actual}.`
        ]);
    });
});

describe('given the registered DL types', () => {
    // step-checks.test.ts has the types of the pipelines
    const names = [...TYPE_CHECKERS, ...DEFINITION_CHECKERS].map(checker => checker.type)
                                                            .filter(type => !type.startsWith('de.evoal.pipeline.'));

    test.each(names)('%s is a type of EvoAl', async name => {
        // given
        workspace.write({
            [SURROGATE_PIPELINE]: coreDefinitions('plugins/de.evoal.surrogate.api', SURROGATE_PIPELINE),
            [GENETIC_PROGRAMMING]: coreDefinitions('plugins/de.evoal.optimisation.gp', GENETIC_PROGRAMMING)
        });

        // when
        const types: string[] = [];
        for(const path of [OPTIMISATION, SURROGATE, SURROGATE_PIPELINE, GENETIC_PROGRAMMING]) {
            const document = await workspace.build(path);
            const root = document.parseResult.value;
            types.push(...isDefinitionModule(root) ? root.types.map(type => `${root.name}.${type.name}`) : []);
        }

        // then
        expect(types).toContain(name);
    });
});
