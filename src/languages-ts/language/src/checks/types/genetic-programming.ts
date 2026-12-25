import type { ValidationAcceptor } from 'langium';

import {
    isArrayType,
    isDataDescription,
    isRealType,
    isStructuredDataDescription,
    type AttributeDefinition,
    type Instance
} from '../../generated/ast.js';
import { qualifiedNameOf } from '../../names.js';
import { supertypesOf } from '../../scope-provider.js';
import { CONSTRAINTS_MODULE } from '../annotation-checker.js';
import { Settings } from '../settings.js';
import type { DefinitionChecker, TypeChecker } from '../type-checker.js';
import { valueNodeOf } from './step-data.js';

/** The module of the types of genetic programming. */
const GENETIC_PROGRAMMING_MODULE = 'de.evoal.optimisation.gp.genetic-programming';

/** The base type of the constants of an expression. */
const CONSTANT = `${GENETIC_PROGRAMMING_MODULE}.constant`;

/** The base type of the nodes of an expression. */
const EXPRESSION = `${GENETIC_PROGRAMMING_MODULE}.expression`;

/** The name of the attribute of a constant type. */
const VALUE = 'value';

/** The type of the variables, which has no subtypes. */
const VARIABLE = `${GENETIC_PROGRAMMING_MODULE}.variable`;

/** The annotations that the `'value'` of a constant type needs, by their names in the messages. */
const BOUNDARIES: ReadonlyMap<string, string> = new Map([
    ['@LowerBoundary', `${CONSTRAINTS_MODULE}.LowerBoundary`],
    ['@UpperBoundary', `${CONSTRAINTS_MODULE}.UpperBoundary`]
]);

/**
 * Reports the data of the attribute of the instance when it is not structured data whose type is `'expression'` or
 *   a subtype, as the Java checks of `'symbolic-regression-fitness'` and `UsesVariableCheck` require. Data that links
 *   to nothing is reported by the linking.
 */
function checkExpressionData(instance: Instance, attribute: string, owner: string, accept: ValidationAcceptor): void {
    const data = new Settings(instance).valueOf(attribute);
    const node = valueNodeOf(instance, attribute);
    if(node === undefined || !isDataDescription(data)) {
        return;
    }

    const isStructured = isStructuredDataDescription(data);
    const type = isStructured ? data.type?.ref : undefined;
    if(isStructured && type === undefined) {
        return;
    }

    const isExpression = supertypesOf(type).some(candidate => qualifiedNameOf(candidate) === EXPRESSION);
    if(!isExpression) {
        const actual = type === undefined ? 'no structured data' : `data of instance '${type.name}'`;
        accept('error',
               `The '${attribute}' of '${owner}' has to be data of instance 'expression' or of a subtype, but `
               + `'${data.name}' is ${actual}.`,
               { node });
    }
}

/**
 * The `function` of a `'symbolic-regression-fitness'` is an expression, as `SymbolicRegressionFitness` of Java
 *   requires at its start.
 */
export const SYMBOLIC_REGRESSION_FITNESS: TypeChecker = {
    type: `${GENETIC_PROGRAMMING_MODULE}.symbolic-regression-fitness`,
    check: (instance, accept) => {
        checkExpressionData(instance, 'function', 'symbolic-regression-fitness', accept);
    }
};

/**
 * The `model` of a `'uses-variable'` is an expression, since the type belongs to the module of genetic programming.
 */
export const USES_VARIABLE: TypeChecker = {
    type: `${GENETIC_PROGRAMMING_MODULE}.uses-variable`,
    check: (instance, accept) => {
        checkExpressionData(instance, 'model', 'uses-variable', accept);
    }
};

/**
 * The `'value'` of a constant type has both boundaries, since the builder draws a value without a boundary from the
 *   whole range of real. The type that declares the `'value'` is checked, a subtype that inherits it is not.
 */
export const CONSTANT_BOUNDARIES: DefinitionChecker = {
    type: CONSTANT,
    check: (definition, accept) => {
        const value = definition.attributes.find(attribute => attribute.name === VALUE);
        if(value === undefined) {
            return;
        }

        const annotations = new Set(value.constraints.map(annotation => annotation.definition?.ref)
                                                     .filter(type => type !== undefined)
                                                     .map(qualifiedNameOf));
        const missing = [...BOUNDARIES].filter(([, type]) => !annotations.has(type))
                                       .map(([name]) => name);
        if(missing.length > 0) {
            accept('error',
                   `The 'value' of the constant type '${definition.name}' has no ${missing.join(' and no ')}, so its `
                   + 'values would be drawn from the whole range of real: add @LowerBoundary and @UpperBoundary to '
                   + "its 'value', equal boundaries for a fixed constant.",
                   { node: value, property: 'name' });
        }
    }
};

/**
 * @returns Why the attribute of a constant type breaks the rule of {@link CONSTANT_VALUE}, `undefined` if it is a
 *   single real `'value'`.
 */
function constantAttributeProblemOf(attribute: AttributeDefinition): string | undefined {
    if(attribute.name !== VALUE) {
        return `it has the attribute '${attribute.name}'`;
    }

    if(isRealType(attribute.type)) {
        return undefined;
    }

    const declared = attribute.type.$cstNode?.text;
    const actual = isArrayType(attribute.type) || declared === undefined ? 'no single real' : declared;

    return `its 'value' is ${actual}`;
}

/**
 * A constant type has exactly one attribute, a single real `'value'`, declared or inherited, as `ExpressionEvaluator`
 *   of Java requires when it compiles a constant. A type is reported for the attributes it declares itself, and a
 *   concrete type without a `'value'` also if it is the first concrete type below `constant`, so that a subtype is
 *   not reported again for what it inherits.
 */
export const CONSTANT_VALUE: DefinitionChecker = {
    type: CONSTANT,
    check: (definition, accept) => {
        const start = `The constant type '${definition.name}' needs exactly one real attribute 'value', but`;
        for(const attribute of definition.attributes) {
            const problem = constantAttributeProblemOf(attribute);
            if(problem !== undefined) {
                accept('error', `${start} ${problem}.`, { node: attribute, property: 'name' });
            }
        }

        const types = supertypesOf(definition);
        const below = types.slice(0, types.findIndex(type => qualifiedNameOf(type) === CONSTANT));
        const hasValue = below.some(type => type.attributes.some(({ name }) => name === VALUE));
        const isFirstConcrete = !definition.abstract && below.slice(1).every(type => type.abstract);
        if(isFirstConcrete && !hasValue) {
            accept('error', `${start} it has none.`, { node: definition, property: 'name' });
        }
    }
};

/**
 * No type extends `variable`, the declaration of an input before the inputs were the attributes of the type of the
 *   problem data, as `ExpressionEvaluator` of Java requires. Only a direct subtype is reported, so that its subtypes
 *   are not reported again.
 */
export const VARIABLE_SUBTYPE: DefinitionChecker = {
    type: VARIABLE,
    check: (definition, accept) => {
        const supertype = definition.superType?.ref;
        if(supertype === undefined || qualifiedNameOf(supertype) !== VARIABLE) {
            return;
        }

        accept('error',
               `The type '${definition.name}' extends variable, but the inputs are no subtypes of variable any more: `
               + "declare them as attributes of the type of the 'inputs' of the problem data 'symbolic-regression' "
               + "('given' in the OL file), and the variable names its input by its 'input'.",
               { node: definition, property: 'superType' });
    }
};
