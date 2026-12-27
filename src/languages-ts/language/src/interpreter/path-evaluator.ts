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
import { andThen, computed, incomplete, notComputable, type Evaluation } from './evaluation.js';
import { definitionWithValue, outermostPlacedValueAround } from './placed-values.js';
import {
    invalidPath,
    parsePath,
    typeFiltersOf,
    type Path,
    type Position,
    type PositionStep,
    type TypeFilter
} from './path-parser.js';
import { isList, isNode, type Value } from './values.js';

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
 * The start of the note of a selection that a position emptied, followed by the count, e.g. `that selects nothing: [3]
 *   finds no value, the step finds 2` (see `Computed.note`).
 */
export const SELECTS_NOTHING = 'that selects nothing: ';

/**
 * Evaluates the path from the node. The file is seen as one tree of objects:
 *
 * - An instance has its DL attributes as children. An attribute that the instance does not set has its DL
 *   default, and an optional one without a default has no value.
 * - Any other node (a language construct, e.g. a module, a problem or a generator step) has the features
 *   of the metamodel as children, e.g. `problem` of the `configure` block. The `configure` block is both:
 *   a DL attribute wins over a feature of the same name. The call in a call statement is no object of its
 *   own: its features, e.g. `parameters`, are children of the statement.
 * - A value of an array is each of its elements, a reference to data is the data, a number, a text, a boolean or an
 *   enum literal is its value.
 * - `..` is the nearest containing instance or construct, `/` the module of the file. A value has no
 *   parent.
 * - A value that is written elsewhere, i.e. in a constant or in the default of an attribute, is part of the tree in
 *   each place that uses it: every use has objects of its own, `..` leads from them to the place of the use and `/` to
 *   its module. The place of a constant or of a default itself is not known, so a path that leaves it is incomplete.
 * - `*` and `//` follow only what a node contains, not references such as `problem`.
 * - The children of a node come in the order of the file: the attributes that an instance sets and the values of the
 *   features of a construct by their places in the file, then the attributes that the instance does not set in the
 *   order of its type. A node that the file does not write, e.g. a section that the document factory adds to an MLL
 *   module, counts as not set. `//` walks the tree in this order, before the children of a node come those of its
 *   first child. A union keeps the order of its alternatives.
 * - A position `[n]` counts what the step selected from one object, after the filters and groups before it: the
 *   values as above, so an array of arrays counts its innermost values, a constant with a list its elements, and a node
 *   that several elements reach once. A value that is only known during the run is left out, so a position over a
 *   selection that lost such a value is incomplete.
 *
 * The result keeps the order of the selection. A node is selected at most once, a value as often as it is
 *   reached. If the whole path selects nothing since a position found fewer values than its number, the result has a
 *   note, e.g. `that selects nothing: [3] finds no value, the step finds 2`. A position in the first paths of an
 *   `otherwise` gives no note, since they may select nothing.
 *
 * @param text The text of the path, e.g. `../mover[attractive-repulsive-mover]`.
 * @param start The node the path starts at.
 * @param knownTypes The types that a type filter can name.
 * @returns The selected nodes and values. The path is invalid with a syntax error or an unknown type. A path
 *   that meets an unresolved name or a missing value selects nothing reliable, so it is incomplete as a whole.
 */
export function evaluatePath(text: string, start: AstNode, knownTypes: KnownTypes): Evaluation<readonly Value[]> {
    return evaluateWith(new PathEvaluator(false, false), text, start, knownTypes);
}

/**
 * Evaluates the path as {@link evaluatePath}, for a check that needs every value, e.g. every entry of a list. A path
 *   that meets a value that is only known during the run is not computable, while {@link evaluatePath} leaves the value
 *   out.
 */
export function evaluateCompletePath(text: string,
                                     start: AstNode,
                                     knownTypes: KnownTypes): Evaluation<readonly Value[]> {
    return evaluateWith(new PathEvaluator(true, false), text, start, knownTypes);
}

