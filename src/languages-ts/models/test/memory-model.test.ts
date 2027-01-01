/**
 * Checks `@evoal/models/memory-model`: the generated types and schemas against the JSON schemas of the
 *   memory model, the generator (`scripts/memory-model.ts`) with schemas that it can and cannot type, the
 *   names of the format against the Java sources of `de.evoal.optimisation.api`, the fixtures against the
 *   reference files that they copy, and a bundle of the subpath. It reads the generated types with the TypeScript compiler API without importing them, and the
 *   bundle takes the built package, so `npm run build` runs first.
 */
import { readFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

import { build } from 'esbuild';
import ts from 'typescript';
import { afterEach, describe, expect, test, vi } from 'vitest';

import {
    generateMemoryModel,
    type Json,
    readFormatNames,
    readSchemaFiles,
    type SchemaFile,
    typeNameOf
} from '../scripts/memory-model.js';
import * as format from '../src/memory-model/format.js';
import * as eaNsga2 from './fixtures/memory-model/ea-nsga2.js';
import * as gpTwoInputs from './fixtures/memory-model/gp-two-inputs.js';
import * as hillClimbingEvaluationTargets from './fixtures/memory-model/hill-climbing-evaluation-targets.js';
import * as interruptedIteration from './fixtures/memory-model/interrupted-iteration.js';
import * as statisticsOutput from './fixtures/memory-model/statistics-output.js';
import {
    type EvaluationCount,
    type EvaluationSource,
    evaluationBudgetMetric,
    evaluationCounterMetric,
    EXECUTION_FINISHED,
    EXECUTION_INFORMATION,
    FOLDER_NAME,
    FORMAT_VERSION,
    INCOMPLETE_FOLDER,
    ITERATION_END,
    iterationFile,
    ITERATIONS_BUDGET,
    relativeFolder,
    REPETITION,
    RUN_END,
    RUN_START,
    SCHEMAS,
    TARGET
} from '../src/memory-model/index.js';

const TEST_FILE = fileURLToPath(import.meta.url);

const PACKAGE_FOLDER = join(dirname(TEST_FILE), '..');

/** The root of the repository. */
const REPOSITORY_FOLDER = join(PACKAGE_FOLDER, '../../..');

/**
 * The fixtures of regression references by their files. Each fixture object has a constant of the same
 *   name with the suffix `Reference`: the reference file that it copies.
 */
const FIXTURES: Record<string, Record<string, unknown>> = {
    'ea-nsga2': eaNsga2,
    'gp-two-inputs': gpTwoInputs,
    'hill-climbing-evaluation-targets': hillClimbingEvaluationTargets,
    'interrupted-iteration': interruptedIteration,
    'statistics-output': statisticsOutput
};

/** The Java sources of `de.evoal.optimisation.api`, below `de/evoal/optimisation`. */
const JAVA_FOLDER = join(PACKAGE_FOLDER, '../../evoal/plugins/de.evoal.optimisation.api/src/main/java',
                         'de/evoal/optimisation');

/** The keywords of the rules of a schema, whose subschemas describe no value of their own. */
const RULE_KEYWORDS = ['if', 'then', 'else', 'not', 'allOf', 'dependentRequired'];

/** A JSON object. */
type JsonObject = { [key: string]: Json };

/** An object schema of a schema file and its place, e.g. `common.schema.json#/$defs/feature`. */
interface ObjectSchema {
    readonly place: string;
    readonly schema: JsonObject;
}

/** A declaration of the generated types: an interface with its properties, or a type alias. */
interface Declaration {
    readonly kind: 'interface' | 'type';
    /** Whether each property is optional, by its name. */
    readonly properties: ReadonlyMap<string, boolean>;
}

/** @returns Whether the value is a JSON object. */
function isObject(value: Json | undefined): value is JsonObject {
    return typeof value === 'object' && value !== null && !Array.isArray(value);
}

/** @returns The object schemas in the schema, without the subschemas of rules. */
function objectSchemasOf(schema: Json, place: string): ObjectSchema[] {
    if(Array.isArray(schema)) {
        return schema.flatMap((item, index) => objectSchemasOf(item, `${place}/${index}`));
    }

    if(!isObject(schema)) {
        return [];
    }

    const own = schema.type === 'object' ? [{ place, schema }] : [];
    const below = Object.entries(schema).filter(([keyword]) => !RULE_KEYWORDS.includes(keyword))
                                        .flatMap(([keyword, value]) => objectSchemasOf(value, `${place}/${keyword}`));

    return [...own, ...below];
}

/** @returns The object schemas of all schema files. */
function allObjectSchemasOf(files: readonly SchemaFile[]): ObjectSchema[] {
    return files.flatMap(file => objectSchemasOf(file.schema, `${file.fileName}#`));
}

/** @returns The declarations of a TypeScript source by their names, read with the compiler API. */
function declarationsOf(source: string): Map<string, Declaration> {
    const file = ts.createSourceFile('types.ts', source, ts.ScriptTarget.ES2023, false, ts.ScriptKind.TS);
    const declarations = new Map<string, Declaration>();
    for(const statement of file.statements) {
        if(ts.isInterfaceDeclaration(statement)) {
            const properties = new Map(statement.members.filter(ts.isPropertySignature)
                                                        .map(member => [member.name.getText(file),
                                                                        member.questionToken !== undefined]));
            declarations.set(statement.name.text, { kind: 'interface', properties });
        } else if(ts.isTypeAliasDeclaration(statement)) {
            declarations.set(statement.name.text, { kind: 'type', properties: new Map() });
        }
    }

    return declarations;
}

/** @returns A deep copy of the schema files, which a test may change. */
function copyOf(files: readonly SchemaFile[]): SchemaFile[] {
    return structuredClone(files.map(file => ({ ...file })));
}

/** @returns The schema of the file with the key, which the test changes. */
function schemaOf(files: readonly SchemaFile[], key: string): JsonObject {
    const schema = files.find(file => file.key === key)?.schema;
    if(!isObject(schema)) {
        throw new Error(`There is no schema file ${key}.`);
    }

    return schema;
}

/** @returns The `$defs` entry of the common schema, which the test changes. */
function definitionOf(files: readonly SchemaFile[], name: string): JsonObject {
    const definitions = schemaOf(files, 'common').$defs;
    const definition = isObject(definitions) ? definitions[name] : undefined;
    if(!isObject(definition)) {
        throw new Error(`The common schema has no $defs entry ${name}.`);
    }

    return definition;
}

/** @returns The content of the file below the folder. */
function contentOf(folder: string, file: string): string {
    const path = join(folder, file);

    return readFileSync(path, 'utf-8');
}

/** @returns The Java source of the file below `de/evoal/optimisation` of `de.evoal.optimisation.api`. */
function javaSourceOf(file: string): string {
    return contentOf(JAVA_FOLDER, file);
}

/**
 * @param reference A file below the root of the repository, with a JSON pointer after `#` for a part of it,
 *   e.g. `.../iteration-2.json#/individuals/0`.
 * @returns The JSON value of the file or of the part, `undefined` if the file has no such part.
 */
function referencedOf(reference: string): Json | undefined {
    const [file, pointer = ''] = reference.split('#');
    const text = contentOf(REPOSITORY_FOLDER, file);
    const json = JSON.parse(text) as Json;
    const tokens = pointer.split('/')
                          .slice(1);

    return tokens.reduce<Json | undefined>((value, token) => {
        if(Array.isArray(value)) {
            const index = Number(token);

            return value[index];
        }

        return isObject(value) ? value[token] : undefined;
    }, json);
}

/** @returns The groups of the first match of the pattern in the Java source of the file. */
function javaMatchOf(file: string, pattern: RegExp): string[] {
    const source = javaSourceOf(file);
    const match = pattern.exec(source);
    if(match === null) {
        throw new Error(`${file} has no match of ${pattern}.`);
    }

    return match.slice(1);
}

describe('given the JSON schemas of the memory model', () => {
    const files = readSchemaFiles();
    const types = contentOf(PACKAGE_FOLDER, 'src/generated/memory-model/types.ts');
    const declarations = declarationsOf(types);

    test('FORMAT_VERSION is the constant of $defs/formatVersion of the common schema', () => {
        // when
        const formatVersion = definitionOf(files, 'formatVersion').const;

        // then
        expect(FORMAT_VERSION).toBe(formatVersion);
    });

    test('SCHEMAS holds the four schema files as they are', () => {
        // when
        const schemas = Object.fromEntries(files.map(file => [file.key, file.schema]));

        // then
        expect(SCHEMAS).toEqual(schemas);
    });

    test('every object schema has a title', () => {
        // when
        const untitled = allObjectSchemasOf(files).filter(objectSchema => typeof objectSchema.schema.title !== 'string')
                                                  .map(objectSchema => objectSchema.place);

        // then
        expect(untitled).toEqual([]);
    });

    test('the three files of a run have the interfaces ExecutionInformation, Iteration and ExecutionFinished', () => {
        // given
        const names = ['ExecutionInformation', 'Iteration', 'ExecutionFinished'];

        // when
        const kinds = names.map(name => declarations.get(name)?.kind);

        // then
        expect(kinds).toEqual(['interface', 'interface', 'interface']);
    });

    test('every $defs entry has a type named after its title or its name', () => {
        // given
        const definitions = schemaOf(files, 'common').$defs;
        const entries = Object.entries(isObject(definitions) ? definitions : {});

        // when
        const missing = entries.map(([name, definition]) => isObject(definition) && typeof definition.title === 'string'
                                                            ? typeNameOf(definition.title)
                                                            : typeNameOf(name))
                               .filter(name => !declarations.has(name));

        // then
        expect(entries.length).toBeGreaterThan(20);
        expect(missing).toEqual([]);
    });

    test('every object schema has an interface with its properties, which are optional unless required', () => {
        // when
        const differences = allObjectSchemasOf(files).flatMap(({ place, schema }) => {
            const title = String(schema.title);
            const name = typeNameOf(title);
            const properties = isObject(schema.properties) ? Object.keys(schema.properties) : [];
            const required = Array.isArray(schema.required) ? schema.required : [];
            const expected = new Map(properties.map(property => [property, !required.includes(property)]));
            const declared = declarations.get(name);
            const isInterface = declared?.kind === 'interface';
            const declaredProperties = JSON.stringify([...declared?.properties ?? []]);
            const expectedProperties = JSON.stringify([...expected]);
            const isAsExpected = isInterface && declaredProperties === expectedProperties;

            return isAsExpected ? [] : [`${place} (${name})`];
        });

        // then
        expect(differences).toEqual([]);
    });
});

describe('given the generator of the types', () => {
    const files = readSchemaFiles();
    const types = generateMemoryModel(files)['types.ts'];

    afterEach(() => {
        vi.unstubAllGlobals();
    });

    test('a title becomes the type name in UpperCamelCase', () => {
        // when
        const names = ['Reproducibility note', 'Model object', 'featureName'].map(typeNameOf);

        // then
        expect(names).toEqual(['ReproducibilityNote', 'ModelObject', 'FeatureName']);
    });

    test('a conditional property is optional and its TSDoc states the rule', () => {
        // when
        const target = /\* (If `direction` is 'target', [^\n]*)\n\s*\*\/\n\s*target\?: Value;/.exec(types);

        // then
        expect(target?.[1]).toBe("If `direction` is 'target', `target` and `distance` are required. Otherwise "
                                 + '`target` is absent and `distance` is absent.');
    });

    test('a recursive schema gives a recursive type', () => {
        // when
        const value = /export type Value = ([^;]*);/.exec(types);

        // then
        expect(value?.[1]).toBe('number | boolean | string | null | Value[] | ModelObject');
    });

    test('unknown annotating and validating keywords change no type', () => {
        // given
        const annotated = copyOf(files);
        const values = definitionOf(annotated, 'values');
        const iteration = schemaOf(annotated, 'iteration');
        Object.assign(values, { 'x-note': 'annotation', examples: [{}], $comment: 'c' });
        Object.assign(iteration, { deprecated: false, readOnly: true });

        // when
        const annotatedTypes = generateMemoryModel(annotated)['types.ts'];

        // then
        expect(annotatedTypes).toBe(types);
    });

    test('a keyword that it cannot type stops it with the keyword and the place', () => {
        // given
        const changed = copyOf(files);
        definitionOf(changed, 'values').patternProperties = { '^x': { type: 'number' } };

        // when
        const generation = () => generateMemoryModel(changed);

        // then
        expect(generation).toThrow('The keyword patternProperties at common.schema.json#/$defs/values cannot be '
                                   + 'typed');
    });

    test('schemas whose $id names an unreachable host are resolved without the network', () => {
        // given
        const moved = copyOf(files);
        for(const file of moved) {
            const schema = schemaOf(moved, file.key);
            schema.$id = String(schema.$id).replace('https://www.evoal.de/', 'https://unreachable.invalid/');
        }

        vi.stubGlobal('fetch', () => {
            throw new Error('The generator used the network.');
        });

        // when
        const movedTypes = generateMemoryModel(moved)['types.ts'];

        // then
        expect(movedTypes).toBe(types);
    });

    test('a $ref to another schema stops it', () => {
        // given
        const changed = copyOf(files);
        definitionOf(changed, 'values').additionalProperties = { $ref: 'https://example.invalid/other.schema.json' };

        // when
        const generation = () => generateMemoryModel(changed);

        // then
        expect(generation).toThrow('The $ref https://example.invalid/other.schema.json at '
                                   + 'common.schema.json#/$defs/values/additionalProperties names none of the schemas');
    });

    test('two schemas with the same type name stop it', () => {
        // given
        const changed = copyOf(files);
        definitionOf(changed, 'bound').title = 'Feature';

        // when
        const generation = () => generateMemoryModel(changed);

        // then
        expect(generation).toThrow('both have the type name Feature');
    });

    test('a title that gives a name of format.ts stops it', () => {
        // given
        const changed = copyOf(files);
        definitionOf(changed, 'bound').title = 'Evaluation position';

        // when
        const generation = () => generateMemoryModel(changed);

        // then
        expect(generation).toThrow('The schema common.schema.json#/$defs/bound has the type name EvaluationPosition, '
                                   + 'which models/src/memory-model/format.ts exports as well');
    });

    test('it knows every name that format.ts exports, the types as well', () => {
        // given
        const values = Object.keys(format);

        // when
        const names = readFormatNames();

        // then
        const expected = [...values, 'EvaluationCount', 'EvaluationPosition', 'EvaluationSource'].sort();
        expect(names.sort()).toEqual(expected);
    });

    test('a title whose type name is not an identifier stops it', () => {
        // given
        const changed = copyOf(files);
        definitionOf(changed, 'bound').title = '2nd bound';

        // when
        const generation = () => generateMemoryModel(changed);

        // then
        expect(generation).toThrow('The schema common.schema.json#/$defs/bound has the type name "2ndBound" (of "2nd '
                                   + 'bound"), which is not an identifier of TypeScript');
    });

    test('a string literal keeps its control characters, quotes and backslashes', () => {
        // given
        const changed = copyOf(files);
        const strings = ['two\nlines', "it's", 'a \\ b', 'tab\tand separator\u2028'];
        const definitions = schemaOf(changed, 'common').$defs;
        Object.assign(definitions as JsonObject, { note: { title: 'Note', enum: strings } });

        // when
        const changedTypes = generateMemoryModel(changed)['types.ts'];

        // then
        const note = ts.createSourceFile('types.ts', changedTypes, ts.ScriptTarget.ES2023, false, ts.ScriptKind.TS)
                       .statements
                       .filter(ts.isTypeAliasDeclaration)
                       .find(statement => statement.name.text === 'Note');
        const noteType = note?.type;
        const members: readonly ts.TypeNode[] = noteType !== undefined && ts.isUnionTypeNode(noteType)
            ? noteType.types
            : [];
        const literals = members.filter(ts.isLiteralTypeNode)
                                .map(member => member.literal)
                                .filter(ts.isStringLiteral)
                                .map(literal => literal.text);
        expect(literals).toEqual(strings);
    });

    test('a description of several lines gives a TSDoc line for each', () => {
        // given
        const changed = copyOf(files);
        definitionOf(changed, 'bound').description = 'A bound of a feature.\n\nIt is inclusive or exclusive.';

        // when
        const changedTypes = generateMemoryModel(changed)['types.ts'];

        // then
        expect(changedTypes).toContain('/**\n * A bound of a feature.\n *\n * It is inclusive or exclusive.\n */\n'
                                       + 'export interface Bound {');
    });

    test('a rule that names only properties that its object does not declare stops it', () => {
        // given
        const changed = copyOf(files);
        definitionOf(changed, 'bound').dependentRequired = { lower: ['upper'] };

        // when
        const generation = () => generateMemoryModel(changed);

        // then
        expect(generation).toThrow('A rule (if, then, else or dependentRequired) at common.schema.json#/$defs/bound '
                                   + 'names only properties that the object does not declare, `lower` and `upper`');
    });
});

describe('given the Java sources of de.evoal.optimisation.api', () => {
    test.each([
        ['FOLDER_NAME', 'api/statistics/memory/MemoryModelFormat.java', FOLDER_NAME],
        ['EXECUTION_INFORMATION', 'api/statistics/memory/MemoryModelFormat.java', EXECUTION_INFORMATION],
        ['EXECUTION_FINISHED', 'api/statistics/memory/MemoryModelFormat.java', EXECUTION_FINISHED],
        ['VERSION', 'api/statistics/memory/MemoryModelFormat.java', FORMAT_VERSION],
        ['INCOMPLETE_FOLDER', 'main/statistics/memory/MemoryModelFolder.java', INCOMPLETE_FOLDER],
        ['METRIC_NAME', 'api/run/IterationBudgetReporting.java', ITERATIONS_BUDGET],
        ['RUN_START', 'api/run/RunTimes.java', RUN_START],
        ['ITERATION_END', 'api/run/RunTimes.java', ITERATION_END],
        ['RUN_END', 'api/run/RunTimes.java', RUN_END]
    ])('the constant %s of %s is the same string', (name, file, value) => {
        // when
        const [javaValue] = javaMatchOf(file, new RegExp(`\\b${name} = "([^"]*)";`));

        // then
        expect(value).toBe(javaValue);
    });

    test('iterationFile names the file as MemoryModelFormat.iterationFile does', () => {
        // given
        const [prefix, suffix] = javaMatchOf('api/statistics/memory/MemoryModelFormat.java',
                                             /return "([^"]*)" \+ number \+ "([^"]*)";/);

        // when
        const file = iterationFile(12);

        // then
        expect(file).toBe(`${prefix}12${suffix}`);
    });

    test.each([
        ['REPETITION', REPETITION],
        ['TARGET', TARGET]
    ])('the folder pattern %s matches the names that RunFolders matches', (name, pattern) => {
        // when
        const [javaPattern] = javaMatchOf('api/execution/RunFolders.java',
                                          new RegExp(`\\b${name} = Pattern\\.compile\\("([^"]*)"\\);`));

        // then
        expect(pattern.source).toBe(`^${javaPattern}$`);
    });

    test('relativeFolder names the folders with the prefixes of EvaluationPosition.relativeFolder', () => {
        // given
        const source = javaSourceOf('api/execution/EvaluationPosition.java');
        const prefixes = [...source.matchAll(/"([a-z]+-)" \+ padded\(/g)].map(match => match[1]);

        // when
        const folder = relativeFolder({ repetition: 1, numberOfRepetitions: 2, target: 0, numberOfTargets: 1 });

        // then
        expect(prefixes).toEqual(['repetition-', 'target-']);
        expect(folder).toBe('target-0/repetition-1');
    });

    test.each<[number, number, number, number, string]>([
        [0, 1, 0, 0, 'repetition-0'],
        [7, 12, 0, 0, 'repetition-07'],
        [7, 10, 0, 0, 'repetition-7'],
        [3, 101, 2, 3, 'target-2/repetition-003'],
        [0, 1, 4, 11, 'target-04/repetition-0']
    ])('repetition %i of %i at target %i of %i has the folder %s, padded to the width of the largest index',
       (repetition, numberOfRepetitions, target, numberOfTargets, expected) => {
        // when
        const folder = relativeFolder({ repetition, numberOfRepetitions, target, numberOfTargets });

        // then
        expect(folder).toBe(expected);
    });

    test('evaluationBudgetMetric names the budget metric of each EvaluationCount as getBudgetMetricName', () => {
        // given
        const source = javaSourceOf('api/evaluation/EvaluationCount.java');
        const javaNames = [...source.matchAll(/^ {4}([A-Z]+)\("([^"]+)",/gm)].map(match => [match[1], match[2]]);
        const [suffix] = javaMatchOf('api/evaluation/EvaluationCount.java', /return name \+ "([^"]*)";/);
        const counts: EvaluationCount[] = ['real', 'surrogate', 'all'];

        // when
        const metrics = counts.map(count => [count.toUpperCase(), evaluationBudgetMetric(count)]);

        // then
        const expected = javaNames.map(([constant, name]) => [constant, `${name}${suffix}`]);
        expect(metrics).toEqual(expected);
    });

    test('evaluationCounterMetric names the counter metric of each EvaluationSource as getMetricName', () => {
        // given
        const source = javaSourceOf('api/evaluation/EvaluationSource.java');
        const javaNames = [...source.matchAll(/^ {4}([A-Z][A-Z0-9_]*)\(\s*"([^"]+)"/gm)]
            .map(match => [match[1], match[2]]);
        const sources: EvaluationSource[] = ['real', 'surrogate'];

        // when
        const metrics = sources.map(name => [name.toUpperCase(), evaluationCounterMetric(name)]);

        // then
        expect(metrics).toEqual(javaNames);
    });
});

describe('given the fixtures of regression references', () => {
    const fixtures = Object.entries(FIXTURES).flatMap(([file, fixture]) => Object.entries(fixture)
        .filter(([name]) => !name.endsWith('Reference'))
        .map(([name, value]) => [`${file}.ts`, name, value, fixture[`${name}Reference`]]));

    test.each(fixtures)('%s: %s equals the reference file that it copies', (_file, _name, value, reference) => {
        // when
        const referenced = typeof reference === 'string' ? referencedOf(reference) : undefined;

        // then
        expect(typeof reference).toBe('string');
        expect(value).toStrictEqual(referenced);
    });

    test('the iteration of statistics-output has both evaluation counters and no counter of all evaluations', () => {
        // given
        const sources: EvaluationSource[] = ['real', 'surrogate'];
        const counters = sources.map(evaluationCounterMetric);

        // when
        const metrics = Object.keys(statisticsOutput.iteration.metrics);

        // then
        expect(metrics).toEqual(expect.arrayContaining(counters));
        expect(metrics).not.toContain('evaluations.all');
    });
});

describe('given a bundle of a file that imports only @evoal/models/memory-model', () => {
    test('it contains the subpath and nothing of TypeMF or of the language models', async () => {
        // given
        const contents = "import { FORMAT_VERSION, iterationFile } from '@evoal/models/memory-model';\n"
                         + 'console.log(FORMAT_VERSION, iterationFile(0));\n';

        // when
        const result = await build({
            stdin: { contents, resolveDir: PACKAGE_FOLDER, loader: 'ts' },
            bundle: true,
            platform: 'browser',
            format: 'esm',
            write: false,
            metafile: true,
            logLevel: 'silent'
        });

        // then
        const modules = Object.keys(result.metafile.inputs);
        const languageModels = modules.filter(module => module.includes('@typemf')
                                                        || /generated\/(?!memory-model\/)/.test(module));
        const hasFormat = modules.some(module => module.endsWith('out/memory-model/format.js'));
        expect(hasFormat).toBe(true);
        expect(languageModels).toEqual([]);
    });
});

describe('given the example of README.md', () => {
    test('it is the code of the fixture that npm run lint compiles', () => {
        // given
        const readme = contentOf(PACKAGE_FOLDER, 'README.md');
        const fixture = contentOf(PACKAGE_FOLDER, 'test/fixtures/memory-model/reading-example.ts');

        // when
        const example = /```ts\n([\s\S]*?)```/.exec(readme)?.[1];

        // then
        const start = fixture.indexOf(' */\n') + ' */\n'.length;
        const code = fixture.substring(start);
        expect(example).toBe(code);
    });
});
