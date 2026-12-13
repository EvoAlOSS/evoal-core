import { CONSTRAINTS_MODULE, satisfied, violated, type AnnotationChecker } from '../annotation-checker.js';
import { configureSelection, describeSelection } from './selections.js';

/** `@Excludes`: the path selects nothing. */
export const EXCLUDES: AnnotationChecker = {
    annotation: `${CONSTRAINTS_MODULE}.Excludes`,
    configure: settings => configureSelection(settings, (path, selected) => {
        return selected.length === 0
               ? satisfied()
               : violated(`excludes path "${path}", but it selects ${describeSelection(selected)}`);
    })
};
