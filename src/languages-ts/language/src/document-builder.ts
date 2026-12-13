import {
    Cancellation,
    DefaultDocumentBuilder,
    DocumentState,
    interruptAndCheck,
    UriUtils,
    type BuildOptions,
    type LangiumDocument,
    type URI
} from 'langium';

import type { DefinitionSource } from './definition-source.js';
import type { ImportedModules } from './imports.js';
import type { EvoalSharedServices } from './services.js';

/**
 * Builds the documents together with the files that they import, also when an import is added
 *   to a document in an editor. A document whose imports name other files than in its last build is
 *   linked again, e.g. when a file that shadows an imported one is created or an imported file is
 *   deleted. The imports are searched again only when a DSL file or a folder is created or deleted.
 *   A document is checked again when a file changes that it imports directly or through other files,
 *   since its checks read over the files, e.g. the boundaries of the data of an imported problem.
 */
export class EvoalDocumentBuilder extends DefaultDocumentBuilder {
    private readonly importedModules: ImportedModules;

    constructor(services: EvoalSharedServices) {
        super(services);

        this.importedModules = services.imports.ImportedModules;
        this.onUpdate((_changed, deleted) => this.importedModules.forget(deleted));
    }

    /**
     * Prepares the build, parses the documents, loads the files that they import and then builds
     *   all of them.
     *
     * Langium's `buildDocuments` runs each phase on a fixed list of documents, and the imports of
     *   a document are only known once it is parsed. So the documents are parsed here, before
     *   Langium's phases, and the parsed documents of the imported files join the build. Each
     *   document is parsed once and its listeners of the phase `Parsed` are notified once, here.
     *   The listeners of the build phase `Parsed` are notified once by Langium, with all documents,
     *   since its parse phase finds every document parsed. A document of the build that is linked
     *   already and whose imports name other files now is reset at once, so that it is linked again
     *   even if the build is cancelled before its end.
     */
    protected override async buildDocuments(documents: LangiumDocument[],
                                            options: BuildOptions,
                                            cancelToken: Cancellation.CancellationToken): Promise<void> {
        this.prepareBuild(documents, options);
        await this.parse(documents, cancelToken);

        const loaded = await this.importedModules.load(documents, document => this.relink([document]), cancelToken);
        this.prepareBuild(loaded, options);
        await this.notifyParsed(loaded, cancelToken);

        await super.buildDocuments([...documents, ...loaded], options, cancelToken);
    }

    /**
     * @returns Whether the changes can make an import name another file: a DSL file or a folder that is
     *   not a document is created, or a DSL file or a folder that holds documents is deleted. Other
     *   files, e.g. a CSV file or the output of a run, are no DSL files, and an edited document
     *   names the same files. A file that an import found is always a document.
     */
    private async changesImportableFiles(changed: URI[], deleted: URI[]): Promise<boolean> {
        const deletesFiles = deleted.some(uri => this.serviceRegistry.hasServices(uri) || this.holdsDocuments(uri));
        if(deletesFiles) {
            return true;
        }

        const created = changed.filter(uri => !this.langiumDocuments.hasDocument(uri));
        for(const uri of created) {
            const createsFiles = this.serviceRegistry.hasServices(uri) || await this.isFolder(uri);
            if(createsFiles) {
                return true;
            }
        }

        return false;
    }

    /**
     * @returns Whether a document is at the URI or below it, e.g. a document in a deleted folder.
     */
    private holdsDocuments(uri: URI): boolean {
        return this.langiumDocuments.all
                                    .some(document => UriUtils.contains(uri, document.uri));
    }

    /**
     * @returns Whether the URI names a folder, `false` if it names nothing.
     */
    private async isFolder(uri: URI): Promise<boolean> {
        try {
            const stat = await this.fileSystemProvider.stat(uri);

            return stat.isDirectory;
        } catch {
            return false;
        }
    }

