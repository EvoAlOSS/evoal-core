package de.evoal.core.api.languages;

import lombok.NonNull;

import de.evoal.languages.interpreter.ConstantEvaluator;
import de.evoal.languages.v202704.base.expressions.Expression;

/**
 * Evaluates the parameters of calls that EvoAl reads before a run, e.g. of the declarations in
 *   the {@code constraints} section of a DDL module.
 */
public final class ParameterEvaluator {
    private ParameterEvaluator() {
    }

    /**
     * @param parameter The parameter, an expression without context ({@link ConstantEvaluator}).
     * @param type The type of its value.
     * @param kind What the value has to be, for the error message, e.g. {@code number}.
     * @return The value of the parameter.
     * @throws IllegalArgumentException if the parameter cannot be evaluated or has a value of
     *   another type, with the parameter in the message.
     */
    public static <T> T evaluate(final @NonNull Expression parameter,
                                 final @NonNull Class<T> type,
                                 final @NonNull String kind) {
        final Object value;
        try {
            value = new ConstantEvaluator().doSwitch(parameter);
        } catch(final ArithmeticException | IllegalArgumentException | IllegalStateException e) {
            // the interpreter rejects expressions it cannot evaluate, e.g. a call or 5 % 0
            final String message = rejection(parameter, kind);

            throw new IllegalArgumentException(message, e);
        }

        if(!type.isInstance(value)) {
            final String message = rejection(parameter, kind);

            throw new IllegalArgumentException(message);
        }

        return type.cast(value);
    }

    private static String rejection(final Expression parameter, final String kind) {
        final String text = ExpressionText.of(parameter);

        return "'" + text + "' is no " + kind + ".";
    }
}
