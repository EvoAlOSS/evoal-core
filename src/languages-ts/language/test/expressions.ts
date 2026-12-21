import {
    isDefinitionModule,
    type ConstantDefinition,
    type DefinitionModule,
    type Expression
} from '../src/generated/ast.js';
import { ConstantEvaluator, textOfValue, type Evaluation } from '../src/interpreter/index.js';
import { Workspace } from './workspace.js';

/** The definitions that the expressions of the tests can use. */
const DEFINITIONS = `
    nominal enum 'colour' ('red', 'green');
    ordinal enum 'size' ('small', 'large');
    ordinal enum 'other' ('small', 'large');
    const integer 'three' := 3;
    const integer 'first' := 'second' + 1;
    const integer 'second' := 'first' + 1;
    type 'T' { 'a' : integer; }
    def integer 'f'();`;

/**
 * @param definitions More definitions that the expression uses.
 * @returns The expression as the value of a constant `x`, linked to the {@link DEFINITIONS}.
 */
export async function expressionOf(text: string, definitions = ''): Promise<Expression> {
    const module = await moduleOf(`${DEFINITIONS} ${definitions} const literal 'x' := ${text};`);
    const constant = module.constants.find(candidate => candidate.name === 'x') as ConstantDefinition;

    return constant.value;
}

/**
 * @returns The linked DL module `test` with the text inside.
 */
export async function moduleOf(text: string): Promise<DefinitionModule> {
    const document = await new Workspace().write({ 'test.dl': `module 'test' { ${text} }` })
                                          .build('test.dl');
    const root = document.parseResult.value;
    const errors = [...document.parseResult.lexerErrors, ...document.parseResult.parserErrors];
    if(!isDefinitionModule(root) || errors.length > 0) {
        throw new Error(`The text has syntax errors: ${errors.map(error => error.message).join(', ')}`);
    }

    return root;
}

/**
 * @param definitions More definitions that the expression uses.
 * @returns The evaluation of the expression without a context.
 */
export async function evaluate(text: string, definitions = ''): Promise<Evaluation> {
    const expression = await expressionOf(text, definitions);

    return new ConstantEvaluator().evaluate(expression);
}

/**
 * @returns The evaluation for a test: the value with the kind of a number, e.g. `real 1.0`, or the
 *   message of an invalid expression, e.g. `invalid: …`, or `not computable`.
 */
export function describeEvaluation(evaluation: Evaluation): string {
    switch(evaluation.kind) {
        case 'invalid':
            return `invalid: ${evaluation.message}`;
        case 'notComputable':
            return evaluation.isIncomplete ? 'incomplete' : 'not computable';
        case 'value': {
            const value = evaluation.value;
            const kind = typeof value === 'object' && 'kind' in value ? `${value.kind} ` : '';

            return kind + textOfValue(value);
        }
    }
}
