import { beforeEach, describe, expect, test } from 'vitest';

import { coreDefinitions } from './core-definitions.js';
import { describeDiagnostic, Workspace } from './workspace.js';

/** The DL files of EvoAl that an MLL file needs, with their folders. */
const DEFINITIONS = [
    ['core/de.evoal.core.main', 'de/evoal/core/base.dl'],
    ['core/de.evoal.core.main', 'de/evoal/core/constraints.dl'],
    ['core/de.evoal.core.main', 'de/evoal/core/math.dl'],
    ['plugins/de.evoal.generator.main', 'de/evoal/pipeline/base.dl'],
    ['plugins/de.evoal.generator.main', 'de/evoal/pipeline/misc.dl'],
    ['plugins/de.evoal.generator.main', 'de/evoal/pipeline/split.dl'],
    ['plugins/de.evoal.surrogate.api', 'de/evoal/surrogate/ml.dl'],
    ['plugins/de.evoal.surrogate.api', 'de/evoal/surrogate/pipeline.dl']
];

const MODELS = `
    import "definitions" from 'de.evoal.surrogate.ml';
    import "definitions" from 'de.evoal.surrogate.pipeline';
    module 'models' {
        type 'model' extends surrogate {}
        type 'plain-step' extends 'preparation-step' {}
        type 'shift' extends 'preparation-step' { offsets : optional array real; mode : optional string; }
        const string 'the-training' := "training";
        const string 'the-test' := "test";
        const array real 'two-values' := [1.0, 2.0];
        const array string 'no-files' := [];
        const string 'folder' := "out.put/";
    }`;

const DATA = `
    module 'data' {
        data:
            quotient real data 'x';
            quotient real data 'x2';
            quotient real data 'y';
            quotient real data 'z';
            quotient integer data 'block';
    }`;

const LOADER = "step { component 'training-data-loader' {} }";
const TEST_LOADER = "step { component 'test-data-loader' {} }";
const RECORDING = "step { component 'assessment-data' { 'data-set' := \"training\"; } }";
const TEST_RECORDING = "step { component 'assessment-data' { 'data-set' := \"test\"; } }";
const LEARNER = "step { component 'model-learner' {} }";
const PREDICTION = "step { component 'model-prediction' {} }";
const VALIDATION = "pipeline 'validation'";
const PREPARATION = "pipeline 'preparation'";
const MIN_MAX = "step { component 'min-max-normalisation' { 'features' := [data 'x']; } }";
const Z_SCORE = "step { component 'z-score-normalisation' { 'features' := [data 'y']; } }";
const GOF = "'gof-calculator'();";
const TESTING_DATA = 'testing with [ "test.csv" ]';

const RUN_PREPARATION = "Write the preparation steps in 'specify preparation steps [...]' and run pipeline "
                        + "'preparation' in both.";
const PREPARED_TWICE = 'so the assessed rows are prepared twice, since the prediction prepares them as well.';
const ASSESS_FIRST = "Run 'assessment-data' before the preparation steps.";
const NAMES_DATA_SET = 'but each scheme names its data set';

/** The parts of an MLL module that differ between the tests. A use case that is missing is derived. */
interface LearningModule {
    /** The constants of the module. */
    readonly constants?: string;

    /** Further attributes of the learning task. */
    readonly task?: string;
    readonly inputs?: string;
    readonly modelFile?: string;
    readonly validation?: string;
    readonly preparation?: string;
    readonly goodnessOfFit?: string;
    readonly learning?: string;
    readonly predicting?: string;
    readonly testing?: string;
    readonly resampling?: string;
}

let workspace: Workspace;

beforeEach(() => {
    const definitions = DEFINITIONS.map(([folder, path]) => [path, coreDefinitions(folder, path)]);
    workspace = new Workspace().write(Object.fromEntries(definitions) as Record<string, string>)
                               .write({ 'data.ddl': DATA, 'models.dl': MODELS });
});

/**
 * @returns `'execute'` with the steps.
 */
function execute(...steps: string[]): string {
    return `'execute'([${steps.join(', ')}]);`;
}

/**
 * @param learning The learning steps.
 * @param assessment The assessment steps.
 * @returns A call of `'resample'`.
 */
function resample(learning: string[],
                  assessment: string[] = [VALIDATION],
                  scheme = "'bootstrap' { 'repetitions' := 5; }"): string {
    return `'resample'(${scheme}, [${learning.join(', ')}], [${assessment.join(', ')}]);`;
}

/**
 * @returns The text of the module.
 */
function textOf(module: LearningModule): string {
    const { task = '', inputs = "'x'", validation, preparation, goodnessOfFit = "'rmse'();" } = module;
    const { constants = '', modelFile = 'model.pson' } = module;
    const useCases = (['learning', 'predicting', 'testing', 'resampling'] as const)
        .filter(name => module[name] !== undefined)
        .map(name => `specify ${name} begin ${module[name]} end;`);

    return `
        import "definitions" from 'de.evoal.pipeline.base';
        import "definitions" from 'de.evoal.pipeline.misc';
        import "definitions" from 'de.evoal.surrogate.ml';
        import "definitions" from 'de.evoal.surrogate.pipeline';
        import "definitions" from 'models';
        import "data" from 'data';
        module 'test' {
            ${constants}
            specify learning-task {
                input features ${inputs}
                output features 'y'
                learning from [ "training.csv" ]
                ${task}
                serialise to "${modelFile}"
            }
            specify validation steps [${validation ?? ''}]
            specify preparation steps [${preparation ?? ''}]
            specify model 'model' {}
            specify gof begin ${goodnessOfFit} end
            use cases ${useCases.join(' ')} end
        }`;
}

