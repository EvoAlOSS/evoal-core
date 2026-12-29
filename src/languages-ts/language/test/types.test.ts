import { URI } from 'langium';
import { beforeAll, describe, expect, test } from 'vitest';

import { JAR_SCHEME, type DefinitionFile } from '../src/definition-source.js';
import { typeOf, type EvoalType } from '../src/types/index.js';
import { CONSTRAINTS, coreDefinitions } from './core-definitions.js';
import { describeEvaluation, evaluate, expressionOf } from './expressions.js';
import { describeDiagnostic, Workspace } from './workspace.js';

/** The imported modules: types with an attribute of each kind, functions and data of each representation. */
const MODULES = {
    'de/x/types.dl': `
        module 'de.x.types' {
            nominal enum 'colour' ('red', 'green');
            ordinal enum 'size' ('small', 'large');
            ordinal enum 'other' ('small', 'large');
            abstract type 'mover' {}
            type 'fast-mover' extends 'mover' {}
            type 'faster-mover' extends 'fast-mover' {}
            type 'slow-mover' extends 'mover' {}
            type 'stopper' {}
            type 'problem' {}
            type 'holder' {
                'i' : optional integer;
                'r' : optional real;
                's' : optional string;
                'b' : optional boolean;
                'l' : optional literal;
                'p' : optional path;
                'x' : optional expression;
                'd' : optional data;
                'm' : optional instance 'mover';
                'c' : optional enum 'colour';
                'ints' : optional array integer;
                'movers' : optional array instance 'mover';
                'grid' : optional array array real;
            }
            const integer 'three' := 3;
            const real 'half' := 0.5;
            const string 'text' := "a";
            const array integer 'sizes' := [1, 2];
            const array string 'names' := ["a"];
            def void 'nothing'();
            const real 'whole' := 1.0;
            def integer 'number'();
            def real 'ratio'();
            def void 'take'(integer 'n', real 'r');
            def void 'one'(integer 'n');
            def void 'use'(data 'd');
            def void 'move'(instance 'mover' 'm');
            def void 'brake'(instance 'stopper' 's');
            def void 'run'(expression 'pipeline');
            def void 'steps'(array literal 'pipelines');
        }`,
    'de/x/data.ddl': `
        import "definitions" from 'de.x.types';
        module 'de.x.data' {
            data:
                real data 'real';
                integer data 'int';
                boolean data 'flag';
                string data 'word';
                data 'colour' of enum 'colour';
                data 'size' of enum 'size';
                data 'structure' of instance 'fast-mover';
        }`,
    'de/x/optimisation.dl': `
        import "definitions" from 'de.evoal.optimisation.core';
        module 'de.x.optimisation' {
            type 'function' extends 'optimisation-function' {}
            type 'measure' extends 'target-distance' {}
        }`,
    'de/evoal/core/base.dl': coreDefinitions('core/de.evoal.core.main', 'de/evoal/core/base.dl'),
    ...CONSTRAINTS,
    'de/evoal/optimisation/core.dl': coreDefinitions('plugins/de.evoal.optimisation.api',
                                                     'de/evoal/optimisation/core.dl')
};

let workspace: Workspace;

beforeAll(() => {
    workspace = new Workspace().write(MODULES);
});

/**
 * @returns The diagnostics of the file, e.g. `error: 'i' expects an integer, but …`.
 */
async function diagnosticsOf(path: string, text: string): Promise<string[]> {
    const diagnostics = await workspace.write({ [path]: text }).validate(path);

    return diagnostics.map(describeDiagnostic);
}

/**
 * @returns The diagnostics of a DL module with the text inside.
 */
function definitionDiagnostics(text: string): Promise<string[]> {
    return diagnosticsOf('test.dl', `import "definitions" from 'de.x.types'; module 'test' { ${text} }`);
}

/**
 * @returns The diagnostics of a generator module whose statements are the text.
 */
function statementDiagnostics(statements: string): Promise<string[]> {
    return diagnosticsOf('test.generator', `
        import "definitions" from 'de.x.types';
        import "data" from 'de.x.data';
        module 'test' {
            pipeline 'p' []
            begin
                ${statements}
            end
        }`);
}

