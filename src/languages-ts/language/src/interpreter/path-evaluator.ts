import { isAstNode, isReference, type AstNode } from 'langium';

import { AST_FEATURES, type AstFeature } from './generated/ast-switch.js';
import {
    isArrayExpression,
    isArrayType,
    isAttribute,
    isCallStatement,
    isExpression,
    isInstance,
    isPartialComparisonExpression,
    isTypeDefinitionReference,
    type AttributeDefinition,
    type ClassDefinition,
    type Expression,
    type Instance,
    type Type
} from '../generated/ast.js';
import { attributesOf, supertypesOf } from '../scope-provider.js';
import { attributeExpressionOf } from './attribute-values.js';
import { ConstantEvaluator } from './constant-evaluator.js';
import { andThen, computed, incomplete, type Evaluation } from './evaluation.js';
import { invalidPath, parsePath, typeFiltersOf, type Path, type TypeFilter } from './path-parser.js';
import { isNode, type Value } from './values.js';

/**
 * The names of the DL types that a type filter can name.
 */
export interface KnownTypes {
    readonly names: ReadonlySet<string>;

    /** Whether every imported module is found. Otherwise an unknown name can be one of a missing module. */
    readonly isComplete: boolean;
}

/**
 * The most rounds of a `(p)*` or `(p)+`. The configuration tree is finite, so a repetition ends long
 *   before.
 */
const MAXIMUM_REPETITIONS = 10_000;

/**
 * Evaluates the path from the node, as Java's `PathEvaluator`. The file is seen as one tree of objects:
 *
 * - An instance has its DL attributes as children. An attribute that the instance does not set has its DL
 *   default, and an optional one without a default has no value.
 * - Any other node (a language construct, e.g. a module, a problem or a generator step) has the features
 *   of the metamodel as children, e.g. `problem` of the `configure` block. The `configure` block is both:
 *   a DL attribute wins over a feature of the same name. The call in a call statement is no object of its
 *   own: its features, e.g. `parameters`, are children of the statement.
 * - A value of an array is each of its elements, a reference to data is the data, a constant is its value.
 * - `..` is the nearest containing instance or construct, `/` the module of the file. A value has no
 *   parent.
 * - `*` and `//` follow only what a node contains, not references such as `problem`.
 *
 * The result keeps the order of the selection. A node is selected at most once, a value as often as it is
 *   reached.
 *
 * @param text The text of the path, e.g. `../mover[arpso-mover]`.
 * @param start The node the path starts at.
 * @param knownTypes The types that a type filter can name.
 * @returns The selected nodes and values. The path is invalid with a syntax error or an unknown type. A path
 *   that meets an unresolved name or a missing value selects nothing reliable, so it is incomplete as a whole.
 */
export function evaluatePath(text: string, start: AstNode, knownTypes: KnownTypes): Evaluation<readonly Value[]> {
    return evaluateWith(new PathEvaluator(false), text, start, knownTypes);
}

/**
 * Evaluates the path as {@link evaluatePath}, for a check that needs every value, e.g. every entry of a list. A path
 *   that meets a value that is only known during the run is not computable, while {@link evaluatePath} leaves the value
 *   out.
 */
export function evaluateCompletePath(text: string,
                                     start: AstNode,
                                     knownTypes: KnownTypes): Evaluation<readonly Value[]> {
    return evaluateWith(new PathEvaluator(true), text, start, knownTypes);
}

/**
 * Evaluates the path from the node with the evaluator.
 */
function evaluateWith(evaluator: PathEvaluator,
                      text: string,
                      start: AstNode,
                      knownTypes: KnownTypes): Evaluation<readonly Value[]> {
    return andThen(parsePath(text), path => {
        const unknown = typeFiltersOf(path).find(filter => !knownTypes.names.has(filter.typeName));
        if(unknown !== undefined) {
            return knownTypes.isComplete
                   ? invalidPath(text, unknown.offset, `unknown type '${unknown.typeName}'`)
                   : incomplete(`the type '${unknown.typeName}' can be in a module that is not found`);
        }

        return evaluator.evaluate(path, start);
    });
}

/** Evaluates one path. */
class PathEvaluator {
    /** Computes constant values, e.g. a number or an enum literal. */
    private readonly constants = new ConstantEvaluator();

    /** What the path met first that is missing in the file. */
    private missing: string | undefined;

    /**
     * @param needsAllValues Whether a value that is only known during the run is missing, see
     *   {@link evaluateCompletePath}.
     */
    constructor(private readonly needsAllValues: boolean) {
    }

