import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.optimisation.pso.optimisation';

import "data" from 'de.evoal.optimisation.pso.test.bounds.data';

module 'de.evoal.optimisation.pso.test.bounds.constriction-4-1' {
    specify problem 'p' {
        search for data 'x'

        map with 'unknown-function' {}

        and minimise data 'y'
    }

    configure 'particle-swarm-optimisation' for 'p' {
        'size-of-population' := 9;
        'swarm' := 'default-swarm' {};
        'mover' := 'constriction-factor-mover' { 'c1' := 2.05; 'c2' := 2.05;
                                                 'boundary-handling' := 'boundary-handling.wrap';
                                                 'maximum-velocity-fraction' := 1.0;
                                                 'velocity-initialisation' := 'velocity-initialisation.zero'; };
        'topology' := 'global-topology' {};
        'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 10; } ];
        'initialisation' := 'random-population' {};
        'comparator' := 'numeric-comparator' {};
        'optimisation-function' := 'problem-function' {};
    }
}