/**
 * @returns The diagnostics of the value of an attribute in the component of a step, which can use data.
 */
function attributeDiagnostics(attribute: string, value: string): Promise<string[]> {
    return diagnosticsOf('test.generator', `
        import "definitions" from 'de.x.types';
        import "data" from 'de.x.data';
        module 'test' {
            pipeline 'p' [ step { component 'holder' { '${attribute}' := ${value}; } } ]
            begin
            end
        }`);
}

/**
 * @returns The type for a test, e.g. `int / int` for a division of integers, `array int` or `enum colour`.
 */
function describeType(type: EvoalType): string {
    switch(type.kind) {
        case 'array': return `array ${describeType(type.elements)}`;
        case 'enum':
        case 'instance': return `${type.kind} ${type.definition.name}`;
        case 'real': return type.isIntDivision ? 'int / int' : 'real';
        default: return type.kind;
    }
}

describe('given expressions', () => {
    test.each([
        ['1', 'int'],
        ['3000m', 'int'],
        ['2.5m', 'real'],
        ['5G', 'real'],
        ['1.0', 'real'],
        ['"a"', 'string'],
        ['true', 'boolean'],
        ['[1, 2]', 'array int'],
        ['[1, 2.0]', 'array real'],
        ['["a", "b"]', 'array string'],
        ['["a", 1]', 'array unknown'],
        ["['colour.red', 'colour.green']", 'array enum colour'],
        ["['size.small', 'other.small']", 'array unknown'],
        ['[]', 'array unknown'],
        ["'colour.red'", 'enum colour'],
        ["'three'", 'int'],
        ["'T' { 'a' := 1; }", 'instance T'],
        ["'f'()", 'int'],
        ['path "a"', 'path'],
        ["'missing'", 'unknown'],
        ['1 + 2', 'int'],
        ['1 + 2.0', 'real'],
        ['1 - 2', 'int'],
        ['2 * 3', 'int'],
        ['2 ^ 3', 'int'],
        ['2 ^ 0.5', 'real'],
        ['-1', 'int'],
        ['-1.0', 'real'],
        ['7 % 2', 'int'],
        ['7.5 % 2', 'int'],
        ['1 / 2', 'int / int'],
        ["'three' / 2 * 4", 'int / int'],
        ['5 / 2 + 5 / 2', 'int / int'],
        ['-(1 / 2)', 'int / int'],
        ['1.0 / 2', 'real'],
        ['1 / 2 + 1.0', 'real'],
        ['"a" + 1', 'string'],
        ['1 + 2 + "a"', 'string'],
        ["1 + 'missing'", 'unknown'],
        ['true + 1', 'unknown'],
        ['1 < 2', 'boolean'],
        ['true AND false', 'boolean'],
        ['true OR 1', 'unknown'],
        ["true XOR 'missing'", 'boolean'],
        ['!true', 'boolean'],
        ['!1', 'unknown'],
        ["'colour.red' = 'colour.green'", 'boolean'],
        ["'colour.red' < 'colour.green'", 'unknown'],
        ["'size.small' < 'size.large'", 'boolean'],
        ["'size.small' = 'other.small'", 'unknown'],
        ['1 < 2 < 3', 'unknown']
    ])('%s has the type %s', async (text, expected) => {
        // given
        const expression = await expressionOf(text);

        // when
        const type = typeOf(expression);

        // then
        expect(describeType(type)).toBe(expected);
    });
});

