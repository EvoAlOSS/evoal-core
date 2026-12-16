/**
 * Bundles the language server, `src/main.ts`, and the command-line tool `evoal-lang`, `src/cli/main.ts`, each
 *   with the packages it uses into one file for Node, `main.cjs` and `evoal-lang.cjs`, in the given folder
 *   (default `out/language-server`). Next to them, the folder `licenses` gets one file for each npm package that
 *   one of the two files bundles, with its name, version and licence and the texts of its licence and notice
 *   files. The CycloneDX SBOM of these packages is written next to the folder, e.g.
 *   `out/language-server.cdx.json`, for the dependency scanning and the release. The packages of EvoAl
 *   (`@evoal/*`) are bundled as well, but are not listed. The banner of the files and the SBOM name the version
 *   that the server reports (see `scripts/write-version.ts`).
 *
 * Fails if a bundled package has no licence file, so that a package without one is not shipped
 *   unnoticed, and if its licence is not one SPDX id for which core.main has a licence text (see
 *   `scripts/licences.ts`), so that the release can ship the text of every licence.
 *
 * Usage: node scripts/bundle-server.ts [<folder>]   (the folder is deleted first)
 */
import { randomUUID } from 'node:crypto';
import { mkdirSync, readdirSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

import { build } from 'esbuild';

import { ENTRY_POINTS } from './entry-points.ts';
import { checkedLicenceOf, knownLicenceIdsOf } from './licences.ts';

/** A bundled npm package. */
interface BundledPackage {
    readonly folder: string;
    readonly licence: string;
    readonly name: string;
    readonly version: string;
}

/** The files of a package with its licence and notices, e.g. `LICENSE`, `LICENSE.md` or `NOTICE`. */
const LICENCE_FILE = /^(licen[cs]e|copying|notice|thirdpartynotices)([.-].*)?$/i;
/** The folder of the installed packages in a path of esbuild's metafile. */
const NODE_MODULES = 'node_modules/';
const PACKAGE_FOLDER = resolve(dirname(fileURLToPath(import.meta.url)), '..');

const outputFolder = resolve(process.argv[2] ?? join(PACKAGE_FOLDER, 'out/language-server'));
const { name: serverPackage, version: packageVersion } = packageJsonOf(PACKAGE_FOLDER);
/** The version of the server, as `scripts/write-version.ts` writes it for the server. */
const version = process.env.EVOAL_SERVER_VERSION?.trim() || packageVersion;

rmSync(outputFolder, { recursive: true, force: true });
const result = await build({
    absWorkingDir: PACKAGE_FOLDER,
    banner: { js: `// EvoAl ${version}. The licences of the bundled packages are in licenses/.` },
    bundle: true,
    entryPoints: ENTRY_POINTS,
    format: 'cjs',
    logLevel: 'warning',
    metafile: true,
    outdir: outputFolder,
    outExtension: { '.js': '.cjs' },
    platform: 'node',
    target: 'node26'
});
const packages = bundledPackagesOf(Object.keys(result.metafile.inputs));
writeLicences(packages);
writeSbom(packages);
const files = Object.keys(ENTRY_POINTS).map(name => `${name}.cjs`).join(' and ');
console.log(`${outputFolder}: ${files} with ${packages.length} bundled npm packages`);

/**
 * @param inputs The paths of the bundled files, relative to the package folder.
 * @returns The npm packages of the bundled files, except EvoAl's, in the order of their names.
 */
function bundledPackagesOf(inputs: string[]): BundledPackage[] {
    const folders = new Set(inputs.map(packageFolderOf).filter(folder => folder !== undefined));
    const knownIds = knownLicenceIdsOf();

    return [...folders].map(folder => ({ folder, ...packageJsonOf(folder) }))
                       .filter(json => !json.name.startsWith('@evoal/'))
                       .map(json => {
                           const licence = checkedLicenceOf(json.name, json.version, json.license, knownIds);

                           return { folder: json.folder, licence, name: json.name, version: json.version };
                       })
                       .toSorted((first, second) => first.name.localeCompare(second.name));
}

/**
 * @returns The texts of the licence and notice files of the package.
 * @throws Error If the package has no licence file.
 */
function licenceTextsOf(bundled: BundledPackage): string[] {
    const files = readdirSync(bundled.folder).filter(file => LICENCE_FILE.test(file)).toSorted();
    if(files.length === 0) {
        throw new Error(`The package ${bundled.name} ${bundled.version} in ${bundled.folder} has no licence file.`);
    }

    return files.map(file => readFileSync(join(bundled.folder, file), 'utf-8').trim());
}

/**
 * @param input The path of a bundled file, e.g. `../node_modules/@scope/name/lib/index.js`.
 * @returns The absolute folder of the installed package of the file, or `undefined` if the file is
 *   not in an installed package.
 */
function packageFolderOf(input: string): string | undefined {
    const start = input.lastIndexOf(NODE_MODULES);
    if(start < 0) {
        return undefined;
    }

    const parts = input.substring(start + NODE_MODULES.length).split('/');
    const nameParts = parts[0].startsWith('@') ? parts.slice(0, 2) : parts.slice(0, 1);

    return resolve(PACKAGE_FOLDER, input.substring(0, start + NODE_MODULES.length), ...nameParts);
}

/**
 * @returns The name, version and licence in the `package.json` of the folder. The licence is what
 *   the file states, e.g. an object in old packages.
 */
function packageJsonOf(folder: string): { name: string, version: string, license?: unknown } {
    return JSON.parse(readFileSync(join(folder, 'package.json'), 'utf-8')) as {
        name: string,
        version: string,
        license?: unknown
    };
}

/**
 * @returns The package URL of an npm package, e.g. `pkg:npm/%40scope/name@1.0.0`.
 */
function purlOf(name: string, version: string): string {
    return `pkg:npm/${name.replace(/^@/, '%40')}@${version}`;
}

/**
 * Writes `licenses/<name>.txt` for each bundled package.
 */
function writeLicences(packages: readonly BundledPackage[]): void {
    for(const bundled of packages) {
        const file = join(outputFolder, 'licenses', `${bundled.name}.txt`);
        const header = [`Package: ${bundled.name}`, `Version: ${bundled.version}`, `Licence: ${bundled.licence}`];
        mkdirSync(dirname(file), { recursive: true });
        writeFileSync(file, [header.join('\n'), ...licenceTextsOf(bundled)].join('\n\n') + '\n');
    }
}

/**
 * Writes the CycloneDX SBOM of the bundled packages next to the output folder.
 */
function writeSbom(packages: readonly BundledPackage[]): void {
    const serverPurl = purlOf(serverPackage, version);
    const components = packages.map(bundled => {
        const purl = purlOf(bundled.name, bundled.version);

        return {
            type: 'library',
            'bom-ref': purl,
            name: bundled.name,
            version: bundled.version,
            purl,
            licenses: [{ license: { id: bundled.licence } }]
        };
    });
    const sbom = {
        bomFormat: 'CycloneDX',
        specVersion: '1.6',
        serialNumber: `urn:uuid:${randomUUID()}`,
        version: 1,
        metadata: {
            timestamp: new Date().toISOString(),
            component: { type: 'application', 'bom-ref': serverPurl, name: serverPackage, version, purl: serverPurl }
        },
        components,
        dependencies: [{ ref: serverPurl, dependsOn: components.map(component => component['bom-ref']) }]
    };
    writeFileSync(`${outputFolder}.cdx.json`, JSON.stringify(sbom, undefined, 2) + '\n');
}
