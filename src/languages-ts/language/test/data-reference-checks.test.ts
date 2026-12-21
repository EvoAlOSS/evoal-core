import { beforeEach, describe, expect, test } from 'vitest';

import { CONSTRAINTS, coreDefinitions } from './core-definitions.js';
import { describeDiagnostic, Workspace } from './workspace.js';

/** The DL files of EvoAl that the types, the problem and the algorithm use. */
const CORE_FILES = {
    ...CONSTRAINTS,
    'de/evoal/core/base.dl': coreDefinitions('core/de.evoal.core.main', 'de/evoal/core/base.dl'),
    'de/evoal/optimisation/core.dl': coreDefinitions('plugins/de.evoal.optimisation.api',
                                                     'de/evoal/optimisation/core.dl')
};

/** The imports of a file of types. */
const IMPORTS = `
    import "definitions" from 'de.evoal.core.base';
    import "definitions" from 'de.evoal.core.constraints';
    import "definitions" from 'de.evoal.optimisation.core';`;

/** An attribute that refers to a signal. */
const SIGNAL = "@OneOf { values := 'x-problem'.signals; } signal : data;";

let workspace: Workspace;

beforeEach(() => {
    workspace = new Workspace().write(CORE_FILES);
});

describe('given an annotation on an attribute', () => {
    /**
     * @returns The diagnostics of a DL module whose type `comparison` has the attributes.
     */
    async function diagnosticsOf(attributes: string, definitions = ''): Promise<string[]> {
        workspace.write({
            'test.dl': `${IMPORTS}
                module 'test' {
                    const real limit := 1.0;
                    type 'x-problem' extends 'problem-data' {
                        signals : array data;
                        time : data;
                        size : integer;
                    }
                    type other { list : array data; single : data; }
                    ${definitions}
                    type comparison { ${attributes} }
                }`
        });
        const diagnostics = await workspace.validate('test.dl');

        return diagnostics.map(describeDiagnostic);
    }

    test.each([
        SIGNAL,
        "@OneOf { values := 'x-problem'.signals; } signal : optional data;",
        `${SIGNAL} @WithinBoundariesOf { feature := self.signal; } threshold : real;`,
        `${SIGNAL} @WithinBoundariesOf { feature := self.signal; } threshold : optional integer;`,
        `@WithinBoundariesOf { feature := self.signal; } threshold : real; ${SIGNAL}`,
        "@WithinBoundariesOf { feature := 'x-problem'.time; } times : array real;"
    ])('"%s" has no error', async attributes => {
        // when
        const diagnostics = await diagnosticsOf(attributes);

        // then
        expect(diagnostics).toEqual([]);
    });

    test('an inherited reference can give the boundaries', async () => {
        // when
        const diagnostics = await diagnosticsOf('', `
            type base { ${SIGNAL} }
            type derived extends base { @WithinBoundariesOf { feature := self.signal; } threshold : real; }`);

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each(['array data', 'real', 'string', 'instance other'])(
        '@OneOf is not allowed on the type %s', async type => {
            // when
            const diagnostics = await diagnosticsOf(`@OneOf { values := 'x-problem'.signals; } signal : ${type};`);

            // then
            expect(diagnostics).toEqual([
                "error: @OneOf is only allowed on an attribute of the type data, which 'signal' is not."
            ]);
        });

    test.each(['data', 'string', 'boolean', 'array data', 'array array real'])(
        '@WithinBoundariesOf is not allowed on the type %s', async type => {
            // when
            const diagnostics = await diagnosticsOf(
                `@WithinBoundariesOf { feature := 'x-problem'.time; } threshold : ${type};`);

            // then
            expect(diagnostics).toEqual([
                'error: @WithinBoundariesOf is only allowed on an attribute of the type integer or real, or on an '
                + "array of them, which 'threshold' is not."
            ]);
        });

    test.each([
        ['self.signal', 'self.signal'],
        ['limit', 'limit'],
        ['1', '1']
    ])("'values' cannot be %s", async (expression, text) => {
        // when
        const diagnostics = await diagnosticsOf(`@OneOf { values := ${expression}; } signal : data;`);

        // then
        expect(diagnostics).toContain(
            "error: 'values' of @OneOf has to name an attribute of the data of the problem, e.g. "
            + `'my-problem'.signals, but is '${text}'.`);
        expect(diagnostics).toHaveLength(1);
    });

    test('a sum has only the error of its types', async () => {
        // when
        const diagnostics = await diagnosticsOf("@OneOf { values := 'x-problem'.signals + 1; } signal : data;");

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toContain("The operator '+' expects a number");
    });

    test.each(['limit', '1.0', '-1.0', 'self.signal + 1'])("'feature' cannot be %s", async expression => {
        // when
        const diagnostics = await diagnosticsOf(
            `${SIGNAL} @WithinBoundariesOf { feature := ${expression}; } threshold : real;`);

        // then
        expect(diagnostics).toContain(
            "error: 'feature' of @WithinBoundariesOf has to name an attribute of the data of the problem, e.g. "
            + `'my-problem'.time, or of the same object, e.g. self.signal, but is '${expression}'.`);
        expect(diagnostics).toHaveLength(1);
    });

    test("'feature' cannot name an attribute of another object", async () => {
        // when
        const diagnostics = await diagnosticsOf(
            'inner : instance other; @WithinBoundariesOf { feature := self.inner.single; } threshold : real;');

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toContain("but is 'self.inner.single'.");
    });

    test.each([
        ["@OneOf { values := other.list; } signal : data;",
         "'values' of @OneOf names 'list' of 'other', which does not extend 'problem-data'."],
        ["@OneOf { values := 'x-problem'.time; } signal : data;",
         "'values' of @OneOf needs an attribute of the type array data, which 'time' is not."],
        ["@WithinBoundariesOf { feature := other.single; } threshold : real;",
         "'feature' of @WithinBoundariesOf names 'single' of 'other', which does not extend 'problem-data'."],
        ["@WithinBoundariesOf { feature := 'x-problem'.signals; } threshold : real;",
         "'feature' of @WithinBoundariesOf needs an attribute of the type data, which 'signals' is not."],
        ["@WithinBoundariesOf { feature := 'x-problem'.size; } threshold : real;",
         "'feature' of @WithinBoundariesOf needs an attribute of the type data, which 'size' is not."],
        ['plain : data; @WithinBoundariesOf { feature := self.plain; } threshold : real;',
         "'feature' of @WithinBoundariesOf needs an attribute of the type data with @OneOf, which 'plain' is not."],
        ['@WithinBoundariesOf { feature := self.threshold; } threshold : real;',
         "'feature' of @WithinBoundariesOf needs an attribute of the type data with @OneOf, which 'threshold' is not."],
        ["@OneOf { values := 'x-problem'.signals; } signal : optional data; "
         + '@WithinBoundariesOf { feature := self.signal; } threshold : real;',
         "'feature' of @WithinBoundariesOf names the optional attribute 'signal', but without data there are no "
         + 'boundaries.'],
        [`@OneOf { values := 'x-problem'.signals; } ${SIGNAL}`,
         "The attribute 'signal' has several @OneOf, but can have only one."]
    ])('"%s" names an attribute that does not fit', async (attributes, message) => {
        // when
        const diagnostics = await diagnosticsOf(attributes);

        // then
        expect(diagnostics).toEqual([`error: ${message}`]);
    });

    test.each([
        "@OneOf { values := 'x-problem'.missing; } signal : data;",
        '@WithinBoundariesOf { feature := self.missing; } threshold : real;',
        '@WithinBoundariesOf { feature := self.missing + 1; } threshold : real;'
    ])('"%s" has only the error of the name that does not link', async attributes => {
        // when
        const diagnostics = await diagnosticsOf(attributes);

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toContain('Could not resolve');
    });
});

describe('given an annotation in a wrong place', () => {
    const PROBLEM = "type 'x-problem' extends 'problem-data' { signals : array data; time : data; }";

    test.each([
        ['OneOf', "@OneOf { values := 'x-problem'.signals; } type plain {}"],
        ['WithinBoundariesOf', "@WithinBoundariesOf { feature := 'x-problem'.time; } type plain {}"],
        ['OneOf', "@OneOf { values := 'x-problem'.signals; } nominal enum colour ( red );"],
        ['WithinBoundariesOf', "def void f(@WithinBoundariesOf { feature := 'x-problem'.time; } real p);"]
    ])('@%s is an error in "%s"', async (name, definition) => {
        // when
        workspace.write({ 'test.dl': `${IMPORTS} module 'test' { ${PROBLEM} ${definition} }` });
        const diagnostics = await workspace.validate('test.dl');

        // then
        const messages = diagnostics.map(describeDiagnostic)
                                    .filter(message => !message.includes('Could not resolve'));
        expect(messages).toEqual([`error: @${name} is only allowed on an attribute of a type.`]);
    });

    test.each([
        ['OneOf', "@OneOf { values := 'x-problem'.signals; }"],
        ['WithinBoundariesOf', "@WithinBoundariesOf { feature := 'x-problem'.time; }"]
    ])('@%s is an error on data of a DDL file', async (name, annotation) => {
        // when
        workspace.write({
            'types.dl': `${IMPORTS} module 'types' { ${PROBLEM} }`,
            'test.ddl': `${IMPORTS}
                import "definitions" from 'types';
                module 'test' { data: ${annotation} real data x; }`
        });
        const diagnostics = await workspace.validate('test.ddl');

        // then
        const messages = diagnostics.map(describeDiagnostic)
                                    .filter(message => !message.includes('Could not resolve'));
        expect(messages).toEqual([`error: @${name} is only allowed on an attribute of a type.`]);
    });
});

describe('given an attribute of the type data that names no data', () => {
    /** The error of the single data of the type `comparison`. */
    const WITHOUT_ONE_OF = "error: 'comparison.signal' has the type data without @OneOf, which names the data that it "
                           + 'can refer to.';

    /** The error of the list of data of the type `comparison`. */
    const LIST = "error: 'comparison.signals' is an array of data, and only a single attribute can refer to data of "
                 + 'the problem with @OneOf.';

    /** The problem without data, which searches for a formula. */
    const PROBLEM = `
        specify problem fit {
            search for instance f
            map with 'unknown-function' {}
            and minimise data cost
        }`;

    /** The algorithm of the problem. */
    const ALGORITHM = `
        configure 'search' for fit {
            initialisation := 'random-population' {};
            'optimisation-function' := 'problem-function' {};
            comparator := 'numeric-comparator' {};
            'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 10; } ];
        }`;

    /**
     * Writes the types and the data. A formula is a `not` with another formula.
     *
     * @param definitions Further types of the file.
     */
    function writeTypes(definitions: string): void {
        workspace.write({
            'types.dl': `${IMPORTS}
                module 'types' {
                    type 'x-problem' extends 'problem-data' { signals : array data; time : data; }
                    type 'search' extends algorithm {}
                    abstract type formula {}
                    type not extends formula { inner : instance formula; }
                    ${definitions}
                }`,
            'data.ddl': `
                import "definitions" from 'types';
                module 'data' { data: data f of instance formula; real data cost; }`
        });
    }

    /**
     * @returns The diagnostics of an OL module with the problem and the algorithm.
     */
    async function diagnosticsOf(definitions: string, problem = PROBLEM): Promise<string[]> {
        writeTypes(definitions);
        workspace.write({
            'test.ol': `
                import "definitions" from 'de.evoal.optimisation.core';
                import "definitions" from 'types';
                import "data" from 'data';
                module 'test' { ${problem} ${ALGORITHM} }`
        });
        const diagnostics = await workspace.validate('test.ol');

        return diagnostics.map(describeDiagnostic);
    }

    test.each([
        ['type comparison extends formula { signal : data; }', WITHOUT_ONE_OF],
        ['type comparison extends formula { signal : optional data; }', WITHOUT_ONE_OF],
        ['@Literature { keys := []; } type comparison extends formula { signal : data; }', WITHOUT_ONE_OF],
        ['type comparison extends formula { signals : array data; }', LIST],
        ['type comparison extends formula { signals : optional array data; }', LIST],
        ['type window extends formula { parts : array instance comparison; } type comparison { signal : data; }',
         WITHOUT_ONE_OF],
        ['abstract type comparison extends formula { signal : data; } type less extends comparison {} '
         + 'type greater extends comparison {}', WITHOUT_ONE_OF]
    ])('"%s" is an error of the problem', async (definitions, message) => {
        // when
        const diagnostics = await diagnosticsOf(definitions);

        // then
        expect(diagnostics).toEqual([message]);
    });

    test('the error is at the name of the problem', async () => {
        // given
        writeTypes('type comparison extends formula { signal : data; }');
        workspace.write({
            'test.ol': `import "definitions" from 'de.evoal.optimisation.core';
                import "definitions" from 'types';
                import "data" from 'data';
                module 'test' {
                    ${PROBLEM.trim().replace('fit', 'named')}
                }`
        });

        // when
        const [diagnostic] = await workspace.validate('test.ol');

        // then
        const { start, end } = diagnostic!.range;
        expect([start.line, end.character - start.character]).toEqual([4, 'named'.length]);
    });

    test.each([
        'type unrelated { signal : data; signals : array data; }',
        "type 'y-problem' extends 'problem-data' { signal : data; signals : array data; }",
        'type comparison extends formula { threshold : real; label : string; numbers : array real; }'
    ])('"%s" is allowed', async definitions => {
        // when
        const diagnostics = await diagnosticsOf(definitions);

        // then
        expect(diagnostics).toEqual([]);
    });

    test('a problem that searches for no model has no error', async () => {
        // when
        const diagnostics = await diagnosticsOf('type comparison extends formula { signal : data; }',
                                                PROBLEM.replace('instance f', 'data cost'));

        // then
        expect(diagnostics.filter(message => message.includes('@OneOf'))).toEqual([]);
    });

    test.each([
        "@OneOf { values := 'x-problem'.missing; } signal : data;",
        '@Missing {} signal : data;',
        "@OneOf { values := 'x-problem'.time; } signal : data;",
        "@OneOf { values := 'x-problem'.signals; } signals : array data;",
        "@WithinBoundariesOf { feature := 'x-problem'.time; } signal : data;",
        'signal : data; @WithinBoundariesOf { feature := self.signal; } threshold : real;'
    ])('"%s" has only the error of its annotation', async attributes => {
        // when
        const ofProblem = await diagnosticsOf(`type comparison extends formula { ${attributes} }`);
        const ofTypes = await workspace.validate('types.dl');

        // then
        expect(ofProblem).toEqual([]);
        expect(ofTypes).toHaveLength(1);
    });

    test('a type that only the file of the algorithm imports is an error there', async () => {
        // given
        writeTypes('type comparison extends formula { signal : data; }');
        workspace.write({
            'further.dl': `${IMPORTS}
                import "definitions" from 'types';
                module 'further' { type waiting extends formula { times : array data; } }`,
            'fit.ol': `
                import "definitions" from 'de.evoal.optimisation.core';
                import "definitions" from 'types';
                import "data" from 'data';
                module 'fit' { ${PROBLEM} }`,
            'test.ol': `
                import "definitions" from 'de.evoal.optimisation.core';
                import "definitions" from 'types';
                import "definitions" from 'further';
                import "optimisation" from 'fit';
                module 'test' { ${ALGORITHM} }`
        });

        // when
        const ofProblem = await workspace.validate('fit.ol');
        const ofAlgorithm = await workspace.validate('test.ol');

        // then: the algorithm does not repeat the error of the problem
        expect(ofProblem.map(describeDiagnostic)).toEqual([WITHOUT_ONE_OF]);
        expect(ofAlgorithm.map(describeDiagnostic)).toEqual([
            "error: 'waiting.times' is an array of data, and only a single attribute can refer to data of the problem "
            + 'with @OneOf.'
        ]);
    });
});

describe('given the data of a problem', () => {
    /** The types of the models and of the data of the problem. */
    const TYPES = `${IMPORTS}
        module 'types' {
            type 'x-problem' extends 'problem-data' { signals : array data; time : data; pause : optional data; }
            type 'special-problem' extends 'x-problem' {}
            type 'other-problem' extends 'problem-data' {}
            abstract type formula {}
            type conjunction extends formula {
                @MaximumNumberOfElements { bound := 3; }
                operands : array instance formula;
            }
            type comparison extends formula {
                ${SIGNAL}
                @WithinBoundariesOf { feature := self.signal; }
                @LowerBoundary { boundary := 0; }
                threshold : real;
                @WithinBoundariesOf { feature := 'x-problem'.time; }
                start : integer;
            }
            type unrelated {
                @WithinBoundariesOf { feature := 'x-problem'.pause; }
                value : real;
            }
            type 'with-pause' {
                @WithinBoundariesOf { feature := 'x-problem'.pause; }
                value : real;
            }
            type 'search' extends algorithm {}
        }`;

    /** The data of the problem. */
    const DATA = `
        import "definitions" from 'de.evoal.core.constraints';
        import "definitions" from 'types';
        module 'data' {
            data:
                data f of instance formula;
                data p of instance 'with-pause';
                real data cost;
                @LowerBoundary { boundary := -1; } @UpperBoundary { boundary := 1; } real data x1;
                @LowerBoundary { boundary := 5.5; } @UpperBoundary { boundary := 10; } real data x2;
                @LowerBoundary { boundary := 0.2; } @UpperBoundary { boundary := 0.8; } real data fraction;
                @LowerBoundary { boundary := -3; } @UpperBoundary { boundary := -1; } real data negative;
                @LowerBoundary { boundary := 0; } @UpperBoundary { boundary := 50; } real data time;
                @LowerBoundary { boundary := 3000000000.0; } @UpperBoundary { boundary := 4000000000.0; } real data far;
                @LowerBoundary { boundary := 0; } real data half;
                real data free;
                string data text;
        }`;

    /** Other data with a name that the data of the problem has as well. */
    const OTHER_DATA = `
        import "definitions" from 'de.evoal.core.constraints';
        module 'other' {
            data: @LowerBoundary { boundary := 0; } @UpperBoundary { boundary := 1; } real data x1;
        }`;

    /** The algorithm of the problem. */
    const ALGORITHM = `
        configure 'search' for fit {
            initialisation := 'random-population' {};
            'optimisation-function' := 'problem-function' {};
            comparator := 'numeric-comparator' {};
            'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 10; } ];
        }`;

    /**
     * @param given The data of the problem, e.g. `given 'x-problem' { … }`.
     * @returns The text of the problem `fit`.
     */
    function problemOf(given: string, searched = 'instance f'): string {
        return `specify problem fit {
            search for ${searched}
            map with 'unknown-function' {}
            and minimise data cost
            ${given}
        }`;
    }

    /**
     * @returns The diagnostics of an OL module with the problem and the algorithm.
     */
    async function diagnosticsOf(given: string, searched?: string): Promise<string[]> {
        workspace.write({
            'types.dl': TYPES,
            'data.ddl': DATA,
            'other.ddl': OTHER_DATA,
            'test.ol': `
                import "definitions" from 'de.evoal.optimisation.core';
                import "definitions" from 'types';
                import "data" from 'data';
                import "data" from 'other';
                module 'test' { ${problemOf(given, searched)} ${ALGORITHM} }`
        });
        const diagnostics = await workspace.validate('test.ol');

        return diagnostics.map(describeDiagnostic);
    }

    /**
     * @returns The data of the problem with the signals.
     */
    function givenSignals(signals: string, time = "data 'time'", type = 'x-problem'): string {
        return `given '${type}' { signals := [${signals}]; time := ${time}; }`;
    }

    test.each([
        givenSignals("data 'data'.x1, data x2"),
        givenSignals('data x2'),
        givenSignals('data x2', 'data time', 'special-problem')
    ])('"%s" fits the annotations', async given => {
        // when
        const diagnostics = await diagnosticsOf(given);

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        ['', '@OneOf', 'comparison.signal', "the problem gives no data of the type 'x-problem'"],
        ["given 'other-problem' {}", '@OneOf', 'comparison.signal',
         "the problem gives no data of the type 'x-problem'"],
        [givenSignals(''), '@OneOf', 'comparison.signal', "'signals' of the data of the problem names no data"],
        [givenSignals('data x2, data x2'), '@OneOf', 'comparison.signal',
         "'signals' of the data of the problem names the data 'x2' twice"],
        [givenSignals("data 'data'.x1, data other.x1"), '@OneOf', 'comparison.signal',
         "'signals' of the data of the problem names two data with the name 'x1'"],
        [givenSignals('data x2, data text'), '@WithinBoundariesOf', 'comparison.threshold',
         "the data 'text' is no number"],
        [givenSignals('data x2, data half'), '@WithinBoundariesOf', 'comparison.threshold',
         "the data 'half' has no upper boundary"],
        [givenSignals('data x2', 'data free'), '@WithinBoundariesOf', 'comparison.start',
         "the data 'free' has neither a lower nor an upper boundary"],
        [givenSignals('data x2', 'instance f'), '@WithinBoundariesOf', 'comparison.start',
         "the data 'f' is no number"],
        [givenSignals('data negative'), '@WithinBoundariesOf', 'comparison.threshold',
         "the boundaries of the data 'negative' and of the attribute leave no value for 'comparison.threshold'"],
        [givenSignals('data x2', 'data fraction'), '@WithinBoundariesOf', 'comparison.start',
         "the boundaries of the data 'fraction' and of the attribute leave no value for 'comparison.start'"],
        [givenSignals('data x2', 'data far'), '@WithinBoundariesOf', 'comparison.start',
         "the boundaries of the data 'far' and of the attribute leave no value for 'comparison.start'"]
    ])('"%s" does not fit the annotations', async (given, annotation, attribute, reason) => {
        // when
        const diagnostics = await diagnosticsOf(given);

        // then
        expect(diagnostics).toEqual([`error: ${annotation} of '${attribute}' cannot be used: ${reason}.`]);
    });

    test('an optional attribute that is left out has no data', async () => {
        // when
        const diagnostics = await diagnosticsOf(givenSignals('data x2'), 'instance p');

        // then
        expect(diagnostics).toEqual([
            "error: @WithinBoundariesOf of 'with-pause.value' cannot be used: 'pause' of the data of the problem has "
            + 'no value.'
        ]);
    });

    test('a required attribute that is left out has only the error of the missing value', async () => {
        // when
        const diagnostics = await diagnosticsOf("given 'x-problem' { signals := [data x2]; }");

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).not.toContain('cannot be used');
    });

    test('types that no model contains are not checked', async () => {
        // when
        const diagnostics = await diagnosticsOf('', 'data x1');

        // then
        expect(diagnostics.filter(message => message.includes('cannot be used'))).toEqual([]);
    });

    test('a name that links to nothing has no second error', async () => {
        // when
        const diagnostics = await diagnosticsOf(givenSignals('data x2, data missing'));

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toContain('Could not resolve');
    });

    test('a missing import has no second error', async () => {
        // given
        workspace.write({
            'types.dl': TYPES,
            'data.ddl': DATA,
            'test.ol': `
                import "definitions" from 'de.evoal.optimisation.core';
                import "definitions" from 'types';
                import "definitions" from 'missing';
                import "data" from 'data';
                module 'test' { ${problemOf('')} }`
        });

        // when
        const diagnostics = await workspace.validate('test.ol');

        // then
        expect(diagnostics.map(describeDiagnostic).filter(message => message.includes('cannot be used'))).toEqual([]);
        expect(diagnostics).not.toEqual([]);
    });

    describe('when the algorithm is in a file of its own', () => {
        /** A further type of a formula, which only the file of the algorithm imports. */
        const FURTHER_TYPES = `${IMPORTS}
            import "definitions" from 'types';
            module 'further' {
                type waiting extends formula {
                    @WithinBoundariesOf { feature := 'x-problem'.pause; }
                    duration : real;
                }
            }`;

        /**
         * @returns The diagnostics of the file of the problem and of the one of the algorithm.
         */
        async function diagnosticsOfBoth(given: string): Promise<string[][]> {
            workspace.write({
                'types.dl': TYPES,
                'further.dl': FURTHER_TYPES,
                'data.ddl': DATA,
                'fit.ol': `
                    import "definitions" from 'de.evoal.optimisation.core';
                    import "definitions" from 'types';
                    import "data" from 'data';
                    module 'fit' { ${problemOf(given)} }`,
                'test.ol': `
                    import "definitions" from 'de.evoal.optimisation.core';
                    import "definitions" from 'types';
                    import "definitions" from 'further';
                    import "optimisation" from 'fit';
                    module 'test' { ${ALGORITHM} }`
            });
            const ofProblem = await workspace.validate('fit.ol');
            const ofAlgorithm = await workspace.validate('test.ol');

            return [ofProblem, ofAlgorithm].map(diagnostics => diagnostics.map(describeDiagnostic));
        }

        test('a further type that its file imports is checked there', async () => {
            // when
            const diagnostics = await diagnosticsOfBoth(givenSignals('data x2'));

            // then
            expect(diagnostics).toEqual([
                [],
                ["error: @WithinBoundariesOf of 'waiting.duration' cannot be used: 'pause' of the data of the problem "
                 + 'has no value.']
            ]);
        });

        test('what the problem reports already is not reported again', async () => {
            // when
            const [ofProblem, ofAlgorithm] = await diagnosticsOfBoth('');

            // then
            expect(ofProblem).toHaveLength(1);
            expect(ofAlgorithm).toEqual([]);
        });
    });
});
