import "definitions" from 'de.evoal.pipeline.base';
import "definitions" from 'de.evoal.surrogate.ml';
import "definitions" from 'de.evoal.surrogate.knn.ml';
import "definitions" from 'de.evoal.surrogate.pipeline';

import "data" from 'surrogate';

module 'written-out' {
    specify learning-task {
        input features 'x:0'
        output features 'y:0'

        learning from ["training.csv"]

        serialise to "output/written-out/model.pson" and "output/written-out/gof.json"
    }

    specify model 'knn' {
        'k' := 1;
        'tie-breaking' := 'stone' {};
    }

    specify gof begin
        'rmse'();
        'R²'();
    end

    use cases
        // the resampling use case that derived.mll gets, without assessing with: the module
        // has no validation and no preparation steps, so the parts only learn
        specify resampling
        begin
            'resample'('block-cross-validation' { blocks := 'given-blocks' { feature := data 'batch'; }; },
                       [step { component 'model-learner' {} }],
                       []);
            'store-model'();
        end;
    end
}
