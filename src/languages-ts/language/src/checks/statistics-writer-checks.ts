import { AstUtils, UriUtils, type LangiumCoreServices, type LangiumDocument, type ValidationAcceptor } from 'langium';

import {
    isClassDefinition,
    isDefinitionModule,
    isEnumLiteralDefinition,
    isProblemInstance,
    type AlgorithmInstance,
    type ClassDefinition,
    type EvoalAstType,
    type Instance
} from '../generated/ast.js';
import type { ImportedModules } from '../imports.js';
import { ConstantEvaluator } from '../interpreter/constant-evaluator.js';
import { evaluateCompletePath, type KnownTypes } from '../interpreter/path-evaluator.js';
import { parsePath, type Path } from '../interpreter/path-parser.js';
import { isSameValue, type Value } from '../interpreter/values.js';
import { qualifiedNameOf } from '../names.js';
import { attributesOf, supertypesOf } from '../scope-provider.js';
import { extendsQualifiedType, writersOfRun, type KnownRunWriter } from './problem-checks.js';
import { Settings } from './settings.js';
import { OPTIMISATION_MODULE } from './type-checker.js';

/** The annotation of the statistics writers that a run may list only once. */
export const ONCE_PER_RUN = `${OPTIMISATION_MODULE}.OncePerRun`;

/** The attribute of `@OncePerRun` with the path that tells two writers apart. */
const PER = 'per';

/** The attribute of a constraint with its severity. */
const SEVERITY = 'severity';

/** The base type of the statistics writers, which the type with the annotation has to extend. */
const STATISTICS_WRITER = `${OPTIMISATION_MODULE}.statistics-writer`;

/** The start of the message of an invalid annotation. */
const INVALID = 'The annotation @OncePerRun is invalid:';

/** An annotation `@OncePerRun` with the type that it is on. */
interface Rule {
    /** The type with the annotation. */
    readonly type: ClassDefinition;

    /** The text of the path of `per`, `undefined` without it. */
    readonly per?: string;

    readonly severity: 'error' | 'warning';
}

/** The writers of a run that a rule counts as the same, in the order of the run. */
interface Group {
    readonly rule: Rule;

    /** What the path of `per` selects from each writer of the group, empty without `per`. */
    readonly selection: readonly Value[];

    readonly writers: KnownRunWriter[];
}

/**
 * Registers the checks of `@OncePerRun` with the language: the statistics writers of a run, at its algorithm, and the
 *   annotation on its DL type. The run has no check of its own: it is a check of the configuration before the run.
 *
 * @param importedModules The modules that the documents import, for the types that a path of `per` can name.
 */
export function registerStatisticsWriterChecks(services: LangiumCoreServices, importedModules: ImportedModules): void {
    services.validation.ValidationRegistry.register<EvoalAstType>({
        AlgorithmInstance: (algorithm, accept) => checkOncePerRun(algorithm, importedModules, accept),
        Instance: checkAnnotation
    });
}

/**
 * Reports an annotation `@OncePerRun` that is not on the DL type of a statistics writer, one whose path of `per` has a
 *   syntax error, and one whose path starts with a name that is no attribute of the type or of its supertypes, since
 *   it would select nothing from every writer. A type whose supertypes do not all link has an error already and is
 *   not checked. The check of the run leaves out the writers of an annotation whose path is invalid.
 */
function checkAnnotation(annotation: Instance, accept: ValidationAcceptor): void {
    if(!isOncePerRun(annotation)) {
        return;
    }

    const type = isClassDefinition(annotation.$container) ? annotation.$container : undefined;
    if(type !== undefined && !isLinkedUpwards(type)) {
        return;
    }

    if(type === undefined || !extendsQualifiedType(type, STATISTICS_WRITER)) {
        accept('error', `${INVALID} it has to be on the DL type of a statistics writer.`, { node: annotation });

        return;
    }

    const per = new Settings(annotation).pathOf(PER);
    const problem = per === undefined ? undefined : problemOfPath(per, type);
    if(problem === undefined) {
        return;
    }

    const message = `${INVALID} ${problem}`;
    const attribute = annotation.attributes.find(candidate => candidate.definition?.ref?.name === PER);
    if(attribute === undefined) {
        accept('error', message, { node: annotation });
    } else {
        accept('error', message, { node: attribute, property: 'value' });
    }
}

