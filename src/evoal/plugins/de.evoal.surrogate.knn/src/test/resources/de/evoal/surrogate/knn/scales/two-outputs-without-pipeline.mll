import "definitions" from 'de.evoal.surrogate.ml';
import "definitions" from 'de.evoal.surrogate.knn.ml';

import "data" from 'de.evoal.surrogate.knn.scales.data';

module 'two-outputs-without-pipeline' {
    specify learning-task {
        input features 'x:0'
        output features 'y:0', 'y:1'

        learning from ["training.csv"]
        serialise to "output/model.pson"
    }

    // imports no pipeline module: the paths of the model find the type 'model-learner' through the imports of the
    // DL module
    specify model knn { 'k' := 3; 'tie-breaking' := 'stone' {}; }

    specify gof begin
        'rmse'();
    end
}
