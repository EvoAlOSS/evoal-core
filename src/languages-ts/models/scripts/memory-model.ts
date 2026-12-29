/**
 * Generates the TypeScript types and the schema constants of the memory model from its four JSON schemas
 *   (`de/evoal/optimisation/schemas/memory-model` of `de.evoal.optimisation.api`). `scripts/generate.ts`
 *   writes the result into `src/generated/memory-model/`.
 *
 * The generator knows the keywords of draft 2020-12 that give a value its shape: `$ref`, `$defs`, `type`,
 *   `properties`, `required`, `additionalProperties`, `items`, `const`, `enum`, `oneOf` and `anyOf`. It
 *   resolves a `$ref` only to the four schemas, by their `$id`, and never uses the network. Each `$defs`
 *   entry, the object schema of each file and each schema with a `title` become a named type: the `title`
 *   in UpperCamelCase, otherwise the name of the `$defs` entry. A `description` becomes TSDoc, and so do
 *   the rules of `if`, `then`, `else` and `dependentRequired`, whose properties stay optional. A keyword
 *   that only validates or annotates, e.g. `pattern`, `minimum` or `propertyNames`, is left out, also an
 *   unknown one. A keyword that changes the shape in a way that the generator cannot type, e.g.
 *   `patternProperties`, stops it with an error that names the keyword and the place. So do a rule that
 *   names only properties that its object does not declare, and a type name that is not an identifier,
 *   that `src/memory-model/format.ts` exports or that another type has.
 */
import { readFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

/** A JSON value. */
export type Json = null | boolean | number | string | Json[] | { [key: string]: Json };

/** A JSON object, e.g. a schema that is not `true` or `false`. */
type JsonObject = { [key: string]: Json };

/** A schema file: its key in `SCHEMAS`, its file name and its content. */
export interface SchemaFile {
    readonly key: string;
    readonly fileName: string;
    readonly schema: Json;
}

/** The content of the generated files by their names. */
export interface GeneratedFiles {
    readonly 'types.ts': string;
    readonly 'schemas.ts': string;
    readonly 'index.ts': string;
}

/** This script. */
const SCRIPT_FILE = fileURLToPath(import.meta.url);

/** The folder of this script. */
const SCRIPT_FOLDER = dirname(SCRIPT_FILE);

/** The folder of the JSON schemas of the memory model in `de.evoal.optimisation.api`. */
export const SCHEMA_FOLDER = join(SCRIPT_FOLDER, '../../../evoal/plugins',
                                  'de.evoal.optimisation.api/src/main/resources/de/evoal/optimisation/schemas',
                                  'memory-model');

/** The hand-written names of the format, which the subpath exports next to the generated types. */
export const FORMAT_FILE = join(SCRIPT_FOLDER, '../src/memory-model/format.ts');

/** The schema files of the memory model with their keys in `SCHEMAS`, in this order. */
export const SCHEMA_FILES: readonly { readonly key: string, readonly fileName: string }[] = [
    { key: 'common', fileName: 'common.schema.json' },
    { key: 'executionInformation', fileName: 'execution-information.schema.json' },
    { key: 'iteration', fileName: 'iteration.schema.json' },
    { key: 'executionFinished', fileName: 'execution-finished.schema.json' }
];

/** The keywords that change the shape of a value in a way that the generator cannot type. */
const UNSUPPORTED = ['patternProperties', 'prefixItems', 'contains', 'unevaluatedProperties', 'unevaluatedItems',
                     'dependentSchemas', '$dynamicRef', '$recursiveRef', '$dynamicAnchor', '$anchor'];

/** The keywords that the generator turns into a type. */
const SHAPES = ['$ref', 'type', 'properties', 'additionalProperties', 'items', 'const', 'enum', 'oneOf', 'anyOf'];

/** An exported declaration of a TypeScript source and its name. */
const EXPORTED_DECLARATION = /^export (?:const|let|function|type|interface|class|enum) ([A-Za-z_$][\w$]*)/gm;

/** A name that TypeScript accepts as an identifier. */
const IDENTIFIER = /^[A-Za-z_$][A-Za-z0-9_$]*$/;

const HEADER = '// Written by scripts/generate.ts from the JSON schemas of the memory model. Do not edit.';

/** A place in the schemas: the file and the JSON pointer. */
interface Place {
    readonly file: SchemaFile;
    readonly pointer: string;
}

/** A named type: its name, its schema and the place of the schema. */
interface Named {
    readonly name: string;
    readonly schema: JsonObject;
    readonly place: Place;
}

/** A rule of an object schema, e.g. of `if` and `then`, in words, and the properties that it names. */
interface Rule {
    readonly text: string;
    readonly properties: readonly string[];
}

/**
 * @param folder The folder of the schemas.
 * @returns The four schema files of the memory model in the folder.
 */
export function readSchemaFiles(folder: string = SCHEMA_FOLDER): SchemaFile[] {
    return SCHEMA_FILES.map(({ key, fileName }) => {
        const path = join(folder, fileName);
        const text = readFileSync(path, 'utf-8');
        const schema = JSON.parse(text) as Json;

        return { key, fileName, schema };
    });
}

/**
 * @param file The file of the hand-written names of the format.
 * @returns The names that the file exports.
 */
export function readFormatNames(file: string = FORMAT_FILE): string[] {
    const source = readFileSync(file, 'utf-8');

    return exportedNamesOf(source);
}

/**
 * @param source A TypeScript source that exports its names in their declarations, as `format.ts` does.
 * @returns The names of the exported constants, functions, types, interfaces, classes and enums, e.g.
 *   `FOLDER_NAME` or `EvaluationPosition`.
 */
export function exportedNamesOf(source: string): string[] {
    const declarations = source.matchAll(EXPORTED_DECLARATION);

    return [...declarations].map(declaration => declaration[1]);
}

/**
 * @param files The four schema files.
 * @param formatNames The names that `format.ts` exports, which no generated type may have.
 * @returns The files `types.ts`, `schemas.ts` and `index.ts` of `src/generated/memory-model/`.
 * @throws Error If a schema has a keyword that the generator cannot type, a `$ref` that names none of
 *   the schemas, a rule that names only properties that its object does not declare, or a type name
 *   that is not an identifier, that `format.ts` exports or that another type has.
 */
export function generateMemoryModel(files: readonly SchemaFile[],
                                    formatNames: readonly string[] = readFormatNames()): GeneratedFiles {
    const generator = new TypeGenerator(files, formatNames);
    const index = [HEADER, '', "export * from './schemas.js';", "export type * from './types.js';", ''];

    return {
        'types.ts': generator.types(),
        'schemas.ts': schemasOf(files),
        'index.ts': index.join('\n')
    };
}

/**
 * @param title A title or the name of a `$defs` entry, e.g. `Model object`, `Reproducibility note` or
 *   `featureName`.
 * @returns The name of its type in UpperCamelCase, e.g. `ModelObject`, `ReproducibilityNote` or
 *   `FeatureName`.
 */
export function typeNameOf(title: string): string {
    return title.split(/[^A-Za-z0-9]+/)
                .filter(word => word.length > 0)
                .map(word => word[0].toUpperCase() + word.substring(1))
                .join('');
}

/** @returns The content of `schemas.ts`: `SCHEMAS` and `FORMAT_VERSION`. */
function schemasOf(files: readonly SchemaFile[]): string {
    const entries = files.map(file => {
        const schema = JSON.stringify(file.schema, null, 4).replaceAll('\n', '\n    ');

        return `    ${file.key}: ${schema}`;
    });

    return [
        HEADER,
        '',
        '/**',
        ' * The JSON schemas (draft 2020-12) of the memory model files, for a validator: `common` with the shared',
        ' *   definitions, `executionInformation` of `execution-information.json`, `iteration` of',
        ' *   `iteration-<number>.json` and `executionFinished` of `execution-finished.json`. They refer to each other',
        ' *   by their `$id`, so a validator needs all four.',
        ' */',
        'export const SCHEMAS = {',
        entries.join(',\n'),
        '} as const;',
        '',
        '/**',
        ' * The version of the memory model format, the EvoAl release that defined it: `$defs/formatVersion` of',
        ' *   the common schema, the value of `formatVersion` in every file.',
        ' */',
        'export const FORMAT_VERSION = SCHEMAS.common.$defs.formatVersion.const;',
        ''
    ].join('\n');
}

/** @returns Whether the value is a JSON object. */
function isObject(value: Json | undefined): value is JsonObject {
    return typeof value === 'object' && value !== null && !Array.isArray(value);
}

/**
 * @returns The value as a TypeScript literal, a string in single quotes with its backslashes, quotes and
 *   control characters escaped.
 */
function literalOf(value: Json): string {
    if(typeof value === 'string') {
        const escaped = [...value].map(escapeOf)
                                  .join('');

        return `'${escaped}'`;
    }

    return JSON.stringify(value);
}

/**
 * @returns The character as it stands in a string literal in single quotes: a backslash or a quote with a
 *   backslash, a control character or a line separator as a Unicode escape, every other character as it is.
 */
function escapeOf(character: string): string {
    if(character === '\\' || character === "'") {
        return `\\${character}`;
    }

    const code = character.charCodeAt(0);
    const isControl = code < 0x20 || code === 0x7f;
    const isLineSeparator = code === 0x2028 || code === 0x2029;
    if(isControl || isLineSeparator) {
        const hexadecimal = code.toString(16)
                                .padStart(4, '0');

        return `\\u${hexadecimal}`;
    }

    return character;
}

/** @returns The name of a property, in quotes if it is not an identifier. */
function propertyNameOf(name: string): string {
    const isIdentifier = IDENTIFIER.test(name);

    return isIdentifier ? name : literalOf(name);
}

/** @returns The place below the place, with the tokens appended to its JSON pointer. */
function child(place: Place, ...tokens: (string | number)[]): Place {
    const escaped = tokens.map(token => String(token).replaceAll('~', '~0')
                                                     .replaceAll('/', '~1'));

    return { file: place.file, pointer: [place.pointer, ...escaped].join('/') };
}

/** @returns The place as text, e.g. `common.schema.json#/$defs/value`. */
function textOf(place: Place): string {
    return `${place.file.fileName}#${place.pointer}`;
}

/** @returns The names in backquotes, joined by "and". */
function namesOf(names: readonly string[]): string {
    return names.map(name => `\`${name}\``)
                .join(' and ');
}

/** Writes the types of the schema files. */
class TypeGenerator {
    /** The schema files. */
    private readonly files: readonly SchemaFile[];

    /** The named types by their schema. */
    private readonly names = new Map<JsonObject, Named>();

    /** The named types in the order of their declaration. */
    private readonly declarations: Named[] = [];

    /** The names that `format.ts` exports, which no generated type may have. */
    private readonly formatNames: readonly string[];

    /**
     * Collects the named types, first those of the three files of a run, then the shared definitions.
     *
     * @throws Error If a type name is not an identifier, if `format.ts` exports it or if two types get the
     *   same name.
     */
    constructor(files: readonly SchemaFile[], formatNames: readonly string[]) {
        this.files = files;
        this.formatNames = formatNames;
        const runFilesFirst = [...files].sort((first, second) => {
            const isSecondRunFile = isObjectType(second.schema);
            const isFirstRunFile = isObjectType(first.schema);

            return Number(isSecondRunFile) - Number(isFirstRunFile);
        });
        for(const file of runFilesFirst) {
            this.collect(file.schema, { file, pointer: '' }, true);
        }
    }

    /**
     * @returns The content of `types.ts`.
     * @throws Error If a schema has a keyword that the generator cannot type.
     */
    types(): string {
        const declarations = this.declarations.map(named => this.declarationOf(named));

        return [HEADER, '', ...declarations].join('\n');
    }

    /**
     * Collects the named types in and below a schema: the object schema of a file, the `$defs` entries
     *   and the schemas with a `title`.
     */
    private collect(schema: Json, place: Place, isFile = false): void {
        if(!isObject(schema)) {
            return;
        }

        const title = typeof schema.title === 'string' ? schema.title : undefined;
        const isFileType = isFile && isObjectType(schema);
        if(isFileType) {
            this.name(schema, title ?? place.file.key, place);
        } else if(!isFile && title !== undefined) {
            this.name(schema, title, place);
        }

        const definitions = isObject(schema.$defs) ? schema.$defs : {};
        for(const [key, definition] of Object.entries(definitions)) {
            const definitionPlace = child(place, '$defs', key);
            if(isObject(definition)) {
                const definitionTitle = typeof definition.title === 'string' ? definition.title : key;
                this.name(definition, definitionTitle, definitionPlace);
            }

            this.collectBelow(definition, definitionPlace);
        }

        this.collectBelow(schema, place);
    }

    /** Collects the named types in the subschemas of a schema, without its `$defs` and its rules. */
    private collectBelow(schema: Json, place: Place): void {
        if(!isObject(schema)) {
            return;
        }

        for(const [keyword, value] of Object.entries(schema)) {
            if(keyword === 'properties' && isObject(value)) {
                for(const [name, property] of Object.entries(value)) {
                    const propertyPlace = child(place, keyword, name);
                this.collect(property, propertyPlace);
                }
            } else if(['items', 'additionalProperties'].includes(keyword)) {
                const subschemaPlace = child(place, keyword);
                this.collect(value, subschemaPlace);
            } else if(['oneOf', 'anyOf'].includes(keyword) && Array.isArray(value)) {
                value.forEach((alternative, index) => {
                    const alternativePlace = child(place, keyword, index);
                    this.collect(alternative, alternativePlace);
                });
            }
        }
    }

    /**
     * Gives the schema a named type.
     *
     * @throws Error If the type name is not an identifier, if `format.ts` exports it or if another schema
     *   has the same type name.
     */
    private name(schema: JsonObject, title: string, place: Place): void {
        if(this.names.has(schema)) {
            return;
        }

        const name = typeNameOf(title);
        const isIdentifier = IDENTIFIER.test(name);
        if(!isIdentifier) {
            throw new Error(`The schema ${textOf(place)} has the type name "${name}" (of "${title}"), which is not `
                            + 'an identifier of TypeScript: it needs another title.');
        }

        if(this.formatNames.includes(name)) {
            throw new Error(`The schema ${textOf(place)} has the type name ${name}, which `
                            + 'models/src/memory-model/format.ts exports as well: it needs another title.');
        }

        const other = this.declarations.find(named => named.name === name);
        if(other !== undefined) {
            throw new Error(`The schemas ${textOf(other.place)} and ${textOf(place)} both have the type name `
                            + `${name}: one of them needs another title.`);
        }

        const named = { name, schema, place };
        this.names.set(schema, named);
        this.declarations.push(named);
    }

    /** @returns The declaration of a named type with its TSDoc. */
    private declarationOf(named: Named): string {
        const { name, schema, place } = named;
        checkSupported(schema, place);
        // the rules that name properties are in the TSDoc of these properties
        const rules = rulesOf(schema).filter(rule => rule.properties.length === 0)
                                     .map(rule => rule.text);
        const description = descriptionOf(schema);
        const documentation = documentationOf([...description, ...rules], '');
        if(isObjectType(schema)) {
            const object = this.objectOf(schema, place, '');

            return `${documentation}export interface ${name} ${object}\n`;
        }

        const type = this.typeOf(schema, place, '', true);

        return `${documentation}export type ${name} = ${type};\n`;
    }

    /**
     * @param indent The indentation of the line that holds the type.
     * @param isDeclaration Whether the type is that of the declaration of the named type of the schema, so
     *   that it is not referred to by its name.
     * @returns The type of the schema.
     * @throws Error If the schema has a keyword that the generator cannot type.
     */
    private typeOf(schema: Json, place: Place, indent: string, isDeclaration = false): string {
        if(schema === true) {
            return 'unknown';
        }

        if(schema === false) {
            return 'never';
        }

        if(!isObject(schema)) {
            throw new Error(`${textOf(place)} is not a schema.`);
        }

        const named = this.names.get(schema);
        if(named !== undefined && !isDeclaration) {
            return named.name;
        }

        checkSupported(schema, place);
        const hasShape = Object.keys(schema).some(keyword => SHAPES.includes(keyword));
        if(!hasShape) {
            return 'unknown';
        }

        if(typeof schema.$ref === 'string') {
            return this.referenceOf(schema, schema.$ref, place, indent);
        }

        if('const' in schema) {
            return literalOf(schema.const);
        }

        if(Array.isArray(schema.enum)) {
            const literals = schema.enum.map(literalOf);

            return unionOf(literals);
        }

        for(const keyword of ['oneOf', 'anyOf']) {
            const alternatives = schema[keyword];
            if(Array.isArray(alternatives)) {
                const types = alternatives.map((alternative, index) => {
                    const alternativePlace = child(place, keyword, index);

                    return this.typeOf(alternative, alternativePlace, indent);
                });

                return unionOf(types);
            }
        }

        return this.typeOfType(schema, place, indent);
    }

    /** @returns The type of the schema that a `$ref` names. */
    private referenceOf(schema: JsonObject, reference: string, place: Place, indent: string): string {
        const others = Object.keys(schema).filter(keyword => keyword !== '$ref' && SHAPES.includes(keyword));
        if(others.length > 0) {
            throw new Error(`The keyword ${others[0]} next to $ref at ${textOf(place)} cannot be typed by the `
                            + 'generator of the memory model types (scripts/memory-model.ts).');
        }

        const target = this.resolve(reference, place);

        return this.typeOf(target.schema, target.place, indent);
    }

    /** @returns The type of a schema by its keyword `type`. */
    private typeOfType(schema: JsonObject, place: Place, indent: string): string {
        if(Array.isArray(schema.type)) {
            const types = schema.type.map(type => this.typeOfType({ ...schema, type }, place, indent));

            return unionOf(types);
        }

        switch(schema.type) {
            case 'string':
                return 'string';
            case 'number':
            case 'integer':
                return 'number';
            case 'boolean':
                return 'boolean';
            case 'null':
                return 'null';
            case 'array':
                return this.arrayOf(schema, place, indent);
            case 'object':
                return this.objectOf(schema, place, indent);
            case undefined:
                return this.typeOfShape(schema, place, indent);
            default:
                throw new Error(`The type ${JSON.stringify(schema.type)} at ${textOf(place)} is not a type of JSON `
                                + 'Schema.');
        }
    }

    /** @returns The type of a schema without `type`: an object with properties, an array with items or anything. */
    private typeOfShape(schema: JsonObject, place: Place, indent: string): string {
        if(schema.properties !== undefined || schema.additionalProperties !== undefined) {
            return this.objectOf(schema, place, indent);
        }

        if(schema.items !== undefined) {
            return this.arrayOf(schema, place, indent);
        }

        return 'unknown';
    }

    /** @returns The type of an array schema. */
    private arrayOf(schema: JsonObject, place: Place, indent: string): string {
        if(schema.items === undefined) {
            return 'unknown[]';
        }

        const itemsPlace = child(place, 'items');
        const items = this.typeOf(schema.items, itemsPlace, indent);
        const isSimple = /^[A-Za-z0-9_$]+$/.test(items);

        return isSimple ? `${items}[]` : `(${items})[]`;
    }

    /**
     * @returns The type of an object schema in braces: its properties, and an index signature unless
     *   `additionalProperties` is `false`.
     * @throws Error If the schema has both properties and a schema of `additionalProperties`, or a rule
     *   that names only properties that it does not declare.
     */
    private objectOf(schema: JsonObject, place: Place, indent: string): string {
        const properties = isObject(schema.properties) ? schema.properties : {};
        const required = Array.isArray(schema.required) ? schema.required : [];
        const rules = rulesOf(schema);
        checkRulesDeclared(rules, Object.keys(properties), place);
        const inner = indent + '    ';
        const members = Object.entries(properties).map(([name, property]) => {
            const propertyPlace = child(place, 'properties', name);
            const ownRules = rules.filter(rule => rule.properties.includes(name))
                                  .map(rule => rule.text);
            const description = this.propertyDescriptionOf(property);
            const documentation = documentationOf([...description, ...ownRules], inner);
            const optional = required.includes(name) ? '' : '?';
            const type = this.typeOf(property, propertyPlace, inner);

            return `${documentation}${inner}${propertyNameOf(name)}${optional}: ${type};\n`;
        });

        const additional = schema.additionalProperties;
        const isOpen = additional === undefined || additional === true;
        const hasSchemaOfAdditional = additional !== false && !isOpen;
        const hasProperties = members.length > 0;
        if(hasProperties && hasSchemaOfAdditional) {
            throw new Error(`The keyword additionalProperties next to properties at ${textOf(place)} cannot be `
                            + 'typed by the generator of the memory model types (scripts/memory-model.ts).');
        }

        if(additional !== false) {
            const additionalPlace = child(place, 'additionalProperties');
            const value = isOpen ? 'unknown' : this.typeOf(additional, additionalPlace, inner);
            members.push(`${inner}[name: string]: ${value};\n`);
        }

        return `{\n${members.join('')}${indent}}`;
    }

    /**
     * @returns The description of a property, empty if it has none or if the property is a named type,
     *   whose declaration has the description.
     */
    private propertyDescriptionOf(property: Json): string[] {
        const isNamed = isObject(property) && this.names.has(property);

        return isNamed ? [] : descriptionOf(property);
    }

    /**
     * @returns The schema that a `$ref` names, one of the schema files or a part of one, and its place.
     * @throws Error If the `$ref` names none of the schema files, or nothing in one.
     */
    private resolve(reference: string, place: Place): { schema: Json, place: Place } {
        const id = idOf(place.file);
        const base = new URL(id, 'file:///');
        const [address, fragment = ''] = new URL(reference, base).href.split('#');
        const file = this.files.find(candidate => {
            const candidateId = idOf(candidate);

            return new URL(candidateId, 'file:///').href === address;
        });
        if(file === undefined) {
            throw new Error(`The $ref ${reference} at ${textOf(place)} names none of the schemas of the memory `
                            + 'model. The generator resolves only these, never over the network.');
        }

        const pointer = decodeURIComponent(fragment);
        const tokens = pointer.split('/')
                              .slice(1)
                              .map(token => token.replaceAll('~1', '/')
                                                 .replaceAll('~0', '~'));
        let schema: Json | undefined = file.schema;
        for(const token of tokens) {
            schema = isObject(schema) ? schema[token] : undefined;
        }

        if(schema === undefined) {
            throw new Error(`The $ref ${reference} at ${textOf(place)} names nothing in ${file.fileName}.`);
        }

        return { schema, place: { file, pointer } };
    }
}

/** @returns The `$id` of the schema of the file, its file name if it has none. */
function idOf(file: SchemaFile): string {
    const id = isObject(file.schema) ? file.schema.$id : undefined;

    return typeof id === 'string' ? id : file.fileName;
}

/** @returns Whether the schema is that of an object, which becomes an interface. */
function isObjectType(schema: Json): boolean {
    return isObject(schema) && schema.type === 'object';
}

/** @returns The description of the schema, empty if it has none. */
function descriptionOf(schema: Json): string[] {
    const description = isObject(schema) ? schema.description : undefined;

    return typeof description === 'string' ? [description] : [];
}

/**
 * @returns The TSDoc of the paragraphs at the indentation, empty without paragraphs. A paragraph of several
 *   lines gives a line of TSDoc for each.
 */
function documentationOf(paragraphs: readonly string[], indent: string): string {
    if(paragraphs.length === 0) {
        return '';
    }

    const lines = paragraphs.flatMap((paragraph, index) => index === 0 ? [paragraph] : ['', paragraph])
                            .flatMap(paragraph => paragraph.split(/\r?\n/))
                            .map(line => line.trimEnd())
                            .map(line => line.replaceAll('*/', '*\\/'))
                            .map(line => line.length === 0 ? `${indent} *` : `${indent} * ${line}`);

    return `${indent}/**\n${lines.join('\n')}\n${indent} */\n`;
}

/**
 * @throws Error If the schema has a keyword that the generator cannot type: one of `UNSUPPORTED`, `not`
 *   outside of a rule, or `allOf` with other schemas than rules.
 */
function checkSupported(schema: JsonObject, place: Place): void {
    const unsupported = Object.keys(schema).find(keyword => UNSUPPORTED.includes(keyword));
    if(unsupported !== undefined) {
        throw new Error(`The keyword ${unsupported} at ${textOf(place)} cannot be typed by the generator of the `
                        + 'memory model types (scripts/memory-model.ts).');
    }

    const allOf = schema.allOf;
    if(Array.isArray(allOf) && !allOf.every(isConditional)) {
        throw new Error(`The keyword allOf at ${textOf(place)} cannot be typed by the generator of the memory `
                        + 'model types (scripts/memory-model.ts): it knows allOf only with rules (if, then, else).');
    }

    if(schema.not !== undefined) {
        throw new Error(`The keyword not at ${textOf(place)} cannot be typed by the generator of the memory `
                        + 'model types (scripts/memory-model.ts): it knows not only in rules (if, then, else).');
    }
}

/**
 * @throws Error If a rule names properties, but none that the object declares, so that no property could
 *   state it in its TSDoc.
 */
function checkRulesDeclared(rules: readonly Rule[], declared: readonly string[], place: Place): void {
    const undeclared = rules.find(rule => rule.properties.length > 0
                                          && !rule.properties.some(name => declared.includes(name)));
    if(undeclared !== undefined) {
        throw new Error(`A rule (if, then, else or dependentRequired) at ${textOf(place)} names only properties `
                        + `that the object does not declare, ${namesOf(undeclared.properties)}: the generator `
                        + 'states a rule in the TSDoc of its properties.');
    }
}

/** @returns Whether the schema is a conditional rule: `if` with `then` or `else`. */
function isConditional(schema: Json): boolean {
    return isObject(schema) && schema.if !== undefined;
}

/** @returns The union of the types, without duplicates. */
function unionOf(types: readonly string[]): string {
    const distinct = new Set(types);

    return [...distinct].join(' | ');
}

/** @returns The rules of an object schema: `if`, `then` and `else`, also in `allOf`, and `dependentRequired`. */
function rulesOf(schema: JsonObject): Rule[] {
    const allOf = Array.isArray(schema.allOf) ? schema.allOf : [];
    const conditionals = [schema, ...allOf].filter(isObject)
                                           .filter(isConditional)
                                           .map(conditionalOf);
    const dependencies = isObject(schema.dependentRequired) ? schema.dependentRequired : {};
    const dependentRequired = Object.entries(dependencies).map(([name, others]) => {
        const names = Array.isArray(others) ? others.map(String) : [];

        return { text: `If \`${name}\` is present, ${requiredOf(names)}.`, properties: [name, ...names] };
    });

    return [...conditionals, ...dependentRequired];
}

/** @returns The rule of `if`, `then` and `else` of a schema in words. */
function conditionalOf(schema: JsonObject): Rule {
    const condition = sentenceOf(schema.if);
    const consequence = schema.then === undefined ? undefined : sentenceOf(schema.then);
    const alternative = schema.else === undefined ? undefined : sentenceOf(schema.else);
    const then = consequence === undefined ? '' : `, ${consequence.text}`;
    const otherwise = alternative === undefined ? '' : ` Otherwise ${alternative.text}.`;
    const properties = [condition, consequence, alternative].flatMap(part => part?.properties ?? []);

    return { text: `If ${condition.text}${then}.${otherwise}`, properties: [...new Set(properties)] };
}

/**
 * @returns The schema of a rule in words, e.g. ``"`direction` is 'target'"`` or ``"`partner` is absent"``,
 *   or as JSON where it is not one of these simple cases.
 */
function sentenceOf(schema: Json | undefined): Rule {
    if(!isObject(schema)) {
        return { text: `the object matches ${JSON.stringify(schema)}`, properties: [] };
    }

    const parts = Object.entries(schema).flatMap(([keyword, value]) => partsOf(keyword, value));

    return {
        text: parts.map(part => part.text)
                   .join(' and '),
        properties: parts.flatMap(part => part.properties)
    };
}

/** @returns The keyword of the schema of a rule in words, see {@link sentenceOf}. */
function partsOf(keyword: string, value: Json): Rule[] {
    if(keyword === 'required' && Array.isArray(value)) {
        const names = value.map(String);

        return [{ text: requiredOf(names), properties: names }];
    }

    if(keyword === 'properties' && isObject(value)) {
        return Object.entries(value).map(([name, property]) => propertyRuleOf(name, property, false));
    }

    if(keyword === 'not' && isObject(value) && Array.isArray(value.required)) {
        const names = value.required.map(String);
        const verb = names.length > 1 ? 'are' : 'is';

        return [{ text: `${namesOf(names)} ${verb} absent`, properties: names }];
    }

    if(keyword === 'not' && isSinglePropertyRule(value)) {
        const [name, property] = Object.entries(value.properties)[0];

        return [propertyRuleOf(name, property, true)];
    }

    if(keyword === 'allOf' && Array.isArray(value)) {
        return value.map(sentenceOf);
    }

    if(keyword === 'description' || keyword === '$comment') {
        return [];
    }

    return [{ text: `the object matches ${JSON.stringify({ [keyword]: value })}`, properties: [] }];
}

/** @returns The condition on a property in a rule in words, e.g. ``"`kind` is not 'recombination'"``. */
function propertyRuleOf(name: string, property: Json, isNegated: boolean): Rule {
    const verb = isNegated ? 'is not' : 'is';
    if(isObject(property) && 'const' in property) {
        return { text: `\`${name}\` ${verb} ${literalOf(property.const)}`, properties: [name] };
    }

    if(hasRequiredList(property) && !isNegated) {
        const names = property.required.map(String);

        return { text: `\`${name}\` has ${namesOf(names)}`, properties: [name] };
    }

    const matches = isNegated ? 'does not match' : 'matches';

    return { text: `\`${name}\` ${matches} ${JSON.stringify(property)}`, properties: [name] };
}

/**
 * @returns Whether the schema of a rule has only `properties`, with one property, e.g.
 *   `{ properties: { kind: ... } }`.
 */
function isSinglePropertyRule(schema: Json): schema is { properties: JsonObject } {
    if(!isObject(schema) || !isObject(schema.properties)) {
        return false;
    }

    const keywords = Object.keys(schema);
    const properties = Object.keys(schema.properties);

    return keywords.length === 1 && properties.length === 1;
}

/** @returns Whether the schema has a list of required properties. */
function hasRequiredList(schema: Json): schema is { required: Json[] } {
    return isObject(schema) && Array.isArray(schema.required);
}

/** @returns ``"`a` and `b` are required"`` for the names. */
function requiredOf(names: readonly string[]): string {
    const verb = names.length > 1 ? 'are' : 'is';

    return `${namesOf(names)} ${verb} required`;
}
