import type { LangiumCoreServices, ValidationAcceptor } from 'langium';

import type { EvoalAstType, Instance } from '../generated/ast.js';
import { qualifiedNameOf } from '../names.js';
import { supertypesOf } from '../scope-provider.js';
import type { TypeChecker } from './type-checker.js';
import { ALGORITHM } from './types/algorithm.js';
import { CONSTRAINT_VALIDATION } from './types/constraint-validation.js';
import { CSV_WRITER, READER, SPLIT_WRITER_DATA, TEMPLATE, WRITER } from './types/data-files.js';
import { TEST_DATA_LOADER, TRAINING_DATA_LOADER } from './types/data-loaders.js';
import { GIVEN_BLOCKS } from './types/given-blocks.js';
import {
    ASSESSMENT_DATA,
    MODEL_LEARNER,
    MODEL_PREDICTION,
    TRAINED_MODEL
} from './types/learning-task-features.js';
import { MEMORY_MODEL_READER } from './types/memory-model-reader.js';
import { MIXED_FUNCTION } from './types/mixed-function.js';
import { PREPARATION_STEP } from './types/preparation-step.js';
import { SPLIT_SCHEME_DATA, SPLIT_WRITER } from './types/split.js';
import { SURROGATE } from './types/surrogate.js';
import { TREE_MEASURES } from './types/tree-measures.js';

/**
 * The checkers of the rules for one DL type, one line for each.
 */
export const TYPE_CHECKERS: readonly TypeChecker[] = [
    ALGORITHM,
    ASSESSMENT_DATA,
    CONSTRAINT_VALIDATION,
    CSV_WRITER,
    GIVEN_BLOCKS,
    MEMORY_MODEL_READER,
    MIXED_FUNCTION,
    MODEL_LEARNER,
    MODEL_PREDICTION,
    PREPARATION_STEP,
    READER,
    SPLIT_SCHEME_DATA,
    SPLIT_WRITER,
    SPLIT_WRITER_DATA,
    SURROGATE,
    TEMPLATE,
    TEST_DATA_LOADER,
    TRAINED_MODEL,
    TRAINING_DATA_LOADER,
    TREE_MEASURES,
    WRITER
];

/**
 * Checks an instance with the checkers of its type and supertypes.
 *
 * @returns Whether there is one.
 */
export function checkTypeOf(instance: Instance, accept: ValidationAcceptor): boolean {
    const types = supertypesOf(instance.definition?.ref);
    const names = new Set(types.map(qualifiedNameOf));
    const checkers = TYPE_CHECKERS.filter(checker => names.has(checker.type));
    for(const checker of checkers) {
        checker.check(instance, accept);
    }

    return checkers.length > 0;
}

/**
 * Registers the checks of the DL types with the language.
 */
export function registerTypeCheckers(services: LangiumCoreServices): void {
    services.validation.ValidationRegistry.register<EvoalAstType>({
        Instance: (instance, accept) => {
            checkTypeOf(instance, accept);
        }
    });
}