    private allChildren(node: Value): Value[] {
        if(!isNode(node)) {
            return [];
        }

        const attributes = isInstance(node) ? this.attributesIn(node) : [];
        const attributeValues = attributes.flatMap(attribute => this.valueOf(node as Instance, attribute));
        const holder = featureHolderOf(node);
        const isAttributeList = (feature: AstFeature) => isInstance(holder) && feature.name === 'attributes';
        const containments = featuresOf(holder).filter(feature => feature.isContainment)
                                               .filter(feature => !isAttributeList(feature));
        const contained = containments.flatMap(feature => this.valuesOfFeature(holder, feature));

        return [...attributeValues, ...contained];
    }

    private apply(path: Path, selection: readonly Value[]): readonly Value[] {
        switch(path.kind) {
            case 'self': return selection;
            case 'root': return distinct(selection.filter(isNode).map(rootOf));
            case 'parent': return distinct(selection.filter(isNode).flatMap(parentOf));
            case 'child': return distinct(selection.flatMap(node => this.childrenNamed(node, path.name)));
            case 'allChildren': return distinct(selection.flatMap(node => this.allChildren(node)));
            case 'descendants': return this.descendantsOf(selection);
            case 'typeFilter': return selection.filter(node => isInstance(node) && this.hasType(node, path));
            case 'repetition': return this.repeat(path.path, path.atLeastOnce, selection);
            case 'sequence': return path.steps.reduce((current, step) => this.apply(step, current), selection);
            case 'union': return distinct(path.alternatives.flatMap(alternative => this.apply(alternative, selection)));
        }
    }

    /**
     * @returns The attributes of the instance's type, inherited ones included.
     */
    private attributesIn(instance: Instance): AttributeDefinition[] {
        const type = instance.definition?.ref;
        if(type === undefined) {
            this.miss(`the type ${instance.definition?.$refText} links to nothing`);
        }

        this.requireResolvedSupertypes(type);

        return attributesOf(type);
    }

    private childrenNamed(node: Value, name: string): Value[] {
        if(!isNode(node)) {
            return [];
        }

        if(isInstance(node)) {
            const attribute = this.attributesIn(node).find(candidate => candidate.name === name);
            if(attribute !== undefined) {
                return this.valueOf(node, attribute);
            }
        }

        const holder = featureHolderOf(node);
        const feature = featuresOf(holder).find(candidate => candidate.name === name);

        return feature === undefined ? [] : this.valuesOfFeature(holder, feature);
    }

    /**
     * @param type The type of the attribute with the expression, none for a feature.
     * @returns The value of the expression, none if it is only known during the run or wrong.
     */
    private constantOf(expression: Expression, type?: Type): Value[] {
        const evaluation = this.constants.evaluateAs(expression, type);
        if(evaluation.kind === 'value') {
            return [evaluation.value];
        }

        if(evaluation.kind === 'invalid') {
            if(this.needsAllValues) {
                this.miss(evaluation.message);
            }
        } else if(evaluation.isIncomplete || this.needsAllValues) {
            this.miss(evaluation.reason);
        }

        return [];
    }

    private descendantsOf(selection: readonly Value[]): Value[] {
        const result: Value[] = [];
        const visited = new Set<AstNode>();
        // the next node is the last one
        const pending = selection.toReversed();
        for(let node = pending.pop(); node !== undefined; node = pending.pop()) {
            if(isNode(node)) {
                if(visited.has(node)) {
                    continue;
                }

                visited.add(node);
            }

            result.push(node);
            const children = this.allChildren(node);
            pending.push(...children.toReversed());
        }

        return result;
    }

    evaluate(path: Path, start: AstNode): Evaluation<readonly Value[]> {
        const selection = this.apply(path, [start]);

        return this.missing === undefined ? computed(selection) : incomplete(this.missing);
    }

    private hasType(instance: Instance, filter: TypeFilter): boolean {
        const type = instance.definition?.ref;
        if(type === undefined) {
            this.miss(`the type ${instance.definition?.$refText} links to nothing`);

            return false;
        }

        if(filter.exactly) {
            return type.name === filter.typeName;
        }

        const isOfType = supertypesOf(type).some(candidate => candidate.name === filter.typeName);
        if(!isOfType) {
            this.requireResolvedSupertypes(type);
        }

        return isOfType;
    }

    /**
     * Records that the file lacks something that the path meets.
     */
    private miss(reason: string): void {
        this.missing ??= reason;
    }

