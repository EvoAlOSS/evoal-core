import { AstUtils, UriUtils, type AstNode } from 'langium';

import {
    AlgorithmInstance,
    ApplyStatement,
    isAlgorithmInstance,
    isArrayExpression,
    isArrayType,
    isAttribute,
    isCallStatement,
    isConstantDefinition,
    isInstance,
    isProblemInstance,
    isStep,
    MachineLearningModule,
    ProblemInstance,
    SplitTarget,
    SplitWriteStatement,
    TargetGoal,
    TaskDescription,
    type ArrayExpression,
    type AttributeDefinition,
    type Instance,
    type Type
} from '../generated/ast.js';
import { AST_FEATURES } from '../interpreter/generated/ast-switch.js';
import {
    evaluateWrittenPath,
    SELECTS_NOTHING,
    valuesOfElement,
    type KnownTypes
} from '../interpreter/path-evaluator.js';
import { typeFiltersOf, type Path, type Position, type TypeFilter } from '../interpreter/path-parser.js';
import { outermostPlacedValueAround } from '../interpreter/placed-values.js';
import { isNode, type Value } from '../interpreter/values.js';
import { attributesOf, isAnnotation, supertypesOf } from '../scope-provider.js';
import type { Override } from './override-text.js';

/**
 * The grammar rule with which the text of a value is parsed: that of its place. `DocumentationRule` is the
 *   `document := […];` of a `specify` or `configure` block, whose array is parsed with `ArrayRule`.
 */
export type PlaceRule = 'ExpressionRule' | 'InstanceLiteralRule' | 'DocumentationRule';

/**
 * A place of the configuration file that an override changes:
 *
 * - `value`: a value that the file writes, of an attribute, of a feature of a construct or an element of an array or of
 *   a list feature.
 * - `missingAttribute`: an attribute that an instance does not set.
 * - `missingFeature`: a `document` or a `given` that a construct leaves out.
 */
export type Target =
    { readonly kind: 'value'; readonly node: AstNode; readonly rule: PlaceRule; readonly type?: Type }
    | { readonly kind: 'missingAttribute'; readonly instance: Instance; readonly attribute: AttributeDefinition }
    | {
        readonly kind: 'missingFeature';
        readonly holder: ProblemInstance | AlgorithmInstance;
        readonly feature: 'documentation' | 'problemData';
    };

/** The target of an override, or why there is none. */
export type TargetSearch = { readonly kind: 'target'; readonly target: Target } | TargetProblem;

/** Why an override has no target, at an offset in its text. */
export interface TargetProblem {
    readonly kind: 'problem';
    readonly offset: number;
    readonly message: string;
}

/**
 * @returns The key of a feature of a construct in {@link FEATURE_RULES} and {@link LIST_ELEMENT_RULES}, e.g.
 *   `TargetGoal.value`.
 */
function featureKey(type: string, feature: string): string {
    return `${type}.${feature}`;
}

/**
 * The single-valued features of constructs whose value an override can set, with the grammar rule of the value, by
 *   the key of the type of the construct and the name of the feature (see {@link featureKey}).
 */
const FEATURE_RULES: ReadonlyMap<string, PlaceRule> = new Map<string, PlaceRule>([
    [featureKey(ProblemInstance.$type, ProblemInstance.optimisationFunction), 'InstanceLiteralRule'],
    [featureKey(ProblemInstance.$type, ProblemInstance.problemData), 'InstanceLiteralRule'],
    [featureKey(ProblemInstance.$type, ProblemInstance.documentation), 'DocumentationRule'],
    [featureKey(AlgorithmInstance.$type, AlgorithmInstance.documentation), 'DocumentationRule'],
    [featureKey(TargetGoal.$type, TargetGoal.value), 'ExpressionRule'],
    [featureKey(TargetGoal.$type, TargetGoal.distance), 'InstanceLiteralRule'],
    [featureKey(ApplyStatement.$type, ApplyStatement.count), 'ExpressionRule'],
    [featureKey(SplitWriteStatement.$type, SplitWriteStatement.count), 'ExpressionRule'],
    [featureKey(SplitWriteStatement.$type, SplitWriteStatement.scheme), 'InstanceLiteralRule'],
    [featureKey(SplitTarget.$type, SplitTarget.share), 'ExpressionRule'],
    [featureKey(MachineLearningModule.$type, MachineLearningModule.model), 'InstanceLiteralRule']
]);

