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
        def array instance 'fitness-step' 'steps-of-the-run'();
        const instance comparator 'shared' := 'numeric-comparator' {};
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
