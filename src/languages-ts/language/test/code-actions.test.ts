import { URI, type LangiumDocument } from 'langium';
import type { CodeAction, CodeActionContext, Range, TextEdit } from 'vscode-languageserver-types';
import { describe, expect, test } from 'vitest';

import { ADD_MEMORY_MODEL_KIND } from '../src/code-actions.js';
import { JAR_SCHEME } from '../src/definition-source.js';
import { coreDefinitions } from './core-definitions.js';
import { describeDiagnostic, linksOf, Workspace } from './workspace.js';

const CORE = 'core/de.evoal.core.main';
const OPTIMISATION = 'plugins/de.evoal.optimisation.api';

/** The DL files of EvoAl with the statistics writers, and types and constants of the tests. */
const MODULES = {
    'de/evoal/core/base.dl': coreDefinitions(CORE, 'de/evoal/core/base.dl'),
    'de/evoal/core/constraints.dl': coreDefinitions(CORE, 'de/evoal/core/constraints.dl'),
    'de/evoal/optimisation/core.dl': coreDefinitions(OPTIMISATION, 'de/evoal/optimisation/core.dl'),
    'de/x/types.dl': `
        import "definitions" from 'de.evoal.core.base';
        import "definitions" from 'de.evoal.optimisation.core';
        module 'de.x.types' {
            type 'search' extends algorithm {}
            def instance 'statistics-writer' 'writer-of-the-run'();
            const instance 'statistics-writer' 'shared-memory-model' := 'memory-model' {};
        }`,
    'de/x/other.dl': `
        import "definitions" from 'de.evoal.optimisation.core';
        module 'de.x.other' {
            type 'memory-model' extends 'statistics-writer' {}
        }`,
    'data.ddl': "module 'data' { data: real data 'x'; real data 'y'; }"
};

/** The imports of the OL modules. */
const IMPORTS = `import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.x.types';
import "data" from 'data';`;

/** The attributes of the algorithm `search`, one per line. */
const ATTRIBUTES = `        'initialisation' := 'random-population' {};
        'optimisation-function' := 'problem-function' {};
        'comparator' := 'numeric-comparator' {};
        'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 10; } ];`;

/** A list on one line before and after the action. */
const METRICS = "['metrics-per-iteration' {}]";
const METRICS_AND_MEMORY_MODEL = "['metrics-per-iteration' {}, 'memory-model' {}]";

/** The end of the algorithm without a list before and after the action. */
const END_OF_ALGORITHM = '10; } ];\n    }';
const END_OF_ALGORITHM_WITH_LIST = "10; } ];\n        document := ['memory-model' {}];\n    }";

/** The link of the added writer to the type of EvoAl. */
const LINKED_WRITER = "'memory-model' -> ClassDefinition de.evoal.optimisation.core.memory-model";

/**
 * @param documentation The statistics writers of the problem, e.g. `        document := [];` on a line of its own.
 * @returns The text of the problem `sphere`.
 */
function problem(documentation = '', name = 'sphere'): string {
    const lines = [`    specify problem '${name}' {`,
                   "        search for data 'x'",
                   "        map with 'unknown-function' {}",
                   "        and minimise data 'y'"];
    const documentationLines = documentation === '' ? [] : [documentation];

    return [...lines, ...documentationLines, '    }'].join('\n');
}

/**
 * @param documentation The statistics writers of the algorithm, e.g. `        document := [];` on a line of its own.
 * @returns The text of the algorithm for the problem `sphere`.
 */
function algorithm(documentation = ''): string {
    const documentationLines = documentation === '' ? [] : [documentation];

    return ["    configure 'search' for 'sphere' {", ATTRIBUTES, ...documentationLines, '    }'].join('\n');
}

/**
 * @param parts The problem and the algorithm, or only one of them.
 * @returns The text of an OL module with the parts.
 */
function module(name: string, parts: string[], imports = IMPORTS): string {
    return `${imports}\n\nmodule '${name}' {\n${parts.join('\n\n')}\n}\n`;
}

/** A module with the problem `sphere` only, in the file `problems.ol`. */
function problemsFile(documentation = ''): Record<string, string> {
    return { 'problems.ol': module('problems', [problem(documentation)]) };
}

