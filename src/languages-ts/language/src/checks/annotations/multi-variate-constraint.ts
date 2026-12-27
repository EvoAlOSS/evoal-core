import { AstUtils } from 'langium';

import { isInstance, isPathExpression, isValueDefinitionReference, type Expression } from '../../generated/ast.js';
import { writtenValueOf } from '../../interpreter/attribute-values.js';
import { textOfExpression } from '../../interpreter/expression-text.js';
import { InstanceEvaluator } from '../../interpreter/instance-evaluator.js';
import { parsePath } from '../../interpreter/path-parser.js';
import {
    configured,
    CONSTRAINTS_MODULE,
    invalidAnnotation,
    notCheckable,
    REPORTED_ELSEWHERE,
    satisfied,
    violated,
    type AnnotationChecker
} from '../annotation-checker.js';

/**
 * `@MultiVariateConstraint` on a type: the condition in its `expression` is true for every instance of the type, e.g.
 *   `self.'c1' + self.'c2' >= 4.0`. An attribute that the instance does not set has its DL default. A violation
 *   names the `message` of the annotation, or the condition if it has none, as Java always does.
 */
export const MULTI_VARIATE_CONSTRAINT: AnnotationChecker = {
    annotation: `${CONSTRAINTS_MODULE}.MultiVariateConstraint`,
    configure: settings => {
        const condition = settings.expressionOf('expression');
        if(condition === undefined) {
            return REPORTED_ELSEWHERE;
        }

        const pathError = firstPathError(condition);
        if(pathError !== undefined) {
            return invalidAnnotation(pathError);
        }

        const message = settings.valueOf('message');
        const violation = typeof message === 'string' ? `violates a constraint: ${message}`
                                                      : `violates '${textOfExpression(condition)}'`;

        return configured((value, context) => {
            if(!isInstance(value)) {
                return notCheckable('it is only known during the run');
            }

            if(!context.hasWellTypedValues(value)) {
                return notCheckable('a value of the instance has a wrong type');
            }

            const evaluator = new InstanceEvaluator(value, context.knownTypes);
            const evaluation = evaluator.evaluate(condition);
            evaluator.notes.forEach(note => context.warn(`has a constraint with a ${note}`));
            if(evaluation.kind === 'invalid') {
                const text = textOfExpression(condition);

                return violated(`has an invalid constraint '${text}': ${evaluation.message}`);
            }

            if(evaluation.kind === 'notComputable') {
                return notCheckable(evaluation.reason);
            }

            return evaluation.value === true ? satisfied() : violated(violation);
        });
    }
};

/**
 * @returns The message of the first path of the condition with a syntax error, also of one in a constant, so that the
 *   annotation reports it and not every instance.
 */
function firstPathError(condition: Expression): string | undefined {
    for(const node of AstUtils.streamAst(condition)) {
        const expression = isValueDefinitionReference(node) ? writtenValueOf(node) : node;
        const text = isPathExpression(expression) ? expression.path : undefined;
        const path = parsePath(text ?? '');
        if(text !== undefined && path.kind === 'invalid') {
            return path.message;
        }
    }

    return undefined;
}
