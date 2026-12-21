import "definitions" from 'de.evoal.pipeline.base';
import "definitions" from 'de.evoal.surrogate.ml';
import "definitions" from 'de.evoal.surrogate.pipeline';
import "definitions" from 'de.evoal.surrogate.simple.ml';

import "data" from 'de.evoal.surrogate.simple.features.data';

module 'step-with-one-input' {
    specify learning-task {
        input features 'x:0', 'x:1'
        output features 'y:0'

        learning from ["training.csv"]
        serialise to "output/model.pson"
    }

    specify model 'polynomial-regression' { degree := 2; }

    specify gof begin
        'rmse'();
    end

    // the model learns from one of the two inputs of the learning task
    use cases
      specify learning
      begin
        'execute'([
            step { component 'training-data-loader' {} },
            step { component 'model-learner' { 'input-features' := [data 'x:0']; } }
        ]);
      end;
    end
}
