import { AstUtils, type LangiumDocument, type Reference } from 'langium';
import { beforeAll, describe, expect, test } from 'vitest';

import { isForStatement, isTypeDefinitionReference } from '../src/generated/ast.js';
import { CONSTRAINTS, coreDefinitions } from './core-definitions.js';
import { linksOf, Workspace } from './workspace.js';

/**
 * The imported modules: `de.x.m` imports `de.x.n`, `de.x.p` defines an `A` as well, `de.x.o` is
 *   imported by no test, `de.x.g` has values for the generator language, and `de.x.h` only a function.
 */
const MODULES = {
    'de/x/m.dl': `
        import "definitions" from 'de.x.n';
        module 'de.x.m' {
            type 'A' extends 'N' { 'a' : real; }
            type 'Check' { 'expression' : expression; }
            const real 'c' := 1.0;
            nominal enum 'E' ('L');
        }`,
    'de/x/n.dl': `
        module 'de.x.n' {
            type 'N' { 'n' : real; }
        }`,
    'de/x/p.dl': `
        module 'de.x.p' {
            type 'A' {}
            type 'P' {}
        }`,
    'de/x/o.dl': `
        module 'de.x.o' {
            type 'O' {}
        }`,
    'de/x/g.dl': `
        module 'de.x.g' {
            const real 'i' := 1.0;
            const real 'p' := 2.0;
            def void 'f'(real 'x');
        }`,
    'de/x/h.dl': `
        module 'de.x.h' {
            def void 'probe'(real 'x');
        }`,
    'test/data.ddl': `
        import "definitions" from 'de.x.m';
        module 'test.data' {
            types:
                quotient type 't';
                nominal enum 'e' ('v');
            data:
                real data 'x' of type 't';
                real data 'y' of type 'e';
                data 'z' of enum 'e';
                data 'w' of enum 't';
                data 's' of instance 'A';
                data 'u' of enum 'E';
        }`
};

let workspace: Workspace;

beforeAll(() => {
    workspace = new Workspace().write(MODULES);
});

/**
 * Writes the file, builds it and expects no syntax error.
 *
 * @returns The links of its names, see {@link linksOf}.
 */
async function linksOfFile(path: string, text: string): Promise<string[]> {
    const document = await workspace.write({ [path]: text }).build(path);
    expect(document.parseResult.parserErrors).toEqual([]);

    return linksOf(document);
}

/**
 * Builds the file in a workspace of its own and expects no syntax error.
 *
 * @returns The messages of its names that do not link, see {@link linkErrorsOf}.
 */
async function linkErrorsOfFile(path: string, text: string): Promise<string[]> {
    const document = await new Workspace().write({ ...MODULES, [path]: text }).build(path);
    expect(document.parseResult.parserErrors).toEqual([]);

    return linkErrorsOf(document);
}

/**
 * @returns The messages of the names of the document that do not link.
 */
function linkErrorsOf(document: LangiumDocument): string[] {
    return (document.references as Reference[]).map(reference => reference.error?.message)
                                               .filter(message => message !== undefined);
}

describe('given names in different spellings', () => {
    test('quoted and unquoted parts of a name are the same name', async () => {
        // given
        const text = `
            module 'test.names' {
                type 'T' {}
                type 'U1' extends 'test.names.T' {}
                type 'U2' extends test.names.T {}
                type 'U3' extends 'test'.'names'.'T' {}
                type 'U4' extends T {}
                type 'U5' extends 'names.T' {}
            }`;

        // when
        const links = await linksOfFile('test/names.dl', text);

        // then
        expect(links).toEqual([
            "'test.names.T' -> ClassDefinition test.names.T",
            'test.names.T -> ClassDefinition test.names.T',
            "'test'.'names'.'T' -> ClassDefinition test.names.T",
            'T -> ClassDefinition test.names.T',
            "'names.T' -> (none)"
        ]);
    });
});