describe('given values of attributes', () => {
    test.each([
        ['i', '1'],
        ['i', '2.0'],
        ['i', '10 / 2'],
        ['i', '1 / 2 * 4'],
        ['i', "'three'"],
        ['i', "'missing'"],
        ['i', '7.5 % 2'],
        ['r', '1'],
        ['r', '1 / 2'],
        ['r', "'three' * 'half'"],
        ['s', '"a" + 1'],
        ['s', '1 + "a"'],
        ['b', "data 'real' < 1.0 AND !data 'flag'"],
        ['b', "data 'size' >= 'size.small'"],
        ['b', "data 'colour' = 'colour.red' OR 'colour.red' != data 'colour'"],
        ['l', '1'],
        ['l', '"a"'],
        ['l', 'true'],
        ['l', "'colour.red'"],
        ['p', 'path "a"'],
        ['x', "data 'real' + 1.0"],
        ['x', "'nothing'()"],
        ['x', "'mover'"],
        ['d', "data 'real'"],
        ['d', "instance 'structure'"],
        ['m', "'fast-mover' {}"],
        ['c', "'colour.red'"],
        ['ints', '[1, 2.0]'],
        ['ints', '[]'],
        ['ints', "'sizes'"],
        ['movers', "['fast-mover' {}]"],
        ['grid', '[[1, 2.0], []]']
    ])("'%s' accepts %s", async (attribute, value) => {
        // when
        const diagnostics = await attributeDiagnostics(attribute, value);

        // then
        expect(diagnostics.filter(diagnostic => !diagnostic.includes('Could not resolve'))).toEqual([]);
    });

    test.each([
        ['i', '2.5', 'an integer, but the value is 2.5'],
        ['i', '5G', 'an integer, but the value is 5.0E9, which is beyond the range of an integer'],
        ['i', '1.0 / 4', 'an integer, but the value is 0.25'],
        ['i', '2 ^ -1', 'an integer, but the value is 0.5'],
        ['i', '1 / 0', 'an integer, but the value is Infinity'],
        ['i', "'half'", 'an integer, but the value is 0.5'],
        ['i', '"a"', 'an integer, but the value is the string "a"'],
        ['i', "data 'int'", "an integer, but the value is the data 'int'"],
        ['i', 'path "a"', 'an integer, but the value is a path'],
        ['r', '"a"', 'a real, but the value is the string "a"'],
        ['r', "'text'", 'a real, but the value is a string'],
        ['r', 'true', 'a real, but the value is a boolean'],
        ['r', "'nothing'()", "a real, but the value is the result of 'nothing', which returns nothing"],
        ['s', '1', 'a string, but the value is a number'],
        ['s', "'colour.red'", "a string, but the value is a literal of the enum 'colour'"],
        ['b', '1', 'a boolean, but the value is a number'],
        ['l', "'fast-mover' {}", "a literal, but the value is an instance of 'fast-mover'"],
        ['l', '[1]', 'a literal, but the value is an array'],
        ['p', '"a"', 'a path, but the value is the string "a"'],
        ['d', '1', 'data, but the value is a number'],
        ['ints', '1', 'an array, but the value is a number'],
        ['ints', "'names'", 'an array, but each element is a string'],
        // the messages of Java's AttributeTypeValidator
        ['m', "'stopper' {}", "an instance of 'mover', but 'stopper' is not a subtype of it"],
        ['movers', "['fast-mover' {}, 'stopper' {}]", "an instance of 'mover', but 'stopper' is not a subtype of it"],
        ['m', '"a"', 'an instance of \'mover\', but the value is the string "a"'],
        ['m', '1', "an instance of 'mover', but the value is a number"],
        ['m', 'true', "an instance of 'mover', but the value is a boolean"],
        ['m', '[]', "an instance of 'mover', but the value is an array"],
        ['c', "'size.small'", "a literal of the enum 'colour', but 'small' is a literal of 'size'"],
        ['c', "'stopper' {}", "a literal of the enum 'colour', but the value is an instance of 'stopper'"],
        ['c', '"red"', 'a literal of the enum \'colour\', but the value is the string "red"'],
        ['c', '1', "a literal of the enum 'colour', but the value is a number"],
        ['c', 'true', "a literal of the enum 'colour', but the value is a boolean"],
        ['c', '[]', "a literal of the enum 'colour', but the value is an array"]
    ])("'%s' rejects %s", async (attribute, value, message) => {
        // when
        const diagnostics = await attributeDiagnostics(attribute, value);

        // then
        expect(diagnostics).toEqual([`error: '${attribute}' expects ${message}.`]);
    });

    test('each wrong element of an array is an error, the array is none', async () => {
        // when
        const diagnostics = await attributeDiagnostics('grid', '[[1, "a"], 2, [true]]');

        // then
        expect(diagnostics).toEqual([
            'error: \'grid\' expects a real, but the value is the string "a".',
            "error: 'grid' expects an array, but the value is a number.",
            "error: 'grid' expects a real, but the value is a boolean."
        ]);
    });

    test('an instance of another type in an array of instances is an error at the element', async () => {
        // given
        const text = `
            import "definitions" from 'de.x.types';
            module 'test' {
                const instance 'holder' 'h' := 'holder' { 'movers' := ['fast-mover' {}, 'stopper' {}]; };
            }`;
        const path = 'array-element/test.dl';

        // when
        const diagnostics = await workspace.write({ [path]: text }).validate(path);

        // then
        const line = text.split('\n')[3];
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0].range.start).toEqual({ line: 3, character: line.indexOf("'stopper'") });
    });

    test('a type whose module is loaded from a folder and from a jar counts as the same type', async () => {
        // given
        const base = "module 'de.x.base' { abstract type 'mover' {} type 'holder' { 'm' : instance 'mover'; } }";
        const fast = "import \"definitions\" from 'de.x.base';"
                     + " module 'de.x.fast' { type 'fast-mover' extends 'mover' {} }";
        const inFolders = new Workspace().write({
            'de/x/base.dl': base,
            'use.dl': `
                import "definitions" from 'de.x.base';
                import "definitions" from 'de.x.fast';
                module 'use' { const instance 'holder' 'h' := 'holder' { 'm' := 'fast-mover' {}; }; }`
        });
        const folderSource = inFolders.sourceIn('');
        const jarFiles = new Map([['de/x/base.dl', base], ['de/x/fast.dl', fast]]);
        const jarUriOf = (path: string) => URI.from({ scheme: JAR_SCHEME, path: `/core.jar!${path}` });
        const { DocumentBuilder, LangiumDocumentFactory, LangiumDocuments } = inFolders.services.shared.workspace;
        // the jar has both modules: its files find their imports in it, every other file finds 'de.x.base' in the
        // folder
        await DocumentBuilder.replaceDefinitionSource({
            async find(path: string, importer: URI): Promise<DefinitionFile | undefined> {
                const text = jarFiles.get(path);
                const isInJar = text !== undefined && (path === 'de/x/fast.dl' || importer.scheme === JAR_SCHEME);

                return isInJar ? { uri: jarUriOf(path), text: async () => text } : folderSource.find(path, importer);
            }
        });
        const fastInJar = LangiumDocumentFactory.fromString(fast, jarUriOf('de/x/fast.dl'));
        LangiumDocuments.addDocument(fastInJar);
        await DocumentBuilder.build([fastInJar]);

        // when
        const diagnostics = await inFolders.validate('use.dl');

        // then
        const bases = LangiumDocuments.all
                                      .filter(document => document.uri.path.endsWith('de/x/base.dl'))
                                      .map(document => document.uri.scheme)
                                      .toArray();
        expect(bases.toSorted()).toEqual([JAR_SCHEME, 'file']);
        expect(diagnostics.map(describeDiagnostic)).toEqual([]);
    });
});