/**
 * Reports each statistics writer of the run of the algorithm that the run lists already: a writer whose type, or a
 *   supertype, has `@OncePerRun`, after a writer of the same annotated type, and with `per` one whose path selects the
 *   same values from both. The writers are those of the problem that the algorithm configures, then those of the
 *   algorithm (`writersOfRun`), the order in which the run starts them. A writer that is not known, and with `per` one
 *   whose path is not computable or selects nothing, is left out. The error is at the entry of the list, if it is in
 *   the file of the algorithm. If all writers of such a group are in the list of a problem of another file, one error
 *   at the reference to the problem names that problem and how often it lists the writer. A writer whose type and a
 *   supertype both have the annotation gives one error, not one per annotation. A module with only a problem is not
 *   checked: the run is that of the algorithm.
 */
function checkOncePerRun(algorithm: AlgorithmInstance,
                         importedModules: ImportedModules,
                         accept: ValidationAcceptor): void {
    const writers = writersOfRun(algorithm, new ConstantEvaluator())
        .entries
        .filter(entry => entry.kind === 'writer');
    if(writers.length < 2) {
        return;
    }

    const document = AstUtils.getDocument(algorithm);
    let knownTypes: KnownTypes | undefined;
    const typesOf = () => knownTypes ??= knownTypesOf(document, importedModules);
    const groups = new Map<ClassDefinition, Group[]>();
    const reported = new Set<KnownRunWriter>();
    const isInFile = (writer: KnownRunWriter) => AstUtils.getDocument(writer.entry) === document;
    for(const writer of writers) {
        for(const rule of rulesOf(writer.type)) {
            const selection = selectionOf(rule, writer, typesOf);
            if(selection === undefined) {
                continue;
            }

            const ofType = groups.get(rule.type) ?? [];
            const group = ofType.find(candidate => isSameValue(candidate.selection, selection));
            if(group === undefined) {
                groups.set(rule.type, [...ofType, { rule, selection, writers: [writer] }]);
                continue;
            }

            group.writers.push(writer);
            if(isInFile(writer) && !reported.has(writer)) {
                reported.add(writer);
                accept(rule.severity, messageOf(rule, writer, group.writers[0], document), { node: writer.entry });
            }
        }
    }

    // a writer whose type and supertype both have the annotation is in two groups, but counts once, as above
    const reportedOther = new Set<KnownRunWriter>();
    for(const group of [...groups.values()].flat()) {
        const later = group.writers.slice(1);
        if(later.length === 0 || group.writers.some(isInFile) || later.every(writer => reportedOther.has(writer))) {
            continue;
        }

        later.forEach(writer => reportedOther.add(writer));
        accept(group.rule.severity, messageOfOtherFile(group, document), { node: algorithm, property: 'problem' });
    }
}

/**
 * @returns The place of the list of the writer for a message, e.g. `problem 'sphere' (file problem.ol)`, with the
 *   file if it is not the document.
 */
function describePlace(writer: KnownRunWriter, document: LangiumDocument): string {
    const owner = writer.owner;
    const place = isProblemInstance(owner) ? `problem '${owner.name}'` : 'the algorithm';
    const ownerDocument = AstUtils.getDocument(owner);
    if(ownerDocument === document) {
        return place;
    }

    return `${place} (file ${UriUtils.basename(ownerDocument.uri)})`;
}

/**
 * @returns The first step of the path, e.g. `feature` of `feature/name`, or the path itself if it has no steps.
 */
function firstStepOf(path: Path): Path {
    switch(path.kind) {
        case 'sequence': return path.steps.length === 0 ? path : firstStepOf(path.steps[0]);
        case 'step': return firstStepOf(path.primary);
        default: return path;
    }
}

/**
 * @returns Whether the type and each of its supertypes link, so that its attributes and supertypes are known.
 */
function isLinkedUpwards(type: ClassDefinition): boolean {
    const types = supertypesOf(type);
    const topmost = types[types.length - 1];

    return topmost.superType === undefined || topmost.superType.ref !== undefined;
}

/**
 * @returns Whether the instance is an annotation `@OncePerRun`.
 */
function isOncePerRun(instance: Instance): boolean {
    const type = instance.definition?.ref;

    return type !== undefined && qualifiedNameOf(type) === ONCE_PER_RUN;
}

/**
 * @returns The names of the DL types of the document and of the modules that it imports, directly or through their
 *   imports.
 */
