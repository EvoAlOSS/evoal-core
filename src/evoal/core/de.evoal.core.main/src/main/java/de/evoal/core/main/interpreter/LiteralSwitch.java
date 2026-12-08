package de.evoal.core.main.interpreter;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EObject;

import de.evoal.languages.interpreter.AbstractExpressionEvaluator;
import de.evoal.languages.v202704.base.definitions.AttributeDefinition;
import de.evoal.languages.v202704.base.expressions.ValueDefinitionReference;
import de.evoal.languages.v202704.base.expressions.ValueReference;
import de.evoal.languages.v202704.execution.NamedVariable;

import de.evoal.core.api.interpreter.InterpreterState;

@Slf4j
public class LiteralSwitch extends AbstractExpressionEvaluator {
    private final InterpreterState state;

    public LiteralSwitch(final InterpreterState state) {
        this.state = state;
    }

    @Override
    public Object caseValueReference(final ValueReference reference) {
        log.debug("Looking up value reference {}.", reference);

        if(!(reference instanceof ValueDefinitionReference value)) {
            return super.caseValueReference(reference);
        }

        return switch(value.getDefinition()) {
            case NamedVariable variable -> valueOf(variable);
            case AttributeDefinition attribute ->
                throw new IllegalArgumentException("The attribute '" + attribute.getName()
                                                   + "' can only be part of a constraint expression.");
            default -> super.caseValueReference(reference);
        };
    }

    @Override
    public Object defaultCase(EObject object) {
        log.error("Visitor for {} is not implemented.", object);
        return super.defaultCase(object);
    }

    /**
     * @return The value that the state binds to the variable.
     * @throws IllegalArgumentException if the variable has no value.
     */
    private Object valueOf(final NamedVariable variable) {
        final Object value = state.get(variable);
        if(value == null) {
            throw new IllegalArgumentException("The variable '" + variable.getName() + "' has no value.");
        }

        return value;
    }
}
