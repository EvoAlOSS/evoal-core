/**
 * The publishing of the npm packages `@evoal/models`, `@evoal/language` and `@evoal/language-node` to
 *   core's npm registry (#392): the version and the dist-tag of a pipeline, the copies of the packages
 *   with the exact versions by which they refer to each other, the publishing of the packages that the
 *   registry does not hold yet after a check of the files of their packed copies, the wait until GitLab
 *   shows the dist-tag `ci` of a published version, and the dist-tag `develop`, which never moves back
 *   to an older pipeline. `scripts/publish.ts` publishes, `scripts/check-packages.ts` checks the packed
 *   packages.
 */
import { copyFileSync, cpSync, readFileSync, writeFileSync } from 'node:fs';
import { basename, join } from 'node:path';

/** A package of the workspace that is published. */
export interface PublishedPackage {
    /** The paths in the package folder that the package leaves out, a folder ends with `/`. */
    readonly excluded: readonly string[];
    /** The folder of the package in the workspace. */
    readonly folder: string;
    /** The name of the package. */
    readonly name: string;
}

/**
 * The published packages, each after the packages it depends on: `@evoal/language` depends on
 *   `@evoal/models`, and `@evoal/language-node` on `@evoal/language`. `npm run bundle` writes the
 *   browser bundles and the language server into `out/`, and `files` of their `package.json` leaves
 *   them out: they bundle other npm packages without their licences.
 */
export const PACKAGES: readonly PublishedPackage[] = [
    { name: '@evoal/models', folder: 'models', excluded: ['out/browser/'] },
    { name: '@evoal/language', folder: 'language', excluded: ['out/browser/'] },
    {
        name: '@evoal/language-node',
        folder: 'language-node',
        excluded: ['out/language-server/', 'out/language-server.cdx.json']
    }
];

/** The licence of core, relative to the workspace, which each package contains as `LICENCE_FILE`. */
const LICENCE = join('..', '..', 'LICENSE.md');

/** The name of the licence file in a package, one that npm always packs. */
export const LICENCE_FILE = 'LICENSE';

/** The files that every packed package contains besides those that `files` of its `package.json` names. */
export const REQUIRED_FILES: readonly string[] = ['package.json', 'README.md', LICENCE_FILE];

/** The Git repository of the packages: the GitHub mirror of core. */
export const REPOSITORY_URL = 'git+https://github.com/EvoAlOSS/evoal-core.git';

/** The folder of the workspace in the repository. */
const WORKSPACE_FOLDER = 'src/languages-ts';

/**
 * The dist-tag with which a pipeline of `develop` publishes its version. `npm publish` always sets a
 *   dist-tag, and setting `develop` directly could move it back to an older pipeline that finished
 *   later. The job moves `develop` afterwards with `npm dist-tag add`, only to a newer pipeline.
 */
export const CI_DIST_TAG = 'ci';

/**
 * How long `waitForCiTags` waits until GitLab shows the dist-tag `ci` of a published version, in
 *   milliseconds.
 */
export interface CiTagWait {
    /** The time between two reads of the dist-tags. */
    readonly interval: number;
    /** The longest wait for all packages together. */
    readonly timeout: number;
}

/**
 * The wait for the dist-tag `ci`: GitLab processes an npm upload asynchronously, and `npm dist-tag`
 *   answers E404 for the package for about 2 seconds after `npm publish`.
 */
export const CI_TAG_WAIT: CiTagWait = { interval: 3000, timeout: 60000 };

/** Waits the milliseconds. */
export type Sleep = (milliseconds: number) => void;

/** The version and the dist-tag under which the packages of a pipeline are published. */
export interface Publication {
    /**
     * The dist-tag that names the version when the publication ends. `latest` is set by publishing,
     *   `develop` is moved to the version after publishing with `CI_DIST_TAG`, only to a newer pipeline.
     */
    readonly distTag: 'develop' | 'latest';
    readonly version: string;
}

/** The `repository` of a `package.json`. */
export interface Repository {
    readonly directory?: string;
    readonly type?: string;
    readonly url?: string;
}

/**
 * A value in the `exports` of a `package.json`: the path of a file, `null` for a name that cannot be
 *   imported, several values in their order, or values by the name of an import or by a condition.
 */
