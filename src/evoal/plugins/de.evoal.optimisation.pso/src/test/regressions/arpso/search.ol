// Regression: attractive and repulsive PSO (ARPSO, swarm and mover), global topology.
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

        and minimise data 'y:0'

        document := ['candidates-per-iteration' {}, 'best-candidate-per-iteration' {}, 'memory-model' {}];
    }

    configure 'particle-swarm-optimisation' for 'regression' {
        'size-of-population' := 9;
        // the thresholds are chosen so that both switches happen in a short run: with seed 42 the swarm
        // repels from iteration 2 and attracts again from iteration 6. The values of the literature are
        // 0.000005 and 0.25 (Riget and Vesterstroem 2002), the defaults of the swarm.
        'swarm' := 'attractive-repulsive-swarm' {
            'diversity-low' := 0.16;
            'diversity-high' := 0.25;
        };
        'mover' := 'attractive-repulsive-mover' {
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
