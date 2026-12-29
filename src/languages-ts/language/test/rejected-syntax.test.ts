import { describe, expect, test } from 'vitest';

import { syntaxErrorsOf } from './syntax-errors.js';
import { Workspace } from './workspace.js';

/**
 * Texts that the languages reject. Each case puts its texts into a module at the place of `%s`. The
 *   accepted texts show that the module around them is valid, so that only the rejected texts fail.
 */
interface SyntaxCase {
    situation: string;
    fileName: string;
    module: string;
    accepted: string[];
    rejected: string[];
    /** Numbers with a name that is no SI prefix: the grammar accepts them, and a check rejects them. */
    unknownPrefixes?: string[];
}

const PROBLEM = 'specify problem p { search for data x map with f {} and minimise data y ';
const ALGORITHM = 'configure a for p { ';
const LEARNING_TASK = 'specify learning-task { input features x output features y '
                      + 'learning from ["d"] serialise to "m" }';
const DEFINITIONS_IMPORT = "import \"definitions\" from 'a.b.c';";
const UNQUOTED_IMPORT = 'import "definitions" from a.b.c;';

/** The keywords that a constant brings into every language: 'const' and the names of the types. */
const KEYWORDS_OF_CONSTANTS = [
    'const', 'integer', 'real', 'string', 'boolean', 'void', 'array', 'enum', 'literal', 'expression', 'data', 'path',
    'instance'
];

/** A constant of each type, the value of an instance and constants that use others. */
const CONSTANTS = [
    'const integer c := 1;',
    'const real c := 2 * other;',
    'const string c := "a";',
    'const boolean c := true;',
    'const array real c := [1.0];',
    'const array array integer c := [[1]];',
    'const data c := data x;',
    "const path c := path \"a\";",
    'const literal c := 1;',
    'const expression c := data x + 1;',
    'const enum e c := e.a;',
    'const instance t c := t { a := 1; };',
    'const real c := 1.0; const real d := c;'
];

/** 'int' names no type, and the name of a type has no quotes. */
const INT_CONSTANTS = ['const int c := 1;', 'const array int c := [1];', "const 'integer' c := 1;"];

/**
 * @returns A definition of the DL for each place of a type, which uses the type.
 */
function definitionsOfWholeNumbers(type: string): string[] {
    return [
        `type t { a : ${type}; }`,
        `type t { a : optional ${type}; }`,
        `type t { a : ${type} := 1; }`,
        `type t { a : array ${type}; }`,
        `type t { a : array array ${type}; }`,
        `const ${type} c := 1;`,
        `const array ${type} c := [1];`,
        `def ${type} f();`,
        `def array ${type} f();`,
        `def real f(real x, ${type} n);`,
        `def real f(array ${type} n);`
    ];
}

/** The modules of the languages whose constants stand at the start of the module, with their other contents. */
const MODULES_WITH_CONSTANTS = [
    ['the DDL', 'test.ddl', "types: quotient type 't'; data: quotient real data 'x'; constraints: c(1);"],
    ['the OL', 'test.ol', `${PROBLEM}} ${ALGORITHM}}`],
    ['the generator language', 'test.generator', 'pipeline p [ ] begin end'],
    ['the MLL', 'test.mll', `${LEARNING_TASK} specify validation steps [] specify model m {}`]
];

/** #409: the constants of these languages stand before everything else. */
const CASES_OF_CONSTANTS = MODULES_WITH_CONSTANTS.flatMap(([language, fileName, contents]): SyntaxCase[] => [
    {
        situation: `constants at the start of a module of ${language}`,
        fileName,
        module: `module test { %s ${contents} }`,
        accepted: ['', ...CONSTANTS],
        rejected: [...INT_CONSTANTS, 'const real c;', 'const c := 1.0;', '@A {} const real c := 1.0;', 'constants:']
    },
    {
        situation: `constants after the other contents of a module of ${language}`,
        fileName,
        module: `module test { ${contents} %s }`,
        accepted: [''],
        rejected: ['const real c := 1.0;']
    },
    {
        situation: `the keywords of constants as names in ${language}`,
        fileName,
        module: `module test { const real %s := 1.0; ${contents} }`,
        accepted: [...KEYWORDS_OF_CONSTANTS.map(keyword => `'${keyword}'`), 'int', 'def', 'extends', 'optional'],
        rejected: KEYWORDS_OF_CONSTANTS
    }
]);

