import { AstUtils, type DiagnosticInfo, type LangiumCoreServices, type ValidationAcceptor } from 'langium';

import { isDataReferenceAnnotation, ONE_OF, WITHIN_BOUNDARIES_OF } from '../data-references.js';
import {
    isArrayType,
    isAttributeDefinition,
    isAttributeReference,
    isBaseDataDescription,
    isClassDefinition,
    isClassDefinitionReference,
    isDataDescription,
    isDataType,
    isDefinitionModule,
    isIntType,
    isRealType,
    isStructuredDataDescription,
    isValueDefinitionReference,
    type AlgorithmInstance,
    type AttributeDefinition,
    type ClassDefinition,
    type DataDescription,
    type EvoalAstType,
    type Expression,
    type Instance,
    type ProblemInstance
} from '../generated/ast.js';
import type { ImportedModules } from '../imports.js';
import { attributeExpressionOf } from '../interpreter/attribute-values.js';
import { ConstantEvaluator } from '../interpreter/constant-evaluator.js';
import { textOfExpression } from '../interpreter/expression-text.js';
import { isList, isNumber, toDouble, type Value } from '../interpreter/values.js';
import { qualifiedNameOf } from '../names.js';
import { attributesOf, isAnnotation, supertypesOf } from '../scope-provider.js';
import { isSameDefinition, isSubtype } from '../types/evoal-type.js';
import type { TypeChecks } from '../types/type-checks.js';
import { MINIMUM_NUMBER_OF_ELEMENTS } from './annotations/minimum-number-of-elements.js';
import { boundariesOf, dependentBoundariesOf } from './data-descriptions.js';
import { Settings } from './settings.js';
import { OPTIMISATION_MODULE } from './type-checker.js';
import { valueNodeOf } from './types/step-data.js';

/** The type that the data of a problem extends. */
const PROBLEM_DATA = `${OPTIMISATION_MODULE}.problem-data`;

/** The attribute of each annotation type that names an attribute. */
const NAMING_ATTRIBUTES: ReadonlyMap<string | undefined, string> = new Map([
    [ONE_OF, 'values'],
    [WITHIN_BOUNDARIES_OF, 'feature']
]);

/** The attribute that an annotation names. */
interface NamedAttribute {
    readonly attribute: AttributeDefinition;

    /** Whether it is an attribute of the same object (`self.x`), otherwise one of the data of the problem. */
    readonly isOwn: boolean;
}

/** An annotation on an attribute that follows the rules. */
interface DataReference {
    readonly annotation: Instance;
    readonly attribute: AttributeDefinition;
    readonly named: NamedAttribute;
}

/** Why the data of a problem does not fit an annotation. */
interface Misfit {
    /** The message without the place, e.g. `the problem gives no data of the type 'stl-problem'`. */
    readonly reason: string;

    /** The attribute of the data of the problem that is the reason, if it has a value. */
    readonly attribute?: string;
}

/** An error of a problem. */
interface ProblemError {
    readonly message: string;

    /** Where the check of the problem reports it. */
    readonly place: DiagnosticInfo<Expression>;
}

/** The data that the problem gives, or why it does not fit. A value that is not known is `undefined`. */
type GivenData = { readonly data: readonly DataDescription[] } | { readonly misfit: Misfit } | undefined;

/**
 * Registers the checks of `@OneOf` and `@WithinBoundariesOf` with the language: the rules of the annotations where they
 *   are written, whether the data of a problem (`given`) fits the annotations of the types that its models can contain,
 *   and whether an attribute of the type `data` in these types has no `@OneOf`. Java checks the same rules for the
 *   classes of Ecore metamodels, whose annotations are texts.
 *
 * @param importedModules The modules that the documents import.
 * @param typeChecks Decides whether an expression has an error of its types already.
 */
