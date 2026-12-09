/**
 * Writes the version that the language server reports to `src/generated/version.ts`, so that the
 *   server does not read it at run time. It is the value of the environment variable
 *   `EVOAL_SERVER_VERSION` if it is set, e.g. the Maven version of EvoAl that CI builds
 *   (`2027.4.0-rc1-SNAPSHOT` on develop), otherwise the version of the package.
 */
import { mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const PACKAGE_FOLDER = join(dirname(fileURLToPath(import.meta.url)), '..');
const PACKAGE_FILE = join(PACKAGE_FOLDER, 'package.json');
const VERSION_FILE = join(PACKAGE_FOLDER, 'src/generated/version.ts');

const { version: packageVersion } = JSON.parse(readFileSync(PACKAGE_FILE, 'utf-8')) as { version: string };
const serverVersion = process.env.EVOAL_SERVER_VERSION?.trim() ?? '';
const version = serverVersion === '' ? packageVersion : serverVersion;
const origin = serverVersion === '' ? 'package.json' : 'EVOAL_SERVER_VERSION';
mkdirSync(dirname(VERSION_FILE), { recursive: true });
writeFileSync(VERSION_FILE, [
    `// Written by scripts/write-version.ts from ${origin}. Do not edit.`,
    '',
    '/**',
    ' * The version that the language server reports: EvoAl\'s version that CI builds, or the version of',
    ' *   the package.',
    ' */',
    `export const VERSION = ${JSON.stringify(version)};`,
    ''
].join('\n'));
