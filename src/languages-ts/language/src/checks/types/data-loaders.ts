import { AstUtils, type Reference } from 'langium';

import {
    isMachineLearningModule,
    type DataDescription,
    type Instance,
    type TaskDescription
} from '../../generated/ast.js';
import { isList } from '../../interpreter/values.js';
import { Settings } from '../settings.js';
import { loaderMessage, structuredNamesOf } from '../structured-data.js';
import type { TypeChecker } from '../type-checker.js';
import { valueNodeOf } from './step-data.js';

/** The attributes with the features of a loader, with the features of the learning task that replace a missing one. */
const FEATURES: readonly (readonly [string, (task: TaskDescription) => readonly Reference<DataDescription>[]])[] = [
    ['input-features', task => task.inputs],
    ['output-features', task => task.outputs]
];

/** The step `'test-data-loader'` reads no structured data, as `TestDataLoaderComponent` of Java requires. */
export const TEST_DATA_LOADER = loader('test-data-loader');

/** The step `'training-data-loader'` reads no structured data, as `TrainingDataLoaderComponent` of Java requires. */
export const TRAINING_DATA_LOADER = loader('training-data-loader');

/**
 * @returns The data that the loader reads: the stated features and, in an MLL file, those of the learning task for
 *   an attribute that is left out.
 */
function featuresOf(instance: Instance): unknown[] {
    const module = AstUtils.getContainerOfType(instance, isMachineLearningModule);
    const settings = new Settings(instance);
    const features: unknown[] = [];
    for(const [attribute, featuresOfTask] of FEATURES) {
        const value = settings.valueOf(attribute);
        if(value !== undefined && isList(value)) {
            features.push(...value);
        } else if(valueNodeOf(instance, attribute) === undefined && module?.task !== undefined) {
            features.push(...featuresOfTask(module.task).map(({ ref }) => ref));
        }
    }

    return features;
}

/**
 * @param name The name of the loader's type.
 * @returns The checker of the loader. It has one message for all features, at the type of the component.
 */
function loader(name: string): TypeChecker {
    return {
        type: `de.evoal.surrogate.pipeline.${name}`,
        check: (instance, accept) => {
            const names = structuredNamesOf(featuresOf(instance));
            if(names.length > 0) {
                accept('error', loaderMessage(name, names), { node: instance, property: 'definition' });
            }
        }
    };
}
