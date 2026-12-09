import { DocumentState, type AstNode, type LangiumDocument } from 'langium';
import { beforeEach, describe, expect, test } from 'vitest';

import { isMachineLearningModule } from '../src/generated/ast.js';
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
