import { AstUtils, EmptyFileSystem, type AstNode } from 'langium';
import { describe, expect, test } from 'vitest';

import {
    isDefinitionModule,
    isNumberLiteral,
    isStringLiteral,
    type DefinitionModule
} from '../src/generated/ast.js';
import { SI_PREFIXES } from '../src/interpreter/si-prefixes.js';
import { createEvoalServices } from '../src/services.js';

const services = createEvoalServices(EmptyFileSystem);

/**
 * Parses the text as a DL module and expects no syntax error.
 *
 * @returns The module.
 */
function parse(text: string): DefinitionModule {
    const result = services.definitionLanguage.parser.LangiumParser.parse<AstNode>(text);
    const isModule = isDefinitionModule(result.value);
    expect(result.parserErrors).toEqual([]);
    expect(isModule).toBe(true);

    return result.value as DefinitionModule;
}

describe('given a name', () => {
    test.each(["'a.b'", 'a.b', "'a'.'b'", "'a'.b"])('%s is the name a.b', name => {
        // given
        const text = `module ${name} { }`;

        // when
        const module = parse(text);

        // then
        expect(module.name).toBe('a.b');
    });

    test.each(["'x'", 'x'])('%s is the name x', name => {
        // given
        const text = `module m { type ${name} {} }`;

        // when
        const module = parse(text);

        // then
        expect(module.types[0].name).toBe('x');
    });

    test('the target of an import loses its quotes', () => {
        // given
        const text = "import \"definitions\" from 'a.b.c'; module m { }";

        // when
        const module = parse(text);

        // then
        expect(module.imports[0].language).toBe('definitions');
        expect(module.imports[0].importedNamespace).toBe('a.b.c');
    });
});

/** A number with each SI prefix, and the prefix. */
const EVERY_PREFIX = [...SI_PREFIXES.keys()].map((symbol): [string, string] => [`2 ${symbol}`, symbol]);

describe('given an SI prefix', () => {
    test.each([
        ['100µ', 'µ'],
        ['100μ', 'µ'],
        ['2.5 μ', 'µ'],
        ['2.5k', 'k'],
        ['1E-7', undefined],
        ['2', undefined],
        ...EVERY_PREFIX
    ])('the prefix of %s is %s', (number, prefix) => {
        // given
        const text = `module m { const real c := ${number}; }`;

        // when
        const module = parse(text);
        const literal = AstUtils.streamAst(module).find(isNumberLiteral);

        // then
        expect(literal?.prefix).toBe(prefix);
    });
});

describe('given a string', () => {
    test.each([
        ['"text"', 'text'],
        ['""', ''],
        ['"a\\bb"', 'a\bb'],
        ['"a\\tb"', 'a\tb'],
        ['"a\\nb"', 'a\nb'],
        ['"a\\fb"', 'a\fb'],
        ['"a\\rb"', 'a\rb'],
        ['"a\\"b"', 'a"b'],
        ['"a\\\'b"', "a'b"],
        ['"a\\\\b"', 'a\\b'],
        ['"\\u0041"', 'A'],
        ['"a\\u00e4\\u00E4b"', 'aääb'],
        ['"\\uD83D\\uDE00"', '\u{1f600}'],
        ['"\\\\u0041"', '\\u0041'],
        ['"a\nb\tc"', 'a\nb\tc']
    ])('the text of %j is %j, as in Xtext', (string, expected) => {
        // given
        const text = `module m { const string c := ${string}; }`;

        // when
        const module = parse(text);
        const literal = AstUtils.streamAst(module).find(isStringLiteral);

        // then
        expect(literal?.literal).toBe(expected);
    });
});
