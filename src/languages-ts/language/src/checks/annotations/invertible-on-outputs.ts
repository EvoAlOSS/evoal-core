import { AstUtils } from 'langium';

import {
    isInstance,
    isMachineLearningModule,
    type TypeDefinition
} from '../../generated/ast.js';
import { qualifiedNameOf } from '../../names.js';
import { supertypesOf } from '../../scope-provider.js';
import { configured, notCheckable, satisfied, violated, type AnnotationChecker } from '../annotation-checker.js';
import { SURROGATE_PIPELINE_MODULE } from '../type-checker.js';
import { dataOf } from '../types/learning-task-features.js';

/** The DL type of the preparation steps whose effect can be undone. */
const INVERTIBLE_STEP = `${SURROGATE_PIPELINE_MODULE}.invertible-preparation-step`;

/**
 * `@InvertibleOnOutputs` on a preparation step: a step that cannot be undone names no output feature of the learning
 *   task of its MLL module in its `features`, since a prediction would keep the effect.
 */
export const INVERTIBLE_ON_OUTPUTS: AnnotationChecker = {
    annotation: `${SURROGATE_PIPELINE_MODULE}.InvertibleOnOutputs`,
    configure: () => configured(step => {
        if(!isInstance(step)) {
            return notCheckable('it is not a parsed step');
        }

        const module = AstUtils.getContainerOfType(step, isMachineLearningModule);
        if(module === undefined) {
            return notCheckable('it is not part of an MLL module');
        }

        const isInvertible = supertypesOf(step.definition?.ref).some(type => qualifiedNameOf(type) === INVERTIBLE_STEP);
        if(isInvertible) {
            return satisfied();
        }

        const outputs = new Set<TypeDefinition | undefined>(module.task?.outputs.map(output => output.ref));
        const output = dataOf(step, 'features').map(({ data }) => data)
                                               .find(feature => outputs.has(feature));

        return output === undefined
               ? satisfied()
               : violated(`transforms the output feature '${output.name}' but cannot be undone after the prediction; `
                          + 'use an invertible preparation step');
    })
};
