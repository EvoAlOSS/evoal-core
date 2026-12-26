import { readFileSync } from 'node:fs';

import { beforeEach, describe, expect, test } from 'vitest';

import { FILE_NAME_ATTRIBUTES } from '../src/checks/file-name-checks.js';
import { TYPE_CHECKERS } from '../src/checks/index.js';
import { isDefinitionModule } from '../src/generated/ast.js';
import { qualifiedNameOf } from '../src/names.js';
import { coreDefinitions } from './core-definitions.js';
import { describeDiagnostic, Workspace } from './workspace.js';

const CORE = 'core/de.evoal.core.main';
const GENERATOR = 'plugins/de.evoal.generator.main';
const SURROGATE = 'plugins/de.evoal.surrogate.api';

/** The DL files of EvoAl that the steps need, with their folders. */
const DEFINITIONS = [
    [CORE, 'de/evoal/core/base.dl'],
    [CORE, 'de/evoal/core/constraints.dl'],
    [CORE, 'de/evoal/core/math.dl'],
    ['plugins/de.evoal.optimisation.api', 'de/evoal/optimisation/core.dl'],
    [GENERATOR, 'de/evoal/pipeline/base.dl'],
    [GENERATOR, 'de/evoal/pipeline/benchmarks.dl'],
    [GENERATOR, 'de/evoal/pipeline/distributions.dl'],
    [GENERATOR, 'de/evoal/pipeline/io.dl'],
    [GENERATOR, 'de/evoal/pipeline/misc.dl'],
    [GENERATOR, 'de/evoal/pipeline/optimisation.dl'],
    [GENERATOR, 'de/evoal/pipeline/sequences.dl'],
    [GENERATOR, 'de/evoal/pipeline/split.dl'],
    [SURROGATE, 'de/evoal/surrogate/ml.dl'],
    [SURROGATE, 'de/evoal/surrogate/pipeline.dl']
];

const IMPORTS = `
    import "definitions" from 'de.evoal.optimisation.core';
    import "definitions" from 'de.evoal.pipeline.base';
    import "definitions" from 'de.evoal.pipeline.benchmarks';
    import "definitions" from 'de.evoal.pipeline.distributions';
    import "definitions" from 'de.evoal.pipeline.io';
    import "definitions" from 'de.evoal.pipeline.misc';
    import "definitions" from 'de.evoal.pipeline.optimisation';
    import "definitions" from 'de.evoal.pipeline.sequences';
    import "definitions" from 'de.evoal.pipeline.split';
    import "definitions" from 'de.evoal.surrogate.pipeline';
    import "data" from 'data';`;

const DATA = `
    import "definitions" from 'trees';
    module 'data' {
        data:
            data 'tree' of instance 'node';
            quotient integer data 'i';
            quotient integer data 'j';
            quotient integer data 'nodes';
            real data 'x';
            real data 'y';
    }`;

/** The folder of the example that reads the candidates of a search. */
const EXAMPLE = new URL(`../../../evoal/${GENERATOR}/src/main/examples/memory-model-reader/`, import.meta.url);

let workspace: Workspace;

beforeEach(() => {
    const definitions = DEFINITIONS.map(([folder, path]) => [path, coreDefinitions(folder, path)]);
    workspace = new Workspace().write(Object.fromEntries(definitions) as Record<string, string>).write({
        'data.ddl': DATA,
        'trees.dl': "module 'trees' { type 'node' { children : array instance 'node'; } }"
    });
});

/**
 * @returns The diagnostics of a generator module.
 */
async function generatorDiagnostics(pipelines: string, statements: string): Promise<string[]> {
    workspace.write({ 'test.generator': `${IMPORTS} module 'test' { ${pipelines} begin ${statements} end }` });
    const diagnostics = await workspace.validate('test.generator');

    return diagnostics.map(describeDiagnostic);
}

/** The parts of an MLL module that differ between the tests. */
interface LearningModule {
    /** The features of the learning task. */
    readonly inputs?: string;
    readonly outputs?: string;

    /** Further attributes of the learning task. */
    readonly task?: string;

    /** The sections before the model. */
    readonly sections?: string;

    /** The statements of the goodness of fit, `undefined` for a module without the section. */
    readonly goodnessOfFit?: string;

    /** The use cases, empty for a module whose use cases are derived. */
    readonly useCases?: string;

    /** Further imports of the module. */
    readonly imports?: string;
}

/**
 * @returns The diagnostics of an MLL module with the statements as its learning use case. Its steps can name all data,
 *   since all of them are features of the learning task.
 */
async function learningDiagnostics(sections: string, statements: string): Promise<string[]> {
    return moduleDiagnostics({ inputs: "'x', 'i', 'j', 'nodes', 'tree'", sections, useCases: learning(statements) });
}

/**
 * @returns The learning use case with the statements.
 */
function learning(statements: string): string {
    return `use cases specify learning begin ${statements} end; end`;
}

/**
 * @returns The diagnostics of an MLL module.
 */
async function moduleDiagnostics({
    inputs = "'x'",
    outputs = "'y'",
    task = '',
    sections = '',
    goodnessOfFit,
    useCases = '',
    imports = ''
}: LearningModule): Promise<string[]> {
    workspace.write({
        'test.mll': `${IMPORTS}
            ${imports}
            import "definitions" from 'models';
            module 'test' {
                specify learning-task {
                    input features ${inputs}
                    output features ${outputs}
                    learning from [ "data.csv" ]
                    ${task}
                    serialise to "model.pson"
                }
                ${sections}
                specify model 'model' {}
                ${goodnessOfFit === undefined ? '' : `specify gof begin ${goodnessOfFit} end`}
                ${useCases}
            }`,
        'models.dl': "module 'models' { type 'model' {} }"
    });
    const diagnostics = await workspace.validate('test.mll');

    return diagnostics.map(describeDiagnostic);
}

/** The places of a step: each gives the diagnostics of a file that contains the step there. */
const PLACES: readonly (readonly [string, (step: string) => Promise<string[]>])[] = [
    ['a named pipeline', step => generatorDiagnostics(`pipeline 'p' [ ${step} ]`, '')],
    ["'execute([...])'", step => generatorDiagnostics('', `execute([${step}]);`)],
    ['an MLL section', step => learningDiagnostics(`specify validation steps [ ${step} ]`, '')],
    ["'execute([...])' of an MLL file", step => learningDiagnostics('', `execute([${step}]);`)]
];