/** The list features of constructs whose elements an override can set, with the grammar rule of an element. */
const LIST_ELEMENT_RULES: ReadonlyMap<string, PlaceRule> = new Map<string, PlaceRule>([
    [featureKey(TaskDescription.$type, TaskDescription.resampling), 'InstanceLiteralRule']
]);

/**
 * Why an override cannot change an array of steps of a call, e.g. `execute([step { … }])` (`StepArrayRule`), or one of
 *   its steps. The values inside a step stay targets, e.g. an attribute of its component.
 */
const STEP_REASON = 'a step of a pipeline is no value, an override cannot replace it';

/** A place that the path selects, or why the override cannot change it. */
type Candidate = Target | { readonly kind: 'rejected'; readonly node: AstNode; readonly reason: string };

/** A value that a position or a filter counts, with the written element that gives it. */
interface CountedValue {
    readonly value: Value;
    readonly element: AstNode;

    /** The index of the element among the written elements. */
    readonly index: number;
}

/** The written elements of an array or of a list feature, and the values that a path counts for them. */
interface Elements {
    readonly values: readonly CountedValue[];

    /**
     * The index of the first element that does not give exactly one value of its own, e.g. a constant with a list,
     *   `undefined` if every element does. A position behind it counts other values than the written elements.
     */
    readonly firstIrregular: number | undefined;
}

/**
 * Finds the place that the path of the override selects in the configuration file:
 *
 * - The steps before the last one select objects as `evaluatePath` does, but `*` and `//` walk only what the file
 *   writes (see {@link evaluateWrittenPath}).
 * - A last step that is a name is the attribute of an instance or a single-valued feature of a construct whose value
 *   is an expression (see {@link FEATURE_RULES}). The places that the file writes count first, the attributes that the
 *   instances do not set only if the path finds no written place.
 * - A last step that is a type filter gives each instance itself, a last step with a position the element of an array
 *   or of a list feature at that position.
 *
 * A place has to be written in the configuration file itself: a node of a DL default, of a constant or of another file
 *   is no target, and neither is a node in the definition of a constant of the file. For `-=` the path selects the
 *   array, see {@link findElement}.
 *
 * @param root The module of the configuration file.
 * @param knownTypes The DL types that a type filter can name.
 * @returns The only target, or the problem at the column of the last step, of an unknown type or of the path.
 */
export function findTarget(override: Override, root: AstNode, knownTypes: KnownTypes): TargetSearch {
    const unknown = unknownType([...typeFiltersOf(override.path), ...override.filters], knownTypes);
    if(unknown !== undefined) {
        return unknown;
    }

    const steps = flatten(override.path);
    const last = steps[steps.length - 1];
    const prefix = steps.slice(0, -1);
    const pathText = override.text.substring(override.pathOffset, override.pathEnd);
    const lastProblem = problemOfLastStep(last, override, pathText);
    if(lastProblem !== undefined) {
        return lastProblem;
    }

    const prefixPath: Path = prefix.length === 0 ? { kind: 'self' } : { kind: 'sequence', steps: prefix };
    const contexts = evaluateWrittenPath(prefixPath, root);
    if(contexts.kind !== 'value') {
        const reason = contexts.kind === 'invalid' ? contexts.message : contexts.reason;

        return problemAt(override.pathOffset, `The path "${pathText}" cannot be evaluated: ${reason}.`);
    }

    const objects = contexts.value.filter(isNode);
    // a position of an earlier step that found no value empties the selection
    const counts: string[] = contexts.note === undefined ? [] : [contexts.note.substring(SELECTS_NOTHING.length)];
    const candidates = candidatesOf(last, objects, root, counts);
    const missingAttribute = candidates.length === 0 ? noteOfMissingAttribute(last, objects) : undefined;
    if(missingAttribute !== undefined) {
        counts.push(missingAttribute);
    }

    const skipsConstants = walks(override.path) && hasConstants(root);
    if(skipsConstants) {
        counts.push("'//' and '*' do not walk into the constants of the module");
    }

    return chooseTarget(candidates, override, pathText, counts);
}

