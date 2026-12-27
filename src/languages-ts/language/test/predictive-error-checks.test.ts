import { beforeEach, describe, expect, test } from 'vitest';

import { coreDefinitions } from './core-definitions.js';
import { describeDiagnostic, Workspace } from './workspace.js';

/** The folder of the plugin of the surrogate adaptions. */
const ADAPTION = 'plugins/de.evoal.surrogate.adaption';

/** The DL files of EvoAl that the models and 'predictive-error' need, by their paths. */
const DEFINITIONS = Object.fromEntries([
    ['core/de.evoal.core.main', 'de/evoal/core/base.dl'],
    ['core/de.evoal.core.main', 'de/evoal/core/constraints.dl'],
    ['plugins/de.evoal.generator.main', 'de/evoal/pipeline/base.dl'],
    ['plugins/de.evoal.surrogate.api', 'de/evoal/surrogate/ml.dl'],
    ['plugins/de.evoal.surrogate.api', 'de/evoal/surrogate/pipeline.dl'],
    ['plugins/de.evoal.surrogate.simple', 'de/evoal/surrogate/simple/ml.dl'],
    ['plugins/de.evoal.surrogate.smile', 'de/evoal/surrogate/smile/ml.dl'],
    [ADAPTION, 'de/evoal/surrogate/adaption/interval/ml.dl']
].map(([folder, path]) => [path, coreDefinitions(folder, path)]));

/** The data of the models. */
const DATA = `
    import "definitions" from 'de.evoal.core.constraints';
    module 'data' {
        data:
            @LowerBoundary { boundary := 0.0; }
            @UpperBoundary { boundary := 1.0; }
            quotient real data 'x';
            quotient real data 'y';
    }`;

/** An 'epsilon-svr' with a Gaussian kernel. */
const SVR = "'epsilon-svr' { 'soft-margin' := 1.0; 'tolerance' := 0.001; 'ε' := 0.1; "
            + "kernel := gaussian { 'σ' := 0.2; }; }";

/** A 'gaussian-process' with a Gaussian kernel. */
const GAUSSIAN_PROCESS = "'gaussian-process' { kernel := gaussian { 'σ' := 0.2; }; 'noise' := 0.01; "
                         + "'tolerance' := 1e-5; 'iterations' := 0; }";

/** The steps before the 'model-learner' steps of the written use case learning. */
const LOADER = "step { component 'training-data-loader' {} }, "
               + "step { component 'assessment-data' { 'data-set' := \"training\"; } }";

/** The error of a model that is no plain 'epsilon-svr', with the type of the model. */
function notAnSvr(type: string): string {
    return `error: 'predictive-error' needs an 'epsilon-svr' as model, but the model is '${type}'. The prediction `
           + "interval exists only for a plain 'epsilon-svr', not for a part of a 'multi-model'.";
}

let workspace: Workspace;

beforeEach(() => {
    workspace = new Workspace().write(DEFINITIONS)
                               .write({ 'data.ddl': DATA });
});

describe("given 'predictive-error' in 'specify gof'", () => {
    /**
     * @returns The diagnostics of an MLL module with the model, which calls 'predictive-error' in 'specify gof'.
     */
    async function trainingDiagnostics(model: string): Promise<string[]> {
        workspace.write({
            'test.mll': `
                import "definitions" from 'de.evoal.surrogate.ml';
                import "definitions" from 'de.evoal.surrogate.smile.ml';
                import "definitions" from 'de.evoal.surrogate.adaption.interval.ml';
                import "data" from 'data';
                module 'test' {
                    specify learning-task {
                        input features 'x'
                        output features 'y'
                        learning from [ "training.csv" ]
                        serialise to "model.pson"
                    }
                    specify model ${model}
                    specify gof begin
                        'predictive-error'();
                    end
                }`
        });
        const diagnostics = await workspace.validate('test.mll');

        return diagnostics.map(describeDiagnostic);
    }

    test("an 'epsilon-svr' is accepted", async () => {
        // when
        const diagnostics = await trainingDiagnostics(SVR);

        // then
        expect(diagnostics).toEqual([]);
    });

    test("a 'gaussian-process' is rejected", async () => {
        // when
        const diagnostics = await trainingDiagnostics(GAUSSIAN_PROCESS);

        // then
        expect(diagnostics).toEqual([notAnSvr('gaussian-process')]);
    });

    test("a 'multi-model' with an 'epsilon-svr' part is rejected", async () => {
        // given
        const multiModel = `'multi-model' { 'parts' := ['model-part' { 'outputs' := [data 'y']; `
                           + `'model' := ${SVR}; }]; }`;

        // when
        const diagnostics = await trainingDiagnostics(multiModel);

        // then
        expect(diagnostics).toEqual([notAnSvr('multi-model')]);
    });

    test('a model whose type links to nothing is not reported', async () => {
        // when
        const diagnostics = await trainingDiagnostics("'unknown-model' {}");

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toContain('Could not resolve');
    });
});