export function registerDataReferenceChecks(services: LangiumCoreServices,
                                            importedModules: ImportedModules,
                                            typeChecks: TypeChecks): void {
    const checks = new DataReferenceChecks(importedModules);
    services.validation.ValidationRegistry.register<EvoalAstType>({
        AlgorithmInstance: checks.checkAlgorithm,
        Instance: (annotation, accept) => checkAnnotation(annotation, typeChecks, accept),
        ProblemInstance: checks.checkProblem
    }, checks);
}

/**
 * Checks the types that the models of a problem can contain: whether the data of the problem fits their annotations,
 *   and whether their attributes of the type `data` name the data that they can refer to.
 */
class DataReferenceChecks {
    private readonly evaluator = new ConstantEvaluator();

    constructor(private readonly importedModules: ImportedModules) {
    }

    /**
     * Checks the problem of the algorithm again, since the file of the algorithm can import further types that the
     *   models can contain. Reports only what the check of the problem does not report.
     */
    checkAlgorithm(algorithm: AlgorithmInstance, accept: ValidationAcceptor): void {
        const problem = algorithm.problem?.ref;
        if(problem === undefined) {
            return;
        }

        const known = this.errorsOf(problem, problem);
        for(const [key, { message }] of this.errorsOf(problem, algorithm)) {
            if(!known.has(key)) {
                accept('error', message, { node: algorithm, property: 'problem' });
            }
        }
    }

    /**
     * Reports why the data of the problem does not fit the annotations, at the value in `given` if it is the reason,
     *   and at the name of the problem the attributes of the type `data` that name no data.
     */
    checkProblem(problem: ProblemInstance, accept: ValidationAcceptor): void {
        for(const { message, place } of this.errorsOf(problem, problem).values()) {
            accept('error', message, place);
        }
    }

    /**
     * @param problem The problem.
     * @param importer The problem, or an algorithm for it, whose file imports the types of the models.
     * @returns The errors by their reasons, so that one reason has one message: of the first annotation that it
     *   concerns. Nothing if an import is missing, which is reported and can hide types.
     */
    private errorsOf(problem: ProblemInstance,
                     importer: AlgorithmInstance | ProblemInstance): Map<string, ProblemError> {
        const errors = new Map<string, ProblemError>();
        const document = AstUtils.getDocument(importer);
        const { documents, isComplete } = this.importedModules.withImportedDocuments(document);
        if(!isComplete) {
            return errors;
        }

        const types = documents.map(candidate => candidate.parseResult.value)
                               .filter(isDefinitionModule)
                               .flatMap(module => module.types);
        const typesInModels = typesOfModels(problem, types);
        const attributes = [...new Set(typesInModels.flatMap(attributesOf))];
        for(const reason of attributesWithoutList(attributes).map(reasonWithoutList)) {
            errors.set(reason, { message: `${reason}.`, place: nameOf(problem) });
        }

        for(const reference of attributes.flatMap(referencesOf)) {
            const subject = describeReference(reference);
            for(const misfit of this.misfitsOfReference(problem, reference)) {
                if(!errors.has(misfit.reason)) {
                    const message = `${subject} cannot be used: ${misfit.reason}.`;
                    errors.set(misfit.reason, { message, place: placeOf(problem, misfit) });
                }
            }
        }

        return errors;
    }

    /**
     * @returns The data that the attribute of the problem data names.
     */
    private givenData(problem: ProblemInstance, attribute: AttributeDefinition): GivenData {
        const owner = attribute.$container as ClassDefinition;
        const given = problem.problemData;
        const type = given?.definition?.ref;
        if(given !== undefined && type === undefined) {
            return undefined;
        }

        if(given === undefined || type === undefined || !isSubtype(type, owner)) {
            return { misfit: { reason: `the problem gives no data of the type '${owner.name}'` } };
        }

        const expression = attributeExpressionOf(given, attribute.name);
        if(expression.kind !== 'value') {
            return undefined;
        }

        if(expression.value === undefined) {
            // a missing value of a required attribute has an error already
            return attribute.optional
                   ? { misfit: { reason: `'${attribute.name}' of the data of the problem has no value` } }
                   : undefined;
        }

        const evaluation = this.evaluator.evaluateAs(expression.value, attribute.type);
        if(evaluation.kind !== 'value') {
            return undefined;
        }

        const values: readonly Value[] = isList(evaluation.value) ? evaluation.value : [evaluation.value];

        // a value of another type has an error already
        return values.every(isDataDescription) ? { data: values } : undefined;
    }

