// Regression: symbolic regression of y0 = x0 * x1 + x0 on the two inputs x0 and x1 with the
// default weights of the builder, so the variable counts once per input (n/(n+k) for n inputs
// and k constant types), the builder draws among both names, and every row of the fitness cases
// is checked against the @MultiVariateConstraint x0 <= x1 of the input type.
import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.optimisation.ea.optimisation';
import "definitions" from 'de.evoal.optimisation.gp.genetic-programming';
import "definitions" from 'gp-two-inputs';

import "data" from 'gp-two-inputs';

module 'search' {
    specify problem 'regression-function-search' {
        search for data 'regression-function'

        map with 'unknown-function' {}

        and minimise data 'error'

        given 'symbolic-regression' {
            inputs := data 'inputs';
            'fitness-cases' := "fitness-cases.csv";
            'target' := data 'y0';
        }

        document := [ 'memory-model' {} ];
    }

    configure 'evolutionary-algorithm' for 'regression-function-search' {
        'size-of-population' := 8;
        'number-of-offspring' := 8;

        'initialisation' := 'random-population' {
            method := 'ramped-half-and-half' { 'minimum-depth' := 2; 'maximum-depth' := 4; 'maximum-size' := 24; };
        };

        'parent-selection' := 'tournament-selection' { size := 2; };

        genotype := genotype {
            chromosomes := [
                'model-chromosome' {
                    features := [ data 'regression-function' ];
                    recombination := [
                        'subtree-crossover' { probability := 0.9; 'internal-node-probability' := 0.9; }
                    ];
                    mutation := [
                        'subtree-mutation' {
                            probability := 0.3;
                            method := grow { 'maximum-depth' := 3; 'maximum-size' := 12; };
                        },
                        'gaussian-mutation' { probability := 0.3; sigma := 0.02; }
                    ];
                }
            ];
        };

        replacement := 'plus-replacement' {
            selection := 'elite-selection' { count := 8; rest := 'random-selection' {}; };
        };

        'comparator' := 'numeric-comparator' {};

        'optimisation-function' := 'symbolic-regression-fitness' {
            function := data 'regression-function';
            error := data 'error';
            measure := 'regression-error.sum-of-absolute-errors';
        };

        'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 5; } ];
    }
}
