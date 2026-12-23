import "definitions" from 'de.evoal.pipeline.base';
import "definitions" from 'de.evoal.surrogate.ml';
import "definitions" from 'de.evoal.surrogate.pipeline';
import "definitions" from 'de.evoal.surrogate.smile.ml';

import "data" from 'de.evoal.surrogate.smile.scales.data';

module 'ordinal-input' {
    specify learning-task {
        input features 'x:0', 'o:0'
        output features 'y:0'

        learning from ["training.csv"]
        serialise to "output/model.pson"
    }

    // the Gaussian process learns from both inputs, one of them ordinal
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
