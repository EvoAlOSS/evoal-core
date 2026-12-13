import { CONSTRAINTS_MODULE, satisfied, violated, type AnnotationChecker } from '../annotation-checker.js';
import { configureSelection } from './selections.js';

/** `@Requires`: the path selects at least one object. */
export const REQUIRES: AnnotationChecker = {
    annotation: `${CONSTRAINTS_MODULE}.Requires`,
    configure: settings => configureSelection(settings, (path, selected) => {
        return selected.length > 0
               ? satisfied()
               : violated(`requires path "${path}" to select something, but it selects nothing`);
    })
};
