import {
    AstUtils,
    DocumentState,
    WorkspaceCache,
    type AstNode,
    type DiagnosticInfo,
    type LangiumCoreServices,
    type LangiumDocument,
    type ValidationAcceptor
} from 'langium';

import { JAR_SCHEME } from '../definition-source.js';
import {
    isDefinitionModule,
    isEnumLiteralDefinition,
    type AttributeDefinition,
    type Call,
    type EvoalAstType,
    type Expression,
    type Instance,
    type Type
} from '../generated/ast.js';
import type { ImportedModules } from '../imports.js';
import type { ConstantEvaluator } from '../interpreter/constant-evaluator.js';
import type { KnownTypes } from '../interpreter/path-evaluator.js';
import { outermostPlacedValueAround } from '../interpreter/placed-values.js';
import type { Value } from '../interpreter/values.js';
import { qualifiedNameOf } from '../names.js';
import { isAnnotation, supertypesOf } from '../scope-provider.js';
import type { TypeChecks } from '../types/type-checks.js';
import {
    REPORTED_ELSEWHERE,
    type AnnotationChecker,
    type CheckContext,
    type ConfiguredChecker,
    type InvalidAnnotation,
    type Violated
} from './annotation-checker.js';
import { ANNOTATION_CHECKERS, ANNOTATIONS_WITHOUT_CHECK } from './annotation-checkers.js';
import { Settings } from './settings.js';

/** The configured checker of an annotation and how serious a violation is. */
interface AnnotationCheck {
    readonly checker: ConfiguredChecker | InvalidAnnotation;
    readonly severity: 'error' | 'warning';
}

/** The checkers by the qualified names of their annotation types. */
const CHECKERS: ReadonlyMap<string | undefined, AnnotationChecker> =
    new Map(ANNOTATION_CHECKERS.map(checker => [checker.annotation, checker]));

/**
 * Checks the annotations that are on attributes, types and parameters, before a run (Java checks only the values of
 *   a run):
 *
 * - an annotation on an attribute against the value in an instance and against the default of the attribute,
 * - an annotation on a type or on one of its supertypes against each instance,
 * - an annotation on a parameter of a function against the argument of a call.
 *
 * A violation is reported at the value, or at the type of the instance for an annotation on a type, with the
 *   `severity` of the annotation, and a warning of a check, e.g. about a path that selects nothing since a position
 *   finds no value, as a warning at the same place. A violation by an entry of a list in the instance is reported at
 *   the entry. A value
 *   that is only known during the run is not reported. An annotation whose settings cannot be used is reported once,
 *   where it is written, and is not checked. The instances of a constant are checked in each place that uses the
 *   constant (see `constant-use-checks.ts`).
 */
export class AnnotationChecks {
    private readonly checks: WorkspaceCache<Instance, AnnotationCheck | undefined>;
    private readonly knownTypes: WorkspaceCache<string, KnownTypes>;

    /**
     * @param importedModules The modules that the documents import.
     * @param evaluator Computes the values that are checked.
     * @param typeChecks Decides whether a value has an error of its type already.
     */
    constructor(services: LangiumCoreServices,
                private readonly importedModules: ImportedModules,
                private readonly evaluator: ConstantEvaluator,
                private readonly typeChecks: TypeChecks) {
        // the names of the documents link in this phase again, so what was read before can be outdated
        this.checks = new WorkspaceCache(services.shared, DocumentState.IndexedReferences);
        this.knownTypes = new WorkspaceCache(services.shared, DocumentState.IndexedReferences);
    }

