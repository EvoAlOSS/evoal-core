import {
    DefaultDocumentValidator,
    type AstNode,
    type Cancellation,
    type DiagnosticInfo,
    type LangiumDocument,
    type ValidationOptions,
    type ValidationSeverity
} from 'langium';

import { isConstantDefinition } from './generated/ast.js';
import { outermostPlacedValueAround } from './interpreter/placed-values.js';

/** A diagnostic of Langium. */
type Diagnostic = LangiumDocument['diagnostics'] extends (infer D)[] | undefined ? D : never;

/**
 * Validates a document as Langium does, and reports what is wrong in a value that is written elsewhere at the place in
 *   the document that uses it: at the reference to the constant, whose name is in the message, or at the type of the
 *   instance that has the default of an attribute. So a check can walk through placed values and report at any node.
 */
export class EvoalDocumentValidator extends DefaultDocumentValidator {
    /**
     * @returns The diagnostic at the place in the document.
     */
    protected override toDiagnostic<N extends AstNode>(severity: ValidationSeverity,
                                                       message: string,
                                                       info: DiagnosticInfo<N, string>): Diagnostic {
        const placed = outermostPlacedValueAround(info.node);
        if(placed === undefined) {
            return super.toDiagnostic(severity, message, info);
        }

        // the property, the index and the range belong to the node in the value
        const { code, codeDescription, data, relatedInformation, tags } = info;
        const kept = { code, codeDescription, data, relatedInformation, tags };
        const { definition, use: node } = placed;

        return isConstantDefinition(definition)
               ? super.toDiagnostic(severity, `In the constant '${definition.name}': ${message}`, { ...kept, node })
               : super.toDiagnostic(severity, message, { ...kept, node, property: 'definition' });
    }

    /**
     * @returns The diagnostics without repeated ones: instances of one constant can have the same mistake, and the
     *   place of all of them is the reference.
     */
    protected override async validateAst(rootNode: AstNode,
                                         options: ValidationOptions,
                                         cancelToken?: Cancellation.CancellationToken): Promise<Diagnostic[]> {
        const diagnostics = await super.validateAst(rootNode, options, cancelToken);
        const known = new Set<string>();

        return diagnostics.filter(({ message, range, severity }) => {
            const key = JSON.stringify([severity, message, range.start, range.end]);
            const isNew = !known.has(key);
            known.add(key);

            return isNew;
        });
    }
}
