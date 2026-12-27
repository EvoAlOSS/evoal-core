import { describe, expect, test } from 'vitest';

import { CONSTRAINTS, coreDefinitions } from './core-definitions.js';
import { describeDiagnostic, Workspace } from './workspace.js';

const OPTIMISATION = 'plugins/de.evoal.optimisation.api';

/** The DL files of EvoAl with the comparators, the steps of the fitness pipeline and CMA-ES. */
const MODULES = {
    ...CONSTRAINTS,
    'de/evoal/core/base.dl': coreDefinitions('core/de.evoal.core.main', 'de/evoal/core/base.dl'),
    'de/evoal/optimisation/core.dl': coreDefinitions(OPTIMISATION, 'de/evoal/optimisation/core.dl'),
    'de/evoal/optimisation/cma_es/optimisation.dl': coreDefinitions('plugins/de.evoal.optimisation.cma_es',
                                                                    'de/evoal/optimisation/cma_es/optimisation.dl')
};

/** A search and parts that need a number of fitness components. */
const SEARCH = `
    import "definitions" from 'de.evoal.core.constraints';
    import "definitions" from 'de.evoal.core.base';
    import "definitions" from 'de.evoal.optimisation.core';
    module 'de.x.search' {
        type 'search' extends configuration {
            comparator : optional instance comparator;
            'fitness-pipeline' : array instance 'fitness-step' := [];
            parts : optional array instance configuration;
        }
        type 'defaulted-search' extends 'search' {
            helper : instance configuration := 'single-part' {};
        }
        @RequiresFitnessComponents { minimum := 1; maximum := 1; }
        type 'single-search' extends 'search' {}
        @RequiresFitnessComponents { minimum := 1; maximum := 1; }
        type 'single-part' extends configuration {}
        @RequiresFitnessComponents { minimum := 2; }
        type 'pareto-part' extends configuration {}
        @RequiresFitnessComponents { minimum := 2; maximum := 3; }
        type 'few-part' extends configuration {}
        type 'sub-part' extends 'pareto-part' {}
        type 'plugin-step' extends 'fitness-step' {}
        def array instance 'fitness-step' 'steps-of-the-run'();
        const instance comparator 'shared' := 'numeric-comparator' {};
        const array instance 'fitness-step' 'summed-and-scaled' := [ 'weighted-sum' { weights := []; },
                                                                     scaling { references := []; } ];
    }`;

/** The data of the problems. */
const DATA = `
    module 'de.x.data' {
        data:
            real data 'x';
            real data 'f';
            real data 'g';
    }`;

/**
 * @param goals The goals of the problem, e.g. `minimise data 'f'`.
 * @returns The text of an OL module whose problem has the goals and whose algorithm is the configuration.
 */
function configuration(goals: string, algorithm: string): string {
    return `
        import "definitions" from 'de.evoal.optimisation.core';
        import "definitions" from 'de.evoal.optimisation.cma_es.optimisation';
        import "definitions" from 'de.x.search';
        import "data" from 'de.x.data';
        module 'components' {
            specify problem 'p' {
                search for data 'x'
                map with 'unknown-function' {}
                and ${goals}
            }
            ${algorithm}
        }`;
}

/**
 * @returns Each diagnostic of the OL module about fitness components with the text at its place, e.g.
 *   `'numeric-comparator' error: …`.
 */
async function diagnosticsOf(goals: string, algorithm: string): Promise<string[]> {
    const text = configuration(goals, algorithm);
    const files = { 'de/x/search.dl': SEARCH, 'de/x/data.ddl': DATA, 'components.ol': text };
    const diagnostics = await new Workspace().write(MODULES).write(files).validate('components.ol');
    const lines = text.split('\n');

    return diagnostics.filter(diagnostic => describeDiagnostic(diagnostic).includes('fitness component'))
                      .map(diagnostic => {
                          const { start, end } = diagnostic.range;
                          const place = lines[start.line].substring(start.character, end.character);

                          return `${place} ${describeDiagnostic(diagnostic)}`;
                      });
}

/** The goals of a problem with two objectives. */
const TWO_GOALS = "minimise data 'f', maximise data 'g'";

/** The hint of a message for too many components. */
const SCALARISE = "A scalarisation in the 'fitness-pipeline' (e.g. 'weighted-sum') reduces the fitness to one component.";

