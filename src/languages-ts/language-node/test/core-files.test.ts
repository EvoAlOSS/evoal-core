import { readFileSync } from 'node:fs';
import { join, relative } from 'node:path';
import { isDeepStrictEqual } from 'node:util';

import { createEvoalServices, isModule, pathOf, type EvoalServices, type Import } from '@evoal/language';
import { exportModels } from '@evoal/language/export';
import { URI, type LangiumDocument, type Reference } from 'langium';
import { NodeFileSystem } from 'langium/node';
import { describe, expect, test } from 'vitest';

import { describeModel, featuresOutOfBounds, loadModels } from '../../language/test/exported-models.js';
import { createDefinitionSource } from '../src/index.js';
import { ERRORS_ON_PURPOSE, LINEAR_DECREASE_TEST, SWARM_BOUNDS_TEST, WRAPPERS_TEST } from './errors-on-purpose.js';
import { DSL_FILES, RELEASE_SEARCH_PATH, REPOSITORY } from './repository.js';

/** The DSL files of `de.evoal.core.junit` that its tests read. */
const JUNIT_DSL = 'src/evoal/core/de.evoal.core.junit/src/test/resources/de/evoal/core/junit/dsl';

/** The DSL files of the tests of `de.evoal.optimisation.api`. */
const OPTIMISATION_API_TEST = 'src/evoal/plugins/de.evoal.optimisation.api/src/test/resources'
                              + '/de/evoal/optimisation/test';

/** The reason why the files of {@link JUNIT_DSL}`/syntax` fail. */
const SYNTAX_ERROR = 'a syntax error on purpose, for the tests of LanguageHelper';

/** The reason why the files of {@link JUNIT_DSL}`/linking` fail. */
const UNKNOWN_NAMES = "names 'unknown' that link to nothing on purpose, for the tests of LanguageHelper";

/** The files with syntax errors on purpose, with the reason. */
const SYNTAX_ERRORS_ON_PURPOSE: ReadonlyMap<string, string> = new Map([
    [`${JUNIT_DSL}/syntax/syntax.dl`, SYNTAX_ERROR],
    [`${JUNIT_DSL}/syntax/syntax.ddl`, SYNTAX_ERROR],
    [`${JUNIT_DSL}/syntax/syntax.ol`, SYNTAX_ERROR],
    [`${JUNIT_DSL}/syntax/syntax.generator`, SYNTAX_ERROR],
    [`${JUNIT_DSL}/syntax/syntax.mll`, SYNTAX_ERROR]
]);

/** A name that links to nothing on purpose, and the reason. */
interface UnlinkedName {
    /** The name without quotes, e.g. `unknown`. */
    readonly name: string;
    readonly reason: string;
}

/** The files with a name that links to nothing on purpose, with the name and the reason. */
const UNLINKED_NAMES_ON_PURPOSE: ReadonlyMap<string, UnlinkedName> = new Map([
    [`${JUNIT_DSL}/linking/linking.dl`, { name: 'unknown', reason: UNKNOWN_NAMES }],
    [`${JUNIT_DSL}/linking/linking.ddl`, { name: 'unknown', reason: UNKNOWN_NAMES }],
    [`${JUNIT_DSL}/linking/linking.ol`, { name: 'unknown', reason: UNKNOWN_NAMES }],
    [`${JUNIT_DSL}/linking/linking.generator`, { name: 'unknown', reason: UNKNOWN_NAMES }],
    [`${JUNIT_DSL}/linking/linking.mll`, { name: 'unknown', reason: UNKNOWN_NAMES }]
]);

/** The severity of an error in LSP. */
const ERROR = 1;

/** The start of Langium's message of a name that links to nothing. */
const LINKING_ERROR = 'Could not resolve reference';

/** The end of the message of an attribute that needs a value and has none. */
const NEEDS_A_VALUE = ' needs a value.';

/**
 * The folders of test configurations whose instances leave out attributes that need a value, since
 *   their Java tests check only a part of them, with the reason. The check of these attributes
 *   reports them, every other check has to pass.
 */
