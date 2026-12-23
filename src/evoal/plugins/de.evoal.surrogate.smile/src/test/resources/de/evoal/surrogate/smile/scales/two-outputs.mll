import "definitions" from 'de.evoal.pipeline.base';
import "definitions" from 'de.evoal.surrogate.ml';
import "definitions" from 'de.evoal.surrogate.pipeline';
import "definitions" from 'de.evoal.surrogate.smile.ml';

import "data" from 'de.evoal.surrogate.smile.scales.data';

module 'two-outputs' {
    specify learning-task {
        input features 'x:0'
        output features 'y:0', 'y:1', 'y:2', 'y:3', 'y:4', 'y:5'

        learning from ["training.csv"]
        serialise to "output/model.pson"
    }

    // every part has two outputs, but each of the three models predicts exactly one
    specify model 'multi-model' {
        'parts' := [
            'model-part' {
                'outputs' := [data 'y:0', data 'y:1'];
                'model' := 'epsilon-svr' {
                    'soft-margin' := 1.0;
                    'tolerance' := 0.001;
                    'ε' := 0.1;
                    kernel := gaussian { 'σ' := 0.2; };
                };
            },
            'model-part' {
                'outputs' := [data 'y:2', data 'y:3'];
                'model' := 'gaussian-process' {
                    'kernel' := gaussian { 'σ' := 0.2; };
                    'noise' := 0.1;
                    'tolerance' := 1e-5;
                    'iterations' := 0;
                };
            },
            'model-part' {
                'outputs' := [data 'y:4', data 'y:5'];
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
