import { isEnumLiteralDefinition, isStructuredDataDescription, type ScaleType } from '../../generated/ast.js';
import {
    CONSTRAINTS_MODULE,
    notCheckable,
    REPORTED_ELSEWHERE,
    satisfied,
    violated,
    type AnnotationChecker
} from '../annotation-checker.js';
import { scaleOf } from '../data-descriptions.js';
import { configureRequirement } from './feature-requirements.js';

/** The scales from the weakest to the strongest. */
const SCALES: readonly ScaleType[] = ['nominal', 'ordinal', 'cardinal', 'quotient'];

/**
 * `@RequiresScale`: the selected data has at least the `minimum` scale. Structured data meets every requirement, since
 *   its attributes have their own scales, which the components that change them check.
 */
export const REQUIRES_SCALE: AnnotationChecker = {
    annotation: `${CONSTRAINTS_MODULE}.RequiresScale`,
    configure: settings => {
        const literal = settings.valueOf('minimum');
        const minimum = SCALES.find(scale => isEnumLiteralDefinition(literal) && literal.name === scale);
        if(minimum === undefined) {
            return REPORTED_ELSEWHERE;
        }

        return configureRequirement(settings, data => {
            if(isStructuredDataDescription(data)) {
                return satisfied();
            }

            const scale = scaleOf(data);
            if(scale === undefined) {
                return notCheckable(`the type of '${data.name}' links to nothing`);
            }

            return SCALES.indexOf(scale) >= SCALES.indexOf(minimum)
                   ? satisfied()
                   : violated(`needs data of at least ${minimum} scale, but '${data.name}' is ${scale}`);
        });
    }
};
