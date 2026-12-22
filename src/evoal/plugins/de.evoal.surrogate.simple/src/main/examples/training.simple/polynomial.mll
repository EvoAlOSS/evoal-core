import "definitions" from 'de.evoal.surrogate.ml';
import "definitions" from 'de.evoal.surrogate.simple.ml';

import "data" from 'surrogate';

module 'polynomial' {
    specify learning-task {
        input features 'x:0'
        output features 'y:0'

        learning from ["output/training.csv"]
        serialise to "output/polynomial.pson" and "output/polynomial-gof.json"
    }

    // the parabola ŷ = β₀ + β₁ x + β₂ x². The inputs lie around 0, so they need no
    // 'z-score-normalisation'
    specify model 'polynomial-regression' { degree := 2; }

    specify gof begin
        'R²'();
    end
}
