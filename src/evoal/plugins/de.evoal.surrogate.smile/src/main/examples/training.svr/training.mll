import "definitions" from 'de.evoal.pipeline.base';
import "definitions" from 'de.evoal.surrogate.ml';
import "definitions" from 'de.evoal.surrogate.pipeline';
import "definitions" from 'de.evoal.surrogate.smile.ml';

import "data" from 'surrogate';

module 'training' {
    specify learning-task {
        input features 'x:0'
        output features 'y:0'

        learning from ["output/training.csv"]
        serialise to "output/svr.pson" and "output/svr-gof.json"
    }

    // x:0 and y:0 with mean 0 and standard deviation 1, fitted on the training data. The model
    // file undoes the step of y:0 after the prediction, so the model predicts in the unit of y:0
    specify preparation steps [
        step {
            component 'z-score-normalisation' {
                'features' := [data 'x:0', data 'y:0'];
            }
        }
    ]

    // the SVR learns on the prepared data, so ε is in standard deviations of y:0 (9.6) and σ in
    // standard deviations of x:0 (2.9): ε is about 1 and σ about 2.9 in the units of the data
    specify model 'epsilon-svr' {
        'ε' := 0.1;
        'soft-margin' := 10.0;
        tolerance := 0.001;
        'kernel' := gaussian { 'σ' := 1.0; };
    }

    specify gof begin
        'R²'();
    end
}
