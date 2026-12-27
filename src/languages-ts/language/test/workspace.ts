import { URI, type AstNode, type LangiumDocument, type Reference } from 'langium';
import { VirtualFileSystemProvider } from 'langium/test';

import type { DefinitionFile, DefinitionSource } from '../src/definition-source.js';
import { qualifiedNameOf } from '../src/names.js';
import { TextOverlayFileSystemProvider } from '../src/overrides/text-overlay.js';
import { createEvoalLspServices, type EvoalLspServices } from '../src/services.js';

/** A diagnostic of a document, e.g. of a check. */
export type Diagnostic = NonNullable<LangiumDocument['diagnostics']>[number];

/** The severities of LSP, by their number. */
const SEVERITIES = ['', 'error', 'warning', 'information', 'hint'];

/**
 * Files in memory that the languages build, with the services of a language server. The
 *   definition source finds every file by its path, for every importing document, and counts the
 *   searches.
 */
export class Workspace {
    private readonly files = new VirtualFileSystemProvider();

    /** The paths that the definition source was asked for, in the order of the searches. */
    readonly searchedPaths: string[] = [];

    readonly services: EvoalLspServices;

    /**
     * @param withOverlay Whether Langium reads the files through a {@link TextOverlayFileSystemProvider}, as overrides
     *   need it.
     */
    constructor(withOverlay = false) {
        const source = this.sourceIn('');
        const provider = withOverlay ? new TextOverlayFileSystemProvider(this.files) : this.files;
        this.services = createEvoalLspServices({ fileSystemProvider: () => provider, definitionSource: source });
    }

    /**
     * Builds the file at the path, together with the files that it imports.
     *
     * @returns Its document.
     */
    async build(path: string): Promise<LangiumDocument> {
        const uri = uriOf(path);
        const document = await this.services.shared.workspace.LangiumDocuments.getOrCreateDocument(uri);
        await this.services.shared.workspace.DocumentBuilder.build([document]);

        return document;
    }

    /**
     * Deletes the file or the folder at the path, with the files below it.
     */
    delete(path: string): this {
        const uri = uriOf(path);
        this.files.delete(uri);

        return this;
    }

    /**
     * Replaces the definition source with one that finds the files below the folder, e.g. `other`
     *   for `other/de/x/m.dl`, and builds the documents again.
     */
    async replaceDefinitionSource(folder: string): Promise<void> {
        const source = this.sourceIn(folder);
        await this.services.shared.workspace.DocumentBuilder.replaceDefinitionSource(source);
    }

    /**
     * @returns A source that finds the files below the folder, `''` for the root, and counts the
     *   searches.
     */
    sourceIn(folder: string): DefinitionSource {
        const files = this.files;
        const searchedPaths = this.searchedPaths;
        const prefix = folder === '' ? '' : `${folder}/`;

        return {
            async find(path: string): Promise<DefinitionFile | undefined> {
                searchedPaths.push(path);
                const uri = uriOf(`${prefix}${path}`);
                const exists = files.existsSync(uri);

                return exists ? { uri, text: () => files.readFile(uri) } : undefined;
            }
        };
    }

    /**
     * Builds the file at the path again after it changed, as the language server does for an
     *   open editor.
     *
     * @returns Its document.
     */
    async update(path: string): Promise<LangiumDocument> {
        const uri = uriOf(path);
        await this.services.shared.workspace.DocumentBuilder.update([uri], []);

        return this.services.shared.workspace.LangiumDocuments.getDocument(uri)!;
    }

    /**
     * Builds the file at the path with its checks, together with the files that it imports. A
     *   document of the file that exists already is read again.
     *
     * @returns Its diagnostics, e.g. of the checks.
     */
    async validate(path: string): Promise<Diagnostic[]> {
        const uri = uriOf(path);
        const { DocumentBuilder, LangiumDocuments } = this.services.shared.workspace;
        if(LangiumDocuments.hasDocument(uri)) {
            await DocumentBuilder.update([uri], []);
        }

        const document = await LangiumDocuments.getOrCreateDocument(uri);
        await DocumentBuilder.build([document], { validation: true });

        return document.diagnostics ?? [];
    }

    /**
     * Writes the files, by their paths.
     */
    write(files: Record<string, string>): this {
        for(const [path, text] of Object.entries(files)) {
            const uri = uriOf(path);
            this.files.insert(uri, text);
        }

        return this;
    }
}

/**
 * @returns The severity and the message of the diagnostic, e.g. `error: The type 'A' is abstract …`.
 */
export function describeDiagnostic(diagnostic: Diagnostic): string {
    return `${SEVERITIES[diagnostic.severity ?? 1]}: ${diagnostic.message}`;
}

/**
 * @returns The URI of the file at the path, e.g. `file:///de/x/m.dl` for `de/x/m.dl`.
 */
export function uriOf(path: string): URI {
    return URI.file(`/${path}`);
}

/**
 * @returns Each name of the document with the node it links to, in the order of the text, e.g.
 *   `'A' -> ClassDefinition de.x.m.A`, or `'A' -> (none)` if it does not link.
 */
export function linksOf(document: LangiumDocument): string[] {
    return (document.references as Reference[]).toSorted((first, second) => offsetOf(first) - offsetOf(second))
                                               .map(describeLink);
}

/**
 * @returns The name of the reference with the node it links to, e.g. `'A' -> ClassDefinition de.x.m.A`.
 */
function describeLink(reference: Reference): string {
    const target = describe(reference.ref);

    return `${reference.$refNode?.text} -> ${target}`;
}

/**
 * @returns The offset of the name of the reference in the text.
 */
function offsetOf(reference: Reference): number {
    return reference.$refNode?.offset ?? 0;
}

/**
 * @returns The type and the full name of the node, e.g. `ClassDefinition de.x.m.A`, or `(none)`
 *   without a node.
 */
function describe(node: AstNode | undefined): string {
    if(node === undefined) {
        return '(none)';
    }

    const name = qualifiedNameOf(node);
    if(name !== undefined) {
        return `${node.$type} ${name}`;
    }

    // a loop variable has no full name: its line tells the loops apart
    const line = (node.$cstNode?.range.start.line ?? 0) + 1;

    return `${node.$type} ${(node as { name?: string }).name} in line ${line}`;
}