describe('given an import', () => {
    test('the elements of the imported module are known by their full and their short names', async () => {
        // given
        const text = `
            import "definitions" from 'de.x.m';
            module 'test.imports' {
                type 'B' extends 'A' {}
                type 'C' extends 'de.x.m.A' {}
                const real 'd' := 'c';
                const real 'e' := 'E'.'L';
                const real 'g' := 'L';
                type 'D' extends 'O' {}
                type 'F' extends 'de.x.o.O' {}
            }`;

        // when
        const links = await linksOfFile('test/imports.dl', text);

        // then
        expect(links).toEqual([
            "'A' -> ClassDefinition de.x.m.A",
            "'de.x.m.A' -> ClassDefinition de.x.m.A",
            "'c' -> ConstantDefinition de.x.m.c",
            "'E'.'L' -> EnumLiteralDefinition de.x.m.E.L",
            "'L' -> (none)",
            "'O' -> (none)",
            "'de.x.o.O' -> (none)"
        ]);
    });

    test('the language of the import gives the extension of the file', async () => {
        // given
        const text = `
            import "data" from 'de.x.o';
            import "unknown" from 'de.x.p';
            module 'test.language' {
                type 'B' extends 'O' {}
                type 'C' extends 'P' {}
            }`;

        // when
        const links = await linksOfFile('test/language.dl', text);

        // then
        expect(links).toEqual([
            "'O' -> (none)",
            "'P' -> (none)"
        ]);
    });

    test('an import that is added in an editor is loaded', async () => {
        // given
        const path = 'test/editor.dl';
        const before = await linksOfFile(path, "module 'test.editor' { type 'B' extends 'P' {} }");

        // when
        const edited = "import \"definitions\" from 'de.x.p'; module 'test.editor' { type 'B' extends 'P' {} }";
        workspace.write({ [path]: edited });
        const document = await workspace.update(path);

        // then
        expect(before).toEqual(["'P' -> (none)"]);
        expect(linksOf(document)).toEqual(["'P' -> ClassDefinition de.x.p.P"]);
    });
});

describe('given an import of a module that imports another one', () => {
    test('the names of the other module are not known, but its attributes are inherited', async () => {
        // given
        const text = `
            import "definitions" from 'de.x.m';
            module 'test.transitive' {
                type 'B' extends 'A' {}
                type 'C' extends 'N' {}
                type 'D' extends 'de.x.n.N' {}
                const instance 'B' 'b' := 'B' { 'n' := 1.0; 'a' := 2.0; };
            }`;

        // when
        const links = await linksOfFile('test/transitive.dl', text);

        // then
        expect(links).toEqual([
            "'A' -> ClassDefinition de.x.m.A",
            "'N' -> (none)",
            "'de.x.n.N' -> (none)",
            "'B' -> ClassDefinition test.transitive.B",
            "'B' -> ClassDefinition test.transitive.B",
            "'n' -> AttributeDefinition de.x.n.N.n",
            "'a' -> AttributeDefinition de.x.m.A.a"
        ]);
    });
});

describe('given a function with parameters', () => {
    test('its parameters are names of its own document, but other documents do not know them', async () => {
        // given
        const document = await workspace.build('de/x/g.dl');
        const root = document.parseResult.value;
        const documentUri = document.uri.toString();
        const documentUris = new Set([documentUri]);
        const indexManager = workspace.services.shared.workspace.IndexManager;

        // when
        const ownNames = document.localSymbols?.getStream(root)
                                               .map(description => description.name)
                                               .toArray();
        const exportedNames = indexManager.allElements(undefined, documentUris)
                                          .map(description => description.name)
                                          .toArray();

        // then
        expect(ownNames).toContain('de.x.g.f');
        expect(ownNames).toContain('de.x.g.f.x');
        expect(exportedNames).toContain('de.x.g.f');
        expect(exportedNames).not.toContain('de.x.g.f.x');
    });
});

describe('given two imported modules with the same short name', () => {
    test('the short name links to neither of them, the full names link', async () => {
        // given
        const text = `
            import "definitions" from 'de.x.m';
            import "definitions" from 'de.x.p';
            module 'test.ambiguous' {
                type 'B' extends 'A' {}
                type 'C' extends 'de.x.m.A' {}
                type 'D' extends 'de.x.p.A' {}
                type 'E' extends 'P' {}
            }`;

        // when
        const links = await linksOfFile('test/ambiguous.dl', text);

        // then
        expect(links).toEqual([
            "'A' -> (none)",
            "'de.x.m.A' -> ClassDefinition de.x.m.A",
            "'de.x.p.A' -> ClassDefinition de.x.p.A",
            "'P' -> ClassDefinition de.x.p.P"
        ]);
    });

    test('a name of the module itself hides the imported ones', async () => {
        // given
        const text = `
            import "definitions" from 'de.x.m';
            import "definitions" from 'de.x.p';
            module 'test.own' {
                type 'A' {}
                type 'B' extends 'A' {}
            }`;

        // when
        const links = await linksOfFile('test/own.dl', text);

        // then
        expect(links).toEqual(["'A' -> ClassDefinition test.own.A"]);
    });
});

