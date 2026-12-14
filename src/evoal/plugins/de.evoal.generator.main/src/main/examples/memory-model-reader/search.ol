// Searches the expression with the most objects (at most 15) and writes the memory model, which
// measure.generator reads, see README.md.
import "definitions" from 'de.evoal.core.math';

import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.optimisation.ea.optimisation';

import "data" from 'search';

module 'search' {
    specify problem 'large-expressions' {
        search for data 'formula'

        map with 'unknown-function' {}

        and maximise data 'size'

        document := [ 'memory-model' {} ];
    }

    configure 'evolutionary-algorithm' for 'large-expressions' {
        'size-of-population' := 6;
        'number-of-offspring' := 6;
        'initialisation' := 'random-population' {
            method := grow { 'maximum-depth' := 2; 'maximum-size' := 15; };
        };
        'parent-selection' := 'tournament-selection' { size := 2; };
        genotype := genotype {
            chromosomes := [
                'model-chromosome' {
                    features := [data 'formula'];
                    recombination := [ 'subtree-crossover' { probability := 0.8; 'internal-node-probability' := 0.5; } ];
                    mutation := [
                        'subtree-mutation' {
                            probability := 0.5;
                            method := grow { 'maximum-depth' := 2; 'maximum-size' := 15; };
                        }
                    ];
                }
            ];
        };
        replacement := 'plus-replacement' {
            selection := 'elite-selection' { count := 6; rest := 'random-selection' {}; };
        };
        'comparator' := 'numeric-comparator' {};
        'optimisation-function' := 'model-measures' { model := data 'formula'; size := data 'size'; };
        'candidate-checks' := [
            'maximum-size' {
                size := 15;
                reaction := 'check-reaction.repair';
                'replacement-source' := 'random-population' {
                    method := grow { 'maximum-depth' := 2; 'maximum-size' := 15; };
                };
            }
        ];
        'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 5; } ];
    }
}
