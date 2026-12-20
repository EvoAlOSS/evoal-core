import type { ValidationAcceptor } from 'langium';

import type { Instance } from '../generated/ast.js';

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

/** The module of the types of an optimisation. */
export const OPTIMISATION_MODULE = 'de.evoal.optimisation.core';

/** The module of the types of an optimisation with a surrogate, e.g. `surrogate`. */
export const SURROGATE_OPTIMISATION_MODULE = 'de.evoal.surrogate.optimisation';

/** The module of the standard steps and the functions of the use cases of an MLL file. */
export const SURROGATE_PIPELINE_MODULE = 'de.evoal.surrogate.pipeline';
