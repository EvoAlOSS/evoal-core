package de.evoal.pipeline.impl.components.sequences;

import java.util.Map;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.core.api.languages.base.DynamicSwitch;
import de.evoal.languages.v202704.base.definitions.DataDescription;
import de.evoal.languages.v202704.base.expressions.Expression;

import de.evoal.pipeline.api.sequence.Sequence;

/**
 * The sequence {@code 'expression-based-sequence'}: starts with its initial value and computes each next
 *   value with its expression from the current values of the sequences of its generator. {@link #next()} returns
 *   the current value and stores the computed one, so the first row gets the initial value. The expression can only
 *   name the data of the sequences of its generator, the symbol table has no other values.
 */
@Dependent
@Named("de.evoal.pipeline.sequences.expression-based-sequence")
@Slf4j
public class ExpressionBasedSequence implements Sequence {
    /**
     * The switch to calculate values.
     */
    private DynamicSwitch dynamicSwitch;

    @Inject
    private AttributeEvaluator evaluator;

    /**
     * The (parsed) expression to evaluate.
     */
    private Expression expression;

    /**
     * The initial value of {@link #variable}.
     */
    private double initialValue;

    /**
     * The feature (data) to write, the attribute {@code variable} of {@code 'sequence-provider'}.
     */
    @Getter
    private EStructuralFeature variable;

    @Override
    public Object getInitialValue() {
        return initialValue;
    }

    @Override
    public ExpressionBasedSequence init(final EObject configuration) {
        final EStructuralFeature variableAttribute = configuration.eClass().getEStructuralFeature("variable");
        this.variable = (EStructuralFeature) configuration.eGet(variableAttribute);
        this.initialValue = evaluator.attributeToDouble(configuration, "initial");
        this.expression = (Expression) configuration.eGet(configuration.eClass().getEStructuralFeature("expression"));

        return this;
    }

    /**
     * @return The current value. The value of the expression becomes the current one.
     */
    @Override
    public Object next() {
        return dynamicSwitch.evaluateAndUpdate(variable, expression);
    }

    @Override
    public void setSymbolTable(final Map<EStructuralFeature, Object> symbolTable,
                               final Map<DataDescription, EStructuralFeature> features) {
        this.dynamicSwitch = new DynamicSwitch(symbolTable, features);
    }
}
