/**
 * Generates the TypeScript classes of the language models into `src/generated/<model>/` with TypeMF,
 *   from the `.ecore` files of `de.evoal.languages.models`: runs `typemf-generate` with the config
 *   `typemf/<model>.typemf-generator.json` of each model, and writes an `index.ts` into the folder
 *   of each model that exports all of its files, since TypeMF writes none. Removes `src/generated/`
 *   first, so that no file of an earlier run stays. Stops at the first model that TypeMF does not
 *   generate, after TypeMF's message, with its exit code.
 *
 * Usage: node scripts/generate.ts
 */
import { spawnSync } from 'node:child_process';
import { readdirSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const PACKAGE_FOLDER = join(dirname(fileURLToPath(import.meta.url)), '..');
const GENERATED_FOLDER = join(PACKAGE_FOLDER, 'src/generated');

/** The language models, each after the models that its `.ecore` file refers to, where possible. */
const MODELS = ['base', 'definitions', 'expressions', 'types', 'dl', 'ddl', 'ol', 'execution', 'generator', 'mll'];

const generator = generatorCli();
rmSync(GENERATED_FOLDER, { recursive: true, force: true });
for(const model of MODELS) {
    const config = join('typemf', `${model}.typemf-generator.json`);
    const result = spawnSync(process.execPath, [generator.cli, config, '--no-discover'],
                             { cwd: PACKAGE_FOLDER, stdio: 'inherit' });
    if(result.status !== 0) {
        console.error(`TypeMF ${generator.version} did not generate the model ${model} (${config}), see its `
                      + 'message above. The models after it are not generated.');
        process.exit(result.status ?? 1);
    }

    writeIndex(join(GENERATED_FOLDER, model));
}

/** @returns The path of the command `typemf-generate` of the installed `@typemf/generator`, and its version. */
function generatorCli(): { cli: string, version: string } {
    const folder = join(dirname(fileURLToPath(import.meta.resolve('@typemf/generator'))), '..');
    const manifest = JSON.parse(readFileSync(join(folder, 'package.json'), 'utf-8')) as {
        bin: Record<string, string>,
        version: string
    };

    return { cli: join(folder, manifest.bin['typemf-generate']), version: manifest.version };
}

/** Writes `index.ts` into the folder of a generated model, which exports every TypeScript file in it. */
function writeIndex(folder: string): void {
    const files = readdirSync(folder, { recursive: true, encoding: 'utf-8' })
                      .map(path => path.replaceAll('\\', '/'))
                      .filter(path => path.endsWith('.ts') && path !== 'index.ts')
                      .sort();
    writeFileSync(join(folder, 'index.ts'), [
        '// Written by scripts/generate.ts. Do not edit.',
        '',
        ...files.map(path => `export * from './${path.replace(/\.ts$/, '.js')}';`),
        ''
    ].join('\n'));
}
