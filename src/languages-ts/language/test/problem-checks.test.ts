import { beforeAll, describe, expect, test } from 'vitest';

import { coreDefinitions } from './core-definitions.js';
import { describeDiagnostic, Workspace } from './workspace.js';

const CORE = 'core/de.evoal.core.main';
const OPTIMISATION = 'plugins/de.evoal.optimisation.api';

/** The DL files of EvoAl that the problem and the algorithm use, and types of data and of statistics writers. */
const MODULES = {
    'de/evoal/core/base.dl': coreDefinitions(CORE, 'de/evoal/core/base.dl'),
    'de/evoal/core/constraints.dl': coreDefinitions(CORE, 'de/evoal/core/constraints.dl'),
    'de/evoal/optimisation/core.dl': coreDefinitions(OPTIMISATION, 'de/evoal/optimisation/core.dl'),
    'de/x/types.dl': `
        import "definitions" from 'de.evoal.core.base';
        import "definitions" from 'de.evoal.optimisation.core';
        module 'de.x.types' {
            type 'table' extends 'problem-data' {}
            type 'regression' extends 'table' {}
            type 'plain' {}
            type 'search' extends algorithm {}
            type 'configured' extends configuration {}
            type 'special' extends 'plain' {}
            type 'writer' extends 'statistics-writer' {}
            type 'sphere-function' extends 'problem-function' {}
            type 'scaled-distance' extends distance {}
            const instance 'writer' 'constant-writer' := 'writer' {};
            const instance 'writer' 'other-name' := 'constant-writer';
            const array instance 'writer' 'constant-writers' := ['writer' {}];
            const instance 'plain' 'constant-plain' := 'plain' {};
        }`,
    'data.ddl': "module 'data' { data: real data 'x'; real data 'y'; real data 'z'; }"
};

let workspace: Workspace;

beforeAll(() => {
    workspace = new Workspace().write(MODULES);
});

/** The parts of an OL module that differ between the tests. */
interface Parts {
    /** The function of the problem, e.g. `'unknown-function' {}`. */
    readonly optimisationFunction?: string;

    /** The goals of the problem, e.g. `minimise data 'x'`. */
    readonly goals?: string;

    /** The data of the problem, e.g. `given 'table' {}`. */
    readonly given?: string;

    /** The statistics writers of the problem and of the algorithm, e.g. `document := [];`. */
    readonly problemDocumentation?: string;
    readonly algorithmDocumentation?: string;

    /** The type of the algorithm and its attributes, e.g. `'search'` and `'initialisation' := ...;`. */
    readonly algorithm?: string;
    readonly algorithmAttributes?: string;
}

/** The attributes of the algorithm `search`. */
const SEARCH_ATTRIBUTES = `
    'initialisation' := 'random-population' {};
    'optimisation-function' := 'problem-function' {};
    'comparator' := 'numeric-comparator' {};
    'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 10; } ];`;

/**
 * @returns The diagnostics of an OL module whose problem `sphere` and algorithm `search` have the parts.
 */
async function diagnosticsOf({
    optimisationFunction = "'unknown-function' {}",
    goals = "minimise data 'x'",
    given = '',
    problemDocumentation = '',
    algorithmDocumentation = '',
    algorithm = "'search'",
    algorithmAttributes = SEARCH_ATTRIBUTES
}: Parts): Promise<string[]> {
    const text = `
        import "definitions" from 'de.evoal.optimisation.core';
        import "definitions" from 'de.x.types';
        import "data" from 'data';
        module 'test' {
            specify problem 'sphere' {
                search for data 'x'
                map with ${optimisationFunction}
                and ${goals}
                ${given}
                ${problemDocumentation}
            }
            configure ${algorithm} for 'sphere' {
                ${algorithmAttributes}
                ${algorithmDocumentation}
            }
        }`;
    const diagnostics = await workspace.write({ 'test.ol': text }).validate('test.ol');

    return diagnostics.map(describeDiagnostic);
}

