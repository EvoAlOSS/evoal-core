import {
    AstUtils,
    Cancellation,
    interruptAndCheck,
    MultiMap,
    URI,
    UriUtils,
    type LangiumDocument,
    type LangiumDocumentFactory,
    type LangiumDocuments,
    type LangiumSharedCoreServices
} from 'langium';

import type { DefinitionFile, DefinitionSource } from './definition-source.js';
import { isModule, type Import } from './generated/ast.js';

/**
 * The extension of the files that an import names, by the language of the import, e.g. `dl` for
 *   `import "definitions" from …`. Only these three languages can be imported. The names of the
 *   import languages are those that the runtime modules of Xtext bind as `ImportLanguage`. Langium
 *   does not know them: its `LanguageMetaData` has the language ids of the editor, e.g.
 *   `evoal-definition-language`, and the service registry finds services by URI, so neither gives
 *   the extension of an import language.
 */
export const IMPORT_EXTENSIONS: ReadonlyMap<string, string> = new Map([
    ['definitions', 'dl'],
    ['data', 'ddl'],
    ['optimisation', 'ol']
]);

/**
 * @returns The path of the file that the import names, e.g. `de/evoal/core/math.dl` for
 *   `import "definitions" from 'de.evoal.core.math';`, or `undefined` if the language of the import
 *   is unknown.
 */
export function pathOf(importStatement: Import): string | undefined {
    if(!importStatement.importedNamespace) {
        return undefined;
    }

    return pathOfModule(importStatement.importedNamespace, importStatement.language);
}

/**
 * @param name The name of a module, e.g. `de.evoal.core.math`.
 * @param language The language of an import of the module, one of the keys of {@link IMPORT_EXTENSIONS}.
 * @returns The path of the module's file, e.g. `de/evoal/core/math.dl`, or `undefined` if the language is
 *   unknown.
 */
export function pathOfModule(name: string): string;
export function pathOfModule(name: string, language: string): string | undefined;
export function pathOfModule(name: string, language = 'definitions'): string | undefined {
    const extension = IMPORT_EXTENSIONS.get(language);
    if(extension === undefined) {
        return undefined;
    }

    const folders = name.replaceAll('.', '/');

    return `${folders}.${extension}`;
}

/**
 * A document with the documents that its imports lead to.
 */
export interface DocumentsOfImports {
    readonly documents: readonly LangiumDocument[];

    /** Whether the file of every import was found. */
    readonly isComplete: boolean;
}

/**
 * The modules that the documents import. Before the documents are linked, it loads the files of
 *   their imports from the definition source, and those of the imports of these files.
 *
 * As at run time, every file of an import chain finds its imports with the search path of the
 *   document that started the chain, e.g. the problem that imports a module from a jar. A document
 *   has one set of links per URI, so a file that two documents with different search paths import,
 *   e.g. from two workspace folders, finds its imports with the search path of the first of them.
 */
export class ImportedModules {
    /**
     * The URI of the document that started the import chain, by the URI of each document that an
     *   import created. A document that no import created started its own chain.
     */
    private readonly chainStarts = new Map<string, URI>();
    private readonly documentFactory: LangiumDocumentFactory;
    private readonly documents: LangiumDocuments;

    /**
     * The URI of the file of each path, by the URI of the importing document, as the source found
     *   it the last time. Where the source looks depends on the document that started the import
     *   chain, so two documents can find different files for the same path.
     */
    private readonly found = new Map<string, Map<string, URI>>();

    /**
     * @param services The shared services.
     * @param source Where the files of imported modules come from. Without a source, no import
     *   is found.
     */
    constructor(services: LangiumSharedCoreServices, private source: DefinitionSource | undefined) {
        this.documents = services.workspace.LangiumDocuments;
        this.documentFactory = services.workspace.LangiumDocumentFactory;
    }

    /**
     * @returns The URI of the document that started the import chain of the document, the
     *   document's own URI if no import created it.
     */
    private chainStartOf(document: LangiumDocument): URI {
        const key = document.uri.toString();

        return this.chainStarts.get(key) ?? document.uri;
    }

    /**
     * @returns The URIs of the documents that imports created, e.g. of the files in jars.
     */
    createdDocuments(): URI[] {
        return this.documents.all
                             .filter(document => this.chainStarts.has(document.uri.toString()))
                             .map(document => document.uri)
                             .toArray();
    }

