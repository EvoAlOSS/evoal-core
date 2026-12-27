import { beforeEach, describe, expect, test } from 'vitest';

import { CONSTRAINTS, coreDefinitions } from './core-definitions.js';
import { describeDiagnostic, Workspace } from './workspace.js';

/** The folder of the plugin of the surrogate adaptions. */
const ADAPTION = 'plugins/de.evoal.surrogate.adaption';

/** The DL files of EvoAl that a search with a surrogate adaption needs, by their paths. */
const DEFINITIONS = Object.fromEntries([
    ['core/de.evoal.core.main', 'de/evoal/core/base.dl'],
    ['plugins/de.evoal.optimisation.api', 'de/evoal/optimisation/core.dl'],
    ['plugins/de.evoal.surrogate.api', 'de/evoal/surrogate/optimisation.dl'],
    [ADAPTION, 'de/evoal/surrogate/adaption/optimisation.dl'],
    [ADAPTION, 'de/evoal/surrogate/adaption/density/optimisation.dl'],
    [ADAPTION, 'de/evoal/surrogate/adaption/interval/optimisation.dl']
].map(([folder, path]) => [path, coreDefinitions(folder, path)]));

/**
 * An algorithm, a function and a fitness step of a plugin, which the checks do not know, subtypes of a surrogate and a
 *   'problem-function', and a DL function that gives a function during the run.
 */
const PLUGIN = `
    import "definitions" from 'de.evoal.optimisation.core';
    import "definitions" from 'de.evoal.surrogate.optimisation';
    module 'plugin' {
        type 'algorithm' extends 'de.evoal.optimisation.core'.algorithm {}
        type 'formula' extends 'fitness-function' {}
        type 'plugin-step' extends 'fitness-step' {}
        type 'plugin-surrogate' extends surrogate {}
        type 'plugin-problem-function' extends 'problem-function' {}
        def instance 'fitness-function' 'function-of-the-run'();
    }`;

/** A surrogate that predicts `y`. */
const SURROGATE = "surrogate { 'model-file' := \"m.pson\"; 'input-space' := [data 'x']; "
                  + "'output-space' := [data 'y']; }";

/** An adaption by the width of the prediction interval. */
const PREDICTION_INTERVAL = "'prediction-interval' {}";

/** An adaption by the kernel density at the prediction. */
const KERNEL_DENSITY = "'kernel-density' { kind := 'density-kind.target-based'; exponent := 2.0; "
                       + "'root-exponent' := 1.0; }";

/** An adaption by the normal density at the prediction. */
const GAUSSIAN_DENSITY = KERNEL_DENSITY.replace("'kernel-density'", "'gaussian-density'");

/** A function of core that is no surrogate and wraps no other function. */
const RANDOM_FITNESS = "'random-fitness' {}";

/** A function of a plugin, whose class may wrap a surrogate. */
const PLUGIN_FUNCTION = "'formula' {}";

/** The error of an optimisation function that reaches no surrogate, with the type of the function. */
function noSurrogate(type: string): string {
    return "error: The surrogate adaption needs a 'surrogate' as optimisation function or as the function of a "
           + `'problem-function', but the optimisation function '${type}' has none.`;
}

/** The error of a surrogate inside a function that the adaptions do not support, with the type of the function. */
function unsupportedWrapper(type: string): string {
    return `error: The surrogate adaption does not support a 'surrogate' inside '${type}' yet. Use the 'surrogate' as `
           + "optimisation function or as the function of a 'problem-function'.";
}

/** The error of a target goal of 'prediction-interval' with another distance, with the goal and its distance. */
function notAbsolute(objective: string, distance: string): string {
    return `error: 'prediction-interval' adapts the target goal of '${objective}' only with the distance 'distance', `
           + `but it has '${distance}'. The width of the interval has the unit of the output, like the absolute `
           + 'distance from the target, but not like a squared or a relative distance.';
}