describe('given the function of a problem', () => {
    test.each([
        "'unknown-function' {}",
        "'problem-function' {}",
        "'sphere-function' {}"
    ])('"%s" has no error', async optimisationFunction => {
        // when
        const diagnostics = await diagnosticsOf({ optimisationFunction });

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        ['plain', 'a type that extends nothing'],
        ['table', "another subtype of 'configuration'"],
        ['writer', 'a statistics writer']
    ])("'%s' does not extend 'optimisation-function', since it is %s", async type => {
        // when
        const diagnostics = await diagnosticsOf({ optimisationFunction: `'${type}' {}` });

        // then
        expect(diagnostics).toEqual([
            `error: The optimisation function of problem 'sphere' has the type '${type}', which does not extend `
            + "'optimisation-function'."
        ]);
    });

    test('a type that links to nothing has only the error of its link', async () => {
        // when
        const diagnostics = await diagnosticsOf({ optimisationFunction: "'missing' {}" });

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).not.toContain('optimisation-function');
    });
});

describe('given the distance of a target goal', () => {
    test.each([
        'distance {}',
        "'squared-distance' {}",
        "'scaled-distance' {}"
    ])('"%s" has no error', async distance => {
        // when
        const diagnostics = await diagnosticsOf({ goals: `optimise data 'x' towards 1.0 with ${distance}` });

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        ['plain', 'a type that extends nothing'],
        ['unknown-function', "another subtype of 'configuration'"]
    ])("'%s' does not extend 'target-distance', since it is %s", async type => {
        // when
        const diagnostics = await diagnosticsOf({ goals: `optimise data 'x' towards target with '${type}' {}` });

        // then
        expect(diagnostics).toEqual([
            `error: The distance of the target of 'x' has the type '${type}', which does not extend `
            + "'target-distance'."
        ]);
    });

    test('each target goal has its own error', async () => {
        // given: a comparator of three fitness components
        const algorithmAttributes = `
            'initialisation' := 'random-population' {};
            'optimisation-function' := 'problem-function' {};
            'comparator' := 'hierarchical-comparator' { order := [data 'x', data 'y', data 'z']; };
            'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 10; } ];`;

        // when
        const diagnostics = await diagnosticsOf({
            goals: "optimise data 'x' towards 1.0 with 'plain' {}, optimise data 'y' towards 2.0 with distance {}, "
                   + "optimise data 'z' towards 3.0 with 'table' {}",
            algorithmAttributes
        });

        // then
        expect(diagnostics).toEqual([
            "error: The distance of the target of 'x' has the type 'plain', which does not extend 'target-distance'.",
            "error: The distance of the target of 'z' has the type 'table', which does not extend 'target-distance'."
        ]);
    });

    test('a type that links to nothing has only the error of its link', async () => {
        // when
        const diagnostics = await diagnosticsOf({ goals: "optimise data 'x' towards 1.0 with 'missing' {}" });

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).not.toContain('target-distance');
    });
});

describe('given the data of a problem', () => {
    test.each(['', "given 'table' {}", "given 'regression' {}"])('"%s" has no error', async given => {
        // when
        const diagnostics = await diagnosticsOf({ given });

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        ['plain', 'a type that extends nothing'],
        ['unknown-function', "another subtype of 'configuration'"]
    ])("'%s' does not extend 'problem-data', since it is %s", async type => {
        // when
        const diagnostics = await diagnosticsOf({ given: `given '${type}' {}` });

        // then
        expect(diagnostics).toEqual([
            `error: The data of problem 'sphere' has the type '${type}', which does not extend 'problem-data'.`
        ]);
    });

    test('a type that links to nothing has only the error of its link', async () => {
        // when
        const diagnostics = await diagnosticsOf({ given: "given 'missing' {}" });

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).not.toContain('problem-data');
    });
});