    /**
     * @returns The document of the file that the import names, or `undefined` if it was not found.
     */
    documentOf(importStatement: Import): LangiumDocument | undefined {
        const path = pathOf(importStatement);
        if(path === undefined) {
            return undefined;
        }

        const importer = AstUtils.getDocument(importStatement);
        const importerKey = importer.uri.toString();
        const foundByImporter = this.found.get(importerKey);
        const uri = foundByImporter?.get(path);

        return uri === undefined ? undefined : this.documents.getDocument(uri);
    }

    /**
     * Finds the files of the imports of every document again, without loading them, e.g. after a
     *   file was created or deleted.
     *
     * @param deleted The URIs of the documents that are deleted. An import whose file is one of them
     *   names another file, even if the source finds the same file again, since its document has to
     *   be created again.
     * @returns The documents whose imports name other files than in their last build.
     */
    async findChangedImporters(deleted: URI[] = []): Promise<LangiumDocument[]> {
        const deletedKeys = new Set(deleted.map(uri => uri.toString()));
        const importers = this.documents.all
                                        .filter(document => this.hasFoundImportsOf(document))
                                        .filter(document => !deletedKeys.has(document.uri.toString()))
                                        .toArray();
        const changed: LangiumDocument[] = [];
        for(const importer of importers) {
            const findsOtherFiles = await this.findsOtherFiles(importer, deletedKeys);
            if(findsOtherFiles) {
                changed.push(importer);
            }
        }

        return changed;
    }

    /**
     * Forgets what was found for the deleted documents and which import chain they belong to.
     *
     * @param deleted The URIs of the deleted documents.
     */
    forget(deleted: URI[]): void {
        for(const uri of deleted) {
            const key = uri.toString();
            this.found.delete(key);
            this.chainStarts.delete(key);
        }
    }

    /**
     * Finds the documents whose imports lead to one of the files, directly or through the imports of
     *   other documents, e.g. the optimisation that imports a problem, for the file of the data that
     *   the problem imports.
     *
     * @param uris The URIs of files, or of folders for all files below them.
     * @returns The documents that import, without those that are only imported.
     */
    importersOf(uris: URI[]): LangiumDocument[] {
        const importers = new MultiMap<string, string>();
        for(const [importer, files] of this.found) {
            files.forEach(file => importers.add(file.toString(), importer));
        }

        const pending = [...importers.keys()].filter(file => {
            const fileUri = URI.parse(file);

            return uris.some(uri => UriUtils.contains(uri, fileUri));
        });
        const affected = new Set<string>();
        for(let file = pending.pop(); file !== undefined; file = pending.pop()) {
            const added = importers.get(file).filter(importer => !affected.has(importer));
            added.forEach(importer => affected.add(importer));
            pending.push(...added);
        }

        return this.documents.all
                             .filter(document => affected.has(document.uri.toString()))
                             .toArray();
    }

    /**
     * Loads the files that the documents import, and those that these files import, unless their
     *   documents exist already. The documents have to be parsed. The documents of the loaded files
     *   are parsed.
     *
     * @param onChanged Called for each document whose imports name other files than in its last
     *   build, e.g. since a file that shadows another one was created. Its names have to be linked
     *   again. It is called before the build can be cancelled again, since the next build compares
     *   with the files found now and does not report the change again.
     * @returns The documents of the loaded files.
     */
    async load(documents: LangiumDocument[],
               onChanged: (document: LangiumDocument) => void,
               cancelToken = Cancellation.CancellationToken.None): Promise<LangiumDocument[]> {
        const loaded: LangiumDocument[] = [];
        const pending = [...documents];
        for(let document = pending.pop(); document !== undefined; document = pending.pop()) {
            await interruptAndCheck(cancelToken);

            const importerKey = document.uri.toString();
            const before = this.found.get(importerKey);
            const imported = await this.loadImportsOf(document);
            const after = this.found.get(importerKey);
            const isChanged = before !== undefined && !isSameFiles(before, after);
            if(isChanged) {
                onChanged(document);
            }

            loaded.push(...imported);
            pending.push(...imported);
        }

        return loaded;
    }

