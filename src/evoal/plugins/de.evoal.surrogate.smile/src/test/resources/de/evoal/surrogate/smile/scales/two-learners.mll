import "definitions" from 'de.evoal.pipeline.base';
import "definitions" from 'de.evoal.surrogate.ml';
import "definitions" from 'de.evoal.surrogate.pipeline';
import "definitions" from 'de.evoal.surrogate.simple.ml';
import "definitions" from 'de.evoal.surrogate.smile.ml';

import "data" from 'de.evoal.surrogate.smile.scales.data';

module 'two-learners' {
    specify learning-task {
        input features 'x:0', 'o:0'
        output features 'y:0', 'y:1'

        learning from ["training.csv"]
        serialise to "output/model.pson"
    }

    // not learned: both steps learn a model of their own
    specify model identity {}

    specify gof begin
        'rmse'();
    end

    // each step learns one output with its own model and inputs. Only the Gaussian process learns from the ordinal
    // input 'o:0'
    use cases
      specify learning
      begin
        'execute'([
            step { component 'training-data-loader' {} },
            step {
                component 'model-learner' {
                    'model' := 'epsilon-svr' {
                        'soft-margin' := 1.0;
                        'tolerance' := 0.001;
                        'ε' := 0.1;
                        kernel := gaussian { 'σ' := 0.2; };
                    };
                    'model-file' := "output/svr.pson";
                    'input-features' := [data 'x:0'];
                    'output-features' := [data 'y:0'];
                }
            },
            step {
                component 'model-learner' {
                    'model' := 'gaussian-process' {
                        'kernel' := gaussian { 'σ' := 0.2; };
                        'noise' := 0.1;
                        'tolerance' := 1e-5;
                        'iterations' := 0;
                    };
                    'model-file' := "output/gaussian-process.pson";
                    'input-features' := [data 'o:0'];
                    'output-features' := [data 'y:1'];
                }
            }
        ]);
      end;
    end
}
