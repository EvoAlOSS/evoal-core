import { beforeAll, describe, expect, test } from 'vitest';

import { coreDefinitions } from './core-definitions.js';
import { describeDiagnostic, Workspace } from './workspace.js';

/** The imported modules: types with attributes of each kind, the data of problems, and data. */
const MODULES = {
    'de/x/types.dl': `
        module 'de.x.types' {
            abstract type 'Abstract' {
                'a' : real;
            }
            type 'Concrete' extends 'Abstract' {
                'b' : optional real;
                'c' : real := 1.0;
            }
            type 'Problem' {}
        }`,
    'de/x/data.ddl': `
        module 'de.x.data' {
            data:
                real data 'x';
        }`,
    'de/x/problem.ol': `
        module 'de.x.problem' {
        }`,
    'de/x/given.dl': `
        import "definitions" from 'de.evoal.optimisation.core';
        module 'de.x.given' {
            abstract type 'AbstractData' extends 'problem-data' {
                'a' : real;
            }
            type 'ConcreteData' extends 'AbstractData' {
                'c' : real := 1.0;
            }
            type 'Function' extends 'optimisation-function' {}
        }`,
    'de/evoal/core/base.dl': coreDefinitions('core/de.evoal.core.main', 'de/evoal/core/base.dl'),
    'de/evoal/core/constraints.dl': coreDefinitions('core/de.evoal.core.main', 'de/evoal/core/constraints.dl'),
    'de/evoal/optimisation/core.dl': coreDefinitions('plugins/de.evoal.optimisation.api',
                                                     'de/evoal/optimisation/core.dl')
};

let workspace: Workspace;

beforeAll(() => {
    workspace = new Workspace().write(MODULES);
});

/**
 * Writes the file and builds it with its checks.
 *
 * @returns Its diagnostics, e.g. `error: The type 'A' is abstract …`.
 */
async function diagnosticsOf(path: string, text: string): Promise<string[]> {
    const diagnostics = await workspace.write({ [path]: text }).validate(path);

    return diagnostics.map(describeDiagnostic);
}

/**
 * @returns A DL module `test` with the text inside, which imports `de.x.types`.
 */
function definitions(text: string): string {
    return `import "definitions" from 'de.x.types'; module 'test' { ${text} }`;
}

describe('given imports', () => {
    test('imports of known languages whose files are found have no error', async () => {
        // given
        const text = `
            import "definitions" from 'de.x.types';
            import "data" from 'de.x.data';
            import "optimisation" from 'de.x.problem';
            module 'test' {}`;

        // when
        const diagnostics = await diagnosticsOf('imports/test.ol', text);

        // then
        expect(diagnostics).toEqual([]);
    });

    test('an import whose file is not found is an error', async () => {
        // given
        const text = "import \"definitions\" from 'de.x.missing'; module 'test' {}";

        // when
        const diagnostics = await diagnosticsOf('missing/test.dl', text);

        // then
        expect(diagnostics).toEqual([
            "error: The module 'de.x.missing' is not found: the search path has no file de/x/missing.dl."
        ]);
    });

    test('an import of an unknown language is an error that names the known ones', async () => {
        // given
        const text = "import \"definition\" from 'de.x.types'; module 'test' {}";

        // when
        const diagnostics = await diagnosticsOf('unknown/test.dl', text);

        // then
        expect(diagnostics).toEqual([
            "error: Unknown language 'definition' in the import of 'de.x.types'. "
            + "Known languages: 'data', 'definitions', 'optimisation'."
        ]);
    });

    test.each([
        ['language/test.dl', 'data', "A .dl file cannot import 'data', only 'definitions'."],
        ['language/test.dl', 'optimisation', "A .dl file cannot import 'optimisation', only 'definitions'."],
        ['language/test.ddl', 'optimisation',
         "A .ddl file cannot import 'optimisation', only 'definitions', 'data'."],
        ['language/test.mll', 'optimisation',
         "A .mll file cannot import 'optimisation', only 'definitions', 'data'."],
        ['language/test.generator', 'optimisation',
         "A .generator file cannot import 'optimisation', only 'definitions', 'data'."]
    ])('in %s an import of the language %s is an error', async (path, language, message) => {
        // given
        const module = language === 'data' ? 'de.x.data' : 'de.x.problem';
        // the module of an MLL or generator file has a syntax error here, the imports are parsed
        const text = `import "${language}" from '${module}'; module 'test' { }`;

        // when
        const diagnostics = await diagnosticsOf(path, text);

        // then
        expect(diagnostics).toContain(`error: ${message}`);
        expect(diagnostics.filter(diagnostic => diagnostic.includes('import'))).toHaveLength(1);
    });

    test.each([
        ['without language and module', 'import'],
        ['without module', 'import "definitions" from ;'],
        ['without language', "import from 'de.x.types';"]
    ])('an unfinished import %s has only syntax errors', async (_, unfinished) => {
        // given
        const text = `${unfinished} module 'test' {}`;

        // when
        const diagnostics = await diagnosticsOf('unfinished/test.dl', text);

        // then
        expect(diagnostics.length).toBeGreaterThan(0);
        expect(diagnostics.filter(diagnostic => diagnostic.includes('undefined'))).toEqual([]);
        expect(diagnostics.filter(diagnostic => diagnostic.includes('Unknown language'))).toEqual([]);
        expect(diagnostics.filter(diagnostic => diagnostic.includes('is not found'))).toEqual([]);
    });

    test.each(['allowed/test.ddl', 'allowed/test.mll', 'allowed/test.generator'])(
        'in %s imports of definitions and data have no error', async path => {
            // given
            const text = "import \"definitions\" from 'de.x.types'; import \"data\" from 'de.x.data'; "
                         + "module 'test' { }";

            // when
            const diagnostics = await diagnosticsOf(path, text);

            // then
            expect(diagnostics.filter(diagnostic => diagnostic.includes('import'))).toEqual([]);
        });
});