    /**
     * Checks the value against the annotations and reports the violations.
     *
     * @param subject What has the value, e.g. `'rate'` for an attribute.
     * @param place Where a violation is reported.
     * @returns Whether one of the annotations could not be checked here, e.g. since its path leaves a constant.
     */
    private apply(annotations: readonly Instance[],
                  value: Value,
                  subject: string,
                  place: DiagnosticInfo<AstNode>,
                  accept: ValidationAcceptor): boolean {
        const warnings = new Set<string>();
        const context = this.contextOf(place.node, warnings);
        let isOpen = false;
        for(const annotation of annotations) {
            const check = this.checkOf(annotation);
            if(check?.checker.kind !== 'configured') {
                continue;
            }

            const result = check.checker.check(value, context);
            if(result.kind === 'violated') {
                // the message of a path ends with a full stop already
                const text = result.message.replace(/\.$/, '');
                accept(check.severity, `${subject} ${text}.`, placeOf(result, place));
            }

            isOpen ||= result.kind === 'notCheckable';
        }

        warnings.forEach(warning => accept('warning', `${subject} ${warning}.`, place));

        return isOpen;
    }

    /**
     * Reports an annotation whose settings cannot be used, and an annotation type that the language packages do
     *   not check. Files in jars get no hint, since nobody can change them.
     */
    checkAnnotation(annotation: Instance, accept: ValidationAcceptor): void {
        const type = annotation.definition?.ref;
        if(type === undefined || !isAnnotation(annotation)) {
            return;
        }

        const check = this.checkOf(annotation);
        if(check?.checker.kind === 'invalid' && check.checker.message !== undefined) {
            accept('error', `The annotation @${type.name} is invalid: ${check.checker.message}`, { node: annotation });
        }

        const isInJar = AstUtils.getDocument(annotation).uri.scheme === JAR_SCHEME;
        const isWithoutCheck = ANNOTATIONS_WITHOUT_CHECK.has(qualifiedNameOf(type) ?? '');
        if(check === undefined && !isWithoutCheck && !isInJar) {
            accept('hint', `The language packages have no check for @${type.name}.`,
                   { node: annotation, property: 'definition' });
        }
    }

    /**
     * Checks the arguments of a call against the annotations of their parameters.
     */
    checkArguments(call: Call, accept: ValidationAcceptor): void {
        const definition = call.function?.ref;
        const parameters = definition?.parameters ?? [];
        for(const [index, argument] of call.parameters.entries()) {
            const parameter = parameters[index];
            if(definition !== undefined && parameter !== undefined) {
                const subject = `The parameter '${parameter.name}' of '${definition.name}'`;
                this.checkValue(argument, parameter.type, parameter.constraints, subject, accept);
            }
        }
    }

    /**
     * Checks the default of an attribute against the annotations of the attribute.
     */
    checkDefault(attribute: AttributeDefinition, accept: ValidationAcceptor): void {
        this.checkValue(attribute.initialisation, attribute.type, attribute.constraints, `'${attribute.name}'`, accept);
    }

    /**
     * Checks an instance against the annotations of its type and supertypes, and its values against those of the
     *   attributes.
     *
     * @returns Whether one of the annotations could not be checked here, e.g. since its path leaves a constant.
     */
    checkInstance(instance: Instance, accept: ValidationAcceptor): boolean {
        const type = instance.definition?.ref;
        if(type === undefined) {
            return false;
        }

        const annotations = supertypesOf(type).flatMap(current => current.constraints);
        const place = { node: instance, property: 'definition' };
        let isOpen = this.apply(annotations, instance, `'${type.name}'`, place, accept);

        for(const { definition, value } of instance.attributes) {
            const attribute = definition?.ref;
            if(attribute !== undefined) {
                const subject = `'${attribute.name}'`;
                isOpen = this.checkValue(value, attribute.type, attribute.constraints, subject, accept) || isOpen;
            }
        }

        return isOpen;
    }

    /**
     * @returns The check of the annotation, `undefined` if its type has no checker or links to nothing.
     */
    private checkOf(annotation: Instance): AnnotationCheck | undefined {
        return this.checks.get(annotation, () => this.configure(annotation));
    }