const CASES: SyntaxCase[] = [
    ...CASES_OF_CONSTANTS,
    {
        // #409: the DL has no order of its definitions
        situation: 'constants between the definitions of the DL',
        fileName: 'test.dl',
        module: 'module test { type t { a : real; } %s type u { a : real; } }',
        accepted: ['', ...CONSTANTS],
        rejected: ['const real c;', 'const c := 1.0;', 'const int c := 1;', 'const array int c := [1];']
    },
    {
        // #395: the lexer commits to an exponent on 'E', so exa needs a space
        situation: 'a number',
        fileName: 'test.ddl',
        module: "module test { data: @A { 'a' := %s; } quotient real data 'x'; }",
        accepted: ['2 E', '1E-7', '1E+7', '1.5e3', '2.', '2.5k', '100µ', '100μ', '2Q', '-4'],
        rejected: ['2E', '1.5E', '2E+', '1.5Em'],
        unknownPrefixes: ['100 kg', '2 None', '2 NONE', '2 Kilo', '2 K']
    },
    {
        // #395: the SI symbols are no keywords
        situation: 'a single letter as a name in an expression',
        fileName: 'test.ddl',
        module: "module test { data: @A { 'a' := %s; } quotient real data 'x'; }",
        accepted: ['2 * k', 'k * 2', 'E + 1', 'c', '1k * k'],
        rejected: ['k k']
    },
    {
        // whitespace is a space, a tab or a line break
        situation: 'the space between two words',
        fileName: 'test.ddl',
        module: 'module%stest { }',
        accepted: [' ', '\t', '\r\n'],
        rejected: ['\u00a0']
    },
    {
        // whitespace is a space, a tab or a line break
        situation: 'the start of a file',
        fileName: 'test.ddl',
        module: '%smodule test { }',
        accepted: ['', ' '],
        rejected: ['\ufeff']
    },
    {
        // #397 and #399: keywords are names only in quotes, there is no escape '^'
        situation: 'a name in the DDL',
        fileName: 'test.ddl',
        module: 'module test { data: quotient real data %s; }',
        accepted: ['x', "'data'", "'cardinal'", 'value', 'tree', 'with', 'k', 'c', 'final'],
        rejected: ['data', '^data', '^x', 'cardinal']
    },
    {
        // #397: the keywords of one language are names in the others
        situation: 'a name in the OL',
        fileName: 'test.ol',
        module: "module test { configure 'a' for 'p' { %s := %s; } }",
        accepted: ['ordinal', 'nominal', 'type', 'abstract', 'final', 'def', 'int'],
        rejected: ['specify']
    },
    {
        // #397: the keywords of one language are names in the others
        situation: 'a name in the generator language',
        fileName: 'test.generator',
        module: 'module test { pipeline %s [ ] begin end }',
        accepted: ['ordinal', 'nominal', 'type', 'abstract', 'final', 'def', 'int'],
        rejected: ['pipeline']
    },
    {
        // #398 and #399: former keywords and the scales of the DDL are names
        situation: 'a name in the DL',
        fileName: 'test.dl',
        module: 'module test { type %s { %s : real; } }',
        accepted: ['value', 'tree', 'with', 'constraints', 'cardinal', 'quotient', "'final'"],
        rejected: ['type', 'final']
    },
    {
        // #404: 'abstract' and 'final' stand before 'type' in this order
        situation: 'the modifiers of a type of the DL',
        fileName: 'test.dl',
        module: 'module test { %s type t {} }',
        accepted: ['', 'abstract', 'final', 'abstract final'],
        rejected: ['final abstract', 'final final', 'sealed']
    },
    {
        // #409: 'integer' is a keyword, #430: 'int' is a name
        situation: 'the name of a type of the DL as a name',
        fileName: 'test.dl',
        module: 'module test { type %s { %s : real; } const real %s := 1.0; }',
        accepted: ["'integer'", "'int'", 'int'],
        rejected: ['integer']
    },
    {
        // #409: 'integer' is a keyword, #430: 'int' is a name
        situation: 'the name of a type of the DL as a literal of an enum',
        fileName: 'test.dl',
        module: 'module test { nominal enum kind (%s, other); }',
        accepted: ["'integer'", "'int'", 'int'],
        rejected: ['integer']
    },
    {
        // #430: 'integer' is the only name of the type
        situation: 'the type of whole numbers in the DL',
        fileName: 'test.dl',
        module: "module test { type t { a : %s; b : array %s; } const %s 'c' := 1; def %s f(%s p); }",
        accepted: ['integer'],
        rejected: ['int', 'Integer', "'integer'", 'ints']
    },
    {
        // #430: 'int' is no type in any place of a DL file
        situation: 'the type of whole numbers in each place of the DL',
        fileName: 'test.dl',
        module: 'module test { %s }',
        accepted: definitionsOfWholeNumbers('integer'),
        rejected: definitionsOfWholeNumbers('int')
    },
    {
        // #398: former keywords are names
        situation: 'the name of a generator module and its pipeline',
        fileName: 'test.generator',
        module: 'module %s { pipeline %s [ ] begin end }',
        accepted: ['value', 'tree'],
        rejected: ['pipeline']
    },
    {
        // #398: former keywords are names
        situation: 'the names of a problem',
        fileName: 'test.ol',
        module: 'module %s { specify problem %s { search for data %s map with %s { %s := 1.0; } '
                + 'and minimise data %s } }',
        accepted: ['value', 'tree'],
        rejected: ['specify']
    },
    {
        // #398: former keywords are names
        situation: 'the names of an MLL module',
        fileName: 'test.mll',
        module: 'module %s { specify learning-task { input features %s output features %s '
                + 'learning from ["a"] serialise to "b" } specify model %s { %s := 1.0; } }',
        accepted: ['value', 'tree'],
        rejected: ['model']
    },
    {
        // #395: the SI symbols are no keywords
        situation: 'single letters as the names of a type, an enum and their parts',
        fileName: 'test.dl',
        module: 'module test { %s }',
        accepted: ['nominal enum c ( a, c, E ); type k { y : real := 1E-7; p : enum c := c.a; }'],
        rejected: ['nominal enum c ( ^a );']
    },
    {
        // #399: an enum is nominal or ordinal
        situation: 'the scale of an enum in the DL',
        fileName: 'test.dl',
        module: "module test { %s enum 'e' ('a'); }",
        accepted: ['nominal', 'ordinal'],
        rejected: ['cardinal', 'quotient']
    },
    {
        // #399: an enum is nominal or ordinal
        situation: 'the scale of an enum in the DDL',
        fileName: 'test.ddl',
        module: "module test { types: %s enum 'e' ('a'); }",
        accepted: ['nominal', 'ordinal'],
        rejected: ['cardinal', 'quotient']
    },
    {
        // #398: with constraints: is removed
        situation: 'a definition of the DDL',
        fileName: 'test.ddl',
        module: 'module test { %s }',
        accepted: [
            "types: quotient type 't';",
            "types: cardinal type 't';",
            "data: quotient real data 'x';",
            "data: cardinal real data 'x';"
        ],
        rejected: [
            "types: quotient type 't' with constraints: 1.0 > 0.0; ;",
            "types: nominal enum 'e' ('a') with constraints: 1.0 > 0.0; ;",
            "data: quotient real data 'x' with constraints: 1.0 > 0.0; ;",
            "data: real data 'x' of type 't' with constraints: 1.0 > 0.0; ;",
            // the keyword data before the name is missing
            "data: quotient real 'x';"
        ]
    },
    {
        // #398: with constraints: is removed
        situation: 'an enum of the DL',
        fileName: 'test.dl',
        module: 'module test { %s }',
        accepted: ["nominal enum 'e' ('a');"],
        rejected: ["nominal enum 'e' ('a') with constraints: 1.0 > 0.0; ;"]
    },
    {
        // #398: tree and value are removed, self needs an attribute
        situation: 'an expression in an annotation',
        fileName: 'test.dl',
        module: "module test { @A { a := %s; } type 't' {} }",
        accepted: ["self.'x'", "self.'x'.'y'", 'x', 'a^b'],
        rejected: ['tree x', "tree 'x'", 'self', 'self > 1.0', "self.'x'."]
    },
    {
        // #398: the section constraints: has only calls
        situation: 'an entry of the section constraints:',
        fileName: 'test.ddl',
        module: 'module test { constraints: %s }',
        accepted: [
            "constraint(data 'x' < 1 AND !(data 'y' < 1), \"a\");",
            "constraint(data 'x' < 1, \"a\"); 'standard-deviation'(data 'x', 0.5);"
        ],
        rejected: [
            "data 'x' < 1;",
            "!constraint(data 'x' < 1, \"a\");",
            "-correlation(data 'x', data 'y', 0.5);",
            "(constraint(data 'x' < 1, \"a\"));",
            "constraint(data 'x' < 1, \"a\") AND constraint(data 'y' < 1, \"a\");",
            "constraint(data 'x' < 1, \"a\")"
        ]
    },
    {
        // #400: document := [ … ]; is the only form
        situation: 'the documentation of a problem or an algorithm',
        fileName: 'test.ol',
        module: 'module test { %s } }',
        accepted: [
            `${PROBLEM}document := ['a' {}];`,
            `${PROBLEM}document := [];`,
            `${ALGORITHM}document := ['a' {}];`,
            `${ALGORITHM}document := [];`
        ],
        rejected: [
            `${PROBLEM}document ['a' {}].`,
            `${PROBLEM}document := ['a' {}].`,
            `${PROBLEM}document ['a' {}];`,
            `${ALGORITHM}document ['a' {}].`,
            `${ALGORITHM}document := ['a' {}].`,
            `${ALGORITHM}document ['a' {}];`
        ]
    },
    {
        // #411: the data of a problem is one instance after the goals and before document
        situation: 'the data of a problem',
        fileName: 'test.ol',
        module: 'module test { %s } }',
        accepted: [
            `${PROBLEM}given 'a' {} document := [];`,
            `${PROBLEM}given 'a' {}`,
            `${PROBLEM}given m.'a' {}`,
            `${PROBLEM}given 'a' { b := data 'x'; }`
        ],
        rejected: [
            `${PROBLEM}given`,
            `${PROBLEM}given data 'x'`,
            `${PROBLEM}document := []; given 'a' {}`,
            `${PROBLEM}given 'a' {} given 'b' {}`
        ]
    },
    {
        // #411: given is a keyword, so it names a problem only in quotes
        situation: 'the name of a problem',
        fileName: 'test.ol',
        module: 'module test { specify problem %s { search for data x map with f {} and minimise data y } }',
        accepted: ["'given'"],
        rejected: ['given']
    },
    {
        // #401: the target of an import is one quoted name
        situation: 'an import',
        fileName: 'test.ddl',
        module: '%s module test { }',
        accepted: ["import \"data\" from 'a.b.c';", "import \"data\" from 'x-y';"],
        rejected: [
            'import "data" from a.b.c;',
            "import \"data\" from a.'b'.c;",
            "import \"data\" from 'a'.'b';",
            'import "data" from "a.b.c";',
            'import "data" from ;',
            "import from 'a.b.c';"
        ]
    },
    {
        // #401: an import is the same in every language
        situation: 'an import in a DL file',
        fileName: 'test.dl',
        module: '%s module test { }',
        accepted: [DEFINITIONS_IMPORT],
        rejected: [UNQUOTED_IMPORT]
    },
    {
        // #401: an import is the same in every language
        situation: 'an import in a generator file',
        fileName: 'test.generator',
        module: '%s module test { pipeline p [ ] begin end }',
        accepted: [DEFINITIONS_IMPORT],
        rejected: [UNQUOTED_IMPORT]
    },
    {
        // #401: an import is the same in every language
        situation: 'an import in an OL file',
        fileName: 'test.ol',
        module: '%s module test { }',
        accepted: [DEFINITIONS_IMPORT],
        rejected: [UNQUOTED_IMPORT]
    },
    {
        // #401: an import is the same in every language
        situation: 'an import in an MLL file',
        fileName: 'test.mll',
        module: `%s module test { ${LEARNING_TASK} specify model m { } }`,
        accepted: [DEFINITIONS_IMPORT],
        rejected: [UNQUOTED_IMPORT]
    },
    {
        // #402: enum data has neither a representation nor a scale
        situation: 'data of an enum',
        fileName: 'test.ddl',
        module: "module test { types: nominal enum 'colour' ( red ); data: %s }",
        accepted: ["data 'c' of enum 'colour';", "real data 'c' of type 'colour';"],
        rejected: [
            "string data 'c' of enum 'colour';",
            "nominal data 'c' of enum 'colour';",
            "data 'c' of type 'colour';",
            "data 'c' of enum;"
        ]
    },
    {
        // #397: only the arguments of call statements contain steps
        situation: 'an array in the DDL',
        fileName: 'test.ddl',
        module: "module test { data: @A { 'a' := %s; } quotient real data 'x'; }",
        accepted: ['[1]'],
        rejected: ["[pipeline 'main']", "[step { component 'a' {} }]"]
    },
    {
        // #397: only the arguments of call statements contain steps
        situation: 'an array in the DL',
        fileName: 'test.dl',
        module: 'module test { const integer c := %s; }',
        accepted: ['[1]'],
        rejected: ["[pipeline 'main']", "[step { component 'a' {} }]"]
    },
    {
        // #397: only the arguments of call statements contain steps
        situation: 'an array in the OL',
        fileName: 'test.ol',
        module: "module test { configure 'a' for 'p' { 'b' := %s; } }",
        accepted: ['[1]'],
        rejected: ["[pipeline 'main']", "[step { component 'a' {} }]"]
    },
    {
        // #397: an array of steps is a whole argument of a call statement, it is no expression
        situation: 'a statement of the generator language',
        fileName: 'test.generator',
        module: 'module test { begin %s end }',
        accepted: [
            "f([step { component 'a' {} }]);",
            "f([pipeline 'p']);",
            'f(g([1]));',
            'f([1] + 1);',
            'for i in [1] begin end'
        ],
        rejected: [
            "f(g([step { component 'a' {} }]));",
            "f([1, step { component 'a' {} }]);",
            "f([step { component 'a' {} }] + 1);",
            "f([[pipeline 'p']]);",
            "f(pipeline 'p');",
            "f([step { component 'a' { 'b' := [pipeline 'p']; } }]);",
            "for i in [pipeline 'p'] begin end"
        ]
    },
    {
        // #405: a write statement splits its rows into several files
        situation: 'a write statement that splits its rows',
        fileName: 'test.generator',
        module: 'module test { begin %s end }',
        accepted: [
            "write all samples from executing [p] split with 'random-split' {} "
                + 'into "a.csv" with 0.8, "b.csv" with 0.2;',
            "write 10 samples from executing [p, 'q'] split with 'ordered-split' { groups := data 'g'; } "
                + 'into "a.csv" with 1/2, "b.csv" with 1/2;',
            "write n samples from executing [p] split with 'random-split' {} into \"a\" with s, \"b\" with 1 - s;",
            'write "a.csv" with 10 samples from executing [p];'
        ],
        rejected: [
            "write all samples from executing [p] split with 'random-split' {};",
            "write all samples from executing [p] split with 'random-split' {} into \"a.csv\", \"b.csv\";",
            "write all samples from executing [p] into \"a.csv\" with 0.5, \"b.csv\" with 0.5;",
            "write samples from executing [p] split with 'random-split' {} into \"a\" with 0.5, \"b\" with 0.5;",
            "write all samples from executing [p] split with 'random-split' {} into a with 0.5, b with 0.5;",
            "write all samples split with 'random-split' {} into \"a\" with 0.5, \"b\" with 0.5;",
            // the file of the single form and the targets of the split
            "write \"a.csv\" with all samples from executing [p] split with 'random-split' {} "
                + 'into "b.csv" with 0.5, "c.csv" with 0.5;',
            "write all samples from executing [p] split with 'random-split' {} "
                + 'into "a.csv" with 0.5 "b.csv" with 0.5;'
        ]
    },
    {
        // #405: 'split' and 'into' are keywords of the generator language, so names only in quotes
        situation: 'the keywords of the split as names in the generator language',
        fileName: 'test.generator',
        module: 'module test { pipeline %s [ ] begin end }',
        accepted: ["'split'", "'into'", 'splits', 'intoo'],
        rejected: ['split', 'into']
    },
    {
        // #405: the MLL imports the statements of the generator language, so its keywords are names only in quotes
        situation: 'the keywords of the split as names in the MLL',
        fileName: 'test.mll',
        module: `module test { ${LEARNING_TASK} specify model %s {} }`,
        accepted: ["'split'", "'into'"],
        rejected: ['split', 'into']
    },
    {
        // #397: an array of steps is a whole argument of a call statement, it is no expression
        situation: 'a statement of the MLL',
        fileName: 'test.mll',
        module: `module test { ${LEARNING_TASK} specify model 'm' {} specify gof begin %s end }`,
        accepted: ["f([step { component 'a' {} }]);", "f([pipeline 'p']);", 'for i in [1] begin end'],
        rejected: [
            "f(g([step { component 'a' {} }]));",
            "f([1, step { component 'a' {} }]);",
            "f([step { component 'a' {} }] + 1);",
            "for i in [pipeline 'p'] begin end"
        ]
    },
    {
        situation: 'the optional sections of the MLL',
        fileName: 'test.mll',
        module: `module test { ${LEARNING_TASK} %s specify model 'm' {} }`,
        accepted: [
            '',
            'specify validation steps []',
            'specify preparation steps []',
            'specify validation steps [] specify preparation steps []'
        ],
        rejected: ['specify preparation steps [] specify validation steps []']
    }
];

describe.each(CASES)('given $situation', ({ fileName, module, accepted, rejected, unknownPrefixes = [] }) => {
    test.each(accepted)('%s has no syntax error', text => {
        expect(syntaxErrorsOf(fileName, module.replaceAll('%s', () => text))).toEqual([]);
    });

    test.each(rejected)('%s is a syntax error', text => {
        expect(syntaxErrorsOf(fileName, module.replaceAll('%s', () => text))).not.toEqual([]);
    });

    test.each(unknownPrefixes)('%s has an unknown SI prefix', async number => {
        // given
        const text = module.replaceAll('%s', () => number);
        const workspace = new Workspace().write({ [fileName]: text });

        // when
        const syntaxErrors = syntaxErrorsOf(fileName, text);
        const diagnostics = await workspace.validate(fileName);
        const prefixErrors = diagnostics.map(diagnostic => String(diagnostic.message))
                                        .filter(message => message.startsWith('Unknown SI prefix '));

        // then
        const [, prefix] = number.split(' ');
        expect(syntaxErrors).toEqual([]);
        expect(prefixErrors).toEqual([expect.stringContaining(`Unknown SI prefix '${prefix}'.`)]);
    });
});