/** The hint of a message for too few components. */
const MORE_GOALS = "The problem needs more goals, or the 'fitness-pipeline' must not reduce them by a scalarisation.";

describe('given @RequiresFitnessComponents in an algorithm', () => {
    test.each([
        ['one goal and a comparator for one component', "minimise data 'f'",
         "comparator := 'numeric-comparator' {};"],
        ['two goals and a weighted sum', TWO_GOALS,
         "comparator := 'numeric-comparator' {}; 'fitness-pipeline' := [ 'weighted-sum' { weights := []; } ];"],
        ['two goals and a subtype of a scalarisation', TWO_GOALS,
         "comparator := 'numeric-comparator' {}; 'fitness-pipeline' := [ 'augmented-tchebycheff' { "
         + "weights := []; 'reference-point' := []; augmentation := 0.001; } ];"],
        ['two goals and an objective selection', TWO_GOALS,
         "comparator := 'numeric-comparator' {}; 'fitness-pipeline' := [ 'objective-selection' { "
         + "objective := data 'g'; } ];"],
        ['two goals and parts for two components', TWO_GOALS,
         "parts := [ 'pareto-part' {}, 'few-part' {}, 'sub-part' {} ];"],
        ['a pipeline that is only known during the run', TWO_GOALS,
         "comparator := 'numeric-comparator' {}; 'fitness-pipeline' := 'steps-of-the-run'();"]
    ])('%s has no error', async (_, goals, attributes) => {
        // when
        const diagnostics = await diagnosticsOf(goals, `configure 'search' for 'p' { ${attributes} }`);

        // then
        expect(diagnostics).toEqual([]);
    });

    test('a comparator for one component with two goals is an error at the comparator', async () => {
        // when
        const diagnostics = await diagnosticsOf(TWO_GOALS,
                                                "configure 'search' for 'p' { comparator := 'numeric-comparator' {}; }");

        // then
        expect(diagnostics).toEqual([
            `'numeric-comparator' error: 'numeric-comparator' needs exactly 1 fitness component, but the fitness of the `
            + `problem has 2. ${SCALARISE}`
        ]);
    });

    test('a step that keeps the components does not reduce them', async () => {
        // when
        const diagnostics = await diagnosticsOf(TWO_GOALS, `configure 'search' for 'p' {
            comparator := 'numeric-comparator' {};
            'fitness-pipeline' := [ scaling { references := []; } ];
        }`);

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toContain("needs exactly 1 fitness component, but the fitness of the problem has 2");
    });

    test.each([
        ["'pareto-part'", 'at least 2 fitness components'],
        ["'few-part'", 'between 2 and 3 fitness components'],
        ["'sub-part'", 'at least 2 fitness components']
    ])('%s after a scalarisation is an error', async (part, needed) => {
        // when
        const diagnostics = await diagnosticsOf(TWO_GOALS, `configure 'search' for 'p' {
            'fitness-pipeline' := [ 'weighted-sum' { weights := []; } ];
            parts := [ ${part} {} ];
        }`);

        // then
        expect(diagnostics).toEqual([
            `${part} error: ${part} needs ${needed}, but the fitness of the problem has 1. ${MORE_GOALS}`
        ]);
    });

    test('the algorithm itself is checked, at its type', async () => {
        // when
        const diagnostics = await diagnosticsOf(TWO_GOALS, "configure 'single-search' for 'p' {}");

        // then
        expect(diagnostics).toEqual([
            `'single-search' error: 'single-search' needs exactly 1 fitness component, but the fitness of the problem `
            + `has 2. ${SCALARISE}`
        ]);
    });

    test('an instance of a DL default is checked, at the type of the algorithm', async () => {
        // when
        const diagnostics = await diagnosticsOf(TWO_GOALS, "configure 'defaulted-search' for 'p' {}");

        // then
        expect(diagnostics).toEqual([
            `'defaulted-search' error: 'single-part' needs exactly 1 fitness component, but the fitness of the `
            + `problem has 2. ${SCALARISE}`
        ]);
    });

    test('the instance of a constant is checked', async () => {
        // when
        const diagnostics = await diagnosticsOf(TWO_GOALS, "configure 'search' for 'p' { comparator := 'shared'; }");

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toContain("'numeric-comparator' needs exactly 1 fitness component");
    });

    test("'cma-es' (de.evoal.optimisation.cma_es.optimisation) needs a scalarisation for two goals", async () => {
        // when
        const diagnostics = await diagnosticsOf(TWO_GOALS, "configure 'cma-es' for 'p' {}");

        // then
        expect(diagnostics).toEqual([
            `'cma-es' error: 'cma-es' needs exactly 1 fitness component, but the fitness of the problem has 2. `
            + SCALARISE
        ]);
    });
});

