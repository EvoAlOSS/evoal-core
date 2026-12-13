import { CONSTRAINTS_MODULE, type AnnotationChecker } from '../annotation-checker.js';
import { configureBoundary } from './boundaries.js';

/** `@UpperBoundary`: a number is at most the boundary, or smaller if the boundary is not included. */
export const UPPER_BOUNDARY: AnnotationChecker = {
    annotation: `${CONSTRAINTS_MODULE}.UpperBoundary`,
    configure: settings => configureBoundary(settings,
                                             { operator: '<=', accepts: (value, boundary) => value <= boundary },
                                             { operator: '<', accepts: (value, boundary) => value < boundary })
};