describe('given types', () => {
    test('a type that extends itself is an error', async () => {
        // given
        const text = definitions("type 'A' extends 'A' {}");

        // when
        const diagnostics = await diagnosticsOf('self/test.dl', text);

        // then
        expect(diagnostics).toEqual(["error: The type 'A' inherits from itself: A extends A."]);
    });

    test('types that inherit from each other are an error in each type of the cycle', async () => {
        // given
        const text = definitions("type 'A' extends 'B' {} type 'B' extends 'C' {} type 'C' extends 'B' {}");

        // when
        const diagnostics = await diagnosticsOf('cycle/test.dl', text);

        // then
        expect(diagnostics).toEqual([
            "error: The type 'B' inherits from itself: B extends C extends B.",
            "error: The type 'C' inherits from itself: C extends B extends C."
        ]);
    });

    test('an attribute of a type in a cycle is not reported as defined in a supertype', async () => {
        // given
        const text = definitions("type 'A' extends 'B' { 'x' : int; } type 'B' extends 'A' {}");

        // when
        const diagnostics = await diagnosticsOf('cycle-attributes/test.dl', text);

        // then
        expect(diagnostics).toEqual([
            "error: The type 'A' inherits from itself: A extends B extends A.",
            "error: The type 'B' inherits from itself: B extends A extends B."
        ]);
    });

    test('an attribute that the type defines twice is an error', async () => {
        // given
        const text = definitions("type 'A' { 'x' : real; 'x' : int; }");

        // when
        const diagnostics = await diagnosticsOf('twice/test.dl', text);

        // then
        expect(diagnostics).toEqual(["error: The attribute 'x' is defined twice in 'A'."]);
    });

    test('an attribute that a supertype defines is an error', async () => {
        // given
        const text = definitions("type 'A' extends 'Concrete' { 'a' : real; }");

        // when
        const diagnostics = await diagnosticsOf('inherited/test.dl', text);

        // then
        expect(diagnostics).toEqual(["error: The attribute 'a' of 'A' is defined in a supertype already."]);
    });

    test('an enum literal that the enum defines twice is an error', async () => {
        // given
        const text = definitions("nominal enum 'E' ('red', 'green', 'red');");

        // when
        const diagnostics = await diagnosticsOf('literals/test.dl', text);

        // then
        expect(diagnostics).toEqual(["error: The literal 'red' is defined twice in 'E'."]);
    });

    test('an optional attribute with a default value is a warning', async () => {
        // given
        const text = definitions("type 'A' { 'x' : optional real := 1.0; }");

        // when
        const diagnostics = await diagnosticsOf('optional/test.dl', text);

        // then
        expect(diagnostics).toEqual([
            "warning: The optional attribute 'x' has a default value, which is used when no value is given."
        ]);
    });
});

