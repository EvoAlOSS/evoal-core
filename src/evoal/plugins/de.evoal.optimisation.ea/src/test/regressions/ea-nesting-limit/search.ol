// Regression: an EA on small formulas of temporal logic with at most two temporal operators inside
// each other. The initial formulas and the new subtrees of the mutation keep the limit by their
// 'nesting-limits'. 'subtree-crossover' can move a subtree below another operator, and
// 'maximum-nesting' repairs such a child. The maximised size pushes the formulas against the limit.
// The check comes after 'maximum-depth', whose repair does not know the limit.
import "definitions" from 'de.evoal.core.math';

import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.optimisation.ea.optimisation';

import "data" from 'search';

module 'search' {
    specify problem 'formulas' {
        search for data 'formula'

        map with 'unknown-function' {}

        and maximise data 'size'

        document := ['memory-model' { 'steps' := true; }];
    }

    configure 'evolutionary-algorithm' for 'formulas' {
        'size-of-population' := 12;
        'number-of-offspring' := 12;
        'initialisation' := 'random-population' {
            method := 'ramped-half-and-half' {
                'minimum-depth' := 2;
                'maximum-depth' := 4;
                'maximum-size' := 15;
                'nesting-limits' := [ 'nesting-limit' { subtype := "formulas.temporal"; limit := 2; } ];
            };
        };
        'parent-selection' := 'tournament-selection' { size := 2; };
        genotype := genotype {
            chromosomes := [
                'model-chromosome' {
                    features := [data 'formula'];
                    recombination := [
                        'subtree-crossover' { probability := 0.8; 'internal-node-probability' := 0.9; }
                    ];
                    mutation := [
                        'subtree-mutation' {
                            probability := 0.5;
                            method := grow {
                                'maximum-depth' := 5;
                                'maximum-size' := 25;
                                'nesting-limits' := [ 'nesting-limit' { subtype := "formulas.temporal"; limit := 2; } ];
                            };
                        },
                        'random-reset-mutation' { probability := 0.3; }
                    ];
                }
            ];
        };
        replacement := 'plus-replacement' {
            selection := 'elite-selection' { count := 12; rest := 'random-selection' {}; };
        };
        'comparator' := 'numeric-comparator' {};
        'optimisation-function' := 'model-measures' { model := data 'formula'; size := data 'size'; };
        'candidate-checks' := [
            'maximum-depth' {
                depth := 5;
                reaction := 'check-reaction.repair';
                'replacement-source' := 'random-population' {
                    method := grow {
                        'maximum-depth' := 5;
                        'maximum-size' := 25;
                        'nesting-limits' := [ 'nesting-limit' { subtype := "formulas.temporal"; limit := 2; } ];
                    };
                };
            },
            'maximum-nesting' {
                'nesting-limits' := [ 'nesting-limit' { subtype := "formulas.temporal"; limit := 2; } ];
                reaction := 'check-reaction.repair';
                'replacement-source' := 'random-population' {
                    method := grow {
                        'maximum-depth' := 5;
                        'maximum-size' := 25;
                        'nesting-limits' := [ 'nesting-limit' { subtype := "formulas.temporal"; limit := 2; } ];
                    };
                };
            }
        ];
        'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 3; } ];
    }
}
