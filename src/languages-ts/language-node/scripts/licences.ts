/**
 * The check of the licences of the npm packages that the language server bundles (Q-392-20): a
 *   package needs one plain SPDX licence id for which core.main has a licence text, as the release
 *   writes the texts of all its licences from there. A licence expression (`MIT OR Apache-2.0`), a
 *   name instead of an SPDX id, an id without a text, a licence that is not one string (e.g. an
 *   object with `type` and `url`) or a missing licence fails the bundle. EvoAl
 *   then has to choose the licence of the package explicitly, as it does for the Java libraries.
 */
import { readdirSync } from 'node:fs';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

/** The folder of core.main's licence texts, `<SPDX id>.txt`, in the repository. */
export const LICENCE_TEXTS_FOLDER = resolve(dirname(fileURLToPath(import.meta.url)),
                                            '../../../evoal/core/de.evoal.core.main/src/main/resources',
                                            'META-INF/evoal/licenses');

/** An operator or a parenthesis of an SPDX licence expression, e.g. `MIT OR Apache-2.0`. */
const EXPRESSION = /\s(AND|OR|WITH)\s|[()]/i;

/** A licence that is one SPDX identifier, not a name or an expression. */
const SPDX_IDENTIFIER = /^[A-Za-z0-9.+-]+$/;

/** The file of a licence text, e.g. `MIT.txt`. */
const TEXT_FILE = /^(.+)\.txt$/;

/**
 * @param name The name of the package.
 * @param version The version of the package.
 * @param licence The value of `license` in its `package.json`.
 * @param knownIds The SPDX ids for which core.main has a licence text.
 * @returns The licence of the package: the SPDX id of its `package.json`.
 * @throws Error If the package has no licence, a licence that is not one string, a licence
 *   expression, a name instead of an SPDX id, or an SPDX id for which core.main has no licence
 *   text.
 */
export function checkedLicenceOf(name: string,
                                 version: string,
                                 licence: unknown,
                                 knownIds: ReadonlySet<string>): string {
    const known = [...knownIds].toSorted().join(', ');
    const choose = 'EvoAl has to choose the licence under which it uses the package explicitly, '
                   + `as one SPDX id with a licence text in core.main (${known}).`;
    const prefix = `The npm package ${name} ${version}`;
    const missing = licence === undefined || licence === null || (typeof licence === 'string' && licence.trim() === '');
    if(missing) {
        throw new Error(`${prefix} states no licence in its package.json. ${choose}`);
    }

    if(typeof licence !== 'string') {
        throw new Error(`${prefix} does not give its licence as one SPDX id string in its package.json, but as `
                        + `${JSON.stringify(licence)}. ${choose}`);
    }

    if(EXPRESSION.test(licence)) {
        throw new Error(`${prefix} states the licence expression '${licence}'. ${choose}`);
    }

    if(!SPDX_IDENTIFIER.test(licence)) {
        throw new Error(`${prefix} states the licence '${licence}' by name, not as an SPDX id. ${choose}`);
    }

    if(!knownIds.has(licence)) {
        throw new Error(`${prefix} states the licence '${licence}', for which core.main has no licence text. `
                        + choose);
    }

    return licence;
}

/**
 * @param folder The folder of the licence texts, by default core.main's.
 * @returns The SPDX ids of the licence texts in the folder, e.g. `MIT` for `MIT.txt`.
 */
export function knownLicenceIdsOf(folder = LICENCE_TEXTS_FOLDER): Set<string> {
    const ids = readdirSync(folder).map(file => TEXT_FILE.exec(file)?.[1])
                                   .filter(id => id !== undefined);

    return new Set(ids);
}
