import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.optimisation.pso.optimisation';

import "data" from 'de.evoal.optimisation.pso.test.bounds.data';

module 'de.evoal.optimisation.pso.test.bounds.attractive-repulsive-swarm-without-mover' {
    specify problem 'p' {
        search for data 'x'

        map with 'unknown-function' {}

        and minimise data 'y'
    }

    configure 'particle-swarm-optimisation' for 'p' {
        'size-of-population' := 9;
        'swarm' := 'attractive-repulsive-swarm' {};
        'mover' := 'inertia-weight-mover' {
            'inertia-start' := 0.75;
            'inertia-end' := 0.25;
            'inertia-iterations' := 10;
            'c1' := 2.0;
            'c2' := 2.0;
            'boundary-handling' := 'boundary-handling.wrap';
            'maximum-velocity-fraction' := 1.0;
            'velocity-initialisation' := 'velocity-initialisation.zero';
        };
        'topology' := 'global-topology' {};
        'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 10; } ];
        'initialisation' := 'random-population' {};
        'comparator' := 'numeric-comparator' {};
        'optimisation-function' := 'problem-function' {};
    }
}