describe('given attributes', () => {
    test('an instance knows the attributes of its type, inherited ones included', async () => {
        // given
        const text = `
            import "definitions" from 'de.x.m';
            module 'test.instances' {
                type 'R' { 'lower' : real; }
                type 'S' extends 'A' { 'r' : instance 'R'; }
                const instance 'S' 'x' := 'S' { 'a' := 1.0; 'n' := 2.0; 'r' := 'R' { 'lower' := 0.0; }; };
                const instance 'S' 'y' := 'S' { 'lower' := 1.0; 'expression' := 2.0; };
            }`;

        // when
        const links = await linksOfFile('test/instances.dl', text);

        // then
        expect(links).toEqual([
            "'A' -> ClassDefinition de.x.m.A",
            "'R' -> ClassDefinition test.instances.R",
            "'S' -> ClassDefinition test.instances.S",
            "'S' -> ClassDefinition test.instances.S",
            "'a' -> AttributeDefinition de.x.m.A.a",
            "'n' -> AttributeDefinition de.x.n.N.n",
            "'r' -> AttributeDefinition test.instances.S.r",
            "'R' -> ClassDefinition test.instances.R",
            "'lower' -> AttributeDefinition test.instances.R.lower",
            "'S' -> ClassDefinition test.instances.S",
            "'S' -> ClassDefinition test.instances.S",
            "'lower' -> (none)",
            "'expression' -> (none)"
        ]);
    });

    test('self names the attributes of the annotated type and then of the type of the attribute before', async () => {
        // given
        const text = `
            import "definitions" from 'de.x.m';
            module 'test.self' {
                type 'R' { 'lower' : real; }
                @'Check' {
                    'expression' := self.'a' AND self.'n' AND self.'r'.'lower' AND self.'r'.'a'
                                    AND self.'s'.'lower' AND self.'lower';
                }
                type 'S' extends 'A' {
                    'r' : instance 'R';
                    's' : real;
                }
            }`;

        // when
        const links = await linksOfFile('test/self.dl', text);

        // then
        expect(links).toEqual([
            "'Check' -> ClassDefinition de.x.m.Check",
            "'expression' -> AttributeDefinition de.x.m.Check.expression",
            "'a' -> AttributeDefinition de.x.m.A.a",
            "'n' -> AttributeDefinition de.x.n.N.n",
            "'r' -> AttributeDefinition test.self.S.r",
            "'lower' -> AttributeDefinition test.self.R.lower",
            "'r' -> AttributeDefinition test.self.S.r",
            "'a' -> (none)",
            "'s' -> AttributeDefinition test.self.S.s",
            "'lower' -> (none)",
            "'lower' -> (none)",
            "'A' -> ClassDefinition de.x.m.A",
            "'R' -> ClassDefinition test.self.R"
        ]);
    });

    test('an annotation on a type knows its attributes without self, and they hide constants', async () => {
        // given
        const text = `
            import "definitions" from 'de.x.m';
            module 'test.bare' {
                const real 'a' := 1.0;
                const real 'b' := 2.0;
                @'Check' { 'expression' := 'a' AND 'b' AND 's'; }
                type 'S' extends 'A' {
                    @'Check' { 'expression' := 'a' AND 's'; }
                    's' : real := 'a';
                }
                const real 'c' := 's';
            }`;

        // when
        const links = await linksOfFile('test/bare.dl', text);

        // then
        expect(links).toEqual([
            "'Check' -> ClassDefinition de.x.m.Check",
            "'expression' -> AttributeDefinition de.x.m.Check.expression",
            "'a' -> AttributeDefinition de.x.m.A.a",
            "'b' -> ConstantDefinition test.bare.b",
            "'s' -> AttributeDefinition test.bare.S.s",
            "'A' -> ClassDefinition de.x.m.A",
            "'Check' -> ClassDefinition de.x.m.Check",
            "'expression' -> AttributeDefinition de.x.m.Check.expression",
            "'a' -> ConstantDefinition test.bare.a",
            "'s' -> (none)",
            "'a' -> ConstantDefinition test.bare.a",
            "'s' -> (none)"
        ]);
    });
});

