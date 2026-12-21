import {
    AstUtils,
    Cancellation,
    DocumentState,
    isOperationCancelled,
    TextDocument,
    type AstNode,
    type LangiumDocument,
    type Reference
} from 'langium';
import { beforeEach, describe, expect, test } from 'vitest';

import type { DefinitionFile, DefinitionSource } from '../src/definition-source.js';
import { isMachineLearningModule, type DefinitionModule } from '../src/generated/ast.js';
import { linksOf, uriOf, Workspace } from './workspace.js';

/** The file that the opened file imports, and another one that an edit imports. */
const MODULES = {
    'de/x/m.dl': "module 'de.x.m' { type 'M' {} }",
    'de/x/p.dl': "module 'de.x.p' { type 'P' {} }"
};

/** The path of the file that is opened in the editor. */
const OPENED = 'test/opened.dl';

/**
 * @returns The path of the document's file, e.g. `/de/x/m.dl`.
 */
function pathOf(document: LangiumDocument): string {
    return document.uri.path;
}

/**
 * @returns The paths of the files of the nodes that the names of the document link to, e.g.
 *   `/de/x/m.dl`, in the order of the names.
 */
function targetPathsOf(document: LangiumDocument): string[] {
    return (document.references as Reference[]).map(reference => reference.ref)
                                               .filter(target => target !== undefined)
                                               .map(target => pathOf(AstUtils.getDocument(target)));
}

describe('given a document that imports a file', () => {
    let workspace: Workspace;
    let parsedDocuments: string[];
    let parsedBuilds: string[][];

    beforeEach(() => {
        workspace = new Workspace().write(MODULES)
                                   .write({ [OPENED]: "import \"definitions\" from 'de.x.m'; module 'test' {}" });
        parsedDocuments = [];
        parsedBuilds = [];

        const builder = workspace.services.shared.workspace.DocumentBuilder;
        builder.onDocumentPhase(DocumentState.Parsed, document => {
            const path = pathOf(document);
            parsedDocuments.push(path);
        });
        builder.onBuildPhase(DocumentState.Parsed, documents => {
            const paths = documents.map(pathOf);
            parsedBuilds.push(paths);
        });
    });

    test('each document is parsed once and the listeners of the phase Parsed are notified once', async () => {
        // given
        const opened = uriOf(OPENED);

        // when
        await workspace.services.shared.workspace.DocumentBuilder.update([opened], []);

        // then
        expect(parsedDocuments).toEqual(['/test/opened.dl', '/de/x/m.dl']);
        expect(parsedBuilds).toEqual([['/test/opened.dl', '/de/x/m.dl']]);
    });

    test('an import that an edit adds is loaded before linking and parsed once', async () => {
        // given
        await workspace.update(OPENED);
        parsedDocuments.length = 0;
        parsedBuilds.length = 0;
        const edited = "import \"definitions\" from 'de.x.p'; module 'test' { type 'T' extends 'P' {} }";
        workspace.write({ [OPENED]: edited });

        // when
        const document = await workspace.update(OPENED);

        // then
        expect(linksOf(document)).toEqual(["'P' -> ClassDefinition de.x.p.P"]);
        expect(parsedDocuments).toEqual(['/test/opened.dl', '/de/x/p.dl']);
        expect(parsedBuilds).toEqual([['/test/opened.dl', '/de/x/p.dl']]);
    });
});

