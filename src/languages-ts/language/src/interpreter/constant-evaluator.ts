import { AbstractExpressionEvaluator } from './expression-evaluator.js';

/**
 * Evaluates expressions that need no context: their value depends only on literals, operators and
 *   constants. A reference to data evaluates to the description of the data.
 */
export class ConstantEvaluator extends AbstractExpressionEvaluator {
}
