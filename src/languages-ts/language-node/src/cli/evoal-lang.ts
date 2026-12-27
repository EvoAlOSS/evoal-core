import {
    applyOverrides,
    createEvoalServices,
    firstOf,
    parseOverride,
    pathOfModule,
    TextOverlayFileSystemProvider,
    type DefinitionSource,
    type OverrideResult
} from '@evoal/language';
import { exportModels } from '@evoal/language/export';
import { URI, type LangiumDocument, type LangiumSharedCoreServices } from 'langium';

import { createDefinitionSourceWith, createJarSource } from '../definition-sources.js';
import { EvoalFileSystemProvider } from '../file-system.js';
import { scanInstallation } from '../installation.js';
import { ArgumentError, argumentsOf, HELP, USAGE } from './arguments.js';
import { writeExportedFolder } from './exported-folder.js';
import { describeMessage, messagesOf } from './messages.js';

/**
 * The exit codes of the tool.
 */
export const EXIT_CODES = {
    /** The configuration has no errors, it can have warnings, or the tool printed its usage. */
    success: 0,
    /** The configuration or a file that it imports has errors. */
    errors: 1,
    /** The arguments are wrong, or the tool failed. */
    failure: 2
} as const;

/**
 * Checks a configuration and the files that it imports, or exports their models, as the arguments say. The
 *   DL modules of `--module` are checked or exported with it, before it. The overrides of `--override`, then those of
 *   the file of `--override-file`, change the text of the configuration before its checks, in their order (see
 *   `applyOverrides`), and the messages name the override in which they are by its number in that order.
 *   Prints the errors and warnings on the standard output, and wrong arguments and the files of the
 *   installation at which a run stops (see {@link scanInstallation}) on the standard error. With
 *   {@link HELP} among the arguments, it only prints the {@link USAGE} on the standard output.
 *
 * @param args The arguments after the name of the tool.
 * @returns The exit code, one of the {@link EXIT_CODES}.
 */
export async function runEvoalLang(args: readonly string[]): Promise<number> {
    if(args.includes(HELP)) {
        console.log(USAGE);

        return EXIT_CODES.success;
    }

    try {
        return await run(args);
    } catch(error) {
        if(!(error instanceof ArgumentError)) {
            console.error(error);
        } else {
            console.error(`evoal-lang: ${error.message}`);
            if(error.isWrongCall) {
                console.error(USAGE);
            }
        }

        return EXIT_CODES.failure;
    }
}

/**
 * @returns The exit code of the check or the export.
 * @throws ArgumentError If the arguments are wrong.
 */
async function run(args: readonly string[]): Promise<number> {
    const { file, home, output, searchPath, jars, modules, overrides } = await argumentsOf(args);
    const scan = home === undefined ? undefined : scanInstallation(home);
    scan?.problems.forEach(problem => console.error(`evoal-lang: ${problem}`));
    const scanOf = (installation: string) => scan ?? scanInstallation(installation);
    // every folder is absolute, so a file outside the current folder has the same search path
    const searchPathSource = createDefinitionSourceWith({ folders: [...searchPath], home }, scanOf);
    // the jars of --jar are read at the same time, as those of --home, and asked in their order
    const definitionSource = firstOf(searchPathSource, createJarSource(jars));
    // the overrides change the text of the configuration in the overlay, not in the file
    const fileSystem = new TextOverlayFileSystemProvider(new EvoalFileSystemProvider());
    const { shared } = createEvoalServices({ fileSystemProvider: () => fileSystem, definitionSource });
    const moduleDocuments = await documentsOfModules(modules, definitionSource, shared);
    const configuration = file === undefined ? undefined : await documentOfFile(file, shared);
    const roots = configuration === undefined ? moduleDocuments : [...moduleDocuments, configuration];
    const overridden = new Map<LangiumDocument, OverrideResult>();
    if(configuration !== undefined && overrides.length > 0) {
        // the targets need the types and attributes, so the documents are linked first
        await shared.workspace.DocumentBuilder.build(roots, { validation: false });
        overridden.set(configuration, await applyOverrides(configuration, overrides.map(parseOverride), shared));
    }

    const documents = overridden.size === 0 ? roots : shared.workspace.LangiumDocuments.all.toArray();
    await shared.workspace.DocumentBuilder.build(documents, { validation: true });
    const messages = messagesOf(shared.workspace.LangiumDocuments.all.toArray(), overridden);
    messages.map(describeMessage).forEach(message => console.log(message));
    if(messages.some(({ severity }) => severity === 'error')) {
        return EXIT_CODES.errors;
    }

    if(output !== undefined) {
        const lines = new Map([...overridden].map(([document, result]) => [document, result.lineOf] as const));
        const models = await exportModels(roots, shared.imports.ImportedModules, lines);
        await writeExportedFolder(models, output);
    }

    return EXIT_CODES.success;
}

/**
 * @returns The document of the configuration.
 * @throws ArgumentError If the file has no extension of EvoAl's languages.
 */
async function documentOfFile(file: string, shared: LangiumSharedCoreServices): Promise<LangiumDocument> {
    const uri = URI.file(file);
    if(!shared.ServiceRegistry.hasServices(uri)) {
        throw new ArgumentError(`The file ${file} has no extension of EvoAl's languages.`);
    }

    return shared.workspace.LangiumDocuments.getOrCreateDocument(uri);
}

/**
 * Finds the DL files of the modules as an import of a file in the current folder finds them, e.g.
 *   `de/evoal/core/math.dl` for `de.evoal.core.math`, and adds their documents.
 *
 * @param modules The names of the modules, each once in the result.
 * @returns The documents of the modules, in the order of the names.
 * @throws ArgumentError If the file of a module is not found.
 */
async function documentsOfModules(modules: readonly string[],
                                  definitionSource: DefinitionSource,
                                  shared: LangiumSharedCoreServices): Promise<LangiumDocument[]> {
    const importer = URI.file(process.cwd());
    const documents = new Map<string, LangiumDocument>();
    for(const name of modules) {
        const path = pathOfModule(name);
        const found = await definitionSource.find(path, importer);
        if(found === undefined) {
            // A run recognises this wording in standard error with the pattern NOT_FOUND of DefinitionModules.java
            //   (core.main, de.evoal.core.api.languages) and names the module as not found. A change of the
            //   wording needs a change there, the test 'a module that is not found is named' pins it.
            throw new ArgumentError(`The module ${name} of --module is not found: no folder and no jar has ${path}.`);
        }

        const key = found.uri.toString();
        if(!documents.has(key)) {
            const text = await found.text();
            const document = shared.workspace.LangiumDocumentFactory.fromString(text, found.uri);
            shared.workspace.LangiumDocuments.addDocument(document);
            documents.set(key, document);
        }
    }

    return [...documents.values()];
}
