import { AstUtils, type AstNode } from 'langium';

import {
    isArrayType,
    isClassDefinitionReference,
    isConstantDefinition,
    type AttributeDefinition,
    type ConstantDefinition,
    type Expression,
    type Instance,
    type Type,
    type ValueDefinitionReference
} from '../generated/ast.js';

/**
 * A value that is written somewhere else than where it is used, in the place of its use: the value of a constant at a
 *   reference to the constant, or the default of an attribute in an instance that does not set it.
 *
 * The value is a copy of the syntax tree of what is written, and the container of the copy is the one of the reference,
 *   or the instance without the attribute. So each use has objects of its own, as in a run, and `$container` leads from
 *   the value to the place of its use and to the module of the use. The references of the copy are those of the
 *   written value, and so are its CST nodes, so an error at a node of the copy needs another place
 *   (see {@link outermostPlacedValueAround}).
 *
 * A value in a placed value is placed when it is asked for: the reference to a constant in the copy is a reference of
 *   its own, whose value has the copy as its container.
 */
export interface PlacedValue {
    /** What is written: the constant or the attribute with the default. */
    readonly definition: AttributeDefinition | ConstantDefinition;

    /** The copy of the value. */
    readonly expression: Expression;

    /** The use of the value: the reference to the constant, or the instance that does not set the attribute. */
    readonly use: Instance | ValueDefinitionReference;

    /**
     * @param node A node of the written value.
     * @returns Its copy, `undefined` for a node outside of the written value.
     */
    copyOf(node: AstNode): AstNode | undefined;
}

/** A placed value with the value that it is a copy of. A changed file has another one. */
interface Placement {
    readonly source: Expression;
    readonly value: PlacedValue;
}

/*
 * The placed values belong to the syntax trees and go with them. They are kept, so that two paths that reach a value
 * reach the same node.
 */

/** The placed values of the constants, by the reference. */
const CONSTANTS = new WeakMap<ValueDefinitionReference, Placement>();

/** The placed defaults, by the instance and the attribute. */
const DEFAULTS = new WeakMap<Instance, Map<AttributeDefinition, Placement>>();

/** The placed values by the copies. */
const PLACED_VALUES = new WeakMap<AstNode, PlacedValue>();

/**
 * @returns The value of the constant in the place of the reference, `undefined` if the constant has no value or if its
 *   value contains the reference, directly or through other constants. The type of the constant has to hold instances:
 *   any other value is the same in every place.
 */
export function constantInPlace(reference: ValueDefinitionReference): PlacedValue | undefined {
    const constant = reference.definition?.ref;
    const source = isConstantDefinition(constant) ? constant.value : undefined;
    if(!isConstantDefinition(constant) || source === undefined) {
        return undefined;
    }

    const known = CONSTANTS.get(reference);
    if(known?.source === source) {
        return known.value;
    }

    if(isPartOf(reference, constant)) {
        return undefined;
    }

    const value = place(source, constant, reference, {
        $container: reference.$container,
        $containerProperty: reference.$containerProperty,
        $containerIndex: reference.$containerIndex
    });
    CONSTANTS.set(reference, { source, value });

    return value;
}

/**
 * @returns The default of the attribute in the place of the instance, `undefined` if the attribute has no default or if
 *   the default contains the instance. The type of the attribute has to hold instances, as for
 *   {@link constantInPlace}.
 */
export function defaultInPlace(attribute: AttributeDefinition, instance: Instance): PlacedValue | undefined {
    const source = attribute.initialisation;
    const defaults = DEFAULTS.get(instance) ?? new Map<AttributeDefinition, Placement>();
    const known = defaults.get(attribute);
    if(source === undefined || known?.source === source) {
        return known?.value;
    }

    if(isPartOf(instance, attribute)) {
        return undefined;
    }

    const value = place(source, attribute, instance, { $container: instance });
    defaults.set(attribute, { source, value });
    DEFAULTS.set(instance, defaults);

    return value;
}

/**
 * @param child A node that a file contains, or one of a placed value.
 * @returns The constant or the attribute with the default whose value ends at the node, `undefined` if the node has
 *   another container. What is around the value is only known where the value is used.
 */
export function definitionWithValue(child: AstNode): AttributeDefinition | ConstantDefinition | undefined {
    const isValue = child.$containerProperty === 'value' || child.$containerProperty === 'initialisation';
    const container = child.$container as AttributeDefinition | ConstantDefinition | undefined;
    const isDefinition = container?.$type === 'ConstantDefinition' || container?.$type === 'AttributeDefinition';

    return isValue && isDefinition ? container : undefined;
}

/**
 * @returns Whether a value of the type is an instance or contains some, so that its place matters.
 */
export function holdsInstances(type: Type | undefined): boolean {
    return isArrayType(type) ? holdsInstances(type.elements) : isClassDefinitionReference(type);
}

/**
 * @returns The outermost placed value that the node is part of, whose use is in the file that is checked. It is
 *   `undefined` for a node that the file itself contains.
 */
export function outermostPlacedValueAround(node: AstNode): PlacedValue | undefined {
    let outermost: PlacedValue | undefined;
    for(let current: AstNode | undefined = node; current !== undefined; current = around(current)) {
        outermost = PLACED_VALUES.get(current) ?? outermost;
    }

    return outermost;
}

/**
 * @returns The use of the placed value that the node is, the container of any other node. A constant that only names
 *   another one has a placed value that is a reference itself. The container of the other constant's value is not this
 *   reference, but the one of the reference, so only the use leads to it.
 */
function around(node: AstNode): AstNode | undefined {
    return PLACED_VALUES.get(node)?.use ?? node.$container;
}

/**
 * @returns Whether the node is part of the definition or of a placed value of it.
 */
function isPartOf(node: AstNode, definition: AttributeDefinition | ConstantDefinition): boolean {
    for(let current: AstNode | undefined = node; current !== undefined; current = around(current)) {
        if(current === definition || PLACED_VALUES.get(current)?.definition === definition) {
            return true;
        }
    }

    return false;
}

/**
 * @param container The properties of Langium that link the copy to its container.
 * @returns The copy of the value in the place.
 */
function place(source: Expression,
               definition: AttributeDefinition | ConstantDefinition,
               use: Instance | ValueDefinitionReference,
               container: Pick<AstNode, '$container' | '$containerIndex' | '$containerProperty'>): PlacedValue {
    const copies = new Map<AstNode, AstNode>();
    const expression = AstUtils.copyAstNode(source, (_node, _property, _refNode, _refText, reference) => reference,
                                            copies);
    for(const node of AstUtils.streamAst(source)) {
        Object.assign(copies.get(node)!, { $cstNode: node.$cstNode });
    }

    Object.assign(expression, container);
    const value: PlacedValue = { definition, expression, use, copyOf: node => copies.get(node) };
    PLACED_VALUES.set(expression, value);

    return value;
}
