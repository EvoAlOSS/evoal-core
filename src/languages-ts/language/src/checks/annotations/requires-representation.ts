import { isBaseDataDescription, isEnumLiteralDefinition } from '../../generated/ast.js';
import { isList } from '../../interpreter/values.js';
import {
    CONSTRAINTS_MODULE,
    REPORTED_ELSEWHERE,
    satisfied,
    violated,
    type AnnotationChecker
} from '../annotation-checker.js';
import { configureRequirement } from './feature-requirements.js';

/** `@RequiresRepresentation`: the selected data has one of the `representations`, e.g. real or integer. */
export const REQUIRES_REPRESENTATION: AnnotationChecker = {
    annotation: `${CONSTRAINTS_MODULE}.RequiresRepresentation`,
    configure: settings => {
        const value = settings.valueOf('representations');
        const literals = value !== undefined && isList(value) ? value.filter(isEnumLiteralDefinition) : [];
        const representations = literals.map(literal => literal.name);
        if(representations.length === 0) {
            // a wrong value is reported by the types, an empty array by the annotation of the attribute
            return REPORTED_ELSEWHERE;
        }

        return configureRequirement(settings, data => {
            const representation = isBaseDataDescription(data) ? data.representation : undefined;
            if(representation !== undefined && representations.includes(representation)) {
                return satisfied();
            }

            const allowed = representations.join(' or ');
            const actual = representation ?? 'structured';

            return violated(`needs ${allowed} data, but '${data.name}' is ${actual} data`);
        });
    }
};