const INCOMPLETE_CONFIGURATIONS: ReadonlyMap<string, string> = new Map([
    [`${OPTIMISATION_API_TEST}/imported`,
     'configurations of the tests of imports (ProblemOfTest, OptimisationModelTransformerTest, '
     + 'ImportedDataModulesTest)'],
    [WRAPPERS_TEST,
     "the wrappers of CorrelationVariationTest, which checks their '@Requires'"],
    [LINEAR_DECREASE_TEST,
     "configurations of LinearDecreaseConstraintTest, which checks the constraint of 'linear-decrease'"],
    [SWARM_BOUNDS_TEST,
     'configurations of ConfigurationBoundsTest, which checks the bounds of the swarms and movers']
]);

/**
 * The files of Java tests whose module name does not match the file, e.g. the module `negative_c1` in
 *   `negative-c1.ol`. The Java tests load them anyway, and the files go with these tests. The check of
 *   the module name reports them, every other check has to pass.
 */
const MISMATCHED_MODULE_NAMES: ReadonlySet<string> = new Set([
    'src/evoal/plugins/de.evoal.core.arff/src/test/resources/missing/specification.ddl',
    'src/evoal/plugins/de.evoal.optimisation.ea/src/test/resources/de/evoal/optimisation/ea/test/rotation/rotation.dl',
    ...['all-of', 'nested-any-of', 'top-level'].map(name => `${LINEAR_DECREASE_TEST}/${name}.ol`),
    ...[
        'arpso-diversity-order', 'arpso-diversity-range', 'arpso-valid', 'arpso-zero-coefficients', 'constriction-4',
        'constriction-4-1', 'empty-swarm', 'fips-phi-4', 'fips-phi-4-1', 'inertia-end-minus-one',
        'inertia-start-above-one', 'larger-neighbourhood', 'negative-c1', 'one-sided-variable', 'zero-coefficients'
    ].map(name => `${SWARM_BOUNDS_TEST}/${name}.ol`)
]);

/** The start of the message of a module name that does not match the file. */
const MISMATCHED_MODULE_NAME = 'The filename is expected to be ';

/** The folder of an example or a regression, e.g. `…/src/main/examples/ea-basic`. */
const RUN_FOLDER = /^(.*\/src\/(main\/examples|test\/regressions)\/[^/]+)\//;

/**
 * The folder of the files of an exported folder of the Java tests, e.g. `…/exported/ddl-imports/input`, which is the
 *   working folder of its export (`ci/export-test-models.sh`).
 */
const EXPORTED_INPUT_FOLDER = /^(.*\/exported\/[^/]+\/input)\//;

/** The folder of resources of a module or a plugin, e.g. `…/src/main/resources`. */
const RESOURCES_FOLDER = /^(src\/evoal\/.*\/src\/(main|test)\/resources)\//;

/** The imports of files that an example generates, by the folder of the example. */
const GENERATED_IMPORTS: ReadonlyMap<string, string[]> = new Map([
    ['src/evoal/plugins/de.evoal.generator.main/src/main/examples/correlation-estimation', ['estimated-correlations']]
]);

/** The files with a name that links to nothing on purpose, with the name. */
const unlinkedOnPurpose = [...UNLINKED_NAMES_ON_PURPOSE].map(([file, unlinked]) => [file, unlinked.name]);

/**
 * @returns Whether the file fails on purpose, with a syntax error or a name that links to nothing.
 */
function failsOnPurpose(file: string): boolean {
    return SYNTAX_ERRORS_ON_PURPOSE.has(file) || UNLINKED_NAMES_ON_PURPOSE.has(file);
}

/**
 * The files to check, by the workspace folder in which they are opened: each example and regression
 *   with its folder, the files of an exported folder of the Java tests with their working folder, every other
 *   DSL file with its folder of resources.
 */
const filesByWorkspaceFolder = DSL_FILES.filter(file => !failsOnPurpose(file))
                                        .reduce(addToWorkspaceFolder, new Map<string, string[]>());

/**
 * Adds the file to the files of its workspace folder.
 *
 * @returns The files by their workspace folder.
 */
function addToWorkspaceFolder(groups: Map<string, string[]>, file: string): Map<string, string[]> {
    const folder = workspaceFolderOf(file);
    const files = groups.get(folder) ?? [];
    groups.set(folder, [...files, file]);

    return groups;
}

