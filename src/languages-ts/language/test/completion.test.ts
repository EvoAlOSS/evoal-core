import type { LangiumDocument } from 'langium';
import type { CompletionProvider, LangiumServices } from 'langium/lsp';
import { beforeAll, describe, expect, test, vi } from 'vitest';

import { uriOf, Workspace } from './workspace.js';

/**
 * The imported modules: `de.x.m` and `de.x.p` both define an `A`, `de.x.n` has names that need
 *   quotes, and `test.data` has base and structured data.
 */
const MODULES = {
    'de/x/m.dl': "module 'de.x.m' { type 'A' {} type 'M' {} }",
    'de/x/p.dl': "module 'de.x.p' { type 'A' {} type 'P' {} }",
    'de/x/n.dl': "module 'de.x.n' { type 'learning-task' {} type 'data' {} type 'Plain' {} }",
    'test/data.ddl': `
        import "definitions" from 'de.x.m';
        module 'test.data' {
            data:
                real data 'x';
                data 's' of instance 'A';
        }`
};

/** The cursor in the texts of the tests. */
const CURSOR = '|';

/** An item of a completion, a name or a keyword. */
type CompletionItem = NonNullable<Awaited<ReturnType<CompletionProvider['getCompletion']>>>['items'][number];

/** A proposal: the text that it writes, and the type and the full name of the node. */
interface Proposal {
    readonly newText: string;
    readonly detail: string | undefined;
}

let workspace: Workspace;

beforeAll(() => {
    workspace = new Workspace().write(MODULES);
});

/**
 * Writes the file without the cursor, builds it and asks for the completion at the cursor.
 *
 * @returns The document and the items of the completion, names and keywords.
 */
async function completionAt(path: string, textWithCursor: string): Promise<{ document: LangiumDocument;
                                                                           items: CompletionItem[] }> {
    const offset = textWithCursor.indexOf(CURSOR);
    const document = await workspace.write({ [path]: textWithCursor.replace(CURSOR, '') }).build(path);
    const language = workspace.services.shared.ServiceRegistry.getServices(uriOf(path)) as LangiumServices;
    const list = await language.lsp.CompletionProvider!.getCompletion(document, {
        textDocument: { uri: document.uri.toString() },
        position: document.textDocument.positionAt(offset)
    });

    return { document, items: list?.items ?? [] };
}

/**
 * Asks for the proposals of names at the cursor of the file.
 *
 * @returns The proposals of names, without keywords, and the text after each proposal was
 *   applied, by the text that the proposal writes.
 */
async function proposalsAt(path: string, textWithCursor: string): Promise<{ proposals: Proposal[];
                                                                         applied: Map<string, string> }> {
    const { document, items } = await completionAt(path, textWithCursor);
    const text = document.textDocument.getText();
    const proposals: Proposal[] = [];
    const applied = new Map<string, string>();
    for(const item of items.filter(item => item.detail !== 'Keyword')) {
        const edit = item.textEdit!;
        const range = 'range' in edit ? edit.range : edit.replace;
        const start = document.textDocument.offsetAt(range.start);
        const end = document.textDocument.offsetAt(range.end);
        proposals.push({ newText: edit.newText, detail: item.detail });
        applied.set(edit.newText, text.substring(0, start) + edit.newText + text.substring(end));
    }

    return { proposals, applied };
}

/**
 * @returns The keywords that are proposed at the cursor of the file.
 */
async function keywordsAt(path: string, textWithCursor: string): Promise<string[]> {
    const { items } = await completionAt(path, textWithCursor);

    return items.filter(item => item.detail === 'Keyword')
                .map(item => item.label);
}

/**
 * @returns The texts that the proposals write, sorted.
 */
function textsOf(proposals: Proposal[]): string[] {
    return proposals.map(proposal => proposal.newText)
                    .toSorted();
}

