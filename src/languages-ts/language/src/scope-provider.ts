import {
    AstUtils,
    DocumentState,
    EMPTY_SCOPE,
    GrammarAST,
    MultiMap,
    StreamScope,
    WorkspaceCache,
    stream,
    type AstNode,
    type AstNodeDescription,
    type AstNodeDescriptionProvider,
    type AstReflection,
    type IndexManager,
    type LangiumCoreServices,
    type LangiumDocument,
    type ReferenceInfo,
    type Scope,
    type ScopeProvider,
    type Stream
} from 'langium';

import { namesAttributes } from './data-references.js';
import {
    AttributeDefinition,
    DataDescription,
    isAttribute,
    isAttributeDefinition,
    isAttributeReference,
    isClassDefinition,
    isClassDefinitionReference,
    isConstrained,
    isForStatement,
    isInstance,
    isModule,
    isTypeDefinitionReference,
    StructuredDataDescription,
    ValueDefinition,
    type AttributeReference,
    type ClassDefinition,
    type Import
} from './generated/ast.js';
import type { ImportedModules } from './imports.js';
import { qualifiedNameOf } from './names.js';

/** A node that may have a name. */
type NamedNode = AstNode & { name?: string };

/**
 * A reference and the cross reference of the grammar that it is written with. Completion has no
 *   syntax tree of the reference that it completes, so it names the cross reference itself, e.g. the
 *   one after `instance`.
 */
export interface CrossReferenceInfo extends ReferenceInfo {
    /** The cross reference of the grammar, if the reference has no syntax tree. */
    crossReference?: GrammarAST.CrossReference;
}

/**
 * The names that a document knows by their full names: its own and those that the modules it
 *   imports export.
 */
interface KnownNames {
    /** The names of the document. */
    own: MultiMap<string, AstNodeDescription>;
    /** The names of the document and of the imported modules. */
    all: MultiMap<string, AstNodeDescription>;
    /** The imported modules, e.g. `de.evoal.core.math`. */
    imports: string[];
}

/**
 * The scopes of the names:
 *
 * - After `self`, the attributes of the annotated type, and after another attribute those of its
 *   type. In an instance, the attributes of its type. Inherited attributes are included.
 * - In `@OneOf` and `@WithinBoundariesOf` on an attribute, after `self` the attributes of the type
 *   that has the annotated attribute, and an attribute by its full name or relative to the module or
 *   an imported module, e.g. `'stl-problem'.signals`. The type is the one that declares the
 *   attribute. The name of the attribute alone names none.
 * - Otherwise a name is found from the inside out: as a loop variable in the body of its loop,
 *   as an attribute of the annotated type in an annotation on a type, relative to a named
 *   container of the reference (e.g. the module), relative to an imported module, and by its full
 *   name. A short name that two imported modules define is not found relative to them.
 * - Only the modules that the document imports itself are known, not those that they import.
 * - A constant of the module hides one of an imported module with the same name, which is still found by its full name,
 *   e.g. `search.limit`. This holds for the constants of all languages.
 * - A name finds the type that the grammar names, e.g. `of enum 'x'` only enums. The exception is
 *   `data 'x'`, which finds every data of a DDL, base or structured, while `instance 'x'` finds only
 *   structured data. Neither finds a type of a DL.
 */
export class EvoalScopeProvider implements ScopeProvider {
    private readonly descriptions: AstNodeDescriptionProvider;
    private readonly indexManager: IndexManager;
    private readonly knownNames: WorkspaceCache<string, KnownNames>;
    private readonly reflection: AstReflection;

    constructor(services: LangiumCoreServices, private readonly importedModules: ImportedModules) {
        this.reflection = services.shared.AstReflection;
        this.descriptions = services.workspace.AstNodeDescriptionProvider;
        this.indexManager = services.shared.workspace.IndexManager;
        // the names of the documents are collected again in each build
        this.knownNames = new WorkspaceCache(services.shared, DocumentState.IndexedContent);
    }

    /**
     * @returns Whether the reference can name the node of the description: one of the type, but no
     *   attribute where the reference names a value. Attributes are values only in an annotation on
     *   their type and in one that names attributes, where the scope of the value adds them.
     */
    private accepts(description: AstNodeDescription, type: string, isValue: boolean): boolean {
        const isOfType = this.reflection.isSubtype(description.type, type);
        const isAttributeValue = isValue && description.type === AttributeDefinition.$type;

        return isOfType && !isAttributeValue;
    }

