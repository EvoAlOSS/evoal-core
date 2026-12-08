package de.evoal.core.api.languages.base;

import java.util.HashMap;
import java.util.Map;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.languages.v202704.base.definitions.DataDescription;
import de.evoal.languages.v202704.base.definitions.DefinitionsFactory;
import de.evoal.languages.v202704.base.expressions.AddOrSubtractExpression;
import de.evoal.languages.v202704.base.expressions.AddOrSubtractOperator;
import de.evoal.languages.v202704.base.expressions.ExpressionsFactory;
import de.evoal.languages.v202704.base.expressions.IntegerLiteral;
import de.evoal.languages.v202704.base.expressions.MultiplyDivideModuloExpression;
import de.evoal.languages.v202704.base.expressions.MultiplyDivideModuloOperator;
import de.evoal.languages.v202704.base.expressions.TypeDefinitionReference;

public class DynamicSwitchTest {
    private static final ExpressionsFactory FACTORY = ExpressionsFactory.eINSTANCE;

    private final DataDescription time = data("time");

    private final EAttribute timeFeature = feature("time");

    private final DataDescription value = data("value");

    private final EAttribute valueFeature = feature("value");

    private final Map<DataDescription, EStructuralFeature> features = Map.of(time, timeFeature, value, valueFeature);

    private static DataDescription data(final String name) {
        final DataDescription description = DefinitionsFactory.eINSTANCE.createUntypedBaseDataDescription();
        description.setName(name);
        return description;
    }

    private static EAttribute feature(final String name) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(EcorePackage.Literals.EDOUBLE);
        return attribute;
    }

    private static IntegerLiteral integer(final int literal) {
        final IntegerLiteral result = FACTORY.createIntegerLiteral();
        result.setLiteral(literal);
        return result;
    }

    /** {@code data <left> + <right>} */
    private static AddOrSubtractExpression plus(final DataDescription left, final int right) {
        final AddOrSubtractExpression add = FACTORY.createAddOrSubtractExpression();
        add.setLeftOperand(ref(left));
        add.getOperators().add(AddOrSubtractOperator.ADD);
        add.getOperands().add(integer(right));
        return add;
    }

    private static TypeDefinitionReference ref(final DataDescription description) {
        final TypeDefinitionReference reference = FACTORY.createTypeDefinitionReference();
        reference.setDefinition(description);
        return reference;
    }

    /** {@code data <left> * <right>} */
    private static MultiplyDivideModuloExpression times(final DataDescription left, final int right) {
        final MultiplyDivideModuloExpression product = FACTORY.createMultiplyDivideModuloExpression();
        product.setLeftOperand(ref(left));
        product.getOperators().add(MultiplyDivideModuloOperator.MULTIPLY);
        product.getOperands().add(integer(right));
        return product;
    }

    @Nested
    @DisplayName("given the data time and value with their features")
    public class GivenDataWithFeatures {
        @Test
        public void referencedDataIsReadFromTheFeatureSymbolTable() {
            // given
            final Map<EStructuralFeature, Object> symbolTable = new HashMap<>();
            symbolTable.put(timeFeature, 1.0);
            symbolTable.put(valueFeature, 1.0);

            final DynamicSwitch timeSwitch = new DynamicSwitch(symbolTable, features);
            final DynamicSwitch valueSwitch = new DynamicSwitch(symbolTable, features);

            // time := time + 1, value := time * 42 (as in the generator-timeseries example)
            final AddOrSubtractExpression nextTime = plus(time, 1);
            final MultiplyDivideModuloExpression nextValue = times(time, 42);

            // when
            final Object previousTime = timeSwitch.evaluateAndUpdate(timeFeature, nextTime);
            final Object previousValue = valueSwitch.evaluateAndUpdate(valueFeature, nextValue);

            // then
            Assertions.assertEquals(1.0, previousTime);
            Assertions.assertEquals(1.0, previousValue);

            Assertions.assertEquals(2.0, symbolTable.get(timeFeature));
            Assertions.assertEquals(84.0, symbolTable.get(valueFeature));
        }

        @Test
        public void aReferenceToUnknownDataIsRejected() {
            // given
            final DataDescription other = data("other");
            final Map<EStructuralFeature, Object> symbolTable = new HashMap<>();
            final DynamicSwitch dynamicSwitch = new DynamicSwitch(symbolTable, features);
            final AddOrSubtractExpression nextTime = plus(other, 1);

            // when
            final IllegalStateException exception =
                    Assertions.assertThrows(IllegalStateException.class,
                                            () -> dynamicSwitch.evaluateAndUpdate(timeFeature, nextTime));

            // then
            Assertions.assertTrue(exception.getMessage().contains("'other'"), exception.getMessage());
        }
    }
}
