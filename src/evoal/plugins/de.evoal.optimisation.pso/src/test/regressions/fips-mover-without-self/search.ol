// Regression: fully informed particle swarm (FIPS) mover, ring topology without the particle itself.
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
        'swarm' := 'default-swarm' {};
        'mover' := 'fips-mover' {
            'phi' := 4.15;
            'boundary-handling' := 'boundary-handling.bounce';
            'maximum-velocity-fraction' := 1.0;
            'velocity-initialisation' := 'velocity-initialisation.zero';
        };
        'topology' := 'ring-topology' { 'number-of-neighbours' := 2; 'self-included' := false; };
        'initialisation' := 'random-population' {};
        'comparator' := 'numeric-comparator' {};
        'optimisation-function' := 'problem-function' {};
        'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 10; } ];
    }
}
