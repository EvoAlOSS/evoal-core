import {
    AstUtils,
    type AstNode,
    type DiagnosticInfo,
    type LangiumCoreServices,
    type ValidationAcceptor
} from 'langium';

import {
    isConcreteStep,
    isForStatement,
    isInstance,
    isMachineLearningModule,
    isPipelineDefinition,
    type Call,
    type ConcreteStep,
    type EvoalAstType,
    type Expression,
    type MachineLearningModule
} from '../generated/ast.js';
import { ConstantEvaluator } from '../interpreter/constant-evaluator.js';
import { qualifiedNameOf } from '../names.js';
import { supertypesOf } from '../scope-provider.js';
import {
    calls,
    RESAMPLE,
    resampleCallsOf,
    stepsOfPipeline,
    TEST_DATA_SET,
    TRAINING_DATA_SET,
    useCasesOf,
    type ExecutedStep,
    type UseCase,
    type UseCases
} from './use-cases.js';

/** What to do if learning and predicting run different preparation steps. */
const RUN_PREPARATION = "Write the preparation steps in 'specify preparation steps [...]' and run pipeline "
                        + "'preparation' in both.";

/** The type of the step that writes rows into a file. */
const WRITER = 'de.evoal.pipeline.io.writer';

/** What to do with a preparation step before `'assessment-data'`. */
const ASSESS_FIRST = "Run 'assessment-data' before the preparation steps.";

/** Why a scheme is used once. */
const NAMES_DATA_SET = 'each scheme names its data set';

/** The preparation steps that run before a `'model-learner'`. */
interface LearningSteps {
    readonly learner: 'Learning' | 'Resampling';
    readonly useCase: UseCase;
    readonly steps: readonly ConcreteStep[];
}

/**
 * Registers the checks of the rules between the steps and the use cases of an MLL module with the language. Java
 *   derives the use cases that the module leaves out (`UseCaseDerivation`) and does not check these rules. The place of
 *   `'resample'` is checked in the files of all languages.
 */
export function registerUseCaseChecks(services: LangiumCoreServices): void {
    services.validation.ValidationRegistry.register<EvoalAstType>({
        Call: checkPlaceOfResample,
        MachineLearningModule: checkModule
    });
}

/**
 * Checks the resampling schemes and the use cases of the module.
 */
function checkModule(module: MachineLearningModule, accept: ValidationAcceptor): void {
    const useCases = useCasesOf(module);
    checkStatedSchemes(module, accept);
    checkResampleCalls(module, accept);
    checkRecordedRows(useCases, accept);
    const misplaced = checkAssessedRows(module, useCases, accept);
    checkPreparation(module, useCases, misplaced, accept);
    checkPredictedWriters(useCases, accept);
}

/**
 * Reports each step `writer` that predicting runs, itself or in a pipeline that it names. The model runs these steps
 *   once per prediction (`PredictionPipeline` of Java), and a writer closes its file at the end of each run.
 */
function checkPredictedWriters({ predicting }: UseCases, accept: ValidationAcceptor): void {
    const reported = new Set<ConcreteStep>();
    for(const { step } of predicting) {
        const type = step?.instance?.definition?.ref;
        if(step === undefined || type === undefined || reported.has(step)
           || !supertypesOf(type).some(supertype => qualifiedNameOf(supertype) === WRITER)) {
            continue;
        }

        reported.add(step);
        accept('error',
               "The model runs the steps of predicting once per prediction, so 'writer' cannot be one of them. Remove "
               + 'it.',
               { node: step.instance, property: 'definition' });
    }
}

/**
 * Reports the preparation steps that run on rows before they are assessed: the prediction prepares the rows itself,
 *   so they would be prepared twice. These are the steps before `'assessment-data'` in the same `'execute'` of
 *   learning or testing, and those of the assessment steps of `'resample'`. Each place has one message, also if
 *   several use cases run it.
 *
 * @returns The steps of sections that are reported.
 */
