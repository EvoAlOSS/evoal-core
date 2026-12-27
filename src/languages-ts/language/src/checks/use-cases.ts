import { AstUtils, type AstNode, type Reference } from 'langium';

import {
    isArrayExpression,
    isCall,
    isConcreteStep,
    isPipelineDefinition,
    isPipelineStep,
    isValueDefinitionReference,
    type Block,
    type Call,
    type ConcreteStep,
    type Expression,
    type MachineLearningModule,
    type PipelineDefinition
} from '../generated/ast.js';
import { qualifiedNameOf } from '../names.js';
import { supertypesOf } from '../scope-provider.js';
import { EXECUTE } from './execute-checks.js';
import { Settings } from './settings.js';
import { SURROGATE_PIPELINE_MODULE } from './type-checker.js';

/** The function that assesses the learning with a resampling scheme. */
export const RESAMPLE = `${SURROGATE_PIPELINE_MODULE}.resample`;

/** The function that runs the statements of `specify gof`. */
export const GOF_CALCULATOR = `${SURROGATE_PIPELINE_MODULE}.gof-calculator`;

/** The data set of the training rows, as `GoodnessOfFit.TRAINING` of Java. */
export const TRAINING_DATA_SET = 'training';

/** The data set of the test rows, as `GoodnessOfFit.TEST` of Java. */
export const TEST_DATA_SET = 'test';

/** The steps that the checks of the use cases know, by the names of their DL types. Subtypes are included. */
const STANDARD_STEPS = [
    'assessment-data',
    'model-learner',
    'model-prediction',
    'preparation-step',
    'test-data-loader',
    'training-data-loader'
] as const;

/** A step that a use case runs, itself or in a pipeline that it names. */
export interface ExecutedStep {
    /**
     * The standard type of the step, `other` for another type, and `unknown` if a name links to nothing, so that it
     *   can be any step.
     */
    readonly kind: (typeof STANDARD_STEPS)[number] | 'other' | 'unknown';

    /** The step in the file, `undefined` for one that EvoAl derives and for an unknown one. */
    readonly step?: ConcreteStep;

    /** The data set of an `'assessment-data'` step, `undefined` if it is only known during the run. */
    readonly dataSet?: string;

    /**
     * The element of the file that runs the pipeline `preparation` if the step is in this pipeline, e.g.
     *   `pipeline 'preparation'`.
     */
    readonly caller?: AstNode;
}

/** A call of `'resample'`. */
export interface Resampling {
    readonly learning: readonly ExecutedStep[];
    readonly assessment: readonly ExecutedStep[];
}

/** A use case with statements: learning, testing or resampling. */
export interface UseCase {
    readonly name: 'learning' | 'resampling' | 'testing';

    /** The statements in the file, `undefined` for a use case that EvoAl derives. */
    readonly block?: Block;

    /** The first call of `'gof-calculator'` in the file. */
    readonly goodnessOfFit?: Call;

    /** The steps of each `'execute'`, also of those in `specify gof` if the use case calls `'gof-calculator'`. */
    readonly executions: readonly (readonly ExecutedStep[])[];

    /** The calls of `'resample'`, which only resampling has. */
    readonly resamplings: readonly Resampling[];
}

/** The use cases of an MLL module, the written ones and those that EvoAl derives. */
export interface UseCases {
    /** The use cases with statements, in the order in which they run. */
    readonly withStatements: readonly UseCase[];

    /** The steps of the predicting use case. */
    readonly predicting: readonly ExecutedStep[];
}

/** An element of a use case whose name links to nothing, or that another check reports. */
const UNKNOWN: ExecutedStep = { kind: 'unknown' };

/**
 * @returns Whether the call is a call of the function.
 */
export function calls(call: Call, qualifiedName: string): boolean {
    const definition = call.function?.ref;

    return definition !== undefined && qualifiedNameOf(definition) === qualifiedName;
}

/**
 * @returns The calls of `'resample'` in the written-out resampling use case, in the order of the file. Every other call
 *   of the function is an error.
 */
