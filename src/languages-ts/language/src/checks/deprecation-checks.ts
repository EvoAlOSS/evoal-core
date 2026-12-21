import type { DiagnosticInfo, LangiumCoreServices, ValidationAcceptor } from 'langium';

import type { EvoalAstType, IntType } from '../generated/ast.js';

/** The old name of the type `integer`, which the grammar of the DL still accepts. */
export const DEPRECATED_INTEGER = 'int';

/** The tag `Deprecated` of LSP, with which an editor strikes the text through. */
const DEPRECATED: NonNullable<DiagnosticInfo<IntType>['tags']>[number] = 2;

/**
 * Registers the checks of deprecated syntax with the language.
 */
export function registerDeprecationChecks(services: LangiumCoreServices): void {
    services.validation.ValidationRegistry.register<EvoalAstType>({
        IntType: checkNameOfInteger
    });
}

/**
 * Reports a type that is written `int` instead of `integer`, at the word. Both give the same type.
 */
function checkNameOfInteger(type: IntType, accept: ValidationAcceptor): void {
    const isDeprecated = type.$cstNode?.text === DEPRECATED_INTEGER;
    if(isDeprecated) {
        accept('warning', `'${DEPRECATED_INTEGER}' is deprecated, use 'integer'.`,
               { node: type, keyword: DEPRECATED_INTEGER, tags: [DEPRECATED] });
    }
}