/**
 * @returns The workspace folder in which the file is opened: the folder of its example or regression,
 *   the working folder of its export, otherwise its folder of resources.
 * @throws Error If the file is in no example, regression or folder of resources, so that no DSL
 *   file is left out of the test unnoticed.
 */
function workspaceFolderOf(file: string): string {
    const folder = file.match(RUN_FOLDER)?.[1]
                   ?? file.match(EXPORTED_INPUT_FOLDER)?.[1]
                   ?? file.match(RESOURCES_FOLDER)?.[1];
    if(folder === undefined) {
        throw new Error(`The DSL file ${file} is in no example, regression or folder of resources.`);
    }

    return folder;
}

/**
 * @returns New services whose definition source has the folder as its only workspace folder and the
 *   search path of a release, so that the files of each workspace folder are linked with their own
 *   search path, whatever was linked before.
 */
function servicesFor(workspaceFolder: string): EvoalServices {
    const workspaceFolders = [join(REPOSITORY, workspaceFolder)];
    const source = createDefinitionSource({ workspaceFolders, folders: RELEASE_SEARCH_PATH });

    return createEvoalServices({ ...NodeFileSystem, definitionSource: source });
}

/**
 * Builds the files with the services, together with the files that they import.
 *
 * @returns Their documents.
 */
async function build(services: EvoalServices, files: string[]): Promise<LangiumDocument[]> {
    const documents = services.shared.workspace.LangiumDocuments;
    const uris = files.map(file => join(REPOSITORY, file))
                      .map(file => URI.file(file));
    const loading = uris.map(uri => documents.getOrCreateDocument(uri));
    const built = await Promise.all(loading);
    await services.shared.workspace.DocumentBuilder.build(built, { validation: true });

    return built;
}

/**
 * @returns The imports of the document whose files are not found, e.g.
 *   `search.ol: the file search.ddl of the import 'search' is not found`.
 */
function missingImportsOf(services: EvoalServices,
                          document: LangiumDocument,
                          generatedImports: string[]): string[] {
    const file = relative(REPOSITORY, document.uri.fsPath);
    const root = document.parseResult.value;
    const imports = isModule(root) ? root.imports : [];

    return imports.filter(importStatement => !generatedImports.includes(importStatement.importedNamespace))
                  .filter(importStatement => !isFound(services, importStatement))
                  .map(importStatement => describeMissing(file, importStatement));
}

/**
 * @returns Whether the file that the import names is found.
 */
function isFound(services: EvoalServices, importStatement: Import): boolean {
    const imported = services.shared.imports.ImportedModules.documentOf(importStatement);

    return imported !== undefined;
}

/**
 * @returns The file and the import whose file is not found, e.g.
 *   `search.ol: the file search.ddl of the import 'search' is not found`.
 */
function describeMissing(file: string, importStatement: Import): string {
    const path = pathOf(importStatement);

    return `${file}: the file ${path} of the import '${importStatement.importedNamespace}' is not found`;
}

/**
 * @returns The references of the document that do not link.
 */
function unlinkedReferencesOf(document: LangiumDocument): Reference[] {
    return (document.references as Reference[]).filter(reference => reference.error !== undefined);
}

/**
 * @returns The names of the document that do not link, e.g. `search.ol:12 Could not resolve …`.
 */
function unlinkedNamesOf(document: LangiumDocument): string[] {
    const file = relative(REPOSITORY, document.uri.fsPath);

    return unlinkedReferencesOf(document).map(reference => describeUnlinked(file, reference));
}

/**
 * @returns The line and the error of the reference, e.g. `search.ol:12 Could not resolve …`.
 */
function describeUnlinked(file: string, reference: Reference): string {
    const line = (reference.$refNode?.range.start.line ?? 0) + 1;

    return `${file}:${line} ${reference.error?.message}`;
}

/**
 * @returns The errors of the document, e.g. of the checks, e.g. `search.ol:3 The module … is not
 *   found …`. Left out are the imports of files that an example generates, the attributes that need a
 *   value in the {@link INCOMPLETE_CONFIGURATIONS} and the {@link MISMATCHED_MODULE_NAMES}.
 */
