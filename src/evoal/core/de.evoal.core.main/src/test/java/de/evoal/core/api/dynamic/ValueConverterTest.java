package de.evoal.core.api.dynamic;

import java.lang.reflect.Field;
import java.util.List;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.languages.v202704.base.definitions.AttributeDefinition;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.base.definitions.ConstantDefinition;
import de.evoal.languages.v202704.base.definitions.DefinitionsFactory;
import de.evoal.languages.v202704.base.expressions.ArrayExpression;
import de.evoal.languages.v202704.base.expressions.Attribute;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.ExpressionsFactory;
import de.evoal.languages.v202704.base.expressions.ExpressionsPackage;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.languages.v202704.base.expressions.IntegerLiteral;
import de.evoal.languages.v202704.base.expressions.MultiplyDivideModuloExpression;
import de.evoal.languages.v202704.base.expressions.MultiplyDivideModuloOperator;
import de.evoal.languages.v202704.base.expressions.PathExpression;
import de.evoal.languages.v202704.base.expressions.RealLiteral;
import de.evoal.languages.v202704.base.expressions.SiPrefix;
import de.evoal.languages.v202704.base.expressions.ValueDefinitionReference;
import de.evoal.languages.v202704.base.types.ArrayType;
import de.evoal.languages.v202704.base.types.EnumDefinitionReference;
import de.evoal.languages.v202704.base.types.TypesFactory;
import de.evoal.languages.v202704.dl.DefinitionModule;
import de.evoal.languages.v202704.dl.DlFactory;

public class ValueConverterTest {
    private static EAttribute attribute(final EClassifier type) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName("value");
        attribute.setEType(type);