describe('given the statistics writers of a problem or an algorithm', () => {
    const validDocumentations = [
        'document := [];',
        "document := ['writer' {}];",
        "document := ['candidates-per-iteration' {}, 'metrics-per-iteration' {}, 'writer' {}];"
    ];

    // each in one list only, since a run may list most writer types of EvoAl only once (statistics-writer-checks)
    test.each(['problemDocumentation', 'algorithmDocumentation'].flatMap(
        part => validDocumentations.map(documentation => [part, documentation])
    ))('in %s %s has no error', async (part, documentation) => {
        // when
        const diagnostics = await diagnosticsOf({ [part]: documentation });

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        ['problemDocumentation', "problem 'sphere'"],
        ['algorithmDocumentation', "the algorithm 'search'"]
    ])('in %s an instance of another type is an error', async (part, owner) => {
        // when
        const diagnostics = await diagnosticsOf({ [part]: "document := ['writer' {}, 'unknown-function' {}];" });

        // then
        expect(diagnostics).toEqual([
            `error: The documentation of ${owner} may only contain statistics writers, but 'unknown-function' does `
            + "not extend 'statistics-writer'."
        ]);
    });

    test.each([
        '1.0',
        '"memory-model"',
        "'constant-writers'",
        "data 'x'",
        "['writer' {}]"
    ])('%s is an error, since it is no instance', async value => {
        // when
        const diagnostics = await diagnosticsOf({ problemDocumentation: `document := [${value}];` });

        // then
        expect(diagnostics).toEqual([
            `error: The documentation of problem 'sphere' may only contain statistics writers, but contains '${value}'.`
        ]);
    });

    test.each(['problemDocumentation', 'algorithmDocumentation'] as const)(
        'a constant with one writer is allowed in the %s, also through another constant', async part => {
            // when
            const diagnostics = await diagnosticsOf({ [part]: "document := ['constant-writer', 'other-name'];" });

            // then
            expect(diagnostics).toEqual([]);
        });

    test('a constant with another instance is an error', async () => {
        // when
        const diagnostics = await diagnosticsOf({ problemDocumentation: "document := ['constant-plain'];" });

        // then
        expect(diagnostics).toEqual([
            "error: In the constant 'constant-plain': The documentation of problem 'sphere' may only contain "
            + "statistics writers, but 'plain' does not extend 'statistics-writer'."
        ]);
    });

    test('a type that links to nothing has only the error of its link', async () => {
        // when
        const diagnostics = await diagnosticsOf({ problemDocumentation: "document := ['missing' {}];" });

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).not.toContain('statistics writers');
    });
});

describe('given the type of an algorithm', () => {
    test("a subtype of 'algorithm' has no error", async () => {
        // when
        const diagnostics = await diagnosticsOf({});

        // then
        expect(diagnostics).toEqual([]);
    });

    test("a direct subtype of 'configuration' has no error, as in Java", async () => {
        // when
        const diagnostics = await diagnosticsOf({ algorithm: "'configured'", algorithmAttributes: '' });

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        ['plain', 'a type that extends nothing'],
        ['special', 'a subtype of a type that extends nothing']
    ])("'%s' does not extend 'configuration', since it is %s", async type => {
        // when
        const diagnostics = await diagnosticsOf({ algorithm: `'${type}'`, algorithmAttributes: '' });

        // then
        expect(diagnostics).toEqual([
            `error: The algorithm for problem 'sphere' has the type '${type}', which does not extend 'configuration'.`
        ]);
    });

    test('an algorithm for a problem that links to nothing names no problem', async () => {
        // given
        const text = `
            import "definitions" from 'de.x.types';
            module 'unbound' {
                configure 'plain' for 'missing' {}
            }`;

        // when
        const diagnostics = await workspace.write({ 'unbound.ol': text }).validate('unbound.ol');

        // then
        expect(diagnostics.map(describeDiagnostic)).toContain(
            "error: The algorithm has the type 'plain', which does not extend 'configuration'."
        );
    });

    test('a type that links to nothing has only the error of its link', async () => {
        // when
        const diagnostics = await diagnosticsOf({ algorithm: "'missing'", algorithmAttributes: '' });

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).not.toContain("extend 'configuration'");
    });
});