/**
 * Finds the element of an array that the filters of an override with `-=` select, e.g. `[T][2]`. A filter means what
 *   it means in a path, so a type filter keeps the instances of the type and of its subtypes.
 *
 * @param array The array that the path of the override selects.
 * @param type The type of the attribute with the array, none for a feature.
 * @returns The element, or the problem if the filters select none or several.
 */
export function findElement(override: Override, array: ArrayExpression, type: Type | undefined): TargetSearch {
    const elements = elementsOfArray(array, type);
    const counts: string[] = [];
    const selected = applyPostfixes(elements, override.filters, counts);
    const filtersText = override.filters.length === 0 ? '' : override.text.substring(override.filters[0].offset - 1);
    const offset = override.filters[0]?.offset ?? override.lastStep;
    if(selected.kind === 'irregular') {
        return problemAt(offset, wholeArrayHint(`The filters "${filtersText.trim()}"`));
    }

    const matches = selected.values;
    if(matches.length === 1) {
        return { kind: 'target', target: { kind: 'value', node: matches[0].element, rule: 'ExpressionRule', type } };
    }

    const found = matches.length === 0 ? `select no element${countsOf(counts)}`
                                       : `select ${matches.length} elements: ${placesOf(matches.map(match => match.element))}`;

    return problemAt(offset, `The filters "${filtersText.trim()}" after '-=' ${found}.`);
}

/**
 * @returns The places of the nodes for a message, e.g. `search.ol:50:23 and search.ol:61:23`.
 */
export function placesOf(nodes: readonly AstNode[]): string {
    const places = nodes.map(placeOf);
    if(places.length <= 1) {
        return places.join('');
    }

    return `${places.slice(0, -1).join(', ')} and ${places[places.length - 1]}`;
}

/**
 * @returns The place of the node for a message, e.g. `search.ol:50:23`.
 */
function placeOf(node: AstNode): string {
    const document = AstUtils.findRootNode(node).$document;
    const file = document === undefined ? 'the file' : UriUtils.basename(document.uri);
    const start = node.$cstNode?.range.start;

    return start === undefined ? file : `${file}:${start.line + 1}:${start.character + 1}`;
}

/**
 * Applies the filters and positions to the values of the elements.
 *
 * @param counts Collects for each position that finds no value how many values the step found.
 * @returns The selected values, or `irregular` if a selected value or a value before a position is part of an element
 *   that does not give exactly one value of its own.
 */
function applyPostfixes(elements: Elements,
                        postfixes: readonly (TypeFilter | Position)[],
                        counts: string[]): { kind: 'irregular' } | { kind: 'values'; values: readonly CountedValue[] } {
    const firstIrregular = elements.firstIrregular ?? Number.POSITIVE_INFINITY;
    let selection = elements.values;
    let countsIrregular = false;
    for(const postfix of postfixes) {
        if(postfix.kind === 'typeFilter') {
            selection = selection.filter(counted => isInstance(counted.value) && hasType(counted.value, postfix));
        } else if(postfix.index <= selection.length) {
            const picked = selection[postfix.index - 1];
            countsIrregular ||= picked.index >= firstIrregular;
            selection = [picked];
        } else {
            // the values of an irregular element are not all known, so the count may be wrong
            countsIrregular ||= Number.isFinite(firstIrregular);
            counts.push(`[${postfix.index}] finds no value, the step finds ${selection.length}`);
            selection = [];
        }
    }

    const isIrregular = countsIrregular || selection.some(counted => counted.index >= firstIrregular);

    return isIrregular ? { kind: 'irregular' } : { kind: 'values', values: selection };
}

