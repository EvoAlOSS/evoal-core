// Regression: symbolic regression with 'symbolic-regression-fitness' as the function of the
// problem ('map with') and 'problem-function' in the EA, so the fitness reads the fitness cases
// of 'symbolic-regression' as the function of the problem. The references are created with one
// evaluation thread, and the pipeline checks them with four.
import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.optimisation.ea.optimisation';
import "definitions" from 'de.evoal.optimisation.gp.genetic-programming';
import "definitions" from 'gp-example';

import "data" from 'gp-example';

module 'search' {
    specify problem 'regression-function-search' {
        search for data 'regression-function'

        map with 'symbolic-regression-fitness' {
            function := data 'regression-function';
            error := data 'error';
            measure := 'regression-error.mean-squared-error';
        }

        and minimise data 'error'

        given 'symbolic-regression' {
            inputs := data 'inputs';
            'fitness-cases' := "gp-example-function-data.csv";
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

        'optimisation-function' := 'problem-function' {};

        'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 5; } ];
    }
}