/**
 * Evaluates the parsed path as {@link evaluatePath}, for the target of an override: `*` and `//` walk only what the
 *   file of the node writes, not into the DL defaults of the attributes that an instance does not set, not into the
 *   values of constants and not into the constants of a module. A name step still gives the default or the value of a
 *   constant, whose nodes are no targets. The type filters of the path have to be known.
 */
export function evaluateWrittenPath(path: Path, start: AstNode): Evaluation<readonly Value[]> {
    return new PathEvaluator(false, true).evaluate(path, start);
}

/**
 * @param type The type of the attribute whose array has the element, none for a feature.
 * @returns The values that a path gives for an element of an array or of a list feature, e.g. each element of the list
 *   of a constant. It is not computable if a value is only known during the run.
 */
export function valuesOfElement(element: unknown, type?: Type): Evaluation<readonly Value[]> {
    return new PathEvaluator(false, false).valuesOf(element, type);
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

        const selection = evaluator.evaluate(path, start);
        if(selection.kind !== 'value' || selection.note === undefined) {
            return selection;
        }

        return computed(selection.value, `path "${text}" ${selection.note}`);
    });
}

/** Evaluates one path. */
class PathEvaluator {
    /** Computes constant values, e.g. a number or an enum literal. */
    private readonly constants = new ConstantEvaluator();

    /** What the path met first that is missing in the file. */
    private missing: string | undefined;

    /** What the path met first that it leaves out, since it is only known during the run or is wrong. */
    private leftOut: string | undefined;

    /** Why a position emptied a selection first, e.g. `[3] finds no value, the step finds 2`. */
    private emptied: string | undefined;

    /**
     * @param needsAllValues Whether a value that is only known during the run is missing, see
     *   {@link evaluateCompletePath}.
     * @param walksWrittenOnly Whether `*` and `//` walk only what the file writes, see {@link evaluateWrittenPath}.
     */
    constructor(private readonly needsAllValues: boolean, private readonly walksWrittenOnly: boolean) {
    }

    /**
     * @returns The children of the node in the order of the file, see {@link evaluatePath}.
     */
    private allChildren(node: Value): Value[] {
        if(!isNode(node)) {
            return [];
        }

        const holder = featureHolderOf(node);
        const isAttributeList = (feature: AstFeature) => isInstance(holder) && feature.name === 'attributes';
        const isSkipped = (feature: AstFeature) => this.walksWrittenOnly && feature.name === 'constants';
        const containments = featuresOf(holder).filter(feature => feature.isContainment)
                                               .filter(feature => !isAttributeList(feature) && !isSkipped(feature));
        const attributes = isInstance(node) ? this.attributesIn(node).map(attribute => this.childOf(node, attribute))
                                            : [];
        const contained = containments.flatMap(feature => this.childrenOfFeature(holder, feature));
        const children = [...attributes, ...contained];
        const written = children.filter(child => child.offset !== undefined)
                                .toSorted((first, second) => first.offset! - second.offset!);
        const unset = this.walksWrittenOnly ? [] : children.filter(child => child.offset === undefined);
        const values = [...written, ...unset].flatMap(child => child.values());

        return this.walksWrittenOnly ? values.filter(value => isWrittenBeside(value, node)) : values;
    }

    private apply(path: Path, selection: readonly Value[]): readonly Value[] {
        switch(path.kind) {
            case 'self': return selection;
            case 'root': return distinct(selection.filter(isNode).flatMap(node => this.rootOf(node)));
            case 'parent': return distinct(selection.filter(isNode).flatMap(node => this.parentOf(node)));
            case 'child': return distinct(selection.flatMap(node => this.childrenNamed(node, path.name)));
            case 'allChildren': return distinct(selection.flatMap(node => this.allChildren(node)));
            case 'descendants': return this.descendantsOf(selection);
            case 'typeFilter': return selection.filter(node => isInstance(node) && this.hasType(node, path));
            case 'repetition': return this.repeat(path.path, path.atLeastOnce, selection);
            case 'sequence': return path.steps.reduce((current, step) => this.apply(step, current), selection);
            case 'union': return distinct(path.alternatives.flatMap(alternative => this.apply(alternative, selection)));
            case 'otherwise': return distinct(selection.flatMap(node => this.otherwise(path.paths, node)));
            case 'step': return distinct(selection.flatMap(node => this.applyStep(path, node)));
        }
    }

