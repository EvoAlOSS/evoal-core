import "definitions" from 'de.evoal.pipeline.base';
import "definitions" from 'de.evoal.surrogate.ml';
import "definitions" from 'de.evoal.surrogate.pipeline';
import "definitions" from 'de.evoal.surrogate.smile.ml';

import "data" from 'de.evoal.surrogate.smile.scales.data';

module 'learner-with-one-input' {
    specify learning-task {
        input features 'x:0', 'o:0'
        output features 'y:0'

        learning from ["training.csv"]
        serialise to "output/model.pson"
    }

    specify model 'gaussian-process' {
        'kernel' := gaussian { 'σ' := 0.2; };
        'noise' := 0.1;
        'tolerance' := 1e-5;
        'iterations' := 0;
    }

    specify gof begin
        'rmse'();
    end

    // the model learns from the input 'x:0' of the learning task only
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