export type ExportTarget = string | null | readonly ExportTarget[] | { readonly [name: string]: ExportTarget };

/** The `package.json` of a package, as far as the publishing reads and changes it. */
export interface Manifest {
    /** The file of the command, or the file of each command by its name. */
    bin?: Readonly<Record<string, string>> | string;
    dependencies?: Record<string, string>;
    /** The files that can be imported, by their names in an import. */
    exports?: ExportTarget;
    /** The paths that the package contains, `!` leaves a path out. */
    files?: readonly string[];
    main?: string;
    repository?: Repository | string;
    types?: string;
    version: string;
}

/** A package as `npm pack --json` reports it. */
export interface PackedPackage {
    readonly filename: string;
    readonly files: readonly { readonly path: string }[];
    readonly name: string;
}

/** A source map, e.g. `out/index.js.map`. */
export interface SourceMap {
    readonly sources: readonly string[];
    readonly sourcesContent?: readonly (string | null)[];
}

/** The result of an npm command. */
export interface NpmResult {
    readonly status: number | null;
    readonly stderr: string;
    readonly stdout: string;
}

/** Runs npm with the arguments in the folder of the workspace. */
export type Npm = (args: readonly string[]) => NpmResult;

/** A release version of EvoAl, e.g. `2027.4.0`. */
const RELEASE_VERSION = /^\d+\.\d+\.\d+$/;

/** The number of a pipeline, `CI_PIPELINE_IID`. */
const PIPELINE_NUMBER = /^[1-9]\d*$/;

/** A version of `develop`, e.g. `2027.4.0-dev.123`, with the number of its pipeline. */
const DEVELOP_VERSION = /^\d+\.\d+\.\d+-dev\.([1-9]\d*)$/;

/** The error code of npm for a package or a version that the registry does not have. */
const NOT_FOUND = /\bE404\b/;

/** A line of `npm dist-tag ls`: a dist-tag and the version it names, e.g. `develop: 2027.4.0-dev.12`. */
const DIST_TAG_LINE = /^([^\s:]+):\s+(\S+)$/;

/**
 * @param env The variables of the CI job: `CI_COMMIT_TAG`, `CI_COMMIT_BRANCH`, `MAVEN_VERSION` and
 *   `CI_PIPELINE_IID`.
 * @returns For a tag, the version of the tag (as `ci/change-version-number.sh` sets it for the
 *   DSLs) with the dist-tag `latest`. For the branch `develop`, the release version of
 *   `MAVEN_VERSION` (`2027.4.0` of `2027.4.0-rc1-SNAPSHOT`) with `-dev.<CI_PIPELINE_IID>` and the
 *   dist-tag `develop`, which `moveDevelopTags` moves after `publishMissing` published with `ci`.
 * @throws Error For a tag that is not a release version or that differs from `MAVEN_VERSION`, for
 *   another branch (e.g. `release`), or if a variable of `develop` is missing or malformed.
 */
export function publicationOf(env: Readonly<Record<string, string | undefined>>): Publication {
    const tag = env.CI_COMMIT_TAG?.trim() ?? '';
    const mavenVersion = env.MAVEN_VERSION?.trim() ?? '';
    if(tag !== '') {
        if(!RELEASE_VERSION.test(tag)) {
            throw new Error(`The tag '${tag}' is not a release version like 2027.4.0, so the packages are not `
                            + 'published.');
        }

        if(tag !== mavenVersion) {
            throw new Error(`The tag '${tag}' differs from MAVEN_VERSION '${mavenVersion}' of .gitlab-ci.yml: the `
                            + 'packages would have the version of the tag and the language server they bundle would '
                            + 'report MAVEN_VERSION.');
        }

        return { distTag: 'latest', version: tag };
    }

    const branch = env.CI_COMMIT_BRANCH?.trim() ?? '';
    if(branch !== 'develop') {
        throw new Error(`The packages are published from tags and from the branch develop only, not from '${branch}'.`);
    }

    const releaseVersion = mavenVersion.split('-')[0];
    if(!RELEASE_VERSION.test(releaseVersion)) {
        throw new Error(`MAVEN_VERSION '${mavenVersion}' does not start with a release version like 2027.4.0.`);
    }

    const pipeline = env.CI_PIPELINE_IID?.trim() ?? '';
    if(!PIPELINE_NUMBER.test(pipeline)) {
        throw new Error(`CI_PIPELINE_IID '${pipeline}' is not the number of a pipeline.`);
    }

    return { distTag: 'develop', version: `${releaseVersion}-dev.${pipeline}` };
}

