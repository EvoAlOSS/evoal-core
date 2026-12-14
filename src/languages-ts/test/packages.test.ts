import { existsSync, mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';

import { afterEach, beforeEach, describe, expect, test } from 'vitest';

import {
    checkPacked,
    checkStaged,
    excludedFilesOf,
    distTagsOf,
    finishPublication,
    isInRegistry,
    isPublished,
    LICENCE_FILE,
    type Manifest,
    missingFilesOf,
    moveDevelopTags,
    movesDevelop,
    namesRepositoryOf,
    type Npm,
    type NpmResult,
    PACKAGES,
    type PackedPackage,
    publicationOf,
    publishMissing,
    sourcesWithoutContentOf,
    stagePackages,
    waitForCiTags,
    withVersion
} from '../scripts/packages.ts';

const REGISTRY = 'https://gitlab.example/api/v4/projects/1/packages/npm/';

/** The folder with the copies of the packages. */
const STAGED = '/tmp/staged';

/** The variables of a push pipeline of develop. */
const DEVELOP = { CI_COMMIT_BRANCH: 'develop', CI_PIPELINE_IID: '1234', MAVEN_VERSION: '2027.4.0-rc1-SNAPSHOT' };

/** The variables of a tag pipeline, whose workflow sets MAVEN_VERSION to the release version. */
const TAG = { CI_COMMIT_TAG: '2027.4.0', CI_PIPELINE_IID: '1235', MAVEN_VERSION: '2027.4.0' };

/** The output of npm for a version that the registry does not have, e.g. of a new package. */
const NOT_FOUND: NpmResult = { status: 1, stdout: '{"error":{"code":"E404"}}', stderr: 'npm error code E404' };

/** The output of a command of npm that succeeds. */
const DONE: NpmResult = { status: 0, stdout: '', stderr: '' };

/** The output of a command of npm that the registry refuses, e.g. for a token without the right. */
const FORBIDDEN: NpmResult = { status: 1, stdout: '', stderr: 'npm error code E403' };

/**
 * A fake npm that answers `npm view` with the versions and `npm dist-tag ls` with the dist-tags of a
 *   registry, moves the dist-tags on `npm dist-tag add` and records the commands.
 */
class FakeRegistry {
    /**
     * The versions that the dist-tag `ci` of a package names on successive reads with
     *   `npm dist-tag ls`, the last one on every later read. An empty version names none, e.g. while
     *   GitLab processes the upload of a new package.
     */
    readonly ci = new Map<string, string[]>();
    readonly commands: string[][] = [];
    /** The version that the dist-tag `develop` of a package names. */
    readonly develop = new Map<string, string>();

    /**
     * @param published The versions that the registry holds, e.g. `@evoal/language@2027.4.0`.
     * @param options The URL under which the archives of the versions lie, `REGISTRY` by default, and
     *   the command that fails with `FORBIDDEN`: `publish`, `dist-tag ls` or `dist-tag add`.
     */
    constructor(private readonly published: ReadonlySet<string>,
                private readonly options: { readonly archives?: string, readonly failing?: string } = {}) {}

    readonly npm: Npm = args => {
        this.commands.push([...args]);
        const command = args[0] === 'dist-tag' ? `dist-tag ${args[1]}` : args[0];
        if(command === this.options.failing) {
            return FORBIDDEN;
        }

        if(args[0] === 'view') {
            return this.tarballOf(args[1]);
        }

        if(args[0] === 'dist-tag') {
            return args[1] === 'ls' ? this.distTagsOf(args[2]) : this.addDevelop(args[2]);
        }

        return DONE;
    };

    /** The `npm dist-tag add` commands. */
    get distTags(): string[][] {
        return this.commands.filter(command => command[0] === 'dist-tag' && command[1] === 'add');
    }

    /** The `npm publish` commands. */
    get publishes(): string[][] {
        return this.commands.filter(command => command[0] === 'publish');
    }

    private addDevelop(id: string): NpmResult {
        const [name, version] = id.split(/(?<!^)@/);
        this.develop.set(name, version);

        return DONE;
    }

    /**
     * @returns The output of `npm dist-tag ls`: `ci` and `develop` if they are set and `latest` of a
     *   known package.
     */
    private distTagsOf(name: string): NpmResult {
        const ciVersions = this.ci.get(name) ?? [];
        const ci = (ciVersions.length > 1 ? ciVersions.shift() : ciVersions[0]) ?? '';
        const develop = this.develop.get(name);
        const knownName = this.isKnown(name);
        if(ci === '' && develop === undefined && !knownName) {
            return NOT_FOUND;
        }

        const ciLine = ci === '' ? '' : `ci: ${ci}\n`;
        const developLine = develop === undefined ? '' : `develop: ${develop}\n`;
        const latestLine = knownName ? 'latest: 2026.10.0\n' : '';

        return { status: 0, stdout: ciLine + developLine + latestLine, stderr: '' };
    }

    private isKnown(name: string): boolean {
        return [...this.published].some(published => published.startsWith(`${name}@`));
    }

    private tarballOf(id: string): NpmResult {
        const [name, version] = id.split(/(?<!^)@/);
        if(this.published.has(id)) {
            const tarball = `${this.options.archives ?? REGISTRY}${name}/-/${name}-${version}.tgz`;

            return { status: 0, stdout: JSON.stringify(tarball), stderr: '' };
        }

        return this.isKnown(name) ? DONE : NOT_FOUND;
    }
}

describe('given the variables of a pipeline', () => {
    test('a tag publishes its version as latest', () => {
        // when
        const publication = publicationOf(TAG);

        // then
        expect(publication).toEqual({ distTag: 'latest', version: '2027.4.0' });
    });

    test('develop publishes the release version of MAVEN_VERSION with the pipeline number', () => {
        // when
        const publication = publicationOf(DEVELOP);

        // then
        expect(publication).toEqual({ distTag: 'develop', version: '2027.4.0-dev.1234' });
    });

    test('a tag that is not a release version is rejected', () => {
        // when
        const publication = () => publicationOf({ ...TAG, CI_COMMIT_TAG: '2027.4.0-test.1' });

        // then
        expect(publication).toThrow("The tag '2027.4.0-test.1' is not a release version");
    });

    test.each(['2027.4.0-rc1-SNAPSHOT', '2027.10.0', undefined])('a tag with MAVEN_VERSION %s is rejected', maven => {
        // when
        const publication = () => publicationOf({ ...TAG, MAVEN_VERSION: maven });

        // then
        expect(publication).toThrow(`The tag '2027.4.0' differs from MAVEN_VERSION '${maven ?? ''}'`);
    });

    test.each(['release', 'feature-branch', ''])('the branch "%s" is rejected', branch => {
        // when
        const publication = () => publicationOf({ ...DEVELOP, CI_COMMIT_BRANCH: branch });

        // then
        expect(publication).toThrow('The packages are published from tags and from the branch develop only');
    });

    test.each([
        ['MAVEN_VERSION', 'SNAPSHOT', "MAVEN_VERSION 'SNAPSHOT' does not start with a release version"],
        ['MAVEN_VERSION', undefined, "MAVEN_VERSION '' does not start with a release version"],
        ['CI_PIPELINE_IID', undefined, "CI_PIPELINE_IID '' is not the number of a pipeline"],
        ['CI_PIPELINE_IID', '12a', "CI_PIPELINE_IID '12a' is not the number of a pipeline"]
    ])('develop with %s %s is rejected', (variable, value, message) => {
        // when
        const publication = () => publicationOf({ ...DEVELOP, [variable]: value });

        // then
        expect(publication).toThrow(message);
    });
});

describe('given the package.json of a package', () => {
    test('the version and the dependency on the other package are set to the exact version', () => {
        // given
        const manifest = {
            name: '@evoal/language-node',
            version: '2027.4.0',
            files: ['out', '!out/language-server'],
            dependencies: { '@evoal/language': '2027.4.0', langium: '4.5.0' },
            devDependencies: { vitest: '~5.1.2' }
        };

        // when
        const versioned = withVersion(manifest, '2027.4.0-dev.7');

        // then
        expect(versioned).toEqual({
            name: '@evoal/language-node',
            version: '2027.4.0-dev.7',
            files: ['out', '!out/language-server'],
            dependencies: { '@evoal/language': '2027.4.0-dev.7', langium: '4.5.0' },
            devDependencies: { vitest: '~5.1.2' }
        });
        expect(manifest.version).toBe('2027.4.0');
    });

    test('a package without dependencies gets none', () => {
        // when
        const versioned = withVersion({ name: '@evoal/language', version: '2027.4.0' }, '2027.4.0-dev.7');

        // then
        expect(versioned).toEqual({ name: '@evoal/language', version: '2027.4.0-dev.7' });
    });
});

describe('given the published packages', () => {
    test('each package comes after the packages that it depends on', () => {
        // given
        const names = PACKAGES.map(({ name }) => name);

        // when
        const later = PACKAGES.flatMap(({ folder }, index) => {
            const file = join(import.meta.dirname, '..', folder, 'package.json');
            const { dependencies = {} } = JSON.parse(readFileSync(file, 'utf-8')) as Manifest;

            return names.slice(index).filter(name => name in dependencies);
        });

        // then
        expect(later).toEqual([]);
    });
});

describe('given the package folders of the workspace', () => {
    /** The text of the licence of the repository. */
    const LICENCE_TEXT = 'Apache License\nVersion 2.0, January 2004\n';

    let repository: string;
    let root: string;
    let staged: string;

    beforeEach(() => {
        repository = mkdtempSync(join(tmpdir(), 'evoal-packages-test-'));
        root = join(repository, 'src', 'languages-ts');
        staged = join(repository, 'staged');
        writeFileSync(join(repository, 'LICENSE.md'), LICENCE_TEXT);
        write('language', {
            name: '@evoal/language',
            version: '2027.4.0',
            dependencies: { '@evoal/models': '2027.4.0', langium: '4.5.0' }
        });
        write('language-node', {
            name: '@evoal/language-node',
            version: '2027.4.0',
            dependencies: { '@evoal/language': '2027.4.0', langium: '4.5.0' }
        });
        write('models', { name: '@evoal/models', version: '2027.4.0', dependencies: { '@typemf/core': '0.13.0' } });
    });

    afterEach(() => {
        rmSync(repository, { recursive: true, force: true });
    });

    /** Writes the `package.json`, `out/index.js` and `node_modules/langium/index.js` of a package folder. */
    function write(folder: string, manifest: object): void {
        mkdirSync(join(root, folder, 'out'), { recursive: true });
        mkdirSync(join(root, folder, 'node_modules', 'langium'), { recursive: true });
        writeFileSync(join(root, folder, 'package.json'), JSON.stringify(manifest, undefined, 4) + '\n');
        writeFileSync(join(root, folder, 'out', 'index.js'), 'export {};\n');
        writeFileSync(join(root, folder, 'node_modules', 'langium', 'index.js'), 'export {};\n');
    }

    /** @returns The text of a file. */
    function read(...path: string[]): string {
        return readFileSync(join(...path), 'utf-8');
    }

    test('the copies have the version and refer to each other by it', () => {
        // when
        stagePackages(root, '2027.4.0-check.0', staged);

        // then
        const language = JSON.parse(read(staged, 'language', 'package.json'));
        expect(language.version).toBe('2027.4.0-check.0');
        expect(language.dependencies).toEqual({ '@evoal/models': '2027.4.0-check.0', langium: '4.5.0' });
        expect(JSON.parse(read(staged, 'language-node', 'package.json')).dependencies).toEqual({
            '@evoal/language': '2027.4.0-check.0',
            langium: '4.5.0'
        });
    });

    test('the copy of @evoal/models has the version and keeps its dependency on TypeMF', () => {
        // when
        stagePackages(root, '2027.4.0-check.0', staged);

        // then
        const manifest = JSON.parse(read(staged, 'models', 'package.json'));
        expect(manifest.version).toBe('2027.4.0-check.0');
        expect(manifest.dependencies).toEqual({ '@typemf/core': '0.13.0' });
    });

    test('the copies contain out but not node_modules', () => {
        // when
        stagePackages(root, '2027.4.0-check.0', staged);

        // then
        expect(read(staged, 'language-node', 'out', 'index.js')).toBe('export {};\n');
        expect(() => read(staged, 'language-node', 'node_modules', 'langium', 'index.js')).toThrow('ENOENT');
    });

    test('each copy contains the licence of the repository', () => {
        // when
        stagePackages(root, '2027.4.0-check.0', staged);

        // then
        expect(read(staged, 'language', LICENCE_FILE)).toBe(LICENCE_TEXT);
        expect(read(staged, 'language-node', LICENCE_FILE)).toBe(LICENCE_TEXT);
        expect(read(staged, 'models', LICENCE_FILE)).toBe(LICENCE_TEXT);
        expect(existsSync(join(root, 'language', LICENCE_FILE))).toBe(false);
        expect(existsSync(join(root, 'language-node', LICENCE_FILE))).toBe(false);
        expect(existsSync(join(root, 'models', LICENCE_FILE))).toBe(false);
    });

    test('the package.json files of the workspace stay unchanged', () => {
        // given
        const manifests = () => PACKAGES.map(({ folder }) => read(root, folder, 'package.json'));
        const before = manifests();

        // when
        stagePackages(root, '2027.4.0-check.0', staged);

        // then
        expect(manifests()).toEqual(before);
    });

    test('the copies keep the layout of the files', () => {
        // given
        const before = read(root, 'language-node', 'package.json');

        // when
        stagePackages(root, '2027.4.0', staged);

        // then
        expect(read(staged, 'language-node', 'package.json')).toBe(before);
    });
});

describe('given the URL of an archive', () => {
    test.each([
        `${REGISTRY}@evoal/language/-/@evoal/language-2027.4.0.tgz`,
        'https://GITLAB.example:443/api/v4/projects/1/packages/npm/@evoal/language/-/language-2027.4.0.tgz',
        'https://gitlab.example/api/v4/projects/1/packages/npm/x.tgz'
    ])('%s is in the registry', url => {
        // when
        const inRegistry = isInRegistry(url, REGISTRY.replace(/\/$/, ''));

        // then
        expect(inRegistry).toBe(true);
    });

    test.each([
        'https://registry.npmjs.org/@evoal/language/-/language-2027.4.0.tgz',
        'https://gitlab.example/api/v4/projects/12/packages/npm/@evoal/language/-/language-2027.4.0.tgz',
        'http://gitlab.example/api/v4/projects/1/packages/npm/@evoal/language/-/language-2027.4.0.tgz'
    ])('%s is not in the registry', url => {
        // when
        const inRegistry = isInRegistry(url, REGISTRY);

        // then
        expect(inRegistry).toBe(false);
    });
});

describe('given the version of a pipeline of develop', () => {
    test.each([
        ['2027.4.0-dev.12', '', true],
        ['2027.4.0-dev.12', '2027.4.0-dev.11', true],
        ['2027.4.0-dev.100', '2027.4.0-dev.99', true],
        ['2027.10.0-dev.12', '2027.4.0-dev.11', true],
        ['2027.4.0-dev.12', '2027.4.0-dev.12', false],
        ['2027.4.0-dev.11', '2027.4.0-dev.12', false],
        ['2027.4.0-dev.11', '2027.10.0-dev.12', false]
    ])('%s with develop at "%s" moves develop: %s', (version, current, expected) => {
        // when
        const moves = movesDevelop(version, current);

        // then
        expect(moves).toBe(expected);
    });

    test('develop at a version that is not of develop is not moved', () => {
        // when
        const moves = () => movesDevelop('2027.4.0-dev.12', '2027.4.0');

        // then
        expect(moves).toThrow("'2027.4.0' is not a version of develop like 2027.4.0-dev.12");
    });

    test('develop does not move to a version that is not of develop, also if it names nothing', () => {
        // when
        const moves = () => movesDevelop('2027.4.0', '');

        // then
        expect(moves).toThrow("'2027.4.0' is not a version of develop like 2027.4.0-dev.12");
    });
});

describe('given a registry', () => {
    const publication = { distTag: 'develop', version: '2027.4.0-dev.5' } as const;

    test('a version that the registry holds is published', () => {
        // given
        const fake = new FakeRegistry(new Set(['@evoal/language@2027.4.0-dev.5']));

        // when
        const published = isPublished(fake.npm, '@evoal/language', '2027.4.0-dev.5', REGISTRY);

        // then
        expect(published).toBe(true);
        expect(fake.commands).toEqual([
            ['view', '@evoal/language@2027.4.0-dev.5', 'dist.tarball', '--json', '--registry', REGISTRY]
        ]);
    });

    test('another version of a known package is not published', () => {
        // given
        const fake = new FakeRegistry(new Set(['@evoal/language@2027.4.0-dev.4']));

        // when
        const published = isPublished(fake.npm, '@evoal/language', '2027.4.0-dev.5', REGISTRY);

        // then
        expect(published).toBe(false);
    });

    test('a package that the registry does not know is not published', () => {
        // given
        const fake = new FakeRegistry(new Set());

        // when
        const published = isPublished(fake.npm, '@evoal/language', '2027.4.0-dev.5', REGISTRY);

        // then
        expect(published).toBe(false);
    });

    test('a version whose archive lies in another registry fails', () => {
        // given
        const npmjs = 'https://registry.npmjs.org/';
        const fake = new FakeRegistry(new Set(['@evoal/language@2027.4.0-dev.5']), { archives: npmjs });

        // when
        const published = () => isPublished(fake.npm, '@evoal/language', '2027.4.0-dev.5', REGISTRY);

        // then
        expect(published).toThrow('@evoal/language@2027.4.0-dev.5 exists, but its archive '
                                  + 'https://registry.npmjs.org/@evoal/language/-/@evoal/language-2027.4.0-dev.5.tgz '
                                  + `is not in the registry ${REGISTRY}`);
    });

    test('another failure of npm view fails', () => {
        // given
        const npm: Npm = () => ({ status: 1, stdout: '', stderr: 'npm error code ECONNREFUSED' });

        // when
        const published = () => isPublished(npm, '@evoal/language', '2027.4.0-dev.5', REGISTRY);

        // then
        expect(published).toThrow('npm view @evoal/language@2027.4.0-dev.5 failed: npm error code ECONNREFUSED');
    });

    test('develop publishes the three copies with the dist-tag ci', () => {
        // given
        const fake = new FakeRegistry(new Set());
        const messages: string[] = [];

        // when
        const published = publishMissing(fake.npm, publication, STAGED, REGISTRY, message => messages.push(message));

        // then
        expect(published).toEqual(['@evoal/models', '@evoal/language', '@evoal/language-node']);
        expect(fake.publishes).toEqual([
            ['publish', join(STAGED, 'models'), '--tag', 'ci', '--registry', REGISTRY],
            ['publish', join(STAGED, 'language'), '--tag', 'ci', '--registry', REGISTRY],
            ['publish', join(STAGED, 'language-node'), '--tag', 'ci', '--registry', REGISTRY]
        ]);
        expect(fake.distTags).toEqual([]);
        expect(messages).toEqual([
            '@evoal/models@2027.4.0-dev.5 published with the dist-tag ci.',
            '@evoal/language@2027.4.0-dev.5 published with the dist-tag ci.',
            '@evoal/language-node@2027.4.0-dev.5 published with the dist-tag ci.'
        ]);
    });

    test('a tag publishes with the dist-tag latest', () => {
        // given
        const fake = new FakeRegistry(new Set());

        // when
        publishMissing(fake.npm, { distTag: 'latest', version: '2027.4.0' }, STAGED, REGISTRY, () => undefined);

        // then
        expect(fake.publishes.map(command => command.slice(2))).toEqual([
            ['--tag', 'latest', '--registry', REGISTRY],
            ['--tag', 'latest', '--registry', REGISTRY],
            ['--tag', 'latest', '--registry', REGISTRY]
        ]);
        expect(fake.distTags).toEqual([]);
    });

    test('a retry publishes only the packages that are missing and moves develop', () => {
        // given
        const fake = new FakeRegistry(new Set(['@evoal/models@2027.4.0-dev.5']));
        const messages: string[] = [];
        const log = (message: string) => messages.push(message);

        // when
        const published = publishMissing(fake.npm, publication, STAGED, REGISTRY, log);
        moveDevelopTags(fake.npm, publication.version, REGISTRY, log);

        // then
        expect(published).toEqual(['@evoal/language', '@evoal/language-node']);
        expect(fake.publishes).toEqual([
            ['publish', join(STAGED, 'language'), '--tag', 'ci', '--registry', REGISTRY],
            ['publish', join(STAGED, 'language-node'), '--tag', 'ci', '--registry', REGISTRY]
        ]);
        expect(fake.distTags).toHaveLength(3);
        expect(messages[0]).toBe('@evoal/models@2027.4.0-dev.5 is published already, skipped.');
    });

    test('a retry after all were published and tagged changes nothing', () => {
        // given
        const all = PACKAGES.map(({ name }) => `${name}@2027.4.0-dev.5`);
        const fake = new FakeRegistry(new Set(all));
        PACKAGES.forEach(({ name }) => fake.develop.set(name, '2027.4.0-dev.5'));

        // when
        const published = publishMissing(fake.npm, publication, STAGED, REGISTRY, () => undefined);
        moveDevelopTags(fake.npm, publication.version, REGISTRY, () => undefined);

        // then
        expect(published).toEqual([]);
        expect(fake.publishes).toEqual([]);
        expect(fake.distTags).toEqual([]);
    });

    test('a dry run passes --dry-run to npm publish', () => {
        // given
        const fake = new FakeRegistry(new Set());

        // when
        publishMissing(fake.npm, publication, STAGED, REGISTRY, () => undefined, true);

        // then
        expect(fake.publishes.map(command => command.slice(2))).toEqual([
            ['--tag', 'ci', '--registry', REGISTRY, '--dry-run'],
            ['--tag', 'ci', '--registry', REGISTRY, '--dry-run'],
            ['--tag', 'ci', '--registry', REGISTRY, '--dry-run']
        ]);
    });

    test('a failed publish stops before the packages that depend on it', () => {
        // given
        const fake = new FakeRegistry(new Set(), { failing: 'publish' });

        // when
        const published = () => publishMissing(fake.npm, publication, STAGED, REGISTRY, () => undefined);

        // then
        expect(published).toThrow('npm publish of @evoal/models@2027.4.0-dev.5 failed: npm error code E403');
        expect(fake.publishes).toHaveLength(1);
    });
});

describe('given the output of npm dist-tag ls', () => {
    test('every line names a dist-tag and its version', () => {
        // when
        const distTags = distTagsOf('ci: 2027.4.0-dev.6\ndevelop: 2027.4.0-dev.5\nlatest: 2026.10.0\n');

        // then
        expect(distTags).toEqual(new Map([
            ['ci', '2027.4.0-dev.6'],
            ['develop', '2027.4.0-dev.5'],
            ['latest', '2026.10.0']
        ]));
    });

    test('lines with carriage returns and blank lines are read as well', () => {
        // when
        const distTags = distTagsOf('\r\ndevelop: 2027.4.0-dev.5\r\nlatest: 2026.10.0\r\n');

        // then
        expect(distTags).toEqual(new Map([['develop', '2027.4.0-dev.5'], ['latest', '2026.10.0']]));
    });

    test('an empty output names no dist-tag', () => {
        // when
        const distTags = distTagsOf('');

        // then
        expect(distTags.size).toBe(0);
    });
});

describe('given the dist-tags develop of a registry', () => {
    const version = '2027.4.0-dev.5';

    test('develop moves from nothing to the version if the registry does not know the package yet', () => {
        // given
        const fake = new FakeRegistry(new Set());
        const messages: string[] = [];

        // when
        moveDevelopTags(fake.npm, version, REGISTRY, message => messages.push(message));

        // then
        expect(fake.commands.slice(0, 2)).toEqual([
            ['dist-tag', 'ls', '@evoal/models', '--registry', REGISTRY],
            ['dist-tag', 'add', '@evoal/models@2027.4.0-dev.5', 'develop', '--registry', REGISTRY]
        ]);
        expect(fake.distTags).toEqual([
            ['dist-tag', 'add', '@evoal/models@2027.4.0-dev.5', 'develop', '--registry', REGISTRY],
            ['dist-tag', 'add', '@evoal/language@2027.4.0-dev.5', 'develop', '--registry', REGISTRY],
            ['dist-tag', 'add', '@evoal/language-node@2027.4.0-dev.5', 'develop', '--registry', REGISTRY]
        ]);
        expect(messages).toEqual([
            'The dist-tag develop of @evoal/models moved from nothing to 2027.4.0-dev.5.',
            'The dist-tag develop of @evoal/language moved from nothing to 2027.4.0-dev.5.',
            'The dist-tag develop of @evoal/language-node moved from nothing to 2027.4.0-dev.5.'
        ]);
    });

    test('develop moves from nothing to the version if the package has other dist-tags only', () => {
        // given
        const fake = new FakeRegistry(new Set(PACKAGES.map(({ name }) => `${name}@2026.10.0`)));
        const messages: string[] = [];

        // when
        moveDevelopTags(fake.npm, version, REGISTRY, message => messages.push(message));

        // then
        expect([...fake.develop.values()]).toEqual([version, version, version]);
        expect(messages[0]).toBe('The dist-tag develop of @evoal/models moved from nothing to 2027.4.0-dev.5.');
    });

    test('develop moves from nothing to the version if the package has no dist-tags', () => {
        // given
        const commands: string[][] = [];
        const npm: Npm = args => {
            commands.push([...args]);

            return DONE;
        };

        // when
        moveDevelopTags(npm, version, REGISTRY, () => undefined);

        // then
        expect(commands.filter(command => command[1] === 'add')).toHaveLength(3);
    });

    test('develop moves from an older pipeline to the version', () => {
        // given
        const fake = new FakeRegistry(new Set());
        PACKAGES.forEach(({ name }) => fake.develop.set(name, '2027.4.0-dev.4'));
        const messages: string[] = [];

        // when
        moveDevelopTags(fake.npm, version, REGISTRY, message => messages.push(message));

        // then
        expect([...fake.develop.values()]).toEqual([version, version, version]);
        expect(messages[0]).toBe('The dist-tag develop of @evoal/models moved from 2027.4.0-dev.4 to '
                                 + '2027.4.0-dev.5.');
    });

    test('develop does not move back to an older pipeline that finishes later', () => {
        // given
        const fake = new FakeRegistry(new Set());
        PACKAGES.forEach(({ name }) => fake.develop.set(name, '2027.4.0-dev.6'));

        // when
        moveDevelopTags(fake.npm, version, REGISTRY, () => undefined);

        // then
        expect(fake.distTags).toEqual([]);
        expect([...fake.develop.values()]).toEqual(['2027.4.0-dev.6', '2027.4.0-dev.6', '2027.4.0-dev.6']);
    });

    test('a failed npm dist-tag ls fails and moves nothing', () => {
        // given
        const fake = new FakeRegistry(new Set(), { failing: 'dist-tag ls' });

        // when
        const move = () => moveDevelopTags(fake.npm, version, REGISTRY, () => undefined);

        // then
        expect(move).toThrow('npm dist-tag ls of @evoal/models failed: npm error code E403');
        expect(fake.distTags).toEqual([]);
    });

    test('a failed npm dist-tag add names the package, the version and the right of the token', () => {
        // given
        const fake = new FakeRegistry(new Set(), { failing: 'dist-tag add' });
        PACKAGES.forEach(({ name }) => fake.develop.set(name, '2027.4.0-dev.4'));

        // when
        const move = () => moveDevelopTags(fake.npm, version, REGISTRY, () => undefined);

        // then
        expect(move).toThrow('npm dist-tag add of @evoal/models@2027.4.0-dev.5 failed: the token of the job may '
                             + 'lack the right to change dist-tags. @evoal/models@2027.4.0-dev.5 is published, but '
                             + 'the dist-tag develop of @evoal/models still names 2027.4.0-dev.4. npm reported:\n'
                             + 'npm error code E403');
        expect(fake.distTags).toHaveLength(1);
    });

    test('develop at a version that is not of develop fails and is not moved', () => {
        // given
        const fake = new FakeRegistry(new Set());
        PACKAGES.forEach(({ name }) => fake.develop.set(name, '2027.4.0'));

        // when
        const move = () => moveDevelopTags(fake.npm, version, REGISTRY, () => undefined);

        // then
        expect(move).toThrow("'2027.4.0' is not a version of develop like 2027.4.0-dev.12, so the dist-tag develop "
                             + 'is not moved. Set it by hand with npm dist-tag add.');
        expect(fake.distTags).toEqual([]);
        expect([...fake.develop.values()]).toEqual(['2027.4.0', '2027.4.0', '2027.4.0']);
    });
});

describe('given a version of develop that the job published', () => {
    const publication = { distTag: 'develop', version: '2027.4.0-dev.5' } as const;
    const names = PACKAGES.map(({ name }) => name);

    let fake: FakeRegistry;
    let messages: string[];
    let sleeps: number[];

    beforeEach(() => {
        fake = new FakeRegistry(new Set());
        messages = [];
        sleeps = [];
    });

    /** Ends the publication of the packages with the fake registry, recording the sleeps and messages. */
    function finish(published: readonly string[], dryRun = false): void {
        finishPublication(fake.npm, publication, published, REGISTRY, message => messages.push(message),
                          milliseconds => sleeps.push(milliseconds), dryRun);
    }

    /** @returns The `npm dist-tag ls` commands. */
    function reads(): string[][] {
        return fake.commands.filter(command => command[0] === 'dist-tag' && command[1] === 'ls');
    }

    test('develop moves without a wait if GitLab shows ci at once', () => {
        // given
        names.forEach(name => fake.ci.set(name, [publication.version]));

        // when
        finish(names);

        // then
        expect(sleeps).toEqual([]);
        expect([...fake.develop.values()]).toEqual([publication.version, publication.version, publication.version]);
        expect(messages).toEqual([
            'The dist-tag develop of @evoal/models moved from nothing to 2027.4.0-dev.5.',
            'The dist-tag develop of @evoal/language moved from nothing to 2027.4.0-dev.5.',
            'The dist-tag develop of @evoal/language-node moved from nothing to 2027.4.0-dev.5.'
        ]);
    });

    test('develop moves after two sleeps if the registry does not know the new package twice', () => {
        // given
        fake.ci.set('@evoal/models', ['', '', publication.version]);
        fake.ci.set('@evoal/language-node', [publication.version]);
        fake.ci.set('@evoal/language', [publication.version]);

        // when
        finish(names);

        // then
        expect(sleeps).toEqual([3000, 3000]);
        const read = ['dist-tag', 'ls', '@evoal/models', '--registry', REGISTRY];
        expect(reads().slice(0, 3)).toEqual([read, read, read]);
        expect([...fake.develop.values()]).toEqual([publication.version, publication.version, publication.version]);
        expect(messages.slice(0, 3)).toEqual([
            'GitLab does not show the dist-tag ci of @evoal/models at 2027.4.0-dev.5 yet, waiting.',
            'The dist-tag ci of @evoal/models names 2027.4.0-dev.5 after 6 seconds.',
            'The dist-tag develop of @evoal/models moved from nothing to 2027.4.0-dev.5.'
        ]);
    });

    test('the job waits while ci names the version of the previous pipeline', () => {
        // given
        names.forEach(name => fake.ci.set(name, ['2027.4.0-dev.4', publication.version]));
        names.forEach(name => fake.develop.set(name, '2027.4.0-dev.4'));

        // when
        finish(names);

        // then
        expect(sleeps).toEqual([3000, 3000, 3000]);
        expect([...fake.develop.values()]).toEqual([publication.version, publication.version, publication.version]);
    });

    test('a wait that runs out fails with the published version and moves nothing', () => {
        // given
        fake.ci.set('@evoal/models', ['']);

        // when
        const finishing = () => finish(names);

        // then
        expect(finishing).toThrow('@evoal/models@2027.4.0-dev.5 is published with the dist-tag ci, but GitLab has '
                                  + 'not shown it after 60 seconds (npm dist-tag ls shows no dist-tag ci): GitLab '
                                  + 'processes an npm upload asynchronously. A retry of the job moves the dist-tag '
                                  + 'develop.');
        expect(sleeps).toEqual(Array(20).fill(3000));
        expect(reads()).toHaveLength(21);
        expect(fake.distTags).toEqual([]);
    });

    test('a wait that runs out names the version that ci shows', () => {
        // given
        fake.ci.set('@evoal/models', ['2027.4.0-dev.4']);

        // when
        const wait = { interval: 1000, timeout: 2500 };
        const waiting = () => waitForCiTags(fake.npm, names, publication.version, REGISTRY, () => undefined,
                                            milliseconds => sleeps.push(milliseconds), wait);

        // then
        expect(waiting).toThrow('GitLab has not shown it after 2 seconds (npm dist-tag ls shows ci at '
                                + '2027.4.0-dev.4)');
        expect(sleeps).toEqual([1000, 1000]);
    });

    test('the longest wait counts for all packages together', () => {
        // given
        fake.ci.set('@evoal/models', [publication.version]);
        fake.ci.set('@evoal/language', ['', publication.version]);
        fake.ci.set('@evoal/language-node', ['', '', publication.version]);

        // when
        const wait = { interval: 1000, timeout: 2000 };
        const waiting = () => waitForCiTags(fake.npm, names, publication.version, REGISTRY, () => undefined,
                                            milliseconds => sleeps.push(milliseconds), wait);

        // then
        expect(waiting).toThrow('@evoal/language-node@2027.4.0-dev.5 is published with the dist-tag ci, but GitLab '
                                + 'has not shown it after 2 seconds');
        expect(sleeps).toEqual([1000, 1000]);
    });

    test('a skipped package is not waited for, also if its ci names a newer pipeline', () => {
        // given
        fake.ci.set('@evoal/language', ['2027.4.0-dev.6']);
        fake.develop.set('@evoal/language', '2027.4.0-dev.6');
        fake.ci.set('@evoal/language-node', [publication.version]);
        fake.ci.set('@evoal/models', [publication.version]);

        // when
        finish(['@evoal/language-node', '@evoal/models']);

        // then
        expect(sleeps).toEqual([]);
        expect(fake.develop.get('@evoal/language')).toBe('2027.4.0-dev.6');
        expect(fake.develop.get('@evoal/language-node')).toBe(publication.version);
        expect(fake.develop.get('@evoal/models')).toBe(publication.version);
    });

    test('a failed npm dist-tag ls fails the wait', () => {
        // given
        const failing = new FakeRegistry(new Set(), { failing: 'dist-tag ls' });

        // when
        const waiting = () => waitForCiTags(failing.npm, names, publication.version, REGISTRY, () => undefined,
                                            milliseconds => sleeps.push(milliseconds));

        // then
        expect(waiting).toThrow('npm dist-tag ls of @evoal/models failed: npm error code E403');
        expect(sleeps).toEqual([]);
    });

    test('a dry run neither waits nor moves develop', () => {
        // when
        finish(names, true);

        // then
        expect(fake.commands).toEqual([]);
        expect(sleeps).toEqual([]);
        expect(messages).toEqual(['A dry run does not move the dist-tag develop.']);
    });

    test('a tag neither waits nor moves a dist-tag after publishing', () => {
        // when
        finishPublication(fake.npm, { distTag: 'latest', version: '2027.4.0' }, names, REGISTRY, () => undefined,
                          milliseconds => sleeps.push(milliseconds));

        // then
        expect(fake.commands).toEqual([]);
        expect(sleeps).toEqual([]);
    });
});

describe('given a source map', () => {
    test('a map with the content of every source lacks none', () => {
        // given
        const map = { sources: ['../src/a.ts', '../src/b.ts'], sourcesContent: ['a', 'b'] };

        // when
        const missing = sourcesWithoutContentOf(map);

        // then
        expect(missing).toEqual([]);
    });

    test.each([
        [{ sources: ['../src/a.ts'] }, ['../src/a.ts']],
        [{ sources: ['../src/a.ts', '../src/b.ts'], sourcesContent: ['a', null] }, ['../src/b.ts']],
        [{ sources: ['../src/a.ts', '../src/b.ts'], sourcesContent: ['a'] }, ['../src/b.ts']]
    ])('the map %j lacks the content of %j', (map, expected) => {
        // when
        const missing = sourcesWithoutContentOf(map);

        // then
        expect(missing).toEqual(expected);
    });
});

describe('given the files of a packed package', () => {
    const languageNode = PACKAGES.find(({ name }) => name === '@evoal/language-node')!;

    test('the bundled language server and its SBOM are found', () => {
        // when
        const excluded = excludedFilesOf([
            'package.json',
            'out/index.js',
            'out/language-server.js',
            'out/language-server/main.cjs',
            'out/language-server/licenses/langium.txt',
            'out/language-server.cdx.json'
        ], languageNode);

        // then
        expect(excluded).toEqual([
            'out/language-server/main.cjs',
            'out/language-server/licenses/langium.txt',
            'out/language-server.cdx.json'
        ]);
    });

    test('the browser bundle of @evoal/language is found', () => {
        // when
        const excluded = excludedFilesOf([
            'out/index.js',
            'out/export/index.js',
            'out/browser/index.js',
            'out/browser/export/index.js',
            'syntaxes/a.json'
        ], PACKAGES.find(({ name }) => name === '@evoal/language')!);

        // then
        expect(excluded).toEqual(['out/browser/index.js', 'out/browser/export/index.js']);
    });

    test('the browser bundle of @evoal/models is found, but not the generated code', () => {
        // when
        const excluded = excludedFilesOf([
            'out/index.js',
            'out/generated/base/index.js',
            'out/browser/index.js'
        ], PACKAGES.find(({ name }) => name === '@evoal/models')!);

        // then
        expect(excluded).toEqual(['out/browser/index.js']);
    });

    test('a package with its package.json, README.md and licence lacks nothing', () => {
        // given
        const files = ['package.json', 'README.md', LICENCE_FILE, 'out/index.js'];

        // when
        const missing = missingFilesOf(files, { version: '1.0.0' });

        // then
        expect(missing).toEqual([]);
    });

    test('a package without README.md and licence lacks both', () => {
        // when
        const missing = missingFilesOf(['package.json', 'out/index.js', 'LICENSE.txt'], { version: '1.0.0' });

        // then
        expect(missing).toEqual(['README.md', LICENCE_FILE]);
    });

    test.each(PACKAGES)('the folder of $name has a README.md', published => {
        // when
        const readme = join(import.meta.dirname, '..', published.folder, 'README.md');

        // then
        expect(existsSync(readme)).toBe(true);
    });

    test.each(PACKAGES)('the package.json of $name leaves out what the package has to leave out', published => {
        // given
        const file = join(import.meta.dirname, '..', published.folder, 'package.json');
        const negated = published.excluded.map(path => `!${path.replace(/\/$/, '')}`);

        // when
        const manifest = JSON.parse(readFileSync(file, 'utf-8')) as { files: string[] };

        // then
        expect(manifest.files).toEqual(expect.arrayContaining(negated));
    });
});

describe('given the packed copies of the packages', () => {
    /** The `package.json` of `@evoal/language`, as far as the check reads it. */
    const LANGUAGE_MANIFEST: Manifest = {
        version: '2027.4.0-dev.7',
        main: './out/index.js',
        types: './out/index.d.ts',
        files: ['out', '!out/browser', 'syntaxes']
    };

    /** The `package.json` of `@evoal/language-node`, as far as the check reads it. */
    const NODE_MANIFEST: Manifest = {
        version: '2027.4.0-dev.7',
        main: './out/index.js',
        types: './out/index.d.ts',
        files: ['out', '!out/language-server', '!out/language-server.cdx.json']
    };

    /** The files of a complete copy of `@evoal/language`. */
    const LANGUAGE_FILES = [
        'package.json',
        'README.md',
        LICENCE_FILE,
        'out/index.js',
        'out/index.d.ts',
        'out/index.js.map',
        'syntaxes/dl.tmLanguage.json'
    ];

    /** The `package.json` of `@evoal/models`, as far as the check reads it. */
    const MODELS_MANIFEST: Manifest = {
        version: '2027.4.0-dev.7',
        main: './out/index.js',
        types: './out/index.d.ts',
        files: ['out', '!out/browser']
    };

    /** The files of a complete copy of `@evoal/language-node`. */
    const NODE_FILES = ['package.json', 'README.md', LICENCE_FILE, 'out/index.js', 'out/index.d.ts'];

    /** The files of a complete copy of `@evoal/models`. */
    const MODELS_FILES = [
        'package.json',
        'README.md',
        LICENCE_FILE,
        'out/index.js',
        'out/index.d.ts',
        'out/generated/base/index.js'
    ];

    /** @returns The packages as `npm pack --json` reports them, with the files of each. */
    function packedOf(languageFiles: readonly string[],
                      nodeFiles = NODE_FILES,
                      modelsFiles = MODELS_FILES): PackedPackage[] {
        const filesOf = (paths: readonly string[]) => paths.map(path => ({ path }));

        return [
            { name: '@evoal/models', filename: 'evoal-models.tgz', files: filesOf(modelsFiles) },
            { name: '@evoal/language', filename: 'evoal-language.tgz', files: filesOf(languageFiles) },
            { name: '@evoal/language-node', filename: 'evoal-language-node.tgz', files: filesOf(nodeFiles) }
        ];
    }

    /** The manifests of the published packages by their names. */
    const MANIFESTS = new Map([
        ['@evoal/language', LANGUAGE_MANIFEST],
        ['@evoal/language-node', NODE_MANIFEST],
        ['@evoal/models', MODELS_MANIFEST]
    ]);

    /** @returns The manifest of the published package. */
    function manifestOf(published: { readonly name: string }): Manifest {
        const manifest = MANIFESTS.get(published.name);
        if(manifest === undefined) {
            throw new Error(`No manifest of ${published.name}.`);
        }

        return manifest;
    }

    test('a complete copy lacks nothing', () => {
        // when
        const missing = missingFilesOf(LANGUAGE_FILES, LANGUAGE_MANIFEST);

        // then
        expect(missing).toEqual([]);
    });

    test('a copy without syntaxes lacks the folder that files names', () => {
        // given
        const files = LANGUAGE_FILES.filter(file => !file.startsWith('syntaxes/'));

        // when
        const missing = missingFilesOf(files, LANGUAGE_MANIFEST);

        // then
        expect(missing).toEqual(['syntaxes']);
    });

    test('a copy without out/index.d.ts lacks its types', () => {
        // given
        const files = LANGUAGE_FILES.filter(file => file !== 'out/index.d.ts');

        // when
        const missing = missingFilesOf(files, LANGUAGE_MANIFEST);

        // then
        expect(missing).toEqual(['out/index.d.ts']);
    });

    test('a copy without out lacks main, types and the folder', () => {
        // given
        const files = NODE_FILES.filter(file => !file.startsWith('out/'));

        // when
        const missing = missingFilesOf(files, NODE_MANIFEST);

        // then
        expect(missing).toEqual(['out/index.js', 'out/index.d.ts', 'out']);
    });

    test('a copy without a target of exports or a file of bin lacks them', () => {
        // given
        const manifest: Manifest = {
            version: '2027.4.0',
            exports: {
                '.': { types: './out/index.d.ts', default: './out/index.js' },
                './export': { node: [{ types: './out/export/index.d.ts' }, './out/export/index.js'] },
                './internal/*': null,
                './package.json': './package.json',
                './syntaxes/*': './syntaxes/*'
            },
            bin: { 'a-tool': 'out/cli/main.js', 'b-tool': './out/index.js' }
        };

        // when
        const missing = missingFilesOf(NODE_FILES, manifest);

        // then
        expect(missing).toEqual(['out/export/index.d.ts', 'out/export/index.js', 'out/cli/main.js']);
    });

    test('a copy with one export and one command as paths lacks nothing', () => {
        // given
        const manifest = { version: '2027.4.0', exports: './out/index.js', bin: './out/index.js' };

        // when
        const missing = missingFilesOf(NODE_FILES, manifest);

        // then
        expect(missing).toEqual([]);
    });

    test('a folder entry with a trailing slash counts by the files in the folder', () => {
        // given
        const manifest = { version: '2027.4.0', files: ['./out/', 'syntaxes/'] };

        // when
        const missing = missingFilesOf(['package.json', 'README.md', LICENCE_FILE, 'out/index.js'], manifest);

        // then
        expect(missing).toEqual(['syntaxes']);
    });

    test('a file that only starts with the name of an entry does not count for it', () => {
        // given
        const manifest = { version: '2027.4.0', files: ['out'] };

        // when
        const missing = missingFilesOf(['package.json', 'README.md', LICENCE_FILE, 'outline.js'], manifest);

        // then
        expect(missing).toEqual(['out']);
    });

    test('complete copies pass the check', () => {
        // when
        const check = () => checkPacked(packedOf(LANGUAGE_FILES), manifestOf);

        // then
        expect(check).not.toThrow();
    });

    test('a copy without syntaxes fails the check with the name of the package', () => {
        // given
        const packed = packedOf(LANGUAGE_FILES.filter(file => !file.startsWith('syntaxes/')));

        // when
        const check = () => checkPacked(packed, manifestOf);

        // then
        expect(check).toThrow('The package @evoal/language lacks syntaxes.');
    });

    test('a copy with the bundled language server fails the check', () => {
        // given
        const packed = packedOf(LANGUAGE_FILES, [...NODE_FILES, 'out/language-server/main.cjs']);

        // when
        const check = () => checkPacked(packed, manifestOf);

        // then
        expect(check).toThrow('@evoal/language-node contains files that it has to leave out (files in its '
                              + 'package.json): out/language-server/main.cjs');
    });

    test('a copy of @evoal/models with the browser bundle fails the check', () => {
        // given
        const packed = packedOf(LANGUAGE_FILES, NODE_FILES, [...MODELS_FILES, 'out/browser/index.js']);

        // when
        const check = () => checkPacked(packed, manifestOf);

        // then
        expect(check).toThrow('@evoal/models contains files that it has to leave out (files in its '
                              + 'package.json): out/browser/index.js');
    });

    test('a copy of @evoal/models without out lacks main, types and the folder', () => {
        // given
        const packed = packedOf(LANGUAGE_FILES, NODE_FILES, MODELS_FILES.filter(file => !file.startsWith('out/')));

        // when
        const check = () => checkPacked(packed, manifestOf);

        // then
        expect(check).toThrow('The package @evoal/models lacks out/index.js, out/index.d.ts, out.');
    });

    test('a package that npm did not pack fails the check', () => {
        // given
        const packed = packedOf(LANGUAGE_FILES).slice(0, 2);

        // when
        const check = () => checkPacked(packed, manifestOf);

        // then
        expect(check).toThrow('npm pack did not pack @evoal/language-node.');
    });

    describe('and their folders', () => {
        let staged: string;

        beforeEach(() => {
            staged = mkdtempSync(join(tmpdir(), 'evoal-staged-test-'));
            const manifests = [
                ['language', LANGUAGE_MANIFEST],
                ['language-node', NODE_MANIFEST],
                ['models', MODELS_MANIFEST]
            ] as const;
            for(const [folder, manifest] of manifests) {
                mkdirSync(join(staged, folder));
                writeFileSync(join(staged, folder, 'package.json'), JSON.stringify(manifest));
            }
        });

        afterEach(() => {
            rmSync(staged, { recursive: true, force: true });
        });

        /** @returns An npm that answers `npm pack` with the packages and records the commands. */
        function npmPacking(packed: readonly PackedPackage[], commands: string[][]): Npm {
            return args => {
                commands.push([...args]);

                return { status: 0, stdout: JSON.stringify(packed), stderr: '' };
            };
        }

        test('the check packs the copies without writing archives and returns the packed packages', () => {
            // given
            const commands: string[][] = [];
            const packed = packedOf(LANGUAGE_FILES);

            // when
            const checked = checkStaged(npmPacking(packed, commands), staged);

            // then
            expect(checked).toEqual(packed);
            expect(commands).toEqual([
                ['pack', '--dry-run', '--json', join(staged, 'models'), join(staged, 'language'),
                 join(staged, 'language-node')]
            ]);
        });

        test('a copy without the types that its package.json names fails the check', () => {
            // given
            const packed = packedOf(LANGUAGE_FILES, NODE_FILES.filter(file => file !== 'out/index.d.ts'));

            // when
            const check = () => checkStaged(npmPacking(packed, []), staged);

            // then
            expect(check).toThrow('The package @evoal/language-node lacks out/index.d.ts.');
        });

        test('a failing npm pack fails the check', () => {
            // when
            const check = () => checkStaged(() => FORBIDDEN, staged);

            // then
            expect(check).toThrow('npm pack --dry-run of the copies failed: npm error code E403');
        });
    });
});

describe('given the repository of a package.json', () => {
    const language = PACKAGES.find(({ name }) => name === '@evoal/language')!;

    /** The repository of `@evoal/language` on the GitHub mirror. */
    const MIRROR = {
        type: 'git',
        url: 'git+https://github.com/EvoAlOSS/evoal-core.git',
        directory: 'src/languages-ts/language'
    };

    test.each(PACKAGES)('the package.json of $name names its folder in the GitHub mirror', published => {
        // given
        const file = join(import.meta.dirname, '..', published.folder, 'package.json');

        // when
        const manifest = JSON.parse(readFileSync(file, 'utf-8')) as Manifest;

        // then
        expect(namesRepositoryOf(manifest, published)).toBe(true);
    });

    test('the folder of the package in the GitHub mirror is accepted', () => {
        // when
        const names = namesRepositoryOf({ version: '2027.4.0', repository: MIRROR }, language);

        // then
        expect(names).toBe(true);
    });

    test('the folder of another package is rejected', () => {
        // given
        const repository = { ...MIRROR, directory: 'src/languages-ts/language-node' };

        // when
        const names = namesRepositoryOf({ version: '2027.4.0', repository }, language);

        // then
        expect(names).toBe(false);
    });

    test('another repository is rejected', () => {
        // given
        const repository = { ...MIRROR, url: 'git+https://gitlab.example/evoal-core.git' };

        // when
        const names = namesRepositoryOf({ version: '2027.4.0', repository }, language);

        // then
        expect(names).toBe(false);
    });

    test('a repository without its folder or as a string is rejected', () => {
        // when
        const names = [
            namesRepositoryOf({ version: '2027.4.0', repository: { type: 'git', url: MIRROR.url } }, language),
            namesRepositoryOf({ version: '2027.4.0', repository: 'github:EvoAlOSS/evoal-core' }, language),
            namesRepositoryOf({ version: '2027.4.0' }, language)
        ];

        // then
        expect(names).toEqual([false, false, false]);
    });
});
