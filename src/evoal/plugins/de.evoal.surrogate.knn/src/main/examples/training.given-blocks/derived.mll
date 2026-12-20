import "definitions" from 'de.evoal.pipeline.base';
import "definitions" from 'de.evoal.surrogate.ml';
import "definitions" from 'de.evoal.surrogate.knn.ml';
import "definitions" from 'de.evoal.surrogate.pipeline';

import "data" from 'surrogate';

module derived {
    specify learning-task {
        input features 'x:0'
        output features 'y:0'

        learning from ["training.csv"]

        // EvoAl derives the resampling use case: each batch is held out once
        assessing with [
            'block-cross-validation' { blocks := 'given-blocks' { feature := data 'batch'; }; }
        ]

        serialise to "output/derived/model.pson" and "output/derived/gof.json"
    }

    specify model 'knn' {
        'k' := 1;
        'tie-breaking' := 'stone' {};
    }

    specify gof begin
        'rmse'();
        'R²'();
    end
}