    /**
     * Applies the path any number of times, until it reaches no new node. Values end a repetition.
     */
    private repeat(path: Path, atLeastOnce: boolean, selection: readonly Value[]): Value[] {
        const result: Value[] = atLeastOnce ? [] : [...selection];
        const reached = new Set<Value>(result);
        let frontier = selection;
        for(let round = 0; round < MAXIMUM_REPETITIONS && frontier.length > 0; ++round) {
            frontier = this.apply(path, frontier).filter(isNode)
                                                 .filter(node => !reached.has(node));
            frontier.forEach(node => reached.add(node));
            result.push(...frontier);
        }

        return result;
    }

    /**
     * Records a supertype that links to nothing, since the type then lacks attributes.
     */
    private requireResolvedSupertypes(type: ClassDefinition | undefined): void {
        const unresolved = supertypesOf(type).find(candidate => candidate.superType !== undefined
                                                                && candidate.superType.ref === undefined);
        if(unresolved !== undefined) {
            this.miss(`the type ${unresolved.superType?.$refText} links to nothing`);
        }
    }

    /**
     * @param type The type of the attribute with the element, none for a feature.
     * @returns The nodes and values of an element of a feature or of an attribute.
     */
    private toNodes(element: unknown, type?: Type): Value[] {
        if(element === undefined) {
            this.miss('a name is missing');

            return [];
        }

        if(isReference(element)) {
            if(element.ref === undefined) {
                this.miss(`the name ${element.$refText} links to nothing`);

                return [];
            }

            return [element.ref];
        }

        if(!isAstNode(element)) {
            return [element as string | boolean];
        }

        if(isInstance(element)) {
            return [element];
        }

        if(isTypeDefinitionReference(element)) {
            return this.toNodes(element.definition);
        }

        if(isArrayExpression(element)) {
            const elementType = isArrayType(type) ? type.elements : undefined;

            return element.values.flatMap(value => this.toNodes(value, elementType));
        }

        return isExpression(element) ? this.constantOf(element, type) : [element];
    }

    /**
     * @returns The values of the attribute in the instance, those of its DL default if the instance does
     *   not set it.
     */
    private valueOf(instance: Instance, attribute: AttributeDefinition): Value[] {
        const found = attributeExpressionOf(instance, attribute.name);
        if(found.kind === 'notComputable') {
            this.miss(found.reason);

            return [];
        }

        if(found.value !== undefined) {
            return this.toNodes(found.value, attribute.type);
        }

        if(!attribute.optional) {
            this.miss(`the attribute '${attribute.name}' has no value`);
        }

        return [];
    }

    private valuesOfFeature(node: AstNode, feature: AstFeature): Value[] {
        const value = (node as unknown as Record<string, unknown>)[feature.name] ?? feature.defaultValue;
        if(value === undefined) {
            if(feature.isRequired) {
                this.miss(`the ${node.$type} has no ${feature.name}`);
            }

            return [];
        }

        const elements = Array.isArray(value) ? value : [value];

        return elements.flatMap(element => this.toNodes(element));
    }
}

/**
 * @returns The selection with every node once. Values, e.g. numbers, are kept as often as they are
 *   selected.
 */
function distinct(selection: readonly Value[]): Value[] {
    const seen = new Set<AstNode>();

    return selection.filter(node => {
        const isRepeated = isNode(node) && seen.has(node);
        if(isNode(node)) {
            seen.add(node);
        }

        return !isRepeated;
    });
}

/**
 * @returns The node whose features are the children of the node: the call of a call statement, otherwise
 *   the node itself.
 */
function featureHolderOf(node: AstNode): AstNode {
    return isCallStatement(node) && node.call !== undefined ? node.call : node;
}

/**
 * @returns The features of the node's class.
 */
function featuresOf(node: AstNode): readonly AstFeature[] {
    return AST_FEATURES.get(node.$type) ?? [];
}

/**
 * @returns The nearest container that is an instance or a language construct, not an attribute or an
 *   expression around a value, none for the module.
 */
function parentOf(node: AstNode): AstNode[] {
    for(let container = node.$container; container !== undefined; container = container.$container) {
        const isValueExpression = isExpression(container) && !isInstance(container);
        const isPartOfValue = isAttribute(container) || isPartialComparisonExpression(container);
        if(!isValueExpression && !isPartOfValue) {
            return [container];
        }
    }

    return [];
}

/**
 * @returns The outermost container of the node, its module.
 */
function rootOf(node: AstNode): AstNode {
    let root = node;
    while(root.$container !== undefined) {
        root = root.$container;
    }

    return root;
}
