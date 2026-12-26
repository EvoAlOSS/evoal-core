import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.optimisation.ea.optimisation';

import "data" from 'de.evoal.optimisation.ea.test.wrappers.data';

/**
 * The correlation-aware operators on every kind of chromosome, also inside a
 *   'single-choice-mutation'. Only the chromosome types matter: the '@Requires' of the operators
 *   rejects them on the model chromosome and accepts them on the others.
 */
module 'de.evoal.optimisation.ea.test.wrappers.wrappers' {
    specify problem 'p' {
        search for data 'x', data 'n', data 'bits', data 'gray', data 'policy'

        map with 'unknown-function' {}

        and minimise data 'y'
    }

    configure 'evolutionary-algorithm' for 'p' {
        'size-of-population' := 4;
        'number-of-offspring' := 4;
        'parent-selection' := 'tournament-selection' { size := 2; };
        genotype := genotype {
            chromosomes := [
                'double-chromosome' {
                    features := [data 'x'];
                    recombination := [
                        'linkage-crossover' { crossover := 'single-point-crossover' { probability := 0.9; }; }
                    ];
                    mutation := [ 'correlation-aware-mutation' { mutation := 'gaussian-mutation' { sigma := 0.1; }; } ];
                },
                'integer-chromosome' {
                    features := [data 'n'];
                    recombination := [
                        'linkage-crossover' {
                            crossover := 'uniform-crossover' { probability := 0.9; 'swap-probability' := 0.5; };
                        }
                    ];
                    mutation := [
                        'single-choice-mutation' {
                            children := [ 'correlation-aware-mutation' { mutation := 'random-reset-mutation' {}; } ];
                            weights := [1.0];
                        }
                    ];
                },
                'bit-chromosome' {
                    features := [data 'bits'];
                    recombination := [
                        'linkage-crossover' { crossover := 'single-point-crossover' { probability := 0.9; }; }
                    ];
                    mutation := [ 'correlation-aware-mutation' { mutation := 'bit-flip-mutation' {}; } ];
                },
                'gray-chromosome' {
                    features := [data 'gray'];
                    recombination := [
                        'linkage-crossover' { crossover := 'single-point-crossover' { probability := 0.9; }; }
                    ];
                    mutation := [ 'correlation-aware-mutation' { mutation := 'bit-flip-mutation' {}; } ];
                },
                'model-chromosome' {
                    features := [data 'policy'];
                    recombination := [
                        'linkage-crossover' { crossover := 'single-point-crossover' { probability := 0.9; }; }
                    ];
                    mutation := [
                        'correlation-aware-mutation' { mutation := 'random-reset-mutation' {}; },
                        'single-choice-mutation' {
                            children := [ 'correlation-aware-mutation' { mutation := 'random-reset-mutation' {}; } ];
                            weights := [1.0];
                        }
                    ];
                }
            ];
        };
        replacement := 'plus-replacement' {
            selection := 'elite-selection' { count := 4; rest := 'random-selection' {}; };
        };
        'comparator' := 'numeric-comparator' {};
        'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 1; } ];
        'initialisation' := 'random-population' {};
        'optimisation-function' := 'problem-function' {};
    }
}
