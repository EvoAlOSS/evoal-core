import { AstUtils, type AstNode, type LangiumCoreServices, type ValidationAcceptor } from 'langium';

import {
    isCall,
    isCallStatement,
    isInstance,
    type Call,
    type ClassDefinition,
    type EvoalAstType,
    type MachineLearningModule,
    type Statement
} from '../generated/ast.js';
import { qualifiedNameOf } from '../names.js';
import { supertypesOf } from '../scope-provider.js';
import { EXECUTE } from './execute-checks.js';
import { Settings } from './settings.js';
import {
    calls,
    GOF_CALCULATOR,
    stepsOfExecute,
    TRAINING_DATA_SET,
    useCasesOf,
    type ExecutedStep
} from './use-cases.js';

/** The function of `specify gof` that stores the prediction error data of an SVR with the model. */
const PREDICTIVE_ERROR = 'de.evoal.surrogate.adaption.interval.ml.predictive-error';

/** The model whose prediction error data `'predictive-error'` calculates. */
const EPSILON_SVR = 'de.evoal.surrogate.smile.ml.epsilon-svr';

/** The functions whose places among the statements decide the model that `'predictive-error'` gets. */
const RUN_FUNCTIONS = [EXECUTE, GOF_CALCULATOR, PREDICTIVE_ERROR];

/** What the run knows at a statement of a use case. A value that only the run knows is `undefined`. */
interface RunState {
    /** The type of the model that the last `'model-learner'` learned, `undefined` also before the first one. */
    readonly model?: ClassDefinition;

    /** The data set that `specify gof` assesses, as `GoodnessOfFit` of Java. */
    readonly dataSet?: string;
}

/** Records the model of the state for the calls of `'predictive-error'` if they calculate in this state. */
type Calculate = (calculations: readonly Call[], state: RunState) => void;

/** The state of the run before its first statement: no model, and the training rows are assessed. */
const START: RunState = { dataSet: TRAINING_DATA_SET };

/** The state of the run after a statement whose effect only the run knows. */
const UNKNOWN: RunState = {};

/**
 * Registers the check of the model of `'predictive-error'` with the language.
 */
export function registerPredictiveErrorChecks(services: LangiumCoreServices): void {
    services.validation.ValidationRegistry.register<EvoalAstType>({ MachineLearningModule: checkPredictiveError });
}

/**
 * Reports a call of `'predictive-error'` in an MLL module that calculates the data of a model that is no
 *   `'epsilon-svr'`, also of a `'multi-model'` with an SVR part, with the message of `PredictiveErrorCalculator` of
 *   Java, once for each such model.
 *
 * Java calculates the data of the model that the last `'model-learner'` before the call learned: the `'model'` of the
 *   step, or the model of `specify model` if the step leaves it out (`ModelLearnerComponent` and `UseCaseDerivation`).
 *   The use cases run one after the other in one state: learning, testing and resampling. The calculation runs only
 *   while the training rows are assessed, so not in testing. `'resample'` learns and assesses each part in a state of
 *   its own (`ResampleFunction`), so it neither calculates nor changes the state. A call whose model or data set only
 *   the run knows is not reported, e.g. after a step whose type links to nothing, in a loop, or if the type of the
 *   model links to nothing.
 */
function checkPredictiveError(module: MachineLearningModule, accept: ValidationAcceptor): void {
    for(const [call, models] of modelsOfCalculations(module)) {
        for(const model of models) {
            const isSvr = supertypesOf(model).some(supertype => qualifiedNameOf(supertype) === EPSILON_SVR);
            if(!isSvr) {
                accept('error',
                       `'predictive-error' needs an 'epsilon-svr' as model, but the model is '${model.name}'. The `
                       + `prediction interval exists only for a plain 'epsilon-svr', not for a part of a `
                       + `'multi-model'.`,
                       { node: call, property: 'function' });
            }
        }
    }
}

/**
 * @returns Whether the node contains a call of a function that decides the model of `'predictive-error'`.
 */