describe('given a division where an integer is expected', () => {
    test.each([
        ['5 / 2'],
        ['-5 / 2'],
        ["'three' / 2"],
        ['1 / 2 + 1']
    ])('the fraction of %s is cut, as in a run, without a message', async value => {
        // when
        const diagnostics = await attributeDiagnostics('i', value);

        // then
        expect(diagnostics).toEqual([]);
    });

    test('a fraction that is only known during the run is cut without a message', async () => {
        // when
        const diagnostics = await statementDiagnostics(
            "for 'n' in [1 to 8 increment by 1] begin write \"a.csv\" with 'n' / 4 samples from executing ['p']; end");

        // then
        expect(diagnostics).toEqual([]);
    });

    test.each([
        ["const integer 'c' := 5 / 2;"],
        ["const array integer 'c' := [4 / 2, 3 / 2];"]
    ])('the constant of %s is cut without a message', async text => {
        // when
        const diagnostics = await definitionDiagnostics(text);

        // then
        expect(diagnostics).toEqual([]);
    });

    test('a division of a name that links to nothing is no information', async () => {
        // when
        const diagnostics = await attributeDiagnostics('i', "'three' / 'missing'");

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toContain('Could not resolve');
    });

    test.each([
        ["'cut'", 'int 2'],
        ["'cut' * 2", 'int 4'],
        ["'whole'", 'real 5.0'],
        ["'real'", 'real 2.5'],
        ["'cuts'", '[2, 1]']
    ])('the constant %s has the value %s', async (text, expected) => {
        // given
        const constants = "const integer 'cut' := 5 / 2; const integer 'whole' := 10 / 2; const real 'real' := 5 / 2; "
                          + "const array integer 'cuts' := [5 / 2, 1];";

        // when
        const evaluation = await evaluate(text, constants);

        // then
        expect(describeEvaluation(evaluation)).toBe(expected);
    });
});

