import { AstUtils, type LeafCstNode } from 'langium';

/**
 * @returns The range of the characters of the leaf from the offset in its text on, e.g. of an
 *   escape. A string can span lines.
 */
export function rangeOf(leaf: LeafCstNode, offset: number, length: number): LeafCstNode['range'] {
    const textDocument = AstUtils.getDocument(leaf.astNode).textDocument;
    const start = leaf.offset + offset;

    return {
        start: textDocument.positionAt(start),
        end: textDocument.positionAt(start + length)
    };
}
