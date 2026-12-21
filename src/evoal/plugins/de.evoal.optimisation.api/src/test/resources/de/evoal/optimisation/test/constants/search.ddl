import "definitions" from 'de.evoal.optimisation.constraint';

/**
 * A DDL module that uses its constants in its constraints and correlations.
 */
module 'de.evoal.optimisation.test.constants.search' {
    const real 'limit' := 1.5;
    const real 'double-limit' := 2 * limit;
    const data 'first' := data 'x0';
    const array data 'block' := ['first', data 'x1'];
    const expression 'lower-half' := range(-limit, 0.0);
    const real 'coefficient' := 0.5;
    const string 'group' := "strict";

    data:
        /**
         * The first search feature.
         */
        quotient real data 'x0';

        /**
         * The second search feature.
         */
        quotient real data 'x1';

        /**
         * The objective.
         */
        quotient real data 'loss';

    constraints:
        constraint(data 'x0' + limit * data 'x1' <= 'double-limit' - 1, 'group');
        'ranged-correlation'('first', 'lower-half', data 'x1', range(0.0, limit), 'coefficient');
        'building-block'('block');
}
