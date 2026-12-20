// Regression: an EA on formulas that refer to data of the problem. A comparison names one of the two
// signals of 'given' ('@OneOf'), and its threshold keeps the range of this signal
// ('@WithinBoundariesOf'). The start of 'eventually' keeps the range of the time. The ranges of the signals
// do not overlap, so every mutation and recombination has to use the boundaries of the object:
// 'random-reset-mutation' rescales a threshold when the signal changes, and 'gaussian-mutation' changes it
// within the range of its signal. The memory model has the names of the data.
import "definitions" from 'de.evoal.core.math';

import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.optimisation.ea.optimisation';

import "definitions" from 'formulas';
import "data" from 'search';

module 'search' {
    specify problem 'signals' {
        search for data 'formula'

        map with 'unknown-function' {}

        and maximise data 'size'

        given 'signal-problem' {
            signals := [data 'speed', data 'engine speed'];
            time := data 'time';
        }

        document := ['memory-model' { 'steps' := true; }];
    }

    configure 'evolutionary-algorithm' for 'signals' {
        'size-of-population' := 8;
        'number-of-offspring' := 8;
        'initialisation' := 'random-population' {
            method := 'ramped-half-and-half' {
                'minimum-depth' := 1;
                'maximum-depth' := 4;
                'maximum-size' := 15;
            };
        };
        'parent-selection' := 'tournament-selection' { size := 2; };
        genotype := genotype {
            chromosomes := [
                'model-chromosome' {
                    features := [data 'formula'];
                    recombination := [
                        'subtree-crossover' { probability := 0.6; 'internal-node-probability' := 0.5; }
                    ];
                    mutation := [
                        'subtree-mutation' {
                            probability := 0.3;
                            method := grow { 'maximum-depth' := 3; 'maximum-size' := 10; };
                        },
                        'random-reset-mutation' {
                            probability := 0.5;
                            'allow-same-value' := false;
                            'dependent-values' := 'dependent-values.rescale';
                        },
                        'gaussian-mutation' { probability := 0.5; sigma := 0.2; }
                    ];
                }
            ];
        };
        replacement := 'plus-replacement' {
            selection := 'elite-selection' { count := 8; rest := 'random-selection' {}; };
        };
        'comparator' := 'numeric-comparator' {};
        'optimisation-function' := 'model-measures' { model := data 'formula'; size := data 'size'; };
        'candidate-checks' := [
            'maximum-size' {
                size := 20;
                reaction := 'check-reaction.repair';
                'replacement-source' := 'random-population' {
                    method := grow { 'maximum-depth' := 3; 'maximum-size' := 10; };
                };
            }
        ];
        'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 3; } ];
    }
}
