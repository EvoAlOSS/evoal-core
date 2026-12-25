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
        import "definitions" from 'de.evoal.pipeline.split';
        module 'types' {
            type 'traces' extends Source {}
            type 'feature-scheme' extends 'split-scheme' { features : array data; }
            type 'no-scheme' extends configuration { groups : optional data; }
            type 'plain' extends configuration {}
            const real 'half' := 0.5;
        }`,
    'data.ddl': `
        import "definitions" from 'types';
        module 'data' {
            data:
                real data 'x';
                string data 'trace';
                string data 'label';
                string data 'other';
                cardinal real data 'a';
                cardinal real data 'b';
                cardinal real data 'd';
                quotient integer data 'c';
                nominal integer data 'n';
                cardinal string data 's';
                data 'tree' of instance 'plain';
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
 * @returns The text of a generator with the pipeline `'p'` and the statements.
 */
function generatorText(statements: string, pipelines = PIPELINE): string {
    return `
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
}

/**
 * @returns The diagnostics of a generator with the pipeline `'p'` and the statements.
 */
async function generatorDiagnostics(statements: string, pipelines = PIPELINE): Promise<string[]> {
    const text = generatorText(statements, pipelines);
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

describe('given a Kennard-Stone split', () => {
    /** The pipeline of the generators, which writes the data of the features. */
    const POINTS = `
        pipeline 'p' [
            step {
                component 'traces' {}
                writes [data 'a', data 'b', data 'c', data 'n', data 's', data 'x'];
            }
        ]`;

    /**
     * @returns A Kennard-Stone scheme with the features and the distance.
     */
    function kennardStone(features: string, distance = "'standardised-euclidean-distance' {}"): string {
        return `'kennard-stone-split' { features := [${features}]; distance := ${distance}; }`;
    }

    /**
     * @returns The diagnostics of a split of all samples of the pipeline into two files with the scheme.
     */
    async function splitDiagnostics(scheme: string, pipelines = POINTS): Promise<string[]> {
        return generatorDiagnostics(split('"a.csv" with 0.7, "b.csv" with 0.3', scheme), pipelines);
    }

    /**
     * @returns A pipeline whose step 'split-writer' reads the data and divides the rows with the scheme.
     */
    function writer(reads: string, scheme: string, targets = 2): string {
        const share = 1 / targets;
        const list = Array.from({ length: targets },
                                (_, index) => `'split-target' { filename := "${index}.csv"; share := ${share}; }`);

        return `
            pipeline 'p' [
                step {
                    component 'traces' {}
                    writes [data 'a', data 'b', data 'c'];
                }
                step {
                    component 'split-writer' {
                        targets := [${list.join(', ')}];
                        scheme := ${scheme};
                    }
                    reads [${reads}];
                }
            ]`;
    }

    test.each([
        "'euclidean-distance'", "'standardised-euclidean-distance'", "'range-scaled-euclidean-distance'",
        "'mahalanobis-distance'"
    ])('cardinal real and integer features with %s have no diagnostic', async distance => {
        // when
        const diagnostics = await splitDiagnostics(kennardStone("data 'a', data 'b', data 'c'", `${distance} {}`));

        // then
        expect(diagnostics).toEqual([]);
    });

    test('write n samples has no diagnostic', async () => {
        // when
        const diagnostics = await generatorDiagnostics(
            `write 10 samples from executing ['p'] split with ${kennardStone("data 'a', data 'b'")} `
            + 'into "a.csv" with 0.5, "b.csv" with 0.5;', POINTS);

        // then
        expect(diagnostics).toEqual([]);
    });

    test('three files have no diagnostic', async () => {
        // when
        const diagnostics = await generatorDiagnostics(
            split('"a.csv" with 0.6, "b.csv" with 0.2, "c.csv" with 0.2', kennardStone("data 'a', data 'b'")),
            POINTS);

        // then
        expect(diagnostics).toEqual([]);
    });

    test('three targets of a step have no diagnostic', async () => {
        // when
        const diagnostics = await generatorDiagnostics("execute('p');",
                                                       writer("data 'a', data 'b'",
                                                              kennardStone("data 'a', data 'b'"), 3));

        // then
        expect(diagnostics).toEqual([]);
    });

    test('data that no step reads or writes is an error at its element', async () => {
        // given
        const text = generatorText(split('"a.csv" with 0.7, "b.csv" with 0.3', kennardStone("data 'a', data 'd'")),
                                   POINTS);

        // when
        const diagnostics = await workspace.write({ 'test.generator': text }).validate('test.generator');

        // then
        const lines = text.split('\n');
        const line = lines.findIndex(content => content.includes("data 'd'"));
        expect(diagnostics.map(describeDiagnostic)).toEqual([
            "error: The data 'd' of 'features' is read or written by no step of the pipelines of 'write', so "
            + 'its rows have no value of it.'
        ]);
        expect(diagnostics[0].range.start).toEqual({ line, character: lines[line].indexOf("data 'd'") });
    });

    test('data that the step does not read is an error', async () => {
        // when
        const diagnostics = await generatorDiagnostics("execute('p');",
                                                       writer("data 'a', data 'b'",
                                                              kennardStone("data 'a', data 'c'")));

        // then
        expect(diagnostics).toEqual([
            "error: The data 'c' of 'features' is not read by the step 'split-writer'. Add it to its reads."
        ]);
    });

    test('data named twice is an error', async () => {
        // when
        const diagnostics = await splitDiagnostics(kennardStone("data 'a', data 'b', data 'a'"));

        // then
        expect(diagnostics).toEqual([
            "error: 'features' of 'kennard-stone-split' names the data 'a' twice."
        ]);
    });

    test('nominal numeric data is an error', async () => {
        // when
        const diagnostics = await splitDiagnostics(kennardStone("data 'a', data 'n'"));

        // then
        expect(diagnostics).toEqual([
            "error: 'kennard-stone-split' needs data of at least cardinal scale, but 'n' is nominal."
        ]);
    });

    test('data without a scale is an error', async () => {
        // when
        const diagnostics = await splitDiagnostics(kennardStone("data 'x'"));

        // then
        expect(diagnostics).toEqual([
            "error: 'kennard-stone-split' needs data of at least cardinal scale, but 'x' is nominal."
        ]);
    });

    test('cardinal string data is an error', async () => {
        // when
        const diagnostics = await splitDiagnostics(kennardStone("data 'a', data 's'"));

        // then
        expect(diagnostics).toEqual([
            "error: 'kennard-stone-split' needs real or integer data, but 's' is string data."
        ]);
    });

    test('structured data is an error', async () => {
        // given: a write of structured data is an error of its own
        const pipelines = `
            pipeline 'p' [
                step {
                    component 'traces' {}
                    writes [data 'a', data 'tree'];
                }
            ]`;

        // when
        const diagnostics = await splitDiagnostics(kennardStone("data 'a', data 'tree'"), pipelines);

        // then
        expect(diagnostics).toContain("error: 'kennard-stone-split' needs real or integer data, but 'tree' is "
                                      + 'structured data.');
    });

    test('features left out are an error', async () => {
        // when
        const diagnostics = await splitDiagnostics(
            "'kennard-stone-split' { distance := 'euclidean-distance' {}; }");

        // then
        expect(diagnostics).toEqual([
            "error: The attribute 'features' of 'kennard-stone-split' needs a value."
        ]);
    });

    test('no features are an error', async () => {
        // when
        const diagnostics = await splitDiagnostics(kennardStone(''));

        // then
        expect(diagnostics).toEqual([
            "error: 'features' has 0 elements, but needs at least 1."
        ]);
    });

    test('a distance left out is an error', async () => {
        // when
        const diagnostics = await splitDiagnostics("'kennard-stone-split' { features := [data 'a']; }");

        // then
        expect(diagnostics).toEqual([
            "error: The attribute 'distance' of 'kennard-stone-split' needs a value."
        ]);
    });

    test('a scheme in a constant names every data once', async () => {
        // given
        const constant = "const instance 'split-scheme' 'points' := "
                         + `${kennardStone("data 'a', data 'b', data 'a'")};`;

        // when
        const diagnostics = await generatorDiagnostics("execute('p');",
                                                       `${constant} ${writer("data 'a', data 'b'", "'points'")}`);

        // then
        expect(diagnostics).toEqual([
            "error: 'features' of 'kennard-stone-split' names the data 'a' twice."
        ]);
    });

    test('a scheme in a constant is checked against the rows where it is used', async () => {
        // given: the step does not read the data 'c'
        const constant = "const instance 'split-scheme' 'points' := "
                         + `${kennardStone("data 'a', data 'c'")};`;

        // when
        const diagnostics = await generatorDiagnostics("execute('p');",
                                                       `${constant} ${writer("data 'a', data 'b'", "'points'")}`);

        // then
        expect(diagnostics).toEqual([
            "error: In the constant 'points': The data 'c' of 'features' is not read by the step 'split-writer'. "
            + 'Add it to its reads.'
        ]);
    });

    test('groups and strata of a scheme in a constant name different data', async () => {
        // given
        const constant = "const instance 'split-scheme' 'grouped' := "
                         + "'random-split' { groups := data 'c'; strata := data 'c'; };";

        // when
        const diagnostics = await generatorDiagnostics("execute('p');",
                                                       `${constant} ${writer("data 'c'", "'grouped'")}`);

        // then
        expect(diagnostics).toEqual([
            "error: 'groups' and 'strata' of 'random-split' name the same data 'c'."
        ]);
    });
});

describe('given the data attributes of another split scheme', () => {
    test("'features' of another scheme name data that the rows have, each once", async () => {
        // when
        const diagnostics = await generatorDiagnostics(split('"a.csv" with 0.5, "b.csv" with 0.5',
                                                             "'feature-scheme' { features := [data 'other', "
                                                             + "data 'x', data 'x']; }"));

        // then
        expect(diagnostics).toEqual([
            "error: The data 'other' of 'features' is read or written by no step of the pipelines of 'write', so "
            + 'its rows have no value of it.',
            "error: 'features' of 'feature-scheme' names the data 'x' twice."
        ]);
    });
});
