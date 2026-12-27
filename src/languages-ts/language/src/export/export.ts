import { ResourceSetImpl, URI as ModelUri, type EObject } from '@typemf/core';
import { computeEmfFragment, registerXmiFormat } from '@typemf/xmi';
import { AstUtils, type AstNode, type LangiumDocument, type URI } from 'langium';

import { isExpression } from '../generated/ast.js';
import type { ImportedModules } from '../imports.js';
import { textOfExpression } from '../interpreter/expression-text.js';
import { filesOf } from './configuration-files.js';
import { translate } from './translation.js';

/**
 * The line of an element in its file, from 1 on, and for an expression its text as Java's
 *   `ExpressionText` gives it.
 */
export type ElementSource = readonly [line: number, text?: string];

/**
 * A file of a configuration as a model of the metamodels.
 */
export interface ExportedModel {
    /** The URI of the file's document, `evoal-jar` for a file in a jar. */
    readonly uri: URI;

    /** The name of the file for the XMI, e.g. `0.xmi`. The other models refer to it by this name. */
    readonly name: string;

    /** The names of the models of the files that its imports name, in the order of the imports. */
    readonly imports: readonly string[];

    /** The root of the model, whose resource has the name as its URI. */
    readonly root: EObject;

    /** The content of the XMI file. */
    readonly xmi: Uint8Array;

    /**
     * The line and the text of each element, by EMF's URI fragment of its object, e.g. `//@types.0`. An
     *   element that is not in the file has no entry, e.g. a section that an MLL file leaves out.
     */
    readonly elements: Readonly<Record<string, ElementSource>>;
}

/**
 * Translates the configuration and the files that it imports into models of the metamodels in XMI, which
 *   plain EMF loads.
 *
 * @param roots The document of the configuration, which is built without errors, or several such documents,
 *   e.g. modules that a run loads by name.
 * @param importedModules The modules that the documents import.
 * @param lines The lines of the file, from 1 on, by the offsets of a document whose text is not that of its file, e.g.
 *   one that overrides changed (see `OverrideResult.lineOf`). Every other document has the lines of its text.
 * @returns The models, each once and after those of the files that it imports, as far as cycles allow. The
 *   model of the configuration is the last one. Of several documents, each comes after the models of the
 *   documents before it, unless one of them imports it.
 * @throws Error If a name links to nothing or the file of an import is not found.
 */
export async function exportModels(roots: LangiumDocument | readonly LangiumDocument[],
                                   importedModules: ImportedModules,
                                   lines: ReadonlyMap<LangiumDocument, (offset: number) => number> = new Map())
                                   : Promise<ExportedModel[]> {
    const files = filesOf(roots, importedModules);
    const names = new Map(files.map(({ document }, index) => [document, `${index}.xmi`]));
    const objects = translate(files.map(({ document }) => document.parseResult.value));
    const resourceSet = new ResourceSetImpl();
    registerXmiFormat(resourceSet.getResourceFactoryRegistry());
    // the references between the files need the resource of each object
    const models = files.map(({ document, imports }) => {
        const name = names.get(document)!;
        const root = objects.get(document.parseResult.value)!;
        const resource = resourceSet.createResource(ModelUri.parse(name));
        resource.getContents().add(root);

        return {
            document,
            name,
            imports: imports.map(imported => names.get(imported)!),
            resource,
            root
        };
    });

    return Promise.all(models.map(async ({ document, name, imports, resource, root }) => ({
        uri: document.uri,
        name,
        imports,
        root,
        xmi: await resource.getSerializer().serialize([root], resource),
        elements: elementsOf(document.parseResult.value, objects, lines.get(document))
    })));
}

/**
 * @param objects The object of each node.
 * @param lineOf The line of the file of an offset in the document, `undefined` for the lines of its text.
 * @returns The line and the text of each element that is in the file, by the URI fragment of its object.
 */
function elementsOf(root: AstNode,
                    objects: ReadonlyMap<AstNode, EObject>,
                    lineOf: ((offset: number) => number) | undefined): Record<string, ElementSource> {
    const roots = [objects.get(root)!];
    const elements = AstUtils.streamAst(root)
                             .filter(node => node.$cstNode !== undefined)
                             .map(node => {
                                 const fragment = computeEmfFragment(objects.get(node)!, roots);

                                 return [fragment, sourceOf(node, lineOf)] as const;
                             });

    return Object.fromEntries(elements);
}

/**
 * @param lineOf The line of the file of an offset in the document, `undefined` for the lines of its text.
 * @returns The line of the node, and the text of an expression.
 */
function sourceOf(node: AstNode, lineOf: ((offset: number) => number) | undefined): ElementSource {
    const cst = node.$cstNode!;
    const line = lineOf === undefined ? cst.range.start.line + 1 : lineOf(cst.offset);

    return isExpression(node) ? [line, textOfExpression(node)] : [line];
}
