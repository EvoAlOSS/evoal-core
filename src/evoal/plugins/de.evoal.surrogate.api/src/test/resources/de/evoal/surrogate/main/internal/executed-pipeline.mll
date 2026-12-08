import "definitions" from 'de.evoal.pipeline.base';
import "definitions" from 'de.evoal.surrogate.ml';
import "definitions" from 'de.evoal.surrogate.pipeline';
import "definitions" from 'de.evoal.surrogate.main.internal.model';

import "data" from 'de.evoal.surrogate.main.internal.data';

// A written-out learning use case that executes a pipeline, which records the training rows (#397).
module 'executed-pipeline' {
	specify learning-task {
		input features 'x:0'
		output features 'y:0'

		learning from ["training.json"]
		serialise to "output/model.pson"
	}

	specify validation steps [
		step {
			component 'training-data-loader' {}
			writes [data 'x:0', data 'y:0'];
		}
		step {
			component 'assessment-data' { 'data-set' := "training"; }
			reads [data 'x:0', data 'y:0'];
		}
	]

	specify preparation steps []

	specify model 'test-model' {}

	specify gof begin
		rmse();
	end

	use cases
	  specify learning
	  begin
		'execute'('validation');

		'gof-calculator'();
	  end;

	  specify predicting
	  begin
		step {
			component 'model-prediction' {}
			reads [data 'x:0'];
			writes [data 'y:0'];
		}
	  end;
	end
}
