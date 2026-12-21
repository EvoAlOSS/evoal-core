import "definitions" from 'de.evoal.pipeline.base';
import "definitions" from 'de.evoal.surrogate.ml';
import "definitions" from 'de.evoal.surrogate.pipeline';
import "definitions" from 'de.evoal.surrogate.simple.ml';

import "data" from 'de.evoal.surrogate.simple.features.data';

module 'two-outputs' {
    specify learning-task {
        input features 'x:0'
        output features 'y:0', 'y:1'

        learning from ["training.csv"]
        serialise to "output/model.pson"
    }

    specify model 'linear-regression' {}

    specify gof begin
        'rmse'();
    end
}
