import { describe, expect, test } from 'vitest';

import { syntaxErrorsOf } from './syntax-errors.js';

/**
 * Texts that Xtext rejects. Each case puts its texts into a module at the place of `%s`. The
 *   accepted texts show that the module around them is valid, so that only the rejected texts fail.
 */
interface SyntaxCase {
    situation: string;
    fileName: string;
    module: string;
    accepted: string[];
    rejected: string[];
    /** Texts that Xtext rejects and the grammar accepts: the validator of #392 MR 3 rejects them. */
    rejectedByValidator?: string[];
}

const PROBLEM = 'specify problem p { search for data x map with f {} and minimise data y ';
const ALGORITHM = 'configure a for p { ';
const LEARNING_TASK = 'specify learning-task { input features x output features y '
                      + 'learning from ["d"] serialise to "m" }';

const CASES: SyntaxCase[] = [
    {
        // #395: the lexer commits to an exponent on 'E', so exa needs a space
        situation: 'a number',
        fileName: 'test.ddl',
        module: "module test { data: @A { 'a' := %s; } quotient real data 'x'; }",
        accepted: ['2 E', '1E-7', '1.5e3', '2.', '2.5k', '100µ', '100μ', '2Q', '-4'],
        rejected: ['2E', '1.5E', '2E+', '1.5Em'],
        // Xtext's SiPrefixConverter rejects unknown SI prefixes: the check comes with the validator of #392 MR 3
        rejectedByValidator: ['100 kg', '2 None', '2 K']
    },
    {
        // whitespace is a space, a tab or a line break, as in Xtext
        situation: 'the space between two words',
        fileName: 'test.ddl',
        module: 'module%stest { }',
        accepted: [' ', '\t', '\r\n'],
        rejected: ['\u00a0']
    },
    {
        // whitespace is a space, a tab or a line break, as in Xtext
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
        accepted: ['x', "'data'", "'cardinal'", 'value', 'tree', 'with'],
        rejected: ['data', '^data', '^x', 'cardinal']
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
        accepted: ["types: quotient type 't';", "data: quotient real data 'x';"],
        rejected: [
            "types: quotient type 't' with constraints: 1.0 > 0.0; ;",
            "types: nominal enum 'e' ('a') with constraints: 1.0 > 0.0; ;",
            "data: quotient real data 'x' with constraints: 1.0 > 0.0; ;",
            "data: real data 'x' of type 't' with constraints: 1.0 > 0.0; ;"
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
        module: 'module test { const int c := %s; }',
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
            "for i in [pipeline 'p'] begin end"
        ]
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
    }
];

describe.each(CASES)('given $situation', ({ fileName, module, accepted, rejected, rejectedByValidator }) => {
    test.each(accepted)('%s has no syntax error', text => {
        expect(syntaxErrorsOf(fileName, module.replace('%s', () => text))).toEqual([]);
    });

    test.each(rejected)('%s is a syntax error', text => {
        expect(syntaxErrorsOf(fileName, module.replace('%s', () => text))).not.toEqual([]);
    });

    for(const text of rejectedByValidator ?? []) {
        test.todo(`${text} is an error of the validator (#392 MR 3)`);
    }
});
