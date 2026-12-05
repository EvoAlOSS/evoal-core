import "definitions" from 'de.evoal.core.junit.dsl.valid.types';

import "data" from 'de.evoal.core.junit.dsl.valid.data';

module 'de.evoal.core.junit.dsl.linking.linking' {
    specify learning-task {
        input features 'x'
        output features 'y'

        learning from ["training.json"]
        serialise to "model.pson"
    }

    specify validation steps []

    specify preparation steps []

    specify model 'unknown' {}
}