describe('given a name in an annotation that is no attribute of the type before it', () => {
    /**
     * @returns The messages of the names that do not link in the module with the condition on the type
     *   `sampler`.
     */
    async function errorsOfCondition(condition: string): Promise<string[]> {
        return linkErrorsOfFile('test/conditions.dl', `
            import "definitions" from 'de.x.m';
            module 'test.conditions' {
                const real 'samples' := 1000.0;
                type 'interval' { 'low' : real := 0.0; }
                type 'range' extends 'interval' { 'upper' : real := 1.0; 'step' : optional real; }
                type 'shifted-range' extends 'range' { 'shift' : real := 0.1; }
                type 'component' { 'seed' : real := 42.0; }
                type 'stranger' { 'seed' : real := 7.0; 'secret' : real := 3.0; }
                @'Check' { 'expression' := ${condition}; }
                type 'sampler' extends 'component' {
                    'samples' : real := 10.0;
                    'range' : instance 'range';
                    'ranges' : optional array instance 'range';
                }
            }`);
    }

    test.each([
        "self.'samples' = 10.0",
        "self.'seed' = 42.0",
        "self.'range'.'upper' = 5.0",
        "self.'range'.'low' = 0.0",
        "'samples' = 10.0",
        "'seed' = 42.0"
    ])('%s links', async condition => {
        // when
        const errors = await errorsOfCondition(condition);

        // then
        expect(errors).toEqual([]);
    });

    test.each([
        ["self.'secret' > 0.0", ['secret']],
        ["self.'stranger'.'secret' > 0.0", ['stranger', 'secret']],
        ["self.'stranger.secret' > 0.0", ['stranger.secret']],
        ["self.'range.upper' > 0.0", ['range.upper']],
        ["self.'component'.'seed' > 0.0", ['component', 'seed']],
        ["self.'range'.'secret' > 0.0", ['secret']],
        ["self.'range'.'shift' > 0.0", ['shift']],
        ["self.'range'.'samples' > 0.0", ['samples']],
        ["self.'ranges'.'upper' > 0.0", ['upper']],
        ["self.'samples'.'upper' > 0.0", ['upper']]
    ])('%s does not link', async (condition, names) => {
        // when
        const errors = await errorsOfCondition(condition);

        // then
        const expected = names.map(name => `Could not resolve reference to AttributeDefinition named '${name}'.`);
        expect(errors.toSorted()).toEqual(expected.toSorted());
    });

    test.each([
        ["'secret' = 3.0", 'secret'],
        ["'stranger'.'secret' = 3.0", 'stranger.secret'],
        ["'stranger'.'seed' = 7.0", 'stranger.seed'],
        ["'sampler'.'samples' = 10.0", 'sampler.samples'],
        ["'range'.'upper' = 1.0", 'range.upper'],
        ["'test'.'conditions'.'sampler'.'samples' = 10.0", 'test.conditions.sampler.samples'],
        ['value > 0.0', 'value']
    ])('%s does not link without self', async (condition, name) => {
        // when
        const errors = await errorsOfCondition(condition);

        // then
        expect(errors).toEqual([`Could not resolve reference to ValueDefinition named '${name}'.`]);
    });
});

describe('given an attribute outside of an annotation on a type', () => {
    /**
     * @returns The messages of the names that do not link in the DL module with the definitions.
     */
    async function errorsOfDefinitions(definitions: string): Promise<string[]> {
        return linkErrorsOfFile('test/places.dl', `
            import "definitions" from 'de.x.m';
            module 'test.places' { ${definitions} }`);
    }

    test.each([
        "type 't' { 'x' : real; @'Check' { 'expression' := self.'x'; } 'y' : real; }",
        "type 't' { 'x' : real; 'y' : real := self.'x'; }",
        "type 't' { 'x' : real; } const real 'k' := self.'x';",
        "type 't' { 'x' : real; } def void f(@'Check' { 'expression' := self.'x'; } real 'p');",
        "@'Check' { 'expression' := self.'x' > 0; } nominal enum 'x' ( 'y' );"
    ])('with self it does not link in %s', async definitions => {
        // when
        const errors = await errorsOfDefinitions(definitions);

        // then
        expect(errors).toEqual(["Could not resolve reference to AttributeDefinition named 'x'."]);
    });

    test('with self it does not link in a DDL', async () => {
        // when
        const errors = await linkErrorsOfFile('test/self-in-data.ddl', `
            import "definitions" from 'de.x.m';
            module 'test.self-in-data' {
                data:
                    @'Check' { 'expression' := self.'x'; }
                    quotient real data 'x';
            }`);

        // then
        expect(errors).toEqual(["Could not resolve reference to AttributeDefinition named 'x'."]);
    });

    test.each([
        ["type 't' { 'x' : real; @'Check' { 'expression' := 'x'; } 'y' : real; }", 'x'],
        ["type 't' { 'x' : real; 'y' : real := 'x'; }", 'x'],
        ["type 't' { 'x' : real; } const real 'k' := 't'.'x';", 't.x']
    ])('without self it does not link in %s', async (definitions, name) => {
        // when
        const errors = await errorsOfDefinitions(definitions);

        // then
        expect(errors).toEqual([`Could not resolve reference to ValueDefinition named '${name}'.`]);
    });
});

