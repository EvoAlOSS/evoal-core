/**
 * Publishes `@evoal/language`, `@evoal/language-node` and `@evoal/models` to the npm registry, for the
 *   CI job `languages-ts:publish`: from a tag with the version of the tag and the dist-tag `latest`,
 *   from the branch `develop` as `<release version>-dev.<CI_PIPELINE_IID>` with the dist-tag `ci`
 *   (`publicationOf` in `scripts/packages.ts`). It copies the three packages with core's licence into
 *   a temporary folder, sets the version there and the dependency of `@evoal/language-node` on
 *   `@evoal/language` to that exact version, and publishes the copies that the registry does not hold
 *   yet, in the order of `PACKAGES`, `@evoal/language` first. Before it publishes anything, also in a
 *   dry run, it packs the copies with `npm pack --dry-run` and fails if one lacks a file or contains a
 *   path that it has to leave out (`checkStaged`), so that a build with a missing artifact never
 *   publishes a version.
 *   Then, for a pipeline of `develop` and not in a dry run, it waits until GitLab shows the dist-tag
 *   `ci` of each package that it published (every 3 seconds, at most 60 seconds) and only then moves
 *   the dist-tag `develop` to the published version, only to a newer pipeline (`finishPublication`).
 *   The packages have to be built and bundled before. The workspace stays unchanged.
 *
 * The registry needs a token for publishing, which the job writes into the npm configuration of the
 *   user. Fails for another branch than `develop`, e.g. `release`, and for a version that the
 *   registry finds in another registry.
 *
 * Usage: node scripts/publish.ts <registry> [--dry-run]
 */
import { spawnSync } from 'node:child_process';
import { mkdtempSync, rmSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

import {
    checkStaged,
    finishPublication,
    type NpmResult,
    PACKAGES,
    publicationOf,
    publishMissing,
    stagePackages
} from './packages.ts';

const ROOT = resolve(dirname(fileURLToPath(import.meta.url)), '..');

const args = process.argv.slice(2);
const dryRun = args.includes('--dry-run');
const registry = args.find(arg => !arg.startsWith('--'));
if(registry === undefined) {
    console.error('Usage: node scripts/publish.ts <registry> [--dry-run]');
    process.exit(2);
}

const publication = publicationOf(process.env);
console.log(`Publishing ${publication.version} to ${registry}, ending with the dist-tag ${publication.distTag}`);
const staged = mkdtempSync(join(tmpdir(), 'evoal-publish-'));
let published: string[];
try {
    stagePackages(ROOT, publication.version, staged);
    checkStaged(npm, staged);
    console.log(`The packed copies of ${PACKAGES.map(({ name }) => name).join(', ')} contain their files.`);
    published = publishMissing(npm, publication, staged, registry, console.log, dryRun);
} finally {
    rmSync(staged, { recursive: true, force: true });
}

finishPublication(npm, publication, published, registry, console.log, sleep, dryRun);

/**
 * @returns The result of npm with the arguments in the workspace. The output of `npm publish` and
 *   `npm dist-tag add` is also written to the output of this script, that of `npm view` and
 *   `npm dist-tag ls` is not: they report a missing package or version as an error.
 */
function npm(npmArgs: readonly string[]): NpmResult {
    const result = spawnSync('npm', npmArgs, { cwd: ROOT, encoding: 'utf-8' });
    if(result.error !== undefined) {
        throw result.error;
    }

    const changesRegistry = npmArgs[0] === 'publish' || npmArgs[1] === 'add';
    if(changesRegistry) {
        process.stdout.write(result.stdout);
        process.stderr.write(result.stderr);
    }

    return { status: result.status, stderr: result.stderr, stdout: result.stdout };
}

/**
 * Blocks the script for the milliseconds: it runs npm synchronously as well.
 */
function sleep(milliseconds: number): void {
    Atomics.wait(new Int32Array(new SharedArrayBuffer(4)), 0, 0, milliseconds);
}