/** The warning of a density adaption on a maximise goal, with the type of the step and the goal. */
function maximised(type: string, objective: string): string {
    return `warning: '${type}' adapts the maximise goal of '${objective}', for which its effect is inverted: far from `
           + 'the training data p is 0, and with a positive exponent the adapted value is then infinite, the best '
           + 'fitness of a maximise goal, which draws the search away from the data. #288 revises the formula.';
}

/** The diagnostic with the message of a step in the constant, at the reference to the constant. */
function inConstant(name: string, diagnostic: string): string {
    const [severity, message] = diagnostic.split(/: (.*)/s);

    return `${severity}: In the constant '${name}': ${message} at '${name}'`;
}

/** What a search with a surrogate adaption consists of, the rest is the same for all. */
interface Search {
    /** The function of the problem. */
    readonly mapping?: string;

    /** The goals of the problem, of `y` and `z`. */
    readonly goals?: string;

    /** The function of the algorithm. */
    readonly evaluated?: string;

    /** The steps of the fitness pipeline. */
    readonly steps?: string;

    /** The constants of the module of the algorithm. */
    readonly constants?: string;
}

let workspace: Workspace;

beforeEach(() => {
    workspace = new Workspace().write(CONSTRAINTS)
                               .write(DEFINITIONS)
                               .write({
                                   'plugin.dl': PLUGIN,
                                   'data.ddl': "module 'data' { data: real data 'x'; real data 'y'; real data 'z'; }"
                               });
});

/**
 * Writes an algorithm whose problem is in another file, the algorithm to `test.ol`, the problem to `problem.ol`.
 *
 * @returns The text of `test.ol`.
 */
function writeSearch({
    mapping = SURROGATE,
    goals = "minimise data 'y', minimise data 'z'",
    evaluated = "'problem-function' {}",
    steps = PREDICTION_INTERVAL,
    constants = ''
}: Search): string {
    const imports = `
        import "definitions" from 'de.evoal.optimisation.core';
        import "definitions" from 'de.evoal.surrogate.optimisation';
        import "definitions" from 'de.evoal.surrogate.adaption.density.optimisation';
        import "definitions" from 'de.evoal.surrogate.adaption.interval.optimisation';
        import "definitions" from 'plugin';
        import "data" from 'data';`;
    const test = `${imports}
            import "optimisation" from 'problem';
            module 'test' {
                ${constants}
                configure 'plugin'.'algorithm' for 'p' {
                    'initialisation' := 'random-population' {};
                    'comparator' := 'hierarchical-comparator' { order := [data 'y', data 'z']; };
                    'optimisation-function' := ${evaluated};
                    'fitness-pipeline' := [${steps}];
                    'stopping-criteria' := ['iteration-count' { 'maximum-iterations' := 5; }];
                }
            }`;
    workspace.write({
        'problem.ol': `${imports}
            module 'problem' {
                specify problem 'p' {
                    search for data 'x'
                    map with ${mapping}
                    and ${goals}
                }
            }`,
        'test.ol': test
    });

    return test;
}

/**
 * @returns The diagnostics of an algorithm whose problem is in another file, and those of the problem.
 */
async function searchDiagnostics(search: Search): Promise<string[]> {
    writeSearch(search);
    const diagnostics = [...await workspace.validate('problem.ol'), ...await workspace.validate('test.ol')];

    return diagnostics.map(describeDiagnostic);
}

/**
 * @returns The diagnostics of the algorithm, each with the text that it is at.
 */
async function placedDiagnostics(search: Search): Promise<string[]> {
    const lines = writeSearch(search).split('\n');
    const diagnostics = await workspace.validate('test.ol');

    return diagnostics.map(diagnostic => {
        const { start, end } = diagnostic.range;
        const place = lines[start.line].substring(start.character, end.character);

        return `${describeDiagnostic(diagnostic)} at ${place}`;
    });
}

/**
 * @returns A part of a `'mixed-function'`.
 */
