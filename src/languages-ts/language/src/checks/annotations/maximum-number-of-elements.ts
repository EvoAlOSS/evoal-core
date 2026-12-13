import { CONSTRAINTS_MODULE, type AnnotationChecker } from '../annotation-checker.js';
import { configureElementCount } from './element-counts.js';

/** `@MaximumNumberOfElements`: an array has at most `bound` elements. */
export const MAXIMUM_NUMBER_OF_ELEMENTS: AnnotationChecker = {
    annotation: `${CONSTRAINTS_MODULE}.MaximumNumberOfElements`,
    configure: settings => configureElementCount(settings, 'may have at most', (size, bound) => size <= bound)
};
