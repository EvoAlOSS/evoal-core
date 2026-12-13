import { CstUtils, isLeafCstNode, type AstNode } from 'langium';

/**
 * @returns The element as written in its file, without comments, with the parentheses around it and one
 *   space where the file has spaces or comments, as Java's `ExpressionText`. An element without a text in
 *   the file has the name of its class.
 */
export function textOfExpression(element: AstNode): string {
    if(element.$cstNode === undefined) {
        return element.$type;
    }

    const tokens = CstUtils.streamCst(element.$cstNode)
                           .filter(isLeafCstNode)
                           .filter(leaf => !leaf.hidden);
    let text = '';
    let end: number | undefined;
    for(const token of tokens) {
        const isSeparated = end !== undefined && token.offset > end;
        text += isSeparated ? ` ${token.text}` : token.text;
        end = token.end;
    }

    return text;
}