function part(evaluated: string, writes: string): string {
    return `'function-part' { function := ${evaluated}; writes := [${writes}]; }`;
}

/** A `'mixed-function'` whose first part is the surrogate. */
const MIXED_FUNCTION = `'mixed-function' { parts := [${part(SURROGATE, "data 'y'")}, `
                       + `${part(RANDOM_FITNESS, "data 'z'")}]; }`;

describe('given the function that a surrogate adaption finds the surrogate through', () => {
    test.each([
        ["the 'surrogate' of the problem through a 'problem-function'", {}],
        ["the 'surrogate' of the algorithm", { mapping: RANDOM_FITNESS, evaluated: SURROGATE }],
        ['two adaptions', { steps: `${PREDICTION_INTERVAL}, ${KERNEL_DENSITY}` }],
        ["a subtype of 'surrogate'", { mapping: SURROGATE.replace('surrogate {', "'plugin-surrogate' {") }],
        ["a subtype of 'problem-function'", { evaluated: "'plugin-problem-function' {}" }]
    ])('%s is accepted', async (_, search) => {
        // when
        const diagnostics = await searchDiagnostics(search);

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        ["a 'problem-function' whose problem has a function of core without a 'surrogate'",
         { mapping: RANDOM_FITNESS }, 'problem-function'],
        ['an optimisation function of core that is no surrogate', { evaluated: RANDOM_FITNESS }, 'random-fitness']
    ])('%s is rejected', async (_, search, type) => {
        // when
        const diagnostics = await searchDiagnostics(search);

        // then
        expect(diagnostics).toEqual([noSurrogate(type)]);
    });

    test("each adaption of the 'fitness-pipeline' is rejected", async () => {
        // when
        const diagnostics = await searchDiagnostics({
            evaluated: RANDOM_FITNESS,
            steps: `${PREDICTION_INTERVAL}, ${KERNEL_DENSITY}`
        });

        // then
        expect(diagnostics).toEqual([noSurrogate('random-fitness'), noSurrogate('random-fitness')]);
    });

    test.each([
        ["a 'noisy-function' in the algorithm",
         { evaluated: `'noisy-function' { function := ${SURROGATE}; 'standard-deviation' := 0.1; }` },
         'noisy-function'],
        ["a 'noisy-function' in the problem",
         { mapping: `'noisy-function' { function := ${SURROGATE}; 'standard-deviation' := 0.1; }` },
         'noisy-function'],
        ["a 'mixed-function' in the problem", { mapping: MIXED_FUNCTION }, 'mixed-function']
    ])('a surrogate inside %s is rejected', async (_, search, type) => {
        // when
        const diagnostics = await searchDiagnostics(search);

        // then
        expect(diagnostics).toEqual([unsupportedWrapper(type)]);
    });

    test("a 'mixed-function' without a surrogate reaches none", async () => {
        // given
        const mapping = `'mixed-function' { parts := [${part(RANDOM_FITNESS, "data 'y', data 'z'")}]; }`;

        // when
        const diagnostics = await searchDiagnostics({ mapping });

        // then
        expect(diagnostics).toEqual([noSurrogate('problem-function')]);
    });

    test.each([
        ['a function whose type links to nothing', { evaluated: "'unknown-type' {}" }],
        ['a part whose function links to nothing before the surrogate', {
            mapping: `'mixed-function' { parts := [${part("'unknown-type' {}", "data 'z'")}, `
                     + `${part(SURROGATE, "data 'y'")}]; }`
        }],
        ['a part with an attribute that links to nothing', {
            mapping: `'mixed-function' { parts := [${part(SURROGATE, "data 'y', data 'z'")
                                                         .replace('function :=', "'name' := 1.0; function :=")}]; }`
        }]
    ])('only the run knows the surrogate behind %s', async (_, search) => {
        // when
        const diagnostics = await searchDiagnostics(search);

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toContain('Could not resolve');
    });

    test.each([
        ['an optimisation function', { evaluated: PLUGIN_FUNCTION }],
        ["the function of a 'problem-function'", { mapping: PLUGIN_FUNCTION }],
        ["the part of a 'mixed-function'",
         { mapping: `'mixed-function' { parts := [${part(PLUGIN_FUNCTION, "data 'y', data 'z'")}]; }` }]
    ])('%s of a plugin is not reported, since its class may wrap a surrogate', async (_, search) => {
        // when
        const diagnostics = await searchDiagnostics(search);

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        ['an optimisation function', { evaluated: "'function-of-the-run'()" }],
        ["the function of a 'noisy-function'",
         { mapping: "'noisy-function' { function := 'function-of-the-run'(); 'standard-deviation' := 0.1; }" }]
    ])('%s that a DL function gives during the run is not reported', async (_, search) => {
        // when
        const diagnostics = await searchDiagnostics(search);

        // then
        expect(diagnostics).toEqual([]);
    });
});

