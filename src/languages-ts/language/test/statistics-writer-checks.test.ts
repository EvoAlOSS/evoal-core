import { describe, expect, test } from 'vitest';

import { coreDefinitions } from './core-definitions.js';
import { describeDiagnostic, Workspace } from './workspace.js';

const CORE = 'core/de.evoal.core.main';
const OPTIMISATION = 'plugins/de.evoal.optimisation.api';

/** The DL files of EvoAl with the statistics writers, and types and constants of the tests. */
const MODULES = {
    'de/evoal/core/base.dl': coreDefinitions(CORE, 'de/evoal/core/base.dl'),
    'de/evoal/core/constraints.dl': coreDefinitions(CORE, 'de/evoal/core/constraints.dl'),
    'de/evoal/optimisation/core.dl': coreDefinitions(OPTIMISATION, 'de/evoal/optimisation/core.dl'),
    'de/x/types.dl': `
        import "definitions" from 'de.evoal.core.constraints';
        import "definitions" from 'de.evoal.core.base';
        import "definitions" from 'de.evoal.optimisation.core';
        module 'de.x.types' {
            type 'search' extends algorithm {}
            type 'special-memory-model' extends 'memory-model' {}
            @OncePerRun {}
            type 'own-memory-model' extends 'memory-model' {}
            @OncePerRun { per := path "featur"; }
            type 'misspelled-writer' extends 'statistics-writer' { feature : data; }
            @OncePerRun { severity := Severity.warning; }
            type 'mild-writer' extends 'statistics-writer' {}
            type 'free-writer' extends 'statistics-writer' {}
            def instance 'statistics-writer' 'writer-of-the-run'();
            const instance 'statistics-writer' 'shared-memory-model' := 'memory-model' {};
        }`,
    'data.ddl': "module 'data' { data: real data 'x'; real data 'y'; }"
};

/** The attributes of the algorithm `search`. */
const SEARCH_ATTRIBUTES = `
    'initialisation' := 'random-population' {};
    'optimisation-function' := 'problem-function' {};
    'comparator' := 'numeric-comparator' {};
    'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 10; } ];`;

/** The imports of the OL modules. */
const IMPORTS = `
    import "definitions" from 'de.evoal.optimisation.core';
    import "definitions" from 'de.x.types';
    import "data" from 'data';`;

/**
 * @returns The text of a problem `sphere` with the statistics writers, e.g. `document := [];`.
 */
function problem(documentation: string): string {
    return `
        specify problem 'sphere' {
            search for data 'x'
            map with 'unknown-function' {}
            and minimise data 'y'
            ${documentation}
        }`;
}

/**
 * @returns The text of an algorithm for the problem `sphere` with the statistics writers.
 */
function algorithm(documentation: string): string {
    return `
        configure 'search' for 'sphere' {
            ${SEARCH_ATTRIBUTES}
            ${documentation}
        }`;
}

/**
 * Builds the files and validates the file `run.ol`.
 *
 * @returns Each diagnostic of `run.ol` about writers that a run may list only once, with the text at its place, e.g.
 *   `'memory-model' {} error: …`.
 */
async function diagnosticsOf(run: string, files: Record<string, string> = {}): Promise<string[]> {
    const text = `${IMPORTS}\n${run}`;
    const workspace = new Workspace().write(MODULES).write(files).write({ 'run.ol': text });
    const diagnostics = await workspace.validate('run.ol');
    const lines = text.split('\n');

    return diagnostics.filter(diagnostic => /OncePerRun|once per run/.test(describeDiagnostic(diagnostic)))
                      .map(diagnostic => {
                          const { start, end } = diagnostic.range;
                          const place = lines[start.line].substring(start.character, end.character);

                          return `${place} ${describeDiagnostic(diagnostic)}`;
                      });
}

/**
 * @returns The diagnostics of a module with the problem and the algorithm with the writers.
 */
async function diagnosticsOfRun(problemWriters: string, algorithmWriters: string): Promise<string[]> {
    const problemDocumentation = problemWriters === '' ? '' : `document := [${problemWriters}];`;
    const algorithmDocumentation = algorithmWriters === '' ? '' : `document := [${algorithmWriters}];`;

    return diagnosticsOf(`module 'run' { ${problem(problemDocumentation)} ${algorithm(algorithmDocumentation)} }`);
}

/** The message of a second `'memory-model'` after the one of the problem in the same file. */
const AFTER_THE_PROBLEM = "error: 'memory-model' may be listed only once per run: the run lists it already in the "
                          + "documentation of problem 'sphere'.";