describe("given 'predictive-error' and 'model-learner' steps with a model of their own", () => {
    /**
     * @param model The model of `specify model`.
     * @param useCases The written use cases.
     * @param task Further attributes of the learning task.
     * @returns The diagnostics of an MLL module that calls 'predictive-error' in 'specify gof'.
     */
    async function learningDiagnostics(model: string, useCases: string, task = ''): Promise<string[]> {
        workspace.write({
            'test.mll': `
                import "definitions" from 'de.evoal.pipeline.base';
                import "definitions" from 'de.evoal.surrogate.ml';
                import "definitions" from 'de.evoal.surrogate.pipeline';
                import "definitions" from 'de.evoal.surrogate.simple.ml';
                import "definitions" from 'de.evoal.surrogate.smile.ml';
                import "definitions" from 'de.evoal.surrogate.adaption.interval.ml';
                import "data" from 'data';
                module 'test' {
                    specify learning-task {
                        input features 'x'
                        output features 'y'
                        learning from [ "training.csv" ]
                        ${task}
                        serialise to "model.pson"
                    }
                    specify model ${model}
                    specify gof begin
                        'predictive-error'();
                    end
                    use cases
                        ${useCases}
                    end
                }`
        });
        const diagnostics = await workspace.validate('test.mll');

        return diagnostics.map(describeDiagnostic);
    }

    /**
     * @returns The use case learning that runs the steps after the loading and then 'gof-calculator'.
     */
    function learning(...learners: string[]): string {
        return `specify learning begin 'execute'([${[LOADER, ...learners].join(', ')}]); 'gof-calculator'(); end;`;
    }

    /**
     * @returns A 'model-learner' with the model and the file of its own.
     */
    function learner(model: string, file: string): string {
        return `step { component 'model-learner' { 'model' := ${model}; 'model-file' := "${file}"; } }`;
    }

    test("an 'epsilon-svr' of the step is accepted next to an 'identity' of 'specify model'", async () => {
        // when
        const diagnostics = await learningDiagnostics('identity {}', learning(learner(SVR, 'svr.pson')));

        // then
        expect(diagnostics).toEqual([]);
    });

    test("a 'gaussian-process' of the step is rejected next to an 'epsilon-svr' of 'specify model'", async () => {
        // when
        const diagnostics = await learningDiagnostics(SVR, learning(learner(GAUSSIAN_PROCESS, 'process.pson')));

        // then
        expect(diagnostics).toEqual([notAnSvr('gaussian-process')]);
    });

    test("a step without a model learns the model of 'specify model'", async () => {
        // given
        const useCases = learning("step { component 'model-learner' {} }");

        // when
        const diagnostics = await learningDiagnostics('identity {}', useCases);

        // then
        expect(diagnostics).toEqual([notAnSvr('identity')]);
    });

    test.each([
        ["the 'gaussian-process' after the 'epsilon-svr' is rejected", SVR, GAUSSIAN_PROCESS,
         [notAnSvr('gaussian-process')]],
        ["the 'epsilon-svr' after the 'gaussian-process' is accepted", GAUSSIAN_PROCESS, SVR, []]
    ])('of two steps the last one counts: %s', async (_, first, second, expected) => {
        // given
        const useCases = learning(learner(first, 'first.pson'), learner(second, 'second.pson'));

        // when
        const diagnostics = await learningDiagnostics('identity {}', useCases);

        // then
        expect(diagnostics).toEqual(expected);
    });

    test('testing does not calculate the data, since it assesses the test rows', async () => {
        // given: only testing calls 'gof-calculator'
        const testLoader = "step { component 'test-data-loader' {} }, "
                           + "step { component 'assessment-data' { 'data-set' := \"test\"; } }";
        const process = learner(GAUSSIAN_PROCESS, 'process.pson');
        const useCases = `specify learning begin 'execute'([${LOADER}, ${process}]); end; `
                         + `specify testing begin 'execute'([${testLoader}]); 'gof-calculator'(); end;`;

        // when
        const diagnostics = await learningDiagnostics('identity {}', useCases, 'testing with [ "test.csv" ]');

        // then
        expect(diagnostics).toEqual([]);
    });

    test("after 'resample' the model of learning counts, since each part learns in a state of its own", async () => {
        // given
        const process = learner(GAUSSIAN_PROCESS, 'process.pson');
        const parts = learner(SVR, 'part.pson');
        const useCases = `specify learning begin 'execute'([${LOADER}, ${process}]); end; `
                         + "specify resampling begin 'resample'('leave-one-out-cross-validation' {}, "
                         + `[${parts}], []); 'gof-calculator'(); end;`;

        // when
        const diagnostics = await learningDiagnostics('identity {}', useCases,
                                                      "assessing with ['leave-one-out-cross-validation' {}]");

        // then
        expect(diagnostics).toEqual([notAnSvr('gaussian-process')]);
    });

    test('a model of the step whose type links to nothing is not reported', async () => {
        // when
        const diagnostics = await learningDiagnostics('identity {}', learning(learner("'unknown-model' {}",
                                                                                      'unknown.pson')));

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toContain('Could not resolve');
    });
});