/**
 * @param manifest The `package.json` of a published package.
 * @param version The version, e.g. `2027.4.0-dev.123`.
 * @returns The manifest with the version, and with the dependencies on the other published packages
 *   set to the same exact version. Everything else is unchanged.
 */
export function withVersion<T extends Manifest>(manifest: T, version: string): T {
    const names = new Set(PACKAGES.map(published => published.name));
    const dependencies = Object.fromEntries(Object.entries(manifest.dependencies ?? {})
                                                  .map(([name, range]) => [name, names.has(name) ? version : range]));

    return manifest.dependencies === undefined ? { ...manifest, version } : { ...manifest, version, dependencies };
}

/**
 * Copies the published packages into the destination, each into its folder (e.g. `language`), with
 *   everything but `node_modules`, adds core's licence (`LICENSE.md` of the repository) to each copy as
 *   `LICENCE_FILE`, and sets the versions in the copies as `withVersion` does. The workspace stays
 *   unchanged, also if packing or publishing the copies is interrupted.
 *
 * @param root The folder of the workspace, `src/languages-ts` of the repository.
 * @param version The version of the packages.
 * @param destination The folder of the copies, e.g. a new temporary folder.
 */
export function stagePackages(root: string, version: string, destination: string): void {
    const licence = join(root, LICENCE);
    for(const { folder } of PACKAGES) {
        const target = join(destination, folder);
        cpSync(join(root, folder), target, { recursive: true, filter: path => basename(path) !== 'node_modules' });
        copyFileSync(licence, join(target, LICENCE_FILE));

        const file = join(target, 'package.json');
        const manifest = JSON.parse(readFileSync(file, 'utf-8')) as Manifest;
        const versioned = withVersion(manifest, version);
        writeFileSync(file, JSON.stringify(versioned, undefined, 4) + '\n');
    }
}

/**
 * @param url A URL, e.g. of the archive of a package.
 * @param registry The URL of the registry.
 * @returns Whether the URL lies in the registry, compared after normalising both URLs (e.g. the case
 *   of the host and a default port), and with a trailing `/` of the registry.
 */
export function isInRegistry(url: string, registry: string): boolean {
    const normalisedRegistry = new URL(registry).href.replace(/\/?$/, '/');
    const normalisedUrl = new URL(url).href;

    return normalisedUrl.startsWith(normalisedRegistry);
}

/**
 * @param npm Runs npm.
 * @param name The name of the package.
 * @param version The version.
 * @param registry The URL of the registry.
 * @returns Whether the registry holds the version of the package.
 * @throws Error If npm fails for another reason than a package that the registry does not have, or if
 *   the archive of the version lies in another registry: GitLab forwards requests for packages that it
 *   does not know to npmjs.org, where EvoAl holds the scope `@evoal`. Such a version, e.g. one
 *   published there by hand, is neither published over nor skipped.
 */
export function isPublished(npm: Npm, name: string, version: string, registry: string): boolean {
    const id = `${name}@${version}`;
    const result = npm(['view', id, 'dist.tarball', '--json', '--registry', registry]);
    if(result.status !== 0) {
        if(isNotFound(result)) {
            return false;
        }

        throw new Error(`npm view ${id} failed: ${errorOutputOf(result)}`);
    }

    const output = result.stdout.trim();
    if(output === '') {
        return false;
    }

    const tarball = JSON.parse(output) as unknown;
    if(typeof tarball !== 'string') {
        throw new Error(`npm view ${id} returned ${output} instead of the URL of its archive.`);
    }

    if(!isInRegistry(tarball, registry)) {
        throw new Error(`${id} exists, but its archive ${tarball} is not in the registry ${registry}: the registry `
                        + 'forwards requests for packages that it does not know, e.g. to npmjs.org, where EvoAl '
                        + 'holds the scope @evoal. The package is neither published nor skipped. Check who published '
                        + 'it there.');
    }

    return true;
}

