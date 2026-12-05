import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.optimisation.pso.optimisation';

import "data" from 'de.evoal.optimisation.pso.test.bounds.data';

module de.evoal.optimisation.pso.test.bounds.constriction_4_1 {
    specify problem 'p' {
        search for data 'x'

        map with 'unknown-function' {}

        and minimise data 'y'
    }

    configure 'particle-swarm-optimisation' for 'p' {
        'size-of-population' := 9;
        'neighborhood-size' := 3;
        'swarm' := 'default-swarm' {};
        'mover' := 'constriction-factor-mover' { 'c1' := 2.05; 'c2' := 2.05; };
        'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 10; } ];
    }
}