describe('given a built document that imports a file, without names that link to it', () => {
    let workspace: Workspace;

    beforeEach(async () => {
        workspace = new Workspace().write(MODULES)
                                   .write({ [OPENED]: "import \"definitions\" from 'de.x.m'; module 'test' {}" });
        await workspace.update(OPENED);
        workspace.searchedPaths.length = 0;
    });

    test('a created file that is no DSL file does not search the imports again', async () => {
        // given
        const path = 'test/results.csv';
        workspace.write({ [path]: 'x;y' });
        const created = uriOf(path);

        // when
        await workspace.services.shared.workspace.DocumentBuilder.update([created], []);

        // then
        expect(workspace.searchedPaths).toEqual([]);
    });

    test('a deleted file that is no DSL file does not search the imports again', async () => {
        // given
        const path = 'test/results.csv';
        workspace.write({ [path]: 'x;y' });
        workspace.delete(path);
        const deleted = uriOf(path);

        // when
        await workspace.services.shared.workspace.DocumentBuilder.update([], [deleted]);

        // then
        expect(workspace.searchedPaths).toEqual([]);
    });

    test('a created DSL file searches the imports again', async () => {
        // given
        const path = 'test/other.dl';
        workspace.write({ [path]: "module 'other' {}" });
        const created = uriOf(path);

        // when
        await workspace.services.shared.workspace.DocumentBuilder.update([created], []);

        // then
        expect(workspace.searchedPaths).toEqual(['de/x/m.dl']);
    });

    test('a created folder searches the imports again', async () => {
        // given
        workspace.write({ 'lib/de/x/q.dl': "module 'de.x.q' {}" });
        const created = uriOf('lib');

        // when
        await workspace.services.shared.workspace.DocumentBuilder.update([created], []);

        // then
        expect(workspace.searchedPaths).toEqual(['de/x/m.dl']);
    });

    test('a deleted folder that holds the imported file searches the imports again', async () => {
        // given
        workspace.delete('de');
        const deleted = uriOf('de');

        // when
        await workspace.services.shared.workspace.DocumentBuilder.update([], [deleted]);

        // then
        expect(workspace.searchedPaths).toContain('de/x/m.dl');
    });
});