    /**
     * @returns Why the data of the problem does not fit the reference, nothing if it fits or if this is not known.
     */
    private misfitsOfReference(problem: ProblemInstance, reference: DataReference): Misfit[] {
        const { annotation, attribute, named } = reference;
        if(isOfType(annotation, ONE_OF)) {
            const given = this.givenData(problem, named.attribute);
            if(given === undefined) {
                return [];
            }

            return 'misfit' in given ? [given.misfit] : misfitsOfList(given.data, named.attribute);
        }

        const source = named.isOwn ? listOf(named.attribute) : named.attribute;
        const given = source === undefined ? undefined : this.givenData(problem, source);
        if(source === undefined || given === undefined) {
            return [];
        }

        if('misfit' in given) {
            return [given.misfit];
        }

        return [...new Set(given.data)].map(data => misfitOfBoundaries(data, attribute))
                                       .filter(reason => reason !== undefined)
                                       .map(reason => ({ reason, attribute: source.name }));
    }
}

/**
 * Finds the attributes that no model can fill, since nothing names the data that they can refer to. Leaves out an
 *   attribute whose annotations have an error already: an annotation that does not link, an `@OneOf` or a
 *   `@WithinBoundariesOf` in a wrong place, or a `@WithinBoundariesOf` of the same type that needs its `@OneOf`.
 *
 * @param attributes The attributes of the types that a model can contain.
 * @returns The attributes of the type `data` without `@OneOf`, and those of the type `array data`.
 */
function attributesWithoutList(attributes: readonly AttributeDefinition[]): AttributeDefinition[] {
    const annotations = attributes.flatMap(attribute => attribute.constraints)
                                  .filter(isDataReferenceAnnotation);
    const named = annotations.map(annotation => new Settings(annotation).expressionOf(namingAttributeOf(annotation)))
                             .map(namedAttributeOf)
                             .filter(target => target?.isOwn)
                             .map(target => target?.attribute);

    return attributes.filter(({ type }) => isDataType(isArrayType(type) ? type.elements : type))
                     .filter(({ constraints }) => constraints.every(({ definition }) => definition?.ref !== undefined))
                     .filter(({ constraints }) => !constraints.some(isDataReferenceAnnotation))
                     .filter(attribute => !named.includes(attribute));
}

/**
 * Reports an `@OneOf` or a `@WithinBoundariesOf` that breaks a rule of the annotations.
 */
function checkAnnotation(annotation: Instance, typeChecks: TypeChecks, accept: ValidationAcceptor): void {
    if(!isAnnotation(annotation) || !isDataReferenceAnnotation(annotation)) {
        return;
    }

    const name = annotation.definition.ref!.name;
    const attribute = annotation.$container;
    if(!isAttributeDefinition(attribute)) {
        accept('error', `@${name} is only allowed on an attribute of a type.`,
               { node: annotation, property: 'definition' });

        return;
    }

    const problem = problemOfAttribute(annotation, attribute);
    if(problem !== undefined) {
        accept('error', problem, { node: annotation, property: 'definition' });

        return;
    }

    const value = new Settings(annotation).expressionOf(namingAttributeOf(annotation));
    if(value === undefined || !typeChecks.isWellTyped(value)) {
        return;
    }

    const problemOfName = problemOfNamed(annotation, attribute, value);
    if(problemOfName !== undefined) {
        accept('error', problemOfName, { node: value });
    }
}

/**
 * @returns The annotation and its attribute for a message, e.g. `@OneOf of 'comparison.signal'`.
 */
function describeReference({ annotation, attribute }: DataReference): string {
    const type = attribute.$container as ClassDefinition;

    return `@${annotation.definition.ref!.name} of '${type.name}.${attribute.name}'`;
}