function containsRunFunction(node: AstNode): boolean {
    return AstUtils.streamAllContents(node)
                   .filter(isCall)
                   .some(call => RUN_FUNCTIONS.some(name => calls(call, name)));
}

/**
 * @returns The type of the model of the `'model-learner'`: its `'model'`, or the model of `specify model` if it leaves
 *   it out, `undefined` if only the run knows it.
 */
function modelOfLearner({ step }: ExecutedStep, module: MachineLearningModule): ClassDefinition | undefined {
    const specified = module.model?.definition?.ref;
    const instance = step?.instance;
    if(instance === undefined) {
        return specified;
    }

    const settings = new Settings(instance);
    const isSet = instance.attributes.some(attribute => attribute.definition?.ref?.name === 'model');
    if(!isSet) {
        // an attribute that links to nothing can be a misspelled 'model'
        return settings.isComplete() ? specified : undefined;
    }

    const model = settings.valueOf('model');

    return isInstance(model) ? model.definition?.ref : undefined;
}

/**
 * Follows the use cases of the module in the order of the run.
 *
 * @returns The calls of `'predictive-error'` with the types of the models whose data they calculate, as far as the
 *   file decides them.
 */
function modelsOfCalculations(module: MachineLearningModule): Map<Call, Set<ClassDefinition>> {
    const result = new Map<Call, Set<ClassDefinition>>();
    const calculationsOfGof = module.gof === undefined
                              ? []
                              : AstUtils.streamAllContents(module.gof)
                                        .filter(isCall)
                                        .filter(call => calls(call, PREDICTIVE_ERROR))
                                        .toArray();
    const calculate: Calculate = (calculations, state) => {
        const model = state.model;
        if(model === undefined || state.dataSet !== TRAINING_DATA_SET) {
            return;
        }

        for(const call of calculations) {
            const models = result.get(call) ?? new Set<ClassDefinition>();
            result.set(call, models.add(model));
        }
    };

    let state = START;
    for(const { name, block, executions } of useCasesOf(module).withStatements) {
        if(block !== undefined) {
            state = block.statements.reduce((current, statement) => stateAfterStatement(statement, current, module,
                                                                                        calculationsOfGof, calculate),
                                            state);
        } else if(name !== 'resampling') {
            // a derived learning or testing runs its steps and then 'gof-calculator'
            state = executions.reduce((current, steps) => stateAfterSteps(steps, current, module), state);
            calculate(calculationsOfGof, state);
        }
    }

    return result;
}

/**
 * @param calculationsOfGof The calls of `'predictive-error'` in `specify gof`.
 * @returns The state of the run after the statement.
 */
function stateAfterStatement(statement: Statement,
                             state: RunState,
                             module: MachineLearningModule,
                             calculationsOfGof: readonly Call[],
                             calculate: Calculate): RunState {
    const call = isCallStatement(statement) ? statement.call : undefined;
    if(call === undefined || call.parameters.some(containsRunFunction)) {
        return containsRunFunction(statement) ? UNKNOWN : state;
    }

    if(calls(call, EXECUTE)) {
        return stateAfterSteps(stepsOfExecute(call, module), state, module);
    }

    if(calls(call, GOF_CALCULATOR)) {
        calculate(calculationsOfGof, state);
    } else if(calls(call, PREDICTIVE_ERROR)) {
        calculate([call], state);
    }

    return state;
}

/**
 * @returns The state of the run after an `'execute'` of the steps: a `'model-learner'` replaces the model when the
 *   steps end, and `'assessment-data'` chooses the data set.
 */
function stateAfterSteps(steps: readonly ExecutedStep[], state: RunState, module: MachineLearningModule): RunState {
    return steps.reduce((current, step) => {
        switch(step.kind) {
            case 'assessment-data':
                return { ...current, dataSet: step.dataSet };
            case 'model-learner':
                return { ...current, model: modelOfLearner(step, module) };
            case 'unknown':
                return UNKNOWN;
            default:
                return current;
        }
    }, state);
}
