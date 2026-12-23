import "definitions" from 'de.evoal.pipeline.base';
import "definitions" from 'de.evoal.surrogate.ml';
import "definitions" from 'de.evoal.surrogate.pipeline';
import "definitions" from 'de.evoal.surrogate.knn.ml';
import "definitions" from 'de.evoal.surrogate.smile.ml';

import "data" from 'de.evoal.surrogate.smile.scales.data';

module 'nominal-output' {
    specify learning-task {
        input features 'x:0'
        output features 'n:0', 'n:1'

        learning from ["training.csv"]
        serialise to "output/model.pson"
    }

    // both models average or subtract output values, which a nominal output does not allow
    specify model 'multi-model' {
        'parts' := [
            'model-part' {
                'outputs' := [data 'n:0'];
                'model' := 'gaussian-process' {
                    'kernel' := gaussian { 'σ' := 0.2; };
                    'noise' := 0.1;
                    'tolerance' := 1e-5;
                    'iterations' := 0;
                };
            },
            'model-part' {
                'outputs' := [data 'n:1'];
                'model' := knn { 'k' := 3; 'tie-breaking' := 'stone' {}; };
            }
        ];
    }

    specify gof begin
        'rmse'();
    end
}