/**
 * @returns The places that the last step selects from the objects that the steps before it selected.
 */
function candidatesOf(last: Path, objects: readonly AstNode[], root: AstNode, counts: string[]): Candidate[] {
    switch(last.kind) {
        case 'child': {
            const name = last.name;

            return objects.flatMap(object => candidatesOfName(object, name, root));
        }
        case 'typeFilter': {
            const filter = last;
            const instances = objects.filter(isInstance)
                                     .filter(instance => hasType(instance, filter));

            return instances.map(instance => candidateOfNode(instance, root));
        }
        case 'step': {
            const step = last;

            return objects.flatMap(object => candidatesOfStep(object, step, root, counts));
        }
        default:
            return [];
    }
}

/**
 * @returns The place of the attribute or of the feature of the name in the object: its written value, or the
 *   attribute that the instance does not set, or the feature that the construct leaves out.
 */
function candidatesOfName(object: AstNode, name: string, root: AstNode): Candidate[] {
    if(isInstance(object)) {
        const attribute = attributesOf(object.definition?.ref).find(candidate => candidate.name === name);
        if(attribute !== undefined) {
            return [candidateOfAttribute(object, attribute, root)];
        }
    }

    const holder = holderOf(object);
    const feature = AST_FEATURES.get(holder.$type)?.find(candidate => candidate.name === name);
    if(feature === undefined) {
        return [];
    }

    const notWritten = whyNotWritten(holder, root);
    if(notWritten !== undefined) {
        return [rejected(holder, notWritten)];
    }

    if(!feature.isContainment) {
        return [rejected(holder, `'${name}' is a reference of the ${holder.$type}, no value`)];
    }

    const value = (holder as unknown as Record<string, unknown>)[name];
    if(Array.isArray(value)) {
        const reason = value.some(isStepArray) ? STEP_REASON
                                                : `'${name}' is a list of the ${holder.$type}, no value: select one of `
                                                  + 'its instances with a type filter or a position';

        return [rejected(holder, reason)];
    }

    const rule = FEATURE_RULES.get(featureKey(holder.$type, name));
    if(rule === undefined) {
        return [rejected(holder, `'${name}' of the ${holder.$type} is no value that an override can set`)];
    }

    if(value !== undefined) {
        return [written({ kind: 'value', node: value as AstNode, rule }, root)];
    }

    const isMissingFeature = (name === 'documentation' && (isProblemInstance(holder) || isAlgorithmInstance(holder)))
                             || (name === 'problemData' && isProblemInstance(holder));
    if(isMissingFeature) {
        return [written({ kind: 'missingFeature', holder, feature: name }, root)];
    }

    return [rejected(holder, `the ${holder.$type} has no '${name}', whose place is fixed by a keyword`)];
}

/**
 * @returns The written value of the attribute in the instance, or the attribute that the instance does not set.
 */
function candidateOfAttribute(instance: Instance, attribute: AttributeDefinition, root: AstNode): Candidate {
    const assignment = instance.attributes.find(candidate => candidate.definition?.ref?.name === attribute.name);
    if(assignment?.value !== undefined) {
        return written({ kind: 'value', node: assignment.value, rule: 'ExpressionRule', type: attribute.type }, root);
    }

    if(isProblemInstance(instance)) {
        return rejected(instance, `the 'specify' block has no attributes, so '${attribute.name}' cannot be set`);
    }

    return written({ kind: 'missingAttribute', instance, attribute }, root);
}

/**
 * @returns The place of an instance that a type filter selected: an element of an array or of a list feature, or the
 *   value of an attribute or of a feature.
 */