describe('given an annotation that names an attribute of data', () => {
    const FILES = {
        'de/evoal/core/base.dl': coreDefinitions('core/de.evoal.core.main', 'de/evoal/core/base.dl'),
        ...CONSTRAINTS,
        'de/evoal/optimisation/core.dl': coreDefinitions('plugins/de.evoal.optimisation.api',
                                                         'de/evoal/optimisation/core.dl'),
        'de/x/problem.dl': `
            import "definitions" from 'de.evoal.optimisation.core';
            module 'de.x.problem' {
                type 'x-problem' extends 'problem-data' { signals : array data; time : data; }
                type 'special' extends 'x-problem' {}
            }`
    };

    /**
     * @returns The links of the annotation in a type that inherits `signal`, as the names of their text.
     */
    async function linkOf(annotation: string): Promise<string[]> {
        const own = new Workspace().write({ ...FILES, 'test/references.dl': `
            import "definitions" from 'de.evoal.core.constraints';
            import "definitions" from 'de.evoal.optimisation.core';
            import "definitions" from 'de.x.problem';
            module 'test.references' {
                type own extends 'problem-data' { clock : data; }
                type base { signal : data; }
                type comparison extends base {
                    second : data;
                    ${annotation}
                    threshold : real;
                }
            }` });
        const document = await own.build('test/references.dl');
        expect(document.parseResult.parserErrors).toEqual([]);

        // the links before it are those of the types, the annotation and its attribute
        return linksOf(document).slice(4);
    }

    test.each([
        ['@WithinBoundariesOf { feature := self.second; }',
         'second -> AttributeDefinition test.references.comparison.second'],
        ['@WithinBoundariesOf { feature := self.signal; }',
         'signal -> AttributeDefinition test.references.base.signal'],
        ["@WithinBoundariesOf { feature := 'x-problem'.time; }",
         "'x-problem'.time -> AttributeDefinition de.x.problem.x-problem.time"],
        ["@WithinBoundariesOf { feature := 'de.x.problem.x-problem.time'; }",
         "'de.x.problem.x-problem.time' -> AttributeDefinition de.x.problem.x-problem.time"],
        ['@WithinBoundariesOf { feature := own.clock; }',
         'own.clock -> AttributeDefinition test.references.own.clock'],
        ["@OneOf { values := 'x-problem'.signals; }",
         "'x-problem'.signals -> AttributeDefinition de.x.problem.x-problem.signals"]
    ])('%s links', async (annotation, link) => {
        // when
        const links = await linkOf(annotation);

        // then
        expect(links).toEqual([link]);
    });

    test.each([
        ["@OneOf { values := 'special'.signals; }", "'special'.signals -> (none)"],
        ['@WithinBoundariesOf { feature := second; }', 'second -> (none)'],
        ['@WithinBoundariesOf { feature := signal; }', 'signal -> (none)'],
        ['@WithinBoundariesOf { feature := self.missing; }', 'missing -> (none)'],
        ["@MultiVariateConstraint { 'expression' := self.second; }", 'second -> (none)'],
        ["@MultiVariateConstraint { 'expression' := 'x-problem'.time; }", "'x-problem'.time -> (none)"]
    ])('%s does not link', async (annotation, link) => {
        // when
        const links = await linkOf(annotation);

        // then
        expect(links.at(-1)).toBe(link);
    });

    describe('when an enum has the name of the type and a literal with the name of the attribute', () => {
        /**
         * @returns The last link of a file with a type and an enum `choice`, i.e. the one of the definition.
         */
        async function lastLinkOf(definition: string): Promise<string | undefined> {
            const own = new Workspace().write({ ...FILES, 'test/same-name.dl': `
                import "definitions" from 'de.evoal.optimisation.core';
                module 'test.same-name' {
                    nominal enum choice ( signals, other );
                    type choice extends 'problem-data' { signals : array data; }
                    ${definition}
                }` });
            const document = await own.build('test/same-name.dl');
            expect(document.parseResult.parserErrors).toEqual([]);

            return linksOf(document).at(-1);
        }

        test('the annotation names the attribute', async () => {
            // when
            const link = await lastLinkOf('type t { @OneOf { values := choice.signals; } signal : data; }');

            // then
            expect(link).toBe('choice.signals -> AttributeDefinition test.same-name.choice.signals');
        });

        test('it finds a literal that no attribute hides', async () => {
            // when
            const link = await lastLinkOf('type t { @OneOf { values := choice.other; } signal : data; }');

            // then
            expect(link).toBe('choice.other -> EnumLiteralDefinition test.same-name.choice.other');
        });

        test('everywhere else the name is the literal', async () => {
            // when
            const link = await lastLinkOf('const enum choice chosen := choice.signals;');

            // then
            expect(link).toBe('choice.signals -> EnumLiteralDefinition test.same-name.choice.signals');
        });
    });
});