describe('given a real where an integer is expected', () => {
    const open = 'expects an integer, but the value is a real that is only known during the run.';
    const runStops = 'A run stops at a fraction.';

    test.each([
        ["for 'r' in [0.5, 2.0] begin write \"a.csv\" with 'r' samples from executing ['p']; end",
         `The number of samples ${open} ${runStops}`],
        ["for 'r' in [1.0] begin for 'n' in [1 to 2 * 'r' increment by 1] begin end end",
         `The end of a loop ${open} ${runStops}`],
        ["'one'('ratio'());", `The parameter 'n' of 'one' ${open} ${runStops}`]
    ])('%s is an information, since it can be whole', async (statements, message) => {
        // when
        const diagnostics = await statementDiagnostics(statements);

        // then
        expect(diagnostics).toEqual([`information: ${message}`]);
    });

    test('a run does not stop at a constant with a fraction', async () => {
        // when
        const diagnostics = await definitionDiagnostics("const integer 'c' := 'ratio'();");

        // then
        expect(diagnostics).toEqual([`information: 'c' ${open} A run uses the constant with its fraction.`]);
    });

    test.each([
        "'one'(2.0);",
        "'one'('whole' * 2.0);",
        "for 'n' in [1 to 2 increment by 1] begin 'one'('n'); end"
    ])('%s has no information', async statements => {
        // when
        const diagnostics = await statementDiagnostics(statements);

        // then
        expect(diagnostics).toEqual([]);
    });

    test('a real with a name that links to nothing is no information', async () => {
        // when
        const diagnostics = await statementDiagnostics("'one'(1.5 * 'missing');");

        // then
        expect(diagnostics).toHaveLength(1);
        expect(diagnostics[0]).toContain('Could not resolve');
    });
});

