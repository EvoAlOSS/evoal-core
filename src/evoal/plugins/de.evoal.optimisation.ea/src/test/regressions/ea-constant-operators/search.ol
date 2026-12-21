// Regression: the operators of 'ea-building-blocks' as constants of a DL file. One mutation is used by two
// chromosomes and draws its own random numbers in each. The results are those of 'ea-building-blocks', where
// the operators are written in place.
import "definitions" from 'de.evoal.core.math';

import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.pipeline.base';
import "definitions" from 'de.evoal.pipeline.benchmarks';
import "definitions" from 'de.evoal.pipeline.optimisation';
import "definitions" from 'de.evoal.optimisation.ea.optimisation';

import "definitions" from 'operators';

import "data" from 'search';

module 'search' {
    specify problem 'regression' {
        search for data 'x:0', data 'x:1', data 'x:2', data 'x:3', data 'x:4', data 'x:5'

        map with 'benchmark-function' {
            'benchmarks' := [
                'benchmark-configuration' {
                    function := rastrigin {};
                    reads := [data 'x:0', data 'x:1', data 'x:2', data 'x:3', data 'x:4', data 'x:5'];
                    writes := [data 'y:0'];
                }
            ];
        }

        and minimise data 'y:0'

        document := ['best-candidate-per-iteration' {}, linkage];
    }

    configure 'evolutionary-algorithm' for 'regression' {
        'size-of-population' := 16;
        'number-of-offspring' := 8;
        'initialisation' := 'random-population' {};
        genotype := genotype {
            chromosomes := [
                'double-chromosome' {
                    features := [data 'x:0', data 'x:1', data 'x:2'];
                    recombination := [
                        'linkage-crossover' {
                            crossover := uniform;
                            'minimum-correlation' := 0.0;
                        }
                    ];
                    mutation := [ noise ];
                },
                'double-chromosome' {
                    features := [data 'x:3', data 'x:4', data 'x:5'];
                    recombination := [ uniform ];
                    mutation := [ noise ];
                }
            ];
        };
        'parent-selection' := 'tournament-selection' { size := 2; };
        replacement := 'survivor-replacement' {
            selection := 'elite-selection' { count := 2; rest := 'tournament-selection' { size := 2; }; };
        };

        'comparator' := 'numeric-comparator' {};
        'optimisation-function' := 'problem-function' {};
        'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 10; } ];
    }
}