/** The imports of a module whose algorithm configures the problem of `problems.ol`. */
const IMPORTS_WITH_PROBLEMS = `${IMPORTS}\nimport "optimisation" from 'problems';`;

/** How the test asks for actions: as the editor does by itself, as the user does, or without saying. */
type Trigger = 'automatic' | 'invoked' | 'unknown';

/** A request for code actions at a place of the text. */
interface Request {
    /** The text at whose first occurrence the range starts and ends, e.g. `document`. */
    readonly at: string;

    readonly trigger?: Trigger;

    /** The kinds that the request asks for. */
    readonly only?: string[];
}

/**
 * @returns The empty range at the first occurrence of the text.
 */
function rangeAt(text: string, at: string): Range {
    const offset = text.indexOf(at);
    expect(offset).toBeGreaterThanOrEqual(0);
    const before = text.substring(0, offset)
                       .split('\n');
    const position = { line: before.length - 1, character: before[before.length - 1].length };

    return { start: position, end: position };
}

/**
 * @returns The context of the request.
 */
function contextOf({ trigger = 'automatic', only }: Request): CodeActionContext {
    const triggerKinds = { automatic: 2, invoked: 1, unknown: undefined } as const;
    const triggerKind = triggerKinds[trigger];

    const onlyPart = only === undefined ? {} : { only };
    const triggerPart = triggerKind === undefined ? {} : { triggerKind };

    return { diagnostics: [], ...onlyPart, ...triggerPart };
}

/**
 * Builds the files and asks for the code actions of the document at the request.
 *
 * @returns The actions, and the workspace with the files.
 */
async function actionsOf(path: string,
                         files: Record<string, string>,
                         request: Request): Promise<{ actions: CodeAction[], document: LangiumDocument }> {
    const workspace = new Workspace().write(MODULES).write(files);
    const document = await workspace.build(path);
    const actions = await actionsOfDocument(workspace, document, files[path], request);

    return { actions, document };
}

/**
 * @returns The code actions of the document at the request.
 */
async function actionsOfDocument(workspace: Workspace,
                                 document: LangiumDocument,
                                 text: string,
                                 request: Request): Promise<CodeAction[]> {
    const provider = workspace.services.optimisationLanguage.lsp.CodeActionProvider!;
    const params = {
        textDocument: { uri: document.uri.toString() },
        range: rangeAt(text, request.at),
        context: contextOf(request)
    };
    const actions = await provider.getCodeActions(document, params);

    return (actions ?? []) as CodeAction[];
}

/**
 * @returns The text after the edits of the action.
 */
function applied(action: CodeAction, document: LangiumDocument): string {
    const edits: TextEdit[] = action.edit?.changes?.[document.uri.toString()] ?? [];
    const offsetsOf = (edit: TextEdit) => [document.textDocument.offsetAt(edit.range.start),
                                           document.textDocument.offsetAt(edit.range.end)];
    let text = document.textDocument.getText();
    for(const edit of edits.toSorted((first, second) => offsetsOf(second)[0] - offsetsOf(first)[0])) {
        const [start, end] = offsetsOf(edit);
        text = text.substring(0, start) + edit.newText + text.substring(end);
    }

    return text;
}

/**
 * Asks for the action, applies its edits and builds the result with its checks.
 *
 * @returns The text after the edits. The test fails if the result has diagnostics or the writer does not link to the
 *   type of EvoAl.
 */
async function editedText(path: string, files: Record<string, string>, request: Request): Promise<string> {
    const { actions, document } = await actionsOf(path, files, request);
    expect(actions).toHaveLength(1);
    const text = applied(actions[0], document);
    const workspace = new Workspace().write(MODULES).write(files).write({ [path]: text });
    const diagnostics = await workspace.validate(path);
    const edited = workspace.services.shared.workspace.LangiumDocuments.getDocument(document.uri)!;

    expect(diagnostics.map(describeDiagnostic)).toEqual([]);
    expect(linksOf(edited)).toContain(LINKED_WRITER);

    return text;
}

