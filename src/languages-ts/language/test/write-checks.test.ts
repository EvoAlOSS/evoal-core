import { beforeAll, describe, expect, test } from 'vitest';

import { coreDefinitions } from './core-definitions.js';
import { describeDiagnostic, Workspace } from './workspace.js';

const CORE = 'core/de.evoal.core.main';

const GENERATOR = 'plugins/de.evoal.generator.main';

/** The DL files of EvoAl with the split, a step that writes the data, and the data. */
const MODULES = {
    'de/evoal/core/base.dl': coreDefinitions(CORE, 'de/evoal/core/base.dl'),
    'de/evoal/core/constraints.dl': coreDefinitions(CORE, 'de/evoal/core/constraints.dl'),
    'de/evoal/pipeline/base.dl': coreDefinitions(GENERATOR, 'de/evoal/pipeline/base.dl'),
    'de/evoal/pipeline/io.dl': coreDefinitions(GENERATOR, 'de/evoal/pipeline/io.dl'),
    'de/evoal/pipeline/split.dl': coreDefinitions(GENERATOR, 'de/evoal/pipeline/split.dl'),
    'types.dl': `
        import "definitions" from 'de.evoal.pipeline.base';
        module 'types' {
            type 'traces' extends Source {}
            type 'no-scheme' extends configuration { groups : optional data; }
            const real 'half' := 0.5;
        }`,
    'data.ddl': `
        module 'data' {
            data:
                real data 'x';
                string data 'trace';
                string data 'label';
                string data 'other';
        }`
};

/** The pipeline of the generators, which writes all data but `'other'`. */
const PIPELINE = `
    pipeline 'p' [
        step {
            component 'traces' {}
            writes [data 'x', data 'trace', data 'label'];
        }
    ]`;

let workspace: Workspace;

beforeAll(() => {
    workspace = new Workspace().write(MODULES);
});

/**
 * @returns The diagnostics of a generator with the pipeline `'p'` and the statements.
 */
async function generatorDiagnostics(statements: string, pipelines = PIPELINE): Promise<string[]> {
    const text = `
        import "definitions" from 'de.evoal.pipeline.base';
        import "definitions" from 'de.evoal.pipeline.io';
        import "definitions" from 'de.evoal.pipeline.split';
        import "definitions" from 'types';
        import "data" from 'data';
        module 'test' {
            ${pipelines}
            begin
                ${statements}
            end
        }`;
    const diagnostics = await workspace.write({ 'test.generator': text }).validate('test.generator');

    return diagnostics.map(describeDiagnostic);
}

/**
 * @returns A split of all samples into the targets with the scheme.
 */
function split(targets: string, scheme = "'random-split' {}"): string {
    return `write all samples from executing ['p'] split with ${scheme} into ${targets};`;
}

describe('given the files of a split', () => {
    test.each([
        split('"a.csv" with 0.8, "b.csv" with 0.2'),
        split('"a.csv" with 1/3, "b.csv" with 1/3, "c.csv" with 1/3'),
        split('"a.csv" with \'half\', "b.csv" with 1 - \'half\''),
        "for s in [0.5, 0.7] begin " + split('"a.csv" with s, "b.csv" with 1 - s') + ' end',
        "write 10 samples from executing ['p'] split with 'random-split' { strata := data 'label'; } "
        + 'into "a.csv" with 0.5, "b.csv" with 0.5;',
        split('"a.csv" with 0.5, "b.csv" with 0.5', "'ordered-split' { groups := data 'trace'; }")
    ])('%s has no diagnostic', async statement => {
        // when
        const diagnostics = await generatorDiagnostics(statement);

        // then
        expect(diagnostics).toEqual([]);
    });

    test('a single file is an error', async () => {
        // when
        const diagnostics = await generatorDiagnostics(split('"a.csv" with 1.0'));

        // then
        expect(diagnostics).toEqual([
            "error: A split needs at least two files, but 'write all samples ... into \"a.csv\"' has 1."
        ]);
    });

    test('a file that an earlier one names is an error', async () => {
        // when
        const diagnostics = await generatorDiagnostics(split('"a.csv" with 0.5, "a.csv" with 0.5'));

        // then
        expect(diagnostics).toEqual([
            "error: The files 1 and 2 of 'write all samples ... into \"a.csv\", \"a.csv\"' are both \"a.csv\". "
            + 'Every target needs a file of its own.'
        ]);
    });
});

