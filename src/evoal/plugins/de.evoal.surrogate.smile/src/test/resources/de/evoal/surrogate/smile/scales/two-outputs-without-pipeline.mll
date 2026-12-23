import "definitions" from 'de.evoal.surrogate.ml';
import "definitions" from 'de.evoal.surrogate.smile.ml';

import "data" from 'de.evoal.surrogate.smile.scales.data';

module 'two-outputs-without-pipeline' {
    specify learning-task {
        input features 'x:0'
        output features 'y:0', 'y:1'

        learning from ["training.csv"]
        serialise to "output/model.pson"
    }

    // imports no pipeline module: the paths of the model find the type 'model-learner' through the imports of the
    // DL module
    specify model 'gaussian-process' {
        'kernel' := gaussian { 'σ' := 0.2; };
        'noise' := 0.1;
        'tolerance' := 1e-5;
        'iterations' := 0;
    }

    specify gof begin
        'rmse'();
    end
}
