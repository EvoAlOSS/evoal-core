import "definitions" from 'de.evoal.pipeline.base';
import "definitions" from 'de.evoal.surrogate.ml';
import "definitions" from 'de.evoal.surrogate.pipeline';
import "definitions" from 'de.evoal.surrogate.main.internal.model';

import "data" from 'de.evoal.surrogate.main.internal.data';
module 'preparation-with-constants' {
    const data 'second' := data 'x:1';
    const array data 'inputs' := [data 'x:0', 'second'];
    const data 'output' := data 'y:0';

    specify learning-task {
        input features 'x:0', 'x:1'
        output features 'y:0'

        learning from ["training.json"]
        serialise to "output/model.pson"
    }

    specify preparation steps [
        step {
            component 'min-max-normalisation' {
                'features' := 'inputs';
            }
        }
        step {
            component 'z-score-normalisation' {
                'features' := ['output'];
                'μ' := [20000.0];
                'σ' := [400.0];
            }
        }
    ]

    specify model 'test-model' {}

    specify gof begin
        rmse();
    end
}