    /**
     * Notifies the listeners of the document phase `Parsed` of the documents.
     */
    private async notifyParsed(documents: LangiumDocument[],
                               cancelToken: Cancellation.CancellationToken): Promise<void> {
        for(const document of documents) {
            await this.notifyDocumentPhase(document, DocumentState.Parsed, cancelToken);
        }
    }

    /**
     * Parses the documents that are not parsed yet and notifies the listeners of the document
     *   phase `Parsed`, as Langium's parse phase does.
     */
    private async parse(documents: LangiumDocument[],
                        cancelToken: Cancellation.CancellationToken): Promise<void> {
        const unparsed = documents.filter(document => document.state < DocumentState.Parsed);
        for(const document of unparsed) {
            await interruptAndCheck(cancelToken);
            await this.langiumDocumentFactory.update(document, cancelToken);
            document.state = DocumentState.Parsed;
            await this.notifyDocumentPhase(document, DocumentState.Parsed, cancelToken);
        }
    }

    /**
     * Resets the checked documents whose imports lead to one of the files to the state before the
     *   checks, so that the next build checks them again. Their names keep their links: Langium links
     *   the documents again whose names link to a changed document.
     *
     * @param uris The URIs of files or folders.
     */
    private recheckImportersOf(uris: URI[]): void {
        this.importedModules.importersOf(uris)
                            .filter(document => document.state > DocumentState.IndexedReferences)
                            .forEach(document => this.resetToState(document, DocumentState.IndexedReferences));
    }

    /**
     * Resets the documents that are linked to the state before linking, so that their names are
     *   linked again in the next build.
     */
    private relink(documents: LangiumDocument[]): void {
        documents.filter(document => document.state > DocumentState.ComputedScopes)
                 .forEach(document => this.resetToState(document, DocumentState.ComputedScopes));
    }

    /**
     * Resets the documents whose imports name other files than in their last build to the state
     *   before linking, e.g. since a file that shadows an imported one was created. The documents that
     *   import them are checked again.
     *
     * @param deleted The URIs of the documents that are deleted. Their importers are reset, since
     *   the deleted documents are created again when their files are found.
     */
    private async relinkChangedImporters(deleted: URI[]): Promise<void> {
        const importers = await this.importedModules.findChangedImporters(deleted);
        this.relink(importers);

        const uris = importers.map(document => document.uri);
        this.recheckImportersOf(uris);
    }

    /**
     * Replaces the definition source and builds the documents again whose imports name other files
     *   now, e.g. after the settings of the search path changed or jars were added to the
     *   installation. The documents that imports created are deleted, unless they are open in an
     *   editor, so that their files are found and read again, e.g. from a replaced jar.
     *
     * @param source Where the files of imported modules come from from now on.
     */
    async replaceDefinitionSource(source: DefinitionSource | undefined,
                                  cancelToken = Cancellation.CancellationToken.None): Promise<void> {
        this.importedModules.replaceSource(source);
        const deleted = this.importedModules.createdDocuments()
                                            .filter(uri => this.textDocuments?.get(uri) === undefined);
        await this.relinkChangedImporters(deleted);
        await super.update([], deleted, cancelToken);
    }

    /**
     * Updates the changed and deleted documents and builds them again, as Langium's `update` does.
     *   If a DSL file or a folder is created or deleted, the imports of all documents can name other
     *   files, e.g. a created file shadows a file of a jar. Langium relinks only the documents with a
     *   name that links to a changed document, so the documents whose imports name other files are
     *   reset to the state before linking first. The documents whose imports lead to a changed or
     *   deleted document are checked again.
     */
    override async update(changed: URI[],
                          deleted: URI[],
                          cancelToken = Cancellation.CancellationToken.None): Promise<void> {
        const changesFiles = await this.changesImportableFiles(changed, deleted);
        if(changesFiles) {
            await this.relinkChangedImporters(deleted);
        }

        this.recheckImportersOf([...changed, ...deleted]);
        await super.update(changed, deleted, cancelToken);
    }
}
