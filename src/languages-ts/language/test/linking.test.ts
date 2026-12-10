import { AstUtils, type LangiumDocument, type Reference } from 'langium';
import { beforeAll, describe, expect, test } from 'vitest';

import { isForStatement, isTypeDefinitionReference } from '../src/generated/ast.js';
import { linksOf, Workspace } from './workspace.js';

/**
 * The imported modules: `de.x.m` imports `de.x.n`, `de.x.p` defines an `A` as well, `de.x.o` is
 *   imported by no test, and `de.x.g` has values for the generator language.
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