describe('given types whose supertypes form a cycle', () => {
    test('the attributes of an instance are found and the search ends', async () => {
        // given
        const text = `
            module 'test.cycle' {
                type 'A' extends 'B' { 'a' : real; }
                type 'B' extends 'A' { 'b' : real; }
                const instance 'A' 'x' := 'A' { 'a' := 1.0; 'b' := 2.0; 'c' := 3.0; };
            }`;

        // when
        const links = await linksOfFile('test/cycle.dl', text);

        // then
        expect(links).toEqual([
            "'B' -> ClassDefinition test.cycle.B",
            "'A' -> ClassDefinition test.cycle.A",
            "'A' -> ClassDefinition test.cycle.A",
            "'A' -> ClassDefinition test.cycle.A",
            "'a' -> AttributeDefinition test.cycle.A.a",
            "'b' -> AttributeDefinition test.cycle.B.b",
            "'c' -> (none)"
        ]);
    });
});

describe('given loops', () => {
    test('a loop variable is known in the body of its loop, the innermost loop wins', async () => {
        // given
        const text = `
            import "definitions" from 'de.x.g';
            module 'test.loops' {
                pipeline 'p' []
                begin
                    for 'i' in [1 to 3 increment by 1] begin
                        'f'('i');
                        for 'i' in ['i', 2] begin
                            'f'('i');
                        end
                        for 'j' in ['j'] begin
                        end
                    end
                    'f'('i');
                    'f'('j');
                    'f'('p');
                end
            }`;

        // when
        const links = await linksOfFile('test/loops.generator', text);

        // then
        expect(links).toEqual([
            "'f' -> FunctionDefinition de.x.g.f",
            "'i' -> NamedVariable i in line 6",
            "'i' -> NamedVariable i in line 6",
            "'f' -> FunctionDefinition de.x.g.f",
            "'i' -> NamedVariable i in line 8",
            "'j' -> (none)",
            "'f' -> FunctionDefinition de.x.g.f",
            "'i' -> ConstantDefinition de.x.g.i",
            "'f' -> FunctionDefinition de.x.g.f",
            "'j' -> (none)",
            "'f' -> FunctionDefinition de.x.g.f",
            "'p' -> PipelineDefinition test.loops.p"
        ]);
    });

    test.each([
        'for i in [1] begin end probe(i);',
        'probe(i); for i in [1] begin end',
        'for i in [1, i] begin end',
        'for i in [0 to i increment by 1] begin end',
        'for i in [1] begin end for j in [i] begin end',
        'for i in [1] begin write "f" with 1 samples from executing [i]; end'
    ])('outside of its loop, a loop variable does not link: %s', async statements => {
        // when
        const errors = await linkErrorsOfFile('test/no-loop.generator', `
            import "definitions" from 'de.x.h';
            module 'test.no-loop' { begin ${statements} end }`);

        // then
        expect(errors).toEqual([expect.stringMatching(/(ValueDefinition|PipelineDefinition) named 'i'\.$/)]);
    });

    test('with self it does not link in a statement', async () => {
        // when
        const errors = await linkErrorsOfFile('test/no-self.generator', `
            import "definitions" from 'de.x.h';
            module 'test.no-self' { begin probe(self.'x'); end }`);

        // then
        expect(errors).toEqual(["Could not resolve reference to AttributeDefinition named 'x'."]);
    });

    test('an imported constant with the name of a loop variable is found in the range of the loop', async () => {
        // given
        const text = `
            import "definitions" from 'de.x.g';
            module 'test.range' {
                begin
                    for 'i' in ['i'] begin
                        'f'('i');
                    end
                end
            }`;

        // when
        const links = await linksOfFile('test/range.generator', text);

        // then
        expect(links).toEqual([
            "'i' -> ConstantDefinition de.x.g.i",
            "'f' -> FunctionDefinition de.x.g.f",
            "'i' -> NamedVariable i in line 5"
        ]);
    });

    test('in a loop without a variable after a syntax error, names link or do not link as elsewhere', async () => {
        // given
        const path = 'test/broken-loop.generator';
        const text = `
            import "definitions" from 'de.x.g';
            module 'test.broken-loop' {
                pipeline 'p' []
                begin
                    for in [1, 2] begin
                        'f'('i');
                        'f'('k');
                    end
                end
            }`;

        // when
        const document = await workspace.write({ [path]: text }).build(path);
        const loop = AstUtils.streamAst(document.parseResult.value)
                             .find(isForStatement);
        const errors = linkErrorsOf(document);

        // then
        expect(document.parseResult.parserErrors).not.toEqual([]);
        expect(loop?.var).toBeUndefined();
        expect(loop?.body).toBeDefined();
        expect(linksOf(document)).toEqual([
            "'f' -> FunctionDefinition de.x.g.f",
            "'i' -> ConstantDefinition de.x.g.i",
            "'f' -> FunctionDefinition de.x.g.f",
            "'k' -> (none)"
        ]);
        expect(errors).toEqual(["Could not resolve reference to ValueDefinition named 'k'."]);
    });
});