describe('given operators', () => {
    test.each([
        ['true + 1', "The operator '+' expects a number, but the value is a boolean"],
        ['1 - "a"', 'The operator \'-\' expects a number, but the value is the string "a"'],
        ['"a" + 1 - 2', "The operator '-' expects a number, but the value on its left is a string"],
        ['2 * true', "The operator '*' expects a number, but the value is a boolean"],
        ["data 'word' / 2", "The operator '/' expects a number, but the value is a string"],
        ["data 'structure' % 2", "The operator '%' expects a number, but the value is an instance of 'fast-mover'"],
        ['"a" ^ 2', 'The operator \'^\' expects a number, but the value is the string "a"'],
        ['-"a"', 'The operator \'-\' expects a number, but the value is the string "a"'],
        ['true AND 1', "The operator 'AND' expects a boolean, but the value is a number"],
        ["data 'real' OR true", "The operator 'OR' expects a boolean, but the value is a number"],
        ['1 XOR true', "The operator 'XOR' expects a boolean, but the value is a number"],
        ['!"a"', 'The operator \'!\' expects a boolean, but the value is the string "a"'],
        ['"a" < 1',
         'The operator \'<\' expects a number or a literal of an ordinal enum, but the value is the string "a"'],
        ['1 < "a"', 'The operator \'<\' expects a number, but the value is the string "a"'],
        ["data 'colour' < 'colour.red'",
         "The operator '<' expects a number or a literal of an ordinal enum, but the value is a literal of the enum "
         + "'colour'"],
        ["'size.small' < 1",
         "The operator '<' expects a literal of the enum 'size', but the value is a number"],
        ["'size.small' < 'other.small'",
         "The operator '<' expects a literal of the enum 'size', but 'small' is a literal of 'other'"],
        ["data 'colour' = \"red\"",
         'The operator \'=\' expects a literal of the enum \'colour\', but the value is the string "red"'],
        ["1 != 'colour.red'",
         "The operator '!=' expects a literal of the enum 'colour', but the value is a number"],
        ['1 < 2 < 3',
         "The operator '<' expects a number, but the value on its left is the boolean of the comparison before it"]
    ])('%s is one error', async (value, message) => {
        // given
        const attribute = 'x';

        // when
        const diagnostics = await attributeDiagnostics(attribute, value);

        // then
        expect(diagnostics).toEqual([`error: ${message}.`]);
    });

    test('a mistake inside an expression is reported there, not at the attribute', async () => {
        // when
        const diagnostics = await attributeDiagnostics('s', '(1 + true) * 2');

        // then
        expect(diagnostics).toEqual(["error: The operator '+' expects a number, but the value is a boolean."]);
    });

    test.each([
        ['1 = "a"', 'false: a number is never equal to a string'],
        ['true != 1', 'true: a boolean is never equal to a number'],
        ["data 'word' = data 'real'", 'false: a string is never equal to a number']
    ])('%s is a warning', async (value, message) => {
        // when
        const diagnostics = await attributeDiagnostics('b', value);

        // then
        expect(diagnostics).toEqual([`warning: The comparison is always ${message}.`]);
    });

    test.each(['1 = 1.0', 'true = (1 < 2)', '"a" = "b"', "data 'real' = data 'int'", "1 = 'missing'"])(
        '%s has no warning', async value => {
            // when
            const diagnostics = await attributeDiagnostics('b', value);

            // then
            expect(diagnostics.filter(diagnostic => diagnostic.startsWith('warning'))).toEqual([]);
        });
});

