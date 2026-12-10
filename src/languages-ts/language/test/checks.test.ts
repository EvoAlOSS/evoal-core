import { beforeAll, describe, expect, test } from 'vitest';

import { Workspace, type Diagnostic } from './workspace.js';

/** The imported modules: types with attributes of each kind, and data. */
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
        }`
};

/** The severities of LSP, by their number. */
const SEVERITIES = ['', 'error', 'warning', 'information', 'hint'];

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
 * @returns The severity and the message of the diagnostic, e.g. `error: The type 'A' is abstract …`.
 */
function describeDiagnostic(diagnostic: Diagnostic): string {
    return `${SEVERITIES[diagnostic.severity ?? 1]}: ${diagnostic.message}`;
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
        const diagnostics = await diagnosticsOf('test/imports.ol', text);

        // then
        expect(diagnostics).toEqual([]);
    });

    test('an import whose file is not found is an error', async () => {
        // given
        const text = "import \"definitions\" from 'de.x.missing'; module 'test' {}";

        // when
        const diagnostics = await diagnosticsOf('test/missing.dl', text);

        // then
        expect(diagnostics).toEqual([
            "error: The module 'de.x.missing' is not found: the search path has no file de/x/missing.dl."
        ]);
    });

    test('an import of an unknown language is an error that names the known ones', async () => {
        // given
        const text = "import \"definition\" from 'de.x.types'; module 'test' {}";

        // when
        const diagnostics = await diagnosticsOf('test/unknown.dl', text);

        // then
        expect(diagnostics).toEqual([
            "error: Unknown language 'definition' in the import of 'de.x.types'. "
            + "Known languages: 'data', 'definitions', 'optimisation'."
        ]);
    });

    test.each([
        ['test/language.dl', 'data', "A .dl file cannot import 'data', only 'definitions'."],
        ['test/language.dl', 'optimisation', "A .dl file cannot import 'optimisation', only 'definitions'."],
        ['test/language.ddl', 'optimisation',
         "A .ddl file cannot import 'optimisation', only 'definitions', 'data'."],
        ['test/language.mll', 'optimisation',
         "A .mll file cannot import 'optimisation', only 'definitions', 'data'."],
        ['test/language.generator', 'optimisation',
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
        const diagnostics = await diagnosticsOf('test/unfinished.dl', text);

        // then
        expect(diagnostics.length).toBeGreaterThan(0);
        expect(diagnostics.filter(diagnostic => diagnostic.includes('undefined'))).toEqual([]);
        expect(diagnostics.filter(diagnostic => diagnostic.includes('Unknown language'))).toEqual([]);
        expect(diagnostics.filter(diagnostic => diagnostic.includes('is not found'))).toEqual([]);
    });

    test.each(['test/allowed.ddl', 'test/allowed.mll', 'test/allowed.generator'])(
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
        const diagnostics = await diagnosticsOf('test/self.dl', text);

        // then
        expect(diagnostics).toEqual(["error: The type 'A' inherits from itself: A extends A."]);
    });

    test('types that inherit from each other are an error in each type of the cycle', async () => {
        // given
        const text = definitions("type 'A' extends 'B' {} type 'B' extends 'C' {} type 'C' extends 'B' {}");

        // when
        const diagnostics = await diagnosticsOf('test/cycle.dl', text);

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
        const diagnostics = await diagnosticsOf('test/cycle-attributes.dl', text);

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
        const diagnostics = await diagnosticsOf('test/twice.dl', text);

        // then
        expect(diagnostics).toEqual(["error: The attribute 'x' is defined twice in 'A'."]);
    });

    test('an attribute that a supertype defines is an error', async () => {
        // given
        const text = definitions("type 'A' extends 'Concrete' { 'a' : real; }");

        // when
        const diagnostics = await diagnosticsOf('test/inherited.dl', text);

        // then
        expect(diagnostics).toEqual(["error: The attribute 'a' of 'A' is defined in a supertype already."]);
    });

    test('an enum literal that the enum defines twice is an error', async () => {
        // given
        const text = definitions("nominal enum 'E' ('red', 'green', 'red');");

        // when
        const diagnostics = await diagnosticsOf('test/literals.dl', text);

        // then
        expect(diagnostics).toEqual(["error: The literal 'red' is defined twice in 'E'."]);
    });

    test('an optional attribute with a default value is a warning', async () => {
        // given
        const text = definitions("type 'A' { 'x' : optional real := 1.0; }");

        // when
        const diagnostics = await diagnosticsOf('test/optional.dl', text);

        // then
        expect(diagnostics).toEqual([
            "warning: The optional attribute 'x' has a default value, which is used when no value is given."
        ]);
    });
});

describe('given instances', () => {
    test('an instance with a value for each attribute that needs one has no error', async () => {
        // given
        const text = definitions("const instance 'Concrete' 'i' := 'Concrete' { 'a' := 2.0; };");

        // when
        const diagnostics = await diagnosticsOf('test/complete.dl', text);

        // then
        expect(diagnostics).toEqual([]);
    });

    test('an instance of an abstract type is an error', async () => {
        // given
        const text = definitions("const instance 'Abstract' 'i' := 'Abstract' { 'a' := 2.0; };");

        // when
        const diagnostics = await diagnosticsOf('test/abstract.dl', text);

        // then
        expect(diagnostics).toEqual(["error: The type 'Abstract' is abstract and has no instances."]);
    });

    test('an instance without a value for an inherited attribute that needs one is an error', async () => {
        // given
        const text = definitions("const instance 'Concrete' 'i' := 'Concrete' { 'c' := 2.0; };");

        // when
        const diagnostics = await diagnosticsOf('test/required.dl', text);

        // then
        expect(diagnostics).toEqual(["error: The attribute 'a' of 'Concrete' needs a value."]);
    });
});

/**
 * @returns An OL module `test` whose problem gives the data, which imports `de.x.types` and `de.x.data`.
 */
function problemWithData(given: string): string {
    return `
        import "definitions" from 'de.x.types';
        import "data" from 'de.x.data';
        module 'test' {
            specify 'Problem' 'p' {
                search for data 'x'
                map with 'Concrete' { 'a' := 1.0; }
                and minimise data 'x'
                given ${given}
            }
        }`;
}

describe('given the data of a problem', () => {
    test('data with a value for each attribute that needs one has no error', async () => {
        // given
        const text = problemWithData("'Concrete' { 'a' := 2.0; }");

        // when
        const diagnostics = await diagnosticsOf('test/given-complete.ol', text);

        // then
        expect(diagnostics).toEqual([]);
    });

    test('data of an abstract type is an error', async () => {
        // given
        const text = problemWithData("'Abstract' { 'a' := 2.0; }");

        // when
        const diagnostics = await diagnosticsOf('test/given-abstract.ol', text);

        // then
        expect(diagnostics).toEqual(["error: The type 'Abstract' is abstract and has no instances."]);
    });

    test('data without a value for an attribute that needs one is an error', async () => {
        // given
        const text = problemWithData("'Concrete' { 'c' := 2.0; }");

        // when
        const diagnostics = await diagnosticsOf('test/given-required.ol', text);

        // then
        expect(diagnostics).toEqual(["error: The attribute 'a' of 'Concrete' needs a value."]);
    });
});

describe('given literals', () => {
    test.each(['2.5k', '2.5 da', '1µ', '1μ', '3 E', '2147483647', '"a\\tb\\"c\\u00e4\\\\"'])(
        'the value %s has no error', async value => {
            // given
            const type = value.startsWith('"') ? 'string' : 'real';
            const text = definitions(`const ${type} 'v' := ${value};`);

            // when
            const diagnostics = await diagnosticsOf('test/valid-value.dl', text);

            // then
            expect(diagnostics).toEqual([]);
        });

    test('a name after a number that is no SI prefix is an error', async () => {
        // given
        const text = definitions("const real 'v' := 2.5 x;");

        // when
        const diagnostics = await diagnosticsOf('test/prefix.dl', text);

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
        const diagnostics = await diagnosticsOf('test/integer.dl', text);

        // then
        expect(diagnostics).toEqual(['error: The integer 2147483648 is too large. The largest integer is 2147483647.']);
    });

    test.each(['\\q', '\\u12', '\\x'])('the escape %s in a string is an error', async escape => {
        // given
        const text = definitions(`const string 'v' := "a${escape} b";`);

        // when
        const diagnostics = await workspace.write({ 'test/escape.dl': text }).validate('test/escape.dl');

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
        const diagnostics = await diagnosticsOf('test/name.dl', text);

        // then
        expect(diagnostics).toEqual([]);
    });
});