function checkAssessedRows(module: MachineLearningModule,
                           { withStatements }: UseCases,
                           accept: ValidationAcceptor): ReadonlySet<ConcreteStep> {
    const reported = new Set<AstNode>();
    const report = (executed: ExecutedStep, assessment: ExecutedStep | undefined, use: string, solution: string) => {
        // a pipeline 'preparation' that contains 'assessment-data' as well is in the right place itself
        const isPipelineMisplaced = executed.caller !== undefined && executed.caller !== assessment?.caller;
        const place = isPipelineMisplaced ? executed.caller : executed.step;
        if(place === undefined || reported.has(place)) {
            return;
        }

        reported.add(place);
        const subject = isPipelineMisplaced
                        ? "The pipeline 'preparation'"
                        : `The preparation step '${nameOf(executed.step)}'`;
        const advice = isConcreteStep(place) ? adviceFor(place, module, solution) : solution;
        accept('error',
               `${subject} ${use}, so the assessed rows are prepared twice, since the prediction prepares them as `
               + `well. ${advice}`,
               isConcreteStep(place) ? { node: place.instance, property: 'definition' } : { node: place });
    };

    for(const { name, executions, resamplings } of withStatements) {
        for(const steps of name === 'resampling' ? [] : executions) {
            const last = steps.findLastIndex(({ kind }) => kind === 'assessment-data');
            const solution = name === 'learning' ? ASSESS_FIRST : 'Remove it.';
            steps.slice(0, Math.max(last, 0))
                 .filter(isPreparation)
                 .forEach(step => report(step, steps[last], "runs before 'assessment-data'", solution));
        }

        for(const { assessment } of resamplings) {
            assessment.filter(isPreparation)
                      .forEach(step => report(step, undefined, "is one of the assessment steps of 'resample'",
                                              'Remove it.'));
        }
    }

    return new Set([...reported].filter(isConcreteStep).filter(isInSection));
}

/**
 * Reports, at a use case that the file writes out, that learning or resampling does not run the same preparation
 *   steps in the same order as predicting. Only the same step of the file counts, as EvoAl finds the fitted
 *   parameters by the step, so an equal copy has none.
 *
 * @param misplaced Steps that have an error already and are not compared.
 */
function checkPreparation(module: MachineLearningModule,
                          { withStatements, predicting }: UseCases,
                          misplaced: ReadonlySet<ConcreteStep>,
                          accept: ValidationAcceptor): void {
    const specified = stepsOfPipeline(module.preparation, module);
    if([...specified, ...predicting].some(isUnknown)) {
        return;
    }

    const predicted = preparationStepsOf(predicting, misplaced);
    const learned = withStatements.flatMap(useCase => learningStepsOf(useCase, misplaced));
    const different = learned.filter(({ steps }) => !isSameOrder(steps, predicted));
    // if nothing agrees with predicting and it does not run the section, the mistake is there
    const isPredictingWrong = different.length === learned.length
                              && !isSameOrder(predicted, preparationStepsOf(specified, misplaced));
    const reported = new Set<AstNode>();
    for(const { learner, useCase, steps } of different) {
        const writtenUseCase = isPredictingWrong ? undefined : useCase.block;
        const place = writtenUseCase ?? module.predictionUseCase;
        if(place === undefined || reported.has(place)) {
            continue;
        }

        reported.add(place);
        const message = describeDifference(learner, steps, predicted);
        accept('error', message, isPipelineDefinition(place) ? { node: place, property: 'name' } : placeOf(useCase));
    }
}

/**
 * Reports a use case that calls `'gof-calculator'` without a step that records the rows to assess: the training rows
 *   in learning, and other rows than these in testing, which would assess the training rows of learning again.
 */