describe('given a run without the memory model, the action appends the writer', () => {
    test('to a list on one line', async () => {
        // given
        const text = module('run', [problem(), algorithm("        document := ['metrics-per-iteration' {}];")]);

        // when
        const edited = await editedText('run.ol', { 'run.ol': text }, { at: 'document' });

        // then
        expect(edited).toBe(text.replace(METRICS, METRICS_AND_MEMORY_MODEL));
    });

    test('to an empty list', async () => {
        // given
        const text = module('run', [problem(), algorithm('        document := [];')]);

        // when
        const edited = await editedText('run.ol', { 'run.ol': text }, { at: 'document' });

        // then
        expect(edited).toBe(text.replace('document := [];', "document := ['memory-model' {}];"));
    });

    test('to a list over several lines, on a new line with the indentation of the last entry', async () => {
        // given
        const list = "\t\tdocument := [\n\t\t\t'metrics-per-iteration' {},\n"
                     + "\t\t\t'candidates-per-iteration' {}\n\t\t];";
        const text = module('run', [problem(), algorithm(list)]);

        // when
        const edited = await editedText('run.ol', { 'run.ol': text }, { at: 'document' });

        // then
        expect(edited).toBe(text.replace("'candidates-per-iteration' {}\n",
                                         "'candidates-per-iteration' {},\n\t\t\t'memory-model' {}\n"));
    });

    test('to a list whose last entry has a line comment, after the comment', async () => {
        // given
        const list = "        document := [\n            'metrics-per-iteration' {} // the metrics\n        ];";
        const text = module('run', [problem(), algorithm(list)]);

        // when
        const edited = await editedText('run.ol', { 'run.ol': text }, { at: 'document' });

        // then
        expect(edited).toBe(text.replace("'metrics-per-iteration' {} // the metrics\n",
                                         "'metrics-per-iteration' {}, // the metrics\n"
                                         + "            'memory-model' {}\n"));
    });

    test('to a list whose last entry has a block comment that ends on a later line, after the comment', async () => {
        // given
        const list = "        document := [\n            'metrics-per-iteration' {} /* the metrics\n"
                     + '               of each iteration */\n        ];';
        const text = module('run', [problem(), algorithm(list)]);

        // when
        const edited = await editedText('run.ol', { 'run.ol': text }, { at: 'document' });

        // then
        expect(edited).toBe(text.replace("'metrics-per-iteration' {} /* the metrics\n"
                                         + '               of each iteration */\n',
                                         "'metrics-per-iteration' {}, /* the metrics\n"
                                         + '               of each iteration */\n'
                                         + "            'memory-model' {}\n"));
    });

    test('to a list whose last entry has a block comment on its line, after the comment', async () => {
        // given
        const list = "        document := [\n            'metrics-per-iteration' {} /* the metrics */\n        ];";
        const text = module('run', [problem(), algorithm(list)]);

        // when
        const edited = await editedText('run.ol', { 'run.ol': text }, { at: 'document' });

        // then
        expect(edited).toBe(text.replace("'metrics-per-iteration' {} /* the metrics */\n",
                                         "'metrics-per-iteration' {}, /* the metrics */\n"
                                         + "            'memory-model' {}\n"));
    });

    test('to an empty list over several lines, on a line of its own one level deeper than the bracket', async () => {
        // given
        const text = module('run', [problem(), algorithm('        document := [\n        ];')]);

        // when
        const edited = await editedText('run.ol', { 'run.ol': text }, { at: 'document' });

        // then
        expect(edited).toBe(text.replace('document := [\n        ];',
                                         "document := [\n            'memory-model' {}\n        ];"));
    });

    test('to a list over several lines in a file with CRLF line breaks, with CRLF', async () => {
        // given
        const list = "        document := [\n            'metrics-per-iteration' {},\n"
                     + "            'candidates-per-iteration' {}\n        ];";
        const text = module('run', [problem(), algorithm(list)]).replaceAll('\n', '\r\n');

        // when
        const edited = await editedText('run.ol', { 'run.ol': text }, { at: 'document' });

        // then
        expect(edited).toBe(text.replace("'candidates-per-iteration' {}\r\n",
                                         "'candidates-per-iteration' {},\r\n            'memory-model' {}\r\n"));
    });

    test('to a list whose last entry has a line comment in a file with CRLF line breaks, after the comment',
         async () => {
             // given
             const list = "        document := [\n            'metrics-per-iteration' {} // the metrics\n        ];";
             const text = module('run', [problem(), algorithm(list)]).replaceAll('\n', '\r\n');

             // when
             const edited = await editedText('run.ol', { 'run.ol': text }, { at: 'document' });

             // then
             expect(edited).toBe(text.replace("'metrics-per-iteration' {} // the metrics\r\n",
                                              "'metrics-per-iteration' {}, // the metrics\r\n"
                                              + "            'memory-model' {}\r\n"));
         });

    test('to the list of the problem in the file, if the algorithm has none', async () => {
        // given
        const text = module('run', [problem("        document := ['metrics-per-iteration' {}];"), algorithm()]);

        // when
        const edited = await editedText('run.ol', { 'run.ol': text }, { at: 'document' });

        // then
        expect(edited).toBe(text.replace(METRICS, METRICS_AND_MEMORY_MODEL));
    });

    test('to the list under the range, if both have one', async () => {
        // given
        const text = module('run', [problem("        document := ['metrics-per-iteration' {}];"),
                                    algorithm("        document := ['candidates-per-iteration' {}];")]);

        // when
        const edited = await editedText('run.ol', { 'run.ol': text }, { at: "document := ['candidates" });

        // then
        expect(edited).toBe(text.replace("['candidates-per-iteration' {}]",
                                         "['candidates-per-iteration' {}, 'memory-model' {}]"));
    });

    test('to the list of the problem in the file, if the range is on no list', async () => {
        // given
        const text = module('run', [problem("        document := ['metrics-per-iteration' {}];"),
                                    algorithm("        document := ['candidates-per-iteration' {}];")]);

        // when
        const edited = await editedText('run.ol', { 'run.ol': text }, { at: "'comparator'", trigger: 'invoked' });

        // then
        expect(edited).toBe(text.replace(METRICS, METRICS_AND_MEMORY_MODEL));
    });

    test('to the list of the algorithm, if the problem is in another file', async () => {
        // given
        const text = module('run', [algorithm("        document := ['candidates-per-iteration' {}];")],
                            IMPORTS_WITH_PROBLEMS);
        const files = { ...problemsFile("        document := ['metrics-per-iteration' {}];"), 'run.ol': text };

        // when
        const edited = await editedText('run.ol', files, { at: 'document' });

        // then
        expect(edited).toBe(text.replace("['candidates-per-iteration' {}]",
                                         "['candidates-per-iteration' {}, 'memory-model' {}]"));
    });
});