/**
 * @returns Whether the annotation is of the type with the qualified name.
 */
function isOfType(annotation: Instance, name: string): boolean {
    const type = annotation.definition?.ref;

    return type !== undefined && qualifiedNameOf(type) === name;
}

/**
 * @returns The attribute of the problem data whose data the attribute with `@OneOf` refers to, `undefined` if it has no
 *   `@OneOf` that follows the rules.
 */
function listOf(attribute: AttributeDefinition): AttributeDefinition | undefined {
    return referencesOf(attribute).find(({ annotation }) => isOfType(annotation, ONE_OF))?.named.attribute;
}

/**
 * @returns Why the attribute cannot keep the boundaries of the data, `undefined` if it can or if this is not known.
 */
function misfitOfBoundaries(data: DataDescription, attribute: AttributeDefinition): string | undefined {
    const isNumeric = isBaseDataDescription(data)
                      && (data.representation === 'integer' || data.representation === 'real');
    if(!isNumeric) {
        return `the data '${data.name}' is no number`;
    }

    const ofData = boundariesOf(data);
    if(ofData.kind === 'invalid') {
        return ofData.message.replace(/^The /, 'the ')
                             .replace(/\.$/, '');
    }

    if(ofData.kind !== 'value') {
        return undefined;
    }

    const { lower, upper } = ofData.value;
    if(lower === undefined || upper === undefined) {
        const missing = lower !== undefined ? 'no upper boundary'
                        : upper !== undefined ? 'no lower boundary' : 'neither a lower nor an upper boundary';

        return `the data '${data.name}' has ${missing}`;
    }

    const combined = dependentBoundariesOf(attribute, ofData.value);
    if(combined.kind !== 'value' || combined.value !== undefined) {
        return undefined;
    }

    const type = attribute.$container as ClassDefinition;

    return `the boundaries of the data '${data.name}' and of the attribute leave no value for `
           + `'${type.name}.${attribute.name}'`;
}

/**
 * @param attribute The attribute of the problem data that has the list.
 * @returns Why an attribute cannot refer to one of the data of the list.
 */
function misfitsOfList(list: readonly DataDescription[], attribute: AttributeDefinition): Misfit[] {
    const subject = `'${attribute.name}' of the data of the problem`;
    if(list.length === 0) {
        // the annotation of the attribute reports an empty list already
        return needsElements(attribute) ? [] : [{ reason: `${subject} names no data`, attribute: attribute.name }];
    }

    const first = new Map<string, DataDescription>();
    const reasons = new Set<string>();
    for(const data of list) {
        const name = data.name;
        if(name === undefined) {
            continue;
        }

        const other = first.get(name);
        if(other === undefined) {
            first.set(name, data);
        } else {
            const isSame = qualifiedNameOf(other) === qualifiedNameOf(data);
            reasons.add(isSame ? `${subject} names the data '${name}' twice`
                               : `${subject} names two data with the name '${name}'`);
        }
    }

    return [...reasons].map(reason => ({ reason, attribute: attribute.name }));
}

/**
 * @returns The attribute that the annotation names, `undefined` if the expression is no name of an attribute, names an
 *   attribute of an attribute or links to nothing.
 */
function namedAttributeOf(expression: Expression | undefined): NamedAttribute | undefined {
    if(isAttributeReference(expression) && expression.target === undefined) {
        const attribute = expression.attribute?.ref;

        return attribute === undefined ? undefined : { attribute, isOwn: true };
    }

    const definition = isValueDefinitionReference(expression) ? expression.definition?.ref : undefined;

    return isAttributeDefinition(definition) ? { attribute: definition, isOwn: false } : undefined;
}

/**
 * @returns The name of the attribute of the annotation that names an attribute, `values` or `feature`.
 */
function namingAttributeOf(annotation: Instance): string {
    return NAMING_ATTRIBUTES.get(qualifiedNameOf(annotation.definition.ref!))!;
}

/**
 * @returns The place of the name of the problem.
 */
