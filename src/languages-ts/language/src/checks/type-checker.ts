import type { ValidationAcceptor } from 'langium';

import type { ClassDefinition, Instance } from '../generated/ast.js';

/**
 * Checks the instances of one DL type with a rule that no annotation can express. A rule that an annotation can
 *   express belongs to the DL file. A checker is registered in `TYPE_CHECKERS`.
 */
export interface TypeChecker {
    /** The qualified name of the DL type, e.g. `de.evoal.optimisation.core.mixed-function`. Subtypes are included. */
    readonly type: string;

    /**
     * Reports what is wrong with the instance. What is only known during the run is not reported.
     */
    check(instance: Instance, accept: ValidationAcceptor): void;
}

/**
 * Checks the DL types that extend one DL type with a rule that no annotation can express, e.g. a type that the
 *   problem declares and that no configuration file instantiates. A checker is registered in `DEFINITION_CHECKERS`.
 */
export interface DefinitionChecker {
    /**
     * The qualified name of the extended DL type, e.g. `de.evoal.optimisation.gp.genetic-programming.constant`. Its
     *   direct and indirect subtypes are checked, the type itself is not.
     */
    readonly type: string;

    /**
     * Reports what is wrong with the type, in the DL file that declares it.
     */
    check(definition: ClassDefinition, accept: ValidationAcceptor): void;
}

/** The module of the types of an optimisation. */
export const OPTIMISATION_MODULE = 'de.evoal.optimisation.core';

/** The module of the types of an optimisation with a surrogate, e.g. `surrogate`. */
export const SURROGATE_OPTIMISATION_MODULE = 'de.evoal.surrogate.optimisation';

/** The module of the standard steps and the functions of the use cases of an MLL file. */
export const SURROGATE_PIPELINE_MODULE = 'de.evoal.surrogate.pipeline';