describe('given a run without a list in the file, the action adds one', () => {
    test('before the closing brace of the problem in the file', async () => {
        // given
        const text = module('run', [problem(), algorithm()]);

        // when
        const edited = await editedText('run.ol', { 'run.ol': text }, { at: 'specify' });

        // then
        expect(edited).toBe(text.replace("minimise data 'y'\n    }",
                                         "minimise data 'y'\n        document := ['memory-model' {}];\n    }"));
    });

    test('before the closing brace of the algorithm, if the problem is in another file', async () => {
        // given
        const text = module('run', [algorithm()], IMPORTS_WITH_PROBLEMS);
        const files = { ...problemsFile(), 'run.ol': text };

        // when
        const edited = await editedText('run.ol', files, { at: 'configure' });

        // then
        expect(edited).toBe(text.replace(END_OF_ALGORITHM, END_OF_ALGORITHM_WITH_LIST));
    });

    test('with the indentation of the block in tabs', async () => {
        // given
        const text = module('run', [algorithm().replaceAll('        ', '\t\t').replace('    }', '\t}')],
                            IMPORTS_WITH_PROBLEMS);
        const files = { ...problemsFile(), 'run.ol': text };

        // when
        const edited = await editedText('run.ol', files, { at: 'configure' });

        // then
        expect(edited).toBe(text.replace("10; } ];\n\t}", "10; } ];\n\t\tdocument := ['memory-model' {}];\n\t}"));
    });

    test('directly before the closing brace of a block on one line', async () => {
        // given
        const oneLine = `    configure 'search' for 'sphere' { ${ATTRIBUTES.replaceAll(/\s*\n\s*/g, ' ').trim()} }`;
        const text = module('run', [oneLine], IMPORTS_WITH_PROBLEMS);
        const files = { ...problemsFile(), 'run.ol': text };

        // when
        const edited = await editedText('run.ol', files, { at: 'configure' });

        // then
        expect(edited).toBe(text.replace('10; } ]; }', "10; } ]; document := ['memory-model' {}]; }"));
    });

    test("in the algorithm, not in the problem of the module that the algorithm does not configure", async () => {
        // given
        const local = problem("        document := ['metrics-per-iteration' {}];", 'local');
        const text = module('run', [local, algorithm()], IMPORTS_WITH_PROBLEMS);
        const files = { ...problemsFile(), 'run.ol': text };

        // when
        const edited = await editedText('run.ol', files, { at: 'configure' });

        // then
        expect(edited).toBe(text.replace(END_OF_ALGORITHM, END_OF_ALGORITHM_WITH_LIST));
    });
});