/**
 * @param output The output of `npm dist-tag ls`, one line `<dist-tag>: <version>` per dist-tag.
 * @returns The versions by their dist-tags, empty if the output names none.
 */
export function distTagsOf(output: string): Map<string, string> {
    const entries = output.split(/\r?\n/)
                          .map(line => DIST_TAG_LINE.exec(line.trim()))
                          .filter(match => match !== null)
                          .map(match => [match[1], match[2]] as const);

    return new Map(entries);
}

/**
 * @param version A version of `develop`, e.g. `2027.4.0-dev.12`.
 * @param current The version that the dist-tag `develop` names, empty if there is none.
 * @returns Whether `develop` moves to the version: if it names no version or that of an older
 *   pipeline. The pipeline numbers decide, not the release versions: the number of a pipeline grows
 *   with every pipeline of the project.
 * @throws Error If a version is not a version of `develop`.
 */
export function movesDevelop(version: string, current: string): boolean {
    const pipeline = pipelineNumberOf(version);
    if(current === '') {
        return true;
    }

    const currentPipeline = pipelineNumberOf(current);

    return pipeline > currentPipeline;
}

/**
 * Waits until `npm dist-tag ls` shows that the dist-tag `ci` of each package names the version, in
 *   the order of the names: GitLab processes an npm upload asynchronously and creates the dist-tag a
 *   few seconds after `npm publish`, and until then `npm dist-tag` answers E404 for a new package.
 *   The job reads `develop` and moves it only after the wait. The resource group of the job runs one
 *   publish job at a time, so no other job moves `ci` in the meantime.
 *
 * @param npm Runs npm.
 * @param names The packages that the job published, as `publishMissing` returns them. A skipped
 *   package is not waited for: its `ci` may name a newer pipeline after an earlier job.
 * @param version The version of `develop` that the job published, e.g. `2027.4.0-dev.12`.
 * @param registry The URL of the registry.
 * @param log Reports a wait.
 * @param sleep Waits between two reads.
 * @param wait The time between two reads and the longest wait for all packages together.
 * @throws Error If `ci` does not name the version of a package within the longest wait, with a
 *   message that a retry of the job moves `develop`, or if npm fails for another reason than a
 *   package that the registry does not show yet.
 */
export function waitForCiTags(npm: Npm,
                              names: readonly string[],
                              version: string,
                              registry: string,
                              log: (message: string) => void,
                              sleep: Sleep,
                              wait: CiTagWait = CI_TAG_WAIT): void {
    let waited = 0;
    for(const name of names) {
        const waitedBefore = waited;
        let current = distTagVersionOf(npm, name, CI_DIST_TAG, registry);
        while(current !== version) {
            if(waited + wait.interval > wait.timeout) {
                const shown = current === '' ? 'shows no dist-tag ci' : `shows ci at ${current}`;
                throw new Error(`${name}@${version} is published with the dist-tag ci, but GitLab has not shown it `
                                + `after ${secondsOf(waited)} seconds (npm dist-tag ls ${shown}): GitLab processes `
                                + 'an npm upload asynchronously. A retry of the job moves the dist-tag develop.');
            }

            if(waited === waitedBefore) {
                log(`GitLab does not show the dist-tag ci of ${name} at ${version} yet, waiting.`);
            }

            sleep(wait.interval);
            waited += wait.interval;
            current = distTagVersionOf(npm, name, CI_DIST_TAG, registry);
        }

        if(waited > waitedBefore) {
            log(`The dist-tag ci of ${name} names ${version} after ${secondsOf(waited - waitedBefore)} seconds.`);
        }
    }
}

/**
 * Moves the dist-tag `develop` of each package, in the order of `PACKAGES`, to the version, unless it
 *   names the version or a newer pipeline already, so that a pipeline of `develop` that finishes late
 *   does not move it back. A retry of the job moves it as well.
 *
 * @param npm Runs npm.
 * @param version The version of `develop` that the job published, e.g. `2027.4.0-dev.12`.
 * @param registry The URL of the registry.
 * @param log Reports where `develop` moves or stays.
 * @throws Error If the version or the version that `develop` names is not a version of `develop`, or
 *   if npm fails.
 */