describe("given a run with 'memory-model'", () => {
    test('once in the problem and once in the algorithm, the entry of the algorithm is an error', async () => {
        // when
        const diagnostics = await diagnosticsOfRun("'memory-model' {}", "'memory-model' { steps := true; }");

        // then
        expect(diagnostics).toEqual([`'memory-model' { steps := true; } ${AFTER_THE_PROBLEM}`]);
    });

    test('once in an imported problem and once in the algorithm, the message names the file of the problem',
         async () => {
             // given
             const problemFile = `${IMPORTS}\nmodule 'problems' { ${problem("document := ['memory-model' {}];")} }`;
             const run = `import "optimisation" from 'problems';\n`
                         + `module 'run' { ${algorithm("document := ['memory-model' {}];")} }`;

             // when
             const diagnostics = await diagnosticsOf(run, { 'problems.ol': problemFile });

             // then
             expect(diagnostics).toEqual([
                 "'memory-model' {} error: 'memory-model' may be listed only once per run: the run lists it already "
                 + "in the documentation of problem 'sphere' (file problems.ol)."
             ]);
         });

    test('twice in the list of the algorithm, the second entry is an error', async () => {
        // when
        const diagnostics = await diagnosticsOfRun('', "'memory-model' {}, 'memory-model' { steps := true; }");

        // then
        expect(diagnostics).toEqual([
            "'memory-model' { steps := true; } error: 'memory-model' may be listed only once per run: the run lists "
            + 'it already in the documentation of the algorithm.'
        ]);
    });

    test('twice in the list of the problem, the second entry is an error', async () => {
        // when
        const diagnostics = await diagnosticsOfRun("'memory-model' {}, 'memory-model' { steps := true; }", '');

        // then
        expect(diagnostics).toEqual([`'memory-model' { steps := true; } ${AFTER_THE_PROBLEM}`]);
    });

    test('in a constant and in the list, the second one is an error', async () => {
        // when
        const diagnostics = await diagnosticsOfRun("'shared-memory-model'", "'memory-model' {}");

        // then
        expect(diagnostics).toEqual([`'memory-model' {} ${AFTER_THE_PROBLEM}`]);
    });

    test('as a subtype and as the type, the second one is an error that names both types', async () => {
        // when
        const diagnostics = await diagnosticsOfRun("'memory-model' {}", "'special-memory-model' {}");

        // then
        expect(diagnostics).toEqual([
            "'special-memory-model' {} error: 'special-memory-model' is a 'memory-model', which may be listed only "
            + "once per run: the run lists one already in the documentation of problem 'sphere'."
        ]);
    });

    test('twice as a subtype that has the annotation too, the second one is one error', async () => {
        // when
        const diagnostics = await diagnosticsOfRun('', "'own-memory-model' {}, 'own-memory-model' {}");

        // then
        expect(diagnostics).toEqual([
            "'own-memory-model' {} error: 'own-memory-model' may be listed only once per run: the run lists it "
            + 'already in the documentation of the algorithm.'
        ]);
    });

    test('three times, the second and the third entry are errors', async () => {
        // when
        const diagnostics = await diagnosticsOfRun("'memory-model' {}", "'memory-model' {}, 'shared-memory-model'");

        // then
        expect(diagnostics).toEqual([`'memory-model' {} ${AFTER_THE_PROBLEM}`,
                                     `'shared-memory-model' ${AFTER_THE_PROBLEM}`]);
    });

    test('once with an entry that is only known during the run, there is no error', async () => {
        // when
        const diagnostics = await diagnosticsOfRun("'memory-model' {}", "'writer-of-the-run'()");

        // then
        expect(diagnostics).toEqual([]);
    });

    test('in the problem of the module that the algorithm does not configure, it does not count', async () => {
        // given
        const imported = `${IMPORTS}\nmodule 'problems' { ${problem("document := ['memory-model' {}];")} }`;
        const local = problem("document := ['memory-model' {}, 'memory-model' {}];").replace("'sphere'", "'local'");
        const run = `import "optimisation" from 'problems';\n`
                    + `module 'run' { ${local} ${algorithm("document := ['metrics-per-iteration' {}];")} }`;

        // when
        const diagnostics = await diagnosticsOf(run, { 'problems.ol': imported });

        // then
        expect(diagnostics).toEqual([]);
    });

    test('twice in a module with only a problem, there is no error, since the run is that of an algorithm',
         async () => {
             // when
             const diagnostics = await diagnosticsOf(
                 `module 'run' { ${problem("document := ['memory-model' {}, 'memory-model' {}];")} }`);

             // then
             expect(diagnostics).toEqual([]);
         });
});