    /**
     * Applies the primary of the step and its postfixes to one object, so that a position counts what the step
     *   selected from this object.
     */
    private applyStep(step: PositionStep, node: Value): Value[] {
        const leftOutBefore = this.leftOut;
        this.leftOut = undefined;
        let selection = this.apply(step.primary, [node]);
        for(const postfix of step.postfixes) {
            selection = postfix.kind === 'position' ? this.pick(postfix, selection) : this.apply(postfix, selection);
        }

        this.leftOut = leftOutBefore ?? this.leftOut;

        return [...selection];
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

    /**
     * @returns The values of the attribute in the instance, with the place of the attribute in the file if the instance
     *   sets it.
     */
    private childOf(instance: Instance, attribute: AttributeDefinition): Child {
        const assignment = instance.attributes.find(candidate => candidate.definition?.ref?.name === attribute.name);

        return { offset: assignment?.$cstNode?.offset, values: () => this.valueOf(instance, attribute) };
    }

    /**
     * @returns The values of each element of the feature, with the place of the element in the file.
     */
    private childrenOfFeature(node: AstNode, feature: AstFeature): Child[] {
        const value = (node as unknown as Record<string, unknown>)[feature.name] ?? feature.defaultValue;
        if(value === undefined) {
            return [{ offset: undefined, values: () => this.valuesOfFeature(node, feature) }];
        }

        const elements: unknown[] = Array.isArray(value) ? value : [value];

        return elements.map(element => ({
            offset: isAstNode(element) ? element.$cstNode?.offset : undefined,
            values: () => this.toNodes(element)
        }));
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
     * @returns The value of the expression, each element for the list of a constant, none if it is only known during
     *   the run or wrong.
     */
    private constantOf(expression: Expression, type?: Type): Value[] {
        const evaluation = this.constants.evaluateAs(expression, type);
        if(evaluation.kind === 'value') {
            return elementsOf(evaluation.value);
        }

        if(evaluation.kind === 'invalid') {
            if(this.needsAllValues) {
                this.miss(evaluation.message);
            } else {
                this.leftOut ??= evaluation.message;
            }
        } else if(evaluation.isIncomplete || this.needsAllValues) {
            this.miss(evaluation.reason);
        } else {
            this.leftOut ??= evaluation.reason;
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
        if(this.missing !== undefined) {
            return incomplete(this.missing);
        }

        const note = selection.length === 0 && this.emptied !== undefined ? `${SELECTS_NOTHING}${this.emptied}`
                                                                          : undefined;

        return computed(selection, note);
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
     * @returns Whether the node is the value of a constant or the default of an attribute, which has no place of its
     *   own. What is around it is recorded as missing.
     */
    private leavesDefinition(node: AstNode): boolean {
        const definition = definitionWithValue(node);
        if(definition !== undefined) {
            this.miss(`the path leaves the value of '${definition.name}', whose place is only known where it is used`);
        }

        return definition !== undefined;
    }

    /**
     * Records that the file lacks something that the path meets.
     */
    private miss(reason: string): void {
        this.missing ??= reason;
    }

    /**
     * Evaluates the paths of an `otherwise` for one object: a path is evaluated only if the paths before it select
     *   nothing. If a path selects nothing but left out a value, the next path would win only by chance, so the path
     *   is incomplete.
     */
    private otherwise(paths: readonly Path[], node: Value): readonly Value[] {
        const last = paths.length - 1;
        for(let i = 0; i < last; ++i) {
            const leftOutBefore = this.leftOut;
            const emptiedBefore = this.emptied;
            this.leftOut = undefined;
            const selection = this.apply(paths[i], [node]);
            const leftOutHere = this.leftOut;
            this.leftOut = leftOutBefore ?? leftOutHere;
            // the first paths may select nothing
            this.emptied = emptiedBefore;
            if(selection.length > 0) {
                return selection;
            }

            if(leftOutHere !== undefined) {
                this.miss(leftOutHere);
            }
        }

        return this.apply(paths[last], [node]);
    }

    /**
     * @returns The nearest container that is an instance or a language construct, not an attribute or an
     *   expression around a value, none for the module.
     */
    private parentOf(node: AstNode): AstNode[] {
        for(let child = node; child.$container !== undefined; child = child.$container) {
            if(this.leavesDefinition(child)) {
                return [];
            }

            const container = child.$container;
            const isValueExpression = isExpression(container) && !isInstance(container);
            const isPartOfValue = isAttribute(container) || isPartialComparisonExpression(container);
            if(!isValueExpression && !isPartOfValue) {
                return [container];
            }
        }

        return [];
    }

    /**
     * @returns The value at the position in the selection, none if the selection has fewer values. If a value that is
     *   only known during the run is left out of the selection, the count can be off, so the path is incomplete.
     */
    private pick(position: Position, selection: readonly Value[]): Value[] {
        if(this.leftOut !== undefined) {
            this.miss(`[${position.index}] counts values of which one is only known during the run: ${this.leftOut}`);
        }

        if(position.index <= selection.length) {
            return [selection[position.index - 1]];
        }

        if(selection.length > 0) {
            this.emptied ??= `[${position.index}] finds no value, the step finds ${selection.length}`;
        }

        return [];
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
     * @returns The outermost container of the node, its module.
     */
    private rootOf(node: AstNode): AstNode[] {
        let root = node;
        while(root.$container !== undefined) {
            if(this.leavesDefinition(root)) {
                return [];
            }

            root = root.$container;
        }

        return [root];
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

    /**
     * @returns The values of the element, not computable if one of them is only known during the run or the element is
     *   incomplete.
     */
    valuesOf(element: unknown, type?: Type): Evaluation<readonly Value[]> {
        const values = this.toNodes(element, type);
        if(this.missing !== undefined) {
            return incomplete(this.missing);
        }

        return this.leftOut === undefined ? computed(values) : notComputable(this.leftOut);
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

/** A child of a node, with its place in the file, see {@link PathEvaluator.allChildren}. */
interface Child {
    /** Where the attribute or the element is written, `undefined` if the file does not write it. */
    readonly offset: number | undefined;

    /** Computes the values of the child. */
    values(): Value[];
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
 * @returns The elements of a list, also those of the lists in it, or the value itself if it is no list.
 */
function elementsOf(value: Value): Value[] {
    return isList(value) ? value.flatMap(elementsOf) : [value];
}

/**
 * @returns The node whose features are the children of the node: the call of a call statement, otherwise
 *   the node itself.
 */
function featureHolderOf(node: AstNode): AstNode {
    return isCallStatement(node) && node.call !== undefined ? node.call : node;
}

/**
 * @returns Whether the value is a node that the file of the parent writes, not a value of a constant or of a default,
 *   not a node of another file and not a node without a place in the file.
 */
function isWrittenBeside(value: Value, parent: AstNode): boolean {
    if(!isNode(value) || outermostPlacedValueAround(value) !== undefined) {
        return false;
    }

    const root = value.$cstNode?.root;

    return root !== undefined && root === parent.$cstNode?.root;
}

/**
 * @returns The features of the node's class.
 */
function featuresOf(node: AstNode): readonly AstFeature[] {
    return AST_FEATURES.get(node.$type) ?? [];
}
