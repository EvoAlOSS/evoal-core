/**
 * Checks that the npm packages `@evoal/models`, `@evoal/language` and `@evoal/language-node` can be
 *   published and installed, as `scripts/publish.ts` publishes them: copies the three into a
 *   temporary folder with the version `<version of @evoal/language>-check.0`, as `stagePackages` of
 *   `scripts/packages.ts` does for publishing, packs the copies, installs the archives into an empty
 *   project and imports the packages there. Fails if a package contains a path that it has to leave
 *   out (the browser bundles, the bundled language server and its SBOM), if it lacks its `README.md`,
 *   the licence, `main`, `types`, a target of `exports` or `bin`, or a path that `files` of its
 *   `package.json` names (`checkPacked`, as `scripts/publish.ts` checks before publishing), if its
 *   `package.json` does not name its folder in the GitHub mirror as its repository, if the installed
 *   packages do not refer to each other by this version, if a source map of an installed package
 *   lacks the content of a source, if an import fails, if `@evoal/models` lacks the namespace of a
 *   model, if `@evoal/models/memory-model` lacks `FORMAT_VERSION`, the four schemas or a name of
 *   `models/src/memory-model/format.ts` with its value, if an object of definitions does not contain an object of expressions, or if the installed
 *   `evoal-lang` does not export a module. The packages have to be built and bundled before. The
 *   workspace stays unchanged.
 *
 * Usage: node scripts/check-packages.ts
 */