/**
 * @returns The diagnostics of the module, each with the text that it marks.
 */
async function marked(module: LearningModule): Promise<[message: string, text: string][]> {
    workspace.write({ 'test.mll': textOf(module) });
    const diagnostics = await workspace.validate('test.mll');
    const document = await workspace.build('test.mll');

    return diagnostics.map(diagnostic => [describeDiagnostic(diagnostic),
                                          document.textDocument.getText(diagnostic.range)]);
}

/**
 * @returns The diagnostics of the module.
 */
async function diagnosticsOf(module: LearningModule): Promise<string[]> {
    const diagnostics = await marked(module);

    return diagnostics.map(([message]) => message);
}

describe('given a module that keeps the rules', () => {
    const withPreparation = { preparation: `${MIN_MAX} ${Z_SCORE}`, task: TESTING_DATA };

    test.each<[string, LearningModule]>([
        ['without use cases', {}],
        ['with preparation and without use cases', withPreparation],
        ['with derived resampling', {
            ...withPreparation, task: "assessing with ['bootstrap' { 'repetitions' := 5; }, "
                                      + "'leave-one-out-cross-validation' {}]"
        }],
        ['with all use cases', {
            ...withPreparation,
            learning: `${execute(LOADER, VALIDATION, RECORDING, PREPARATION, LEARNER)} ${GOF} 'store-model'();`,
            predicting: `${PREPARATION} ${PREDICTION}`,
            testing: `${execute(TEST_LOADER, VALIDATION, TEST_RECORDING)} ${GOF} 'store-model'();`,
            resampling: `${resample([VALIDATION, PREPARATION, LEARNER])} 'store-model'();`
        }],
        ['that executes a pipeline by its name', {
            validation: `${LOADER} ${RECORDING}`, learning: `'execute'('validation'); ${GOF}`
        }],
        ['that prepares rows in an execute without a learner and a recording', {
            ...withPreparation,
            learning: execute(LOADER, PREPARATION) + execute(LOADER, RECORDING, PREPARATION, LEARNER) + GOF
        }],
        ['that learns nothing', { preparation: MIN_MAX, learning: execute(LOADER) }],
        ['whose preparation runs another pipeline', {
            validation: PREPARATION, preparation: VALIDATION, learning: execute(LOADER, PREPARATION, LEARNER)
        }]
    ])('%s has no error', async (_, module) => {
        // when
        const diagnostics = await diagnosticsOf(module);

        // then
        expect(diagnostics).toEqual([]);
    });
});