function errorsOf(document: LangiumDocument, generatedImports: string[]): string[] {
    const file = relative(REPOSITORY, document.uri.fsPath);
    const isIncomplete = [...INCOMPLETE_CONFIGURATIONS.keys()].some(folder => file.startsWith(`${folder}/`));
    const isOnPurpose = (message: string | { value: string }) => {
        const text = typeof message === 'string' ? message : message.value;
        const isGeneratedImport = generatedImports.some(name => text.startsWith(`The module '${name}' `));
        const isMissingValue = isIncomplete && text.endsWith(NEEDS_A_VALUE);
        const isMismatchedName = MISMATCHED_MODULE_NAMES.has(file) && text.startsWith(MISMATCHED_MODULE_NAME);

        return isGeneratedImport || isMissingValue || isMismatchedName;
    };

    const errors = (document.diagnostics ?? []).filter(diagnostic => diagnostic.severity === ERROR)
                                               .filter(diagnostic => !isOnPurpose(diagnostic.message));

    return errors.map(diagnostic => `${file}:${diagnostic.range.start.line + 1} ${diagnostic.message}`);
}

/**
 * Exports the document with the files that it imports, loads the XMI again and compares the models.
 *
 * @returns Nothing if each model is the same after loading, otherwise the file and what is wrong, e.g.
 *   `search.ol: The file of the import of 'search' is not found.`
 */
async function exportProblemOf(services: EvoalServices, document: LangiumDocument): Promise<string[]> {
    const file = relative(REPOSITORY, document.uri.fsPath);
    try {
        const models = await exportModels(document, services.shared.imports.ImportedModules);
        const loaded = await loadModels(models);
        const isSame = models.every((model, index) => isDeepStrictEqual(describeModel(loaded[index]),
                                                                        describeModel(model.root)));

        return isSame ? [] : [`${file}: The loaded models differ.`];
    } catch(error) {
        return [`${file}: ${(error as Error).message}`];
    }
}

/**
 * Exports the document with the files that it imports, loads the XMI again and checks the number of values of each
 *   feature against the bounds of the metamodels.
 *
 * @returns The features whose values are outside their bounds, with the file, e.g.
 *   `search.ol //@types.0 ClassDefinition name: 0 values, but the bounds are 1..1`.
 */
async function featuresOutOfBoundsIn(services: EvoalServices, document: LangiumDocument): Promise<string[]> {
    const models = await exportModels(document, services.shared.imports.ImportedModules);
    const loaded = await loadModels(models);

    return loaded.flatMap((root, index) => {
        const file = relative(REPOSITORY, models[index].uri.fsPath);

        return featuresOutOfBounds(root).map(problem => `${file} ${problem}`);
    });
}

/**
 * @returns The problems of {@link exportProblemOf} for the generated files that the document imports.
 */
function missingFilesOf(document: LangiumDocument, generatedImports: string[]): string[] {
    const file = relative(REPOSITORY, document.uri.fsPath);
    const text = document.textDocument.getText();

    return generatedImports.filter(name => text.includes(`from '${name}'`))
                           .map(name => `${file}: The file of the import of '${name}' is not found.`);
}

/**
 * @returns The errors that the file has on purpose, as {@link errorsOf} describes them.
 */
function errorsOnPurposeIn(file: string): string[] {
    const errors = ERRORS_ON_PURPOSE.get(file) ?? [];

    return errors.map(error => `${file}:${error}`);
}

/**
 * @returns The name of the reference without quotes, e.g. `unknown` for `'unknown'`.
 */
function nameOf(reference: Reference): string {
    return reference.$refText.replaceAll("'", '');
}

/**
 * @returns The number of times that the name occurs quoted in the file, e.g. `'unknown'`.
 */
function occurrencesIn(file: string, name: string): number {
    const path = join(REPOSITORY, file);
    const text = readFileSync(path, 'utf-8');

    return text.split(`'${name}'`).length - 1;
}

describe('given the DSL files, the examples and the regressions of core', () => {
    test.each([...filesByWorkspaceFolder])('in %s every name links and no check fails', async (folder, files) => {
        // given
        const services = servicesFor(folder);
        const generatedImports = GENERATED_IMPORTS.get(folder) ?? [];

        // when
        const documents = await build(services, files);
        const missingImports = documents.flatMap(document => missingImportsOf(services, document, generatedImports));
        const unlinkedNames = documents.flatMap(unlinkedNamesOf);
        const errors = documents.flatMap(document => errorsOf(document, generatedImports));
        const errorsOnPurpose = files.flatMap(errorsOnPurposeIn);

        // then
        expect(missingImports).toEqual([]);
        expect(unlinkedNames).toEqual([]);
        expect(errors).toEqual(errorsOnPurpose);
    });
});