describe('given enums and data types', () => {
    test('of enum finds only enums, of type only data types', async () => {
        // when
        const document = await workspace.build('test/data.ddl');

        // then
        expect(linksOf(document)).toEqual([
            "'t' -> DataTypeTypeDefinition test.data.t",
            "'e' -> (none)",
            "'e' -> EnumDefinition test.data.e",
            "'t' -> (none)",
            "'A' -> ClassDefinition de.x.m.A",
            "'E' -> EnumDefinition de.x.m.E"
        ]);
    });

    test.each([
        ['test/literal.ol', "configure 'A' for 'p' { 'a' := 'e.v'; }"],
        ['test/literal.generator', "pipeline 'p' [ step { component 'A' { 'a' := 'e.v'; } } ] begin end"],
        ['test/literal.mll', "specify learning-task { input features 'x' output features 'z' learning from [\"d\"] "
                             + "serialise to \"m.pson\" } specify model 'A' { 'a' := 'e.v'; }"]
    ])('the literal of an imported enum is found in %s', async (path, content) => {
        // given
        const text = `
            import "definitions" from 'de.x.m';
            import "data" from 'test.data';
            module 'test.literal' { ${content} }`;

        // when
        const links = await linksOfFile(path, text);

        // then
        expect(links).toContain("'e.v' -> EnumLiteralDefinition test.data.e.v");
    });

    test('data can have the name of its enum, and an enum can be imported', async () => {
        // given
        const text = `
            import "data" from 'test.data';
            module 'test.enum-data' {
                types:
                    nominal enum 'colour' ( red, green );
                data:
                    data 'colour' of enum 'colour';
                    data 'wall' of enum 'e';
            }`;

        // when
        const links = await linksOfFile('test/enum-data.ddl', text);

        // then
        expect(links).toEqual([
            "'colour' -> EnumDefinition test.enum-data.colour",
            "'e' -> EnumDefinition test.data.e"
        ]);
    });

    test('data finds every data of a DDL, base, enum and structured data', async () => {
        // given
        const text = `
            import "definitions" from 'de.x.m';
            import "data" from 'test.data';
            module 'test.data-references' {
                specify 'A' 'p' {
                    search for data 'x', data 'z', data 's'
                    map with 'A' {}
                    and minimise data 'u'
                }
            }`;

        // when
        const links = await linksOfFile('test/data-references.ol', text);

        // then
        expect(links).toEqual([
            "'A' -> ClassDefinition de.x.m.A",
            "'x' -> TypedBaseDataDescription test.data.x",
            "'z' -> EnumDataDescription test.data.z",
            "'s' -> StructuredDataDescription test.data.s",
            "'A' -> ClassDefinition de.x.m.A",
            "'u' -> EnumDataDescription test.data.u"
        ]);
    });

    test('instance finds only structured data', async () => {
        // given
        const text = `
            import "definitions" from 'de.x.m';
            import "data" from 'test.data';
            module 'test.instance-references' {
                specify 'A' 'p' {
                    search for instance 's', instance 'x', instance 'z'
                    map with 'A' {}
                    and minimise data 'u'
                }
            }`;

        // when
        const links = await linksOfFile('test/instance-references.ol', text);

        // then
        expect(links).toEqual([
            "'A' -> ClassDefinition de.x.m.A",
            "'s' -> StructuredDataDescription test.data.s",
            "'x' -> (none)",
            "'z' -> (none)",
            "'A' -> ClassDefinition de.x.m.A",
            "'u' -> EnumDataDescription test.data.u"
        ]);
    });

    test('neither data nor instance finds a type of a DL', async () => {
        // given
        const text = `
            import "definitions" from 'de.x.m';
            import "data" from 'test.data';
            module 'test.type-references' {
                specify 'A' 'p' {
                    search for data 'A', instance 'A', data 'de.x.m.A'
                    map with 'A' {}
                    and minimise data 'u'
                }
            }`;

        // when
        const links = await linksOfFile('test/type-references.ol', text);

        // then
        expect(links).toEqual([
            "'A' -> ClassDefinition de.x.m.A",
            "'A' -> (none)",
            "'A' -> (none)",
            "'de.x.m.A' -> (none)",
            "'A' -> ClassDefinition de.x.m.A",
            "'u' -> EnumDataDescription test.data.u"
        ]);
    });

    test('without the syntax tree, a data reference finds every data of a DDL and no type of a DL', async () => {
        // given
        const path = 'test/without-syntax-tree.ol';
        const text = `
            import "definitions" from 'de.x.m';
            import "data" from 'test.data';
            module 'test.without-syntax-tree' {
                specify 'A' 'p' {
                    search for data 'x'
                    map with 'A' {}
                    and minimise data 'u'
                }
            }`;
        const document = await workspace.write({ [path]: text }).build(path);
        const reference = AstUtils.streamAst(document.parseResult.value)
                                  .find(isTypeDefinitionReference)!;
        const withoutSyntaxTree = { $refText: 'x' } as Reference;
        const context = { reference: withoutSyntaxTree, container: reference, property: 'definition' };
        const scopeProvider = workspace.services.optimisationLanguage.references.ScopeProvider;

        // when
        const scope = scopeProvider.getScope(context);

        // then
        expect(scope.getElement('test.data.x')?.type).toBe('TypedBaseDataDescription');
        expect(scope.getElement('test.data.s')?.type).toBe('StructuredDataDescription');
        expect(scope.getElement('de.x.m.A')).toBeUndefined();
    });
});

