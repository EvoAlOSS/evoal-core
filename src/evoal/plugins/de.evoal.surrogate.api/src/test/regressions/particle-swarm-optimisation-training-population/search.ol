// Regression: the initial swarm is drawn from training data. The training data also has the
//   output y:0, which is no part of a candidate.
import "definitions" from 'de.evoal.core.math';

import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.pipeline.base';
import "definitions" from 'de.evoal.pipeline.benchmarks';
import "definitions" from 'de.evoal.pipeline.optimisation';
import "definitions" from 'de.evoal.optimisation.pso.optimisation';
import "definitions" from 'de.evoal.surrogate.optimisation';

import "data" from 'search';

module 'search' {
    specify problem 'regression' {
        search for data 'x:0', data 'x:1'

        map with 'benchmark-function' {
            'benchmarks' := [
                'benchmark-configuration' {
                    function := ackley {};
                    reads := [data 'x:0', data 'x:1'];
                    writes := [data 'y:0'];
                }
            ];
        }

        and minimise data 'y:0'

        document := ['candidates-per-iteration' {}];
    }

    configure 'particle-swarm-optimisation' for 'regression' {
        'size-of-population' := 5;
        'swarm' := 'default-swarm' {};
        'mover' := 'inertia-weight-mover' {
            'inertia-start' := 0.75;
            'inertia-end' := 0.25;
            'inertia-iterations' := 5;
            'c1' := 2.05;
            'c2' := 2.05;
            'boundary-handling' := 'boundary-handling.wrap';
            'maximum-velocity-fraction' := 1.0;
            'velocity-initialisation' := 'velocity-initialisation.zero';
        };
        'topology' := 'wheel-topology' {};
        'initialisation' := 'training-population' { 'training-file' := "training.csv"; };
        'comparator' := 'numeric-comparator' {};
        'optimisation-function' := 'problem-function' {};
        'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 5; } ];
    }
}
