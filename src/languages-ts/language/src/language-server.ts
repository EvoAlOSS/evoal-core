import { DefaultLanguageServer, type LanguageServer } from 'langium/lsp';

import { CODE_ACTION_KINDS } from './code-actions.js';

/** What a client sends with `initialize`. */
type InitializeParams = Parameters<LanguageServer['initialize']>[0];

/** The answer to `initialize`. */
type InitializeResult = Awaited<ReturnType<LanguageServer['initialize']>>;

/**
 * Langium's language server, which announces the kinds of the code actions of the languages in its capabilities
 *   (`codeActionKinds`, {@link CODE_ACTION_KINDS}), so that a client can tell a server that offers an action of a kind
 *   from one that does not know the kind, e.g. EvoAl Workbench, which asks for `refactor.rewrite.evoal.memory-model`.
 */
export class EvoalLspLanguageServer extends DefaultLanguageServer {
    /**
     * @returns Langium's answer, with the kinds of the code actions if a language has code actions.
     */
    protected override buildInitializeResult(params: InitializeParams): InitializeResult {
        const result = super.buildInitializeResult(params);
        if(!result.capabilities.codeActionProvider) {
            return result;
        }

        const codeActionProvider = { codeActionKinds: [...CODE_ACTION_KINDS] };

        return { ...result, capabilities: { ...result.capabilities, codeActionProvider } };
    }
}