export function moveDevelopTags(npm: Npm, version: string, registry: string, log: (message: string) => void): void {
    PACKAGES.forEach(({ name }) => moveDevelopTag(npm, name, version, registry, log));
}

/**
 * Ends a publication after `publishMissing`. For `develop`, it waits until GitLab shows the dist-tag
 *   `ci` of the packages that the job published (`waitForCiTags`) and then moves `develop`
 *   (`moveDevelopTags`). A dry run publishes nothing and moves nothing. A tag ends with publishing:
 *   `npm publish` set `latest`, and nothing reads the dist-tags afterwards.
 *
 * @param npm Runs npm.
 * @param publication The version and the dist-tag.
 * @param published The packages that `publishMissing` published.
 * @param registry The URL of the registry.
 * @param log Reports the wait and where `develop` moves or stays.
 * @param sleep Waits between two reads of the dist-tags.
 * @param dryRun Whether `publishMissing` only reported what it would publish.
 * @throws Error As `waitForCiTags` and `moveDevelopTags` do.
 */
export function finishPublication(npm: Npm,
                                  publication: Publication,
                                  published: readonly string[],
                                  registry: string,
                                  log: (message: string) => void,
                                  sleep: Sleep,
                                  dryRun = false): void {
    if(publication.distTag !== 'develop') {
        return;
    }

    if(dryRun) {
        log('A dry run does not move the dist-tag develop.');

        return;
    }

    waitForCiTags(npm, published, publication.version, registry, log, sleep);
    moveDevelopTags(npm, publication.version, registry, log);
}

/**
 * Publishes the packages in the order of `PACKAGES`, except those whose version the registry holds
 *   already, so that a retry of the job publishes only what is missing. A tag publishes with the
 *   dist-tag `latest`, `develop` with the dist-tag `ci` (`finishPublication` moves `develop` afterwards).
 *
 * @param npm Runs npm.
 * @param publication The version and the dist-tag.
 * @param staged The folder with the copies of the packages, as `stagePackages` writes them.
 * @param registry The URL of the registry.
 * @param log Reports what is published and skipped.
 * @param dryRun Whether npm only reports what it would publish (`npm publish --dry-run`).
 * @returns The names of the published packages, in a dry run those that npm would publish.
 * @throws Error If npm fails.
 */
export function publishMissing(npm: Npm,
                               publication: Publication,
                               staged: string,
                               registry: string,
                               log: (message: string) => void,
                               dryRun = false): string[] {
    const distTag = publication.distTag === 'develop' ? CI_DIST_TAG : publication.distTag;
    const dryRunNote = dryRun ? ' (dry run)' : '';
    const published: string[] = [];
    for(const { folder, name } of PACKAGES) {
        const id = `${name}@${publication.version}`;
        if(isPublished(npm, name, publication.version, registry)) {
            log(`${id} is published already, skipped.`);
            continue;
        }

        const args = ['publish', join(staged, folder), '--tag', distTag, '--registry', registry];
        runNpm(npm, dryRun ? [...args, '--dry-run'] : args, `npm publish of ${id}`);
        log(`${id} published with the dist-tag ${distTag}${dryRunNote}.`);
        published.push(name);
    }

    return published;
}

/**
 * @param map A source map.
 * @returns The sources whose content the map does not contain.
 */
export function sourcesWithoutContentOf(map: SourceMap): string[] {
    const contents = map.sourcesContent ?? [];

    return map.sources.filter((_, index) => typeof contents[index] !== 'string');
}

/**
 * @param files The paths in a packed package, e.g. from `npm pack --json`.
 * @param published The package.
 * @returns The paths that the package has to leave out, e.g. `out/language-server/main.cjs`.
 */
export function excludedFilesOf(files: readonly string[], published: PublishedPackage): string[] {
    return files.filter(file => published.excluded.some(excluded => excluded.endsWith('/')
                                                                    ? file.startsWith(excluded)
                                                                    : file === excluded));
}

