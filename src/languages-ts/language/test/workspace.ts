import { URI, type AstNode, type LangiumDocument, type Reference } from 'langium';
import { VirtualFileSystemProvider } from 'langium/test';

import type { DefinitionFile, DefinitionSource } from '../src/definition-source.js';
import { qualifiedNameOf } from '../src/names.js';
import { createEvoalServices, type EvoalServices } from '../src/services.js';

/**
 * Files in memory that the languages build. The definition source finds every file by its path,
 *   for every importing document, and counts the searches.
 */
export class Workspace {
    private readonly files = new VirtualFileSystemProvider();

    /** The paths that the definition source was asked for, in the order of the searches. */
    readonly searchedPaths: string[] = [];

    readonly services: EvoalServices;

    constructor() {
        const files = this.files;
        const searchedPaths = this.searchedPaths;
        const source: DefinitionSource = {
            async find(path: string): Promise<DefinitionFile | undefined> {
                searchedPaths.push(path);
                const uri = uriOf(path);
                const exists = files.existsSync(uri);

                return exists ? { uri, text: () => files.readFile(uri) } : undefined;
            }
        };

        this.services = createEvoalServices({ fileSystemProvider: () => files, definitionSource: source });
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
