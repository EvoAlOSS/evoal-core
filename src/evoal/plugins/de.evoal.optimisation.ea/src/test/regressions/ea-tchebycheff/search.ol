// Regression: the augmented Tchebycheff scalarisation on ZDT2 with 5 variables. The front of
// ZDT2, f_2 = 1 - f_1^2, is not convex, so a weighted sum only finds its end points. With equal
// weights and the ideal point (0, 0) as reference point, the best candidates approach the
// middle of the front, where f_1 = f_2 (about 0.618).
import "definitions" from 'de.evoal.core.math';

import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.pipeline.base';
import "definitions" from 'de.evoal.pipeline.benchmarks';
import "definitions" from 'de.evoal.pipeline.optimisation';
import "definitions" from 'de.evoal.optimisation.ea.optimisation';

import "data" from 'search';

module 'search' {
	specify problem 'regression' {
		search for data 'x:0', data 'x:1', data 'x:2', data 'x:3', data 'x:4'

		map with 'benchmark-function' {
			'benchmarks' := [
				'benchmark-configuration' {
					function := zdt2 {};
					reads := [data 'x:0', data 'x:1', data 'x:2', data 'x:3', data 'x:4'];
					writes := [data 'f:1', data 'f:2'];
				}
			];
		}

		and minimise data 'f:1', minimise data 'f:2'

		document := ['best-candidate-per-iteration' {}, 'memory-model' {}];
	}

	configure 'evolutionary-algorithm' for 'regression' {
		'size-of-population' := 12;
		'number-of-offspring' := 12;
		'initialisation' := 'random-population' {};

		genotype := genotype {
			chromosomes := [
				'double-chromosome' {
					features := [data 'x:0', data 'x:1', data 'x:2', data 'x:3', data 'x:4'];
					recombination := [ 'sbx-crossover' { probability := 0.9; 'distribution-index' := 20.0; } ];
					mutation := [ 'polynomial-mutation' { 'distribution-index' := 20.0; 'gene-probability' := 1.0 / 5.0; } ];
				}
			];
		};

		'parent-selection' := 'tournament-selection' { size := 2; };
		replacement := 'plus-replacement' {
			selection := 'elite-selection' { count := 12; rest := 'random-selection' {}; };
		};
		'comparator' := 'numeric-comparator' {};

		// both objectives are minimised and lie in [0, 1] on the front, so the canonical
		// fitness needs no scaling and the ideal point is (0, 0)
		'fitness-pipeline' := [
			'augmented-tchebycheff' {
				weights := [
					'variable' { var := data 'f:1'; val := 0.5; },
					'variable' { var := data 'f:2'; val := 0.5; }
				];
				'reference-point' := [
					'variable' { var := data 'f:1'; val := 0.0; },
					'variable' { var := data 'f:2'; val := 0.0; }
				];
				augmentation := 0.001;
			}
		];

		'optimisation-function' := 'problem-function' {};
		'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 30; } ];
	}
}