describe('given the preparation steps of learning and predicting', () => {
    const predictedOnly = `error: Predicting runs the preparation step 'min-max-normalisation', but learning does not `
                          + `before 'model-learner', so the model learns from other data than it predicts from. `
                          + RUN_PREPARATION;
    const learnedOnly = `error: Learning runs the preparation step 'min-max-normalisation' before 'model-learner', but `
                        + `predicting does not, so the model predicts from other data than it learned from. `
                        + RUN_PREPARATION;
    const copies = `error: Learning and predicting run two copies of the preparation step 'min-max-normalisation', but `
                   + `have to run the same step, since the parameters belong to it. ${RUN_PREPARATION}`;
    const order = 'error: Learning and predicting run the same preparation steps, but in another order or not equally '
                  + `often, so the model predicts from other data than it learned from. ${RUN_PREPARATION}`;
    const stated = MIN_MAX.replace('];', "]; minimum := [0.0]; maximum := [1.0];");

    test.each<[string, LearningModule, string, string]>([
        ['a learning use case without preparation',
         { preparation: MIN_MAX, learning: execute(LOADER, LEARNER) }, predictedOnly, 'learning'],
        ['a learning use case without preparation and the written predicting',
         { preparation: MIN_MAX, learning: execute(LOADER, LEARNER), predicting: `${PREPARATION} ${PREDICTION}` },
         predictedOnly, 'learning'],
        ['a learning use case that prepares after learning',
         { preparation: MIN_MAX, learning: execute(LOADER, LEARNER, PREPARATION) }, predictedOnly, 'learning'],
        ['a learning use case that prepares in a separate execute',
         { preparation: MIN_MAX, learning: execute(LOADER, PREPARATION) + execute(LOADER, LEARNER) },
         predictedOnly, 'learning'],
        ['a learning use case with a step of its own',
         { learning: execute(LOADER, MIN_MAX, LEARNER) }, learnedOnly, 'learning'],
        ['a predicting use case without preparation',
         { preparation: MIN_MAX, predicting: PREDICTION }, learnedOnly, 'predicting'],
        ['a predicting use case without preparation and derived resampling',
         { preparation: MIN_MAX, predicting: PREDICTION, task: "assessing with ['leave-one-out-cross-validation' {}]" },
         learnedOnly, 'predicting'],
        ['a predicting use case with a step of its own',
         { predicting: `${MIN_MAX} ${PREDICTION}` }, predictedOnly, 'predicting'],
        ['a copy of the step in learning',
         { preparation: MIN_MAX, learning: execute(LOADER, MIN_MAX, LEARNER) }, copies, 'learning'],
        ['a copy of the step in predicting',
         { preparation: MIN_MAX, predicting: `${MIN_MAX} ${PREDICTION}` }, copies, 'predicting'],
        ['copies in both use cases',
         { learning: execute(LOADER, MIN_MAX, LEARNER), predicting: `${MIN_MAX} ${PREDICTION}` }, copies,
         'predicting'],
        ['a copy with the same stated parameters',
         { preparation: stated, learning: execute(LOADER, stated, LEARNER) }, copies, 'learning'],
        ['preparation that runs twice in learning',
         { preparation: MIN_MAX, learning: execute(LOADER, PREPARATION, PREPARATION, LEARNER) }, order, 'learning'],
        ['preparation in another order', {
            validation: MIN_MAX, preparation: Z_SCORE,
            learning: execute(LOADER, VALIDATION, PREPARATION, LEARNER),
            predicting: `${PREPARATION} ${VALIDATION} ${PREDICTION}`
        }, order, 'predicting']
    ])('%s is an error', async (_, module, message, place) => {
        // when
        const diagnostics = await marked(module);

        // then
        expect(diagnostics).toEqual([[message, place]]);
    });

    test('all missing steps are named', async () => {
        // when
        const [diagnostic] = await diagnosticsOf({
            preparation: `${MIN_MAX} ${Z_SCORE}`, learning: execute(LOADER, LEARNER)
        });

        // then
        expect(diagnostic).toContain("Predicting runs the preparation steps 'min-max-normalisation', "
                                     + "'z-score-normalisation', but learning does not");
    });

    test.each<[string, LearningModule, string, string]>([
        ['resampling without preparation', { preparation: MIN_MAX, resampling: resample([LEARNER]) },
         'Predicting runs the preparation step', 'resampling'],
        ['resampling with a copy', { preparation: MIN_MAX, resampling: resample([MIN_MAX, LEARNER]) },
         'Resampling and predicting run two copies', 'resampling'],
        ['resampling with a step of its own', { resampling: resample([MIN_MAX, LEARNER]) },
         'Resampling runs the preparation step', 'resampling'],
        ['derived resampling that prepares, while learning and predicting do not', {
            preparation: MIN_MAX, learning: execute(LOADER, LEARNER), predicting: PREDICTION,
            task: "assessing with ['leave-one-out-cross-validation' {}]"
        }, 'Resampling runs the preparation step', 'predicting']
    ])('%s is an error', async (_, module, message, place) => {
        // when
        const diagnostics = await marked(module);

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0][0]).toContain(message);
        expect(diagnostics[0][1]).toBe(place);
    });

    test.each([
        ['a step', "step { component 'missing' {} }"],
        ['a pipeline', "pipeline 'missing'"]
    ])('%s that links to nothing has no second error', async (_, element) => {
        // when
        const diagnostics = await diagnosticsOf({
            preparation: MIN_MAX, learning: execute(LOADER, element, LEARNER) + GOF
        });

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toContain('Could not resolve');
    });

    test('an argument of execute without steps has no second error', async () => {
        // when
        const diagnostics = await diagnosticsOf({ preparation: MIN_MAX, learning: `'execute'("validation"); ${GOF}` });

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toContain('is no pipeline or array of steps');
    });
});

describe('given a preparation step before the assessed rows', () => {
    test.each<[string, LearningModule, string, string]>([
        ['the pipeline in learning',
         { preparation: MIN_MAX, learning: execute(LOADER, PREPARATION, RECORDING, LEARNER) },
         `The pipeline 'preparation' runs before 'assessment-data', ${PREPARED_TWICE} ${ASSESS_FIRST}`, PREPARATION],
        ['the pipeline in testing',
         { preparation: MIN_MAX, testing: execute(TEST_LOADER, PREPARATION, TEST_RECORDING) + GOF, task: TESTING_DATA },
         `The pipeline 'preparation' runs before 'assessment-data', ${PREPARED_TWICE} Remove it.`, PREPARATION],
        ['a step in testing',
         { testing: execute(TEST_LOADER, MIN_MAX, TEST_RECORDING) + GOF, task: TESTING_DATA },
         `The preparation step 'min-max-normalisation' runs before 'assessment-data', ${PREPARED_TWICE} Remove it.`,
         "'min-max-normalisation'"],
        // learning, testing and resampling are derived and run it
        ['a step of validation', {
            validation: MIN_MAX,
            task: `${TESTING_DATA} assessing with ['leave-one-out-cross-validation' {}]`
        }, `The preparation step 'min-max-normalisation' runs before 'assessment-data', ${PREPARED_TWICE} Move it to `
           + "'specify preparation steps [...]'.", "'min-max-normalisation'"],
        ['the pipeline in validation', {
            validation: PREPARATION, preparation: MIN_MAX, learning: execute(LOADER, VALIDATION, RECORDING, LEARNER)
        }, `The pipeline 'preparation' runs before 'assessment-data', ${PREPARED_TWICE} ${ASSESS_FIRST}`, PREPARATION],
        ['a pipeline that also records the rows', { preparation: `${MIN_MAX} ${RECORDING}` },
         `The preparation step 'min-max-normalisation' runs before 'assessment-data', ${PREPARED_TWICE} `
         + ASSESS_FIRST, "'min-max-normalisation'"],
        ['the pipeline in the assessment steps of resampling', {
            preparation: MIN_MAX, resampling: resample([PREPARATION, LEARNER], [VALIDATION, PREPARATION])
        }, `The pipeline 'preparation' is one of the assessment steps of 'resample', ${PREPARED_TWICE} Remove it.`,
         PREPARATION],
        ['a step in the assessment steps of resampling', { resampling: resample([LEARNER], [MIN_MAX]) },
         `The preparation step 'min-max-normalisation' is one of the assessment steps of 'resample', ${PREPARED_TWICE} `
         + 'Remove it.', "'min-max-normalisation'"]
    ])('%s is an error', async (_, module, message, text) => {
        // when
        const diagnostics = await marked(module);

        // then
        expect(diagnostics).toEqual([[`error: ${message}`, text]]);
    });

    test('a step of validation is no error if learning and predicting run it and no rows are assessed', async () => {
        // when
        const diagnostics = await diagnosticsOf({
            validation: MIN_MAX,
            learning: execute(LOADER, VALIDATION, LEARNER),
            predicting: `${VALIDATION} ${PREDICTION}`
        });

        // then
        expect(diagnostics).toEqual([]);
    });

    test('two mistakes have two errors', async () => {
        // when
        const diagnostics = await marked({
            preparation: MIN_MAX, task: TESTING_DATA,
            learning: execute(LOADER, RECORDING, LEARNER),
            testing: execute(TEST_LOADER, PREPARATION, TEST_RECORDING)
        });

        // then
        expect(diagnostics.map(([, text]) => text).toSorted()).toEqual(['learning', PREPARATION]);
    });
});

