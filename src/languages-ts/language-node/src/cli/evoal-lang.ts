import { createEvoalServices } from '@evoal/language';
import { exportModels } from '@evoal/language/export';
import { URI } from 'langium';

import { createDefinitionSourceWith } from '../definition-sources.js';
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
 * Checks a configuration and the files that it imports, or exports their models, as the arguments say.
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
    const { file, home, output, searchPath } = await argumentsOf(args);
    const scan = home === undefined ? undefined : scanInstallation(home);
    scan?.problems.forEach(problem => console.error(`evoal-lang: ${problem}`));
    const scanOf = (installation: string) => scan ?? scanInstallation(installation);
    // every folder is absolute, so a file outside the current folder has the same search path
    const definitionSource = createDefinitionSourceWith({ folders: [...searchPath], home }, scanOf);
    const { shared } = createEvoalServices({
        fileSystemProvider: () => new EvoalFileSystemProvider(),
        definitionSource
    });
    const uri = URI.file(file);
    if(!shared.ServiceRegistry.hasServices(uri)) {
        throw new ArgumentError(`The file ${file} has no extension of EvoAl's languages.`);
    }

    const configuration = await shared.workspace.LangiumDocuments.getOrCreateDocument(uri);
    await shared.workspace.DocumentBuilder.build([configuration], { validation: true });
    const messages = messagesOf(shared.workspace.LangiumDocuments.all.toArray());
    messages.map(describeMessage).forEach(message => console.log(message));
    if(messages.some(({ severity }) => severity === 'error')) {
        return EXIT_CODES.errors;
    }

    if(output !== undefined) {
        const models = await exportModels(configuration, shared.imports.ImportedModules);
        await writeExportedFolder(models, output);
    }

    return EXIT_CODES.success;
}