describe('given names that need quotes', () => {
    test('a name gets the quotes that each of its parts needs', async () => {
        // given
        const text = `import "definitions" from 'de.x.n'; module 'test' { type 'T' extends ${CURSOR} }`;

        // when
        const { proposals } = await proposalsAt('test/quotes.dl', text);

        // then
        expect(textsOf(proposals)).toEqual([
            "'data'", "'learning-task'", 'Plain', 'T',
            "de.x.n.'data'", "de.x.n.'learning-task'", 'de.x.n.Plain',
            'test.T'
        ].toSorted());
    });

    test('a name after a quote is written in one pair of quotes, and the closing quote is replaced', async () => {
        // given
        const text = `import "definitions" from 'de.x.n'; module 'test' { type 'T' extends 'Pl${CURSOR}' }`;

        // when
        const { proposals, applied } = await proposalsAt('test/quoted.dl', text);

        // then
        expect(textsOf(proposals)).toEqual(["'Plain'"]);
        expect(applied.get("'Plain'")).toBe(
            "import \"definitions\" from 'de.x.n'; module 'test' { type 'T' extends 'Plain' }");
    });

    test('a name after a quote without a closing quote is written in one pair of quotes', async () => {
        // given
        const text = `import "definitions" from 'de.x.n'; module 'test' { type 'T' extends 'lear${CURSOR} }`;

        // when
        const { applied } = await proposalsAt('test/open-quote.dl', text);

        // then
        expect(applied.get("'learning-task'")).toBe(
            "import \"definitions\" from 'de.x.n'; module 'test' { type 'T' extends 'learning-task' }");
    });
});

describe('given the type of whole numbers', () => {
    test.each([
        ['attribute', `type 'T' { 'a' : ${CURSOR} }`],
        ['element', `type 'T' { 'a' : array ${CURSOR} }`],
        ['constant', `const ${CURSOR}`],
        ['function', `def ${CURSOR}`],
        ['parameter', `def real 'f'(${CURSOR})`],
        ['begun', `type 'T' { 'a' : int${CURSOR} }`]
    ])('integer is proposed and its old name int is not: %s', async (name, definition) => {
        // when
        const keywords = await keywordsAt(`test/type-${name}.dl`, `module 'test' { ${definition} }`);

        // then
        expect(keywords).toContain('integer');
        expect(keywords).not.toContain('int');
    });

    test.each(['ddl', 'ol', 'generator', 'mll'])('integer is proposed for a constant of a %s file', async extension => {
        // when
        const keywords = await keywordsAt(`test/constant.${extension}`, `module 'test' { const ${CURSOR}`);

        // then
        expect(keywords).toContain('integer');
        expect(keywords).not.toContain('int');
    });

    test('a type with the name integer is proposed in quotes', async () => {
        // given
        const text = `module 'test' { type 'integer' {} type 'T' extends ${CURSOR} }`;

        // when
        const { proposals } = await proposalsAt('test/integer.dl', text);

        // then
        expect(textsOf(proposals)).toEqual(["'integer'", 'T', "test.'integer'", 'test.T'].toSorted());
    });

    test('a type with the name int is proposed without quotes', async () => {
        // given
        const text = `module 'test' { type 'int' {} type 'T' extends ${CURSOR} }`;

        // when
        const { proposals } = await proposalsAt('test/int.dl', text);

        // then
        expect(textsOf(proposals)).toEqual(['int', 'T', 'test.int', 'test.T'].toSorted());
    });
});

describe('given many proposals', () => {
    /**
     * @returns The proposals at the cursor and how often the text was split into tokens for them.
     */
    async function tokenizedFor(path: string, text: string): Promise<{ proposals: number, calls: number }> {
        const language = workspace.services.shared.ServiceRegistry.getServices(uriOf(path)) as LangiumServices;
        const tokenize = vi.spyOn(language.parser.Lexer, 'tokenize');
        try {
            const { proposals } = await proposalsAt(path, text);

            return { proposals: proposals.length, calls: tokenize.mock.calls.length };
        } finally {
            tokenize.mockRestore();
        }
    }

    test('the text is split into tokens as often as for few proposals', async () => {
        // given
        const few = `module 'test' { type 'T' extends '${CURSOR} }`;
        const many = `import "definitions" from 'de.x.n'; module 'test' { type 'T' extends '${CURSOR} }`;

        // when
        const forFew = await tokenizedFor('test/few.dl', few);
        const forMany = await tokenizedFor('test/many.dl', many);

        // then
        expect(forFew.proposals).toBe(2);
        expect(forMany.proposals).toBeGreaterThan(4);
        expect(forMany.calls).toBe(forFew.calls);
    });
});