describe("given a target goal adapted by 'prediction-interval'", () => {
    test.each([
        ["the distance 'distance'", { goals: "optimise data 'y' towards 1.0 with distance {}, minimise data 'z'" }],
        ['a goal that is no output of the surrogate',
         { goals: "minimise data 'y', optimise data 'z' towards 1.0 with 'squared-distance' {}" }],
        ["a density adaption with 'squared-distance'",
         { goals: "optimise data 'y' towards 1.0 with 'squared-distance' {}, minimise data 'z'",
           steps: KERNEL_DENSITY }],
        ['a target that comes from the evaluation',
         { goals: "optimise data 'y' towards target with distance {}, minimise data 'z'" }]
    ])('%s is accepted', async (_, search) => {
        // when
        const diagnostics = await searchDiagnostics(search);

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        ['squared-distance', "'squared-distance' {}"],
        ['relative-distance', "'relative-distance' { scale := 2.0; }"]
    ])("the distance '%s' is rejected", async (distance, instance) => {
        // given
        const goals = `optimise data 'y' towards 1.0 with ${instance}, minimise data 'z'`;

        // when
        const diagnostics = await searchDiagnostics({ goals });

        // then
        expect(diagnostics).toEqual([notAbsolute('y', distance)]);
    });

    test('a step after another adaption is rejected', async () => {
        // given
        const goals = "optimise data 'y' towards target with 'squared-distance' {}, minimise data 'z'";

        // when
        const diagnostics = await searchDiagnostics({ goals, steps: `${KERNEL_DENSITY}, ${PREDICTION_INTERVAL}` });

        // then
        expect(diagnostics).toEqual([notAbsolute('y', 'squared-distance')]);
    });

    test("a step after an 'objective-selection' of the goal is rejected", async () => {
        // given
        const goals = "optimise data 'y' towards 1.0 with 'squared-distance' {}, minimise data 'z'";
        const steps = `'objective-selection' { objective := data 'y'; }, ${PREDICTION_INTERVAL}`;

        // when
        const diagnostics = await searchDiagnostics({ goals, steps });

        // then
        expect(diagnostics).toEqual([notAbsolute('y', 'squared-distance')]);
    });

    test("a step after an 'objective-selection' of another objective is accepted, since the goal does not reach it",
         async () => {
             // given
             const goals = "optimise data 'y' towards 1.0 with 'squared-distance' {}, minimise data 'z'";
             const steps = `'objective-selection' { objective := data 'z'; }, ${PREDICTION_INTERVAL}`;

             // when
             const diagnostics = await searchDiagnostics({ goals, steps });

             // then
             expect(diagnostics).toEqual([]);
         });

    test('a step after a step of a plugin is not reported, since only the run knows its goals', async () => {
        // given
        const goals = "optimise data 'y' towards 1.0 with 'squared-distance' {}, minimise data 'z'";
        const steps = `'plugin-step' {}, ${PREDICTION_INTERVAL}`;

        // when
        const diagnostics = await searchDiagnostics({ goals, steps });

        // then
        expect(diagnostics).toEqual([]);
    });

    test("an 'output-space' that links to nothing is not reported", async () => {
        // given
        const goals = "optimise data 'y' towards 1.0 with 'squared-distance' {}, minimise data 'z'";
        const mapping = SURROGATE.replace("'output-space' := [data 'y']", "'output-space' := [data 'unknown']");

        // when
        const diagnostics = await searchDiagnostics({ goals, mapping });

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toContain('Could not resolve');
    });
});