describe("given a use case that calls 'gof-calculator'", () => {
    const learning = "error: 'gof-calculator' assesses the training rows, but no step records them. Add step { "
                     + "component 'assessment-data' { 'data-set' := \"training\"; } } after pipeline 'validation'.";
    const testing = "error: 'gof-calculator' assesses the training rows again, since no step of testing records other "
                    + "rows. Add step { component 'assessment-data' { 'data-set' := \"test\"; } } after pipeline "
                    + "'validation'.";

    test.each<[string, LearningModule, string[]]>([
        ['learning without a recording', { learning: execute(LOADER, LEARNER) + GOF }, [learning]],
        ['learning that records other rows', { learning: execute(LOADER, TEST_RECORDING, LEARNER) + GOF }, [learning]],
        ['learning in a loop', { learning: `for i in [1, 2] begin ${execute(LOADER, LEARNER)} ${GOF} end` },
         [learning]],
        ['testing without a recording', { testing: execute(TEST_LOADER) + GOF, task: TESTING_DATA }, [testing]],
        ['testing that records the training rows',
         { testing: execute(TEST_LOADER, RECORDING) + GOF, task: TESTING_DATA }, [testing]],
        ['testing without steps', { testing: GOF }, [testing]]
    ])('%s is an error', async (_, module, messages) => {
        // when
        const diagnostics = await marked(module);

        // then
        expect(diagnostics).toEqual(messages.map(message => [message, "'gof-calculator'"]));
    });

    const constant = (name: string) => `step { component 'assessment-data' { 'data-set' := ${name}; } }`;

    test.each<[string, LearningModule]>([
        ['the name of the data set is a constant', {
            learning: execute(LOADER, constant("'the-training'"), LEARNER) + GOF,
            testing: execute(TEST_LOADER, constant("'the-test'")) + GOF, task: TESTING_DATA
        }],
        ['the name of the data set is a variable', {
            learning: `for 'set' in ["training"] begin ${execute(LOADER, constant("'set'"), LEARNER)} ${GOF} end`
        }],
        ['the goodness of fit records the rows', {
            goodnessOfFit: `${execute(LOADER, RECORDING)} 'rmse'();`, learning: execute(LOADER, LEARNER) + GOF
        }],
        ['the use cases do not assess', { learning: execute(LOADER, LEARNER), testing: "'store-model'();" }]
    ])('there is no error if %s', async (_, module) => {
        // when
        const diagnostics = await diagnosticsOf(module);

        // then
        expect(diagnostics).toEqual([]);
    });

    test('a constant with the training data is an error in testing', async () => {
        // when
        const diagnostics = await diagnosticsOf({
            testing: execute(TEST_LOADER, constant("'the-training'")) + GOF, task: TESTING_DATA
        });

        // then
        expect(diagnostics).toEqual([testing]);
    });
});