/**
 * @param files The paths in a packed package, e.g. from `npm pack --json`.
 * @param manifest The `package.json` of the package.
 * @returns What the package lacks, in this order: the `REQUIRED_FILES` (e.g. `LICENSE`), `main`, `types`,
 *   the targets of `exports` without a pattern (e.g. not `./syntaxes/*`) and those of `bin` of the
 *   manifest, and each entry of its `files` that contributes no file (e.g. `syntaxes`). An entry
 *   contributes the file of its path or a file in the folder of its path. Entries with `!` leave paths
 *   out and are not checked. An entry with a glob pattern counts as lacking, since the paths are
 *   compared, not matched.
 */
export function missingFilesOf(files: readonly string[], manifest: Manifest): string[] {
    const required = REQUIRED_FILES.filter(file => !files.includes(file));
    const { bin = {}, exports = null, main, types } = manifest;
    const commands = typeof bin === 'string' ? [bin] : Object.values(bin);
    const entryPoints = [main, types, ...targetsOf(exports), ...commands].filter(path => path !== undefined)
                                                                         .map(pathOf)
                                                                         .filter(path => !files.includes(path));
    const entries = (manifest.files ?? []).filter(entry => !entry.startsWith('!'))
                                          .map(pathOf)
                                          .filter(entry => !files.some(file => file === entry
                                                                               || file.startsWith(`${entry}/`)));

    return [...new Set([...required, ...entryPoints, ...entries])];
}

/**
 * @returns The paths that the value of `exports` names, without those that have a pattern.
 */
function targetsOf(target: ExportTarget): string[] {
    if(target === null) {
        return [];
    }

    if(typeof target === 'string') {
        return target.includes('*') ? [] : [target];
    }

    return Object.values(target).flatMap(targetsOf);
}

/**
 * @param packed The packages as `npm pack --json` reports them.
 * @param manifestOf Reads the `package.json` of a published package, e.g. of its copy.
 * @throws Error If npm did not pack a published package, or if a packed package contains a path that it
 *   has to leave out (`excludedFilesOf`) or lacks a file (`missingFilesOf`).
 */
export function checkPacked(packed: readonly PackedPackage[],
                            manifestOf: (published: PublishedPackage) => Manifest): void {
    for(const published of PACKAGES) {
        const archive = packed.find(candidate => candidate.name === published.name);
        if(archive === undefined) {
            throw new Error(`npm pack did not pack ${published.name}.`);
        }

        const paths = archive.files.map(file => file.path);
        const excluded = excludedFilesOf(paths, published);
        if(excluded.length > 0) {
            throw new Error(`The package ${published.name} contains files that it has to leave out (files in its `
                            + `package.json): ${excluded.join(', ')}`);
        }

        const missing = missingFilesOf(paths, manifestOf(published));
        if(missing.length > 0) {
            throw new Error(`The package ${published.name} lacks ${missing.join(', ')}.`);
        }
    }
}

/**
 * Packs the copies of the packages with `npm pack --dry-run`, which writes no archive, and checks the
 *   packed files as `checkPacked` does, so that a copy without a file of the build, e.g. after an
 *   artifact of the CI job went missing, is never published.
 *
 * @param npm Runs npm.
 * @param staged The folder with the copies of the packages, as `stagePackages` writes them.
 * @returns The packed packages.
 * @throws Error If npm fails or a copy fails the check.
 */
export function checkStaged(npm: Npm, staged: string): PackedPackage[] {
    const folders = PACKAGES.map(({ folder }) => join(staged, folder));
    const output = runNpm(npm, ['pack', '--dry-run', '--json', ...folders], 'npm pack --dry-run of the copies');
    const packed = JSON.parse(output) as PackedPackage[];
    checkPacked(packed, ({ folder }) => {
        return JSON.parse(readFileSync(join(staged, folder, 'package.json'), 'utf-8')) as Manifest;
    });

    return packed;
}

/**
 * @param manifest The `package.json` of a package.
 * @param published The package.
 * @returns Whether the manifest names the GitHub mirror of core as its Git repository and the folder of
 *   the package in it, e.g. `src/languages-ts/language`.
 */
