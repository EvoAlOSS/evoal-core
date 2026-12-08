// Regression: random search on a problem whose two objectives come from different functions
//   ('mixed-function'): y:0 from a Gaussian process surrogate, y:1 from the Forrester function
//   itself. The problem maps with the mixed function, and the algorithm uses it through
//   'problem-function', which counts as the sources of the problem's function. Every evaluation
//   counts as one surrogate prediction and one real evaluation, so the budget of 25 evaluations
//   of all sources runs out after 12 candidates (24 evaluations), in the middle of iteration 1
//   (10 samples per iteration). A weighted sum makes both objectives one fitness value.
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
                }
            ];
        }

        and minimise data 'y:0', minimise data 'y:1'

        document := ['candidates-per-iteration' {}, 'best-candidate-so-far' {}, 'metrics-per-iteration' {}];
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