function knownTypesOf(document: LangiumDocument, importedModules: ImportedModules): KnownTypes {
    const { documents, isComplete } = importedModules.withImportedDocuments(document);
    const names = documents.map(candidate => candidate.parseResult.value)
                           .filter(isDefinitionModule)
                           .flatMap(module => module.types)
                           .map(type => type.name)
                           .filter(name => name !== undefined);

    return { names: new Set(names), isComplete };
}

/**
 * @param first The writer that the run lists before.
 * @returns The message of the error at the writer, e.g. `'memory-model' may be listed only once per run: the run lists
 *   it already in the documentation of problem 'sphere'.`.
 */
function messageOf(rule: Rule, writer: KnownRunWriter, first: KnownRunWriter, document: LangiumDocument): string {
    const annotated = `'${rule.type.name}'`;
    const isAnnotatedType = writer.type === rule.type;
    const subject = isAnnotatedType ? annotated : `'${writer.type.name}' is a ${annotated}, which`;
    const condition = rule.per === undefined ? '' : ` for each value of path "${rule.per}"`;
    const listed = rule.per === undefined ? (isAnnotatedType ? 'it' : 'one') : 'one with the same value';

    return `${subject} may be listed only once per run${condition}: the run lists ${listed} already in the `
           + `documentation of ${describePlace(first, document)}.`;
}

/**
 * @param group Writers of the list of a problem in another file than the document.
 * @returns The message of the error at the reference to the problem, e.g. `'memory-model' may be listed only once per
 *   run, but the documentation of problem 'sphere' (file problems.ol) lists it 2 times.`.
 */
function messageOfOtherFile(group: Group, document: LangiumDocument): string {
    const { rule, writers } = group;
    const start = `'${rule.type.name}' may be listed only once per run`;
    const place = `the documentation of ${describePlace(writers[0], document)}`;
    const count = writers.length;
    if(rule.per !== undefined) {
        return `${start} for each value of path "${rule.per}", but ${place} lists ${count} with the same value.`;
    }

    const isAnnotatedType = writers.every(writer => writer.type === rule.type);
    const listed = isAnnotatedType ? `it ${count} times` : `${count} writers of this type or its subtypes`;

    return `${start}, but ${place} lists ${listed}.`;
}

/**
 * @returns Why the path of `per` is invalid on the type: a syntax error, or a first step that names no attribute of the
 *   type or of its supertypes, `undefined` if it is valid.
 */
function problemOfPath(per: string, type: ClassDefinition): string | undefined {
    const parsed = parsePath(per);
    switch(parsed.kind) {
        case 'invalid': return parsed.message;
        case 'notComputable': return undefined;
        case 'value': return unknownFirstStep(parsed.value, type);
    }
}

/**
 * @returns The annotations `@OncePerRun` of the type and of its supertypes, each with the type that it is on.
 */
function rulesOf(type: ClassDefinition): Rule[] {
    return supertypesOf(type).flatMap(supertype => supertype.constraints
                                                            .filter(isOncePerRun)
                                                            .map(annotation => toRule(supertype, annotation)));
}

/**
 * @param typesOf Gives the types that the path can name.
 * @returns What the path of `per` of the rule selects from the writer, empty without `per`, `undefined` if it is not
 *   computable.
 */
function selectionOf(rule: Rule, writer: KnownRunWriter, typesOf: () => KnownTypes): readonly Value[] | undefined {
    if(rule.per === undefined) {
        return [];
    }

    const selection = evaluateCompletePath(rule.per, writer.writer, typesOf());

    // an empty selection, e.g. of an attribute that the writer does not set, tells nothing apart
    return selection.kind === 'value' && selection.value.length > 0 ? selection.value : undefined;
}

/**
 * @returns The rule of the annotation on the type, with an error as severity unless the annotation sets a warning.
 */
function toRule(type: ClassDefinition, annotation: Instance): Rule {
    const settings = new Settings(annotation);
    const severity = settings.valueOf(SEVERITY);
    const isWarning = isEnumLiteralDefinition(severity) && severity.name === 'warning';

    return { type, per: settings.pathOf(PER), severity: isWarning ? 'warning' : 'error' };
}

/**
 * @returns Why the path is invalid on the type: its first step names no attribute of the type or of its supertypes,
 *   `undefined` if it does or if it starts with another step, e.g. `/`.
 */
function unknownFirstStep(path: Path, type: ClassDefinition): string | undefined {
    const first = firstStepOf(path);
    if(first.kind !== 'child' || attributesOf(type).some(attribute => attribute.name === first.name)) {
        return undefined;
    }

    return `the path of 'per' starts with '${first.name}', which is no attribute of '${type.name}'.`;
}