describe('given resampling schemes', () => {
    const K_FOLD = "'k-fold-cross-validation' { 'k' := 5; }";
    const OTHER_K_FOLD = "'k-fold-cross-validation' { 'k' := 10; }";
    const keptOnce = `${NAMES_DATA_SET}, so only the last values are kept. Use each scheme once.`;

    test.each<[string, LearningModule, string, string]>([
        ['a scheme that is stated twice', { task: `assessing with [${K_FOLD}, ${OTHER_K_FOLD}]` },
         `'k-fold-cross-validation' is stated twice, ${NAMES_DATA_SET} and may be stated once. Remove one of them.`,
         OTHER_K_FOLD],
        ['a scheme in two calls',
         { resampling: resample([LEARNER], [], K_FOLD) + resample([LEARNER], [], OTHER_K_FOLD) },
         `'resample' is called with the scheme 'k-fold-cross-validation', which another call uses as well, ${keptOnce}`,
         OTHER_K_FOLD],
        ['a call in a loop', { resampling: `for i in [1, 2] begin ${resample([LEARNER])} end` },
         `'resample' is called in a loop, ${NAMES_DATA_SET}, so only the last values of a scheme are kept. Call it `
         + 'once for each scheme, outside of the loop.', "'resample'"]
    ])('%s is an error', async (_, module, message, text) => {
        // when
        const diagnostics = await marked(module);

        // then
        expect(diagnostics).toEqual([[`error: ${message}`, text]]);
    });

    test.each<[string, LearningModule]>([
        ['different schemes', { resampling: resample([LEARNER]) + resample([LEARNER], [], K_FOLD) }],
        ['a written call of a stated scheme', {
            task: `assessing with [${K_FOLD}]`, resampling: resample([LEARNER], [], K_FOLD)
        }]
    ])('%s are valid', async (_, module) => {
        // when
        const diagnostics = await diagnosticsOf(module);

        // then
        expect(diagnostics).toEqual([]);
    });

    test('a scheme that links to nothing has no second error', async () => {
        // when
        const missing = "'missing' {}";
        const diagnostics = await diagnosticsOf({ task: `assessing with [${missing}, ${missing}]` });

        // then
        expect(diagnostics).toHaveLength(2);
        expect(diagnostics.every(message => message.includes('Could not resolve'))).toBe(true);
    });

    /**
     * @returns Block cross-validation with the blocks that the feature names.
     */
    function blocksOf(feature: string): string {
        return `'block-cross-validation' { blocks := 'given-blocks' { feature := data '${feature}'; }; }`;
    }

    test.each<[string, (scheme: string) => LearningModule]>([
        ["'assessing with'", scheme => ({ task: `assessing with [${scheme}]` })],
        ["a call of 'resample'", scheme => ({ resampling: resample([LEARNER], [], scheme) })]
    ])("the feature of 'given-blocks' in %s is no feature of the learning task", async (_, moduleWith) => {
        // when
        const ownFeature = await marked(moduleWith(blocksOf('block')));
        const input = await marked(moduleWith(blocksOf('x')));
        const output = await marked(moduleWith(blocksOf('y')));

        // then
        const messageFor = (name: string) => `error: The feature '${name}' of 'given-blocks' is a feature of the `
                                             + 'learning task, but the blocks need a feature of their own. Name other '
                                             + 'data of the training files.';
        expect(ownFeature).toEqual([]);
        expect(input).toEqual([[messageFor('x'), "data 'x'"]]);
        expect(output).toEqual([[messageFor('y'), "data 'y'"]]);
    });

    test("the feature of 'given-blocks' in a constant is checked where a call of 'resample' uses it", async () => {
        // given
        const constant = (name: string) =>
            `const instance 'resampling-scheme' 'by-${name}' := ${blocksOf(name)};`;
        const constants = `${constant('block')} ${constant('x')}`;
        const data = DATA.replace("module 'data' {", `module 'data' { ${constants}`);
        workspace.write({ 'data.ddl': `import "definitions" from 'de.evoal.surrogate.pipeline'; ${data}` });

        // when
        const ownFeature = await marked({ resampling: resample([LEARNER], [], "'by-block'") });
        const input = await marked({ resampling: resample([LEARNER], [], "'by-x'") });

        // then
        expect(ownFeature).toEqual([]);
        expect(input).toEqual([[
            "error: In the constant 'by-x': The feature 'x' of 'given-blocks' is a feature of the learning task, but "
            + 'the blocks need a feature of their own. Name other data of the training files.', "'by-x'"
        ]]);
    });
});

describe('given data that only a constant names', () => {
    const constants = `
        const data 'groups' := data 'block';
        const instance 'block-definition' 'by-block' := 'given-blocks' { feature := 'groups'; };
        const instance 'resampling-scheme' 'blocked' := 'block-cross-validation' { blocks := 'by-block'; };`;
    const filter = "'condition-filter' { 'condition' := true; 'maximum-consecutive-rejections' := 10; }";
    const step = `step { component ${filter} reads [data 'block']; }`;

    test.each<[string, LearningModule, string[]]>([
        ["'assessing with'", { task: "assessing with ['block-cross-validation' { blocks := 'by-block'; }]" }, []],
        ["a call of 'resample'", { resampling: resample([LEARNER], [], "'blocked'") }, []],
        ['nothing', {}, [
            "error: 'reads' of 'condition-filter' contains 'block', which is not an input or output feature of the "
            + 'learning task. Remove it, or add it to the features of the learning task.'
        ]]
    ])('a step can read the data if %s uses the constant', async (_, module, expected) => {
        // when
        const diagnostics = await diagnosticsOf({ ...module, constants, validation: step });

        // then
        expect(diagnostics).toEqual(expected);
    });
});