    /**
     * Checks the value of the expression against the annotations. A value with a wrong type is not checked, since
     *   that error is reported already.
     *
     * @param type The type that the attribute or the parameter declares.
     * @returns Whether one of the annotations could not be checked here.
     */
    private checkValue(expression: Expression | undefined,
                       type: Type | undefined,
                       annotations: readonly Instance[],
                       subject: string,
                       accept: ValidationAcceptor): boolean {
        if(expression === undefined || annotations.length === 0) {
            return false;
        }

        const evaluation = this.evaluator.evaluateAs(expression, type);

        return evaluation.kind === 'value'
               && this.typeChecks.isWellTyped(expression)
               && this.apply(annotations, evaluation.value, subject, { node: expression }, accept);
    }

    /**
     * @returns The configured checker of the annotation, `undefined` if its type has none or links to nothing. An
     *   annotation with an attribute that links to nothing or has a wrong type is not checked.
     */
    private configure(annotation: Instance): AnnotationCheck | undefined {
        const type = annotation.definition?.ref;
        const checker = type === undefined ? undefined : CHECKERS.get(qualifiedNameOf(type));
        if(checker === undefined) {
            return undefined;
        }

        const settings = new Settings(annotation);
        const severity = settings.valueOf('severity');
        const isWarning = isEnumLiteralDefinition(severity) && severity.name === 'warning';
        const isUsable = settings.isComplete() && this.hasWellTypedValues(annotation);
        const configuration = isUsable ? checker.configure(settings) : REPORTED_ELSEWHERE;

        return { checker: configuration, severity: isWarning ? 'warning' : 'error' };
    }

    /**
     * @param warnings Collects the warnings of the checks, each once.
     * @returns What the checks know of the file of the node. The types are collected when a check asks for them.
     */
    private contextOf(node: AstNode, warnings: Set<string>): CheckContext {
        const typesOf = () => this.knownTypesOf(AstUtils.getDocument(node));

        return {
            get knownTypes(): KnownTypes {
                return typesOf();
            },
            hasWellTypedValues: instance => this.hasWellTypedValues(instance),
            warn: warning => warnings.add(warning)
        };
    }

    /**
     * @returns Whether the values that the file gives the attributes of the instance have the right types.
     */
    private hasWellTypedValues(instance: Instance): boolean {
        return instance.attributes.every(({ value }) => value === undefined || this.typeChecks.isWellTyped(value));
    }

    /**
     * @returns The names of the DL types of the document and of the modules that it imports, directly or through
     *   their imports.
     */
    private knownTypesOf(document: LangiumDocument): KnownTypes {
        return this.knownTypes.get(document.uri.toString(), () => {
            const { documents, isComplete } = this.importedModules.withImportedDocuments(document);
            const modules = documents.map(candidate => candidate.parseResult.value)
                                     .filter(isDefinitionModule);
            const names = modules.flatMap(module => module.types)
                                 .map(type => type.name)
                                 .filter(name => name !== undefined);

            return { names: new Set(names), isComplete };
        });
    }
}

/**
 * @param place The place of the value.
 * @returns Where the violation is reported: at the node that is wrong inside the value, or at the value if there is
 *   none, if the node is in another file or if the value is part of a constant and the node is not. A node of a
 *   constant or of a default of the DL is in the place of its use, where the document validator reports it.
 */
function placeOf({ node }: Violated, place: DiagnosticInfo<AstNode>): DiagnosticInfo<AstNode> {
    if(node === undefined || AstUtils.getDocument(node) !== AstUtils.getDocument(place.node)) {
        return place;
    }

    const placed = outermostPlacedValueAround(place.node);

    return placed === undefined || placed === outermostPlacedValueAround(node) ? { node } : place;
}

/**
 * Registers the checks of the annotations with the language.
 */
export function registerAnnotationChecks(services: LangiumCoreServices, checks: AnnotationChecks): void {
    services.validation.ValidationRegistry.register<EvoalAstType>({
        AttributeDefinition: checks.checkDefault,
        Call: checks.checkArguments,
        Instance: [
            checks.checkAnnotation,
            (instance, accept) => {
                checks.checkInstance(instance, accept);
            }
        ]
    }, checks);
}