describe('given a run with the memory model or with an entry that is not known, there is no action', () => {
    test.each([
        ['in the list of the problem in another file', "        document := ['memory-model' {}];", ''],
        ['as a constant in the list of the problem in another file', "    document := ['shared-memory-model'];", ''],
        ['in the list of the algorithm', '', "        document := ['memory-model' { steps := true; }];"],
        ['as a constant in the list of the algorithm', '', "        document := ['shared-memory-model'];"],
        ['only known during the run', '', "        document := ['writer-of-the-run'()];"],
        ['linked to nothing', '', "        document := ['missing'];"]
    ])('%s', async (_, problemDocumentation, algorithmDocumentation) => {
        // given
        const text = module('run', [algorithm(algorithmDocumentation)], IMPORTS_WITH_PROBLEMS);
        const files = { ...problemsFile(problemDocumentation), 'run.ol': text };

        // when
        const { actions } = await actionsOf('run.ol', files, { at: 'configure', trigger: 'invoked' });

        // then
        expect(actions).toEqual([]);
    });

    test('in the list of the problem of the module that the algorithm does not configure, there is an action',
         async () => {
             // given
             const local = problem("        document := ['memory-model' {}];", 'local');
             const text = module('run', [local, algorithm()], IMPORTS_WITH_PROBLEMS);
             const files = { ...problemsFile(), 'run.ol': text };

             // when
             const { actions } = await actionsOf('run.ol', files, { at: 'configure' });

             // then
             expect(actions).toHaveLength(1);
         });
});

describe('given a file in which the action cannot be offered, there is no action', () => {
    test('a module with only a problem', async () => {
        // given
        const files = problemsFile();

        // when
        const { actions } = await actionsOf('problems.ol', files, { at: 'specify', trigger: 'invoked' });

        // then
        expect(actions).toEqual([]);
    });

    test("a module in which 'memory-model' does not link to the type of EvoAl", async () => {
        // given
        const imports = `${IMPORTS}\nimport "definitions" from 'de.x.other';`;
        const text = module('run', [problem(), algorithm()], imports);

        // when
        const { actions } = await actionsOf('run.ol', { 'run.ol': text }, { at: 'configure', trigger: 'invoked' });

        // then
        expect(actions).toEqual([]);
    });

    test('a module with a syntax error', async () => {
        // given
        const text = module('run', [problem(), algorithm("        'mutation' := ;")]);

        // when
        const { actions } = await actionsOf('run.ol', { 'run.ol': text }, { at: 'configure', trigger: 'invoked' });

        // then
        expect(actions).toEqual([]);
    });

    test('a module in a jar', async () => {
        // given
        const workspace = new Workspace().write(MODULES);
        const { LangiumDocumentFactory, LangiumDocuments, DocumentBuilder } = workspace.services.shared.workspace;
        const text = module('run', [problem(), algorithm()]);
        const uri = URI.from({ scheme: JAR_SCHEME, path: '/core.jar!run.ol' });
        const document = LangiumDocumentFactory.fromString(text, uri);
        LangiumDocuments.addDocument(document);
        await DocumentBuilder.build([document]);

        // when
        const actions = await actionsOfDocument(workspace, document, text, { at: 'configure', trigger: 'invoked' });

        // then
        expect(actions).toEqual([]);
    });

    test.each([
        ['de/x/types.dl', 'module'],
        ['data.ddl', 'module'],
        ['run.generator', 'module'],
        ['run.mll', 'module']
    ])('the file %s', async (path, at) => {
        // given
        const texts: Record<string, string> = {
            'run.generator': "module 'run' { }",
            'run.mll': "module 'run' { }"
        };
        const files = { ...MODULES, ...texts };

        // when
        const { actions } = await actionsOf(path, files, { at, trigger: 'invoked' });

        // then
        expect(actions).toEqual([]);
    });
});