function candidateOfNode(node: AstNode, root: AstNode): Candidate {
    if(isProblemInstance(node) || isAlgorithmInstance(node)) {
        const block = isProblemInstance(node) ? 'specify' : 'configure';

        return rejected(node, `the '${block}' block is no value, an override cannot replace its type`);
    }

    if(isAnnotation(node)) {
        return rejected(node, 'an annotation is no value');
    }

    const notWritten = whyNotWritten(node, root);
    if(notWritten !== undefined) {
        return rejected(node, notWritten);
    }

    const container = node.$container;
    if(isArrayExpression(container) || isAttribute(container)) {
        const attribute = isAttribute(container) ? container.definition?.ref : undefined;

        return written({ kind: 'value', node, rule: 'ExpressionRule', type: attribute?.type }, root);
    }

    const key = featureKey(`${container?.$type}`, `${node.$containerProperty}`);
    const rule = FEATURE_RULES.get(key) ?? LIST_ELEMENT_RULES.get(key);
    if(rule === undefined) {
        return rejected(node, `'${node.$containerProperty}' of the ${container?.$type} is no value that an override `
                              + 'can set');
    }

    return written({ kind: 'value', node, rule }, root);
}

/**
 * @returns The places that a last step with a position selects from the object: the elements of the array of an
 *   attribute or of a list feature, after the filters and positions.
 */
function candidatesOfStep(object: AstNode,
                          step: Extract<Path, { kind: 'step' }>,
                          root: AstNode,
                          counts: string[]): Candidate[] {
    const name = (step.primary as Extract<Path, { kind: 'child' }>).name;
    const elements = elementsOfPlace(object, name);
    if(elements === undefined) {
        return [];
    }

    if(elements.kind === 'rejected') {
        return [elements];
    }

    const selected = applyPostfixes(elements.elements, step.postfixes as (TypeFilter | Position)[], counts);
    if(selected.kind === 'irregular') {
        // an array of steps is no element that gives one value, so a position at or behind it is irregular
        const hasSteps = elements.elements.values.some(counted => isStepArray(counted.element));
        const reason = hasSteps ? STEP_REASON : wholeArrayHint(`The position in '${name}'`);

        return [rejected(object, reason)];
    }

    return selected.values.map(counted => candidateOfNode(counted.element, root));
}

/**
 * Chooses the target among the candidates: the written places first, the attributes and features that are not set
 *   only if there is no written place.
 */
function chooseTarget(candidates: readonly Candidate[],
                      override: Override,
                      pathText: string,
                      counts: readonly string[]): TargetSearch {
    const places = candidates.filter(candidate => candidate.kind === 'value' || candidate.kind === 'rejected');
    const missing = candidates.filter(candidate => candidate.kind === 'missingAttribute'
                                                   || candidate.kind === 'missingFeature');
    const chosen = places.length > 0 ? places : missing;
    if(chosen.length === 0) {
        return problemAt(override.lastStep, `The path "${pathText}" selects no place${countsOf(counts)}.`);
    }

    if(chosen.length > 1) {
        const nodes = chosen.map(nodeOf);

        return problemAt(override.lastStep, `The path "${pathText}" selects ${chosen.length} places: `
                                            + `${placesOf(nodes)}.`);
    }

    const candidate = chosen[0];
    if(candidate.kind === 'rejected') {
        return problemAt(override.lastStep, `The path "${pathText}" selects a place that an override cannot change: `
                                            + `${candidate.reason}.`);
    }

    return { kind: 'target', target: candidate };
}

/**
 * @returns The notes of a path that selects no place, e.g. `: [3] finds no value, the step finds 2` for a position of
 *   any step or `: 'x' is no attribute of 'T'` for the last step, nothing without a note.
 */
function countsOf(counts: readonly string[]): string {
    return counts.length === 0 ? '' : `: ${counts.join(', and ')}`;
}

/**
 * @returns The written elements of the array literal and the values that a path counts for them.
 */