export function namesRepositoryOf(manifest: Manifest, published: PublishedPackage): boolean {
    const repository = manifest.repository;
    if(typeof repository !== 'object') {
        return false;
    }

    const isGitHubMirror = repository.type === 'git' && repository.url === REPOSITORY_URL;

    return isGitHubMirror && repository.directory === `${WORKSPACE_FOLDER}/${published.folder}`;
}

/**
 * Reads the dist-tags with `npm dist-tag ls`, not with `npm view`: GitLab may serve the package
 *   metadata of `npm view` from a cache that it rebuilds asynchronously after a publish or a change of
 *   a dist-tag, so a job that starts shortly after another could read an outdated `develop` and move
 *   it back.
 *
 * @returns The version that the dist-tag of the package names, empty if there is none or the
 *   registry does not know the package.
 * @throws Error If npm fails for another reason.
 */
function distTagVersionOf(npm: Npm, name: string, distTag: string, registry: string): string {
    const result = npm(['dist-tag', 'ls', name, '--registry', registry]);
    if(result.status !== 0) {
        if(isNotFound(result)) {
            return '';
        }

        throw new Error(`npm dist-tag ls of ${name} failed: ${errorOutputOf(result)}`);
    }

    const distTags = distTagsOf(result.stdout);

    return distTags.get(distTag) ?? '';
}

/**
 * @returns The error output of npm, or its standard output if the error output is empty.
 */
function errorOutputOf(result: NpmResult): string {
    return (result.stderr || result.stdout).trim();
}

/**
 * @returns Whether npm failed because the registry does not have the package or the version.
 */
function isNotFound(result: NpmResult): boolean {
    return NOT_FOUND.test(result.stdout) || NOT_FOUND.test(result.stderr);
}

/**
 * Moves the dist-tag `develop` of the package to the version, unless it names the version or a newer
 *   pipeline already.
 *
 * @throws Error If npm fails. A failed `npm dist-tag add` names the package, the version and that the
 *   token may lack the right to change dist-tags.
 */
function moveDevelopTag(npm: Npm,
                        name: string,
                        version: string,
                        registry: string,
                        log: (message: string) => void): void {
    const id = `${name}@${version}`;
    const current = distTagVersionOf(npm, name, 'develop', registry);
    if(!movesDevelop(version, current)) {
        log(`The dist-tag develop of ${name} stays at ${current}, which is not older than ${version}.`);

        return;
    }

    const result = npm(['dist-tag', 'add', id, 'develop', '--registry', registry]);
    if(result.status !== 0) {
        throw new Error(`npm dist-tag add of ${id} failed: the token of the job may lack the right to change `
                        + `dist-tags. ${id} is published, but the dist-tag develop of ${name} still names `
                        + `${current || 'nothing'}. npm reported:\n${errorOutputOf(result)}`);
    }

    log(`The dist-tag develop of ${name} moved from ${current || 'nothing'} to ${version}.`);
}

/**
 * @returns The path of `main`, `types` or an entry of `files` as `npm pack` reports paths, without a
 *   leading `./` and a trailing `/`, e.g. `out/index.js` of `./out/index.js`.
 */
function pathOf(path: string): string {
    return path.replace(/^(\.\/)+/, '').replace(/\/+$/, '');
}

/**
 * @returns The number of the pipeline of a version of `develop`.
 * @throws Error If the version is not a version of `develop`.
 */
function pipelineNumberOf(version: string): number {
    const match = DEVELOP_VERSION.exec(version);
    if(match === null) {
        throw new Error(`'${version}' is not a version of develop like 2027.4.0-dev.12, so the dist-tag develop `
                        + 'is not moved. Set it by hand with npm dist-tag add.');
    }

    return Number(match[1]);
}

/**
 * @returns The milliseconds in seconds.
 */
function secondsOf(milliseconds: number): number {
    return milliseconds / 1000;
}

/**
 * @returns The output of npm.
 * @throws Error If npm fails, with the description of the command.
 */
function runNpm(npm: Npm, args: readonly string[], description: string): string {
    const result = npm(args);
    if(result.status !== 0) {
        throw new Error(`${description} failed: ${errorOutputOf(result)}`);
    }

    return result.stdout;
}