describe("given a call of 'resample'", () => {
    const misplaced = "error: 'resample' can only be called in 'specify resampling'. Move the call there, or name the "
                      + "scheme in 'assessing with'.";
    const inOtherFile = "error: 'resample' can only be called in 'specify resampling' of an MLL file, since it "
                        + 'assesses the learning of a training. Remove the call.';
    const call = resample([LEARNER]);
    const learning = execute(LOADER, LEARNER);

    test.each<[string, LearningModule]>([
        ['learning', { learning: learning + call }],
        ['testing', { task: TESTING_DATA, testing: execute(TEST_LOADER) + call }],
        ['specify gof', { goodnessOfFit: `'rmse'(); ${call}` }],
        ['specify gof that resampling calls', { goodnessOfFit: `'rmse'(); ${call}`, resampling: GOF }],
        ['a loop of learning', { learning: `${learning} for i in [1, 2] begin ${call} end` }],
        ['learning with other steps than predicting', {
            preparation: MIN_MAX, learning: execute(LOADER, PREPARATION, LEARNER) + resample([LEARNER], [MIN_MAX])
        }],
        ['learning with a scheme of resampling', { learning: learning + call, resampling: call }],
        ["learning with a scheme of 'assessing with'", {
            task: "assessing with ['bootstrap' { 'repetitions' := 5; }]", learning: learning + call
        }]
    ])('one in %s is one error', async (_, module) => {
        // when
        const diagnostics = await marked(module);

        // then
        expect(diagnostics).toEqual([[misplaced, "'resample'"]]);
    });

    test('one in resampling is valid', async () => {
        // when
        const diagnostics = await diagnosticsOf({ resampling: `${call} 'store-model'();` });

        // then
        expect(diagnostics).toEqual([]);
    });

    test('one in a generator file is an error', async () => {
        // given
        workspace.write({
            'test.generator': `
                import "definitions" from 'de.evoal.surrogate.ml';
                import "definitions" from 'de.evoal.surrogate.pipeline';
                module 'test' { begin ${resample([LEARNER], [])} end }`
        });

        // when
        const diagnostics = await workspace.validate('test.generator');

        // then
        expect(diagnostics.map(describeDiagnostic)).toEqual([inOtherFile]);
    });

    test('one in the value of an attribute of an OL file is an error', async () => {
        // given
        const value = call.slice(0, -1);
        workspace.write({
            'problem.dl': `module 'problem' {
                type 'function' {}
                type 'task' { size : integer; }
            }`,
            'test.ol': `
                import "definitions" from 'de.evoal.surrogate.pipeline';
                import "definitions" from 'problem';
                import "data" from 'data';
                module 'test' {
                    specify 'task' 'p' {
                        search for data 'x'
                        map with 'function' {}
                        and minimise data 'y'
                        given 'task' { size := ${value}; }
                    }
                }`
        });

        // when
        const diagnostics = await workspace.validate('test.ol');

        // then
        expect(diagnostics.map(describeDiagnostic)).toContain(inOtherFile);
    });
});

describe('given a standard step that names data', () => {
    /**
     * @returns The message for data that is no feature of the learning task.
     */
    function outside(list: string, component: string, name: string, kind: string): string {
        return `error: '${list}' of '${component}' contains '${name}', which is not an ${kind} feature of the learning `
               + 'task. Remove it, or add it to the features of the learning task.';
    }

    const both = 'input or output';

    test.each<[string, LearningModule, string, string]>([
        ['reads', { predicting: "step { component 'model-prediction' {} reads [data 'x', data 'z']; }" },
         outside('reads', 'model-prediction', 'z', both), "data 'z'"],
        ['writes', { predicting: "step { component 'model-prediction' {} writes [data 'z']; }" },
         outside('writes', 'model-prediction', 'z', both), "data 'z'"],
        ['reads of the recording', {
            learning: execute(LOADER, RECORDING.replace('} }', "} reads [data 'z']; }"), LEARNER)
        }, outside('reads', 'assessment-data', 'z', both), "data 'z'"],
        ['input features that are an output', {
            learning: execute(LOADER, "step { component 'model-learner' { 'input-features' := [data 'y']; } }")
        }, outside('input-features', 'model-learner', 'y', 'input'), "data 'y'"],
        ['output features that are an input', {
            learning: execute("step { component 'training-data-loader' { 'output-features' := [data 'x']; } }")
        }, outside('output-features', 'training-data-loader', 'x', 'output'), "data 'x'"],
        ['features of a preparation step', { preparation: MIN_MAX.replace("'x'", "'z'") },
         outside('features', 'min-max-normalisation', 'z', both), "data 'z'"]
    ])('%s outside the learning task are an error', async (_, module, message, text) => {
        // when
        const diagnostics = await marked(module);

        // then
        expect(diagnostics).toEqual([[message, text]]);
    });

    test('every wrong feature has its error', async () => {
        // when
        const diagnostics = await diagnosticsOf({
            predicting: "step { component 'model-prediction' {} reads [data 'z', data 'block', data 'missing']; }"
        });

        // then
        expect(diagnostics).toHaveLength(3);
        expect(diagnostics).toContain(outside('reads', 'model-prediction', 'z', both));
        expect(diagnostics).toContain(outside('reads', 'model-prediction', 'block', both));
    });

    test('a subset of the features is valid', async () => {
        // when
        const diagnostics = await diagnosticsOf({
            inputs: "'x', 'x2'",
            predicting: "step { component 'model-prediction' {} reads [data 'x2']; writes [data 'y']; }"
        });

        // then
        expect(diagnostics).toEqual([]);
    });

    test('data that seems to be outside has no error next to a feature of the task that links to nothing', async () => {
        // when
        const diagnostics = await diagnosticsOf({ inputs: "'missing'", preparation: MIN_MAX });

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toContain('Could not resolve');
    });

    test('a step of a generator file has no learning task', async () => {
        // given
        workspace.write({
            'test.generator': `
                import "definitions" from 'de.evoal.surrogate.pipeline';
                import "data" from 'data';
                module 'test' {
                    pipeline 'p' [
                        step { component 'model-prediction' {} reads [data 'z']; }
                        step { component 'test-data-loader' {} writes [data 'z']; }
                        step { component 'min-max-normalisation' { 'features' := [data 'z']; minimum := [1.0]; } }
                    ]
                    begin end
                }`
        });

        // when
        const diagnostics = await workspace.validate('test.generator');

        // then
        expect(diagnostics.map(describeDiagnostic)).toEqual([]);
    });
});