describe('given other contexts with a type', () => {
    test.each([
        ["const integer 'c' := \"a\";", 'error: \'c\' expects an integer, but the value is the string "a".'],
        ["const integer 'c' := 2.5;", "error: 'c' expects an integer, but the value is 2.5."],
        ["type 'T' { 'a' : real := true; }", "error: 'a' expects a real, but the value is a boolean."],
        ["type 'T' { 'm' : instance 'mover' := 'stopper' {}; }",
         "error: 'm' expects an instance of 'mover', but 'stopper' is not a subtype of it."]
    ])('%s is an error', async (text, message) => {
        // when
        const diagnostics = await definitionDiagnostics(text);

        // then
        expect(diagnostics).toEqual([message]);
    });

    test.each([
        ["'take'(1, \"a\");",
         'error: The parameter \'r\' of \'take\' expects a real, but the value is the string "a".'],
        ["'take'();", "error: 'take' expects 2 arguments, but gets 0. Missing: 'n' (an integer), 'r' (a real)."],
        ["'take'(1);", "error: 'take' expects 2 arguments, but gets 1. Missing: 'r' (a real)."],
        ["'one'(1, true);", "error: 'one' expects 1 argument, but gets 2."],
        ["'nothing'(1);", "error: 'nothing' expects 0 arguments, but gets 1."],
        ["for 'n' in [\"a\" to 2 increment by 1] begin end",
         'error: The start of a loop expects an integer, but the value is the string "a".'],
        ["for 'n' in [1 to 2.5 increment by 1] begin end",
         'error: The end of a loop expects an integer, but the value is 2.5.'],
        ["for 'n' in [1 to 2 increment by true] begin end",
         'error: The increment of a loop expects an integer, but the value is a boolean.'],
        ["write \"a.csv\" with \"a\" samples from executing ['p'];",
         'error: The number of samples expects an integer, but the value is the string "a".'],
        ["for 's' in [\"a\", \"b\"] begin 'one'('s'); end",
         "error: The parameter 'n' of 'one' expects an integer, but the value is a string."],
        ["for 'f' in [data 'real', data 'int'] begin 'one'('f'); end",
         "error: The parameter 'n' of 'one' expects an integer, but the value is data."],
        ["for 'f' in [data 'real', data 'real'] begin 'one'('f'); end",
         "error: The parameter 'n' of 'one' expects an integer, but the value is the data 'real'."],
        ["for 'm' in ['fast-mover' {}, 'slow-mover' {}] begin 'brake'('m'); end",
         "error: The parameter 's' of 'brake' expects an instance of 'stopper', but 'mover' is not a subtype of it."],
        ["for 'm' in ['fast-mover' {}, 'faster-mover' {}] begin 'brake'('m'); end",
         "error: The parameter 's' of 'brake' expects an instance of 'stopper', but 'fast-mover' is not a subtype of "
         + 'it.'],
        ["for 'n' in [1 to 2 increment by 1] begin 'one'('n' AND true); end",
         "error: The operator 'AND' expects a boolean, but the value is a number."]
    ])('%s is an error', async (statements, message) => {
        // when
        const diagnostics = await statementDiagnostics(statements);

        // then
        expect(diagnostics).toEqual([message]);
    });

    test.each([
        "'take'(1, 'half');",
        "for 'n' in [1 to 'three' increment by 1] begin 'take'('n', 'n'); end",
        "for 'r' in [1, 0.5] begin 'take'(1, 'r'); end",
        "for 'f' in [data 'real'] begin 'run'('f' + 1.0); end",
        "for 'f' in [data 'real', data 'int'] begin 'run'('f' + 1.0); 'use'('f'); end",
        "for 'm' in ['fast-mover' {}, 'slow-mover' {}] begin 'move'('m'); end",
        "for 'm' in ['faster-mover' {}, 'fast-mover' {}] begin 'move'('m'); end",
        "for 'm' in ['fast-mover' {}, 'stopper' {}] begin 'brake'('m'); end",
        "'run'('nothing'());",
        "'run'('p');",
        "'steps'([step { component 'stopper' {} }, pipeline 'p']);",
        "write \"a.csv\" with all samples from executing ['p'];"
    ])('%s has no error', async statements => {
        // when
        const diagnostics = await statementDiagnostics(statements);

        // then
        expect(diagnostics).toEqual([]);
    });

    test('the target of a goal is a number', async () => {
        // when
        const diagnostics = await diagnosticsOf('test.ol', `
            import "definitions" from 'de.x.types';
            import "definitions" from 'de.x.optimisation';
            import "data" from 'de.x.data';
            module 'test' {
                specify 'problem' 'p' {
                    search for data 'int'
                    map with 'function' {}
                    and optimise data 'real' towards "a" with 'measure' {}
                }
            }`);

        // then
        expect(diagnostics).toEqual([
            'error: The target of \'real\' expects a number, but the value is the string "a".'
        ]);
    });

    test('an attribute after self has its declared type', async () => {
        // when
        const diagnostics = await definitionDiagnostics(`
            type 'range' { 'lower' : real; 'name' : string; }
            type 'annotation' { 'condition' : expression; }
            @'annotation' { 'condition' := self.'range'.'name' - self.'n' > 1; }
            type 'T' { 'range' : instance 'range'; 'n' : integer; }`);

        // then
        expect(diagnostics).toContain("error: The operator '-' expects a number, but the value is a string.");
        expect(diagnostics.filter(diagnostic => diagnostic.startsWith('error'))).toHaveLength(1);
    });
});