    /**
     * @returns The names of the attributes with their types, e.g. `'stl-problem'.signals`, before the other names.
     *   Only the module of the document is searched relatively, not the type around the annotation, so that the name
     *   of an attribute alone does not link.
     */
    private attributeScope(names: KnownNames, document: LangiumDocument, outer: Scope): Scope {
        const module = qualifiedNameOf(document.parseResult.value);
        const namespaces = module === undefined ? [] : [module];
        const attributes = new QualifiedNameScope(
            names, namespaces, description => description.type === AttributeDefinition.$type);

        return new NestedScope(attributes, outer);
    }

    /**
     * @returns The names of the document and of the modules that it imports.
     */
    private collectKnownNames(document: LangiumDocument): KnownNames {
        const root = document.parseResult.value;
        const imports = isModule(root) ? root.imports : [];
        const documentUri = document.uri.toString();
        const importedUris = imports.map(importStatement => this.importedUriOf(importStatement))
                                    .filter((uri): uri is string => uri !== undefined && uri !== documentUri);
        const importedDocuments = new Set(importedUris);
        const own = document.localSymbols?.getStream(root) ?? stream<AstNodeDescription>([]);
        const imported = this.indexManager.allElements(undefined, importedDocuments);
        const ownByName = own.map(byName);
        const allByName = own.concat(imported)
                             .map(byName);

        return {
            own: new MultiMap(ownByName),
            all: new MultiMap(allByName),
            imports: imports.map(importStatement => importStatement.importedNamespace)
                            .filter(name => !!name)
        };
    }

    /**
     * @param context The reference. Without a syntax tree, e.g. in completion, it can name the cross
     *   reference of the grammar, see {@link CrossReferenceInfo}.
     * @returns The names that the reference can name: the attributes after `self` or another
     *   attribute and in an instance, otherwise the names of the type that the reference finds.
     */
    getScope(context: CrossReferenceInfo): Scope {
        const { container, property } = context;
        if(isAttributeReference(container) && property === 'attribute') {
            const attributes = attributesAfter(container);

            return this.scopeOf(attributes);
        }

        if(isAttribute(container) && property === 'definition') {
            const instance = container.$container;
            const type = isInstance(instance) ? instance.definition?.ref : undefined;
            const attributes = attributesOf(type);

            return this.scopeOf(attributes);
        }

        const type = this.targetTypeOf(context);
        const isValue = type === ValueDefinition.$type;
        const accepts = (description: AstNodeDescription) => this.accepts(description, type, isValue);
        const document = AstUtils.getDocument(container);
        const key = document.uri.toString();
        const names = this.knownNames.get(key, () => this.collectKnownNames(document));
        const namespaces = namespacesAround(container);
        const scope = new QualifiedNameScope(names, namespaces, accepts);
        if(!isValue) {
            return scope;
        }

        const values = this.valueScope(container, scope);
        const annotation = annotationAround(container);
        const isAttributeName = annotation !== undefined && namesAttributes(annotation);

        return isAttributeName ? this.attributeScope(names, document, values) : values;
    }

    /**
     * @returns The URI of the document of the file that the import names, or `undefined` if the
     *   file was not found.
     */
    private importedUriOf(importStatement: Import): string | undefined {
        const imported = this.importedModules.documentOf(importStatement);

        return imported?.uri.toString();
    }

    /**
     * @returns The scope of the named nodes by their names.
     */
    private scopeOf(nodes: NamedNode[], outer?: Scope): Scope {
        const descriptions = nodes.filter(node => !!node.name)
                                  .map(node => this.descriptions.createDescription(node, node.name));
        if(descriptions.length === 0 && outer === undefined) {
            return EMPTY_SCOPE;
        }

        const elements = stream(descriptions);

        return new StreamScope(elements, outer);
    }

    /**
     * @returns The type that the reference finds, as the grammar says, e.g. `EnumDefinition` for
     *   `of enum 'x'`. The metamodel has more general types there. A reference `data '…'` or
     *   `instance '…'` finds data of a DDL (`DataDescription`), and `instance '…'` only structured
     *   data. The grammars name base data for `data '…'`, so the scope widens
     *   it here. Without the syntax tree and the cross reference of the grammar, the rule of the
     *   reference is unknown, and it finds every data of a DDL.
     */
    private targetTypeOf(context: CrossReferenceInfo): string {
        const grammarType = grammarTypeOf(context);
        const isDataReference = isTypeDefinitionReference(context.container) && context.property === 'definition';
        if(isDataReference) {
            const isInstanceReference = grammarType === StructuredDataDescription.$type;

            return isInstanceReference ? StructuredDataDescription.$type : DataDescription.$type;
        }

        return grammarType ?? this.reflection.getReferenceType(context);
    }

