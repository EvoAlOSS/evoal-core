import "definitions" from 'de.evoal.pipeline.base';
import "definitions" from 'de.evoal.surrogate.ml';
import "definitions" from 'de.evoal.surrogate.pipeline';
import "definitions" from 'de.evoal.surrogate.simple.ml';

import "data" from 'de.evoal.surrogate.simple.features.data';

module 'parts-with-two' {
    specify learning-task {
        input features 'x:0', 'x:1'
        output features 'y:0', 'y:1', 'y:2', 'y:3'

        learning from ["training.csv"]
        serialise to "output/model.pson"
    }

    specify model 'multi-model' {
        'parts' := [
            'model-part' {
                'inputs' := [data 'x:0', data 'x:1'];
                'outputs' := [data 'y:0'];
                'model' := 'linear-regression' {};
            },
            'model-part' {
                // the part has all inputs of the learning task
                'outputs' := [data 'y:1'];
                'model' := 'polynomial-regression' { degree := 2; };
            },
            'model-part' {
                'inputs' := [data 'x:0'];
                'outputs' := [data 'y:2', data 'y:3'];
                'model' := 'polynomial-regression' { degree := 2; };
            }
        ];
    }

    specify gof begin
        'rmse'();
    end
}
