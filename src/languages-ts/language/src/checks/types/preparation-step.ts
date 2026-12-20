import { AstUtils, type ValidationAcceptor } from 'langium';

import { isArrayType, isMachineLearningModule, type Instance } from '../../generated/ast.js';
import { isList } from '../../interpreter/values.js';
import { qualifiedNameOf } from '../../names.js';
import { attributesOf } from '../../scope-provider.js';
import { Settings } from '../settings.js';
import { SURROGATE_PIPELINE_MODULE, type TypeChecker } from '../type-checker.js';
import { checkFeaturesOfTask } from './learning-task-features.js';
import { valueNodeOf } from './step-data.js';

/** The attribute that only the stored prediction pipeline sets. */
const INVERSE = `${SURROGATE_PIPELINE_MODULE}.invertible-preparation-step.inverse`;

/**
 * A preparation step of an MLL file transforms features of the learning task, does not state `inverse` and states all
 *   of its fitted parameters, with one value for each feature, or none.
 */
export const PREPARATION_STEP: TypeChecker = {
    type: `${SURROGATE_PIPELINE_MODULE}.preparation-step`,
    check: (instance, accept) => {
        if(!AstUtils.hasContainerOfType(instance, isMachineLearningModule)) {
            return;
        }

        checkFeaturesOfTask(instance, accept);
        checkInverse(instance, accept);
        checkParameters(instance, accept);
    }
};

/**
 * Reports a stated `inverse`.
 */
function checkInverse(instance: Instance, accept: ValidationAcceptor): void {
    const stated = instance.attributes.find(({ definition }) => {
        const attribute = definition?.ref;

        return attribute !== undefined && qualifiedNameOf(attribute) === INVERSE;
    });
    if(stated !== undefined) {
        accept('error',
               `'inverse' of '${nameOf(instance)}' is derived for the stored prediction pipeline and must not be `
               + 'stated. Remove it.',
               { node: stated, property: 'definition' });
    }
}

/**
 * Reports parameters that are only stated in part, and each whose number of values differs from the number of features.
 *   The parameters are the optional array attributes, as for `PredictionPipeline` of Java.
 */
function checkParameters(instance: Instance, accept: ValidationAcceptor): void {
    const name = nameOf(instance);
    const settings = new Settings(instance);
    const names = attributesOf(instance.definition?.ref).filter(({ optional, type }) => optional && isArrayType(type))
                                                        .map(parameter => parameter.name!);
    const parameters = [...new Set(names)];
    const stated = parameters.filter(parameter => valueNodeOf(instance, parameter) !== undefined);
    const missing = parameters.filter(parameter => !stated.includes(parameter));

    const features = settings.valueOf('features');
    const numberOfFeatures = features !== undefined && isList(features) ? features.length : undefined;
    for(const parameter of stated) {
        const values = settings.valueOf(parameter);
        if(numberOfFeatures !== undefined && values !== undefined && isList(values)
                && values.length !== numberOfFeatures) {
            accept('error',
                   `'${parameter}' of '${name}' has ${count(values.length, 'value')}, but the step has `
                   + `${count(numberOfFeatures, 'feature')}. State one value for each feature.`,
                   { node: valueNodeOf(instance, parameter)! });
        }
    }

    // an attribute that seems to be missing can be a misspelled one
    if(stated.length > 0 && missing.length > 0 && settings.isComplete()) {
        accept('error',
               `'${name}' states ${quoted(stated)} but not ${quoted(missing)}. State all fitted parameters or none.`,
               { node: instance, property: 'definition' });
    }
}

/**
 * @returns The number with its noun, e.g. `1 value` or `2 values`.
 */
function count(number: number, noun: string): string {
    return `${number} ${noun}${number === 1 ? '' : 's'}`;
}

/**
 * @returns The name of the DL type of the step.
 */
function nameOf(instance: Instance): string | undefined {
    return instance.definition?.ref?.name;
}

function quoted(names: readonly string[]): string {
    return names.map(name => `'${name}'`)
                .join(', ');
}
