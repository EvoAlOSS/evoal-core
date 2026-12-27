import { constants } from 'node:fs';
import { access, readFile, stat } from 'node:fs/promises';
import { join, resolve } from 'node:path';
import { parseArgs } from 'node:util';

import { isMissingOrEmpty } from './exported-folder.js';

/** The option that prints the {@link USAGE}. */
export const HELP = '--help';

/** How the tool is called, for {@link HELP} and for a wrong call. */
export const USAGE = `Usage:
  evoal-lang check [<file>] [<options>]
  evoal-lang export [<file>] --output <folder> [<options>]
  evoal-lang ${HELP}
Options:
  --home <folder>         an installation of EvoAl, whose jars are searched for imported files
  --search-path <folder>  a folder that is searched for imported files, after the current folder
  --jar <file>            a jar that is searched for imported files, after the installation
  --module <name>         a DL module that is checked or exported as well, found as an import finds it
  --override <text>       changes a value of the file before its checks, e.g. "/algorithm/'size-of-population' := 40"
  --override-file <file>  a JSON array of strings, each an override, applied after those of --override
Each option except --home and --override-file can be repeated, the overrides apply in their order.
With --module and without overrides, the file can be left out.`;

/**
 * Wrong arguments of the tool, e.g. a file that cannot be read. The message says what is wrong.
 */
export class ArgumentError extends Error {
    /** Whether the call itself is wrong, so that the {@link USAGE} helps. */
    readonly isWrongCall: boolean;

    constructor(message: string, isWrongCall = false) {
        super(message);

        this.isWrongCall = isWrongCall;
    }
}

/**
 * What the tool does, with absolute paths.
 */
export interface Arguments {
    /** The configuration, none if only modules are given. */
    readonly file: string | undefined;
    /** The installation of EvoAl whose jars are searched for imported files, none if it is not given. */
    readonly home: string | undefined;
    /** The folder for the models, only of `export`. */
    readonly output: string | undefined;
    /** The folders that are searched for imported files, the current folder first. */
    readonly searchPath: readonly string[];
    /** The jars that are searched for imported files after the jars of the installation, in their order. */
    readonly jars: readonly string[];
    /** The names of the DL modules that are checked or exported with the file, e.g. `de.evoal.core.math`. */
    readonly modules: readonly string[];
    /**
     * The overrides of values of the file, in their order, e.g. `/algorithm/'size-of-population' := 40`: those of
     *   `--override`, then those of the file of `--override-file`.
     */
    readonly overrides: readonly string[];
}

/**
 * Reads the arguments and checks that the files and folders that they name can be used.
 *
 * @param args The arguments after the name of the tool.
 * @returns What the tool does.
 * @throws ArgumentError If the arguments are wrong.
 */
export async function argumentsOf(args: readonly string[]): Promise<Arguments> {
    const given = parse(args);
    // the checks use the paths that the tool uses later, the messages name the paths as they are given
    const file = given.file === undefined ? undefined : resolve(given.file);
    const home = given.home === undefined ? undefined : resolve(given.home);
    const output = given.output === undefined ? undefined : resolve(given.output);
    const searchPath = given.searchPath.map(folder => resolve(folder));
    const jars = given.jars.map(jar => resolve(jar));
    if(file !== undefined) {
        await checkFile(file, `The file ${given.file} cannot be read.`);
    }

    const overrideFile = given.overrideFile === undefined ? [] : await overridesOfFile(given.overrideFile);

    for(const [index, jar] of jars.entries()) {
        await checkFile(jar, `The jar ${given.jars[index]} of --jar cannot be read.`);
    }

    for(const [index, folder] of searchPath.entries()) {
        await checkFolder(folder, `The folder ${given.searchPath[index]} of --search-path is missing or no folder.`);
    }

    if(home !== undefined) {
        await checkFolder(join(home, 'modules'),
                          `The folder ${given.home} of --home is no installation of EvoAl: it has no folder modules.`);
    }

    if(output !== undefined) {
        await checkOutput(output, given.output!);
    }

    return {
        file,
        home,
        output,
        searchPath: [process.cwd(), ...searchPath],
        jars,
        modules: given.modules,
        overrides: [...given.overrides, ...overrideFile]
    };
}

/**
 * The arguments as they are given.
 */
interface GivenArguments {
    readonly file: string | undefined;
    readonly home: string | undefined;
    readonly output: string | undefined;
    readonly searchPath: readonly string[];
    readonly jars: readonly string[];
    readonly modules: readonly string[];
    readonly overrides: readonly string[];
    readonly overrideFile: string | undefined;
}

/**
 * @returns The arguments as they are given. The output folder is given if the command is `export`, and the file
 *   or at least one module is given. No path and no name is empty, but the files and folders can be missing.
 * @throws ArgumentError If the command is missing, the file and the modules are missing, an option is unknown, a
 *   path or a name is empty, `export` has no `--output` or `check` has one, or there are overrides without a file.
 */
