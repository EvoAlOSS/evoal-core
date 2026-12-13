import {
    AstUtils,
    CstUtils,
    GrammarUtils,
    isLeafCstNode,
    type AstNode,
    type LangiumCoreServices,
    type LeafCstNode,
    type ValidationAcceptor,
    type ValidationChecks
} from 'langium';

import type {
    AttributeDefinition,
    ClassDefinition,
    EnumDefinition,
    EvoalAstType,
    Import,
    Instance,
    IntegerLiteral,
    Module,
    NumberLiteral
} from './generated/ast.js';
import { IMPORT_EXTENSIONS, pathOf, type ImportedModules } from './imports.js';
import { MICRO_SIGN, SI_PREFIXES } from './interpreter/si-prefixes.js';
import { LARGEST_INT } from './interpreter/values.js';
import { attributesOf } from './scope-provider.js';

/**
 * The languages that a file can import, by the id of its language: a DL file imports definitions,
 *   a DDL, MLL or generator file also data, and an OL file also optimisation problems.
 */
const IMPORTABLE_LANGUAGES: ReadonlyMap<string, readonly string[]> = new Map([
    ['evoal-definition-language', ['definitions']],
    ['evoal-data-description-language', ['definitions', 'data']],
    ['evoal-generator-language', ['definitions', 'data']],
    ['evoal-machine-learning-language', ['definitions', 'data']],
    ['evoal-optimisation-language', ['definitions', 'data', 'optimisation']]
]);

/**
 * An escape in a string. The first group is an escape that Java knows: `\b`, `\t`, `\n`, `\f`, `\r`,
 *   `\"`, `\'`, `\\` or `\u` with four hexadecimal digits. The second group is any other escape.
 */