describe('given a run with other statistics writers', () => {
    test("two 'metrics-per-iteration' are an error", async () => {
        // when
        const diagnostics = await diagnosticsOfRun("'metrics-per-iteration' {}", "'metrics-per-iteration' {}");

        // then
        expect(diagnostics).toEqual([
            "'metrics-per-iteration' {} error: 'metrics-per-iteration' may be listed only once per run: the run "
            + "lists it already in the documentation of problem 'sphere'."
        ]);
    });

    test('writers of different types are no error', async () => {
        // when
        const diagnostics = await diagnosticsOfRun("'memory-model' {}, 'metrics-per-iteration' {}",
                                                   "'candidates-per-iteration' {}, 'best-candidate-so-far' {}");

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        ['none', 'none {}'],
        ['a writer type without @OncePerRun', "'free-writer' {}"]
    ])('%s twice is no error', async (_, writer) => {
        // when
        const diagnostics = await diagnosticsOfRun(writer, writer);

        // then
        expect(diagnostics).toEqual([]);
    });

    test("two 'model-xmi' of different features are no error", async () => {
        // when
        const diagnostics = await diagnosticsOfRun(
            "'model-xmi' { feature := data 'x'; candidates := 'model-candidates'.'all'; }",
            "'model-xmi' { feature := data 'y'; candidates := 'model-candidates'.'all'; }");

        // then
        expect(diagnostics).toEqual([]);
    });

    test("two 'model-xmi' of the same feature are an error", async () => {
        // when
        const diagnostics = await diagnosticsOfRun(
            "'model-xmi' { feature := data 'x'; candidates := 'model-candidates'.'all'; }",
            "'model-xmi' { feature := data 'x'; candidates := 'model-candidates'.'best-so-far'; }");

        // then
        expect(diagnostics).toEqual([
            "'model-xmi' { feature := data 'x'; candidates := 'model-candidates'.'best-so-far'; } error: 'model-xmi' "
            + 'may be listed only once per run for each value of path "feature": the run lists one with the same '
            + "value already in the documentation of problem 'sphere'."
        ]);
    });

    test('two writers whose annotation has a path that names no attribute are no error', async () => {
        // when
        const diagnostics = await diagnosticsOfRun("'misspelled-writer' { feature := data 'x'; }",
                                                   "'misspelled-writer' { feature := data 'y'; }");

        // then
        expect(diagnostics).toEqual([]);
    });

    test('a writer type whose annotation sets a warning is a warning', async () => {
        // when
        const diagnostics = await diagnosticsOfRun("'mild-writer' {}", "'mild-writer' {}");

        // then
        expect(diagnostics).toEqual([
            "'mild-writer' {} warning: 'mild-writer' may be listed only once per run: the run lists it already in the "
            + "documentation of problem 'sphere'."
        ]);
    });
});

describe('given a run whose algorithm configures the problem of another file', () => {
    /**
     * @returns The diagnostics of `run.ol` with an algorithm for the problem of `problems.ol`, each with its writers.
     */
    async function diagnosticsOfImportedRun(problemWriters: string, algorithmWriters: string): Promise<string[]> {
        const problemFile = `${IMPORTS}\nmodule 'problems' { ${problem(`document := [${problemWriters}];`)} }`;
        const algorithmDocumentation = algorithmWriters === '' ? '' : `document := [${algorithmWriters}];`;
        const run = `import "optimisation" from 'problems';\n`
                    + `module 'run' { ${algorithm(algorithmDocumentation)} }`;

        return diagnosticsOf(run, { 'problems.ol': problemFile });
    }

    test("'memory-model' twice in the problem is one error at the reference to the problem", async () => {
        // when
        const diagnostics = await diagnosticsOfImportedRun("'memory-model' {}, 'memory-model' { steps := true; }", '');

        // then
        expect(diagnostics).toEqual([
            "'sphere' error: 'memory-model' may be listed only once per run, but the documentation of problem 'sphere' "
            + '(file problems.ol) lists it 2 times.'
        ]);
    });

    test("'memory-model' twice in the problem and once in the algorithm, only the entry of the algorithm is an error",
         async () => {
             // when
             const diagnostics = await diagnosticsOfImportedRun("'memory-model' {}, 'memory-model' {}",
                                                                "'memory-model' {}");

             // then
             expect(diagnostics).toEqual([
                 "'memory-model' {} error: 'memory-model' may be listed only once per run: the run lists it already "
                 + "in the documentation of problem 'sphere' (file problems.ol)."
             ]);
         });

    test("'memory-model' and a subtype in the problem are one error that counts the writers", async () => {
        // when
        const diagnostics = await diagnosticsOfImportedRun("'memory-model' {}, 'special-memory-model' {}", '');

        // then
        expect(diagnostics).toEqual([
            "'sphere' error: 'memory-model' may be listed only once per run, but the documentation of problem 'sphere' "
            + '(file problems.ol) lists 2 writers of this type or its subtypes.'
        ]);
    });

    test("two 'model-xmi' of different features in the problem are no error", async () => {
        // when
        const diagnostics = await diagnosticsOfImportedRun(
            "'model-xmi' { feature := data 'x'; candidates := 'model-candidates'.'all'; }, "
            + "'model-xmi' { feature := data 'y'; candidates := 'model-candidates'.'all'; }",
            '');

        // then
        expect(diagnostics).toEqual([]);
    });

    test("two 'model-xmi' of the same feature in the problem are one error at the reference to the problem",
         async () => {
             // when
             const diagnostics = await diagnosticsOfImportedRun(
                 "'model-xmi' { feature := data 'x'; candidates := 'model-candidates'.'all'; }, "
                 + "'model-xmi' { feature := data 'x'; candidates := 'model-candidates'.'best-so-far'; }",
                 '');

             // then
             expect(diagnostics).toEqual([
                 "'sphere' error: 'model-xmi' may be listed only once per run for each value of path \"feature\", but "
                 + "the documentation of problem 'sphere' (file problems.ol) lists 2 with the same value."
             ]);
         });

    test('a subtype that has the annotation too twice in the problem is one error at the reference', async () => {
        // when
        const diagnostics = await diagnosticsOfImportedRun("'own-memory-model' {}, 'own-memory-model' {}", '');

        // then
        expect(diagnostics).toEqual([
            "'sphere' error: 'own-memory-model' may be listed only once per run, but the documentation of problem "
            + "'sphere' (file problems.ol) lists it 2 times."
        ]);
    });

    test('a writer type whose annotation sets a warning twice in the problem is a warning at the reference',
         async () => {
             // when
             const diagnostics = await diagnosticsOfImportedRun("'mild-writer' {}, 'mild-writer' {}", '');

             // then
             expect(diagnostics).toEqual([
                 "'sphere' warning: 'mild-writer' may be listed only once per run, but the documentation of problem "
                 + "'sphere' (file problems.ol) lists it 2 times."
             ]);
         });
});