function parse(args: readonly string[]): GivenArguments {
    const { positionals, values } = parseOptions(args);
    const [command, file, ...more] = positionals;
    if(command !== 'check' && command !== 'export') {
        const problem = command === undefined ? 'The command is missing.' : `Unknown command '${command}'.`;
        throw new ArgumentError(problem, true);
    }

    const { home, output, 'search-path': searchPath = [], jar: jars = [], module: modules = [] } = values;
    const overrides = values.override ?? [];
    const overrideFile = values['override-file'];
    if(file === undefined && modules.length === 0) {
        throw new ArgumentError('The file is missing.', true);
    }

    if(file === undefined && (overrides.length > 0 || overrideFile !== undefined)) {
        const option = overrides.length > 0 ? '--override' : '--override-file';
        throw new ArgumentError(`The file is missing: ${option} changes a value of the file.`, true);
    }

    if(more.length > 0) {
        throw new ArgumentError(`Only one file can be given, but there is also '${more[0]}'.`, true);
    }

    if((command === 'export') !== (values.output !== undefined)) {
        const problem = command === 'export' ? 'The command export needs --output.' : 'Only export has --output.';
        throw new ArgumentError(problem, true);
    }

    checkNotEmpty('The file', file);
    checkNotEmpty('The folder of --home', home);
    checkNotEmpty('The folder of --output', output);
    searchPath.forEach(folder => checkNotEmpty('A folder of --search-path', folder));
    jars.forEach(jar => checkNotEmpty('A file of --jar', jar));
    modules.forEach(name => checkNotEmpty('A name of --module', name));
    checkNotEmpty('The file of --override-file', overrideFile);

    return { file, home, output, searchPath, jars, modules, overrides, overrideFile };
}

/**
 * @returns The options and the other arguments.
 * @throws ArgumentError If an option is unknown or has no value.
 */
function parseOptions(args: readonly string[]) {
    try {
        return parseArgs({
            args: [...args],
            allowPositionals: true,
            options: {
                'home': { type: 'string' },
                'output': { type: 'string' },
                'search-path': { type: 'string', multiple: true },
                'jar': { type: 'string', multiple: true },
                'module': { type: 'string', multiple: true },
                'override': { type: 'string', multiple: true },
                'override-file': { type: 'string' }
            }
        });
    } catch(error) {
        throw new ArgumentError((error as Error).message, true);
    }
}

/**
 * Reads the overrides of `--override-file`: a JSON array of strings, each one override, in their order, e.g.
 *   `["/algorithm/'size-of-population' := 40"]`. The file spares a program that starts the tool the quoting of the
 *   overrides for the command line of its platform.
 *
 * @param givenFile The file as it is given, for the messages.
 * @returns The overrides.
 * @throws ArgumentError If the file cannot be read, is no valid JSON or no array of strings.
 */
async function overridesOfFile(givenFile: string): Promise<string[]> {
    const file = resolve(givenFile);
    const text = await readFile(file, 'utf-8').catch(() => {
        throw new ArgumentError(`The file ${givenFile} of --override-file cannot be read.`);
    });
    let overrides: unknown;
    try {
        overrides = JSON.parse(text);
    } catch(error) {
        throw new ArgumentError(`The file ${givenFile} of --override-file is no valid JSON: ${(error as Error).message}`);
    }

    if(!Array.isArray(overrides)) {
        throw new ArgumentError(`The file ${givenFile} of --override-file has no JSON array of strings.`);
    }

    const index = overrides.findIndex(override => typeof override !== 'string');
    if(index >= 0) {
        throw new ArgumentError(`The element ${index + 1} of the file ${givenFile} of --override-file is no string.`);
    }

    return overrides as string[];
}

/**
 * Rejects an empty path, e.g. of a variable of the shell that is not set. It would name the current folder.
 *
 * @param what What the path names, for the message.
 * @throws ArgumentError If the path is given and empty.
 */
function checkNotEmpty(what: string, path: string | undefined): void {
    if(path === '') {
        throw new ArgumentError(`${what} is empty.`, true);
    }
}

/**
 * @param message The message if the file cannot be read.
 * @throws ArgumentError If the file is missing, no file or cannot be read.
 */
async function checkFile(file: string, message: string): Promise<void> {
    const isFile = await stat(file).then(stats => stats.isFile(), () => false);
    const isReadable = await access(file, constants.R_OK).then(() => true, () => false);
    if(!isFile || !isReadable) {
        throw new ArgumentError(message);
    }
}

/**
 * @param message The message if there is no such folder.
 * @throws ArgumentError If there is no such folder.
 */
async function checkFolder(folder: string, message: string): Promise<void> {
    const isFolder = await stat(folder).then(stats => stats.isDirectory(), () => false);
    if(!isFolder) {
        throw new ArgumentError(message);
    }
}

/**
 * @param givenFolder The folder as it is given, for the messages.
 * @throws ArgumentError If the output folder has files in it, or is no folder.
 */
async function checkOutput(folder: string, givenFolder: string): Promise<void> {
    const isFree = await isMissingOrEmpty(folder).catch(() => {
        throw new ArgumentError(`The output ${givenFolder} is no folder or cannot be read.`);
    });
    if(!isFree) {
        throw new ArgumentError(`The output folder ${givenFolder} is not empty.`);
    }
}
