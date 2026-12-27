import "definitions" from 'de.evoal.pipeline.base';
import "definitions" from 'de.evoal.surrogate.ml';
import "definitions" from 'de.evoal.surrogate.pipeline';
import "definitions" from 'de.evoal.surrogate.smile.ml';
import "definitions" from 'de.evoal.surrogate.adaption.density.ml';
import "definitions" from 'de.evoal.surrogate.adaption.interval.ml';

import "data" from 'surrogate';

module 'training' {
    specify learning-task {
        input features 'x:0'
        output features 'y:0'

        // the grid of training-data.generator without the gap (0.69, 0.81)
        learning from [ "output/training.csv" ]

        // the gap (0.69, 0.81), on which the default testing use case assesses the model
        testing with [ "output/test.csv" ]

        serialise to "output/model.pson" and "output/gof.json"
    }

    // x:0 and y:0 with mean 0 and standard deviation 1: 'predictive-error' uses the soft margin C of
    // the SVR as the regularisation γ of the LS-SVR (Plump et al. 2021), and C is chosen for the
    // scale of the prepared output. 'ε' and the 'σ' of the kernel are in standard deviations of the
    // prepared data
    specify preparation steps [
        step {
            component 'z-score-normalisation' {
                'features' := [data 'x:0', data 'y:0'];
            }
        }
    ]

    specify model 'epsilon-svr' {
        'ε' := 0.05;
        'soft-margin' := 100.0;
        tolerance := 0.001;
        'kernel' := gaussian { 'σ' := 0.2; };
    }

    specify gof begin
        'rmse'();
        'R²'();
        // information for the adaption steps, stored with the model
        'kernel-density-estimation'(0.05);
        'gaussian-density-estimation'();
        'predictive-error'();
    end
}
