import { AstUtils, type AstNode, type LangiumCoreServices, type Reference, type ValidationAcceptor } from 'langium';

import {
    isArrayExpression,
    isDataDescription,
    isMachineLearningModule,
    isStep,
    isTypeDefinitionReference,
    type ConcreteStep,
    type DataDescription,
    type EvoalAstType,
    type Instance,
    type MachineLearningModule
} from '../../generated/ast.js';
import { ConstantEvaluator } from '../../interpreter/constant-evaluator.js';
import { isList, type Value } from '../../interpreter/values.js';
import { checkModelFile } from '../model-file-checks.js';
import { SURROGATE_PIPELINE_MODULE, type TypeChecker } from '../type-checker.js';
import { stepOf, valueNodeOf } from './step-data.js';

/** The features of the learning task of an MLL module. Those that link to nothing are left out. */
interface TaskFeatures {
    readonly inputs: ReadonlySet<DataDescription>;
    readonly outputs: ReadonlySet<DataDescription>;

    /**
     * The data of a row of the module: the features and the data that `assessing with` and a written-out
     *   `specify resampling` name outside of steps, e.g. the feature of `'given-blocks'`.
     */
    readonly ofRows: ReadonlySet<DataDescription>;

    /** Whether the names of all features link. Otherwise data that seems to be outside the task can be in it. */
    readonly isComplete: boolean;
}

/** Data that a step names, with the place of the name. */
interface NamedData {
    readonly data: DataDescription;
    readonly place: Parameters<ValidationAcceptor>[2];
}

/** The lists of data of a step. */
const STEP_DATA = ['reads', 'writes'] as const;

/** The step `'assessment-data'` of an MLL file names only features of the learning task. */
export const ASSESSMENT_DATA = learningStep('assessment-data');

/**
 * The step `'model-learner'` of an MLL file names only features of the learning task, and its `'model-file'` has an
 *   extension.
 */
export const MODEL_LEARNER = learningStep('model-learner', checkModelFile);

/** The step `'model-prediction'` of an MLL file names only features of the learning task. */
export const MODEL_PREDICTION = learningStep('model-prediction');

/**
 * The `'model-file'` of the step `'trained-model'` has an extension, and in an MLL file the step names only features of
 *   the learning task.
 */
export const TRAINED_MODEL = learningStep('trained-model', checkModelFile);

/**
 * Reports each data in `reads`, `writes`, `'input-features'`, `'output-features'` and `features` of a step of an MLL
 *   file that is no feature of the learning task, once for each list. A step of a generator file has no learning task.
 *   Data in `reads` and `writes` that a row of the module does not have is reported for every step by
 *   {@link registerStepDataChecks}.
 *
 * @param isReported Whether another check reports the data already.
 */
export function checkFeaturesOfTask(instance: Instance,
                                    accept: ValidationAcceptor,
                                    isReported: (data: DataDescription) => boolean = () => false): void {
    const features = taskFeaturesOf(instance);
    const step = stepOf(instance);
    if(features === undefined || !features.isComplete || step === undefined) {
        return;
    }

    const { inputs, outputs, ofRows } = features;
    const all = new Set([...inputs, ...outputs]);
    const component = instance.definition?.ref?.name;
    const check = (list: string, named: readonly NamedData[], allowed: ReadonlySet<DataDescription>, kind: string) => {
        const unreported = named.filter(({ data }) => !isReported(data));
        reportOutside(list, component, unreported, allowed, kind, accept);
    };

    for(const keyword of STEP_DATA) {
        const named = dataOfStep(step, keyword).filter(({ data }) => ofRows.has(data));
        check(keyword, named, all, 'input or output');
    }

    check('input-features', dataOf(instance, 'input-features'), inputs, 'input');
    check('output-features', dataOf(instance, 'output-features'), outputs, 'output');
    check('features', dataOf(instance, 'features'), all, 'input or output');
}

/**
 * Registers the check of the data in `reads` and `writes` of every step of an MLL file with the language. Java
 *   converts a step only with data that a row of the module has (`MLLModelConverter`).
 */
export function registerStepDataChecks(services: LangiumCoreServices): void {
    services.validation.ValidationRegistry.register<EvoalAstType>({ ConcreteStep: checkDataOfRows });
}

/**
 * @returns The features of the learning task of the MLL module that contains the node, `undefined` in another file or
 *   without a learning task.
 */