describe.each(PLACES)("given a step with a 'memory-model-reader' in %s", (_, diagnosticsOf) => {
    /**
     * @param writes The data that the step writes, `undefined` for a step without writes.
     * @returns The step.
     */
    function reader(attributes: string, writes: string | undefined): string {
        const list = writes === undefined ? '' : `writes [${writes}];`;

        return `step {
            component 'memory-model-reader' {
                folder := "memory-model"; candidates := 'model-candidates'.'all'; ${attributes}
            }
            ${list}
        }`;
    }

    test.each([
        ['', "data 'x'"],
        ["iteration := data 'i';", "data 'i', data 'x'"],
        ["iteration := data 'i'; individual := data 'j'; repetition := data 'nodes';",
         "data 'i', data 'j', data 'nodes'"]
    ])('the attributes "%s" fit the writes [%s]', async (attributes, writes) => {
        // when
        const diagnostics = await diagnosticsOf(reader(attributes, writes));

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each(['iteration', 'individual', 'repetition', 'target'])(
        "the data of '%s' has to be written",
        async attribute => {
            // when
            const diagnostics = await diagnosticsOf(reader(`${attribute} := data 'i';`, "data 'x'"));

            // then
            expect(diagnostics).toEqual([
                `error: The data 'i' of '${attribute}' is not written by the step 'memory-model-reader'. Add it to its `
                + 'writes.'
            ]);
        });

    test.each(['iteration', 'individual', 'repetition', 'target'])(
        "the data of '%s' has to be integer data",
        async attribute => {
            // when
            const diagnostics = await diagnosticsOf(reader(`${attribute} := data 'x';`, "data 'x'"));

            // then
            expect(diagnostics).toEqual(["error: 'memory-model-reader' needs integer data, but 'x' is real data."]);
        });

    test('two attributes cannot name the same data', async () => {
        // given
        const attributes = "target := data 'i'; iteration := data 'i'; repetition := data 'j';";

        // when
        const diagnostics = await diagnosticsOf(reader(attributes, "data 'i', data 'j'"));

        // then
        expect(diagnostics).toEqual([
            "error: 'iteration' and 'target' of 'memory-model-reader' name the same data 'i'."
        ]);
    });

    test('a step that writes nothing has one error', async () => {
        // when
        const diagnostics = await diagnosticsOf(reader("iteration := data 'i';", undefined));

        // then
        expect(diagnostics).toEqual([
            "error: 'memory-model-reader' writes the data that it reads from the memory model. Add writes [...] to the "
            + 'step.'
        ]);
    });

    test.each([
        ["iteration := data 'missing';", "data 'x'"],
        ["iteration := data 'i';", "data 'x', data 'missing'"]
    ])('a name that links to nothing in "%s" or [%s] gives no second error', async (attributes, writes) => {
        // when
        const diagnostics = await diagnosticsOf(reader(attributes, writes));

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toContain('Could not resolve');
    });
});

describe.each(PLACES)("given a step with 'tree-measures' in %s", (_, diagnosticsOf) => {
    /**
     * @returns The step. An MLL file needs the quotes of 'model', which is a keyword there.
     */
    function measures(attributes: string, lists: string): string {
        return `step { component 'tree-measures' { 'model' := data 'tree'; ${attributes} } ${lists} }`;
    }

    const reads = "reads [data 'tree'];";

    test.each([
        ["size := data 'i';", `${reads} writes [data 'i'];`],
        ["depth := data 'x';", `${reads} writes [data 'x'];`],
        ["size := data 'i'; depth := data 'j';", `${reads} writes [data 'i', data 'j'];`]
    ])('the attributes "%s" fit "%s"', async (attributes, lists) => {
        // when
        const diagnostics = await diagnosticsOf(measures(attributes, lists));

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        ["size := data 'i';", "writes [data 'i'];",
         ["The data 'tree' of 'model' is not read by the step 'tree-measures'. Add it to its reads."]],
        ["size := data 'i';", reads,
         ["The data 'i' of 'size' is not written by the step 'tree-measures'. Add it to its writes."]],
        ["size := data 'i'; depth := data 'j';", `${reads} writes [data 'i'];`,
         ["The data 'j' of 'depth' is not written by the step 'tree-measures'. Add it to its writes."]],
        ["size := data 'i'; depth := data 'i';", `${reads} writes [data 'i'];`,
         ["'size' and 'depth' of 'tree-measures' name the same data 'i'."]]
    ])('the attributes "%s" do not fit "%s"', async (attributes, lists, problems) => {
        // when
        const diagnostics = await diagnosticsOf(measures(attributes, lists));

        // then
        expect(diagnostics).toEqual(problems.map(problem => `error: ${problem}`));
    });

    test("a step without 'size' and 'depth' is an error", async () => {
        // when
        const diagnostics = await diagnosticsOf(measures('', reads));

        // then
        expect(diagnostics).toEqual([
            "error: 'tree-measures' violates a constraint: neither 'size' nor 'depth' is set."
        ]);
    });

    test("the data of 'size' has to be a number", async () => {
        // when
        const diagnostics = await diagnosticsOf(measures("size := data 'tree';", `${reads} writes [data 'tree'];`));

        // then
        expect(diagnostics).toEqual([
            "error: 'tree-measures' needs real or integer data, but 'tree' is structured data."
        ]);
    });

    test.each([
        ['read', "reads [data 'x'];"],
        ['not read', "reads [data 'tree'];"],
        ['not read, without any reads', '']
    ])("the data of 'model' has to be structured, %s", async (_, lists) => {
        // given
        const step = measures("size := data 'i';", "LISTS writes [data 'i'];")
            .replace("data 'tree'", "data 'x'")
            .replace('LISTS', lists);

        // when
        const diagnostics = await diagnosticsOf(step);

        // then
        expect(diagnostics).toEqual([
            "error: The 'model' of 'tree-measures' has to be structured data, but 'x' is not."
        ]);
    });

    test('a name that links to nothing gives no second error', async () => {
        // when
        const diagnostics = await diagnosticsOf(measures("size := data 'i';", "reads [data 'missing']; "
                                                                             + "writes [data 'i'];"));

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toContain('Could not resolve');
    });
});

/** The end of the messages about structured data in a data file, after the names. */
const NO_MODELS = 'since a data file cannot hold models.';

describe.each(PLACES)("given a step with 'sequence-generator' in %s", (_, diagnosticsOf) => {
    /**
     * @returns The step with the sequences that writes the data.
     */
    function generator(sequences: readonly string[], writes: string): string {
        return `step { component 'sequence-generator' { sequences := [${sequences.join(', ')}]; } writes [${writes}]; }`;
    }

    /**
     * @returns An `'expression-based-sequence'` of the data, by default one that counts up.
     */
    function sequence(data: string, expression = `data '${data}' + 1`): string {
        return `'expression-based-sequence' { variable := data '${data}'; 'expression' := ${expression}; }`;
    }

    test.each([
        ['one sequence of the written data', [sequence('x')], "data 'x'"],
        ['sequences in another order than the writes', [sequence('x'), sequence('y', "data 'x' * 2")],
         "data 'y', data 'x'"],
        ['data written twice with one sequence', [sequence('x')], "data 'x', data 'x'"],
        ['an expression over the data of a later sequence', [sequence('x', "data 'y' + 1"), sequence('y')],
         "data 'x', data 'y'"]
    ])('%s has no error', async (_, sequences, writes) => {
        // when
        const diagnostics = await diagnosticsOf(generator(sequences, writes));

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        ['a written data without a sequence', [sequence('x')], "data 'x', data 'y'",
         "The written data 'y' has no sequence in 'sequence-generator'. Add a sequence whose 'variable' is 'y'."],
        ['a sequence of data that the step does not write', [sequence('x'), sequence('y')], "data 'x'",
         "The data 'y' of sequence 2 is not written by the step 'sequence-generator'. Add it to its writes."],
        ['two sequences of one data', [sequence('x'), sequence('x')], "data 'x'",
         "Sequence 1 and sequence 2 of 'sequence-generator' name the same data 'x'."],
        ['an expression over data of no step', [sequence('x', "data 'y' + 1")], "data 'x'",
         "The 'expression' of sequence 1 names the data 'y', which no sequence of 'sequence-generator' writes. An "
         + 'expression only knows the values of the sequences of its step.']
    ])('%s is an error', async (_, sequences, writes, problem) => {
        // when
        const diagnostics = await diagnosticsOf(generator(sequences, writes));

        // then
        expect(diagnostics).toEqual([`error: ${problem}`]);
    });

    test.each([
        ['the variable', [sequence('missing', '1')], "data 'x'"],
        ['the writes', [sequence('x')], "data 'x', data 'missing'"]
    ])('a name that links to nothing in %s gives no second error', async (_, sequences, writes) => {
        // when
        const diagnostics = await diagnosticsOf(generator(sequences, writes));

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toContain('Could not resolve');
    });
});

describe("given a 'sequence-generator' after a step that writes the data of its expression", () => {
    test('the expression names data of no sequence of its own step, which is an error', async () => {
        // given
        const first = "step { component 'sequence-generator' { sequences := ['expression-based-sequence' { "
                      + "variable := data 'y'; 'expression' := data 'y' + 1; }]; } writes [data 'y']; }";
        const second = "step { component 'sequence-generator' { sequences := ['expression-based-sequence' { "
                       + "variable := data 'x'; 'expression' := data 'y' + 1; }]; } writes [data 'x']; }";

        // when
        const diagnostics = await generatorDiagnostics(`pipeline 'p' [ ${first} ${second} ]`, '');

        // then
        expect(diagnostics).toEqual([
            "error: The 'expression' of sequence 1 names the data 'y', which no sequence of 'sequence-generator' "
            + 'writes. An expression only knows the values of the sequences of its step.'
        ]);
    });
});

describe("given a step with a sequence of a DL type of a test that extends 'sequence-provider'", () => {
    beforeEach(() => {
        workspace.write({
            'counters.dl': `
                import "definitions" from 'de.evoal.pipeline.sequences';
                module 'counters' { type 'counter' extends 'sequence-provider' { increment : real := 1.0; } }`
        });
    });

    /**
     * @returns The diagnostics of a generator module with a step that has a counter of `x` and writes the data.
     */
    async function diagnosticsOf(writes: string): Promise<string[]> {
        const step = `step {
            component 'sequence-generator' { sequences := ['counter' { variable := data 'x'; }]; }
            writes [${writes}];
        }`;
        workspace.write({
            'test.generator': `${IMPORTS}
                import "definitions" from 'counters';
                module 'test' { pipeline 'p' [ ${step} ] begin end }`
        });
        const diagnostics = await workspace.validate('test.generator');

        return diagnostics.map(describeDiagnostic);
    }

    test('its variable is the data of the sequence', async () => {
        // when
        const diagnostics = await diagnosticsOf("data 'x'");

        // then
        expect(diagnostics).toEqual([]);
    });

    test('a written data without a sequence is an error', async () => {
        // when
        const diagnostics = await diagnosticsOf("data 'x', data 'y'");

        // then
        expect(diagnostics).toEqual([
            "error: The written data 'y' has no sequence in 'sequence-generator'. Add a sequence whose 'variable' is "
            + "'y'."
        ]);
    });
});

describe.each(PLACES)("given a step with 'noise-data' in %s", (_, diagnosticsOf) => {
    /** A univariate distribution. */
    const NORMAL = "'normal-distribution' { 'μ' := 0.0; 'σ' := 1.0; }";

    /** A distribution with two values per sample. */
    const PAIR = "'multivariate-normal-distribution' { means := [0.0, 0.0]; covariance := [[1.0, 0.0], [0.0, 1.0]]; }";

    /**
     * @returns The step with the distributions that reads and writes the data.
     */
    function noise(distributions: readonly string[], reads: string, writes: string): string {
        return `step {
            component 'noise-data' { distributions := [${distributions.join(', ')}]; }
            reads [${reads}];
            writes [${writes}];
        }`;
    }

    test.each([
        ['noise in place', [NORMAL], "data 'x'", "data 'x'"],
        ['a noisy copy', [NORMAL], "data 'x'", "data 'y'"],
        ['swapped data', [NORMAL, NORMAL], "data 'x', data 'y'", "data 'y', data 'x'"],
        ['a distribution with two values for two data', [PAIR], "data 'x', data 'y'", "data 'x', data 'y'"]
    ])('%s has no error', async (_, distributions, reads, writes) => {
        // when
        const diagnostics = await diagnosticsOf(noise(distributions, reads, writes));

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        ['more read than written data', [NORMAL], "data 'x', data 'y'", "data 'x'",
         "'noise-data' reads 2 data, but writes 1 data. It adds the i-th noise to the i-th read data and writes the "
         + 'sum into the i-th written data.'],
        ['data read twice', [NORMAL, NORMAL], "data 'x', data 'x'", "data 'x', data 'y'",
         "'noise-data' reads 1 data, but writes 2 data. It adds the i-th noise to the i-th read data and writes the "
         + 'sum into the i-th written data.'],
        ['two values for one data', [PAIR], "data 'x'", "data 'x'",
         "'noise-data' writes 1 data, but its distributions give 2 values per sample."],
        ['integer data', [NORMAL], "data 'i'", "data 'i'", "'noise-data' adds real numbers, but 'i' is no real data."]
    ])('%s is an error', async (_, distributions, reads, writes, problem) => {
        // when
        const diagnostics = await diagnosticsOf(noise(distributions, reads, writes));

        // then
        expect(diagnostics).toEqual([`error: ${problem}`]);
    });

    test('a name that links to nothing gives no second error', async () => {
        // when
        const diagnostics = await diagnosticsOf(noise([NORMAL, NORMAL], "data 'missing'", "data 'x', data 'y'"));

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toContain('Could not resolve');
    });
});

describe.each(PLACES)("given a step with a 'copula-distribution' in %s", (_, diagnosticsOf) => {
    /** The Gaussian copula of two independent marginals. */
    const GAUSSIAN = "'gaussian-copula' { correlation := [[1.0, 0.0], [0.0, 1.0]]; }";

    /**
     * @returns The step that draws `x` and `y` with the copula over a Sobol' sequence with the randomisation.
     */
    function copula(copulaValue: string, randomisation: string): string {
        return `step {
            component 'distribution-based-data' {
                distributions := [
                    'copula-distribution' {
                        copula := ${copulaValue};
                        marginals := [
                            'uniform-distribution' { 'lower' := 0.0; 'upper' := 1.0; },
                            'uniform-distribution' { 'lower' := 0.0; 'upper' := 1.0; }
                        ];
                        points := 'sobol-sequence' {
                            'lower' := [0.0, 0.0];
                            'upper' := [1.0, 1.0];
                            'randomisation' := ${randomisation};
                        };
                    }
                ];
            }
            writes [data 'x', data 'y'];
        }`;
    }

    test("a 'gaussian-copula' over a 'sobol-sequence' with 'no-randomisation' is an error", async () => {
        // when
        const diagnostics = await diagnosticsOf(copula(GAUSSIAN, "'no-randomisation' {}"));

        // then
        expect(diagnostics).toEqual([
            "error: A 'gaussian-copula' cannot take the points of a 'sobol-sequence' with 'no-randomisation': the "
            + 'first point is the origin, whose normal scores are infinite, and the run would stop at the first '
            + "sample. Use 'random-shift'."
        ]);
    });

    test.each([
        ["a 'gaussian-copula' with 'random-shift'", GAUSSIAN, "'random-shift' {}"],
        ["an 'independence-copula' with 'no-randomisation'", "'independence-copula' {}", "'no-randomisation' {}"]
    ])('%s has no error', async (_, copulaValue, randomisation) => {
        // when
        const diagnostics = await diagnosticsOf(copula(copulaValue, randomisation));

        // then
        expect(diagnostics).toEqual([]);
    });
});

describe("given a step with 'noise-data' and distributions of other modules", () => {
    beforeEach(() => {
        workspace.write({
            'colours.ddl': "module 'colours' { types: nominal enum 'colour' ( red, blue ); data: real data 'z'; }",
            'noises.dl': `
                import "definitions" from 'de.evoal.pipeline.distributions';
                module 'noises' { type 'pink-noise' extends distribution { strength : real := 1.0; } }`
        });
    });

    /** A categorical distribution of the literals of an enum. */
    const COLOURS = "'categorical-distribution' { 'values' := ['colour.red', 'colour.blue']; "
                    + "'probabilities' := [0.5, 0.5]; }";

    /**
     * @returns The diagnostics of a generator module with a step that adds the noise of the distribution to `x`.
     */
    async function diagnosticsOf(distribution: string): Promise<string[]> {
        const step = `step {
            component 'noise-data' { distributions := [${distribution}]; }
            reads [data 'x'];
            writes [data 'x'];
        }`;
        workspace.write({
            'test.generator': `${IMPORTS}
                import "data" from 'colours';
                import "definitions" from 'noises';
                module 'test' { pipeline 'p' [ ${step} ] begin end }`
        });
        const diagnostics = await workspace.validate('test.generator');

        return diagnostics.map(describeDiagnostic);
    }

    test.each([
        ['directly', COLOURS],
        ['as a marginal of a copula', `'copula-distribution' {
            copula := 'independence-copula' {};
            marginals := [${COLOURS}];
            points := 'random-points' { 'lower' := [0.0]; 'upper' := [1.0]; };
        }`]
    ])('a distribution of the literals of an enum %s is an error', async (_, distribution) => {
        // when
        const diagnostics = await diagnosticsOf(distribution);

        // then
        expect(diagnostics).toEqual([
            "error: 'noise-data' adds numbers, so its distributions cannot draw the literals of an enum."
        ]);
    });

    test('a distribution of a test DL directly under distribution has unknown values per sample', async () => {
        // when
        const diagnostics = await diagnosticsOf("'pink-noise' {}");

        // then
        expect(diagnostics).toEqual([]);
    });
});

describe.each(PLACES)('given a step with a data file in %s', (_, diagnosticsOf) => {

    test.each([
        ["step { component reader { filename := \"a.csv\"; } writes [data 'i', data 'x']; }"],
        ["step { component writer { filename := \"a.csv\"; } reads [data 'i', data 'x']; }"],
        ["step { component 'csv-writer' { name := \"v\"; filename := \"a.csv\"; } }"],
        ["step { component 'csv-writer' { name := \"v\"; filename := \"a.csv\"; } reads []; writes []; }"],
        ["step { component template { template := \"a.ftl\"; filename := \"a.txt\"; values := [\"v\"]; } }"]
    ])('%s is valid', async step => {
        // when
        const diagnostics = await diagnosticsOf(step);

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        ["step { component reader { filename := \"a.csv\"; } writes [data 'i', data 'tree']; }",
         `error: 'reader' cannot read the structured data [tree], ${NO_MODELS} Remove it from the 'writes' of the `
         + "step. The step 'memory-model-reader' reads the models of a finished run."],
        ["step { component writer { filename := \"a.json\"; } reads [data 'tree', data 'i']; }",
         `error: 'writer' cannot write the structured data [tree], ${NO_MODELS} Remove it from the 'reads' of the `
         + 'step.']
    ])('%s uses structured data', async (step, problem) => {
        // when
        const diagnostics = await diagnosticsOf(step);

        // then
        expect(diagnostics).toEqual([problem]);
    });

    test.each([
        ["step { component writer { filename := \"a.csv\"; } }"],
        ["step { component writer { filename := \"a.csv\"; } reads []; }"]
    ])('%s reads no data', async step => {
        // when
        const diagnostics = await diagnosticsOf(step);

        // then
        expect(diagnostics).toEqual([
            "error: 'writer' writes the features of its 'reads'. Add reads [...] to the step."
        ]);
    });

    const components = [
        ['csv-writer', 'name := "v"; filename := "a.csv";'],
        ['template', 'template := "a.ftl"; filename := "a.txt"; values := ["v"];']
    ];
    const lists = ["reads [data 'x'];", "writes [data 'x'];", "reads [data 'x']; writes [data 'i'];",
                   "reads [data 'tree'];"];
    const steps = components.flatMap(([name, attributes]) => lists.map(list => [name, attributes, list] as const));

    test.each(steps)("'%s' { %s } uses no data, so %s is one error", async (name, attributes, list) => {
        // when
        const diagnostics = await diagnosticsOf(`step { component '${name}' { ${attributes} } ${list} }`);

        // then
        expect(diagnostics).toEqual([
            `error: '${name}' reads and writes no data. Remove its 'reads' and 'writes'.`
        ]);
    });
});

describe("given a step 'writer' in an MLL file", () => {
    const writer = "step { component writer { filename := \"a.csv\"; } reads [data 'x']; }";
    const prediction = "step { component 'model-prediction' {} }";
    const message = "error: The model runs the steps of predicting once per prediction, so 'writer' cannot be one of "
                    + 'them. Remove it.';

    test.each([
        ['the preparation steps of derived predicting', `specify preparation steps [ ${writer} ]`, ''],
        ['the preparation steps that predicting runs', `specify preparation steps [ ${writer} ]`,
         `use cases specify predicting begin pipeline 'preparation' ${prediction} end; end`],
        ['the steps of predicting', '', `use cases specify predicting begin ${writer} ${prediction} end; end`]
    ])('%s is an error', async (_, sections, useCases) => {
        // when
        const diagnostics = await moduleDiagnostics({ sections, useCases });

        // then
        expect(diagnostics).toEqual([message]);
    });

    test('the validation steps that predicting does not run are valid', async () => {
        // when
        const diagnostics = await moduleDiagnostics({ sections: `specify validation steps [ ${writer} ]` });

        // then
        expect(diagnostics).toEqual([]);
    });
});

/**
 * @returns The message of a benchmark whose numbers of data do not fit.
 */
function countsProblem(benchmark: string, counts: string, reads: number, writes: number): string {
    return `error: '${benchmark}' reads ${counts}, but it reads ${reads} and writes ${writes}.`;
}

describe.each(PLACES)('given a step with a benchmark in %s', (_, diagnosticsOf) => {
    /**
     * @returns The step with the benchmark.
     */
    function step(benchmark: string, reads: string, writes: string): string {
        return `step { component ${benchmark} {} reads [${reads}]; writes [${writes}]; }`;
    }

    test.each([
        ['ackley', "data 'x'", "data 'y'"],
        ['ackley', "data 'x', data 'i', data 'j'", "data 'y'"],
        ['forrester', "data 'x'", "data 'y'"],
        ['rastrigin', "data 'x', data 'i'", "data 'y'"],
        ['rosenbrock', "data 'x', data 'i'", "data 'y'"],
        ["'weighted-sphere'", "data 'x'", "data 'y'"],
        ['zdt1', "data 'x', data 'i'", "data 'y', data 'j'"],
        ['zdt2', "data 'x', data 'i', data 'nodes'", "data 'y', data 'j'"]
    ])('%s reading [%s] and writing [%s] has no error', async (benchmark, reads, writes) => {
        // when
        const diagnostics = await diagnosticsOf(step(benchmark, reads, writes));

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        ['ackley', '', "data 'y'", countsProblem('ackley', 'at least 1 data and writes 1 data', 0, 1)],
        ['ackley', "data 'x'", "data 'y', data 'j'",
         countsProblem('ackley', 'at least 1 data and writes 1 data', 1, 2)],
        ['forrester', "data 'x', data 'i'", "data 'y'", countsProblem('forrester', '1 data and writes 1 data', 2, 1)],
        ['forrester', "data 'x'", '', countsProblem('forrester', '1 data and writes 1 data', 1, 0)],
        ['rastrigin', '', "data 'y'", countsProblem('rastrigin', 'at least 1 data and writes 1 data', 0, 1)],
        ['rosenbrock', "data 'x'", "data 'y'", countsProblem('rosenbrock', 'at least 2 data and writes 1 data', 1, 1)],
        ['rosenbrock', "data 'x', data 'x'", "data 'y'",
         countsProblem('rosenbrock', 'at least 2 data and writes 1 data', 1, 1)],
        ["'weighted-sphere'", '', "data 'y'",
         countsProblem('weighted-sphere', 'at least 1 data and writes 1 data', 0, 1)],
        ['zdt1', "data 'x'", "data 'y', data 'j'", countsProblem('zdt1', 'at least 2 data and writes 2 data', 1, 2)],
        ['zdt1', "data 'x', data 'i'", "data 'y'", countsProblem('zdt1', 'at least 2 data and writes 2 data', 2, 1)],
        ['zdt2', "data 'x'", "data 'y', data 'j'", countsProblem('zdt2', 'at least 2 data and writes 2 data', 1, 2)]
    ])('%s reading [%s] and writing [%s] is an error', async (benchmark, reads, writes, problem) => {
        // when
        const diagnostics = await diagnosticsOf(step(benchmark, reads, writes));

        // then
        expect(diagnostics).toEqual([problem]);
    });

    test('a name that links to nothing gives no second error', async () => {
        // when
        const diagnostics = await diagnosticsOf(step('rosenbrock', "data 'missing'", "data 'y'"));

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toContain('Could not resolve');
    });
});

describe("given a benchmark in a 'benchmark-function' of an OL file", () => {
    /**
     * @returns The diagnostics of an OL module whose problem evaluates the benchmark.
     */
    async function searchDiagnostics(benchmark: string, reads: string): Promise<string[]> {
        workspace.write({
            'test.ol': `
                import "definitions" from 'de.evoal.optimisation.core';
                import "definitions" from 'de.evoal.pipeline.benchmarks';
                import "definitions" from 'de.evoal.pipeline.optimisation';
                import "data" from 'data';
                module 'test' {
                    specify problem 'p' {
                        search for ${reads}
                        map with 'benchmark-function' {
                            'benchmarks' := ['benchmark-configuration' {
                                function := ${benchmark} {}; reads := [${reads}]; writes := [data 'y'];
                            }];
                        }
                        and minimise data 'y'
                    }
                }`
        });
        const diagnostics = await workspace.validate('test.ol');

        return diagnostics.map(describeDiagnostic);
    }

    test('the numbers of its data are valid', async () => {
        // when
        const diagnostics = await searchDiagnostics('rosenbrock', "data 'x', data 'i'");

        // then
        expect(diagnostics).toEqual([]);
    });

    test('another number of read data is an error', async () => {
        // when
        const diagnostics = await searchDiagnostics('rosenbrock', "data 'x'");

        // then
        expect(diagnostics).toEqual([countsProblem('rosenbrock', 'at least 2 data and writes 1 data', 1, 1)]);
    });
});

/**
 * @returns The message of a loader with the structured data `tree`.
 */
function loaderProblem(loader: string): string {
    return `error: '${loader}' cannot read the structured data [tree], ${NO_MODELS} Remove it from the input and `
           + 'output features.';
}

describe.each(['training-data-loader', 'test-data-loader'])("given a step with a '%s'", loader => {
    /**
     * @returns The diagnostics of a module whose learning use case executes the loader.
     */
    async function loaderDiagnostics(attributes: string, module: LearningModule): Promise<string[]> {
        const files = loader === 'test-data-loader' ? '\'testing-files\' := ["test.csv"];' : '';
        const step = `step { component '${loader}' { ${attributes} ${files} } writes [data 'x']; }`;

        return moduleDiagnostics({ ...module, useCases: learning(`execute([${step}]);`) });
    }

    test.each([
        ['', {}],
        ["'input-features' := [data 'x']; 'output-features' := [data 'y'];",
         { inputs: "'tree', 'x'", outputs: "'tree', 'y'" }]
    ])('the attributes "%s" without structured data in %o are valid', async (attributes, module) => {
        // when
        const diagnostics = await loaderDiagnostics(attributes, module);

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        ["'input-features' := [data 'x', data 'tree'];", {}],
        ["'output-features' := [data 'tree'];", {}],
        // one message, also for the same data in both
        ["'input-features' := [data 'tree']; 'output-features' := [data 'tree'];", {}],
        // an attribute that is left out has the features of the learning task
        ['', { inputs: "'x', 'tree'" }],
        ["'input-features' := [data 'x'];", { outputs: "'tree'" }]
    ])('the attributes "%s" with structured data in %o are an error', async (attributes, module) => {
        // when
        const diagnostics = await loaderDiagnostics(attributes, module);

        // then
        expect(diagnostics).toEqual([loaderProblem(loader)]);
    });

    test('a name that links to nothing gives no second error', async () => {
        // when
        const diagnostics = await loaderDiagnostics("'input-features' := [data 'missing'];",
                                                    { inputs: "'tree', 'x'" });

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toContain('Could not resolve');
    });
});

describe('given a learning task with structured data', () => {
    const testing = 'testing with [ "test.csv" ]';

    test.each([
        ['learning', { inputs: "'x', 'tree'" }, 'training-data-loader'],
        ['learning', { outputs: "'tree'" }, 'training-data-loader'],
        ['learning and testing', { inputs: "'tree'", outputs: "'tree'", task: testing }, 'training-data-loader'],
        ['testing', { inputs: "'tree'", task: testing, useCases: learning('') }, 'test-data-loader']
    ])('a derived use case for %s cannot read it', async (_, module, loader) => {
        // when
        const diagnostics = await moduleDiagnostics(module);

        // then
        expect(diagnostics).toEqual([loaderProblem(loader)]);
    });

    test.each([
        ['a learning use case', { useCases: learning('') }],
        ['both use cases', {
            task: testing,
            useCases: 'use cases specify learning begin end; specify testing begin end; end'
        }]
    ])('a module with %s decides itself what it reads', async (_, module) => {
        // when
        const diagnostics = await moduleDiagnostics({ inputs: "'tree'", ...module });

        // then
        expect(diagnostics).toEqual([]);
    });
});

describe("given a 'write' in a module with structured data", () => {
    const problem = `error: 'write "a.csv"' writes all data of the module, but cannot write the structured data `
                    + `[tree], ${NO_MODELS} Use 'execute' with a step 'writer' that reads only the other data.`;
    const numbers = "pipeline 'numbers' [ step { component constants { constants := [1.0]; } writes [data 'x']; } ]";
    const step = "step { component 'memory-model-reader' { folder := \"memory-model\"; "
                 + "candidates := 'model-candidates'.'all'; } writes [data 'tree']; }";
    const write = 'write "a.csv" with 1 samples from executing [\'numbers\'];';

    test.each([
        ['another pipeline', `${numbers} pipeline 'models' [ ${step} ]`, write],
        ["'execute([...])'", numbers, `execute([${step}]); ${write}`]
    ])('a step in %s is an error', async (_, pipelines, statements) => {
        // when
        const diagnostics = await generatorDiagnostics(pipelines, statements);

        // then
        expect(diagnostics).toEqual([problem]);
    });

    test("'execute' is valid", async () => {
        // given
        const pipelines = `pipeline 'models' [ ${step} ]`;

        // when
        const diagnostics = await generatorDiagnostics(pipelines, "execute([pipeline 'models']);");

        // then
        expect(diagnostics).toEqual([]);
    });
});

/** The steps whose file names can contain variables, with the name in place of `NAME`. */
const FILE_STEPS = [
    ["step { component reader { filename := NAME; } writes [data 'x']; }"],
    ["step { component writer { filename := NAME; } reads [data 'x']; }"],
    ["step { component template { template := \"${t}.ftl\"; filename := NAME; values := [\"v\"]; } }"],
    ["step { component 'csv-writer' { name := \"v\"; filename := NAME; } }"],
    ["step { component 'memory-model-reader' { folder := NAME; candidates := 'model-candidates'.'all'; } "
     + "writes [data 'x']; }"]
];

/** The end of the message about an unknown variable. */
const UNKNOWN = 'which has no value here. Only the variables of the loops around the statement can be used.';

/**
 * @returns The statement in a loop over the numbers from 0 to 9.
 */
function loop(variable: string, statement: string): string {
    return `for '${variable}' in [0 to 9 increment by 1] begin ${statement} end`;
}

describe("given the file name of a 'write'", () => {
    const pipeline = "pipeline 'p' [ step { component constants { constants := [1.0]; } writes [data 'x']; } ]";

    /**
     * @returns The statement.
     */
    function write(fileName: string): string {
        return `write "${fileName}" with 1 samples from executing ['p'];`;
    }

    test.each([
        write('data.csv'),
        loop('i', write('data-${i}.csv')),
        loop('i', write('data-${i:2}-${i:99}.csv')),
        loop('i', loop('j', write('data-${i}-${j:1}.csv'))),
        // the whole text between the braces comes first
        loop('i:x', write('data-${i:x}-${i:x:2}.csv')),
        `for s in ["a", "b"] begin ${write('data-${s}.csv')} end`,
        // a real number without a fraction counts as a whole number
        `for r in [1.0, 2.0] begin ${write('data-${r:2}.csv')} end`
    ])('%s is valid', async statement => {
        // when
        const diagnostics = await generatorDiagnostics(pipeline, statement);

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        [write('${n}.csv'), ["The file name '${n}.csv' uses the variable 'n', " + UNKNOWN]],
        [write('${}.csv'), ["The file name '${}.csv' uses the variable '', " + UNKNOWN]],
        [loop('i', write('${n:2}.csv')), ["The file name '${n:2}.csv' uses the variable 'n', " + UNKNOWN]],
        // the loop ends before the statement
        [`${loop('i', '')} ${write('${i}.csv')}`, ["The file name '${i}.csv' uses the variable 'i', " + UNKNOWN]],
        // the same problem is reported once, different ones each
        [write('${n}-${n}-${m}.csv'), ["The file name '${n}-${n}-${m}.csv' uses the variable 'n', " + UNKNOWN,
                                       "The file name '${n}-${n}-${m}.csv' uses the variable 'm', " + UNKNOWN]]
    ])('%s uses an unknown variable', async (statement, problems) => {
        // when
        const diagnostics = await generatorDiagnostics(pipeline, statement);

        // then
        expect(diagnostics).toEqual(problems.map(problem => `error: ${problem}`));
    });

    test.each(['', '0', '02', '100', '-2', '2.0', 'two', ' 2'])('"%s" is no number of digits', async digits => {
        // given
        const fileName = `\${i:${digits}}.csv`;

        // when
        const diagnostics = await generatorDiagnostics(pipeline, loop('i', write(fileName)));

        // then
        expect(diagnostics).toEqual([
            `error: The file name '${fileName}' has a wrong number of digits in '\${i:${digits}}'. It has to be a `
            + "whole number from 1 to 99, e.g. '${i:2}'."
        ]);
    });

    test.each(['"a", "b"', 'true, false'])('[%s] has no digits', async values => {
        // given
        const statement = `for v in [${values}] begin ${write('${v:2}.csv')} end`;

        // when
        const diagnostics = await generatorDiagnostics(pipeline, statement);

        // then
        expect(diagnostics).toEqual([
            "error: The file name '${v:2}.csv' needs a whole number that is not negative for '${v:2}', but 'v' is no "
            + 'number.'
        ]);
    });

    test.each([
        ['data', "data 'x', data 'y'"],
        ['instances', "'ordered-split' {}, 'ordered-split' {}"],
        ['arrays', '[1, 2], [3, 4]']
    ])('a variable over %s is an error with and without digits', async (_, values) => {
        // given
        const statement = `for v in [${values}] begin ${write('${v}.csv')} ${write('${v:2}.csv')} end`;

        // when
        const diagnostics = await generatorDiagnostics(pipeline, statement);

        // then
        expect(diagnostics).toEqual(['${v}', '${v:2}'].map(
            name => `error: The file name '${name}.csv' uses 'v', which is no number, string, boolean or enum literal.`
        ));
    });

    test('a variable over the literals of an enum is valid', async () => {
        // given
        const literals = "'model-candidates'.'all', 'model-candidates'.'best-so-far'";
        const statement = `for v in [${literals}] begin ${write('${v}.csv')} end`;

        // when
        const diagnostics = await generatorDiagnostics(pipeline, statement);

        // then
        expect(diagnostics).toEqual([]);
    });

    test('the variable of the inner loop hides the one of the outer loop', async () => {
        // given
        const inner = `for i in ["a", "b"] begin ${write('${i:2}.csv')} end`;

        // when
        const diagnostics = await generatorDiagnostics(pipeline, loop('i', inner));

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toContain("'i' is no number");
    });
});

describe('given the file names of a split', () => {
    const pipeline = "pipeline 'p' [ step { component constants { constants := [1.0]; } writes [data 'x']; } ]";

    /**
     * @returns A split of all rows of the pipeline into the files.
     */
    function split(first: string, second: string): string {
        return `write all samples from executing ['p'] split with 'ordered-split' {} into "${first}" with 0.5, `
               + `"${second}" with 0.5;`;
    }

    /**
     * @returns A step 'split-writer' in 'execute' with the files.
     */
    function splitWriter(first: string, second: string): string {
        return "execute([pipeline 'p', step { component 'split-writer' { targets := ["
               + `'split-target' { filename := "${first}"; share := 0.5; }, `
               + `'split-target' { filename := "${second}"; share := 0.5; }]; scheme := 'ordered-split' {}; } `
               + "reads [data 'x']; }]);";
    }

    test.each([
        loop('i', split('a-${i}.csv', 'b-${i:2}.csv')),
        loop('i', splitWriter('a-${i}.csv', 'b-${i:2}.csv'))
    ])('%s is valid', async statement => {
        // when
        const diagnostics = await generatorDiagnostics(pipeline, statement);

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        split('a.csv', '${n}.csv'),
        splitWriter('a.csv', '${n}.csv')
    ])('an unknown variable in %s is an error', async statement => {
        // when
        const diagnostics = await generatorDiagnostics(pipeline, statement);

        // then
        expect(diagnostics).toEqual([`error: The file name '\${n}.csv' uses the variable 'n', ${UNKNOWN}`]);
    });

    test.each([
        [split('out/A.csv', 'out/./a.csv'),
         'The files 1 and 2 of \'write all samples ... into "out/A.csv", "out/./a.csv"\' are both "out/./a.csv".'],
        [splitWriter('out/A.csv', 'out/x/../a.csv'),
         'The targets 1 and 2 of \'split-writer\' are both "out/x/../a.csv".']
    ])('names of one file that differ only in case are an error in %s', async (statement, problem) => {
        // when
        const diagnostics = await generatorDiagnostics(pipeline, statement);

        // then
        expect(diagnostics).toEqual([`error: ${problem} Every target needs a file of its own.`]);
    });

    test('a split in a module with structured data is an error', async () => {
        // given
        const models = "step { component 'memory-model-reader' { folder := \"memory-model\"; "
                       + "candidates := 'model-candidates'.'all'; } writes [data 'tree']; }";
        const pipelines = `${pipeline} pipeline 'models' [ ${models} ]`;

        // when
        const diagnostics = await generatorDiagnostics(pipelines, split('a.csv', 'b.csv'));

        // then
        expect(diagnostics).toEqual([
            `error: 'write all samples ... into "a.csv", "b.csv"' writes all data of the module, but cannot write the `
            + `structured data [tree], ${NO_MODELS} Use 'execute' with a step 'writer' that reads only the other data.`
        ]);
    });

    test("structured data in the reads of 'split-writer' is an error", async () => {
        // given
        const statement = splitWriter('a.csv', 'b.csv').replace("reads [data 'x']", "reads [data 'x', data 'tree']");

        // when
        const diagnostics = await generatorDiagnostics(pipeline, statement);

        // then
        expect(diagnostics).toEqual([
            `error: 'split-writer' cannot write the structured data [tree], ${NO_MODELS} Remove it from the 'reads' of `
            + 'the step.'
        ]);
    });
});

describe.each(FILE_STEPS)('given the file name of %s', step => {
    test("variables of the loops around 'execute' are known", async () => {
        // given
        const executed = step.replace('NAME', '"${i}-${i:2}"');

        // when
        const diagnostics = await generatorDiagnostics('', loop('i', `execute([${executed}]);`));

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        ['${n}', `uses the variable 'n', ${UNKNOWN}`],
        ['${i:0}', "has a wrong number of digits in '${i:0}'. It has to be a whole number from 1 to 99, e.g. "
                   + "'${i:2}'."],
        ['${s:2}', "needs a whole number that is not negative for '${s:2}', but 's' is no number."]
    ])("%s is an error inside 'execute'", async (fileName, problem) => {
        // given
        const executed = step.replace('NAME', `"${fileName}"`);
        const statement = `for s in ["a", "b"] begin ${loop('i', `execute([${executed}]);`)} end`;

        // when
        const diagnostics = await generatorDiagnostics('', statement);

        // then
        expect(diagnostics).toEqual([`error: The file name '${fileName}' ${problem}`]);
    });

    test("an unknown variable is an error inside 'execute' of an MLL file", async () => {
        // given
        const executed = step.replace('NAME', '"${n}"');

        // when
        const diagnostics = await learningDiagnostics('', `execute([${executed}]);`);

        // then
        expect(diagnostics).toEqual([`error: The file name '\${n}' uses the variable 'n', ${UNKNOWN}`]);
    });

    test("variables of the loops around 'execute' of an MLL file are known", async () => {
        // given
        const executed = step.replace('NAME', '"${i}-${i:2}"');

        // when
        const diagnostics = await learningDiagnostics('', loop('i', `execute([${executed}]);`));

        // then
        expect(diagnostics).toEqual([]);
    });

    test('a named pipeline has no check, since its variables depend on the place that runs it', async () => {
        // given
        const named = step.replace('NAME', '"${n:0}"');

        // when
        const inGenerator = await generatorDiagnostics(`pipeline 'p' [ ${named} ]`,
                                                       loop('n', "execute([pipeline 'p']);"));
        const inSection = await learningDiagnostics(`specify validation steps [ ${named} ]`, '');

        // then
        expect(inGenerator).toEqual([]);
        expect(inSection).toEqual([]);
    });
});

// #405: an MLL file cannot use 'write', so only the steps of 'execute' have file names in 'specify gof'
describe.each([
    ...FILE_STEPS.map(([step]) => `execute([${step}]);`)
])("given the file name of %s in 'specify gof'", statement => {
    /**
     * @param calling The statements of the learning use case after the one that records the training rows.
     */
    async function goodnessOfFitDiagnostics(goodnessOfFit: string, calling: string): Promise<string[]> {
        const recording = "execute([step { component 'assessment-data' { 'data-set' := \"training\"; } }]);";

        return moduleDiagnostics({
            sections: "specify validation steps [ step { component constants { constants := [1.0]; } "
                      + "writes [data 'x']; } ]",
            goodnessOfFit,
            useCases: learning(`${recording} ${calling}`)
        });
    }

    test.each([
        ['${n}-${n:2}', loop('n', "'gof-calculator'();")],
        // the name of the variable of the calling loop contains the colon
        ['${n:x}', loop('n:x', "'gof-calculator'();")],
        // the caller decides, also if it has no loop
        ['${n}', "'gof-calculator'();"]
    ])('%s can be a variable of the caller in "%s"', async (fileName, calling) => {
        // when
        const diagnostics = await goodnessOfFitDiagnostics(statement.replace('NAME', `"${fileName}"`), calling);

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        ['${n:0}', "has a wrong number of digits in '${n:0}'. It has to be a whole number from 1 to 99, e.g. "
                   + "'${n:2}'."],
        ['${s:2}', "needs a whole number that is not negative for '${s:2}', but 's' is no number."]
    ])('%s is an error', async (fileName, problem) => {
        // given
        const goodnessOfFit = `for s in ["a"] begin ${statement.replace('NAME', `"${fileName}"`)} end`;

        // when
        const diagnostics = await goodnessOfFitDiagnostics(goodnessOfFit, loop('n', "'gof-calculator'();"));

        // then
        expect(diagnostics).toEqual([`error: The file name '${fileName}' ${problem}`]);
    });
});

describe("given a call of 'rrse' of ml.dl in 'specify gof'", () => {
    const imports = `
        import "definitions" from 'de.evoal.pipeline.misc';
        import "definitions" from 'de.evoal.surrogate.ml';`;
    const expectsLiteral = "error: The parameter 'mean' of 'rrse' expects a literal of the enum 'reference-mean', but";

    test.each([
        ["'rrse'('reference-mean.assessment');"],
        ["'rrse'('reference-mean.training');"],
        ["'rrse'('reference-mean.assessment'); 'rrse'('reference-mean.training');"]
    ])('%s is valid', async goodnessOfFit => {
        // when
        const diagnostics = await moduleDiagnostics({ imports, goodnessOfFit });

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        ["'rrse'();", "error: 'rrse' expects 1 argument, but gets 0. Missing: 'mean' (one of "
                      + "'reference-mean.assessment', 'reference-mean.training')."],
        ["'rrse'(\"assessment\");", `${expectsLiteral} the value is the string "assessment".`],
        ["'rrse'('row-reaction.drop');", `${expectsLiteral} 'drop' is a literal of 'row-reaction'.`]
    ])('%s is an error', async (goodnessOfFit, message) => {
        // when
        const diagnostics = await moduleDiagnostics({ imports, goodnessOfFit });

        // then
        expect(diagnostics).toEqual([message]);
    });
});

describe.each(PLACES)("given a step with 'limit' in %s", (_, diagnosticsOf) => {
    test("'limit' is an error, since it is internal: only 'write ... with n samples' adds it", async () => {
        // when
        const diagnostics = await diagnosticsOf("step { component 'limit' { count := 5; } reads [data 'x']; }");

        // then
        expect(diagnostics).toEqual([
            "error: The type 'limit' is internal: only EvoAl creates its instances, and a file cannot write one."
        ]);
    });
});

describe('given the bounds that the DL files of the pipeline check before the run', () => {
    /**
     * @returns The diagnostics of a generator module with the step in a pipeline.
     */
    async function diagnosticsOf(step: string): Promise<string[]> {
        workspace.write({
            'de/evoal/pipeline/statistics.dl': coreDefinitions(GENERATOR, 'de/evoal/pipeline/statistics.dl'),
            'bounds.generator': `
                import "definitions" from 'de.evoal.pipeline.base';
                import "definitions" from 'de.evoal.pipeline.distributions';
                import "definitions" from 'de.evoal.pipeline.misc';
                import "definitions" from 'de.evoal.pipeline.sequences';
                import "definitions" from 'de.evoal.pipeline.statistics';
                import "data" from 'data';
                module 'bounds' { pipeline 'p' [ ${step} ] begin end }`
        });
        const diagnostics = await workspace.validate('bounds.generator');

        return diagnostics.map(describeDiagnostic);
    }

    /**
     * @returns A step that writes `x` with the distribution.
     */
    function data(distribution: string): string {
        return `step { component 'distribution-based-data' { distributions := [${distribution}]; } writes [data 'x']; }`;
    }

    test.each([
        ['σ of a normal distribution', data("'normal-distribution' { 'μ' := 0.0; 'σ' := 0.0; }"), "'σ' is 0.0, but must be > 0.0."],
        ['σ of a log-normal distribution', data("'log-normal-distribution' { 'μ' := 0.0; 'σ' := -1.0; }"), "'σ' is -1.0, but must be > 0.0."],
        ['the bounds of a uniform distribution', data("'uniform-distribution' { 'lower' := 1.0; 'upper' := 1.0; }"),
         "'uniform-distribution' violates 'self.'lower' < self.'upper''."],
        ['a weight of a Gaussian mixture', data("'gaussian-mixture-distribution' { 'weights' := [1.5, -0.5]; "
                                               + "'μ' := [0.0, 1.0]; 'σ' := [1.0, 1.0]; }"), "'weights' has the element [1] = -0.5, but must be >= 0.0."],
        ['a σ of a Gaussian mixture', data("'gaussian-mixture-distribution' { 'weights' := [0.5, 0.5]; "
                                          + "'μ' := [0.0, 1.0]; 'σ' := [1.0, 0.0]; }"), "'σ' has the element [1] = 0.0, but must be > 0.0."],
        ['a probability of a categorical distribution',
         "step { component 'distribution-based-data' { distributions := ['categorical-distribution' { "
         + "'values' := [1, 2]; 'probabilities' := [1.5, -0.5]; }]; } writes [data 'i']; }", "'probabilities' has the element [1] = -0.5, but must be >= 0.0."],
        ['the confidence level of correlation-estimation',
         "step { component 'correlation-estimation' { result := \"r\"; 'confidence-level' := 1.0; } "
         + "reads [data 'x', data 'y']; }", "'confidence-level' is 1.0, but must be < 1.0."],
        ['the rejections in a row of a filter',
         "step { component 'condition-filter' { 'condition' := data 'x' < 1.0; "
         + "'maximum-consecutive-rejections' := 0; } reads [data 'x']; }",
         "'maximum-consecutive-rejections' is 0, but must be >= 1."],
        ['the representation of the variable of a sequence',
         "step { component 'sequence-generator' { sequences := ['expression-based-sequence' { "
         + "variable := data 'tree'; 'expression' := 1; }]; } writes [data 'tree']; }", "'expression-based-sequence' needs real or integer data, but 'tree' is structured data."]
    ])('%s is checked', async (_, step, problem) => {
        // when
        const diagnostics = await diagnosticsOf(step);

        // then
        expect(diagnostics).toEqual([`error: ${problem}`]);
    });

    test.each([
        ['a normal distribution', data("'normal-distribution' { 'μ' := 0.0; 'σ' := 1.0; }")],
        ['a uniform distribution', data("'uniform-distribution' { 'lower' := 0.0; 'upper' := 1.0; }")],
        ['a filter that may drop one row in a row',
         "step { component 'condition-filter' { 'condition' := data 'x' < 1.0; "
         + "'maximum-consecutive-rejections' := 1; } reads [data 'x']; }"]
    ])('%s within the bounds has no error', async (_, step) => {
        // when
        const diagnostics = await diagnosticsOf(step);

        // then
        expect(diagnostics).toEqual([]);
    });
});

describe("given a step with 'constraint-validation'", () => {
    /**
     * @param constraints The constraints of the DDL module 'shape' with the data `a`, `b`, `c` and `d`.
     * @param reads The data that the step reads.
     * @returns The diagnostics of a generator module with the step.
     */
    async function diagnosticsOf(constraints: string, reads = "data 'a', data 'b'"): Promise<string[]> {
        workspace.write({
            'de/evoal/optimisation/constraint.dl': coreDefinitions('plugins/de.evoal.optimisation.api',
                                                                   'de/evoal/optimisation/constraint.dl'),
            'shape.ddl': `
                import "definitions" from 'de.evoal.optimisation.constraint';
                module 'shape' {
                    data:
                        real data 'a';
                        real data 'b';
                        real data 'c';
                        real data 'd';
                    constraints:
                        ${constraints}
                }`,
            'other.ddl': `
                import "definitions" from 'de.evoal.optimisation.constraint';
                module 'other' {
                    data:
                        real data 'e';
                    constraints:
                        constraint(data 'e' = 1, "other");
                }`,
            'validation.generator': `
                import "definitions" from 'de.evoal.pipeline.base';
                import "definitions" from 'de.evoal.pipeline.misc';
                import "data" from 'shape';
                import "data" from 'other';
                module 'validation' {
                    pipeline 'p' [
                        step {
                            component 'constraint-validation' { 'maximum-consecutive-rejections' := 10; }
                            reads [${reads}];
                        }
                    ]
                    begin
                    end
                }`
        });
        const diagnostics = await workspace.validate('validation.generator');

        return diagnostics.map(describeDiagnostic);
    }

    test.each([
        ['no constraint', ''],
        ['inequalities of read data', `constraint(data 'a' + data 'b' <= 1, "g"); constraint(data 'a' > 0, "g");`],
        ['a constraint without data', 'constraint(1 < 2, "g");'],
        ['another declaration with unread data', "correlation(data 'a', data 'c', 0.5);"]
    ])('%s has no error', async (_, constraints) => {
        // when
        const diagnostics = await diagnosticsOf(constraints);

        // then
        expect(diagnostics).toEqual([]);
    });

    test('a constraint that compares data that the step does not read is an error', async () => {
        // when
        const diagnostics = await diagnosticsOf(`constraint(data 'a' < 1, "g");
                                                 constraint(data 'd' + data 'a' < data 'c' * data 'd', "g");`);

        // then
        expect(diagnostics).toEqual([
            "error: The constraint 'constraint(data 'd' + data 'a' < data 'c' * data 'd', \"g\")' of the module "
            + "'shape' compares the data ['c', 'd'], which the step does not read."
        ]);
    });

    test('an equality is an error', async () => {
        // when
        const diagnostics = await diagnosticsOf(`constraint(data 'a' < 1, "g");
                                                 constraint(data 'a' = 2 * data 'b', "g");`);

        // then
        expect(diagnostics).toEqual([
            "error: The constraint 'data 'a' = 2 * data 'b'' of the module 'shape' is an equality, which generated "
            + 'data almost never satisfies exactly. Compute the dependent data in a step instead.'
        ]);
    });

    test('an equality with data that the step does not read has only the error of the data', async () => {
        // when
        const diagnostics = await diagnosticsOf(`constraint(data 'a' = data 'c', "g");`);

        // then
        expect(diagnostics).toEqual([
            "error: The constraint 'constraint(data 'a' = data 'c', \"g\")' of the module 'shape' compares the data "
            + "['c'], which the step does not read."
        ]);
    });

    test('each constraint has its error', async () => {
        // when
        const diagnostics = await diagnosticsOf(`constraint(data 'a' = 1, "g"); constraint(data 'c' < 1, "g");
                                                 constraint(data 'b' = 1, "g");`);

        // then
        expect(diagnostics).toEqual([
            "error: The constraint 'data 'a' = 1' of the module 'shape' is an equality, which generated data almost "
            + 'never satisfies exactly. Compute the dependent data in a step instead.',
            "error: The constraint 'constraint(data 'c' < 1, \"g\")' of the module 'shape' compares the data ['c'], "
            + 'which the step does not read.',
            "error: The constraint 'data 'b' = 1' of the module 'shape' is an equality, which generated data almost "
            + 'never satisfies exactly. Compute the dependent data in a step instead.'
        ]);
    });

    test('a constraint that Java cannot compile has only the error of its form in its module', async () => {
        // when
        const diagnostics = await diagnosticsOf(`constraint(data 'a' != 1, "g");
                                                 constraint(data 'a' = 1 = data 'b', "g");`);

        // then
        expect(diagnostics).toEqual([]);
    });

    test('the constraints of a module whose data the step does not read are not checked', async () => {
        // when: 'other' has an equality of the data 'e'
        const diagnostics = await diagnosticsOf('', "data 'a'");

        // then
        expect(diagnostics).toEqual([]);
    });

    test('the constraints of the module of each read data are checked', async () => {
        // when
        const diagnostics = await diagnosticsOf('', "data 'a', data 'e'");

        // then
        expect(diagnostics).toEqual([
            "error: The constraint 'data 'e' = 1' of the module 'other' is an equality, which generated data almost "
            + 'never satisfies exactly. Compute the dependent data in a step instead.'
        ]);
    });

    test('a read that links to nothing leaves the constraints unchecked', async () => {
        // when
        const diagnostics = await diagnosticsOf(`constraint(data 'a' = data 'c', "g");`, "data 'a', data 'missing'");

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).not.toContain('constraint');
    });
});

describe('given the DL types that the checks name', () => {
    /**
     * @returns The names of the attributes of the types of the pipeline modules, by the full names of the types.
     */
    async function attributesOfSteps(): Promise<Map<string, string[]>> {
        const attributes = new Map<string, string[]>();
        const paths = ['de/evoal/pipeline/benchmarks.dl', 'de/evoal/pipeline/distributions.dl',
                       'de/evoal/pipeline/io.dl', 'de/evoal/pipeline/misc.dl', 'de/evoal/pipeline/optimisation.dl',
                       'de/evoal/pipeline/sequences.dl', 'de/evoal/pipeline/split.dl'];
        for(const path of paths) {
            const document = await workspace.build(path);
            const root = document.parseResult.value;
            for(const type of isDefinitionModule(root) ? root.types : []) {
                attributes.set(qualifiedNameOf(type)!, type.attributes.map(({ name }) => name!));
            }
        }

        return attributes;
    }

    test.each([...FILE_NAME_ATTRIBUTES])("%s has the attribute '%s'", async (type, attribute) => {
        // when
        const attributes = await attributesOfSteps();

        // then
        expect(attributes.get(type)).toContain(attribute);
    });

    const pipelineTypes = TYPE_CHECKERS.map(checker => checker.type)
                                       .filter(type => type.startsWith('de.evoal.pipeline.'));

    test.each(pipelineTypes)('%s is a type of EvoAl', async type => {
        // when
        const attributes = await attributesOfSteps();

        // then
        expect([...attributes.keys()]).toContain(type);
    });
});

test('the example that reads the candidates of a search has no diagnostics', async () => {
    // given
    const files = ['expressions.dl', 'measure.generator', 'search.ddl'];
    const texts = files.map(file => [file, readFileSync(new URL(file, EXAMPLE), 'utf-8')]);
    workspace.write(Object.fromEntries(texts) as Record<string, string>);

    // when
    const diagnostics = await workspace.validate('measure.generator');

    // then
    expect(diagnostics.map(describeDiagnostic)).toEqual([]);
});