describe('given another step that names data', () => {
    /**
     * @returns A step with `'condition-filter'` and the list of data.
     */
    function filter(list: string): string {
        const component = "'condition-filter' { 'condition' := true; 'maximum-consecutive-rejections' := 10; }";

        return `step { component ${component} ${list}; }`;
    }

    /**
     * @returns The message for data that a row of the module does not have.
     */
    function outside(list: string, name: string): string {
        return `error: '${list}' of 'condition-filter' contains '${name}', which is not an input or output feature of `
               + 'the learning task. Remove it, or add it to the features of the learning task.';
    }

    const blocks = "'block-cross-validation' { blocks := 'given-blocks' { feature := data 'block'; }; }";

    test.each<[string, LearningModule, string]>([
        ['reads in a section', { validation: filter("reads [data 'x', data 'z']") }, outside('reads', 'z')],
        ['writes in a section', { validation: filter("writes [data 'z']") }, outside('writes', 'z')],
        ['reads in a use case', {
            learning: execute(LOADER, filter("reads [data 'z']"), LEARNER)
        }, outside('reads', 'z')],
        ["reads in 'specify gof'", { goodnessOfFit: execute(filter("reads [data 'z']")) }, outside('reads', 'z')],
        ['the feature of the blocks of another module part', {
            task: `assessing with [${blocks}]`,
            learning: execute(LOADER, filter("reads [data 'z', data 'block']"), LEARNER)
        }, outside('reads', 'z')]
    ])('data outside the rows in %s is an error', async (_, module, message) => {
        // when
        const diagnostics = await marked(module);

        // then
        expect(diagnostics).toEqual([[message, "data 'z'"]]);
    });

    test.each<[string, LearningModule]>([
        ['features of the learning task', { validation: filter("reads [data 'x', data 'y']; writes [data 'y']") }],
        ["the feature of 'given-blocks' in 'assessing with'", {
            task: `assessing with [${blocks}]`,
            validation: filter("reads [data 'block']")
        }],
        ["the feature of 'given-blocks' in a call of 'resample'", {
            validation: filter("reads [data 'block']"),
            resampling: resample([LOADER, LEARNER], [VALIDATION], blocks)
        }]
    ])('%s are valid', async (_, module) => {
        // when
        const diagnostics = await diagnosticsOf(module);

        // then
        expect(diagnostics).toEqual([]);
    });

    test("a standard step does not read the feature of 'given-blocks'", async () => {
        // when
        const diagnostics = await diagnosticsOf({
            task: `assessing with [${blocks}]`,
            predicting: "step { component 'model-prediction' {} reads [data 'x', data 'block']; }"
        });

        // then
        expect(diagnostics).toEqual([
            "error: 'reads' of 'model-prediction' contains 'block', which is not an input or output feature of the "
            + 'learning task. Remove it, or add it to the features of the learning task.'
        ]);
    });
});

describe('given a preparation step', () => {
    /**
     * @returns The step with the attributes.
     */
    function step(type: string, attributes: string): string {
        return `step { component '${type}' { ${attributes} } }`;
    }

    const name = 'z-score-normalisation';
    const partly = `error: '${name}' states 'μ' but not 'σ'. State all fitted parameters or none.`;

    test.each<[string, string, string[]]>([
        ['a stated inverse', step('min-max-normalisation', "'features' := [data 'x']; inverse := false;"), [
            "error: 'inverse' of 'min-max-normalisation' is derived for the stored prediction pipeline and must not be "
            + 'stated. Remove it.'
        ]],
        ['one of two parameters', step(name, "'features' := [data 'x']; 'μ' := [1.0];"), [partly]],
        ['another number of values', step(name, "'features' := [data 'x']; 'μ' := [1.0]; 'σ' := [1.0, 2.0];"), [
            `error: 'σ' of '${name}' has 2 values, but the step has 1 feature. State one value for each feature.`
        ]],
        ['a constant with another number of values',
         step(name, "'features' := [data 'x']; 'μ' := [1.0]; 'σ' := 'two-values';"), [
             `error: 'σ' of '${name}' has 2 values, but the step has 1 feature. State one value for each feature.`
         ]],
        ['fewer values', step(name, "'features' := [data 'x', data 'y']; 'μ' := [1.0]; 'σ' := 'two-values';"), [
            `error: 'μ' of '${name}' has 1 value, but the step has 2 features. State one value for each feature.`
        ]]
    ])('%s is an error', async (_, preparation, messages) => {
        // when
        const diagnostics = await diagnosticsOf({ preparation });

        // then
        expect(diagnostics).toEqual(messages);
    });

    test.each([
        ['all parameters', step(name, "'features' := [data 'x', data 'y']; 'μ' := [1.0, 2.0]; 'σ' := 'two-values';")],
        ['no parameters', step(name, "'features' := [data 'x'];")],
        ['a type without parameters', step('plain-step', "'features' := [data 'x'];")],
        ['an optional attribute that is no array', step('shift', "'features' := [data 'x']; offsets := [1.0];")]
    ])('%s is valid', async (_, preparation) => {
        // when
        const diagnostics = await diagnosticsOf({ preparation });

        // then
        expect(diagnostics).toEqual([]);
    });

    test('a parameter that links to nothing has no second error', async () => {
        // when
        const diagnostics = await diagnosticsOf({
            preparation: step(name, "'features' := [data 'x']; 'μ' := [1.0]; 'sigma' := [1.0];")
        });

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toContain('Could not resolve');
    });
});

