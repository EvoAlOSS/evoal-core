package de.evoal.pipeline.impl.components.misc;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import lombok.NonNull;

import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.languages.ExpressionText;
import de.evoal.core.api.languages.base.DynamicSwitch;
import de.evoal.languages.interpreter.Constants;
import de.evoal.languages.interpreter.InvalidComparisonException;
import de.evoal.languages.v202704.base.definitions.DataDescription;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;

/**
 * An expression attribute of a filter that is evaluated on the read data of every row, e.g. the
 *   {@code 'condition'} of {@code 'condition-filter'}. It may only use data the step reads. Other
 *   data stops the run at start-up, also data that only a constant of the expression names.
 */
final class ReadDataExpression {
    /**
     * The name of the attribute, e.g. {@code condition}.
     */
    private final String attribute;

    /**
     * Evaluates the expression on {@link #symbolTable}.
     */
    private final DynamicSwitch evaluator;

    private final Expression expression;

    /**
     * The read data, by their data description.
     */
    private final Map<DataDescription, EStructuralFeature> readData;

    /**
     * The values of the read data of the current row.
     */
    private final Map<EStructuralFeature, Object> symbolTable = new HashMap<>();

    /**
     * @param attribute The name of the attribute, e.g. {@code condition}.
     * @param expression The expression.
     * @param readData The data the step reads, by their data description.
     * @throws InitializationException if the expression uses data that the step does not read.
     */
    ReadDataExpression(final @NonNull String attribute,
                       final @NonNull Expression expression,
                       final @NonNull Map<DataDescription, EStructuralFeature> readData)
            throws InitializationException {
        this.attribute = attribute;
        this.expression = expression;
        this.readData = readData;
        requireRead();

        evaluator = new DynamicSwitch(symbolTable, readData);
    }

    /**
     * @param row The row.
     * @return The value of the expression for the read data of the row.
     * @throws IllegalStateException if the expression compares values that cannot be compared.
     */
    Object evaluate(final @NonNull TypedEObject row) {
        for(final EStructuralFeature feature : readData.values()) {
            // the default of an enum is its first literal, which a missing value must not become
            final boolean isMissingEnum = feature.getEType() instanceof EEnum && !row.eIsSet(feature);
            final Object value = isMissingEnum ? null : row.eGet(feature);
            symbolTable.put(feature, value);
        }

        try {
            return evaluator.doSwitch(expression);
        } catch(final InvalidComparisonException e) {
            throw new IllegalStateException("The " + attribute + " '" + text() + "' cannot be evaluated: "
                                            + e.getMessage(), e);
        }
    }

    /**
     * @param configuration The configuration of the filter.
     * @param attribute The name of the expression attribute.
     * @return The expression of the attribute.
     * @throws InitializationException if the configuration has no such expression.
     */
    static Expression of(final @NonNull EObject configuration, final @NonNull String attribute)
            throws InitializationException {
        final EStructuralFeature feature = configuration.eClass().getEStructuralFeature(attribute);
        if(feature == null || !(configuration.eGet(feature) instanceof Expression expression)) {
            final String type = configuration.eClass().getName();
            throw new InitializationException("A '" + type + "' needs an expression '" + attribute + "'.");
        }

        return expression;
    }

    private void requireRead() throws InitializationException {
        final List<Expression> expressions = List.of(expression);
        final Set<String> unread =
                Constants.contentsOf(expressions, element -> false)
                         .stream()
                         .flatMap(element -> element.eCrossReferences().stream())
                         .filter(DataDescription.class::isInstance)
                         .map(DataDescription.class::cast)
                         .filter(description -> !readData.containsKey(description))
                         .map(description -> "'" + description.getName() + "'")
                         .collect(Collectors.toCollection(TreeSet::new));

        if(!unread.isEmpty()) {
            throw new InitializationException("The " + attribute + " '" + text() + "' uses the data " + unread
                                              + ", which the step does not read.");
        }
    }

    /**
     * @return The expression as written in the configuration.
     */
    String text() {
        return ExpressionText.of(expression);
    }
}
