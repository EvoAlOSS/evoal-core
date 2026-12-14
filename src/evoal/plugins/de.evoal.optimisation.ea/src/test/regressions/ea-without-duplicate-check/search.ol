// Regression: 'ea-duplicate-check' without its 'duplicate-check', with the same seed. The
// populations contain duplicates, so the check has an effect in the other run.
import "definitions" from 'de.evoal.core.math';

import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.optimisation.ea.optimisation';

import "data" from 'search';

module 'search' {
    specify problem 'terms' {
        search for data 'term'

        map with 'unknown-function' {}

        and maximise data 'size'

        document := ['memory-model' { 'steps' := true; }];
    }

    configure 'evolutionary-algorithm' for 'terms' {
        'size-of-population' := 8;
        'number-of-offspring' := 8;
        'initialisation' := 'random-population' {
            method := grow { 'maximum-depth' := 2; 'maximum-size' := 7; };
        };
        'parent-selection' := 'tournament-selection' { size := 2; };
        genotype := genotype {
            chromosomes := [
                'model-chromosome' {
                    features := [data 'term'];
                    recombination := [
                        'subtree-crossover' { probability := 0.8; 'internal-node-probability' := 0.9; }
                    ];
                    mutation := [
                        'subtree-mutation' {
                            probability := 0.3;
                            method := grow { 'maximum-depth' := 2; 'maximum-size' := 7; };
                        },
                        'random-reset-mutation' { probability := 0.3; }
                    ];
                }
            ];
        };
        replacement := 'plus-replacement' {
            selection := 'elite-selection' { count := 8; rest := 'random-selection' {}; };
        };
        'comparator' := 'numeric-comparator' {};
        'optimisation-function' := 'model-measures' { model := data 'term'; size := data 'size'; };
        'candidate-checks' := [
            'maximum-depth' {
                depth := 2;
                reaction := 'check-reaction.resample';
                'replacement-source' := 'random-population' {
                    method := grow { 'maximum-depth' := 2; 'maximum-size' := 7; };
                };
            }
        ];
        'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 10; } ];
    }
}