function checkRecordedRows({ withStatements }: UseCases, accept: ValidationAcceptor): void {
    for(const { name, goodnessOfFit, executions } of withStatements) {
        const steps = executions.flat();
        const recordings = steps.filter(({ kind }) => kind === 'assessment-data');
        // a step or a data set that is not known can be the missing one
        const isUncertain = steps.some(isUnknown) || recordings.some(({ dataSet }) => dataSet === undefined);
        if(goodnessOfFit === undefined || name === 'resampling' || isUncertain) {
            continue;
        }

        const isLearning = name === 'learning';
        const isRecorded = recordings.some(({ dataSet }) => (dataSet === TRAINING_DATA_SET) === isLearning);
        if(!isRecorded) {
            const problem = isLearning
                            ? 'assesses the training rows, but no step records them.'
                            : 'assesses the training rows again, since no step of testing records other rows.';
            const dataSet = isLearning ? TRAINING_DATA_SET : TEST_DATA_SET;
            accept('error',
                   `'gof-calculator' ${problem} Add step { component 'assessment-data' { 'data-set' := "${dataSet}"; } `
                   + "} after pipeline 'validation'.",
                   { node: goodnessOfFit, property: 'function' });
        }
    }
}

/**
 * Reports a call of `'resample'` outside of the written-out resampling use case. A training loads the data that a scheme
 *   names only for this use case (`EClassProvider` of Java), and a run of another file has no learning to assess.
 */
function checkPlaceOfResample(call: Call, accept: ValidationAcceptor): void {
    if(!calls(call, RESAMPLE)) {
        return;
    }

    const module = AstUtils.findRootNode(call);
    const isLearningFile = isMachineLearningModule(module);
    if(isLearningFile && resampleCallsOf(module).includes(call)) {
        return;
    }

    const message = isLearningFile
                    ? "'resample' can only be called in 'specify resampling'. Move the call there, or name the scheme "
                      + "in 'assessing with'."
                    : "'resample' can only be called in 'specify resampling' of an MLL file, since it assesses the "
                      + 'learning of a training. Remove the call.';
    accept('error', message, { node: call, property: 'function' });
}

/**
 * Reports each call of `'resample'` in a loop, and each whose scheme another call uses already: only the values of the
 *   last one are kept.
 */
function checkResampleCalls(module: MachineLearningModule, accept: ValidationAcceptor): void {
    const called = new Set<string>();
    for(const call of resampleCallsOf(module)) {
        if(AstUtils.hasContainerOfType(call, isForStatement)) {
            accept('error',
                   `'resample' is called in a loop, but ${NAMES_DATA_SET}, so only the last values of a scheme are `
                   + 'kept. Call it once for each scheme, outside of the loop.',
                   { node: call, property: 'function' });
            continue;
        }

        const name = schemeNameOf(call.parameters[0]);
        if(name === undefined) {
            continue;
        }

        if(called.has(name)) {
            accept('error',
                   `'resample' is called with the scheme '${name}', which another call uses as well, but `
                   + `${NAMES_DATA_SET}, so only the last values are kept. Use each scheme once.`,
                   { node: call, property: 'parameters', index: 0 });
        }

        called.add(name);
    }
}

/**
 * Reports each scheme that `assessing with` states again.
 */
function checkStatedSchemes(module: MachineLearningModule, accept: ValidationAcceptor): void {
    const stated = new Set<string>();
    for(const [index, scheme] of (module.task?.resampling ?? []).entries()) {
        const name = schemeNameOf(scheme);
        if(name === undefined) {
            continue;
        }

        if(stated.has(name)) {
            accept('error',
                   `'${name}' is stated twice, but ${NAMES_DATA_SET} and may be stated once. Remove one of them.`,
                   { node: module.task, property: 'resampling', index });
        }

        stated.add(name);
    }
}

/**
 * @param solution What to do with a step that is written in the use case.
 * @returns What to do with the preparation step before the rows are assessed.
 */
function adviceFor(step: ConcreteStep, module: MachineLearningModule, solution: string): string {
    if(!isInSection(step)) {
        return solution;
    }

    return step.$container === module.preparation ? ASSESS_FIRST : "Move it to 'specify preparation steps [...]'.";
}

/**
 * @param learner What learns the model, for the message.
 * @param learned Its preparation steps.
 * @param predicted Those of predicting.
 * @returns The message for the difference of the steps.
 */
