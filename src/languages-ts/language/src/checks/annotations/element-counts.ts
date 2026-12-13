import { isList, isNumber, toDouble } from '../../interpreter/values.js';
import {
    configured,
    notCheckable,
    REPORTED_ELSEWHERE,
    satisfied,
    violated,
    type ConfiguredChecker,
    type InvalidAnnotation
} from '../annotation-checker.js';
import type { Settings } from '../settings.js';

/**
 * Compares the number of elements of an array with the `bound` of `@MinimumNumberOfElements` or
 *   `@MaximumNumberOfElements`.
 *
 * @param requirement What the message says before the bound, e.g. `needs at least`.
 * @param accepts Whether the number of elements is valid.
 */
export function configureElementCount(settings: Settings,
                                      requirement: string,
                                      accepts: (size: number, bound: number) => boolean)
                                      : ConfiguredChecker | InvalidAnnotation {
    const value = settings.valueOf('bound');
    if(value === undefined || !isNumber(value)) {
        return REPORTED_ELSEWHERE;
    }

    const bound = toDouble(value);

    return configured(elements => {
        if(!isList(elements)) {
            return notCheckable('its elements are only known during the run');
        }

        const size = elements.length;
        const counted = size === 1 ? 'element' : 'elements';

        return accepts(size, bound)
               ? satisfied()
               : violated(`has ${size} ${counted}, but ${requirement} ${bound}`);
    });
}
