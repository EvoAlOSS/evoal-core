import { beforeEach, describe, expect, test } from 'vitest';

import { isDefinitionModule } from '../src/generated/ast.js';
import { CONSTRAINTS } from './core-definitions.js';
import { describeDiagnostic, Workspace } from './workspace.js';

/** An internal type, a type that extends it, a final type and a plain type. */
const TYPES = `
    import "definitions" from 'de.evoal.core.constraints';
    module 'types' {
        @Internal {}
        type 'internal' { 'n' : integer := 1; }
        type 'sub-internal' extends 'internal' {}
        final type 'leaf' {}
        type 'plain' {}
    }`;

let workspace: Workspace;

beforeEach(() => {
    workspace = new Workspace().write(CONSTRAINTS).write({ 'types.dl': TYPES });
});

/**
 * @returns The diagnostics of a DL module `test` with the text inside, which imports the types.
 */
async function diagnosticsOf(text: string): Promise<string[]> {
    const module = `import "definitions" from 'types'; module 'test' { ${text} }`;
    const diagnostics = await workspace.write({ 'test.dl': module }).validate('test.dl');

    return diagnostics.map(describeDiagnostic);
}

describe('given an internal type', () => {
    test('its declaration, its subtype and its annotation have no diagnostic', async () => {
        // when
        const diagnostics = await workspace.validate('types.dl');

        // then
        expect(diagnostics.map(describeDiagnostic)).toEqual([]);
    });

    test('an instance of it is an error', async () => {
        // when
        const diagnostics = await diagnosticsOf("const instance 'internal' c := 'internal' {};");

        // then
        expect(diagnostics).toEqual([
            "error: The type 'internal' is internal: only EvoAl creates its instances, and a file cannot write one."
        ]);
    });

    test('an instance of a type that extends it is an error that names both', async () => {
        // when
        const diagnostics = await diagnosticsOf("const instance 'internal' c := 'sub-internal' {};");

        // then
        expect(diagnostics).toEqual([
            "error: The type 'sub-internal' extends the internal type 'internal': only EvoAl creates its instances, "
            + 'and a file cannot write one.'
        ]);
    });

    test('an instance in another file type than DL is an error as well', async () => {
        // given
        workspace.write({
            'test.generator': `
                import "definitions" from 'types';
                module 'test' {
                    const instance 'internal' c := 'internal' {};
                    begin
                    end
                }`
        });

        // when
        const diagnostics = await workspace.validate('test.generator');

        // then
        expect(diagnostics.map(describeDiagnostic)).toEqual([
            "error: The type 'internal' is internal: only EvoAl creates its instances, and a file cannot write one."
        ]);
    });
});

describe('given an internal type in an OL file', () => {
    test("the type of 'specify' and of 'configure' is checked as well", async () => {
        // given
        workspace.write({
            'data.ddl': "module 'data' { data: real data 'x'; real data 'y'; }",
            'test.ol': `
                import "definitions" from 'types';
                import "data" from 'data';
                module 'test' {
                    specify 'internal' 'p' { search for data 'x' map with 'plain' {} and minimise data 'y' }
                    configure 'sub-internal' for 'p' {}
                }`
        });

        // when
        const diagnostics = await workspace.validate('test.ol');

        // then
        expect(diagnostics.map(describeDiagnostic).filter(message => message.includes('only EvoAl'))).toEqual([
            "error: The type 'internal' is internal: only EvoAl creates its instances, and a file cannot write one.",
            "error: The type 'sub-internal' extends the internal type 'internal': only EvoAl creates its instances, "
            + 'and a file cannot write one.'
        ]);
    });
});

describe('given a final type', () => {
    test("'final' is read into the type", async () => {
        // when
        const document = await workspace.build('types.dl');

        // then
        const root = document.parseResult.value;
        const types = isDefinitionModule(root) ? root.types : [];
        expect(types.map(type => [type.name, type.final])).toEqual([
            ['internal', false],
            ['sub-internal', false],
            ['leaf', true],
            ['plain', false]
        ]);
    });

    test('an instance of it has no diagnostic', async () => {
        // when
        const diagnostics = await diagnosticsOf("const instance 'leaf' c := 'leaf' {};");

        // then
        expect(diagnostics).toEqual([]);
    });

    test('a type that extends it is an error, its subtype is not reported again', async () => {
        // when
        const diagnostics = await diagnosticsOf("type 'branch' extends 'leaf' {} type 'twig' extends 'branch' {}");

        // then
        expect(diagnostics).toEqual(["error: The type 'branch' extends 'leaf', which is final: no type can extend it."]);
    });

    test('a final type may extend another type', async () => {
        // when
        const diagnostics = await diagnosticsOf("final type 'own' extends 'plain' {}");

        // then
        expect(diagnostics).toEqual([]);
    });

    test('a type that is abstract and final is an error', async () => {
        // when
        const diagnostics = await diagnosticsOf("abstract final type 'nothing' {}");

        // then
        expect(diagnostics).toEqual([
            "error: The type 'nothing' is abstract and final, so it can have no instances: an abstract type has none "
            + 'of its own, and no type can extend a final one.'
        ]);
    });
});

describe('given a plain type', () => {
    test('an instance of it and a type that extends it have no diagnostic', async () => {
        // when
        const diagnostics = await diagnosticsOf("type 'more' extends 'plain' {} const instance 'plain' c := 'more' {};");

        // then
        expect(diagnostics).toEqual([]);
    });
});

