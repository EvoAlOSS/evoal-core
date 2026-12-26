import type { LangiumCoreServices, ValidationAcceptor } from 'langium';

import type { ClassDefinition, EvoalAstType, Instance } from '../generated/ast.js';
import { qualifiedNameOf } from '../names.js';
import { supertypesOf } from '../scope-provider.js';
import type { DefinitionChecker, TypeChecker } from './type-checker.js';
import { ALGORITHM } from './types/algorithm.js';
import { ACKLEY, FORRESTER, RASTRIGIN, ROSENBROCK, WEIGHTED_SPHERE, ZDT1, ZDT2 } from './types/benchmarks.js';
import { CONSTRAINT_VALIDATION } from './types/constraint-validation.js';
import { COPULA_DISTRIBUTION } from './types/copula.js';
import { CSV_WRITER, READER, SPLIT_WRITER_DATA, TEMPLATE, WRITER } from './types/data-files.js';
import { TEST_DATA_LOADER, TRAINING_DATA_LOADER } from './types/data-loaders.js';
import {
    CONSTANT_BOUNDARIES,
    CONSTANT_VALUE,
    SYMBOLIC_REGRESSION_FITNESS,
    USES_VARIABLE
} from './types/genetic-programming.js';
import { GIVEN_BLOCKS } from './types/given-blocks.js';
import {
    ASSESSMENT_DATA,
    MODEL_LEARNER,
    MODEL_PREDICTION,
    TRAINED_MODEL
} from './types/learning-task-features.js';
import { MEMORY_MODEL_READER } from './types/memory-model-reader.js';
import { MIXED_FUNCTION } from './types/mixed-function.js';
import { NOISE_DATA } from './types/noise-data.js';
import { PREPARATION_STEP } from './types/preparation-step.js';
import { SEQUENCE_GENERATOR } from './types/sequence-generator.js';
import { SPLIT_SCHEME_DATA, SPLIT_WRITER } from './types/split.js';
import { SURROGATE } from './types/surrogate.js';
import { TREE_MEASURES } from './types/tree-measures.js';

/**
 * The checkers of the rules for one DL type, one line for each.
 */
export const TYPE_CHECKERS: readonly TypeChecker[] = [
    ACKLEY,
    ALGORITHM,
    ASSESSMENT_DATA,
    CONSTRAINT_VALIDATION,
    COPULA_DISTRIBUTION,
    CSV_WRITER,
    FORRESTER,
    GIVEN_BLOCKS,
    MEMORY_MODEL_READER,
    MIXED_FUNCTION,
    MODEL_LEARNER,
    MODEL_PREDICTION,
    NOISE_DATA,
    PREPARATION_STEP,
    RASTRIGIN,
    READER,
    ROSENBROCK,
    SEQUENCE_GENERATOR,
    SPLIT_SCHEME_DATA,
    SPLIT_WRITER,
    SPLIT_WRITER_DATA,
    SURROGATE,
    SYMBOLIC_REGRESSION_FITNESS,
    TEMPLATE,
    TEST_DATA_LOADER,
    TRAINED_MODEL,
    TRAINING_DATA_LOADER,
    TREE_MEASURES,
    USES_VARIABLE,
    WEIGHTED_SPHERE,
    WRITER,
    ZDT1,
    ZDT2
];

/**
 * The checkers of the rules for the subtypes of one DL type, one line for each.
 */
export const DEFINITION_CHECKERS: readonly DefinitionChecker[] = [
    CONSTANT_BOUNDARIES,
    CONSTANT_VALUE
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
 * Checks a DL type with the checkers of its supertypes, not with the checkers of the type itself.
 */
export function checkDefinitionOf(definition: ClassDefinition, accept: ValidationAcceptor): void {
    const supertypes = supertypesOf(definition).slice(1);
    const names = new Set(supertypes.map(qualifiedNameOf));
    const checkers = DEFINITION_CHECKERS.filter(checker => names.has(checker.type));
    for(const checker of checkers) {
        checker.check(definition, accept);
    }
}

/**
 * Registers the checks of the DL types with the language: those of the instances and those of the subtypes.
 */
export function registerTypeCheckers(services: LangiumCoreServices): void {
    services.validation.ValidationRegistry.register<EvoalAstType>({
        ClassDefinition: checkDefinitionOf,
        Instance: (instance, accept) => {
            checkTypeOf(instance, accept);
        }
    });
}