describe('given a request for other kinds', () => {
    test.each(['quickfix', 'source.organizeImports', 'refactor.extract'])('%s gets no action', async kind => {
        // given
        const text = module('run', [problem(), algorithm()]);

        // when
        const { actions } = await actionsOf('run.ol', { 'run.ol': text }, { at: 'configure', only: [kind] });

        // then
        expect(actions).toEqual([]);
    });

    test.each(['refactor', 'refactor.rewrite', ADD_MEMORY_MODEL_KIND])('%s gets the action', async kind => {
        // given
        const text = module('run', [problem(), algorithm()]);

        // when
        const { actions } = await actionsOf('run.ol', { 'run.ol': text }, { at: 'configure', only: [kind] });

        // then
        expect(actions).toHaveLength(1);
    });
});

describe('given the places in the file', () => {
    const withLists = module('run', [problem("        document := ['metrics-per-iteration' {}];"),
                                     algorithm("        document := ['candidates-per-iteration' {}];")]);
    const withoutLists = module('run', [problem(), algorithm()]);

    test.each([
        ['on the list of the problem', withLists, "document := ['metrics"],
        ['on the list of the algorithm', withLists, "document := ['candidates"],
        ['on the first line of the algorithm without a list', withoutLists, "'search' for"],
        ['on the first line of the problem without a list', withoutLists, 'specify']
    ])('an automatic request %s gets the action', async (_, text, at) => {
        // when
        const automatic = await actionsOf('run.ol', { 'run.ol': text }, { at });
        const unknown = await actionsOf('run.ol', { 'run.ol': text }, { at, trigger: 'unknown' });

        // then
        expect(automatic.actions).toHaveLength(1);
        expect(unknown.actions).toHaveLength(1);
    });

    test.each([
        ['on an attribute of the algorithm', withLists, "'comparator'"],
        ['on the first line of the algorithm with a list', withLists, "'search' for"],
        ['on the goal of the problem', withoutLists, 'minimise'],
        ['on an import', withoutLists, 'import']
    ])('an automatic request %s gets no action', async (_, text, at) => {
        // when
        const { actions } = await actionsOf('run.ol', { 'run.ol': text }, { at });

        // then
        expect(actions).toEqual([]);
    });

    test.each([
        ['on an attribute of the algorithm', "'comparator'"],
        ['on the goal of the problem', 'minimise'],
        ['on the closing brace of the algorithm', '    }\n}']
    ])('an invoked request %s gets the action', async (_, at) => {
        // when
        const { actions } = await actionsOf('run.ol', { 'run.ol': withLists }, { at, trigger: 'invoked' });

        // then
        expect(actions).toHaveLength(1);
    });

    test('an invoked request on an import gets no action', async () => {
        // when
        const { actions } = await actionsOf('run.ol', { 'run.ol': withLists }, { at: 'import', trigger: 'invoked' });

        // then
        expect(actions).toEqual([]);
    });
});

describe('given the action', () => {
    test('it has its kind and title and edits only the file', async () => {
        // given
        const text = module('run', [problem(), algorithm()]);

        // when
        const { actions, document } = await actionsOf('run.ol', { 'run.ol': text }, { at: 'configure' });

        // then
        expect(actions).toHaveLength(1);
        expect(actions[0].kind).toBe('refactor.rewrite.evoal.memory-model');
        expect(actions[0].title).toBe("Add the 'memory-model' writer");
        expect(Object.keys(actions[0].edit?.changes ?? {})).toEqual([document.uri.toString()]);
    });

    test('the language server announces its kind', async () => {
        // given
        const workspace = new Workspace();

        // when
        const result = await workspace.services.shared.lsp.LanguageServer.initialize({
            processId: null,
            rootUri: null,
            capabilities: {}
        });

        // then
        expect(result.capabilities.codeActionProvider).toEqual({ codeActionKinds: [ADD_MEMORY_MODEL_KIND] });
    });
});