    /**
     * @returns The scope of a value: from the inside out, the loop variables and the attributes of
     *   an annotated type around the container, then the scope of the names.
     */
    private valueScope(container: AstNode, names: Scope): Scope {
        const known: NamedNode[][] = [];
        for(let node: AstNode | undefined = container; node !== undefined; node = node.$container) {
            const values = valuesKnownIn(node);
            known.push(values);
        }

        return known.reduceRight((outer, values) => values.length === 0 ? outer : this.scopeOf(values, outer), names);
    }
}

/**
 * Finds a name in the inner scope and, if that has none, in the outer one.
 */
class NestedScope implements Scope {
    constructor(private readonly inner: Scope, private readonly outer: Scope) {
    }

    getAllElements(): Stream<AstNodeDescription> {
        const outer = this.outer.getAllElements();

        return this.inner.getAllElements()
                         .concat(outer);
    }

    getElement(name: string): AstNodeDescription | undefined {
        return this.inner.getElement(name) ?? this.outer.getElement(name);
    }

    getElements(name: string): Stream<AstNodeDescription> {
        const inner = this.inner.getElements(name);

        return inner.isEmpty() ? this.outer.getElements(name) : inner;
    }
}

/**
 * Finds a name, from the inside out: relative to the named containers around the reference in
 *   the document, relative to the imported modules, and by its full name. A name that is relative
 *   to two imported modules and names different nodes is not found relative to them.
 */
class QualifiedNameScope implements Scope {
    constructor(private readonly names: KnownNames,
                private readonly namespaces: string[],
                private readonly accepts: (description: AstNodeDescription) => boolean) {
    }

    /**
     * @returns The accepted nodes of the full name.
     */
    private find(names: MultiMap<string, AstNodeDescription>, name: string): AstNodeDescription[] {
        return names.get(name)
                    .filter(this.accepts);
    }

    /**
     * @returns The nodes that the name relative to the imported modules names, none if they are
     *   two different nodes with different full names.
     */
    private findImported(name: string): AstNodeDescription[] {
        const found: AstNodeDescription[] = [];
        for(const imported of this.names.imports) {
            for(const description of this.find(this.names.all, `${imported}.${name}`)) {
                const first = found[0];
                const isOtherNode = first !== undefined
                                    && first.name !== description.name
                                    && !isSameNode(first, description);
                if(isOtherNode) {
                    return [];
                }

                found.push(description);
            }
        }

        return found;
    }

    /**
     * @returns The names of the scope: the names relative to the named containers, relative to
     *   the imported modules, and the full names.
     */
    getAllElements(): Stream<AstNodeDescription> {
        const local = this.relativeNames(this.names.own, this.namespaces);
        const imported = this.relativeNames(this.names.all, this.names.imports);
        const qualified = this.names.all.values()
                                        .filter(this.accepts);

        return local.concat(imported)
                    .concat(qualified);
    }

    /**
     * @returns The first node that the name names, or `undefined` if it names none.
     */
    getElement(name: string): AstNodeDescription | undefined {
        return this.getElements(name).head();
    }

    /**
     * @returns The nodes that the name names, from the inside out: relative to the named containers,
     *   relative to the imported modules, then by the full name.
     */
    getElements(name: string): Stream<AstNodeDescription> {
        for(const namespace of this.namespaces) {
            const local = this.find(this.names.own, `${namespace}.${name}`);
            if(local.length > 0) {
                return stream(local).map(description => ({ ...description, name }));
            }
        }

        const imported = this.findImported(name);
        if(imported.length > 0) {
            return stream(imported).map(description => ({ ...description, name }));
        }

        const qualified = this.find(this.names.all, name);

        return stream(qualified);
    }

    /**
     * @returns The names relative to the prefixes, e.g. `pi` for `de.evoal.core.math.pi` and the
     *   prefix `de.evoal.core.math`.
     */
    private relativeNames(names: MultiMap<string, AstNodeDescription>,
                          prefixes: string[]): Stream<AstNodeDescription> {
        return names.values()
                    .filter(this.accepts)
                    .flatMap(description => relativeDescriptions(description, prefixes));
    }
}

/**
 * @returns The annotation that the node is or is in, e.g. `@OneOf { … }` for its expression.
 */