describe('given documents whose imports were found with a definition source', () => {
    let workspace: Workspace;

    /**
     * @returns Whether a document of the file at the path exists.
     */
    function hasDocument(path: string): boolean {
        const uri = uriOf(path);

        return workspace.services.shared.workspace.LangiumDocuments.hasDocument(uri);
    }

    /**
     * @returns The document of the file at the path.
     */
    function documentOf(path: string): LangiumDocument {
        const uri = uriOf(path);

        return workspace.services.shared.workspace.LangiumDocuments.getDocument(uri)!;
    }

    beforeEach(async () => {
        workspace = new Workspace().write({
            'de/x/m.dl': "module 'de.x.m' { type 'M' {} }",
            'other/de/x/m.dl': "module 'de.x.m' { type 'M' {} type 'N' {} }",
            [OPENED]: "import \"definitions\" from 'de.x.m'; module 'test' { type 'T' extends 'N' {} }",
            'test/unused.dl': "import \"definitions\" from 'de.x.m'; module 'unused' {}"
        });
        await workspace.update(OPENED);
        await workspace.update('test/unused.dl');
    });

    test('a new source that finds other files links the documents to them', async () => {
        // when
        await workspace.replaceDefinitionSource('other');

        // then
        expect(linksOf(documentOf(OPENED))).toEqual(["'N' -> ClassDefinition de.x.m.N"]);
        expect(documentOf('other/de/x/m.dl').state).toBe(DocumentState.Validated);
        expect(hasDocument('de/x/m.dl')).toBe(false);
    });

    test('a new source reads the files again that it finds again, e.g. in a replaced jar', async () => {
        // given
        workspace.write({ 'de/x/m.dl': "module 'de.x.m' { type 'N' {} }" });

        // when
        await workspace.replaceDefinitionSource('');

        // then
        expect(linksOf(documentOf(OPENED))).toEqual(["'N' -> ClassDefinition de.x.m.N"]);
    });

    test('a document without names that link to an imported file finds the file again', async () => {
        // given
        const imports = workspace.services.shared.imports.ImportedModules;

        // when
        await workspace.replaceDefinitionSource('other');

        // then
        const root = documentOf('test/unused.dl').parseResult.value as DefinitionModule;
        const imported = imports.documentOf(root.imports[0]);
        expect(imported?.uri.path).toBe('/other/de/x/m.dl');
    });

    test('a document that an import created and that is open in an editor is kept', async () => {
        // given
        const text = "module 'de.x.m' { type 'M' {} type 'N' {} }";
        const uri = uriOf('de/x/m.dl').toString();
        const textDocument = TextDocument.create(uri, 'evoal-definition-language', 1, text);
        workspace.services.shared.workspace.TextDocuments?.set(textDocument);

        // when
        await workspace.replaceDefinitionSource('other');

        // then
        expect(hasDocument('de/x/m.dl')).toBe(true);
        expect(hasDocument('other/de/x/m.dl')).toBe(true);
        expect(linksOf(documentOf(OPENED))).toEqual(["'N' -> ClassDefinition de.x.m.N"]);
    });

    test('a build that is cancelled after a document found other files relinks it in the next build', async () => {
        // given
        // a document whose names link, so that Langium does not link it again for an unresolved name
        const linked = 'test/linked.dl';
        const text = "import \"definitions\" from 'de.x.m'; module 'linked' { type 'L' extends 'M' {} }";
        workspace.write({ [linked]: text });
        const document = await workspace.update(linked);
        const linkedBefore = targetPathsOf(document);
        const builder = workspace.services.shared.workspace.DocumentBuilder;
        const other = workspace.sourceIn('other');
        const cancellation = new Cancellation.CancellationTokenSource();
        // the build is cancelled once the imports of the document are found, before the document of
        //   the found file
        const cancellingSource: DefinitionSource = {
            async find(path, importer): Promise<DefinitionFile | undefined> {
                const file = await other.find(path, importer);
                cancellation.cancel();

                return file;
            }
        };
        workspace.services.shared.imports.ImportedModules.replaceSource(cancellingSource);
        const cancelledBuild = builder.build([document], {}, cancellation.token);
        const failure: unknown = await cancelledBuild.catch((error: unknown) => error);

        // when
        await builder.update([], []);

        // then
        expect(isOperationCancelled(failure)).toBe(true);
        expect(linkedBefore).toEqual(['/de/x/m.dl']);
        expect(targetPathsOf(document)).toEqual(['/other/de/x/m.dl']);
    });

    test('a new source that does not find a file leaves its import unresolved', async () => {
        // when
        await workspace.replaceDefinitionSource('missing');

        // then
        expect(linksOf(documentOf(OPENED))).toEqual(["'N' -> (none)"]);
        expect(hasDocument('de/x/m.dl')).toBe(false);
    });
});

