import type { AstNode } from 'langium';

import {
    isAttributeDefinition,
    isInstance,
    type AttributeDefinition,
    type AttributeReference,
    type Call,
    type FunctionDefinition,
    type Instance,
    type PathExpression,
    type ValueDefinitionReference
} from '../generated/ast.js';
import { qualifiedNameOf } from '../names.js';
import { attributesOf } from '../scope-provider.js';
import { attributeExpressionOf } from './attribute-values.js';
import { compareNumbers } from './comparison-operations.js';
import { ConstantEvaluator } from './constant-evaluator.js';
import { andThen, computed, incomplete, notComputable, type Evaluation } from './evaluation.js';
import { textOfExpression } from './expression-text.js';
import { evaluatePath, type KnownTypes } from './path-evaluator.js';
import { intOf, isList, isNumber, textOfValue, type NumberValue, type Value } from './values.js';

/** The functions on the selections of paths, with what they make of a selection. */
const SELECTION_FUNCTIONS: ReadonlyMap<string, (selection: readonly Value[]) => Evaluation> = new Map([
    ['de.evoal.core.constraints.count', (selection: readonly Value[]) => computed<Value>(intOf(selection.length))],
    ['de.evoal.core.constraints.exists', (selection: readonly Value[]) => computed<Value>(selection.length > 0)],
    ['de.evoal.core.constraints.max', (selection: readonly Value[]) => extremeOf('max', selection, 1)],
    ['de.evoal.core.constraints.min', (selection: readonly Value[]) => extremeOf('min', selection, -1)]
]);

/** The functions whose path may select nothing, so that it gives no warning. */
const SIZE_FUNCTIONS: ReadonlySet<string> = new Set(['de.evoal.core.constraints.count',
                                                     'de.evoal.core.constraints.exists']);

/**
 * Evaluates the condition of a constraint on an instance, as Java's `MultiVariateChecker`: `self` is the
 *   instance, and an attribute has its value in the instance, or its DL default if the instance does not
 *   set it. A path starts at the instance, and `count`, `exists`, `min` and `max` work on what it selects.
 *   The notes of the paths, e.g. that a path selects nothing since a position finds no value, are collected in
 *   {@link notes}, except for the paths of `count` and `exists`, which may select nothing.
 */
export class InstanceEvaluator extends ConstantEvaluator {
    /** The notes of the paths that the condition evaluated, e.g. `path "x[3]" that selects nothing: …`. */
    readonly notes: string[] = [];

    /**
     * @param self The instance that is checked.
     * @param knownTypes The types that the filters of the paths can name.
     */
    constructor(private readonly self: Instance, private readonly knownTypes: KnownTypes) {
        super();
    }

    override caseAttributeReference(reference?: AttributeReference): Evaluation {
        const attribute = reference?.attribute?.ref;
        if(reference === undefined || attribute === undefined) {
            return incomplete(`the attribute ${reference?.attribute?.$refText} links to nothing`);
        }

        const target = reference.target === undefined ? computed<Value>(this.self) : this.evaluate(reference.target);

        return andThen(target, instance => {
            return isInstance(instance)
                   ? this.valueOf(instance, attribute)
                   : notComputable(`cannot follow '${textOfExpression(reference)}'`);
        });
    }

    override caseCall(call: Call): Evaluation {
        const definition = call.function?.ref;
        if(definition === undefined) {
            return incomplete(`the function ${call.function?.$refText} links to nothing`);
        }

        const operation = SELECTION_FUNCTIONS.get(qualifiedNameOf(definition) ?? '');
        if(operation === undefined) {
            return super.caseCall(call);
        }

        if(call.parameters.length !== 1) {
            return notComputable(`'${definition.name}' takes one path expression`);
        }

        const notesBefore = this.notes.length;
        const argument = this.evaluate(call.parameters[0]);
        if(SIZE_FUNCTIONS.has(qualifiedNameOf(definition) ?? '')) {
            this.notes.splice(notesBefore);
        }

        return andThen(argument, selection => {
            return isList(selection)
                   ? operation(selection)
                   : notComputable(`'${definition.name}' takes a path expression, but got ${textOfValue(selection)}`);
        });
    }

    override casePathExpression(expression?: PathExpression): Evaluation {
        if(expression?.path === undefined) {
            return incomplete('a path is missing');
        }

        const selection = evaluatePath(expression.path, this.self, this.knownTypes);
        if(selection.kind === 'value' && selection.note !== undefined) {
            this.notes.push(selection.note);
        }

        return selection;
    }

    override caseValueDefinitionReference(reference: ValueDefinitionReference): Evaluation {
        const definition: AstNode | undefined = reference.definition?.ref;

        return isAttributeDefinition(definition)
               ? this.valueOf(this.self, definition)
               : super.caseValueDefinitionReference(reference);
    }

    /**
     * @returns The value of the attribute with the name of the given one. The type of the instance may
     *   declare an inherited attribute again, so the definition can differ.
     */
    private valueOf(instance: Instance, referenced: AttributeDefinition): Evaluation {
        const name = referenced.name;
        const type = instance.definition?.ref;
        if(type === undefined) {
            return incomplete(`the type ${instance.definition?.$refText} links to nothing`);
        }

        const attributes = attributesOf(type);
        if(!attributes.includes(referenced)) {
            return notComputable(`'${name}' is an attribute of another type than '${type.name}'`);
        }

        const expression = attributeExpressionOf(instance, name);
        const definition = attributes.find(attribute => attribute.name === name);

        const usesItself = notComputable(`the attribute '${name}' uses itself`);

        return andThen(expression, value => {
            return value === undefined
                   ? incomplete(`'${name}' is not set`)
                   : this.evaluateGuarded(value, definition?.type, usesItself);
        });
    }
}

/**
 * @returns Whether the function works on the selection of a path, e.g. `count`.
 */
export function isSelectionFunction(definition: FunctionDefinition): boolean {
    return SELECTION_FUNCTIONS.has(qualifiedNameOf(definition) ?? '');
}

/**
 * @param direction 1 for the largest number, -1 for the smallest one.
 * @returns The largest or the smallest number of the selection, which has none if it is empty or holds
 *   something else.
 */
function extremeOf(name: string, selection: readonly Value[], direction: 1 | -1): Evaluation {
    let extreme: NumberValue | undefined;
    for(const value of selection) {
        if(!isNumber(value)) {
            return notComputable(`'${name}' of ${textOfValue(value)}, which is no number`);
        }

        if(extreme === undefined || compareNumbers(value, extreme) === direction) {
            extreme = value;
        }
    }

    return extreme === undefined ? notComputable(`'${name}' of an empty selection`) : computed(extreme);
}
