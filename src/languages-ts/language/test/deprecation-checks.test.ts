import { beforeEach, describe, expect, test } from 'vitest';

import { isIntType, type DefinitionModule } from '../src/index.js';
import { describeDiagnostic, Workspace, type Diagnostic } from './workspace.js';

/** The tag of deprecated syntax in LSP. */
const DEPRECATED = 2;

/** The warning of the old name of the type `integer`. */
const WARNING = "warning: 'int' is deprecated, use 'integer'.";

let workspace: Workspace;

beforeEach(() => {
    workspace = new Workspace();
});

/**
 * @returns The text of a DL module with the definition.
 */
function moduleWith(definition: string): string {
    return `module 'test' { ${definition} }`;
}

/**
 * @returns The diagnostics of a DL module with the definition.
 */
function diagnosticsOf(definition: string): Promise<Diagnostic[]> {
    return workspace.write({ 'test.dl': moduleWith(definition) }).validate('test.dl');
}

/** Definitions with the type `integer` in each place, written `int` with one word. */
const DEFINITIONS = [
    ['an attribute', "type 'T' { 'a' : int; }"],
    ['an optional attribute', "type 'T' { 'a' : optional int; }"],
    ['an attribute with a default value', "type 'T' { 'a' : int := 1; }"],
    ['the elements of an array', "type 'T' { 'a' : array int; }"],
    ['the elements of the arrays of an array', "type 'T' { 'a' : array array int; }"],
    ['a constant', "const int 'c' := 1;"],
    ['a constant with an array', "const array int 'c' := [1, 2];"],
    ['a function', "def int 'f'();"],
    ['a function that returns an array', "def array int 'f'();"],
    ['a parameter', "def real 'f'(real 'x', int 'n');"],
    ['a parameter with an array', "def real 'f'(array int 'n');"],
    ['a type after a comment', "const /* int */ int 'c' := 1;"]
];

describe("given the type integer with its old name 'int'", () => {
    test.each(DEFINITIONS)('%s has a warning at the word', async (_, definition) => {
        // given
        const text = moduleWith(definition);
        const start = text.search(/int(;| [:'])/);

        // when
        const diagnostics = await diagnosticsOf(definition);

        // then
        expect(diagnostics.map(describeDiagnostic)).toEqual([WARNING]);
        expect(diagnostics[0].tags).toEqual([DEPRECATED]);
        expect(diagnostics[0].range).toEqual({
            start: { line: 0, character: start },
            end: { line: 0, character: start + 'int'.length }
        });
    });

    test('each use has a warning', async () => {
        // given
        const text = "type 'T' { 'a' : int; 'b' : integer; } def int 'f'(int 'n', real 'r');";

        // when
        const diagnostics = await diagnosticsOf(text);

        // then
        expect(diagnostics.map(describeDiagnostic)).toEqual([WARNING, WARNING, WARNING]);
    });
});

describe("given the type integer with its name 'integer'", () => {
    test.each(DEFINITIONS)('%s has no warning', async (_, definition) => {
        // when
        const diagnostics = await diagnosticsOf(definition.replaceAll(/\bint\b/g, 'integer'));

        // then
        expect(diagnostics).toEqual([]);
    });

    test("names in quotes can be 'int' and 'integer'", async () => {
        // when
        const diagnostics = await diagnosticsOf("type 'int' { 'integer' : integer; } const instance 'int' 'c' := "
                                                + "'int' { 'integer' := 1; };");

        // then
        expect(diagnostics).toEqual([]);
    });
});

describe('given both names of the type integer', () => {
    test.each(['integer', 'int'])('%s is the type of whole numbers', async type => {
        // given
        const text = moduleWith(`type 'T' { 'a' : ${type}; } const ${type} 'c' := 1; def ${type} 'f'(${type} 'n');`);

        // when
        const document = await workspace.write({ 'test.dl': text }).build('test.dl');

        // then
        const { constants, functions, types } = document.parseResult.value as DefinitionModule;
        const used = [types[0].attributes[0], constants[0], functions[0], functions[0].parameters[0]];
        expect(used.map(definition => isIntType(definition.type))).toEqual([true, true, true, true]);
    });

    test.each(['integer', 'int'])('a value that does not fit %s has the same message', async type => {
        // when
        const diagnostics = await diagnosticsOf(`const ${type} 'c' := 2.5;`);

        // then
        expect(diagnostics.map(describeDiagnostic))
            .toContain("error: 'c' expects an integer, but the value is 2.5.");
    });
});