describe('given an MLL module', () => {
    test('a missing section is an empty pipeline, the learning task is in no scope', async () => {
        // given
        const text = `
            import "definitions" from 'de.x.m';
            import "definitions" from 'de.x.g';
            import "data" from 'test.data';
            module 'test.training' {
                specify learning-task {
                    input features 'x'
                    output features 'y'
                    learning from [ "data.csv" ]
                    serialise to "model.pson"
                }
                specify model 'A' {}
                use cases
                    specify learning begin
                        'f'('validation');
                        'f'('learning-task');
                        'f'([pipeline 'preparation', pipeline 'learning-task']);
                    end;
                end
            }`;

        // when
        const links = await linksOfFile('test/training.mll', text);

        // then
        expect(links).toEqual([
            "'x' -> TypedBaseDataDescription test.data.x",
            "'y' -> TypedBaseDataDescription test.data.y",
            "'A' -> ClassDefinition de.x.m.A",
            "'f' -> FunctionDefinition de.x.g.f",
            "'validation' -> PipelineDefinition test.training.validation",
            "'f' -> FunctionDefinition de.x.g.f",
            "'learning-task' -> (none)",
            "'f' -> FunctionDefinition de.x.g.f",
            "'preparation' -> PipelineDefinition test.training.preparation",
            "'learning-task' -> (none)"
        ]);
    });

    test('outside of its loop, a loop variable of a use case does not link', async () => {
        // when
        const errors = await linkErrorsOfFile('test/loops.mll', `
            import "definitions" from 'de.x.m';
            import "definitions" from 'de.x.h';
            import "data" from 'test.data';
            module 'test.loops' {
                specify learning-task {
                    input features 'x'
                    output features 'y'
                    learning from [ "data.csv" ]
                    serialise to "model.pson"
                }
                specify model 'A' {}
                use cases
                    specify learning begin
                        for i in [1] begin end
                        probe(i);
                    end;
                end
            }`);

        // then
        expect(errors).toEqual(["Could not resolve reference to ValueDefinition named 'i'."]);
    });
});

describe('given the data of a problem', () => {
    test('its type links to a type of an imported module, its attributes to the attributes of the type', async () => {
        // given
        const text = `
            import "definitions" from 'de.x.m';
            import "data" from 'test.data';
            module 'test.given' {
                specify 'A' 'p' {
                    search for data 'x'
                    map with 'A' {}
                    and minimise data 'y'
                    given 'de.x.m.A' { 'a' := 1.0; 'n' := 2.0; }
                }
            }`;

        // when
        const links = await linksOfFile('test/given.ol', text);

        // then
        expect(links).toEqual([
            "'A' -> ClassDefinition de.x.m.A",
            "'x' -> TypedBaseDataDescription test.data.x",
            "'A' -> ClassDefinition de.x.m.A",
            "'y' -> TypedBaseDataDescription test.data.y",
            "'de.x.m.A' -> ClassDefinition de.x.m.A",
            "'a' -> AttributeDefinition de.x.m.A.a",
            "'n' -> AttributeDefinition de.x.n.N.n"
        ]);
    });

    test('an unknown type does not link', async () => {
        // given
        const path = 'test/given-unknown.ol';
        const text = `
            import "definitions" from 'de.x.m';
            import "data" from 'test.data';
            module 'test.given-unknown' {
                specify 'A' 'p' {
                    search for data 'x'
                    map with 'A' {}
                    and minimise data 'y'
                    given 'Unknown' {}
                }
            }`;

        // when
        const document = await workspace.write({ [path]: text }).build(path);
        const errors = linkErrorsOf(document);

        // then
        expect(document.parseResult.parserErrors).toEqual([]);
        expect(errors).toEqual(["Could not resolve reference to ClassDefinition named 'Unknown'."]);
    });
});