function elementsOfArray(array: ArrayExpression, type: Type | undefined): Elements {
    const elementType = isArrayType(type) ? type.elements : undefined;

    return elementsOfNodes(array.values, elementType);
}

/**
 * @returns The values that a path counts for the written elements, and the first element that does not give exactly
 *   one value of its own: a constant with a list, a nested array, a value that is only known during the run or a node
 *   that an element before it gives already.
 */
function elementsOfNodes(nodes: readonly AstNode[], type: Type | undefined): Elements {
    const values: CountedValue[] = [];
    const seen = new Set<AstNode>();
    let firstIrregular: number | undefined;
    for(const [index, element] of nodes.entries()) {
        const evaluation = valuesOfElement(element, type);
        const elementValues = evaluation.kind === 'value' ? evaluation.value : [];
        const isRepeated = elementValues.some(value => isNode(value) && seen.has(value));
        const isRegular = evaluation.kind === 'value' && elementValues.length === 1 && !isRepeated
                          && !isArrayExpression(element);
        if(!isRegular) {
            firstIrregular ??= index;
        }

        elementValues.filter(isNode)
                     .forEach(value => seen.add(value));
        values.push(...elementValues.map(value => ({ value, element, index })));
    }

    return { values, firstIrregular };
}

/**
 * @returns The written elements of the attribute, of the list feature or of the array of `document` of the name in the
 *   object, `undefined` if the object has none of them, rejected if the attribute is not set or its value is no written
 *   array.
 */
function elementsOfPlace(object: AstNode, name: string)
                         : { kind: 'elements'; elements: Elements } | Extract<Candidate, { kind: 'rejected' }>
                           | undefined {
    if(isInstance(object)) {
        const attribute = attributesOf(object.definition?.ref).find(candidate => candidate.name === name);
        if(attribute !== undefined) {
            return elementsOfAttribute(object, attribute);
        }
    }

    const holder = holderOf(object);
    const isContainment = AST_FEATURES.get(holder.$type)?.some(feature => feature.name === name
                                                                         && feature.isContainment);
    const value = (holder as unknown as Record<string, unknown>)[name];
    if(!isContainment) {
        return undefined;
    }

    if(Array.isArray(value)) {
        return { kind: 'elements', elements: elementsOfNodes(value as AstNode[], undefined) };
    }

    const isDocumentation = FEATURE_RULES.get(featureKey(holder.$type, name)) === 'DocumentationRule';

    return isDocumentation && isArrayExpression(value)
           ? { kind: 'elements', elements: elementsOfArray(value, undefined) }
           : undefined;
}

/**
 * @returns The written elements of the attribute in the instance. A value that is no array literal is one element.
 */
function elementsOfAttribute(instance: Instance, attribute: AttributeDefinition)
                             : { kind: 'elements'; elements: Elements } | Extract<Candidate, { kind: 'rejected' }>
                               | undefined {
    const assignment = instance.attributes.find(candidate => candidate.definition?.ref?.name === attribute.name);
    const value = assignment?.value;
    if(value === undefined) {
        return attribute.initialisation === undefined
               ? undefined
               : rejected(instance, `'${attribute.name}' is not set in the file, its values are those of the DL `
                                    + `default: set '${attribute.name}' with ':=' first`);
    }

    if(isArrayExpression(value)) {
        return { kind: 'elements', elements: elementsOfArray(value, attribute.type) };
    }

    return { kind: 'elements', elements: elementsOfNodes([value], attribute.type) };
}

/**
 * @returns The steps of the path, with the steps of nested sequences in their places. A step with a position stays one
 *   step, since its position counts per object.
 */
function flatten(path: Path): Path[] {
    return path.kind === 'sequence' ? path.steps.flatMap(flatten) : [path];
}

/**
 * @returns Whether the module defines constants.
 */