describe('given @RequiresFitnessComponents on a DL type', () => {
    const noEffect = "warning: 'severity' has no effect on @RequiresFitnessComponents, which always reports an error, "
                     + 'as the run does.';

    /**
     * @returns The diagnostics of a DL module whose type has the annotation, each with the text that it is at.
     */
    async function annotationDiagnostics(annotation: string): Promise<string[]> {
        const text = `
            import "definitions" from 'de.evoal.core.constraints';
            import "definitions" from 'de.evoal.core.base';
            module 'de.x.annotated' {
                ${annotation}
                type 'part' extends configuration {}
            }`;
        const diagnostics = await new Workspace().write(MODULES).write({ 'de/x/annotated.dl': text })
                                                 .validate('de/x/annotated.dl');
        const lines = text.split('\n');

        return diagnostics.map(diagnostic => {
            const { start, end } = diagnostic.range;
            const place = lines[start.line].substring(start.character, end.character);

            return `${describeDiagnostic(diagnostic)} at ${place}`;
        });
    }

    test.each([
        ['Severity.warning'],
        ['Severity.error']
    ])("'severity' := %s has no effect", async severity => {
        // when
        const diagnostics = await annotationDiagnostics(
            `@RequiresFitnessComponents { minimum := 1; maximum := 1; severity := ${severity}; }`);

        // then
        expect(diagnostics).toEqual([`${noEffect} at severity`]);
    });

    test("without 'severity' it has no diagnostic", async () => {
        // when
        const diagnostics = await annotationDiagnostics('@RequiresFitnessComponents { minimum := 1; maximum := 1; }');

        // then
        expect(diagnostics).toEqual([]);
    });
});

