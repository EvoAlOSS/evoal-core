import {
    AstUtils,
    DefaultScopeComputation,
    MultiMap,
    type AstNode,
    type AstNodeDescription,
    type LangiumDocument,
    type LocalSymbols
} from 'langium';

import { isNamedVariable, isPipelineDefinition, Parameter } from './generated/ast.js';

/**
 * @returns The name of the node, or `undefined` if it has none. Of the variables, only a pipeline
 *   has a name here: a loop variable is known through its loop, and the learning task of an MLL
 *   module is in no scope.
 */
function nameOf(node: AstNode): string | undefined {
    const name = (node as { name?: unknown }).name;
    const hasName = typeof name === 'string' && name !== '';
    const isUnnamedVariable = isNamedVariable(node) && !isPipelineDefinition(node);
    if(!hasName || isUnnamedVariable) {
        return undefined;
    }

    return name;
}

/**
 * @returns The full name of the node, e.g. `de.evoal.core.math.pi`: the full name of its nearest
 *   container with a full name and its own name, joined by a dot. It is `undefined` if the node
 *   has no name.
 */
export function qualifiedNameOf(node: AstNode): string | undefined {
    const name = nameOf(node);
    if(name === undefined) {
        return undefined;
    }

    for(let container = node.$container; container !== undefined; container = container.$container) {
        const containerName = qualifiedNameOf(container);
        if(containerName !== undefined) {
            return `${containerName}.${name}`;
        }
    }

    return name;
}

/**
 * Collects the names of a document by their full names. The document knows all of its names,
 *   other documents know all but the parameters of functions, as in Xtext.
 */
export class EvoalScopeComputation extends DefaultScopeComputation {
    /**
     * @returns The names that other documents know: all names of the document by their full names,
     *   except the parameters of functions.
     */
    override async collectExportedSymbols(document: LangiumDocument): Promise<AstNodeDescription[]> {
        return this.namedNodesOf(document)
                   .filter(description => description.type !== Parameter.$type);
    }

    /**
     * @returns The names of the whole document, under its root.
     */
    override async collectLocalSymbols(document: LangiumDocument): Promise<LocalSymbols> {
        const root = document.parseResult.value;
        const names = this.namedNodesOf(document);

        return new MultiMap<AstNode, AstNodeDescription>().addAll(root, names);
    }

    /**
     * @returns The descriptions of the nodes of the document that have a full name.
     */
    protected namedNodesOf(document: LangiumDocument): AstNodeDescription[] {
        return AstUtils.streamAst(document.parseResult.value)
                       .map(node => ({ node, name: qualifiedNameOf(node) }))
                       .filter(named => named.name !== undefined)
                       .map(named => this.descriptions.createDescription(named.node, named.name, document))
                       .toArray();
    }
}
