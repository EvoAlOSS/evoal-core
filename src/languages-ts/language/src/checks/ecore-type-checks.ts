import type { LangiumCoreServices, ValidationAcceptor } from 'langium';

import {
    isStructuredDataDescription,
    type EvoalAstType,
    type Instance,
    type StructuredDataDescription
} from '../generated/ast.js';
import { isList } from '../interpreter/values.js';
import { qualifiedNameOf } from '../names.js';
import { isAnnotation } from '../scope-provider.js';
import { Settings } from './settings.js';

/** The module of the types of Ecore models. */
const ECORE_MODULE = 'de.evoal.core.ecore';

/** The type of data whose class `@EcoreType` names. */
const ECORE_MODEL = `${ECORE_MODULE}.ecore-model`;

/** The annotation type that names the class of data of an Ecore model. */
export const ECORE_TYPE = `${ECORE_MODULE}.EcoreType`;

/**
 * Registers the checks of `@EcoreType` with the language.
 */
export function registerEcoreTypeChecks(services: LangiumCoreServices): void {
    services.validation.ValidationRegistry.register<EvoalAstType>({
        Instance: checkEcoreType,
        StructuredDataDescription: checkHasEcoreType
    });
}

/**
 * Reports an `@EcoreType` on anything but data of type `'ecore-model'`, and one whose class cannot be loaded. Whether
 *   the files and the class exist is not checked. The messages on missing `files`, on a `root` without `#` and on one
 *   whose file is not in `files` are those of Java's `EcoreModels`. The ones on other data and on a `root` without a
 *   class after the `#` exist only here.
 */
function checkEcoreType(annotation: Instance, accept: ValidationAcceptor): void {
    if(!isAnnotation(annotation) || !isEcoreType(annotation)) {
        return;
    }

    const data = annotation.$container;
    const isStructured = isStructuredDataDescription(data);
    if(isStructured && data.type?.ref === undefined) {
        // the name of the type links to nothing, which is reported
        return;
    }

    if(!isStructured || !isEcoreModel(data)) {
        accept('error', "@EcoreType is only allowed on data of type 'ecore-model'.",
               { node: annotation, property: 'definition' });

        return;
    }

    for(const problem of problemsOf(annotation)) {
        accept('error', `The @EcoreType of the data '${data.name}' cannot be loaded: ${problem}.`,
               { node: annotation });
    }
}

/**
 * Reports data of type `'ecore-model'` that has no or several `@EcoreType`, with the message of Java.
 */
function checkHasEcoreType(data: StructuredDataDescription, accept: ValidationAcceptor): void {
    if(!isEcoreModel(data)) {
        return;
    }

    const isComplete = data.constraints.every(annotation => annotation.definition?.ref !== undefined);
    const count = data.constraints.filter(isEcoreType).length;
    if(isComplete && count !== 1) {
        accept('error', `The data '${data.name}' needs exactly one @EcoreType, but has ${count}.`,
               { node: data, property: 'name' });
    }
}

/**
 * @returns Whether the data is an Ecore model.
 */
function isEcoreModel(data: StructuredDataDescription): boolean {
    const type = data.type?.ref;

    return type !== undefined && qualifiedNameOf(type) === ECORE_MODEL;
}

/**
 * @returns Whether the annotation is an `@EcoreType`.
 */
function isEcoreType(annotation: Instance): boolean {
    const type = annotation.definition?.ref;

    return type !== undefined && qualifiedNameOf(type) === ECORE_TYPE;
}

/**
 * @returns Why the class that the annotation names cannot be loaded. A value that is missing or of another type has
 *   its own error.
 */
function problemsOf(annotation: Instance): string[] {
    const settings = new Settings(annotation);
    const files = settings.valueOf('files');
    const root = settings.valueOf('root');
    if(files === undefined || !isList(files) || typeof root !== 'string') {
        return [];
    }

    if(files.length === 0) {
        return ["'files' names no file"];
    }

    const hash = root.indexOf('#');
    if(hash < 0) {
        return [`'root' (${root}) has no '#': write it as <file>#//<class>`];
    }

    const file = root.substring(0, hash);
    if(!files.includes(file)) {
        return [`'root' (${root}) names the file '${file}', which is not in 'files'`];
    }

    const namesClass = /^\/\/[^/]/.test(root.substring(hash + 1));

    return namesClass ? [] : [`'root' (${root}) names no class: write it as <file>#//<class>`];
}