describe('given the number of samples of a split', () => {
    test('a negative number is an error', async () => {
        // when
        const diagnostics = await generatorDiagnostics(
            "write 0 - 1 samples from executing ['p'] split with 'random-split' {} "
            + 'into "a.csv" with 0.5, "b.csv" with 0.5;');

        // then
        expect(diagnostics).toEqual([
            "error: The number of samples of 'write ... into \"a.csv\", \"b.csv\"' has to be a whole number from 0 "
            + "to 2147483647, but it is '-1'."
        ]);
    });
});

describe('given the shares of a split', () => {
    test('shares that do not add up to 1 are an error', async () => {
        // when
        const diagnostics = await generatorDiagnostics(split('"a.csv" with 0.5, "b.csv" with 0.4'));

        // then
        expect(diagnostics).toEqual([
            "error: The shares of 'write all samples ... into \"a.csv\", \"b.csv\"' add up to 0.9, "
            + 'but they have to add up to 1.'
        ]);
    });

    test('a sum within the tolerance is no error', async () => {
        // when
        const diagnostics = await generatorDiagnostics(split('"a.csv" with 0.1, "b.csv" with 0.2, "c.csv" with 0.7'));

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([['0', '0'], ['1.5', '1.5'], ['0 - 0.5', '-0.5']])('%s is no share', async (share, value) => {
        // when
        const diagnostics = await generatorDiagnostics(split(`"a.csv" with ${share}, "b.csv" with 0.5`));

        // then
        expect(diagnostics).toEqual([
            `error: The share of "a.csv" in 'write all samples ... into "a.csv", "b.csv"' has to be a number in `
            + `(0, 1], but it is '${value}'.`
        ]);
    });

    test('a share is a real', async () => {
        // when
        const diagnostics = await generatorDiagnostics(split('"a.csv" with "half", "b.csv" with 0.5'));

        // then
        expect(diagnostics).toEqual([
            'error: The share of "a.csv" expects a real, but the value is the string "half".'
        ]);
    });

    test('a share of a loop variable is checked in the run', async () => {
        // when
        const diagnostics = await generatorDiagnostics(
            'for s in [0.5, 0.6] begin ' + split('"a.csv" with s, "b.csv" with 0.5') + ' end');

        // then
        expect(diagnostics).toEqual([]);
    });
});

describe('given the scheme of a split', () => {
    test('a type that is no split scheme is an error', async () => {
        // when
        const diagnostics = await generatorDiagnostics(split('"a.csv" with 0.5, "b.csv" with 0.5', "'no-scheme' {}"));

        // then
        expect(diagnostics).toEqual([
            "error: The scheme of 'write all samples ... into \"a.csv\", \"b.csv\"' has to be an instance of "
            + "'split-scheme', but 'no-scheme' is no split scheme."
        ]);
    });

    test.each(["'random-split'", "'ordered-split'"])('%s with groups needs all samples', async scheme => {
        // when
        const diagnostics = await generatorDiagnostics(
            `write 10 samples from executing ['p'] split with ${scheme} { groups := data 'trace'; } `
            + 'into "a.csv" with 0.5, "b.csv" with 0.5;');

        // then
        expect(diagnostics).toEqual([
            `error: ${scheme} with 'groups' needs 'write all samples': 'write n samples' stops after n rows, `
            + 'which can divide the last group.'
        ]);
    });

    test('groups and strata of the same data are an error', async () => {
        // when
        const diagnostics = await generatorDiagnostics(split('"a.csv" with 0.5, "b.csv" with 0.5',
                                                             "'random-split' { groups := data 'trace'; "
                                                             + "strata := data 'trace'; }"));

        // then
        expect(diagnostics).toEqual([
            "error: 'groups' and 'strata' of 'random-split' name the same data 'trace'."
        ]);
    });

    test('data that no step reads or writes is an error', async () => {
        // when
        const diagnostics = await generatorDiagnostics(split('"a.csv" with 0.5, "b.csv" with 0.5',
                                                             "'random-split' { strata := data 'other'; }"));

        // then
        expect(diagnostics).toEqual([
            "error: The data 'other' of 'strata' is read or written by no step of the pipelines of 'write', so its "
            + 'rows have no value of it.'
        ]);
    });

    test('data that only a pipeline that the write does not run writes is an error', async () => {
        // given
        const pipelines = `${PIPELINE}
            pipeline 'others' [
                step {
                    component 'traces' {}
                    writes [data 'other'];
                }
            ]`;

        // when
        const inOther = await generatorDiagnostics(split('"a.csv" with 0.5, "b.csv" with 0.5',
                                                         "'random-split' { strata := data 'other'; }"), pipelines);
        const inBoth = await generatorDiagnostics(
            "write all samples from executing ['p', 'others'] split with 'random-split' { strata := data 'other'; } "
            + 'into "a.csv" with 0.5, "b.csv" with 0.5;', pipelines);

        // then
        expect(inOther).toEqual([
            "error: The data 'other' of 'strata' is read or written by no step of the pipelines of 'write', so its "
            + 'rows have no value of it.'
        ]);
        expect(inBoth).toEqual([]);
    });

    test('data of a pipeline that a pipeline of the write includes has no error', async () => {
        // given
        const pipelines = `${PIPELINE}
            pipeline 'others' [
                step {
                    component 'traces' {}
                    writes [data 'other'];
                }
            ]
            pipeline 'both' [ pipeline 'p' pipeline 'others' ]`;

        // when
        const diagnostics = await generatorDiagnostics(
            "write all samples from executing ['both'] split with 'random-split' { strata := data 'other'; } "
            + 'into "a.csv" with 0.5, "b.csv" with 0.5;', pipelines);

        // then
        expect(diagnostics).toEqual([]);
    });

    test("'ordered-split' has no strata", async () => {
        // when
        const diagnostics = await generatorDiagnostics(split('"a.csv" with 0.5, "b.csv" with 0.5',
                                                             "'ordered-split' { strata := data 'label'; }"));

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toMatch(/^error: .*'strata'/);
    });

    test('real data cannot be strata', async () => {
        // when
        const diagnostics = await generatorDiagnostics(split('"a.csv" with 0.5, "b.csv" with 0.5',
                                                             "'random-split' { strata := data 'x'; }"));

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toMatch(/^error: .*'x'/);
    });
});

describe('given a step that writes its rows into several files', () => {
    /**
     * @returns A pipeline that writes the data into the targets with the scheme.
     */
    function writer(targets: string, scheme = "'random-split' { groups := data 'trace'; }"): string {
        return `
            pipeline 'p' [
                step {
                    component 'traces' {}
                    writes [data 'x', data 'trace'];
                }
                step {
                    component 'split-writer' {
                        targets := [${targets}];
                        scheme := ${scheme};
                    }
                    reads [data 'x', data 'trace'];
                }
            ]`;
    }

    test('targets with shares that add up to 1 have no diagnostic', async () => {
        // when
        const diagnostics = await generatorDiagnostics("execute('p');", writer(
            "'split-target' { filename := \"a.csv\"; share := 0.7; }, "
            + "'split-target' { filename := \"b.csv\"; share := 0.3; }"));

        // then
        expect(diagnostics).toEqual([]);
    });

    test('two targets with the same file are an error', async () => {
        // when
        const diagnostics = await generatorDiagnostics("execute('p');", writer(
            "'split-target' { filename := \"a.csv\"; share := 0.5; }, "
            + "'split-target' { filename := \"a.csv\"; share := 0.5; }"));

        // then
        expect(diagnostics).toEqual([
            "error: The targets 1 and 2 of 'split-writer' are both \"a.csv\". Every target needs a file of its own."
        ]);
    });

    test('shares that do not add up to 1 are an error', async () => {
        // when
        const diagnostics = await generatorDiagnostics("execute('p');", writer(
            "'split-target' { filename := \"a.csv\"; share := 0.5; }, "
            + "'split-target' { filename := \"b.csv\"; share := 0.6; }"));

        // then
        expect(diagnostics).toEqual([
            "error: The shares of the targets of 'split-writer' add up to 1.1, but they have to add up to 1."
        ]);
    });

    test('a single target is an error', async () => {
        // when
        const diagnostics = await generatorDiagnostics("execute('p');", writer(
            "'split-target' { filename := \"a.csv\"; share := 1.0; }"));

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toMatch(/^error: .*targets/);
    });

    test('data of the scheme that the step does not read is an error', async () => {
        // when
        const diagnostics = await generatorDiagnostics("execute('p');", writer(
            "'split-target' { filename := \"a.csv\"; share := 0.5; }, "
            + "'split-target' { filename := \"b.csv\"; share := 0.5; }",
            "'random-split' { groups := data 'label'; }"));

        // then
        expect(diagnostics).toEqual([
            "error: The data 'label' of 'groups' is not read by the step 'split-writer'. Add it to its reads."
        ]);
    });
});