function nameOf(problem: ProblemInstance): DiagnosticInfo<Expression> {
    return { node: problem, property: 'name' } as DiagnosticInfo<ProblemInstance>;
}

/**
 * @returns Whether an annotation of the attribute makes an empty array an error.
 */
function needsElements(attribute: AttributeDefinition): boolean {
    return attribute.constraints
                    .filter(annotation => isOfType(annotation, MINIMUM_NUMBER_OF_ELEMENTS.annotation))
                    .map(annotation => new Settings(annotation).valueOf('bound'))
                    .some(bound => bound !== undefined && isNumber(bound) && toDouble(bound) >= 1);
}

/**
 * @returns Where the misfit is reported: at the value of the attribute that is the reason, at the type of the data of
 *   the problem, or at the name of a problem without data.
 */
function placeOf(problem: ProblemInstance, misfit: Misfit): DiagnosticInfo<Expression> {
    const given = problem.problemData;
    if(given === undefined) {
        return nameOf(problem);
    }

    const value = misfit.attribute === undefined ? undefined : valueNodeOf(given, misfit.attribute);

    return value === undefined
           ? { node: given, property: 'definition' } as DiagnosticInfo<Instance>
           : { node: value };
}

/**
 * @returns Why the annotation is not allowed on the attribute, `undefined` if it is.
 */
function problemOfAttribute(annotation: Instance, attribute: AttributeDefinition): string | undefined {
    const name = annotation.definition.ref!.name;
    const type = qualifiedNameOf(annotation.definition.ref!)!;
    const isFirst = attribute.constraints.find(other => isOfType(other, type)) === annotation;
    if(!isFirst) {
        return `The attribute '${attribute.name}' has several @${name}, but can have only one.`;
    }

    if(type === ONE_OF) {
        return isDataType(attribute.type)
               ? undefined
               : `@OneOf is only allowed on an attribute of the type data, which '${attribute.name}' is not.`;
    }

    const elements = isArrayType(attribute.type) ? attribute.type.elements : attribute.type;

    return isIntType(elements) || isRealType(elements)
           ? undefined
           : '@WithinBoundariesOf is only allowed on an attribute of the type integer or real, or on an array of '
             + `them, which '${attribute.name}' is not.`;
}

/**
 * @param expression What the annotation names.
 * @returns Why the annotation cannot name it, `undefined` if it can or if a name in it links to nothing.
 */
function problemOfNamed(annotation: Instance,
                        annotated: AttributeDefinition,
                        expression: Expression): string | undefined {
    const isOneOf = isOfType(annotation, ONE_OF);
    const setting = `'${namingAttributeOf(annotation)}' of @${annotation.definition.ref!.name}`;
    const named = namedAttributeOf(expression);
    if(named === undefined) {
        const form = isOneOf ? "an attribute of the data of the problem, e.g. 'my-problem'.signals"
                             : "an attribute of the data of the problem, e.g. 'my-problem'.time, or of the same "
                               + 'object, e.g. self.signal';

        return hasUnlinkedName(expression)
               ? undefined
               : `${setting} has to name ${form}, but is '${textOfExpression(expression)}'.`;
    }

    const { attribute, isOwn } = named;
    if(isOneOf && isOwn) {
        return `${setting} has to name an attribute of the data of the problem, e.g. 'my-problem'.signals, but is `
               + `'${textOfExpression(expression)}'.`;
    }

    if(isOwn) {
        return problemOfOwn(setting, annotated, attribute);
    }

    const owner = attribute.$container;
    const isProblemData = isClassDefinition(owner)
                          && supertypesOf(owner).some(type => qualifiedNameOf(type) === PROBLEM_DATA);
    if(!isProblemData) {
        const ownerName = isClassDefinition(owner) ? owner.name : '';

        return `${setting} names '${attribute.name}' of '${ownerName}', which does not extend 'problem-data'.`;
    }

    const isExpectedType = isOneOf ? isArrayType(attribute.type) && isDataType(attribute.type.elements)
                                   : isDataType(attribute.type);

    return isExpectedType
           ? undefined
           : `${setting} needs an attribute of the type ${isOneOf ? 'array data' : 'data'}, which `
             + `'${attribute.name}' is not.`;
}

