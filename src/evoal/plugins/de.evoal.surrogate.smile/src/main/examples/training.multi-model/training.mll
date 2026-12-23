import "definitions" from 'de.evoal.pipeline.base';
import "definitions" from 'de.evoal.surrogate.ml';
import "definitions" from 'de.evoal.surrogate.pipeline';
import "definitions" from 'de.evoal.surrogate.smile.ml';

import "data" from 'surrogate';

module 'training' {
	specify learning-task {
		input features 'x:0', 'x:1'
		output features 'f:1', 'f:2'

		learning from [ "output/training.csv" ]

		testing with [ "output/test.csv" ]

		// the model file holds the ONNX model of the gradient boosting part, whose bytes contain
		// EvoAl's version; it is written outside output/, whose files the CI compares as text
		serialise to "model/multi-model.pson" and "output/gof.json"
	}

	// f:1 with mean 0 and standard deviation 1 for the Gaussian process, whose prior has the
	// mean 0 and the variance 1. The model file undoes the step after the prediction
	specify preparation steps [
		step {
			component 'z-score-normalisation' {
				'features' := [data 'f:1'];
			}
		}
	]

	// one part per objective: f:1 = x:0 depends on x:0 only and is learned by a Gaussian
	// process, f:2 depends on both variables and is learned by gradient boosting
	specify model 'multi-model' {
		'parts' := [
			'model-part' {
				'inputs' := [data 'x:0'];
				'outputs' := [data 'f:1'];
				'model' := 'gaussian-process' {
					'kernel' := gaussian { 'σ' := 0.2; };
					'noise' := 0.01;
					'tolerance' := 1e-5;
					'iterations' := 0;
				};
			},
			'model-part' {
				'outputs' := [data 'f:2'];
				'model' := 'gradient-boosting' {
					'point-prediction' := 'point-prediction.median';
					'number-trees' := 200;
					shrinkage := 0.1;
					'max-depth' := 4;
					'max-nodes' := 8;
					'node-size' := 5;
					'sampling-fraction' := 0.7;
					'row-sampling' := 'row-sampling.shared';
					coverage := 0.9;
				};
			}
		];
	}

	specify gof begin
		'rmse'();
		'R²'();
	end
}