        return attribute;
    }

    /** Creates a converter whose (normally injected) provider is set. */
    private static ValueConverter converterWith(final DynamicEClassProvider provider)
            throws ReflectiveOperationException {
        final ValueConverter converter = new ValueConverter();
        final Field field = ValueConverter.class.getDeclaredField("provider");
        field.setAccessible(true);
        field.set(converter, provider);

        return converter;
    }

    private static Instance instanceOf(final ClassDefinition definition) {
        final Instance instance = ExpressionsFactory.eINSTANCE.createInstance();
        instance.setDefinition(definition);

        return instance;
    }

    private static IntegerLiteral integer(final int value) {
        final IntegerLiteral literal = ExpressionsFactory.eINSTANCE.createIntegerLiteral();
        literal.setLiteral(value);

        return literal;
    }

    /**
     * @return {@code dividend / divisor}.
     */
    private static MultiplyDivideModuloExpression quotient(final int dividend, final int divisor) {
        final MultiplyDivideModuloExpression quotient = ExpressionsFactory.eINSTANCE
                                                                          .createMultiplyDivideModuloExpression();
        quotient.setLeftOperand(integer(dividend));
        quotient.getOperators().add(MultiplyDivideModuloOperator.DIVIDE);
        quotient.getOperands().add(integer(divisor));

        return quotient;
    }

    @Nested
    @DisplayName("given an attribute of type array array integer")
    public class GivenAnArrayOfArraysOfInt {
        /**
         * The DL module with {@code type 'counter' { 'counts' : array array integer; }}.
         */
        private final ClassDefinition counter = counterType();

        @Test
        public void aDefaultIsCutAsAValue() throws ReflectiveOperationException {
            // given
            counter.findAttribute("counts").setInitialisation(arrayOf(arrayOf(quotient(9, 4))));
            final ValueConverter converter = converterWith(new DynamicEClassProvider());

            // when
            final EObject object = (EObject) converter.convert(instanceOf(counter));

            // then
            Assertions.assertEquals(List.of(List.of(2)), countsOf(object));
        }

        /**
         * @return {@code [values...]}.
         */
        private static ArrayExpression arrayOf(final Expression... values) {
            final ArrayExpression array = ExpressionsFactory.eINSTANCE.createArrayExpression();
            array.getValues().addAll(List.of(values));

            return array;
        }

        /**
         * @return {@code type 'counter' { 'counts' : array array integer; }} in a module of its own.
         */
        private static ClassDefinition counterType() {
            final DefinitionModule module = DlFactory.eINSTANCE.createDefinitionModule();
            module.setName("com.example.counting");
            final ClassDefinition type = DefinitionsFactory.eINSTANCE.createClassDefinition();
            type.setName("counter");
            module.getTypes().add(type);

            final ArrayType inner = TypesFactory.eINSTANCE.createArrayType();
            inner.setElements(TypesFactory.eINSTANCE.createIntType());
            final ArrayType outer = TypesFactory.eINSTANCE.createArrayType();
            outer.setElements(inner);
            final AttributeDefinition counts = DefinitionsFactory.eINSTANCE.createAttributeDefinition();
            counts.setName("counts");
            counts.setType(outer);
            type.getAttributes().add(counts);

            return type;
        }

        /**
         * @return The values of each inner array of the attribute {@code counts} of the object.
         */
        private static List<List<Object>> countsOf(final EObject object) {
            final EStructuralFeature counts = object.eClass().getEStructuralFeature("counts");

            return ((List<?>) object.eGet(counts)).stream()
                                                  .map(EObject.class::cast)
                                                  .map(DynamicArrays::valuesOf)
                                                  .toList();
        }

        @Test
        public void theFractionOfEachQuotientOfIntegersIsCut() throws ReflectiveOperationException {
            // given
            final Attribute counts = ExpressionsFactory.eINSTANCE.createAttribute();
            counts.setDefinition(counter.findAttribute("counts"));
            counts.setValue(arrayOf(arrayOf(quotient(5, 2), integer(1)), arrayOf(quotient(-7, 2))));
            final Instance instance = instanceOf(counter);
            instance.getAttributes().add(counts);
            final ValueConverter converter = converterWith(new DynamicEClassProvider());

            // when
            final EObject object = (EObject) converter.convert(instance);

            // then
            Assertions.assertEquals(List.of(List.of(2, 1), List.of(-3)), countsOf(object));
        }
    }

    @Nested
    @DisplayName("given a real attribute as the target")
    public class GivenARealAttribute {
        private final ValueConverter converter = new ValueConverter()
                .setTargetType(attribute(EcorePackage.Literals.EDOUBLE));

        @Test
        public void anIntegerArrayIsWidened() {
            // given
            final ArrayExpression array = ExpressionsFactory.eINSTANCE.createArrayExpression();
            array.getValues().add(integer(1));
            array.getValues().add(integer(2));

            // when
            final Object value = converter.convert(array);

            // then
            Assertions.assertEquals(List.of(1.0, 2.0), value);
        }

        @Test
        public void anIntegerIsWidened() {
            // given
            final IntegerLiteral literal = integer(1);

            // when
            final Object value = converter.convert(literal);

            // then
            Assertions.assertEquals(1.0, value);
        }

        @Test
        public void anIntegerWithAPrefixIsScaled() {
            // given
            final IntegerLiteral literal = integer(100);
            literal.setPrefix(SiPrefix.MICRO);

            // when
            final Object value = converter.convert(literal);

            // then
            Assertions.assertEquals(1.0E-4, value);
        }

        @Test
        public void aQuotientOfIntegersIsAReal() {
            // given
            final MultiplyDivideModuloExpression quotient = quotient(1, 5);

            // when
            final Object value = converter.convert(quotient);

            // then
            Assertions.assertEquals(0.2, value);
        }
    }

    @Nested
    @DisplayName("given an int attribute as the target")
    public class GivenAnIntAttribute {
        private final ValueConverter converter = new ValueConverter()
                .setTargetType(attribute(EcorePackage.Literals.EINT));

        @Test
        public void theFractionOfAQuotientOfIntegersIsCut() {
            // given
            final MultiplyDivideModuloExpression quotient = quotient(7, 2);

            // when
            final Object value = converter.convert(quotient);

            // then
            Assertions.assertEquals(3, value);
        }

        @Test
        public void anIntegerStaysAnInteger() {
            // given
            final IntegerLiteral literal = integer(1);

            // when
            final Object value = converter.convert(literal);

            // then
            Assertions.assertEquals(1, value);
        }

        @Test
        public void anIntegerWithAPrefixThatIsNoWholeNumberIsRejected() {
            // given
            final IntegerLiteral literal = integer(1500);
            literal.setPrefix(SiPrefix.MILLI);

            // when and then
            Assertions.assertThrows(IllegalArgumentException.class, () -> converter.convert(literal));
        }

        @Test
        public void anIntegralQuotientIsAccepted() {
            // given
            final MultiplyDivideModuloExpression quotient = quotient(10, 2);

            // when
            final Object value = converter.convert(quotient);

            // then
            Assertions.assertEquals(5, value);
        }

        @Test
        public void aRealIsRejected() {
            // given
            final RealLiteral literal = ExpressionsFactory.eINSTANCE.createRealLiteral();
            literal.setLiteral(1.5);

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> converter.convert(literal));

            // then
            Assertions.assertTrue(e.getMessage().contains("'value'"), e.getMessage());
        }
    }

    @Nested
    @DisplayName("given a reference to an expression as the target")
    public class GivenAnExpressionReference {
        @Test
        public void anExpressionIsKeptUnevaluated() {
            // given
            final EReference target = EcoreFactory.eINSTANCE.createEReference();
            target.setName("expression");
            target.setEType(ExpressionsPackage.Literals.EXPRESSION);

            // the expression has to be returned as is (not evaluated to 1) and must stay in the parsed model
            final ArrayExpression container = ExpressionsFactory.eINSTANCE.createArrayExpression();
            final IntegerLiteral expression = integer(1);
            container.getValues().add(expression);

            // when
            final Object value = new ValueConverter()
                    .setTargetType(target)
                    .convert(expression);

            // then
            Assertions.assertSame(expression, value);
            Assertions.assertSame(container, expression.eContainer());
        }
    }

    @Nested
    @DisplayName("given an enum attribute as the target")
    public class GivenAnEnumAttribute {
        @Test
        public void anEnumLiteralBecomesTheEEnumLiteral() {
            // given
            final ClassDefinition definition = DynamicEClassProviderTest.createTypeWithEnum();
            final EClass eClass = new DynamicEClassProvider().toEClass(definition);
            final EStructuralFeature feature = eClass.getEStructuralFeature("topology");
            final EEnum eEnum = (EEnum) feature.getEType();

            final AttributeDefinition topology = (AttributeDefinition) definition.getAttributes().get(0);
            final EnumDefinitionReference type = (EnumDefinitionReference) topology.getType();
            final ValueDefinitionReference star = ExpressionsFactory.eINSTANCE.createValueDefinitionReference();
            star.setDefinition(type.getDefinition().getLiterals().get(1));

            // when
            final Object value = new ValueConverter()
                    .setTargetType(feature)
                    .convert(star);

            // then
            Assertions.assertSame(eEnum.getEEnumLiteral("star"), value);
        }
    }

    @Nested
    @DisplayName("given a type whose attributes have default values")
    public class GivenATypeWithDefaults {
        private final ClassDefinition definition = DynamicEClassProviderTest.createTypeWithDefaults();

        @Test
        public void anInstanceWithoutValuesGetsTheDefaults()
                throws ReflectiveOperationException {
            // given
            final DynamicEClassProvider provider = new DynamicEClassProvider();
            final ValueConverter converter = converterWith(provider);
            final Instance instance = instanceOf(definition);

            // when
            final EObject object = (EObject) converter.convert(instance);

            // then
            final EClass eClass = object.eClass();
            final EStructuralFeature count = eClass.getEStructuralFeature("count");
            final EStructuralFeature rate = eClass.getEAllStructuralFeatures()
                                                  .stream()
                                                  .filter(f -> "rate".equals(f.getName()))
                                                  .findFirst()
                                                  .get();
            final EStructuralFeature topology = eClass.getEStructuralFeature("topology");
            final EEnumLiteral star = ((EEnum) topology.getEType()).getEEnumLiteral("star");

            Assertions.assertEquals(10, object.eGet(count));
            // EMF reports a value equal to the default value literal as not set
            Assertions.assertFalse(object.eIsSet(count));
            Assertions.assertEquals(1.0, object.eGet(rate));
            Assertions.assertSame(star, object.eGet(topology));
            Assertions.assertFalse(object.eIsSet(eClass.getEStructuralFeature("name")));
        }

        @Test
        public void aSpecifiedValueWinsOverTheDefault() throws ReflectiveOperationException {
            // given
            final AttributeDefinition count = definition.findAttribute("count");

            final Attribute attribute = ExpressionsFactory.eINSTANCE.createAttribute();
            attribute.setDefinition(count);
            attribute.setValue(DynamicEClassProviderTest.integer(3));
            final Instance instance = instanceOf(definition);
            instance.getAttributes().add(attribute);

            final ValueConverter converter = converterWith(new DynamicEClassProvider());

            // when
            final EObject object = (EObject) converter.convert(instance);

            // then
            Assertions.assertEquals(3, object.eGet(object.eClass().getEStructuralFeature("count")));
        }
    }

    @Nested
    @DisplayName("given an attribute of type path and constants with paths")
    public class GivenConstantPaths {
        private final PathExpression path = path("../features");

        private final ConstantDefinition constant = constant(path);

        @Test
        public void aConstantCanHoldAllPaths() {
            // given
            final ValueDefinitionReference first = referenceTo(constant);
            final ArrayExpression array = arrayOf(first);
            final ConstantDefinition paths = constant(array);
            final ValueDefinitionReference reference = referenceTo(paths);
            final EReference attribute = pathAttribute(-1);
            final ValueConverter converter = new ValueConverter().setTargetType(attribute);

            // when
            final Object value = converter.convert(reference);

            // then
            Assertions.assertEquals(List.of(path), value);
        }

        @Test
        public void aConstantThatNamesAnotherOneHasItsPath() {
            // given
            final ValueDefinitionReference inner = referenceTo(constant);
            final ConstantDefinition other = constant(inner);
            final ValueDefinitionReference reference = referenceTo(other);
            final EReference attribute = pathAttribute(1);
            final ValueConverter converter = new ValueConverter().setTargetType(attribute);

            // when
            final Object value = converter.convert(reference);

            // then
            Assertions.assertSame(path, value);
        }

        @Test
        public void anArrayHoldsConstantsAndWrittenPaths() {
            // given
            final PathExpression written = path("..");
            final ValueDefinitionReference reference = referenceTo(constant);
            final ArrayExpression array = arrayOf(reference, written);
            final EReference attribute = pathAttribute(-1);
            final ValueConverter converter = new ValueConverter().setTargetType(attribute);

            // when
            final Object value = converter.convert(array);

            // then
            Assertions.assertEquals(List.of(path, written), value);
        }

        private static ArrayExpression arrayOf(final Expression... values) {
            final ArrayExpression array = ExpressionsFactory.eINSTANCE.createArrayExpression();
            array.getValues().addAll(List.of(values));

            return array;
        }

        private static ConstantDefinition constant(final Expression value) {
            final ConstantDefinition constant = DefinitionsFactory.eINSTANCE.createConstantDefinition();
            constant.setName("constant");
            constant.setValue(value);

            return constant;
        }

        private static PathExpression path(final String text) {
            final PathExpression path = ExpressionsFactory.eINSTANCE.createPathExpression();
            path.setPath(text);

            return path;
        }

        /**
         * @param upperBound The number of paths that the attribute holds at most, -1 for a list.
         */
        private static EReference pathAttribute(final int upperBound) {
            final EReference attribute = EcoreFactory.eINSTANCE.createEReference();
            attribute.setName("value");
            attribute.setEType(ExpressionsPackage.Literals.PATH_EXPRESSION);
            attribute.setUpperBound(upperBound);

            return attribute;
        }

        private static ValueDefinitionReference referenceTo(final ConstantDefinition constant) {
            final ValueDefinitionReference reference = ExpressionsFactory.eINSTANCE.createValueDefinitionReference();
            reference.setDefinition(constant);

            return reference;
        }

        @Test
        public void theAttributeGetsThePathOfTheConstant() {
            // given
            final ValueDefinitionReference reference = referenceTo(constant);
            final EReference attribute = pathAttribute(1);
            final ValueConverter converter = new ValueConverter().setTargetType(attribute);

            // when
            final Object value = converter.convert(reference);

            // then
            Assertions.assertSame(path, value);
        }
    }
}