/**
 * @param annotated The attribute with the annotation.
 * @param attribute The attribute of the same object.
 * @returns Why the boundaries cannot come from the data that the attribute refers to, `undefined` if they can.
 */
function problemOfOwn(setting: string,
                      annotated: AttributeDefinition,
                      attribute: AttributeDefinition): string | undefined {
    const hasOneOf = attribute.constraints.some(annotation => isOfType(annotation, ONE_OF));
    if(attribute === annotated || !isDataType(attribute.type) || !hasOneOf) {
        return `${setting} needs an attribute of the type data with @OneOf, which '${attribute.name}' is not.`;
    }

    return attribute.optional
           ? `${setting} names the optional attribute '${attribute.name}', but without data there are no boundaries.`
           : undefined;
}

/**
 * @returns Whether a name of an attribute or of a value in the expression links to nothing, which is reported.
 */
function hasUnlinkedName(expression: Expression): boolean {
    return AstUtils.streamAst(expression)
                   .some(node => AstUtils.streamReferences(node)
                                         .some(({ reference }) => 'ref' in reference && reference.ref === undefined));
}

/**
 * @returns Why no model can fill the attribute of the type `data` or `array data`, with the words of `ValueDrawer` of
 *   Java.
 */
function reasonWithoutList(attribute: AttributeDefinition): string {
    const type = attribute.$container as ClassDefinition;
    const subject = `'${type.name}.${attribute.name}'`;

    return isArrayType(attribute.type)
           ? `${subject} is an array of data, and only a single attribute can refer to data of the problem with @OneOf`
           : `${subject} has the type data without @OneOf, which names the data that it can refer to`;
}

/**
 * @returns The annotations `@OneOf` and `@WithinBoundariesOf` of the attribute that follow the rules.
 */
function referencesOf(attribute: AttributeDefinition): DataReference[] {
    const references: DataReference[] = [];
    for(const annotation of attribute.constraints.filter(isDataReferenceAnnotation)) {
        const expression = new Settings(annotation).expressionOf(namingAttributeOf(annotation));
        const named = namedAttributeOf(expression);
        const isValid = expression !== undefined
                        && problemOfAttribute(annotation, attribute) === undefined
                        && problemOfNamed(annotation, attribute, expression) === undefined;
        if(isValid && named !== undefined) {
            references.push({ annotation, attribute, named });
        }
    }

    return references;
}

/**
 * @param types The types that the file of the problem or of the algorithm knows.
 * @returns The concrete types of the objects that a model of the search data can contain, as `ModelTypes` of Java finds
 *   them: the subtypes of the type of the data, and those of the types of their attributes.
 */
function typesOfModels(problem: ProblemInstance, types: readonly ClassDefinition[]): ClassDefinition[] {
    const pending = problem.searchSpace
                           .map(reference => reference.definition?.ref)
                           .filter(isStructuredDataDescription)
                           .map(data => data.type?.ref)
                           .filter(type => type !== undefined);
    const visited: ClassDefinition[] = [];
    const concrete = new Set<ClassDefinition>();
    for(let type = pending.pop(); type !== undefined; type = pending.pop()) {
        const current = type;
        if(visited.some(other => isSameDefinition(other, current))) {
            continue;
        }

        visited.push(current);
        for(const subtype of types.filter(candidate => !candidate.abstract && isSubtype(candidate, current))) {
            concrete.add(subtype);
            pending.push(...containedTypesOf(subtype));
        }
    }

    return [...concrete];
}

/**
 * @returns The types of the attributes that hold objects, in an array or not.
 */
function containedTypesOf(type: ClassDefinition): ClassDefinition[] {
    return attributesOf(type).map(attribute => attribute.type)
                             .map(declared => isArrayType(declared) ? declared.elements : declared)
                             .filter(isClassDefinitionReference)
                             .map(reference => reference.definition?.ref)
                             .filter(definition => definition !== undefined);
}