describe('given a surrogate adaption in a constant', () => {
    /** The constant with the step, which the pipeline names. */
    const CONSTANT = `const instance 'fitness-step' 'adaption' := ${PREDICTION_INTERVAL};`;

    test('a step that finds the surrogate is accepted', async () => {
        // when
        const diagnostics = await placedDiagnostics({ constants: CONSTANT, steps: "'adaption'" });

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        ["a 'noisy-function' around the surrogate",
         { evaluated: `'noisy-function' { function := ${SURROGATE}; 'standard-deviation' := 0.1; }` },
         unsupportedWrapper('noisy-function')],
        ['no surrogate', { evaluated: RANDOM_FITNESS }, noSurrogate('random-fitness')],
        ["a target goal of 'prediction-interval' without 'distance'",
         { goals: "optimise data 'y' towards 1.0 with 'squared-distance' {}, minimise data 'z'" },
         notAbsolute('y', 'squared-distance')]
    ])('a step with %s is rejected at the reference to the constant', async (_, search, diagnostic) => {
        // when
        const diagnostics = await placedDiagnostics({ ...search, constants: CONSTANT, steps: "'adaption'" });

        // then
        expect(diagnostics).toEqual([inConstant('adaption', diagnostic)]);
    });

    test('an inline step is rejected once, at its type', async () => {
        // when
        const diagnostics = await placedDiagnostics({ evaluated: RANDOM_FITNESS });

        // then
        expect(diagnostics).toEqual([`${noSurrogate('random-fitness')} at 'prediction-interval'`]);
    });
});

describe('given a maximise goal adapted by a density adaption', () => {
    test.each([
        ['kernel-density', KERNEL_DENSITY],
        ['gaussian-density', GAUSSIAN_DENSITY]
    ])("'%s' is warned, since p = 0 far from the data gives the best fitness", async (type, steps) => {
        // when
        const diagnostics = await searchDiagnostics({ goals: "maximise data 'y', minimise data 'z'", steps });

        // then
        expect(diagnostics).toEqual([maximised(type, 'y')]);
    });

    test('a step in a constant is warned at the reference to the constant', async () => {
        // given
        const constants = `const instance 'fitness-step' 'density' := ${KERNEL_DENSITY};`;

        // when
        const diagnostics = await placedDiagnostics({
            goals: "maximise data 'y', minimise data 'z'",
            constants,
            steps: "'density'"
        });

        // then
        expect(diagnostics).toEqual([inConstant('density', maximised('kernel-density', 'y'))]);
    });

    test.each([
        ['a minimise goal', { steps: KERNEL_DENSITY }],
        ['a target goal', { goals: "optimise data 'y' towards 1.0 with distance {}, minimise data 'z'",
                            steps: KERNEL_DENSITY }],
        ['a maximise goal that is no output of the surrogate',
         { goals: "minimise data 'y', maximise data 'z'", steps: KERNEL_DENSITY }],
        ["a maximise goal after an 'objective-selection' of another objective",
         { goals: "maximise data 'y', minimise data 'z'",
           steps: `'objective-selection' { objective := data 'z'; }, ${KERNEL_DENSITY}` }],
        ["a maximise goal adapted by 'prediction-interval'", { goals: "maximise data 'y', minimise data 'z'" }]
    ])('%s is not warned', async (_, search) => {
        // when
        const diagnostics = await searchDiagnostics(search);

        // then
        expect(diagnostics).toEqual([]);
    });
});