/** The error of an annotation `@OncePerRun` that is not on the DL type of a statistics writer. */
const NOT_ON_A_WRITER = 'error: The annotation @OncePerRun is invalid: it has to be on the DL type of a statistics '
                        + 'writer.';

describe('given @OncePerRun on a DL type', () => {
    /**
     * @returns The diagnostics of a DL module with the declarations about `@OncePerRun`.
     */
    async function annotationDiagnosticsOf(declarations: string): Promise<string[]> {
        const text = `
            import "definitions" from 'de.evoal.core.constraints';
            import "definitions" from 'de.evoal.core.base';
            import "definitions" from 'de.evoal.optimisation.core';
            module 'de.x.writers' { ${declarations} }`;
        const workspace = new Workspace().write(MODULES).write({ 'de/x/writers.dl': text });
        const diagnostics = await workspace.validate('de/x/writers.dl');

        return diagnostics.map(describeDiagnostic);
    }

    test('with and without a path it has no diagnostic', async () => {
        // when
        const diagnostics = await annotationDiagnosticsOf(`
            @OncePerRun {} type 'a' extends 'statistics-writer' {}
            @OncePerRun { per := path "feature"; } type 'b' extends 'statistics-writer' { feature : data; }
            @OncePerRun { per := path "feature"; } type 'c' extends 'b' {}`);

        // then
        expect(diagnostics).toEqual([]);
    });

    test('a path with a syntax error is an error', async () => {
        // when
        const diagnostics = await annotationDiagnosticsOf(
            `@OncePerRun { per := path "feature["; } type 'a' extends 'statistics-writer' { feature : data; }`);

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toMatch(/^error: The annotation @OncePerRun is invalid: /);
    });

    test('a path whose first step names no attribute of the type or of its supertypes is an error', async () => {
        // when
        const diagnostics = await annotationDiagnosticsOf(
            `@OncePerRun { per := path "featur"; } type 'a' extends 'statistics-writer' { feature : data; }`);

        // then
        expect(diagnostics).toEqual([
            "error: The annotation @OncePerRun is invalid: the path of 'per' starts with 'featur', which is no "
            + "attribute of 'a'."
        ]);
    });

    test('on an attribute it is an error', async () => {
        // when
        const diagnostics = await annotationDiagnosticsOf(
            "type 'a' extends 'statistics-writer' { @OncePerRun {} feature : data; }");

        // then
        expect(diagnostics).toContain(NOT_ON_A_WRITER);
    });

    test('on a type that is no statistics writer it is an error', async () => {
        // when
        const diagnostics = await annotationDiagnosticsOf("@OncePerRun {} type 'foo' extends configuration {}");

        // then
        expect(diagnostics).toEqual([NOT_ON_A_WRITER]);
    });
});
