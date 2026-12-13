import { CONSTRAINTS_MODULE, type AnnotationChecker } from '../annotation-checker.js';
import { configureElementCount } from './element-counts.js';

/** `@MinimumNumberOfElements`: an array has at least `bound` elements. */
export const MINIMUM_NUMBER_OF_ELEMENTS: AnnotationChecker = {
    annotation: `${CONSTRAINTS_MODULE}.MinimumNumberOfElements`,
    configure: settings => configureElementCount(settings, 'needs at least', (size, bound) => size >= bound)
};
