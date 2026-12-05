import "definitions" from 'de.evoal.pipeline.base';
import "definitions" from 'de.evoal.surrogate.ml';
import "definitions" from 'de.evoal.surrogate.pipeline';
import "definitions" from 'de.evoal.surrogate.smile.ml';

import "data" from 'de.evoal.surrogate.smile.kernels.data';

module 'svr-sum-hellinger' {
    specify learning-task {
        input features 'x:0'
        output features 'y:0'

        learning from ["training.csv"]
        serialise to "output/model.pson"
    }

    specify validation steps []

    specify preparation steps []

    specify model 'epsilon-svr' {
        'soft-margin' := 1.0;
        'tolerance' := 0.001;
        'ε' := 0.1;
        kernel := sum { 'kernel-1' := linear {}; 'kernel-2' := hellinger {}; };
    }

    specify gof begin
        'rmse'();
    end
}
