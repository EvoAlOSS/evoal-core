import "definitions" from 'de.evoal.pipeline.base';
import "definitions" from 'de.evoal.surrogate.ml';
import "definitions" from 'de.evoal.surrogate.knn.ml';
import "definitions" from 'de.evoal.surrogate.pipeline';

import "data" from 'surrogate';

module training {
    specify learning-task {
        input features 'x:0'
        output features 'y:0'

        learning from ["output/training.csv"]

        // Each scheme learns on parts of the training data and assesses the rest. Its values
        // are a data set of its own in the goodness-of-fit file.
        assessing with [
            'k-fold-cross-validation' { 'k' := 5; },
            'leave-one-out-cross-validation' {},
            'bootstrap' { 'repetitions' := 50; },
            // four intervals of x:0: each part predicts a quarter of the range it never saw
            'block-cross-validation' { blocks := 'grid-blocks' { intervals := 4; }; }
        ]

        serialise to "output/model.pson" and "output/gof.json"
    }

    // The nearest neighbour reproduces every training point, so its goodness of fit on the
    // training data is perfect. A point between two training points at the same distance, as
    // on this grid, is predicted as the mean of both (Stone's tie-breaking).
    specify model 'knn' {
        'k' := 1;
        'tie-breaking' := 'stone' {};
    }

    // rrse compares the error of the surrogate with that of predicting a mean: the mean of the
    // assessed values, or the mean of the rows the model learned from (Witten, Frank and Hall).
    specify gof begin
        'rmse'();
        'R²'();
        'rrse'('reference-mean.assessment');
        'rrse'('reference-mean.training');
    end
}
