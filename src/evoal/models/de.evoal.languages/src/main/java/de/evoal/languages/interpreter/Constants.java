package de.evoal.languages.interpreter;

import de.evoal.languages.v202704.base.definitions.ConstantDefinition;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.ValueDefinitionReference;

/**
 * Follows the references to constants where a component needs the expression of a value and not the value, as
 *   {@code writtenValueOf} of the Langium packages ({@code language/src/interpreter/attribute-values.ts}).
 */
public final class Constants {
    private Constants() {
    }

    /**
     * @param expression An expression, e.g. the value of an attribute. evoal-lang rejects a constant that uses itself.
     * @return The expression that is written for the value: that of the constant that a reference leads to, also
     *   through other constants, or the expression itself.
     */
    public static Expression writtenValueOf(final Expression expression) {
        Expression current = expression;
        while(current instanceof ValueDefinitionReference reference
                && reference.getDefinition() instanceof ConstantDefinition constant) {
            current = constant.getValue();
        }

        return current;
    }
}
