// Regression: inertia weight mover, global topology, bouncing at the boundaries, towards the targets of an
// evaluation (targets.csv) with the absolute distance.
import "definitions" from 'de.evoal.core.math';

import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.pipeline.base';
import "definitions" from 'de.evoal.pipeline.benchmarks';
import "definitions" from 'de.evoal.pipeline.optimisation';
import "definitions" from 'de.evoal.optimisation.pso.optimisation';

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

        and optimise data 'y:0' towards target with distance {}

        document := ['candidates-per-iteration' {}, 'best-candidate-per-iteration' {}];
    }

    configure 'particle-swarm-optimisation' for 'regression' {
        'size-of-population' := 9;
        'swarm' := 'default-swarm' {};
        'mover' := 'inertia-weight-mover' {
            'inertia-start' := 0.75;
            'inertia-end' := 0.25;
            'inertia-iterations' := 10;
            'c1' := 2.05;
            'c2' := 2.05;
            'boundary-handling' := 'boundary-handling.bounce';
            'maximum-velocity-fraction' := 1.0;
            'velocity-initialisation' := 'velocity-initialisation.zero';
        };
        'topology' := 'global-topology' {};
        'initialisation' := 'random-population' {};
        'comparator' := 'numeric-comparator' {};
        'optimisation-function' := 'problem-function' {};
        'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 10; } ];
    }
}