describe('given the order of the steps of a fitness pipeline', () => {
    /** The DL files of the surrogate adaptions, which need the units of the objectives. */
    const ADAPTIONS = Object.fromEntries(['de/evoal/surrogate/adaption/optimisation.dl',
                                          'de/evoal/surrogate/adaption/density/optimisation.dl',
                                          'de/evoal/surrogate/adaption/interval/optimisation.dl']
        .map(path => [path, coreDefinitions('plugins/de.evoal.surrogate.adaption', path)]));

    const INTERVAL = "'prediction-interval' {}";

    const DENSITY = "'kernel-density' { kind := 'density-kind.target-based'; exponent := 2.0; "
                    + "'root-exponent' := 1.0; }";

    const SCALING = 'scaling { references := []; }';

    const PENALTY = "'constraint-penalty' { group := \"c\"; weight := 1.0; }";

    const SELECTION = "'objective-selection' { objective := data 'f'; }";

    const SUM = "'weighted-sum' { weights := []; }";

    const TCHEBYCHEFF = "tchebycheff { weights := []; 'reference-point' := []; }";

    const AUGMENTED = "'augmented-tchebycheff' { weights := []; 'reference-point' := []; augmentation := 0.001; }";

    const PLUGIN_STEP = "'plugin-step' {}";

    /** The error of a scalarisation before the last step, with the DL types of the steps. */
    function notLast(types: string): string {
        return "error: A scalarisation must be the last step of 'fitness-pipeline', and a pipeline has at most one: "
               + `${types}.`;
    }

    /** The error of steps that need the units of the objectives after a step that changes them. */
    function afterUnitChange(types: string, change: string): string {
        return `error: The steps ${types} work in the units of the objectives and must run before '${change}', which `
               + 'changes the units.';
    }

    /**
     * @param pipeline The value of `'fitness-pipeline'`.
     * @returns Each diagnostic of the order of the steps with the text that it is at.
     */
    async function orderDiagnostics(pipeline: string): Promise<string[]> {
        const text = `
            import "definitions" from 'de.evoal.optimisation.core';
            import "definitions" from 'de.evoal.surrogate.adaption.density.optimisation';
            import "definitions" from 'de.evoal.surrogate.adaption.interval.optimisation';
            import "definitions" from 'de.x.search';
            import "data" from 'de.x.data';
            module 'order' {
                specify problem 'p' {
                    search for data 'x'
                    map with 'unknown-function' {}
                    and minimise data 'f', minimise data 'g'
                }
                configure 'search' for 'p' { 'fitness-pipeline' := ${pipeline}; }
            }`;
        const files = { 'de/x/search.dl': SEARCH, 'de/x/data.ddl': DATA, 'order.ol': text };
        const diagnostics = await new Workspace().write(MODULES).write(ADAPTIONS).write(files).validate('order.ol');
        const lines = text.split('\n');

        return diagnostics.map(diagnostic => {
            const { start, end } = diagnostic.range;
            const place = lines[start.line].substring(start.character, end.character);

            return `${describeDiagnostic(diagnostic)} at ${place}`;
        }).filter(diagnostic => diagnostic.includes('must be the last step') || diagnostic.includes('units'));
    }

    test.each([
        ['adaptions before the scaling and the scalarisation', `${INTERVAL}, ${DENSITY}, ${SCALING}, ${SUM}`],
        ["an adaption before a 'constraint-penalty' and a subtype of a scalarisation",
         `${DENSITY}, ${PENALTY}, ${AUGMENTED}`],
        ["an 'objective-selection' before an adaption", `${SELECTION}, ${INTERVAL}, ${SCALING}`],
        ['one scalarisation', SUM]
    ])('%s is accepted', async (_, steps) => {
        // when
        const diagnostics = await orderDiagnostics(`[${steps}]`);

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        ['a pipeline that is only known during the run', "'steps-of-the-run'()"],
        ['a step of a plugin before an adaption', `[${PLUGIN_STEP}, ${INTERVAL}]`],
        ['a step of a plugin before the last step', `[${PLUGIN_STEP}, ${SUM}]`]
    ])('%s is not reported, since only the run knows its steps', async (_, pipeline) => {
        // when
        const diagnostics = await orderDiagnostics(pipeline);

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        ['a weighted sum before a scaling', `${SUM}, ${SCALING}`, "['weighted-sum', 'scaling']"],
        ['a second scalarisation', `${SUM}, ${TCHEBYCHEFF}`, "['weighted-sum', 'tchebycheff']"],
        ['a subtype of a scalarisation before the last step', `${AUGMENTED}, ${SCALING}`,
         "['augmented-tchebycheff', 'scaling']"],
        ['a scalarisation before an adaption, as the run reports it', `${SUM}, ${INTERVAL}`,
         "['weighted-sum', 'prediction-interval']"]
    ])('%s is rejected', async (_, steps, types) => {
        // when
        const diagnostics = await orderDiagnostics(`[${steps}]`);

        // then
        expect(diagnostics).toEqual([`${notLast(types)} at [${steps}]`]);
    });

    test.each([
        ["an adaption after a 'scaling'", `${SCALING}, ${INTERVAL}`, "['prediction-interval']", 'scaling'],
        ["adaptions after a 'constraint-penalty'", `${PENALTY}, ${DENSITY}, ${SCALING}, ${INTERVAL}`,
         "['kernel-density', 'prediction-interval']", 'constraint-penalty'],
        ['an adaption after a step of a plugin and a scaling', `${SCALING}, ${PLUGIN_STEP}, ${INTERVAL}`,
         "['prediction-interval']", 'scaling']
    ])('%s is rejected', async (_, steps, types, change) => {
        // when
        const diagnostics = await orderDiagnostics(`[${steps}]`);

        // then
        expect(diagnostics).toEqual([`${afterUnitChange(types, change)} at [${steps}]`]);
    });

    test('a pipeline in a constant is checked, at the reference to the constant', async () => {
        // when
        const diagnostics = await orderDiagnostics("'summed-and-scaled'");

        // then
        expect(diagnostics).toEqual([`${notLast("['weighted-sum', 'scaling']")} at 'summed-and-scaled'`]);
    });
});