import { spawnSync } from 'node:child_process';
import { existsSync, mkdirSync, mkdtempSync, readdirSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { dirname, join, resolve, sep } from 'node:path';
import { fileURLToPath } from 'node:url';

import * as format from '../models/src/memory-model/format.ts';
import {
    checkPacked,
    type Manifest,
    namesRepositoryOf,
    PACKAGES,
    type PackedPackage,
    type SourceMap,
    sourcesWithoutContentOf,
    stagePackages
} from './packages.ts';

const ROOT = resolve(dirname(fileURLToPath(import.meta.url)), '..');

/**
 * The names that `models/src/memory-model/format.ts` exports at run time, by their names, as JSON: a
 *   string as it is, a pattern as its text (e.g. `/^target-[0-9]+$/`) and a function as `function`.
 */
const FORMAT_NAMES = formatNamesOf(format);

/**
 * Imports the packages and checks that they and `@evoal/language/export` export their main functions,
 *   that `@evoal/models` exports the namespace of each model, that `@evoal/models/memory-model` exports
 *   `FORMAT_VERSION`, the four schemas and every name that `format.ts` exports with its value (a function
 *   as a function), and that the factories of two models create objects that contain each other, as the
 *   test of `@evoal/models` does.
 */
const IMPORTS = `
const language = await import('@evoal/language');
const languageExport = await import('@evoal/language/export');
const node = await import('@evoal/language-node');
const models = await import('@evoal/models');
const memoryModel = await import('@evoal/models/memory-model');
const functions = {
    createEvoalServices: language.createEvoalServices,
    exportModels: languageExport.exportModels,
    createDefinitionSource: node.createDefinitionSource,
    startEvoalLanguageServer: node.startEvoalLanguageServer
};
for(const [name, value] of Object.entries(functions)) {
    if(typeof value !== 'function') {
        throw new Error(name + ' is not exported.');
    }
}
const namespaces = ['base', 'definitions', 'expressions', 'types', 'dl', 'ddl', 'ol', 'execution', 'generator', 'mll'];
const missing = namespaces.filter(name => typeof models[name] !== 'object' || models[name] === null);
if(missing.length > 0) {
    throw new Error('@evoal/models does not export the models ' + missing.join(', ') + '.');
}
const schemaKeys = Object.keys(memoryModel.SCHEMAS ?? {}).join(', ');
if(schemaKeys !== 'common, executionInformation, iteration, executionFinished') {
    throw new Error('@evoal/models/memory-model exports the schemas ' + schemaKeys + '.');
}
if(typeof memoryModel.FORMAT_VERSION !== 'string'
   || memoryModel.FORMAT_VERSION !== memoryModel.SCHEMAS.common.$defs.formatVersion.const) {
    throw new Error('@evoal/models/memory-model exports the format version ' + memoryModel.FORMAT_VERSION + '.');
}
const formatNames = ${FORMAT_NAMES};
const differingNames = Object.entries(formatNames).filter(([name, expected]) => {
    const value = memoryModel[name];
    if(typeof value === 'function') {
        return expected !== 'function';
    }
    if(value instanceof RegExp) {
        return expected !== String(value);
    }
    return value !== expected;
}).map(([name]) => name);
if(differingNames.length > 0) {
    throw new Error('@evoal/models/memory-model lacks or changes the names ' + differingNames.join(', ')
                    + ' of the format.');
}
const constant = models.definitions.DefinitionsFactoryImpl.eINSTANCE.createConstantDefinition();
const literal = models.expressions.ExpressionsFactoryImpl.eINSTANCE.createStringLiteral();
constant.setValue(literal);
if(literal.eContainer() !== constant) {
    throw new Error('A constant of definitions does not contain its value, a literal of expressions.');
}`;

const version = `${manifestOf(join(ROOT, PACKAGES[0].folder)).version}-check.0`;
const folder = mkdtempSync(join(tmpdir(), 'evoal-packages-'));
try {
    const staged = join(folder, 'staged');
    stagePackages(ROOT, version, staged);
    const packed = pack(staged, join(folder, 'packs'));
    checkPacked(packed, published => manifestOf(join(staged, published.folder)));

    const project = join(folder, 'project');
    mkdirSync(project);
    writeFileSync(join(project, 'package.json'), JSON.stringify({ name: 'check', private: true, type: 'module' }));
    run('npm', ['install', '--no-audit', '--no-fund', '--prefer-offline',
                ...packed.map(archive => join(folder, 'packs', archive.filename))], project);
    checkInstalled(project);
    checkRepositories(project);
    checkSourceMaps(project);
    run(process.execPath, ['--input-type=module', '--eval', IMPORTS], project);
    checkTool(project);
    console.log(`The packages ${PACKAGES.map(published => published.name).join(', ')} ${version} install and load.`);
} finally {
    rmSync(folder, { recursive: true, force: true });
}

/**
 * @param module The names that a module exports at run time.
 * @returns The names as the JSON of an object: a string as it is, a pattern as its text and a function as
 *   `function`.
 */
function formatNamesOf(module: Record<string, unknown>): string {
    const entries = Object.entries(module).map(([name, value]) => {
        if(typeof value === 'function') {
            return [name, 'function'];
        }

        return [name, value instanceof RegExp ? String(value) : value];
    });
    const names = Object.fromEntries(entries);

    return JSON.stringify(names);
}

/**
 * @throws Error If an installed package does not have the version, if it does not depend on the other
 *   packages in this exact version, or if it has its own copy of one.
 */
function checkInstalled(project: string): void {
    const names = new Set(PACKAGES.map(published => published.name));
    for(const { name } of PACKAGES) {
        const installed = join(project, 'node_modules', name);
        const manifest = manifestOf(installed);
        const wrong = Object.entries(manifest.dependencies ?? {})
                            .filter(([dependency, range]) => names.has(dependency) && range !== version);
        if(manifest.version !== version || wrong.length > 0) {
            throw new Error(`The installed package ${name} has the version ${manifest.version} and the dependencies `
                            + `${JSON.stringify(manifest.dependencies)}, expected ${version}.`);
        }

        const copies = [...names].filter(dependency => existsSync(join(installed, 'node_modules', dependency)));
        if(copies.length > 0) {
            throw new Error(`The installed package ${name} has its own copy of ${copies.join(', ')}.`);
        }
    }
}

/**
 * @throws Error If the `package.json` of an installed package does not name the GitHub mirror of core
 *   and the folder of the package as its repository.
 */
function checkRepositories(project: string): void {
    for(const published of PACKAGES) {
        const manifest = manifestOf(join(project, 'node_modules', published.name));
        if(!namesRepositoryOf(manifest, published)) {
            throw new Error(`The installed package ${published.name} has the repository `
                            + `${JSON.stringify(manifest.repository)}, expected its folder in the GitHub mirror.`);
        }
    }
}

/**
 * Checks the source maps of the installed packages, without those of the npm packages in a nested
 *   `node_modules`.
 *
 * @throws Error If an installed package has no source map, or if a source map lacks the content of a
 *   source: the packages leave out `src/`, so the maps have to contain their sources.
 */
function checkSourceMaps(project: string): void {
    for(const { name } of PACKAGES) {
        const installed = join(project, 'node_modules', name);
        const maps = readdirSync(installed, { recursive: true, encoding: 'utf-8' })
                         .filter(path => path.endsWith('.js.map'))
                         .filter(path => !isInNodeModules(path));
        if(maps.length === 0) {
            throw new Error(`The installed package ${name} has no source map.`);
        }

        const incomplete = maps.filter(path => sourcesWithoutContentOf(sourceMapOf(join(installed, path))).length > 0);
        if(incomplete.length > 0) {
            throw new Error(`The source maps ${incomplete.join(', ')} of ${name} lack the content of their sources.`);
        }
    }
}

/**
 * Starts the installed command-line tool `evoal-lang`, as a user of the packages does: it exports a module.
 *
 * @throws Error If the tool is not installed or fails, or if the folder lacks the index or the model.
 */
function checkTool(project: string): void {
    writeFileSync(join(project, 'test.dl'), "module 'test' { const real 'x' := 1.0; }");
    run(join(project, 'node_modules', '.bin', 'evoal-lang'), ['export', 'test.dl', '--output', 'models'], project);

    const missing = ['index.json', '0.xmi', '0.json'].filter(file => !existsSync(join(project, 'models', file)));
    if(missing.length > 0) {
        throw new Error(`The installed evoal-lang did not write ${missing.join(', ')}.`);
    }
}

/**
 * @param path A path relative to the folder of an installed package.
 * @returns Whether the path lies in a nested `node_modules`, i.e. in another npm package.
 */
function isInNodeModules(path: string): boolean {
    return path.split(sep).includes('node_modules');
}

/**
 * @returns The version, the dependencies and the repository of the `package.json` in the folder.
 */
function manifestOf(packageFolder: string): Manifest {
    return JSON.parse(readFileSync(join(packageFolder, 'package.json'), 'utf-8')) as Manifest;
}

/**
 * @returns The packed packages of the copies in the staged folder, whose archives are in the
 *   destination.
 */
function pack(staged: string, destination: string): PackedPackage[] {
    mkdirSync(destination, { recursive: true });

    const folders = PACKAGES.map(published => join(staged, published.folder));
    const output = run('npm', ['pack', '--json', '--pack-destination', destination, ...folders], ROOT);

    return JSON.parse(output) as PackedPackage[];
}

/**
 * @returns The source map in the file.
 */
function sourceMapOf(file: string): SourceMap {
    return JSON.parse(readFileSync(file, 'utf-8')) as SourceMap;
}

/**
 * @returns The output of the command.
 * @throws Error If the command fails.
 */
function run(command: string, args: readonly string[], cwd: string): string {
    const result = spawnSync(command, args, { cwd, encoding: 'utf-8' });
    if(result.error !== undefined) {
        throw result.error;
    }

    if(result.status !== 0) {
        throw new Error(`${command} ${args[0]} failed in ${cwd}:\n${result.stdout}${result.stderr}`);
    }

    return result.stdout;
}