describe('given a module', () => {
    test.each([
        ['a name with folders', 'de/x/y.dl', 'de.x.y'],
        ['a name without the folders of the file', 'de/x/y.dl', 'y'],
        ['a name that only ends the name of the file, as in Xtext', 'gp-example.dl', 'example']
    ])('%s that matches the end of the path has no error', async (_, path, name) => {
        // when
        const diagnostics = await diagnosticsOf(path, `module '${name}' {}`);

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        ['de/x/y.dl', 'de.z.y', 'de/z/y.dl'],
        ['example/search.ddl', 'example', 'example.ddl'],
        ['example/search.ol', 'example', 'example.ol'],
        ['example/search.mll', 'example', 'example.mll'],
        ['example/search.generator', 'example', 'example.generator']
    ])('in %s the name %s is an error', async (path, name, expected) => {
        // when
        const diagnostics = await diagnosticsOf(path, `module '${name}' {}`);

        // then
        expect(diagnostics).toContain(`error: The filename is expected to be '${expected}'.`);
    });

    test('an unfinished module without a name has only syntax errors', async () => {
        // when
        const diagnostics = await diagnosticsOf('nameless/test.dl', 'module {}');

        // then
        expect(diagnostics.length).toBeGreaterThan(0);
        expect(diagnostics.filter(diagnostic => diagnostic.includes('filename'))).toEqual([]);
    });
});

describe('given instances', () => {
    test('an attribute with several values is an error once, at its second value', async () => {
        // given
        const instance = "'Concrete' { 'a' := 1.0; 'a' := 2.0; 'a' := 3.0; }";
        const text = definitions(`const instance 'Concrete' 'i' := ${instance};`);

        // when
        const diagnostics = await workspace.write({ 'repeated/test.dl': text }).validate('repeated/test.dl');

        // then
        expect(diagnostics.map(describeDiagnostic)).toEqual([
            "error: Attribute 'a' is defined multiple times."
        ]);
        expect(diagnostics[0].range.start.character).toBe(text.indexOf("'a' := 2.0"));
    });

    test('an instance with a value for each attribute that needs one has no error', async () => {
        // given
        const text = definitions("const instance 'Concrete' 'i' := 'Concrete' { 'a' := 2.0; };");

        // when
        const diagnostics = await diagnosticsOf('complete/test.dl', text);

        // then
        expect(diagnostics).toEqual([]);
    });

    test('an instance of an abstract type is an error', async () => {
        // given
        const text = definitions("const instance 'Abstract' 'i' := 'Abstract' { 'a' := 2.0; };");

        // when
        const diagnostics = await diagnosticsOf('abstract/test.dl', text);

        // then
        expect(diagnostics).toEqual(["error: The type 'Abstract' is abstract and has no instances."]);
    });

    test('an instance without a value for an inherited attribute that needs one is an error', async () => {
        // given
        const text = definitions("const instance 'Concrete' 'i' := 'Concrete' { 'c' := 2.0; };");

        // when
        const diagnostics = await diagnosticsOf('required/test.dl', text);

        // then
        expect(diagnostics).toEqual(["error: The attribute 'a' of 'Concrete' needs a value."]);
    });
});

/**
 * @returns An OL module `test` whose problem gives the data, which imports `de.x.types`, `de.x.given` and `de.x.data`.
 */
function problemWithData(given: string): string {
    return `
        import "definitions" from 'de.x.types';
        import "definitions" from 'de.x.given';
        import "data" from 'de.x.data';
        module 'test' {
            specify 'Problem' 'p' {
                search for data 'x'
                map with 'Function' {}
                and minimise data 'x'
                given ${given}
            }
        }`;
}

describe('given the data of a problem', () => {
    test('data with a value for each attribute that needs one has no error', async () => {
        // given
        const text = problemWithData("'ConcreteData' { 'a' := 2.0; }");

        // when
        const diagnostics = await diagnosticsOf('given-complete/test.ol', text);

        // then
        expect(diagnostics).toEqual([]);
    });

    test('data of an abstract type is an error', async () => {
        // given
        const text = problemWithData("'AbstractData' { 'a' := 2.0; }");

        // when
        const diagnostics = await diagnosticsOf('given-abstract/test.ol', text);

        // then
        expect(diagnostics).toEqual(["error: The type 'AbstractData' is abstract and has no instances."]);
    });

    test('data without a value for an attribute that needs one is an error', async () => {
        // given
        const text = problemWithData("'ConcreteData' { 'c' := 2.0; }");

        // when
        const diagnostics = await diagnosticsOf('given-required/test.ol', text);

        // then
        expect(diagnostics).toEqual(["error: The attribute 'a' of 'ConcreteData' needs a value."]);
    });
});