const ESCAPE = /\\(u[0-9a-fA-F]{4}|[btnfr"'\\])|\\(u[0-9a-fA-F]{0,3}|[\s\S]?)/g;

/**
 * The checks of a language. They report what Xtext reports while parsing (SI prefixes, the size of
 *   integers and the escapes in strings), a module name that does not match the file, imports whose
 *   language or file is unknown, and mistakes in the definitions of types and in instances.
 */
export class EvoalValidator {
    /** The extension of the files of the language, e.g. `.dl`. */
    private readonly fileExtension: string;

    /** The languages that a file of the language can import. */
    private readonly importableLanguages: readonly string[];

    /**
     * @param services The services of the language.
     * @param importedModules The modules that the documents import.
     */
    constructor(services: LangiumCoreServices, private readonly importedModules: ImportedModules) {
        const metaData = services.LanguageMetaData;
        this.fileExtension = metaData.fileExtensions[0] ?? '';
        this.importableLanguages = IMPORTABLE_LANGUAGES.get(metaData.languageId) ?? [];
    }

    /**
     * Reports each attribute that gets more than one value in the instance, once, at its second value.
     */
    checkAttributesAreAssignedOnce(instance: Instance, accept: ValidationAcceptor): void {
        const assigned = new Set<AttributeDefinition>();
        const reported = new Set<AttributeDefinition>();
        for(const attribute of instance.attributes) {
            const definition = attribute.definition?.ref;
            if(definition === undefined) {
                continue;
            }

            const isRepeated = assigned.has(definition) && !reported.has(definition);
            if(isRepeated) {
                accept('error', `Attribute '${definition.name}' is defined multiple times.`,
                       { node: attribute, property: 'definition' });
                reported.add(definition);
            }

            assigned.add(definition);
        }
    }

    /**
     * Reports an attribute that the type defines twice or that a supertype defines already. The
     *   supertypes are not compared if they inherit from each other, since the type would inherit its
     *   own attributes then: {@link checkInheritanceIsAcyclic} reports the cycle.
     */
    checkAttributesAreUnique(type: ClassDefinition, accept: ValidationAcceptor): void {
        const supertypes = hasCyclicSupertypes(type) ? [] : attributesOf(type.superType?.ref);
        const inherited = new Set(supertypes.map(attribute => attribute.name));
        const own = new Set<string | undefined>();
        for(const attribute of type.attributes.filter(attribute => attribute.name !== undefined)) {
            if(inherited.has(attribute.name)) {
                accept('error',
                       `The attribute '${attribute.name}' of '${type.name}' is defined in a supertype already.`,
                       { node: attribute, property: 'name' });
            } else if(own.has(attribute.name)) {
                accept('error', `The attribute '${attribute.name}' is defined twice in '${type.name}'.`,
                       { node: attribute, property: 'name' });
            }

            own.add(attribute.name);
        }
    }

    /**
     * Reports an enum literal that the enum defines twice.
     */
    checkEnumLiteralsAreUnique(definition: EnumDefinition, accept: ValidationAcceptor): void {
        const names = new Set<string | undefined>();
        for(const literal of definition.literals.filter(literal => literal.name !== undefined)) {
            if(names.has(literal.name)) {
                accept('error', `The literal '${literal.name}' is defined twice in '${definition.name}'.`,
                       { node: literal, property: 'name' });
            }

            names.add(literal.name);
        }
    }

    /**
     * Reports an import whose language is unknown or cannot be imported by a file of the language, or
     *   whose file is not found.
     */
    checkImport(importStatement: Import, accept: ValidationAcceptor): void {
        const language = importStatement.language;
        const module = importStatement.importedNamespace;
        if(language === undefined || module === undefined) {
            // an unfinished import, whose syntax error the parser reports
            return;
        }

        if(!IMPORT_EXTENSIONS.has(language)) {
            const known = quoted([...IMPORT_EXTENSIONS.keys()].toSorted());
            accept('error', `Unknown language '${language}' in the import of '${module}'. Known languages: ${known}.`,
                   { node: importStatement, property: 'language' });

            return;
        }

        if(!this.importableLanguages.includes(language)) {
            const importable = quoted(this.importableLanguages);
            accept('error', `A ${this.fileExtension} file cannot import '${language}', only ${importable}.`,
                   { node: importStatement, property: 'language' });

            return;
        }

        const imported = this.importedModules.documentOf(importStatement);
        if(imported === undefined) {
            const path = pathOf(importStatement);
            accept('error', `The module '${module}' is not found: the search path has no file ${path}.`,
                   { node: importStatement, property: 'importedNamespace' });
        }
    }

    /**
     * Reports a type that inherits from itself, directly or through its supertypes.
     */
    checkInheritanceIsAcyclic(type: ClassDefinition, accept: ValidationAcceptor): void {
        const chain = [type.name];
        const visited = new Set<ClassDefinition>();
        for(let current = type.superType?.ref; current !== undefined; current = current.superType?.ref) {
            chain.push(current.name);
            if(current === type) {
                accept('error', `The type '${type.name}' inherits from itself: ${chain.join(' extends ')}.`,
                       { node: type, property: 'superType' });

                return;
            }

            if(visited.has(current)) {
                // a cycle of the supertypes, which they report
                return;
            }

            visited.add(current);
        }
    }

    /**
     * Reports an instance of an abstract type.
     */
    checkInstanceIsOfConcreteType(instance: Instance, accept: ValidationAcceptor): void {
        const type = instance.definition?.ref;
        if(type?.abstract) {
            accept('error', `The type '${type.name}' is abstract and has no instances.`,
                   { node: instance, property: 'definition' });
        }
    }

    /**
     * Reports an integer that is larger than an `int` of Java, as Xtext does.
     */
    checkIntegerSize(literal: IntegerLiteral, accept: ValidationAcceptor): void {
        const node = GrammarUtils.findNodeForProperty(literal.$cstNode, 'literal');
        const text = node?.text ?? String(literal.literal);
        if(Number(text) > LARGEST_INT) {
            accept('error', `The integer ${text} is too large. The largest integer is ${LARGEST_INT}.`,
                   { node: literal, property: 'literal' });
        }
    }

    /**
     * Reports an optional attribute with a default value, which the attribute gets when no value is
     *   given.
     */
    checkOptionalAttributeHasNoDefault(attribute: AttributeDefinition, accept: ValidationAcceptor): void {
        if(attribute.optional && attribute.initialisation !== undefined) {
            accept('warning',
                   `The optional attribute '${attribute.name}' has a default value, which is used when no value `
                   + 'is given.',
                   { node: attribute, property: 'optional' });
        }
    }

    /**
     * Reports each attribute of the type of the instance that needs a value and has none: it is
     *   neither optional nor has it a default value. Inherited attributes count.
     */
    checkRequiredAttributes(instance: Instance, accept: ValidationAcceptor): void {
        const type = instance.definition?.ref;
        if(type === undefined) {
            return;
        }

        const given = new Set(instance.attributes.map(attribute => attribute.definition?.ref));
        const missing = attributesOf(type).filter(attribute => !attribute.optional)
                                          .filter(attribute => attribute.initialisation === undefined)
                                          .filter(attribute => !given.has(attribute));
        for(const attribute of missing) {
            accept('error', `The attribute '${attribute.name}' of '${type.name}' needs a value.`,
                   { node: instance, property: 'definition' });
        }
    }

    /**
     * Reports a name after a number that is no SI prefix, with the message of Xtext.
     */
    checkSiPrefix(literal: NumberLiteral, accept: ValidationAcceptor): void {
        const prefix = literal.prefix;
        if(prefix === undefined || SI_PREFIXES.has(prefix)) {
            return;
        }

        const allowed = [...SI_PREFIXES.keys()].map(symbol => symbol === MICRO_SIGN ? `${MICRO_SIGN} (or μ)` : symbol)
                                               .join(', ');
        accept('error', `Unknown SI prefix '${prefix}'. Allowed: ${allowed}. Is a ';' missing before '${prefix}'?`,
               { node: literal, property: 'prefix' });
    }

    /**
     * Reports a module whose name does not match the path of its file, with the message of Xtext. As in
     *   Xtext, the path has to end with the name: the module `example` can be in `gp-example.ol`.
     */
    checkModuleName(module: Module, accept: ValidationAcceptor): void {
        if(module.name === undefined) {
            // an unfinished module, whose syntax error the parser reports
            return;
        }

        const folders = module.name.replaceAll('.', '/');
        const expected = `${folders}${this.fileExtension}`;
        const document = AstUtils.getDocument(module);
        if(!document.uri.path.endsWith(expected)) {
            accept('error', `The filename is expected to be '${expected}'.`, { node: module, property: 'name' });
        }
    }

    /**
     * Reports each escape in the strings of the document that Java does not know, e.g. `\q` or
     *   `\u12`, as Xtext does. Names in single quotes are not checked, as in Xtext.
     *
     * @param root The root of the document.
     */
    checkStringEscapes(root: AstNode, accept: ValidationAcceptor): void {
        const cst = root.$cstNode;
        if(cst === undefined) {
            return;
        }

        const strings = CstUtils.streamCst(cst)
                                .filter(isLeafCstNode)
                                .filter(leaf => leaf.tokenType.name === 'STRING');
        for(const leaf of strings) {
            for(const match of leaf.text.matchAll(ESCAPE)) {
                const unknown = match[2];
                if(unknown !== undefined) {
                    const range = rangeOf(leaf, match.index, match[0].length);
                    accept('error',
                           `Unknown escape '\\${unknown}' in a string. Known are \\b, \\t, \\n, \\f, \\r, `
                           + `\\", \\', \\\\ and \\u with four hexadecimal digits.`,
                           { node: leaf.astNode, range });
                }
            }
        }
    }
}

/**
 * Registers the checks of the validator with the language.
 *
 * @param services The services of the language.
 * @param validator The validator of the language.
 */
export function registerValidationChecks(services: LangiumCoreServices, validator: EvoalValidator): void {
    const checks: ValidationChecks<EvoalAstType> = {
        AttributeDefinition: validator.checkOptionalAttributeHasNoDefault,
        ClassDefinition: [validator.checkAttributesAreUnique, validator.checkInheritanceIsAcyclic],
        EnumDefinition: validator.checkEnumLiteralsAreUnique,
        Import: validator.checkImport,
        Instance: [
            validator.checkAttributesAreAssignedOnce,
            validator.checkInstanceIsOfConcreteType,
            validator.checkRequiredAttributes
        ],
        IntegerLiteral: validator.checkIntegerSize,
        Module: validator.checkModuleName,
        NumberLiteral: validator.checkSiPrefix
    };
    const registry = services.validation.ValidationRegistry;
    registry.register(checks, validator);
    registry.registerAfterDocument(validator.checkStringEscapes, validator);
}

/**
 * @returns Whether the chain of the supertypes of the type has a cycle, through the type or not.
 */
function hasCyclicSupertypes(type: ClassDefinition): boolean {
    const visited = new Set<ClassDefinition>([type]);
    for(let current = type.superType?.ref; current !== undefined; current = current.superType?.ref) {
        if(visited.has(current)) {
            return true;
        }

        visited.add(current);
    }

    return false;
}

/**
 * @returns The names in single quotes, separated by commas, e.g. `'data', 'definitions'`.
 */
function quoted(names: readonly string[]): string {
    return names.map(name => `'${name}'`)
                .join(', ');
}

/**
 * @returns The range of the characters of the leaf from the offset in its text on, e.g. of an
 *   escape. A string can span lines.
 */
function rangeOf(leaf: LeafCstNode, offset: number, length: number): LeafCstNode['range'] {
    const textDocument = AstUtils.getDocument(leaf.astNode).textDocument;
    const start = leaf.offset + offset;

    return {
        start: textDocument.positionAt(start),
        end: textDocument.positionAt(start + length)
    };
}
