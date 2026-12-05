import "definitions" from 'de.evoal.pipeline.base';
import "definitions" from 'de.evoal.surrogate.ml';
import "definitions" from 'de.evoal.surrogate.pipeline';
import "definitions" from 'de.evoal.surrogate.smile.ml';

import "data" from 'de.evoal.surrogate.smile.kernels.data';

module 'gp-product-hellinger' {
    specify learning-task {
        input features 'x:0'
        output features 'y:0'

        learning from ["training.csv"]
        serialise to "output/model.pson"
    }

    specify validation steps []

    specify preparation steps []

    specify model 'gaussian-process' {
        'kernel' := product { 'kernel-1' := hellinger {}; 'kernel-2' := gaussian { 'σ' := 0.2; }; };
        'noise' := 0.01;
        'normalize' := true;
        'tolerance' := 1e-5;
        'iterations' := 0;
    }

    specify gof begin
        'rmse'();
    end
}
