import "definitions" from 'de.evoal.core.math';

import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.optimisation.ea.optimisation';

import "data" from 'search';

module 'search' {
    specify problem 'bicycle' {
        search for data 'frame', data 'size', data 'gears'

        // the distance of every variable to its target value
        map with 'search-space-distance' {
            'target' := [
                'variable' { var := data 'frame'; val := 'material.aluminium'; },
                'variable' { var := data 'size'; val := 'frame-size.extra small'; },
                'variable' { var := data 'gears'; val := 11; }
            ];
            mapping := [
                'mapping' { input := data 'frame'; output := data 'frame-distance'; },
                'mapping' { input := data 'size'; output := data 'size-distance'; },
                'mapping' { input := data 'gears'; output := data 'gears-distance'; }
            ];
        }

        and minimise data 'frame-distance', minimise data 'size-distance', minimise data 'gears-distance'

        // all candidates, the best candidate of every iteration and the lineage
        document := ['candidates-per-iteration' {}, 'best-candidate-per-iteration' {}, 'memory-model' {}];
    }

    configure 'evolutionary-algorithm' for 'bicycle' {
        'size-of-population' := 10;
        'number-of-offspring' := 10;
        'initialisation' := 'random-population' {};

        genotype := genotype {
            chromosomes := [
                // the nominal enum: a mutation draws one of the other literals
                'categorical-chromosome' {
                    features := [data 'frame'];
                    recombination := [ 'uniform-crossover' {} ];
                    mutation := [ 'random-reset-mutation' { 'gene-probability' := 0.3; 'allow-same-value' := false; } ];
                },
                // the ordinal enum: a mutation moves to the next larger or smaller literal
                'categorical-chromosome' {
                    features := [data 'size'];
                    recombination := [ 'uniform-crossover' {} ];
                    mutation := [ 'creep-mutation' { step := 1; 'gene-probability' := 0.3; } ];
                },
                // the number
                'integer-chromosome' {
                    features := [data 'gears'];
                    recombination := [ 'uniform-crossover' {} ];
                    mutation := [ 'creep-mutation' { step := 3; 'gene-probability' := 0.3; } ];
                }
            ];
        };

        'parent-selection' := 'tournament-selection' { size := 2; };
        replacement := 'plus-replacement' {
            selection := 'elite-selection' { count := 1; rest := 'tournament-selection' { size := 2; }; };
        };

        'comparator' := 'numeric-comparator' {};

        // another material counts as much as a size or gears that are 5 steps away
        'fitness-pipeline' := [
            'weighted-sum' {
                weights := [
                    'variable' { var := data 'frame-distance'; val := 5.0; },
                    'variable' { var := data 'size-distance'; val := 1.0; },
                    'variable' { var := data 'gears-distance'; val := 1.0; }
                ];
                normalise := false;
            }
        ];
        'optimisation-function' := 'problem-function' {};
        'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 15; } ];
    }
}
