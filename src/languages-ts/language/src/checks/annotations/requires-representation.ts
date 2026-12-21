import {
    CONSTRAINTS_MODULE,
    REPORTED_ELSEWHERE,
    satisfied,
    violated,
    type AnnotationChecker
} from '../annotation-checker.js';
import { configureRequirement } from './feature-requirements.js';
import { representationOf, representationsIn } from './representations.js';

/** `@RequiresRepresentation`: the selected data has one of the `representations`, e.g. real or integer. */
export const REQUIRES_REPRESENTATION: AnnotationChecker = {
    annotation: `${CONSTRAINTS_MODULE}.RequiresRepresentation`,
    configure: settings => {
        const representations = representationsIn(settings, 'representations');
        if(representations.length === 0) {
            // a wrong value is reported by the types, an empty array by the annotation of the attribute
            return REPORTED_ELSEWHERE;
        }

        return configureRequirement(settings, data => {
            const representation = representationOf(data);
            if(representation !== undefined && representations.includes(representation)) {
                return satisfied();
            }

            const allowed = representations.join(' or ');
            const actual = representation ?? 'structured';

            return violated(`needs ${allowed} data, but '${data.name}' is ${actual} data`);
        });
    }
};