export function resampleCallsOf(module: MachineLearningModule): Call[] {
    if(module.resamplingUseCase === undefined) {
        return [];
    }

    return AstUtils.streamAllContents(module.resamplingUseCase)
                   .filter(isCall)
                   .filter(call => calls(call, RESAMPLE))
                   .toArray();
}

/**
 * @returns The steps that a call of `'execute'` runs, also those of the pipelines that it names.
 */
export function stepsOfExecute(call: Call, module: MachineLearningModule): readonly ExecutedStep[] {
    return stepsOfArgument(call.parameters[0], module);
}

/**
 * @returns The steps that the pipeline runs, also those of the pipelines that it names.
 */
export function stepsOfPipeline(pipeline: PipelineDefinition | undefined,
                                module: MachineLearningModule): readonly ExecutedStep[] {
    return stepsIn(pipeline, module, undefined, new Set());
}

/**
 * Finds the steps of the use cases of the module. A use case that the module does not write out has the steps that
 *   `UseCaseDerivation` of Java gives it. Both have to agree, so a change of one needs the same change of the other.
 */
export function useCasesOf(module: MachineLearningModule): UseCases {
    const testingData = module.task?.testingData ?? [];
    const schemes = module.task?.resampling ?? [];
    const withStatements: UseCase[] = [
        module.learningUseCase === undefined
            ? derivedLearning(module)
            : writtenUseCase('learning', module.learningUseCase, module)
    ];
    if(module.testingUseCase !== undefined) {
        withStatements.push(writtenUseCase('testing', module.testingUseCase, module));
    } else if(testingData.length > 0) {
        withStatements.push(derivedTesting(module));
    }

    if(module.resamplingUseCase !== undefined) {
        withStatements.push(writtenUseCase('resampling', module.resamplingUseCase, module));
    } else if(schemes.length > 0) {
        withStatements.push(derivedResampling(module));
    }

    const predicting = module.predictionUseCase === undefined
                       ? derivedPredicting(module)
                       : stepsOfPipeline(module.predictionUseCase, module);

    return { withStatements, predicting };
}

/**
 * @returns `'execute'([training-data-loader, validation, assessment-data "training", preparation, model-learner])`.
 */
function derivedLearning(module: MachineLearningModule): UseCase {
    const steps: ExecutedStep[] = [
        { kind: 'training-data-loader' },
        ...stepsOfPipeline(module.validation, module),
        { kind: 'assessment-data', dataSet: TRAINING_DATA_SET },
        ...stepsOfPipeline(module.preparation, module),
        { kind: 'model-learner' }
    ];

    return { name: 'learning', executions: [steps], resamplings: [] };
}

/**
 * @returns The steps preparation and model-prediction.
 */
function derivedPredicting(module: MachineLearningModule): ExecutedStep[] {
    return [...stepsOfPipeline(module.preparation, module), { kind: 'model-prediction' }];
}

/**
 * @returns `'resample'(scheme, [validation, preparation, model-learner], [validation])`. All schemes have the same
 *   steps.
 */
function derivedResampling(module: MachineLearningModule): UseCase {
    const validation = stepsOfPipeline(module.validation, module);
    const preparation = stepsOfPipeline(module.preparation, module);
    const learning: ExecutedStep[] = [...validation, ...preparation, { kind: 'model-learner' }];

    return { name: 'resampling', executions: [], resamplings: [{ learning, assessment: validation }] };
}

/**
 * @returns `'execute'([test-data-loader, validation, assessment-data "test"])`.
 */
function derivedTesting(module: MachineLearningModule): UseCase {
    const steps: ExecutedStep[] = [
        { kind: 'test-data-loader' },
        ...stepsOfPipeline(module.validation, module),
        { kind: 'assessment-data', dataSet: TEST_DATA_SET }
    ];

    return { name: 'testing', executions: [steps], resamplings: [] };
}

/**
 * @returns The calls in the block, and those of `specify gof` if the block calls `'gof-calculator'`.
 */
