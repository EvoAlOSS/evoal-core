import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.optimisation.ea.optimisation';
import "definitions" from 'de.evoal.optimisation.gp.genetic-programming';
import "definitions" from 'gp-example';

import "data" from 'gp-example';

module 'search' {
    specify problem 'regression-function-search' {
        search for data 'regression-function'

        map with 'unknown-function' {}

        and minimise data 'error'

        given 'symbolic-regression' {
            inputs := data 'inputs';
            'fitness-cases' := "gp-example-function-data.csv";
            'target' := data 'y0';
        }

        document := [ 'memory-model' {} ];
    }

    configure 'evolutionary-algorithm' for 'regression-function-search' {
        'size-of-population' := 10;
        'number-of-offspring' := 10;

        'initialisation' := 'random-population' {
            method := 'ramped-half-and-half' {
                'minimum-depth' := 2;
                'maximum-depth' := 4;
                'maximum-size' := 24;
                'subtype-weights' := [
                    'subtype-weight' { subtype := "de.evoal.optimisation.gp.genetic-programming.protected-square-root"; weight := 0.0; },
                    'subtype-weight' { subtype := "de.evoal.optimisation.gp.genetic-programming.constant"; weight := 2.0; }
                ];
            };
        };

        'parent-selection' := 'tournament-selection' { size := 3; };

        genotype := genotype {
            chromosomes := [
                'model-chromosome' {
                    features := [ data 'regression-function' ];
                    recombination := [ 'subtree-crossover' { probability := 0.9; 'internal-node-probability' := 0.9; } ];
                    mutation := [
                        'subtree-mutation' {
                            probability := 0.3;
                            method := grow {
                                'maximum-depth' := 4;
                                'maximum-size' := 16;
                                'subtype-weights' := [
                                    'subtype-weight' { subtype := "de.evoal.optimisation.gp.genetic-programming.protected-square-root"; weight := 0.0; }
                                ];
                            };
                        },
                        'gaussian-mutation' { probability := 0.3; sigma := 0.02; }
                    ];
                }
            ];
        };

        replacement := 'plus-replacement' {
            selection := 'elite-selection' { count := 10; rest := 'random-selection' {}; };
        };

        'comparator' := 'numeric-comparator' {};

        'optimisation-function' := 'symbolic-regression-fitness' {
            function := data 'regression-function';
            error := data 'error';
            measure := 'regression-error.sum-of-absolute-errors';
        };

        'candidate-checks' := [
            'maximum-size' {
                size := 32;
                reaction := 'check-reaction.resample';
                'replacement-source' := 'random-population' {
                    method := 'ramped-half-and-half' {
                        'minimum-depth' := 2;
                        'maximum-depth' := 4;
                        'maximum-size' := 24;
                        'subtype-weights' := [
                            'subtype-weight' {
                                subtype := "de.evoal.optimisation.gp.genetic-programming.protected-square-root";
                                weight := 0.0;
                            },
                            'subtype-weight' {
                                subtype := "de.evoal.optimisation.gp.genetic-programming.constant";
                                weight := 2.0;
                            }
                        ];
                    };
                };
            }
        ];

        'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 10; } ];
    }
}
