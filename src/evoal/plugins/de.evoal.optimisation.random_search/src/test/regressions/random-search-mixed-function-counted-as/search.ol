// Regression: the problem of random-search-mixed-function, but the part with the Forrester
//   function is stated as 'counted-as' := 'evaluation-source.none', e.g. for a cheap formula.
//   Only the surrogate part counts, so the budget of 25 evaluations of all sources allows 25
//   candidates and runs out in the middle of iteration 2 (10 samples per iteration), and no
//   real evaluation is counted. The memory model states the plan: evaluations.all.budget 25, and
//   iterations.budget defined without a value, since no criterion sets an iteration maximum.
// model.pson is the Gaussian process of the example training.gaussianprocess (Forrester
// function).
import "definitions" from 'de.evoal.core.math';
import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.optimisation.random_search.optimisation';
import "definitions" from 'de.evoal.pipeline.benchmarks';
import "definitions" from 'de.evoal.pipeline.optimisation';
import "definitions" from 'de.evoal.surrogate.optimisation';

import "data" from 'surrogate';

module 'search' {
    specify problem 'regression' {
        search for data 'x:0'

        map with 'mixed-function' {
            parts := [
                'function-part' {
                    function := 'surrogate' {
                        'model-file' := "model.pson";
                        'input-space' := [data 'x:0'];
                        'output-space' := [data 'y:0'];
                    };
                    writes := [data 'y:0'];
                },
                'function-part' {
                    function := 'benchmark-function' {
                        'benchmarks' := [
                            'benchmark-configuration' {
                                function := forrester {};
                                reads := [data 'x:0'];
                                writes := [data 'y:1'];
                            }
                        ];
                    };
                    writes := [data 'y:1'];
                    'counted-as' := 'evaluation-source.none';
                }
            ];
        }

        and minimise data 'y:0', minimise data 'y:1'

        document := [
            'candidates-per-iteration' {},
            'best-candidate-so-far' {},
            'metrics-per-iteration' {},
            'memory-model' {}
        ];
    }

    configure 'random-search' for 'regression' {
        'samples-per-iteration' := 10;
        'initialisation' := 'random-population' {};
        'comparator' := 'numeric-comparator' {};
        'fitness-pipeline' := [
            'weighted-sum' {
                weights := [
                    'variable' { var := data 'y:0'; val := 1.0; },
                    'variable' { var := data 'y:1'; val := 1.0; }
                ];
            }
        ];
        'optimisation-function' := 'problem-function' {};
        'stopping-criteria' := [
            'evaluation-budget' {
                'maximum-evaluations' := 25;
                'counted-evaluations' := 'evaluation-count.all';
                'exhaustion' := 'budget-exhaustion.cut-off';
            }
        ];
    }
}
