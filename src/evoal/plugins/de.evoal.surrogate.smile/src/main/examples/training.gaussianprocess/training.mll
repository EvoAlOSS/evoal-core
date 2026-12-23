import "definitions" from 'de.evoal.pipeline.base';
import "definitions" from 'de.evoal.surrogate.ml';
import "definitions" from 'de.evoal.surrogate.pipeline';
import "definitions" from 'de.evoal.surrogate.smile.ml';

import "data" from 'surrogate';

module 'training' {
	specify learning-task {
		input features 'x:0'
		output features 'y:0'

		// the nine points of training-data.generator, without (0.6, 0.9)
		learning from [ "output/left.csv", "output/right.csv" ]

		// the gap (0.6, 0.9): the default testing use case assesses the model on it
		testing with [ "output/test.csv" ]

		serialise to "output/gaussian-process.pson" and "output/gof.json"
	}

	// y:0 with mean 0 and standard deviation 1, fitted on the training data, for the Gaussian
	// process, whose prior has the mean 0 and the variance 1. The model file undoes the step
	// after the prediction, so the model predicts in the unit of y:0
	specify preparation steps [
		step {
			component 'z-score-normalisation' {
				'features' := [data 'y:0'];
			}
		}
	]

	// the length scale σ and the noise are starting values: with 'iterations' > 0 they are
	// fitted to the training data, and the fitted values are logged and stored in the model file.
	// The noise is in the unit of the prepared y:0, a share of its variance. From the starting
	// noise 0.1 the fit converges, from 0.01 Smile's line search stops early at a worse point
	specify model 'gaussian-process' {
		'kernel' := gaussian { 'σ' := 0.2; };
		'noise' := 0.1;
		'tolerance' := 1e-5;
		'iterations' := 100;
	}

	specify gof begin
	    'rmse'();
	    'R²'();
	end
}
