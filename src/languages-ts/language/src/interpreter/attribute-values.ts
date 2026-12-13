import type { Expression, Instance } from '../generated/ast.js';
import { attributesOf } from '../scope-provider.js';
import { computed, incomplete, type Computed, type NotComputable } from './evaluation.js';

/**
 * Finds the expression of an attribute of an instance: the one that the instance assigns, or the DL default. The
 *   type of the instance may declare an inherited attribute again, so the name decides.
 *
 * @returns The expression, `undefined` if the attribute has neither a value nor a default. The result is incomplete
 *   if the instance does not set the attribute, but has one whose name links to nothing: it can be this one,
 *   misspelled, so the default says nothing.
 */
export function attributeExpressionOf(instance: Instance,
                                      name: string | undefined): Computed<Expression | undefined> | NotComputable {
    const assignment = instance.attributes.find(attribute => attribute.definition?.ref?.name === name);
    if(assignment !== undefined) {
        return assignment.value === undefined
               ? incomplete(`the attribute '${name}' has no value`)
               : computed(assignment.value);
    }

    const unresolved = instance.attributes.find(attribute => attribute.definition?.ref === undefined);
    if(unresolved !== undefined) {
        return incomplete(`the attribute ${unresolved.definition?.$refText} links to nothing`);
    }

    const definition = attributesOf(instance.definition?.ref).find(attribute => attribute.name === name);

    return computed(definition?.initialisation);
}
