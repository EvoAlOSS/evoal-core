import { ONE_OF, WITHIN_BOUNDARIES_OF } from '../data-references.js';
import { CONSTRAINTS_MODULE, type AnnotationChecker } from './annotation-checker.js';
import { EXCLUDES } from './annotations/excludes.js';
import { FITS_REPRESENTATION } from './annotations/fits-representation.js';
import { INVERTIBLE_ON_OUTPUTS } from './annotations/invertible-on-outputs.js';
import { LOWER_BOUNDARY } from './annotations/lower-boundary.js';
import { MAXIMUM_NUMBER_OF_ELEMENTS } from './annotations/maximum-number-of-elements.js';
import { MINIMUM_NUMBER_OF_ELEMENTS } from './annotations/minimum-number-of-elements.js';
import { MULTI_VARIATE_CONSTRAINT } from './annotations/multi-variate-constraint.js';
import { REQUIRES } from './annotations/requires.js';
import { REQUIRES_BOUNDARIES } from './annotations/requires-boundaries.js';
import { REQUIRES_ONE_ENTRY_PER_DATA } from './annotations/requires-one-entry-per-data.js';
import { REQUIRES_PROPER_INTERVAL } from './annotations/requires-proper-interval.js';
import { REQUIRES_REPRESENTATION } from './annotations/requires-representation.js';
import { REQUIRES_SCALE } from './annotations/requires-scale.js';
import { UPPER_BOUNDARY } from './annotations/upper-boundary.js';
import { ECORE_TYPE } from './ecore-type-checks.js';
import { ONCE_PER_RUN } from './statistics-writer-checks.js';
import { INTERNAL } from './type-restriction-checks.js';

/**
 * The checkers of the annotations, one line for each. Each annotation has a named checker in Java as well.
 */
export const ANNOTATION_CHECKERS: readonly AnnotationChecker[] = [
    EXCLUDES,
    FITS_REPRESENTATION,
    INVERTIBLE_ON_OUTPUTS,
    LOWER_BOUNDARY,
    MAXIMUM_NUMBER_OF_ELEMENTS,
    MINIMUM_NUMBER_OF_ELEMENTS,
    MULTI_VARIATE_CONSTRAINT,
    REQUIRES,
    REQUIRES_BOUNDARIES,
    REQUIRES_ONE_ENTRY_PER_DATA,
    REQUIRES_PROPER_INTERVAL,
    REQUIRES_REPRESENTATION,
    REQUIRES_SCALE,
    UPPER_BOUNDARY
];

/**
 * The annotation types that have no check of the configuration by design: they document something, or the run
 *   reads them. `@EcoreType` is checked together with its data, `@OneOf` and `@WithinBoundariesOf` together with
 *   their attribute and the data of the problem, `@Internal` at the instances of its types
 *   (`type-restriction-checks.ts`), `@RequiresFitnessComponents` at the instances of an algorithm against the goals
 *   of its problem (`fitness-component-checks.ts`), and `@OncePerRun` at the statistics writers of the run of an
 *   algorithm (`statistics-writer-checks.ts`). An annotation of any other type without a checker gets a hint.
 */
export const ANNOTATIONS_WITHOUT_CHECK: ReadonlySet<string> = new Set([
    `${CONSTRAINTS_MODULE}.Literature`,
    `${CONSTRAINTS_MODULE}.RequiresFitnessComponents`,
    `${CONSTRAINTS_MODULE}.Scale`,
    ECORE_TYPE,
    INTERNAL,
    ONCE_PER_RUN,
    ONE_OF,
    WITHIN_BOUNDARIES_OF,
    'de.evoal.optimisation.core.AttributeName',
    'de.evoal.pipeline.base.Finite'
]);
