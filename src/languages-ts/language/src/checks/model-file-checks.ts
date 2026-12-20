import type { LangiumCoreServices, ValidationAcceptor } from 'langium';

import type { EvoalAstType, Instance, TaskDescription } from '../generated/ast.js';
import { Settings } from './settings.js';
import { valueNodeOf } from './types/step-data.js';

/** The attribute with the name of a model file. */
const MODEL_FILE = 'model-file';

/** The last part of a path, without the slashes after it. */
const LAST_PART = /[^/]*(?=\/*$)/;

/**
 * Registers the check of the model file of `serialise to` with the language. The checkers of the DL types with a
 *   `'model-file'` use `checkModelFile`.
 */
export function registerModelFileChecks(services: LangiumCoreServices): void {
    services.validation.ValidationRegistry.register<EvoalAstType>({ TaskDescription: checkTask });
}

/**
 * Reports a `'model-file'` of the instance whose name has no extension. A name that only the run knows is not
 *   reported.
 */
export function checkModelFile(instance: Instance, accept: ValidationAcceptor): void {
    const name = new Settings(instance).valueOf(MODEL_FILE);
    const node = valueNodeOf(instance, MODEL_FILE);
    if(typeof name === 'string' && node !== undefined && !hasExtension(name)) {
        accept('error', messageFor(name), { node });
    }
}

/**
 * Reports a file of `serialise to` whose name has no extension.
 */
function checkTask(task: TaskDescription, accept: ValidationAcceptor): void {
    const name = task.modelFile;
    // the name is missing while the file is written
    if(name !== undefined && !hasExtension(name)) {
        accept('error', messageFor(name), { node: task, property: 'modelFile' });
    }
}

/**
 * @returns Whether the name of the file has an extension, as `ModelStorageFactory.extensionOf` of Java finds it. A dot
 *   in the name of a folder starts none.
 */
function hasExtension(path: string): boolean {
    const name = LAST_PART.exec(path)?.[0] ?? '';

    return name.includes('.') && !name.endsWith('.');
}

/**
 * @returns The message of Java.
 */
function messageFor(name: string): string {
    return `The name of the model file '${name}' has no extension that names its format. Add one, e.g. '.pson' or `
           + "'.onnx'.";
}
