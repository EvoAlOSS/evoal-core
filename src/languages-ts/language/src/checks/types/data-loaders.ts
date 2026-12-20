import { AstUtils, type Reference, type ValidationAcceptor } from 'langium';

import {
    isMachineLearningModule,
    isStructuredDataDescription,
    type DataDescription,
    type Instance,
    type TaskDescription
} from '../../generated/ast.js';
import { isList } from '../../interpreter/values.js';
import { Settings } from '../settings.js';
import { loaderMessage, structuredNamesOf } from '../structured-data.js';
import { SURROGATE_PIPELINE_MODULE, type TypeChecker } from '../type-checker.js';
import { checkFeaturesOfTask } from './learning-task-features.js';
import { valueNodeOf } from './step-data.js';

/** The attributes with the features of a loader, with the features of the learning task that replace a missing one. */
const FEATURES: readonly (readonly [string, (task: TaskDescription) => readonly Reference<DataDescription>[]])[] = [
    ['input-features', task => task.inputs],
    ['output-features', task => task.outputs]
];

/**
 * The step `'test-data-loader'` reads no structured data, as `TestDataLoaderComponent` of Java requires, and in an MLL
 *   file it has files and names only features of the learning task.
 */
export const TEST_DATA_LOADER = loader('test-data-loader', checkTestFiles);

/**
 * The step `'training-data-loader'` reads no structured data, as `TrainingDataLoaderComponent` of Java requires, and in
 *   an MLL file it names only features of the learning task.
 */
export const TRAINING_DATA_LOADER = loader('training-data-loader');

/**
 * Reports a loader of an MLL file without test data: `'testing-files'` is empty, or it is left out and the learning
 *   task has no `testing with`.
 */
function checkTestFiles(instance: Instance, accept: ValidationAcceptor): void {
    const task = AstUtils.getContainerOfType(instance, isMachineLearningModule)?.task;
    const settings = new Settings(instance);
    // a file list that seems to be missing can be a misspelled one
    if(task === undefined || !settings.isComplete()) {
        return;
    }

    const node = valueNodeOf(instance, 'testing-files');
    const files = node === undefined ? task.testingData : settings.valueOf('testing-files');
    if(Array.isArray(files) && files.length === 0) {
        accept('error',
               "'test-data-loader' has no test data. State files in its 'testing-files', or leave it out and add "
               + "'testing with [\"<file>\"]' to 'specify learning-task'.",
               node === undefined ? { node: instance, property: 'definition' } : { node });
    }
}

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
 * @param checkFiles Checks the files of the loader.
 * @returns The checker of the loader. It has one message for all structured features, at the type of the component.
 */
function loader(name: string, checkFiles?: TypeChecker['check']): TypeChecker {
    return {
        type: `${SURROGATE_PIPELINE_MODULE}.${name}`,
        check: (instance, accept) => {
            const names = structuredNamesOf(featuresOf(instance));
            if(names.length > 0) {
                accept('error', loaderMessage(name, names), { node: instance, property: 'definition' });
            }

            checkFeaturesOfTask(instance, accept, isStructuredDataDescription);
            checkFiles?.(instance, accept);
        }
    };
}
