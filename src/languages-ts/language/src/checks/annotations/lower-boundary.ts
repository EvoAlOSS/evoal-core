import { CONSTRAINTS_MODULE, type AnnotationChecker } from '../annotation-checker.js';
import { configureBoundary } from './boundaries.js';

/** `@LowerBoundary`: a number is at least the boundary, or larger if the boundary is not included. */
export const LOWER_BOUNDARY: AnnotationChecker = {
    annotation: `${CONSTRAINTS_MODULE}.LowerBoundary`,
    configure: settings => configureBoundary(settings,
                                             { operator: '>=', accepts: (value, boundary) => value >= boundary },
                                             { operator: '>', accepts: (value, boundary) => value > boundary })
};
