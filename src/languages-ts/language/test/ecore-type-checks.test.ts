import { beforeEach, describe, expect, test } from 'vitest';

import { CONSTRAINTS, coreDefinitions } from './core-definitions.js';
import { describeDiagnostic, Workspace } from './workspace.js';

const ECORE = 'de/evoal/core/ecore.dl';

let workspace: Workspace;

beforeEach(() => {
    workspace = new Workspace().write(CONSTRAINTS)
                               .write({ [ECORE]: coreDefinitions('core/de.evoal.core.main', ECORE) });
});

/**
 * @returns The diagnostics of a DDL module with the data.
 */
async function dataDiagnostics(data: string): Promise<string[]> {
    workspace.write({
        'test.dl': "module 'test' { type 'other' {} }",
        'test.ddl': `
            import "definitions" from 'de.evoal.core.ecore';
            import "definitions" from 'test';
            module 'test' { data: ${data} }`
    });
    const diagnostics = await workspace.validate('test.ddl');

    return diagnostics.map(describeDiagnostic);
}

/**
 * @returns An `@EcoreType` with two files and the root.
 */
function ecoreType(root: string): string {
    return `@EcoreType { files := ["a.ecore", "b.ecore"]; root := "${root}"; }`;
}

describe('given data of an Ecore model', () => {
    test.each(['a.ecore#//A', 'b.ecore#//sub/B'])('the root %s can be a class', async root => {
        // when
        const diagnostics = await dataDiagnostics(`${ecoreType(root)} data 'm' of instance 'ecore-model';`);

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        ['a.ecore', "'root' (a.ecore) has no '#': write it as <file>#//<class>"],
        ['c.ecore#//C', "'root' (c.ecore#//C) names the file 'c.ecore', which is not in 'files'"],
        ['a.ecore#//', "'root' (a.ecore#//) names no class: write it as <file>#//<class>"],
        ['a.ecore#A', "'root' (a.ecore#A) names no class: write it as <file>#//<class>"]
    ])('the root %s is no class', async (root, problem) => {
        // when
        const diagnostics = await dataDiagnostics(`${ecoreType(root)} data 'm' of instance 'ecore-model';`);

        // then
        expect(diagnostics).toEqual([`error: The @EcoreType of the data 'm' cannot be loaded: ${problem}.`]);
    });

    test('an annotation without files is an error', async () => {
        // when
        const diagnostics = await dataDiagnostics(
            "@EcoreType { files := []; root := \"a.ecore#//A\"; } data 'm' of instance 'ecore-model';");

        // then
        expect(diagnostics).toEqual([
            "error: The @EcoreType of the data 'm' cannot be loaded: 'files' names no file."
        ]);
    });

    test.each([['', 0], [`${ecoreType('a.ecore#//A')} ${ecoreType('a.ecore#//A')}`, 2]])(
        'the annotations "%s" are not exactly one', async (annotations, count) => {
            // when
            const diagnostics = await dataDiagnostics(`${annotations} data 'm' of instance 'ecore-model';`);

            // then
            expect(diagnostics).toEqual([`error: The data 'm' needs exactly one @EcoreType, but has ${count}.`]);
        });
});

describe('given an @EcoreType on something else', () => {
    test.each(["data 'm' of instance 'other';", "real data 'r';"])('it is an error on %s', async data => {
        // when
        const diagnostics = await dataDiagnostics(`${ecoreType('a.ecore#//A')} ${data}`);

        // then
        expect(diagnostics).toEqual(["error: @EcoreType is only allowed on data of type 'ecore-model'."]);
    });

    test('a type that links to nothing gives no second error', async () => {
        // when
        const diagnostics = await dataDiagnostics(`${ecoreType('a.ecore#//A')} data 'm' of instance 'missing';`);

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toContain('Could not resolve');
    });
});