function callsIn(block: Block, module: MachineLearningModule): { calls: Call[]; goodnessOfFit?: Call } {
    const ownCalls = AstUtils.streamAllContents(block)
                             .filter(isCall)
                             .toArray();
    const goodnessOfFit = ownCalls.find(call => calls(call, GOF_CALCULATOR));
    const callsOfGoodnessOfFit = goodnessOfFit === undefined || module.gof === undefined
                                 ? []
                                 : AstUtils.streamAllContents(module.gof)
                                           .filter(isCall)
                                           .toArray();

    return { calls: [...ownCalls, ...callsOfGoodnessOfFit], goodnessOfFit };
}

/**
 * @param caller The element that runs the pipeline `preparation` if the step is in it.
 */
function executedStepOf(step: ConcreteStep, caller: AstNode | undefined): ExecutedStep {
    const type = step.instance?.definition?.ref;
    if(type === undefined) {
        return UNKNOWN;
    }

    const names = new Set(supertypesOf(type).map(qualifiedNameOf));
    const kind = STANDARD_STEPS.find(name => names.has(`${SURROGATE_PIPELINE_MODULE}.${name}`)) ?? 'other';
    const value = kind === 'assessment-data' ? new Settings(step.instance).valueOf('data-set') : undefined;
    const dataSet = typeof value === 'string' ? value : undefined;

    return { kind, step, dataSet, caller };
}

/**
 * @returns The reference to the pipeline that the element runs, e.g. of `pipeline 'validation'` or of the argument of
 *   `'execute'('validation')`, `undefined` if it is no reference.
 */
function pipelineReferenceOf(element: AstNode): Reference | undefined {
    return isPipelineStep(element) || isValueDefinitionReference(element) ? element.definition : undefined;
}

/**
 * @param caller The element that runs the pipeline `preparation` if the pipeline is this one or part of it.
 * @param running The pipelines around this one. A pipeline that runs itself is not followed again.
 * @returns The steps that the pipeline runs.
 */
function stepsIn(pipeline: PipelineDefinition | undefined,
                 module: MachineLearningModule,
                 caller: AstNode | undefined,
                 running: ReadonlySet<PipelineDefinition>): readonly ExecutedStep[] {
    if(pipeline === undefined || running.has(pipeline)) {
        return [];
    }

    return stepsOfElements(pipeline.steps, module, caller, new Set([...running, pipeline]));
}

/**
 * @param argument An argument of `'execute'` or `'resample'`, `undefined` if the call lacks it.
 * @returns The steps that the argument runs. Another check reports an argument without steps.
 */
function stepsOfArgument(argument: Expression | undefined, module: MachineLearningModule): readonly ExecutedStep[] {
    if(argument === undefined) {
        return [UNKNOWN];
    }

    const elements = isArrayExpression(argument) ? argument.values : [argument];

    return stepsOfElements(elements, module, undefined, new Set());
}

/**
 * @param elements Steps and references to pipelines.
 * @see stepsIn
 */
function stepsOfElements(elements: readonly AstNode[],
                         module: MachineLearningModule,
                         caller: AstNode | undefined,
                         running: ReadonlySet<PipelineDefinition>): ExecutedStep[] {
    return elements.flatMap(element => {
        if(isConcreteStep(element)) {
            return [executedStepOf(element, caller)];
        }

        const pipeline = pipelineReferenceOf(element)?.ref;
        if(!isPipelineDefinition(pipeline)) {
            return [UNKNOWN];
        }

        const callerOfSteps = pipeline === module.preparation ? element : caller;

        return stepsIn(pipeline, module, callerOfSteps, running);
    });
}

/**
 * @returns The use case that the file writes out.
 */
function writtenUseCase(name: UseCase['name'], block: Block, module: MachineLearningModule): UseCase {
    const { calls: callsOfUseCase, goodnessOfFit } = callsIn(block, module);
    const executions = callsOfUseCase.filter(call => calls(call, EXECUTE))
                                     .map(call => stepsOfArgument(call.parameters[0], module));
    const resampleCalls = name === 'resampling' ? resampleCallsOf(module) : [];
    const resamplings = resampleCalls.map(({ parameters }) => ({
        learning: stepsOfArgument(parameters[1], module),
        assessment: stepsOfArgument(parameters[2], module)
    }));

    return { name, block, goodnessOfFit, executions, resamplings };
}
