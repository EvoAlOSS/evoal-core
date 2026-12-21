package de.evoal.core.api.interpreter;

import de.evoal.core.main.interpreter.LiteralSwitch;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.types.Type;

public class ExpressionInterpreter {
    private final InterpreterState context;

    public ExpressionInterpreter(final InterpreterState context) {
        this.context = context;
    }

    public Object execute(final Expression expression) {
        return new LiteralSwitch(context)
                .doSwitch(expression);
    }

    /**
     * @param type The type that the context declares, e.g. that of a parameter, {@code null} if it
     *   declares none.
     * @return The value of the expression where the type is expected: where an {@code integer} is
     *   expected, the fraction of a division of integers is cut, e.g. {@code 5 / 2} is 2.
     */
    public Object execute(final Expression expression, final Type type) {
        return new LiteralSwitch(context)
                .evaluateAs(expression, type);
    }

    /**
     * @return The value of the expression where an {@code integer} is expected, see
     *   {@link #execute(Expression, Type)}.
     */
    public Object executeAsInt(final Expression expression) {
        return new LiteralSwitch(context)
                .evaluateAsInt(expression);
    }
}
