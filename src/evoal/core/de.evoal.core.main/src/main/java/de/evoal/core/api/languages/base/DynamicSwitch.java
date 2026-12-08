package de.evoal.core.api.languages.base;

import java.util.Map;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.languages.interpreter.AbstractExpressionEvaluator;
import de.evoal.languages.interpreter.MissingEnumValue;
import de.evoal.languages.v202704.base.definitions.DataDescription;
import de.evoal.languages.v202704.base.definitions.EnumDataDescription;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.ValueReference;

/**
 * Evaluates (parsed) expressions against a symbol table that contains the current value
 *   of each feature of the runtime model. Data references in the expression, e.g.,
 *   {@code data time}, refer to {@link DataDescription}s of the parsed model and are
 *   translated into the corresponding features. Enum data without a value ({@code null}) is a
 *   {@link MissingEnumValue}.
 */
@Slf4j
public class DynamicSwitch extends AbstractExpressionEvaluator {

    /**
     * Current value of each feature.
     */
    private final Map<EStructuralFeature, Object> symbolTable;

    /**
     * Translation of data descriptions (parsed model) into features (runtime model).
     */
    private final Map<DataDescription, EStructuralFeature> features;

    /**
     * @param symbolTable The symbol table that is read and updated during evaluation.
     * @param features Translation of the data descriptions used in expressions into features.
     */
    public DynamicSwitch(final @NonNull Map<EStructuralFeature, Object> symbolTable, final @NonNull Map<DataDescription, EStructuralFeature> features) {
        this.symbolTable = symbolTable;
        this.features = features;
    }

    @Override
    public Object caseValueReference(final ValueReference object) {
        Object value = super.caseValueReference(object);

        if(value instanceof DataDescription description) {
            final EStructuralFeature feature = features.get(description);
            if(feature == null) {
                throw new IllegalStateException("Expression uses data '" + description.getName() + "' that is not available.");
            }

            value = symbolTable.get(feature);

            if(description instanceof EnumDataDescription enumData) {
                value = toLiteralDefinition(enumData, value);
            }
        }

        return value;
    }

    /**
     * Evaluates the given expression {@code exp}, stores the new value under {@code ref} in the symbol table, and
     *   returns the value that was replaced.
     *
     * @param ref The feature to store the value for.
     * @param exp The expression to evaluate.
     * @return The value stored for {@code ref} before.
     */
    public Object evaluateAndUpdate(final EStructuralFeature ref, final Expression exp) {
        //first do switch then update map
        final Object result = this.doSwitch(exp);

        return symbolTable.put(ref, result);
    }

    /**
     * @return The value of the enum data as an expression states it, so that it can be compared
     *   with a literal of an expression.
     */
    private static Object toLiteralDefinition(final EnumDataDescription data, final Object value) {
        if(value == null) {
            return new MissingEnumValue(data.getName());
        }

        final int position = ((EEnumLiteral) value).getValue();

        return data.getType()
                   .getLiterals()
                   .get(position);
    }
}
