import type { AstNode } from 'langium';

import { isAttributeDefinition, isInstance, type Instance } from './generated/ast.js';
import { qualifiedNameOf } from './names.js';

/** The annotation type of an attribute that refers to one of the data that the problem gives. */
export const ONE_OF = 'de.evoal.optimisation.core.OneOf';

/** The annotation type of a number that keeps the boundaries of data. */
export const WITHIN_BOUNDARIES_OF = 'de.evoal.optimisation.core.WithinBoundariesOf';

/**
 * @returns Whether the annotation is an `@OneOf` or a `@WithinBoundariesOf`, whose expressions name an attribute and
 *   have no value.
 */
export function isDataReferenceAnnotation(annotation: Instance): boolean {
    const type = annotation.definition?.ref;
    const name = type === undefined ? undefined : qualifiedNameOf(type);

    return name === ONE_OF || name === WITHIN_BOUNDARIES_OF;
}

/**
 * @returns Whether the node is an `@OneOf` or a `@WithinBoundariesOf` on an attribute, where names of attributes link.
 */
export function namesAttributes(node: AstNode): boolean {
    return isInstance(node)
        && node.$containerProperty === 'constraints'
        && isAttributeDefinition(node.$container)
        && isDataReferenceAnnotation(node);
}
