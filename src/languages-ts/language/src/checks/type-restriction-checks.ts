import type { LangiumCoreServices, ValidationAcceptor } from 'langium';

import type { ClassDefinition, EvoalAstType, Instance } from '../generated/ast.js';
import { qualifiedNameOf } from '../names.js';
import { supertypesOf } from '../scope-provider.js';
import { CONSTRAINTS_MODULE } from './annotation-checker.js';
import { VARIABLE, WHY_VARIABLE_IS_FINAL } from './types/genetic-programming.js';

/** The annotation type of the types whose instances only EvoAl creates. */
export const INTERNAL = `${CONSTRAINTS_MODULE}.Internal`;

/** Why a final type cannot be extended, by its qualified name, for the types whose reason is not obvious. */
const WHY_FINAL: ReadonlyMap<string, string> = new Map([
    [VARIABLE, WHY_VARIABLE_IS_FINAL]
]);

/**
 * Registers the checks of internal and final types with the language: no file writes an instance of an internal type
 *   (`@Internal {}`) or of a subtype of one, no type extends a final type (`final type`), and no type is abstract and
 *   final.
 */
export function registerTypeRestrictionChecks(services: LangiumCoreServices): void {
    services.validation.ValidationRegistry.register<EvoalAstType>({
        ClassDefinition: [checkSupertypeIsNotFinal, checkTypeIsNotAbstractAndFinal],
        Instance: checkTypeIsNotInternal
    });
}

/**
 * @returns The type itself or the nearest of its supertypes that is annotated with `@Internal`, `undefined` if none is.
 */
function internalTypeOf(type: ClassDefinition | undefined): ClassDefinition | undefined {
    return supertypesOf(type).find(current => current.constraints.some(isInternal));
}

/**
 * @returns Whether the annotation is `@Internal`.
 */
function isInternal(annotation: Instance): boolean {
    const type = annotation.definition?.ref;

    return type !== undefined && qualifiedNameOf(type) === INTERNAL;
}

/**
 * Reports a type whose direct supertype is final, at the `extends` of the subtype. A subtype of the reported type is
 *   not reported again.
 */
function checkSupertypeIsNotFinal(definition: ClassDefinition, accept: ValidationAcceptor): void {
    const supertype = definition.superType?.ref;
    if(supertype?.final !== true) {
        return;
    }

    const why = WHY_FINAL.get(qualifiedNameOf(supertype) ?? '');
    const message = `The type '${definition.name}' extends '${supertype.name}', which is final: no type can extend it.`;
    accept('error', why === undefined ? message : `${message} ${why}`, { node: definition, property: 'superType' });
}

/**
 * Reports an instance whose type is internal or extends an internal type: only EvoAl creates such instances.
 */
function checkTypeIsNotInternal(instance: Instance, accept: ValidationAcceptor): void {
    const type = instance.definition?.ref;
    const internal = internalTypeOf(type);
    if(type === undefined || internal === undefined) {
        return;
    }

    const subject = internal === type
                    ? `The type '${type.name}' is internal`
                    : `The type '${type.name}' extends the internal type '${internal.name}'`;
    accept('error', `${subject}: only EvoAl creates its instances, and a file cannot write one.`,
           { node: instance, property: 'definition' });
}

/**
 * Reports a type that is abstract and final, since it could never have an instance.
 */
function checkTypeIsNotAbstractAndFinal(definition: ClassDefinition, accept: ValidationAcceptor): void {
    if(definition.abstract && definition.final) {
        accept('error',
               `The type '${definition.name}' is abstract and final, so it can have no instances: an abstract type `
               + 'has none of its own, and no type can extend a final one.',
               { node: definition, property: 'final' });
    }
}
