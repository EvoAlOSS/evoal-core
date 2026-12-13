import type { LangiumCoreServices, ValidationAcceptor } from 'langium';

import type { EvoalAstType, Instance } from '../generated/ast.js';
import { qualifiedNameOf } from '../names.js';
import { supertypesOf } from '../scope-provider.js';
import type { TypeChecker } from './type-checker.js';
import { ALGORITHM } from './types/algorithm.js';
import { MIXED_FUNCTION } from './types/mixed-function.js';

/**
 * The checkers of the rules for one DL type, one line for each.
 */
export const TYPE_CHECKERS: readonly TypeChecker[] = [
    ALGORITHM,
    MIXED_FUNCTION
];

/**
 * Registers the checks of the DL types with the language.
 */
export function registerTypeCheckers(services: LangiumCoreServices): void {
    services.validation.ValidationRegistry.register<EvoalAstType>({ Instance: checkInstance });
}

/**
 * Checks an instance with the checkers of its type and supertypes.
 */
function checkInstance(instance: Instance, accept: ValidationAcceptor): void {
    const types = supertypesOf(instance.definition?.ref);
    const names = new Set(types.map(qualifiedNameOf));
    const checkers = TYPE_CHECKERS.filter(checker => names.has(checker.type));
    for(const checker of checkers) {
        checker.check(instance, accept);
    }
}