function annotationAround(node: AstNode): AstNode | undefined {
    let annotation: AstNode | undefined = node;
    while(annotation !== undefined && !isAnnotation(annotation)) {
        annotation = annotation.$container;
    }

    return annotation;
}

/**
 * @returns The description of the node by its name relative to each prefix of its full name, e.g.
 *   `pi` for `de.evoal.core.math.pi` and the prefix `de.evoal.core.math`.
 */
function relativeDescriptions(description: AstNodeDescription, prefixes: string[]): AstNodeDescription[] {
    return prefixes.filter(prefix => description.name.startsWith(`${prefix}.`))
                   .map(prefix => ({ ...description, name: description.name.substring(prefix.length + 1) }));
}

/**
 * @returns The description as an entry of a map by its name.
 */
function byName(description: AstNodeDescription): [string, AstNodeDescription] {
    return [description.name, description];
}

/**
 * @returns The type that the grammar names for the reference, e.g. `EnumDefinition` for
 *   `of enum 'x'`, or `undefined` if the reference has neither a syntax tree nor a cross reference
 *   of the grammar.
 */
function grammarTypeOf(context: CrossReferenceInfo): string | undefined {
    const grammarSource = context.reference.$refNode?.grammarSource;
    const crossReference = grammarSource === undefined
                           ? context.crossReference
                           : AstUtils.getContainerOfType(grammarSource, GrammarAST.isCrossReference);

    return crossReference?.type.ref?.name;
}

/**
 * @returns Whether the descriptions describe the same node.
 */
export function isSameNode(first: AstNodeDescription, second: AstNodeDescription): boolean {
    const firstUri = first.documentUri.toString();
    const secondUri = second.documentUri.toString();

    return firstUri === secondUri && first.path === second.path;
}

/**
 * @returns The full names of the node and of its containers that have one, from the inside out.
 */
function namespacesAround(node: AstNode): string[] {
    const namespaces: string[] = [];
    for(let current: AstNode | undefined = node; current !== undefined; current = current.$container) {
        const name = qualifiedNameOf(current);
        if(name !== undefined) {
            namespaces.push(name);
        }
    }

    return namespaces;
}

/**
 * @returns The values that are known in the node besides the names: the variable of the loop
 *   whose body it is, or the attributes of the type that it annotates. A loop that lacks its
 *   variable after a syntax error adds none.
 */
function valuesKnownIn(node: AstNode): NamedNode[] {
    const container = node.$container;
    if(isForStatement(container) && node.$containerProperty === 'body') {
        const variable = container.var as NamedNode | undefined;

        return variable === undefined ? [] : [variable];
    }

    if(isAnnotation(node) && isClassDefinition(container)) {
        return attributesOf(container);
    }

    return [];
}

/**
 * @returns The attributes that the name after the dot can name: after `self` those of the
 *   annotated type, or of the type with the annotated attribute in an annotation that names attributes,
 *   after another attribute those of the type of its objects.
 */
function attributesAfter(reference: AttributeReference): AttributeDefinition[] {
    if(reference.target !== undefined) {
        const type = reference.target.attribute?.ref?.type;
        const classDefinition = isClassDefinitionReference(type) ? type.definition?.ref : undefined;

        return attributesOf(classDefinition);
    }

    const annotation = annotationAround(reference);
    const annotated = annotation?.$container;
    const isOnAttribute = annotation !== undefined && isAttributeDefinition(annotated) && namesAttributes(annotation);
    const type = isOnAttribute ? annotated.$container : annotated;
    const annotatedType = isClassDefinition(type) ? type : undefined;

    return attributesOf(annotatedType);
}

/**
 * @returns Whether the node is an annotation, e.g. `@LowerBoundary { … }` on a type.
 */
export function isAnnotation(node: AstNode): boolean {
    return isConstrained(node.$container) && node.$containerProperty === 'constraints';
}

/**
 * @returns The attributes of the type and of its supertypes, its own first.
 */
export function attributesOf(type: ClassDefinition | undefined): AttributeDefinition[] {
    return supertypesOf(type).flatMap(current => current.attributes);
}

/**
 * @returns The type and its supertypes, as far as they link, each once.
 */
export function supertypesOf(type: ClassDefinition | undefined): ClassDefinition[] {
    const types = new Set<ClassDefinition>();
    for(let current = type; current !== undefined && !types.has(current); current = current.superType?.ref) {
        types.add(current);
    }

    return [...types];
}