describe('given the declarations of the constraints section of a DDL module', () => {
    /** The constraint section functions of EvoAl, not copies of them. */
    const DECLARATIONS = {
        ...CONSTRAINTS,
        'de/evoal/optimisation/constraint.dl': coreDefinitions('plugins/de.evoal.optimisation.api',
                                                               'de/evoal/optimisation/constraint.dl')
    };

    /**
     * @returns The errors of a DDL module whose constraints section has the declaration.
     */
    async function declarationErrors(declaration: string): Promise<string[]> {
        const path = 'test.ddl';
        const text = `
            import "definitions" from 'de.evoal.optimisation.constraint';
            module test {
                types:
                    ordinal enum 'size' ( small, large );
                data:
                    quotient real data 'x0';
                    quotient real data 'x1';
                    data 's' of enum 'size';
                constraints:
                    ${declaration};
            }`;
        const diagnostics = await new Workspace().write(DECLARATIONS).write({ [path]: text }).validate(path);

        return diagnostics.map(describeDiagnostic)
                          .filter(diagnostic => diagnostic.startsWith('error'));
    }

    test.each([
        "constraint(data 'x0' < data 'x1', \"a\" + \"b\")",
        "constraint(-data 'x0' * 2 ^ data 'x1' >= (1 / 2) % 3, \"a\")",
        "correlation(data 'x0', data 'x1', -(1 / 2))",
        "correlation(data 's', data 'x1', 0.5)",
        "'ranged-correlation'(data 'x0', range(1 / 2, 2), data 'x1', range(-1 - 1, 2 * 3), 0.9)",
        "'standard-deviation'(data 'x0', 1 / 4)",
        "'building-block'([data 'x0', data 'x1'])"
    ])('%s has no error', async declaration => {
        // when
        const errors = await declarationErrors(declaration);

        // then
        expect(errors).toEqual([]);
    });

    test.each([
        ...['1', "data 'x0'", 'range(1, 2)', 'path "a"'].map(group => [
            `constraint(data 'x0' < data 'x1', ${group})`, "The parameter 'category' of 'constraint' expects a string"
        ]),
        ...['"a"', "data 'x0'", 'range(1, 2)', 'path "a"'].map(deviation => [
            `'standard-deviation'(data 'x0', ${deviation})`,
            "The parameter 'deviation' of 'standard-deviation' expects a real"
        ]),
        ...['1', "data 'x1' + 1", 'range(1, 2)', 'path "a"'].flatMap(feature => [
            [`correlation(data 'x0', ${feature}, 0.5)`, "The parameter 'feature2' of 'correlation' expects data"],
            [`'standard-deviation'(${feature}, 0.5)`,
             "The parameter 'reference' of 'standard-deviation' expects data"]
        ]),
        ...['"a"', "data 'x0'", 'range(1, 2)', 'path "a"'].map(coefficient => [
            `correlation(data 'x0', data 'x1', ${coefficient})`,
            "The parameter 'coefficient' of 'correlation' expects a real"
        ]),
        ...['1', "data 'x0'", '[1, 2]', 'range(1, 2)', 'path "a"'].map(features => [
            `'building-block'(${features})`, "The parameter 'features' of 'building-block' expects"
        ])
    ])('%s is an error of the type of its parameter', async (declaration, message) => {
        // when
        const errors = await declarationErrors(declaration);

        // then
        expect(errors.length).toBeGreaterThan(0);
        expect(errors.every(error => error.startsWith(`error: ${message}`)), errors.join('\n')).toBe(true);
    });

    test.each([
        "data 's' < 'size.large'",
        "data 's' = 'size.small'",
        "'size.large' > data 's'"
    ])('a constraint with the data of an enum is an error: %s', async comparison => {
        // when
        const errors = await declarationErrors(`constraint(${comparison}, "strict")`);

        // then
        expect(errors.filter(error => error.includes("the data 's'"))).toEqual([
            `error: The constraint '${comparison}' cannot be used: the data 's' is of the enum 'size', and a `
            + 'constraint compares only numbers.'
        ]);
    });

    test('a constraint has an error for each use of the data of an enum', async () => {
        // when
        const errors = await declarationErrors("constraint(data 's' >= data 's', \"strict\")");

        // then
        expect(errors).toHaveLength(2);
    });

    test.each([
        "correlation(data 's', data 'x1', 0.5)",
        "'standard-deviation'(data 's', 0.5)"
    ])('another declaration with the data of an enum has no error of a constraint: %s', async declaration => {
        // when
        const errors = await declarationErrors(declaration);

        // then
        expect(errors.filter(error => error.includes('a constraint compares only numbers'))).toEqual([]);
    });
});