describe('given a document that imports a file through another one, without names that link to it', () => {
    const base = 'de/x/base.dl';
    const middle = 'de/x/middle.dl';
    const changedBase = "module 'de.x.base' { type 'B' { 'b' : integer; } }";
    let workspace: Workspace;

    /**
     * @returns The messages of the checks of the opened document.
     */
    function messages(): string[] {
        const uri = uriOf(OPENED);
        const document = workspace.services.shared.workspace.LangiumDocuments.getDocument(uri);

        return (document?.diagnostics ?? []).map(diagnostic => String(diagnostic.message));
    }

    beforeEach(async () => {
        workspace = new Workspace().write({
            [base]: "module 'de.x.base' { type 'B' {} }",
            [middle]: `
                import "definitions" from 'de.x.base';
                module 'de.x.middle' { type 'M' extends 'B' {} }`,
            [OPENED]: `
                import "definitions" from 'de.x.middle';
                module 'test.opened' { type 'T' { 'm' : instance 'M' := 'M' {}; } }`
        });
        await workspace.update(OPENED);
    });

    test('a change of the file checks the document again', async () => {
        // given
        const before = messages();
        workspace.write({ [base]: changedBase });

        // when
        await workspace.update(base);

        // then
        expect(before).toEqual([]);
        expect(messages()).toEqual(["The attribute 'b' of 'M' needs a value."]);
    });

    test('a created file that shadows the file checks the document again', async () => {
        // given
        const shadowing = workspace.sourceIn('other');
        const shadowed = workspace.sourceIn('');
        workspace.services.shared.imports.ImportedModules.replaceSource({
            async find(path, importer): Promise<DefinitionFile | undefined> {
                return await shadowing.find(path, importer) ?? await shadowed.find(path, importer);
            }
        });
        const path = `other/${base}`;
        workspace.write({ [path]: changedBase });
        const created = uriOf(path);

        // when
        await workspace.services.shared.workspace.DocumentBuilder.update([created], []);

        // then
        expect(messages()).toEqual(["The attribute 'b' of 'M' needs a value."]);
    });

    test('the importers of files that import each other are each found once', async () => {
        // given
        workspace.write({ [base]: "import \"definitions\" from 'de.x.middle'; module 'de.x.base' { type 'B' {} }" });
        await workspace.update(base);
        const imports = workspace.services.shared.imports.ImportedModules;
        const uri = uriOf(base);

        // when
        const importers = imports.importersOf([uri]);

        // then
        expect(importers.map(pathOf)).toEqual(['/test/opened.dl', '/de/x/middle.dl', '/de/x/base.dl']);
    });

    test('a change of a file that is not imported does not check the document again', async () => {
        // given
        const other = 'test/other.dl';
        workspace.write({ [other]: "module 'test.other' {}" });
        await workspace.update(other);
        const validated: string[] = [];
        const builder = workspace.services.shared.workspace.DocumentBuilder;
        builder.onDocumentPhase(DocumentState.Validated, document => {
            const path = pathOf(document);
            validated.push(path);
        });

        // when
        await workspace.update(other);

        // then
        expect(validated).toEqual(['/test/other.dl']);
    });
});

/** An MLL module without validation, preparation and goodness of fit. */
const TRAINING = `
    module 'test.training' {
        specify learning-task {
            input features 'x'
            output features 'y'
            learning from [ "data.csv" ]
            serialise to "model.pson"
        }
        specify model 'm' {}
        use cases
        end
    }`;

/**
 * @returns The sections of the MLL module that the root holds, e.g. `validation`, none if it is
 *   no MLL module.
 */
function sectionsOf(root: AstNode): string[] {
    if(!isMachineLearningModule(root)) {
        return [];
    }

    const sections = [
        root.validation === undefined ? undefined : `validation ${root.validation.name}`,
        root.preparation === undefined ? undefined : `preparation ${root.preparation.name}`,
        root.gof === undefined ? undefined : 'gof'
    ];

    return sections.filter(section => section !== undefined);
}

describe('given an MLL module without its optional sections', () => {
    const path = 'test/training.mll';
    let workspace: Workspace;

    beforeEach(() => {
        workspace = new Workspace().write({ [path]: TRAINING });
    });

    test('the sections exist when the listeners of the phase Parsed are notified', async () => {
        // given
        const sectionsWhenParsed: string[][] = [];
        const builder = workspace.services.shared.workspace.DocumentBuilder;
        builder.onDocumentPhase(DocumentState.Parsed, document => {
            const sections = sectionsOf(document.parseResult.value);
            sectionsWhenParsed.push(sections);
        });
        const uri = uriOf(path);

        // when
        await builder.update([uri], []);

        // then
        expect(sectionsWhenParsed).toEqual([['validation validation', 'preparation preparation', 'gof']]);
    });

    test('the sections exist in a document that is parsed, but not built', async () => {
        // given
        const uri = uriOf(path);

        // when
        const document = await workspace.services.shared.workspace.LangiumDocuments.getOrCreateDocument(uri);
        const sections = sectionsOf(document.parseResult.value);

        // then
        expect(document.state).toBe(DocumentState.Parsed);
        expect(sections).toEqual(['validation validation', 'preparation preparation', 'gof']);
    });
});
