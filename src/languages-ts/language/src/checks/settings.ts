import {
    isClassDefinition,
    isPathExpression,
    type AttributeDefinition,
    type Expression,
    type Instance
} from '../generated/ast.js';
import { attributeExpressionOf, writtenValueOf } from '../interpreter/attribute-values.js';
import { ConstantEvaluator } from '../interpreter/constant-evaluator.js';
import type { Value } from '../interpreter/values.js';
import { attributesOf } from '../scope-provider.js';

/**
 * The values of the attributes of an annotation or of another instance, with the defaults of its DL type. An
 *   attribute that the file lacks or whose value is only known during the run has no value.
 */
export class Settings {
    private readonly evaluator = new ConstantEvaluator();

    /**
     * @param instance The instance, e.g. the annotation `@UpperBoundary { boundary := 1.0; }`.
     */
    constructor(private readonly instance: Instance) {
    }

    /**
     * @returns The attribute of the instance's type with the name.
     */
    private attributeNamed(name: string): AttributeDefinition | undefined {
        return attributesOf(this.instance.definition?.ref).find(attribute => attribute.name === name);
    }

    /**
     * @returns The expression of the attribute as it is written, e.g. the condition of a constraint.
     */
    expressionOf(name: string): Expression | undefined {
        const expression = attributeExpressionOf(this.instance, name);

        return expression.kind === 'value' ? expression.value : undefined;
    }

    /**
     * @returns Whether the name of every attribute that the file sets links. Otherwise an attribute that seems to be
     *   missing can be a misspelled one.
     */
    isComplete(): boolean {
        return this.instance.attributes.every(attribute => attribute.definition?.ref !== undefined);
    }

    /**
     * @returns Whether the instance is an annotation on a DL type, which is checked on the instances of the type.
     */
    isOnType(): boolean {
        return isClassDefinition(this.instance.$container);
    }

    /**
     * @returns The text of the path in the attribute, also of one in a constant, `undefined` if its value is no path.
     */
    pathOf(name: string): string | undefined {
        const expression = writtenValueOf(this.expressionOf(name));

        return isPathExpression(expression) ? expression.path : undefined;
    }

    /**
     * @returns The value of the attribute.
     */
    valueOf(name: string): Value | undefined {
        const expression = this.expressionOf(name);
        const type = this.attributeNamed(name)?.type;
        const evaluation = this.evaluator.evaluateAs(expression, type);

        return evaluation.kind === 'value' ? evaluation.value : undefined;
    }
}