describe("given a 'test-data-loader'", () => {
    const problem = "error: 'test-data-loader' has no test data. State files in its 'testing-files', or leave it out "
                    + "and add 'testing with [\"<file>\"]' to 'specify learning-task'.";

    /**
     * @returns A testing use case that loads the files.
     */
    function testingWith(files: string): string {
        return execute(`step { component 'test-data-loader' { 'testing-files' := ${files}; } }`);
    }

    test.each<[string, LearningModule, string]>([
        ['no files', { testing: execute(TEST_LOADER) }, "'test-data-loader'"],
        ['an empty list', { testing: testingWith('[]'), task: TESTING_DATA }, '[]'],
        ['an empty constant', { testing: testingWith("'no-files'") }, "'no-files'"]
    ])('%s are an error', async (_, module, text) => {
        // when
        const diagnostics = await marked(module);

        // then
        expect(diagnostics).toEqual([[problem, text]]);
    });

    test.each<[string, LearningModule]>([
        ['the learning task', { testing: execute(TEST_LOADER), task: TESTING_DATA }],
        ['the step', { testing: testingWith('["test.csv"]') }]
    ])('files of %s are valid', async (_, module) => {
        // when
        const diagnostics = await diagnosticsOf(module);

        // then
        expect(diagnostics).toEqual([]);
    });
});

describe('given the name of a model file', () => {
    /**
     * @returns The message for a name without an extension.
     */
    function problem(name: string): string {
        return `error: The name of the model file '${name}' has no extension that names its format. Add one, e.g. `
               + "'.pson' or '.onnx'.";
    }

    /**
     * @param file The expression of the `'model-file'`.
     * @returns A learning use case whose learner states the file.
     */
    function learnerOf(file: string): string {
        return execute(LOADER, `step { component 'model-learner' { 'model-file' := ${file}; } }`);
    }

    test.each(['model', 'output/model', 'out.put/model', '../model', 'model.', 'output/'])(
        "'serialise to \"%s\"' is an error",
        async modelFile => {
            // when
            const diagnostics = await marked({ modelFile });

            // then
            expect(diagnostics).toEqual([[problem(modelFile), `"${modelFile}"`]]);
        }
    );

    test.each(['model.pson', 'out.put/model.onnx', 'Model.PSON', 'my model #1.pson', 'model.v2.pson'])(
        "'serialise to \"%s\"' is valid",
        async modelFile => {
            // when
            const diagnostics = await diagnosticsOf({ modelFile });

            // then
            expect(diagnostics).toEqual([]);
        }
    );

    test.each([
        ['"model"', 'model'],
        ['"out.put/model"', 'out.put/model'],
        ["'the-training'", 'training'],
        ["'folder' + \"model\"", 'out.put/model']
    ])("the 'model-file' %s of a learner is an error", async (file, name) => {
        // when
        const diagnostics = await marked({ learning: learnerOf(file) });

        // then
        expect(diagnostics).toEqual([[problem(name), file]]);
    });

    test.each([['"model.pson"'], ["'folder' + \"model.pson\""]])(
        "the 'model-file' %s of a learner is valid",
        async file => {
            // when
            const diagnostics = await diagnosticsOf({ learning: learnerOf(file) });

            // then
            expect(diagnostics).toEqual([]);
        }
    );

    test('a name that links to nothing has no second error', async () => {
        // when
        const diagnostics = await diagnosticsOf({ learning: learnerOf("'missing'") });

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toContain('Could not resolve');
    });

    test.each([['"out.put/model"', [problem('out.put/model')]], ['"model.pson"', []]])(
        "the 'model-file' %s of a 'trained-model' in a generator file is checked",
        async (file, messages) => {
            // given
            workspace.write({
                'test.generator': `
                    import "definitions" from 'de.evoal.surrogate.pipeline';
                    import "data" from 'data';
                    module 'test' {
                        pipeline 'p' [
                            step {
                                component 'trained-model' { 'model-file' := ${file}; }
                                reads [data 'x'];
                                writes [data 'y'];
                            }
                        ]
                        begin end
                    }`
            });

            // when
            const diagnostics = await workspace.validate('test.generator');

            // then
            expect(diagnostics.map(describeDiagnostic)).toEqual(messages);
        }
    );
});