describe('given names that do not link', () => {
    test('a short name that two imported modules define is proposed only by its full names', async () => {
        // given
        const text = `
            import "definitions" from 'de.x.m';
            import "definitions" from 'de.x.p';
            module 'test' { type 'T' extends ${CURSOR} }`;

        // when
        const { proposals } = await proposalsAt('test/ambiguous.dl', text);

        // then
        expect(textsOf(proposals)).toEqual([
            'M', 'P', 'T', 'de.x.m.A', 'de.x.m.M', 'de.x.p.A', 'de.x.p.P', 'test.T'
        ]);
    });

    test('a short name that a name of the module hides is proposed for the name of the module', async () => {
        // given
        const text = `import "definitions" from 'de.x.m'; module 'test' { type 'A' {} type 'T' extends ${CURSOR} }`;

        // when
        const { proposals } = await proposalsAt('test/hidden.dl', text);

        // then
        const shortNames = proposals.filter(proposal => proposal.newText === 'A');
        expect(shortNames).toEqual([{ newText: 'A', detail: 'ClassDefinition test.A' }]);
        expect(textsOf(proposals)).toContain('de.x.m.A');
    });

    test('after instance only structured data is proposed', async () => {
        // given
        const text = `
            import "data" from 'test.data';
            module 'test' { specify 'P' 'p' { search for instance ${CURSOR} } }`;

        // when
        const { proposals } = await proposalsAt('test/instance.ol', text);

        // then
        // data is a keyword
        expect(textsOf(proposals)).toEqual(['s', "test.'data'.s"]);
    });

    test('after data every data is proposed', async () => {
        // given
        const text = `
            import "data" from 'test.data';
            module 'test' { specify 'P' 'p' { search for data ${CURSOR} } }`;

        // when
        const { proposals } = await proposalsAt('test/data.ol', text);

        // then
        expect(textsOf(proposals)).toEqual(['s', "test.'data'.s", "test.'data'.x", 'x']);
    });
});

describe('given an annotation that names an attribute', () => {
    const FILES = {
        'de/evoal/optimisation/core.dl': `
            module 'de.evoal.optimisation.core' {
                type OneOf { values : expression; }
                type WithinBoundariesOf { feature : expression; }
            }`,
        'de/x/problem.dl': "module 'de.x.problem' { type 'x-problem' { signals : array data; } }"
    };

    /**
     * @param path The path of the file, another one for each test, since a document is built once.
     * @returns The proposals at the cursor in the annotation of an attribute.
     */
    async function proposalsIn(path: string, annotation: string): Promise<string[]> {
        workspace.write(FILES);
        const { proposals } = await proposalsAt(path, `
            import "definitions" from 'de.evoal.optimisation.core';
            import "definitions" from 'de.x.problem';
            module 'test.names' {
                type base { signal : data; }
                type comparison extends base { ${annotation} threshold : real; }
            }`);

        return textsOf(proposals);
    }

    test('after self the attributes of the type with the attribute are proposed', async () => {
        // when
        const texts = await proposalsIn('test/self.dl', `@WithinBoundariesOf { feature := self.${CURSOR}; }`);

        // then
        expect(texts).toEqual(['signal', 'threshold']);
    });

    test('attributes are proposed with their types, and not by their name alone', async () => {
        // when
        const texts = await proposalsIn('test/one-of.dl', `@OneOf { values := ${CURSOR}; }`);

        // then
        expect(texts).toContain("'x-problem'.signals");
        expect(texts).toContain("de.x.problem.'x-problem'.signals");
        expect(texts).not.toContain('signals');
        expect(texts).not.toContain('signal');
    });

    test('in another annotation no attribute is proposed', async () => {
        // when
        const texts = await proposalsIn('test/other.dl', `@Other { expression := self.${CURSOR}; }`);

        // then
        expect(texts).toEqual([]);
    });
});

describe('given the services of a language server', () => {
    test('rename is switched off', () => {
        // given
        const languages = [
            workspace.services.definitionLanguage,
            workspace.services.dataDescriptionLanguage,
            workspace.services.optimisationLanguage,
            workspace.services.generatorLanguage,
            workspace.services.machineLearningLanguage
        ];

        // when
        const renameProviders = languages.map(language => language.lsp.RenameProvider);

        // then
        expect(renameProviders).toEqual([undefined, undefined, undefined, undefined, undefined]);
    });
});

describe('given a write statement of a generator file', () => {
    // #405: the rows of a write can be split into several files
    test.each([
        ['split', `write all samples from executing ['p'] ${CURSOR}`],
        ['with', `write all samples from executing ['p'] split ${CURSOR}`],
        ['into', `write all samples from executing ['p'] split with 's' {} ${CURSOR}`]
    ])('%s is proposed', async (keyword, statement) => {
        // when
        const keywords = await keywordsAt(`test/split-${keyword}.generator`,
                                          `module 'test' { pipeline 'p' [] begin ${statement} end }`);

        // then
        expect(keywords).toContain(keyword);
    });
});
