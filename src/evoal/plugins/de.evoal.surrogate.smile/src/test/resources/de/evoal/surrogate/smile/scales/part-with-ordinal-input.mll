import "definitions" from 'de.evoal.pipeline.base';
import "definitions" from 'de.evoal.surrogate.ml';
import "definitions" from 'de.evoal.surrogate.pipeline';
import "definitions" from 'de.evoal.surrogate.smile.ml';

import "data" from 'de.evoal.surrogate.smile.scales.data';

module 'part-with-ordinal-input' {
    specify learning-task {
        input features 'x:0', 'o:0'
        output features 'y:0', 'y:1'

        learning from ["training.csv"]
        serialise to "output/model.pson"
    }

    // the Gaussian process learns from the ordinal input 'o:0'
    specify model 'multi-model' {
        'parts' := [
            'model-part' {
                'inputs' := [data 'o:0'];
                'outputs' := [data 'y:0'];
                'model' := 'gaussian-process' {
                    'kernel' := gaussian { 'σ' := 0.2; };
                    'noise' := 0.1;
                    'tolerance' := 1e-5;
                    'iterations' := 0;
                };
            },
            'model-part' {
                'outputs' := [data 'y:1'];
                'model' := 'gradient-boosting' {
                    'point-prediction' := 'point-prediction.median';
                    'number-trees' := 200;
                    shrinkage := 0.1;
                    'max-depth' := 4;
                    'max-nodes' := 8;
                    'node-size' := 5;
                    'sampling-fraction' := 0.7;
                    'row-sampling' := 'row-sampling.shared';
                    coverage := 0.9;
                };
            }
        ];
    }

    specify gof begin
        'rmse'();
    end
}
