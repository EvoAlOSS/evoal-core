import "definitions" from 'de.evoal.surrogate.ml';
import "definitions" from 'de.evoal.surrogate.simple.ml';

import "data" from 'de.evoal.surrogate.simple.features.data';

module 'two-inputs-without-pipeline' {
    specify learning-task {
        input features 'x:0', 'x:1'
        output features 'y:0'

        learning from ["training.csv"]
        serialise to "output/model.pson"
    }

    specify model 'polynomial-regression' { degree := 2; }

    specify gof begin
        'rmse'();
    end
}
