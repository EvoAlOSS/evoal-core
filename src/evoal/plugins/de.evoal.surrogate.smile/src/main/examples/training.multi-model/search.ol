import "definitions" from 'de.evoal.core.math';

import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.pipeline.base';
import "definitions" from 'de.evoal.pipeline.benchmarks';
import "definitions" from 'de.evoal.pipeline.optimisation';
import "definitions" from 'de.evoal.optimisation.ea.optimisation';
import "definitions" from 'de.evoal.surrogate.optimisation';

import "data" from 'surrogate';

module 'search' {
	specify problem 'zdt1-model' {
		search for data 'x:0', data 'x:1'

		map with 'unknown-function' {}

		and minimise data 'f:1', minimise data 'f:2'

		// the first front of every generation, the candidates and ZDT1 at the candidates
		document := [
			'best-candidate-per-iteration' {},
			'candidates-per-iteration' {},
			'reference-values-per-individual' {
				reference := 'benchmark-function' {
					'benchmarks' := [
						'benchmark-configuration' {
							function := zdt1 {};
							reads := [data 'x:0', data 'x:1'];
							writes := [data 'f:1', data 'f:2'];
						}
					];
				};
			}
		];
	}

	configure 'evolutionary-algorithm' for 'zdt1-model' {
		'size-of-population' := 50;
		'number-of-offspring' := 50;
		'initialisation' := 'random-population' {};

		genotype := genotype {
			chromosomes := [
				'double-chromosome' {
					features := [data 'x:0', data 'x:1'];
					recombination := [ 'sbx-crossover' { probability := 0.9; 'distribution-index' := 20.0; } ];
					mutation := [ 'polynomial-mutation' { 'distribution-index' := 20.0; 'gene-probability' := 0.5; } ];
				}
			];
		};

		// NSGA-II: binary tournaments by the crowded-comparison operator, (mu + lambda) with
		// non-dominated sorting and crowding distance
		'parent-selection' := 'tournament-selection' { size := 2; };
		'comparator' := 'crowded-comparator' {};
		replacement := 'plus-replacement' { selection := 'nsga2-selection' {}; };

		// both objectives come from the multi-model file of 02-run-training.sh
		'optimisation-function' := 'surrogate' {
			'model-file' := "model/multi-model.pson";
			'input-space' := [data 'x:0', data 'x:1'];
			'output-space' := [data 'f:1', data 'f:2'];
		};

		// the search stops after 1550 predictions of the model
		'stopping-criteria' := [
			'evaluation-budget' {
				'maximum-evaluations' := 1550;
				'counted-evaluations' := 'evaluation-count.surrogate';
			}
		];
	}
}