function hasConstants(root: AstNode): boolean {
    const constants = (root as unknown as Record<string, unknown>)['constants'];

    return Array.isArray(constants) && constants.length > 0;
}

/**
 * @returns The node that has the features of the object: the call of a call statement, the object itself otherwise,
 *   as a path sees it.
 */
function holderOf(object: AstNode): AstNode {
    return isCallStatement(object) && object.call !== undefined ? object.call : object;
}

/**
 * @returns Whether the instance has the type of the filter, or a subtype of it unless the filter is exact.
 */
function hasType(instance: Instance, filter: TypeFilter): boolean {
    const type = instance.definition?.ref;
    if(type === undefined) {
        return false;
    }

    return filter.exactly ? type.name === filter.typeName
                          : supertypesOf(type).some(candidate => candidate.name === filter.typeName);
}

/**
 * @returns The node that a message names for the candidate.
 */
function nodeOf(candidate: Candidate): AstNode {
    switch(candidate.kind) {
        case 'value': return candidate.node;
        case 'rejected': return candidate.node;
        case 'missingAttribute': return candidate.instance;
        case 'missingFeature': return candidate.holder;
    }
}

/**
 * @returns Whether the node is an array of steps of a call, e.g. `execute([step { … }])` (`StepArrayRule`).
 */
function isStepArray(node: unknown): boolean {
    return isArrayExpression(node) && node.values.some(isStep);
}

/**
 * @param objects The objects that the steps before the last one selected.
 * @returns The note that the name of the last step is no attribute of the type of the instance, e.g. `'unknown' is no
 *   attribute of 'test-algorithm'`, if the steps before it selected one instance, which has neither an attribute nor a
 *   feature of the name. `undefined` otherwise, e.g. for `//x`, which selects many objects.
 */
function noteOfMissingAttribute(last: Path, objects: readonly AstNode[]): string | undefined {
    const object = objects.length === 1 ? objects[0] : undefined;
    const name = nameOfStep(last);
    if(!isInstance(object) || name === undefined) {
        return undefined;
    }

    const type = object.definition?.ref;
    const hasAttribute = attributesOf(type).some(attribute => attribute.name === name);
    const hasFeature = AST_FEATURES.get(holderOf(object).$type)?.some(feature => feature.name === name) ?? false;
    if(type?.name === undefined || hasAttribute || hasFeature) {
        return undefined;
    }

    return `'${name}' is no attribute of '${type.name}'`;
}

/**
 * @returns The name of a step that is a name or a name with filters and positions, `undefined` for any other step.
 */
function nameOfStep(step: Path): string | undefined {
    if(step.kind === 'child') {
        return step.name;
    }

    return step.kind === 'step' && step.primary.kind === 'child' ? step.primary.name : undefined;
}

/**
 * @returns The problem of a last step that names no place, `undefined` for a name, a type filter or a step with a
 *   position whose primary is a name and whose postfixes are filters and positions. For `+=` and `-=` the last step has
 *   to be a name, since it selects the array.
 */
function problemOfLastStep(last: Path, override: Override, pathText: string): TargetProblem | undefined {
    const needsName = override.operator !== ':=';
    if(needsName && last.kind !== 'child') {
        const hint = override.operator === '-=' ? ': write the filters on the right side of \'-=\'' : '';

        return problemAt(override.lastStep, `The path "${pathText}" of '${override.operator}' has to end in the name `
                                            + `of an array${hint}.`);
    }

    if(last.kind === 'child' || last.kind === 'typeFilter') {
        return undefined;
    }

    if(last.kind === 'step') {
        const hasNamedPrimary = last.primary.kind === 'child';
        const hasOnlyFilters = last.postfixes.every(postfix => postfix.kind === 'position'
                                                               || postfix.kind === 'typeFilter');
        if(hasNamedPrimary && hasOnlyFilters) {
            return undefined;
        }

        return problemAt(override.lastStep, `The last step of the path "${pathText}" with a position has to be a name `
                                            + 'followed by filters and positions, without a group.');
    }

    return problemAt(override.lastStep, `The path "${pathText}" has to end in a name, a type filter or a position, `
                                        + 'which names the place.');
}