    /**
     * @param deletedKeys The URIs of the deleted documents, as strings.
     * @returns Whether the source finds other files for the imports of the document than in its
     *   last build, or one of them is deleted.
     */
    private async findsOtherFiles(document: LangiumDocument, deletedKeys: ReadonlySet<string>): Promise<boolean> {
        const importerKey = document.uri.toString();
        const foundByImporter = this.found.get(importerKey);
        const chainStart = this.chainStartOf(document);
        for(const path of importPathsOf(document)) {
            const file = await this.source?.find(path, chainStart);
            const before = foundByImporter?.get(path)?.toString();
            const isOtherFile = file?.uri.toString() !== before;
            const isDeleted = before !== undefined && deletedKeys.has(before);
            if(isOtherFile || isDeleted) {
                return true;
            }
        }

        return false;
    }

    /**
     * @returns Whether the files of the document's imports were searched in a build.
     */
    private hasFoundImportsOf(document: LangiumDocument): boolean {
        const importerKey = document.uri.toString();

        return this.found.has(importerKey);
    }

    /**
     * Finds the file of the path for the document that started the import chain and creates its
     *   document, unless it exists. The created document belongs to the same chain. A file whose
     *   text cannot be read counts as not found.
     *
     * @returns The created document.
     */
    private async loadFile(path: string,
                           chainStart: URI,
                           foundByImporter: Map<string, URI>): Promise<LangiumDocument | undefined> {
        const file = await this.source?.find(path, chainStart);
        if(file === undefined) {
            return undefined;
        }

        if(this.documents.hasDocument(file.uri)) {
            foundByImporter.set(path, file.uri);

            return undefined;
        }

        const text = await textOf(file);
        if(text === undefined) {
            return undefined;
        }

        foundByImporter.set(path, file.uri);
        const fileKey = file.uri.toString();
        this.chainStarts.set(fileKey, chainStart);
        const document = this.documentFactory.fromString(text, file.uri);
        this.documents.addDocument(document);

        return document;
    }

    /**
     * Finds the files that the document imports, again, and creates the documents that do not
     *   exist yet.
     *
     * @returns The created documents.
     */
    private async loadImportsOf(document: LangiumDocument): Promise<LangiumDocument[]> {
        const foundByImporter = new Map<string, URI>();
        const importerKey = document.uri.toString();
        this.found.set(importerKey, foundByImporter);

        const chainStart = this.chainStartOf(document);
        const loaded: LangiumDocument[] = [];
        for(const path of importPathsOf(document)) {
            const imported = await this.loadFile(path, chainStart, foundByImporter);
            if(imported !== undefined) {
                loaded.push(imported);
            }
        }

        return loaded;
    }

    /**
     * Replaces the source of the files, e.g. after the settings of the search path changed or jars
     *   were added to the installation. The documents are not built again: the document builder's
     *   `replaceDefinitionSource` does this.
     *
     * @param source Where the files of imported modules come from from now on. Without a source, no
     *   import is found.
     */
    replaceSource(source: DefinitionSource | undefined): void {
        this.source = source;
    }

    /**
     * @returns The document and the documents that its imports lead to, directly or through the imports of other
     *   documents.
     */
    withImportedDocuments(document: LangiumDocument): DocumentsOfImports {
        const documents = new Set([document]);
        let isComplete = true;
        // a set visits the documents that are added on the way
        for(const importer of documents) {
            for(const importStatement of importsOf(importer)) {
                const imported = this.documentOf(importStatement);
                if(imported === undefined) {
                    isComplete = false;
                } else {
                    documents.add(imported);
                }
            }
        }

        return { documents: [...documents], isComplete };
    }
}

/**
 * @returns The paths of the files that the document imports, each once, without the imports of an
 *   unknown language.
 */
function importPathsOf(document: LangiumDocument): Set<string> {
    const paths = importsOf(document).map(pathOf)
                                     .filter(path => path !== undefined);

    return new Set(paths);
}

/**
 * @returns The imports of the document's module.
 */
export function importsOf(document: LangiumDocument): Import[] {
    const root = document.parseResult.value;

    return isModule(root) ? root.imports : [];
}

/**
 * @returns Whether both name the same file for each path.
 */
function isSameFiles(first: Map<string, URI>, second: Map<string, URI> | undefined): boolean {
    if(second === undefined || first.size !== second.size) {
        return false;
    }

    return [...first].every(([path, uri]) => second.get(path)?.toString() === uri.toString());
}

/**
 * @returns The text of the file, or `undefined` if it cannot be read, e.g. because the file was
 *   deleted after it was found.
 */
async function textOf(file: DefinitionFile): Promise<string | undefined> {
    try {
        return await file.text();
    } catch {
        return undefined;
    }
}