export function taskFeaturesOf(node: AstNode): TaskFeatures | undefined {
    const module = AstUtils.getContainerOfType(node, isMachineLearningModule);
    const task = module?.task;
    if(module === undefined || task === undefined) {
        return undefined;
    }

    const isComplete = [...task.inputs, ...task.outputs].every(({ ref }) => ref !== undefined);
    const inputs = linked(task.inputs);
    const outputs = linked(task.outputs);
    const ofRows = new Set([...inputs, ...outputs, ...dataOutsideStepsOf(module)]);

    return { inputs, outputs, ofRows, isComplete };
}

/**
 * Reports each data in `reads` and `writes` of a step of an MLL file that a row of the module does not have, once for
 *   each list.
 */
function checkDataOfRows(step: ConcreteStep, accept: ValidationAcceptor): void {
    const features = taskFeaturesOf(step);
    if(features === undefined || !features.isComplete) {
        return;
    }

    const component = step.instance?.definition?.ref?.name;
    for(const keyword of STEP_DATA) {
        reportOutside(keyword, component, dataOfStep(step, keyword), features.ofRows, 'input or output', accept);
    }
}

/**
 * @returns The data that `assessing with` and a written-out `specify resampling` of the module name outside of steps,
 *   e.g. the feature of `'given-blocks'`, as `EClassProvider` of Java adds them to the features of a row.
 */
function dataOutsideStepsOf(module: MachineLearningModule): DataDescription[] {
    const resampling = module.resamplingUseCase === undefined ? [] : [module.resamplingUseCase];
    const roots: AstNode[] = [...module.task?.resampling ?? [], ...resampling];

    return roots.flatMap(dataOutsideSteps);
}

/**
 * @returns The data that the node and its contents name, without the contents of steps.
 */
function dataOutsideSteps(node: AstNode): DataDescription[] {
    if(isStep(node)) {
        return [];
    }

    const data = isTypeDefinitionReference(node) ? node.definition?.ref : undefined;
    const own = isDataDescription(data) ? [data] : [];
    const contents = AstUtils.streamContents(node)
                             .toArray()
                             .flatMap(dataOutsideSteps);

    return [...own, ...contents];
}

/**
 * @returns The data that the instance names in the attribute, also through constants, without the names that link to
 *   nothing.
 */
export function dataOf(instance: Instance, attribute: string): NamedData[] {
    const expression = valueNodeOf(instance, attribute);
    if(expression === undefined) {
        return [];
    }

    const evaluator = new ConstantEvaluator();
    const elements = isArrayExpression(expression) ? expression.values : [expression];

    return elements.flatMap(node => {
        const evaluation = evaluator.evaluate(node);
        const value = evaluation.kind === 'value' ? evaluation.value : [];
        const values: readonly Value[] = isList(value) ? value : [value];

        return values.filter(isDataDescription)
                     .map(data => ({ data, place: { node } }));
    });
}

/**
 * @returns The data that the step names in the list, without the names that link to nothing.
 */
function dataOfStep(step: ConcreteStep, keyword: (typeof STEP_DATA)[number]): NamedData[] {
    return step[keyword].flatMap(node => {
        const data = node.definition?.ref;

        return isDataDescription(data) ? [{ data, place: { node } }] : [];
    });
}

/**
 * @param name The name of the step's type.
 * @param checkFile Checks the model file of the step.
 * @returns The checker of the features of the step and of its model file.
 */
function learningStep(name: string, checkFile?: TypeChecker['check']): TypeChecker {
    return {
        type: `${SURROGATE_PIPELINE_MODULE}.${name}`,
        check: (instance, accept) => {
            checkFeaturesOfTask(instance, accept);
            checkFile?.(instance, accept);
        }
    };
}

/**
 * Reports each data that the list names but the allowed data do not contain, once.
 *
 * @param kind The kind of the allowed features, e.g. `input or output`.
 */
function reportOutside(list: string,
                       component: string | undefined,
                       named: readonly NamedData[],
                       allowed: ReadonlySet<DataDescription>,
                       kind: string,
                       accept: ValidationAcceptor): void {
    const reported = new Set<DataDescription>();
    for(const { data, place } of named) {
        if(allowed.has(data) || reported.has(data)) {
            continue;
        }

        reported.add(data);
        accept('error',
               `'${list}' of '${component}' contains '${data.name}', which is not an ${kind} feature of the learning `
               + 'task. Remove it, or add it to the features of the learning task.',
               place);
    }
}

/**
 * @returns The data that the references link to.
 */
function linked(references: readonly Reference<DataDescription>[]): ReadonlySet<DataDescription> {
    return new Set(references.map(({ ref }) => ref).filter(data => data !== undefined));
}