/**
 * @returns The problem at the offset in the text of the override.
 */
function problemAt(offset: number, message: string): TargetProblem {
    return { kind: 'problem', offset, message };
}

/**
 * @returns The candidate that the override cannot change, with the reason.
 */
function rejected(node: AstNode, reason: string): Extract<Candidate, { kind: 'rejected' }> {
    return { kind: 'rejected', node, reason };
}

/**
 * @returns The problem of an unknown type in a filter, at its offset, `undefined` if every type is known. A type of a
 *   module that is not found can be any type, so it is no problem.
 */
function unknownType(filters: readonly (TypeFilter | Position)[], knownTypes: KnownTypes): TargetProblem | undefined {
    const unknown = filters.filter(filter => filter.kind === 'typeFilter')
                           .find(filter => !knownTypes.names.has(filter.typeName));
    if(unknown === undefined || !knownTypes.isComplete) {
        return undefined;
    }

    return problemAt(unknown.offset, `The type '${unknown.typeName}' of a filter is unknown: neither the file nor the `
                                     + 'modules that it imports declare it.');
}

/**
 * @returns Whether the path has `//` or `*`, which do not walk into the constants of the module.
 */
function walks(path: Path): boolean {
    switch(path.kind) {
        case 'allChildren':
        case 'descendants':
            return true;
        case 'repetition':
            return walks(path.path);
        case 'sequence':
            return path.steps.some(walks);
        case 'step':
            return walks(path.primary) || path.postfixes.some(postfix => postfix.kind !== 'position' && walks(postfix));
        case 'union':
            return path.alternatives.some(walks);
        case 'otherwise':
            return path.paths.some(walks);
        default:
            return false;
    }
}

/**
 * @returns The message that a position counts other values than the written elements, with the hint to set the whole
 *   array.
 */
function wholeArrayHint(subject: string): string {
    return `${subject} counts values of an element that does not give exactly one value of its own, e.g. a constant `
           + "with a list, a nested array or a value of the run: set the whole array with ':='";
}

/**
 * Checks that the place is written in the configuration file itself.
 *
 * @param root The module of the configuration file.
 * @returns The target, or the rejected candidate with what the user can set instead.
 */
function written(target: Target, root: AstNode): Candidate {
    const node = target.kind === 'value' ? target.node
                                         : target.kind === 'missingAttribute' ? target.instance : target.holder;
    const reason = whyNotWritten(node, root);

    return reason === undefined ? target : rejected(node, reason);
}

/**
 * @param root The module of the configuration file.
 * @returns Why the node is no place of the configuration file, with what the user can set instead: it is in a DL
 *   default or a constant, in another file or in the definition of a constant of the file. `undefined` for a node that
 *   the file writes.
 */
function whyNotWritten(node: AstNode, root: AstNode): string | undefined {
    const placed = outermostPlacedValueAround(node);
    if(placed !== undefined) {
        const name = placed.definition.name;

        return isConstantDefinition(placed.definition)
               ? `it is in the value of the constant '${name}': set the attributes that use the constant instead`
               : `it is in the DL default of '${name}', which the file does not set: set '${name}' first`;
    }

    const constant = AstUtils.getContainerOfType(node, isConstantDefinition);
    if(constant !== undefined) {
        return `it is in the definition of the constant '${constant.name}': set the attributes that use the constant `
               + 'instead';
    }

    if(node.$cstNode === undefined) {
        return 'it is not written in the file';
    }

    if(node.$cstNode.root !== root.$cstNode?.root) {
        const document = AstUtils.findRootNode(node).$document;
        const file = document === undefined ? 'another file' : `the file ${UriUtils.basename(document.uri)}`;

        return `it is in ${file}, but an override changes only the configuration file`;
    }

    return undefined;
}