describe('given the models of the DSL files of core', () => {
    test.each([...filesByWorkspaceFolder])('in %s the XMI of each file has the same objects after loading',
                                           async (folder, files) => {
        // given
        const services = servicesFor(folder);
        const documents = await build(services, files);
        const generatedImports = GENERATED_IMPORTS.get(folder) ?? [];
        const missingFiles = documents.flatMap(document => missingFilesOf(document, generatedImports));

        // when
        const problems: string[] = [];
        for(const document of documents) {
            problems.push(...await exportProblemOf(services, document));
        }

        // then
        expect(problems).toEqual(missingFiles);
    });

    // A run checked each loaded model with EMF's Diagnostician (XtextResourceValidator) until it read its
    // configuration through evoal-lang. Its rule for the number of values of a feature, e.g. a required feature that
    // is not set, has no Langium check: the grammars give each required feature a value. This test shows it for the
    // examples, the regressions and the DSL files of the modules, plugins and tests.
    test.each([...filesByWorkspaceFolder])('in %s each feature of each model has a number of values within its bounds',
                                           async (folder, files) => {
        // given
        const services = servicesFor(folder);
        const documents = await build(services, files);
        const generatedImports = GENERATED_IMPORTS.get(folder) ?? [];
        const exported = documents.filter(document => missingFilesOf(document, generatedImports).length === 0);

        // when
        const problems: string[] = [];
        for(const document of exported) {
            problems.push(...await featuresOutOfBoundsIn(services, document));
        }

        // then
        expect(problems).toEqual([]);
    });
});

describe('given the folders of incomplete test configurations', () => {
    test.each([...INCOMPLETE_CONFIGURATIONS])('%s leaves out values on purpose: %s',
                                              async (incompleteFolder, reason) => {
        // given
        const files = DSL_FILES.filter(file => file.startsWith(`${incompleteFolder}/`))
                               .filter(file => !failsOnPurpose(file));
        const services = servicesFor(workspaceFolderOf(files[0]));

        // when
        const documents = await build(services, files);
        const missingValues = documents.flatMap(document => document.diagnostics ?? [])
                                       .filter(diagnostic => diagnostic.severity === ERROR)
                                       .filter(diagnostic => String(diagnostic.message).endsWith(NEEDS_A_VALUE));

        // then
        expect(reason).not.toBe('');
        expect(missingValues.length).toBeGreaterThan(0);
    });
});

describe('given the files of Java tests whose module name does not match the file', () => {
    test.each([...MISMATCHED_MODULE_NAMES])('%s has the error of its module name once', async file => {
        // given
        const workspaceFolder = workspaceFolderOf(file);
        const services = servicesFor(workspaceFolder);

        // when
        const [document] = await build(services, [file]);
        const mismatched = (document.diagnostics ?? [])
            .filter(diagnostic => String(diagnostic.message).startsWith(MISMATCHED_MODULE_NAME));

        // then
        expect(mismatched).toHaveLength(1);
    });
});

describe('given the DSL files with names that link to nothing on purpose', () => {
    test.each(unlinkedOnPurpose)("%s leaves exactly its names '%s' unlinked and no check fails", async (file, name) => {
        // given
        const workspaceFolder = workspaceFolderOf(file);
        const services = servicesFor(workspaceFolder);
        const unknownNames = occurrencesIn(file, name);
        const expected = Array<string>(unknownNames).fill(name);

        // when
        const [document] = await build(services, [file]);
        const missingImports = missingImportsOf(services, document, []);
        const unlinkedNames = unlinkedReferencesOf(document).map(nameOf);
        const errors = errorsOf(document, []).filter(error => !error.includes(LINKING_ERROR));

        // then
        expect(unknownNames).toBeGreaterThan(0);
        expect(missingImports).toEqual([]);
        expect(unlinkedNames).toEqual(expected);
        expect(errors).toEqual([]);
    });
});
