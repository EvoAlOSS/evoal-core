// Regression: random search on a Gaussian process surrogate that stops as soon as the budget of
//   25 surrogate evaluations runs out, in the middle of iteration 2 (10 samples per iteration).
//   The search has no real evaluations, so a budget of real evaluations would never stop it.
//   The memory model states the plan: evaluations.surrogate.budget 25, and iterations.budget
//   defined without a value, since no criterion sets an iteration maximum.
// model.pson is the Gaussian process of the example training.gaussianprocess (Forrester
// function).
import "definitions" from 'de.evoal.core.math';

import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.optimisation.random_search.optimisation';
import "definitions" from 'de.evoal.surrogate.optimisation';

import "data" from 'surrogate';

module 'search' {
    specify problem 'regression' {
        search for data 'x:0'

        map with 'unknown-function' {}

        and minimise data 'y:0'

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

        'optimisation-function' := 'surrogate' {
            'model-file' := "model.pson";
            'input-space' := [data 'x:0'];
            'output-space' := [data 'y:0'];
        };

        'stopping-criteria' := [
            'evaluation-budget' {
                'maximum-evaluations' := 25;
                'counted-evaluations' := 'evaluation-count.surrogate';
                'exhaustion' := 'budget-exhaustion.cut-off';
            }
        ];
    }
}