function describeDifference(learner: LearningSteps['learner'],
                            learned: readonly ConcreteStep[],
                            predicted: readonly ConcreteStep[]): string {
    const onlyLearned = learned.filter(step => !predicted.includes(step));
    const onlyPredicted = predicted.filter(step => !learned.includes(step));
    const copy = onlyLearned.find(step => onlyPredicted.some(other => nameOf(other) === nameOf(step)));
    if(copy !== undefined) {
        return `${learner} and predicting run two copies of the preparation step '${nameOf(copy)}', but have to run `
               + `the same step, since the parameters belong to it. ${RUN_PREPARATION}`;
    }

    if(onlyPredicted.length > 0) {
        return `Predicting runs ${describeSteps(onlyPredicted)}, but ${learner.toLowerCase()} does not before `
               + `'model-learner', so the model learns from other data than it predicts from. ${RUN_PREPARATION}`;
    }

    if(onlyLearned.length > 0) {
        return `${learner} runs ${describeSteps(onlyLearned)} before 'model-learner', but predicting does not, so the `
               + `model predicts from other data than it learned from. ${RUN_PREPARATION}`;
    }

    return `${learner} and predicting run the same preparation steps, but in another order or not equally often, so `
           + `the model predicts from other data than it learned from. ${RUN_PREPARATION}`;
}

/**
 * @returns The types of the steps, each once, e.g. `the preparation step 'z-score-normalisation'`.
 */
function describeSteps(steps: readonly ConcreteStep[]): string {
    const names = [...new Set(steps.map(nameOf))].map(name => `'${name}'`);

    return `the preparation ${names.length === 1 ? 'step' : 'steps'} ${names.join(', ')}`;
}

/**
 * @returns Whether the step is written in a section, e.g. `specify validation`, and not in a use case with statements.
 */
function isInSection(step: ConcreteStep): boolean {
    return isPipelineDefinition(step.$container);
}

function isPreparation({ kind }: ExecutedStep): boolean {
    return kind === 'preparation-step';
}

function isSameOrder(first: readonly ConcreteStep[], second: readonly ConcreteStep[]): boolean {
    return first.length === second.length && first.every((step, index) => step === second[index]);
}

function isUnknown({ kind }: ExecutedStep): boolean {
    return kind === 'unknown';
}

/**
 * @returns The preparation steps before each `'model-learner'` of the use case: in the same `'execute'` of learning,
 *   and in the learning steps of `'resample'`. A learner after a step that is not known is left out.
 */
function learningStepsOf(useCase: UseCase, misplaced: ReadonlySet<ConcreteStep>): LearningSteps[] {
    const executions = useCase.name === 'learning' ? useCase.executions : [];
    const runs = [
        ...executions.map(steps => ({ learner: 'Learning', steps }) as const),
        ...useCase.resamplings.map(({ learning }) => ({ learner: 'Resampling', steps: learning }) as const)
    ];

    return runs.flatMap(({ learner, steps }) => {
        const stepsBefore = steps.map((_, index) => steps.slice(0, index))
                                 .filter((_, index) => steps[index].kind === 'model-learner');

        return stepsBefore.filter(before => !before.some(isUnknown))
                          .map(before => ({ learner, useCase, steps: preparationStepsOf(before, misplaced) }));
    });
}

/**
 * @returns The name of the DL type of the step.
 */
function nameOf(step: ConcreteStep | undefined): string | undefined {
    return step?.instance.definition?.ref?.name;
}

/**
 * @returns The keyword with the name of the use case, e.g. of `specify learning`.
 */
function placeOf({ name, block }: UseCase): DiagnosticInfo<AstNode> {
    return { node: block!, keyword: name };
}

/**
 * @returns The preparation steps of the steps, without the ignored ones.
 */
function preparationStepsOf(steps: readonly ExecutedStep[], ignored: ReadonlySet<ConcreteStep>): ConcreteStep[] {
    return steps.filter(isPreparation)
                .map(({ step }) => step)
                .filter(step => step !== undefined)
                .filter(step => !ignored.has(step));
}

/**
 * @returns The name of the type of the resampling scheme, which is the name of its data set, `undefined` if it is only
 *   known during the run.
 */
function schemeNameOf(scheme: Expression | undefined): string | undefined {
    const evaluation = new ConstantEvaluator().evaluate(scheme);
    const value = evaluation.kind === 'value' ? evaluation.value : undefined;

    return isInstance(value) ? value.definition?.ref?.name : undefined;
}