describe('given literals', () => {
    test.each(['2.5k', '2.5 da', '1µ', '1μ', '3 E', '2147483647', '"a\\tb\\"c\\u00e4\\\\"'])(
        'the value %s has no error', async value => {
            // given
            const type = value.startsWith('"') ? 'string' : 'real';
            const text = definitions(`const ${type} 'v' := ${value};`);

            // when
            const diagnostics = await diagnosticsOf('valid-value/test.dl', text);

            // then
            expect(diagnostics).toEqual([]);
        });

    test('a name after a number that is no SI prefix is an error', async () => {
        // given
        const text = definitions("const real 'v' := 2.5 x;");

        // when
        const diagnostics = await diagnosticsOf('prefix/test.dl', text);

        // then
        expect(diagnostics).toEqual([
            "error: Unknown SI prefix 'x'. Allowed: Q, R, Y, Z, E, P, T, G, M, k, h, da, d, c, m, µ (or μ), n, p, "
            + "f, a, z, y, r, q. Is a ';' missing before 'x'?"
        ]);
    });

    test('an integer larger than an int of Java is an error', async () => {
        // given
        const text = definitions("const int 'v' := 2147483648;");

        // when
        const diagnostics = await diagnosticsOf('integer/test.dl', text);

        // then
        expect(diagnostics).toEqual(['error: The integer 2147483648 is too large. The largest integer is 2147483647.']);
    });

    test.each(['\\q', '\\u12', '\\x'])('the escape %s in a string is an error', async escape => {
        // given
        const text = definitions(`const string 'v' := "a${escape} b";`);

        // when
        const diagnostics = await workspace.write({ 'escape/test.dl': text }).validate('escape/test.dl');

        // then
        expect(diagnostics.map(describeDiagnostic)).toEqual([
            `error: Unknown escape '${escape}' in a string. Known are \\b, \\t, \\n, \\f, \\r, \\", \\', \\\\ `
            + 'and \\u with four hexadecimal digits.'
        ]);
        expect(diagnostics[0].range.start.character).toBe(text.indexOf(escape));
    });

    test('a name in single quotes is not checked for escapes, as in Xtext', async () => {
        // given
        const text = definitions("const real 'v\\q' := 1.0;");

        // when
        const diagnostics = await diagnosticsOf('name/test.dl', text);

        // then
        expect(diagnostics).toEqual([]);
    });
});

describe('given characters that XML does not allow', () => {
    /**
     * @returns The message for the character with the code.
     */
    function notAllowed(code: string, kind = 'a string'): string {
        return `error: The character U+${code} is not allowed in ${kind}, since the models of EvoAl are stored as XML.`;
    }

    test.each([
        ['the escape \\b', 'a\\bc', ['0008']],
        ['the escape \\f', '\\f', ['000C']],
        ['the escape \\u0001', 'a\\u0001', ['0001']],
        ['the escape \\uffff', '\\uffff', ['FFFF']],
        ['one half of a surrogate pair', '\\uD83D!', ['D83D']],
        ['a directly written control character', 'a\u0002b', ['0002']],
        ['two of them', '\\b\\\\b\\u001B', ['0008', '001B']]
    ])('%s in a string is an error', async (_, content, codes) => {
        // when
        const diagnostics = await diagnosticsOf('characters/test.dl', definitions(`const string 'v' := "${content}";`));

        // then
        expect(diagnostics).toEqual(codes.map(code => notAllowed(code)));
    });

    test('the error is at the escape', async () => {
        // given
        const text = 'module \'test\' {\n    const string \'v\' := "ab\\u0001c";\n}';

        // when
        const [diagnostic] = await workspace.write({ 'position/test.dl': text }).validate('position/test.dl');

        // then
        expect(diagnostic.range).toEqual({ start: { line: 1, character: 27 }, end: { line: 1, character: 33 } });
    });

    test('a directly written control character in a quoted name is an error at each use', async () => {
        // given
        const text = definitions("const real 'a\u0007' := 1.0; const real 'b' := 'a\u0007';");

        // when
        const diagnostics = await diagnosticsOf('characters/test.dl', text);

        // then
        expect(diagnostics).toEqual([notAllowed('0007', 'a name'), notAllowed('0007', 'a name')]);
    });

    test.each([
        ['tabs and line breaks', '\\t\\n\\r\t\n'],
        ['umlauts', 'ä\\u00e4'],
        ['characters outside the basic plane', '\u{1f600}\\uD83D\\uDE00'],
        ['a backslash before a letter', '\\\\b\\\\u0001']
    ])('%s have no error', async (_, content) => {
        // when
        const diagnostics = await diagnosticsOf('characters/test.dl', definitions(`const string 'v' := "${content}";`));

        // then
        expect(diagnostics).toEqual([]);
    });
});
