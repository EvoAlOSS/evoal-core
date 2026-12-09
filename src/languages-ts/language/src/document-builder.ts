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

import type { ImportedModules } from './imports.js';
import type { EvoalSharedServices } from './services.js';

/**
 * Builds the documents together with the files that they import, also when an import is added
 *   to a document in an editor. A document whose imports name other files than in its last build is
 *   linked again, e.g. when a file that shadows an imported one is created or an imported file is
 *   deleted. The imports are searched again only when a DSL file or a folder is created or deleted.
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
     *   already and whose imports name other files now is linked again.
     */
    protected override async buildDocuments(documents: LangiumDocument[],
                                            options: BuildOptions,
                                            cancelToken: Cancellation.CancellationToken): Promise<void> {
        this.prepareBuild(documents, options);
        await this.parse(documents, cancelToken);

        const imports = await this.importedModules.load(documents, cancelToken);
        this.relink(imports.changed);
        this.prepareBuild(imports.loaded, options);
        await this.notifyParsed(imports.loaded, cancelToken);

        await super.buildDocuments([...documents, ...imports.loaded], options, cancelToken);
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
     * Resets the documents that are linked to the state before linking, so that their names are
     *   linked again in the next build.
     */
    private relink(documents: LangiumDocument[]): void {
        documents.filter(document => document.state > DocumentState.ComputedScopes)
                 .forEach(document => this.resetToState(document, DocumentState.ComputedScopes));
    }

    /**
     * Updates the changed and deleted documents and builds them again, as Langium's `update` does.
     *   If a DSL file or a folder is created or deleted, the imports of all documents can name other
     *   files, e.g. a created file shadows a file of a jar. Langium relinks only the documents with a
     *   name that links to a changed document, so the documents whose imports name other files are
     *   reset to the state before linking first.
     */
    override async update(changed: URI[],
                          deleted: URI[],
                          cancelToken = Cancellation.CancellationToken.None): Promise<void> {
        const changesFiles = await this.changesImportableFiles(changed, deleted);
        if(changesFiles) {
            const importers = await this.importedModules.findChangedImporters();
            this.relink(importers);
        }

        await super.update(changed, deleted, cancelToken);
    }
}
