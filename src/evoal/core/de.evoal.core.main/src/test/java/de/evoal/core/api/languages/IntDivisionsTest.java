package de.evoal.core.api.languages;

import java.util.List;
import java.util.Map;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.dynamic.ValueConverter;
import de.evoal.core.api.ecore.info.ConstraintAnnotations;
import de.evoal.core.api.languages.base.DynamicSwitch;
import de.evoal.core.api.languages.paths.PathEvaluator;
import de.evoal.core.api.validation.constraints.ConstraintCheck;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.core.main.validation.constraints.MultiVariateChecker;
import de.evoal.languages.interpreter.ConstantEvaluator;
import de.evoal.languages.interpreter.IntDivisions;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.base.definitions.ConstantDefinition;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.languages.v202704.dl.DefinitionModule;

/**
 * The fraction of a division of integers is cut where an {@code int} is expected, as in the Langium packages
 *   ({@code types.test.ts}, {@code interpreter.test.ts}): only the value of the whole expression is cut, a whole
 *   value keeps its type, and an array of {@code int} cuts each element ({@link IntDivisions}).
 */
public class IntDivisionsTest {
    /**
     * The constants of the tests, {@code 'probe'} with the expression of a test.
     */
    private static final String MODULE = """
            module test {
                const int 'three' := 3;
                const real 'half' := 0.5;
                const int 'cut' := 5 / 2;
                const int 'whole' := 10 / 2;
                const real 'fraction' := 5 / 2;
                const array int 'cuts' := [5 / 2, 1];
                const int 'negative' := 0 - 5 / 2;
                const int 'top' := 1 / 2 * 4;
                def int 'count'();

                type 't' {
                    'n' : int;
                    'ns' : array int;
                    'r' : real;
                }

                const real 'probe' := %s;
                const instance 't' 'instance' := 't' { 'n' := 5 / 2; 'ns' := [5 / 2, 3]; 'r' := 5 / 2; };
            }
            """;

    private static ConstantDefinition constant(final DefinitionModule module, final String name) {
        return module.getConstants()
                     .stream()
                     .filter(constant -> name.equals(constant.getName()))
                     .findFirst()
                     .orElseThrow();
    }

    private static DefinitionModule module(final String probe) {
        return LanguageHelper.parse("test.dl", MODULE.formatted(probe));
    }

    private static Expression probe(final String expression) {
        return constant(module(expression), "probe").getValue();
    }

    @Nested
    @DisplayName("given an expression")
    public class GivenAnExpression {
        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"1 / 2", "'three' / 2 * 4", "5 / 2 + 5 / 2", "0 - 1 / 2", "'count'() / 2",
                                "1 / 2 ^ 2"})
        public void anExpressionWithADivisionOfIntegersIsAnIntDivision(final String expression) {
            Assertions.assertTrue(IntDivisions.isIntDivision(probe(expression)), expression);
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"1 + 2", "2 * 3", "2 ^ 3", "7 % 2", "1.0 / 2", "1 / 2 + 1.0", "'half' / 2",
                                "1500m / 2", "\"a\" + 1 / 2", "'cut'", "'cuts'", "5"})
        public void anotherExpressionIsNoIntDivision(final String expression) {
            Assertions.assertFalse(IntDivisions.isIntDivision(probe(expression)), expression);
        }
    }

    @Nested
    @DisplayName("given a value where an int is expected")
    public class GivenAValue {
        @Test
        public void aFractionIsCutTowardsZero() {
            Assertions.assertEquals(2, IntDivisions.withoutFraction(2.5));
            Assertions.assertEquals(-2, IntDivisions.withoutFraction(-2.5));
            Assertions.assertEquals(0, IntDivisions.withoutFraction(-0.5));
        }

        @Test
        public void aWholeNumberKeepsItsValueAndType() {
            Assertions.assertEquals(5.0, IntDivisions.withoutFraction(5.0));
            Assertions.assertEquals(5, IntDivisions.withoutFraction(5));
        }

        @Test
        public void aValueOutsideOfIntIsKept() {
            Assertions.assertEquals(2.5e9 + 0.5, IntDivisions.withoutFraction(2.5e9 + 0.5));
            Assertions.assertEquals(Double.POSITIVE_INFINITY, IntDivisions.withoutFraction(Double.POSITIVE_INFINITY));
        }
    }

    @Nested
    @DisplayName("given constants of the DL (ConstantEvaluator)")
    public class GivenConstants {
        @ParameterizedTest(name = "{0} is {1}")
        @CsvSource(delimiter = '|', value = {"'cut' | 2", "'cut' * 2 | 4", "'whole' | 5.0", "'fraction' | 2.5",
                                             "'negative' | -2", "'top' | 2.0"})
        public void aConstantOfTypeIntIsCut(final String expression, final String expected) {
            // when
            final Object value = new ConstantEvaluator().doSwitch(probe(expression));

            // then
            Assertions.assertEquals(expected, String.valueOf(value));
        }

        @Test
        public void anArrayOfIntCutsEachElement() {
            // when
            final Object value = new ConstantEvaluator().doSwitch(probe("'cuts'"));

            // then
            Assertions.assertEquals(List.of(2, 1), value);
        }

        @Test
        public void theEvaluatorsOfARunCutAsWell() {
            // given
            final Expression expression = probe("'cut'");

            // when
            final Object dynamic = new DynamicSwitch(Map.of(), Map.of()).doSwitch(expression);
            final Object converted = new ValueConverter().doSwitch(expression);

            // then
            Assertions.assertEquals(2, dynamic);
            Assertions.assertEquals(2, converted);
        }
    }

    @Nested
    @DisplayName("given an attribute of type int (ValueConverter)")
    public class GivenAnIntAttribute {
        private static EStructuralFeature feature(final boolean isMany) {
            final EStructuralFeature feature = EcoreFactory.eINSTANCE.createEAttribute();
            feature.setName("n");
            feature.setEType(EcorePackage.Literals.EINT);
            feature.setUpperBound(isMany ? -1 : 1);

            return feature;
        }

        private static Object convert(final String expression, final boolean isMany) {
            return new ValueConverter().setTargetType(feature(isMany))
                                       .convert(probe(expression));
        }

        @ParameterizedTest(name = "{0} is {1}")
        @CsvSource(delimiter = '|', value = {"5 / 2 | 2", "0 - 5 / 2 | -2", "'three' / 2 | 1", "1 / 2 + 1 | 1",
                                             "1 / 2 * 4 | 2", "10 / 2 | 5", "'cut' | 2"})
        public void theFractionOfADivisionOfIntegersIsCut(final String expression, final int expected) {
            Assertions.assertEquals(expected, convert(expression, false));
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"2.5", "5.0 / 2", "'half' * 3"})
        public void anotherFractionIsRejected(final String expression) {
            Assertions.assertThrows(IllegalArgumentException.class, () -> convert(expression, false));
        }

        @Test
        public void anArrayOfIntCutsEachElement() {
            Assertions.assertEquals(List.of(2, 0, 3), convert("[5 / 2, 1 / 2, 3]", true));
            Assertions.assertEquals(List.of(2, 1), convert("'cuts'", true));
        }

        @Test
        public void anAttributeOfTypeRealIsNotCut() {
            // given
            final EStructuralFeature real = EcoreFactory.eINSTANCE.createEAttribute();
            real.setName("r");
            real.setEType(EcorePackage.Literals.EDOUBLE);

            // when
            final Object value = new ValueConverter().setTargetType(real)
                                                     .convert(probe("5 / 2"));

            // then
            Assertions.assertEquals(2.5, value);
        }
    }

    @Nested
    @DisplayName("given an annotation or a default of type int")
    public class GivenAnnotationsAndDefaults {
        private final DefinitionModule module = LanguageHelper.parse("test.dl", """
                import "definitions" from 'de.evoal.core.constraints';

                module test {
                    type 't' {
                        @MaximumNumberOfElements { bound := 5 / 2; }
                        'ns' : array int;
                        'n' : int := 7 / 2;
                        'r' : real := 7 / 2;
                    }
                }
                """);

        private final ClassDefinition type = module.getTypes().getFirst();

        @Test
        public void theValueOfAnAttributeOfAnAnnotationIsCut() {
            // given
            final Instance annotation = type.findAttribute("ns")
                                            .getConstraints()
                                            .getFirst();

            // when
            final Object bound = ConstraintAnnotations.valueOf(annotation, "bound");

            // then
            Assertions.assertEquals(2, bound);
        }

        @Test
        public void theDefaultValueLiteralOfAnIntIsCut() {
            // when
            final EClass eClass = new DynamicEClassProvider().toEClass(type);

            // then
            Assertions.assertEquals("3", eClass.getEStructuralFeature("n").getDefaultValueLiteral());
            Assertions.assertEquals("3.5", eClass.getEStructuralFeature("r").getDefaultValueLiteral());
        }
    }

    @Nested
    @DisplayName("given a constraint that refers to an attribute of type int (MultiVariateChecker)")
    public class GivenAConstraint {
        @ParameterizedTest(name = "{0}")
        @CsvSource(delimiter = '|', value = {"self.'n' = 2 | true", "self.'n' = 2.5 | false",
                                             "self.'r' = 2.5 | true"})
        public void theValueOfTheAttributeIsCut(final String condition, final boolean isSatisfied) {
            // given
            final DefinitionModule module = LanguageHelper.parse("test.dl", """
                    import "definitions" from 'de.evoal.core.constraints';

                    module test {
                        @MultiVariateConstraint { 'expression' := %s; }
                        type 't' {
                            'n' : int;
                            'r' : real;
                        }

                        const instance 't' 'i' := 't' { 'n' := 5 / 2; 'r' := 5 / 2; };
                    }
                    """.formatted(condition));
            final Expression expression = module.getTypes()
                                                .getFirst()
                                                .getConstraints()
                                                .getFirst()
                                                .findAttribute("expression")
                                                .getValue();
            final Object instance = module.getConstants().getFirst().getValue();

            // when
            final ConstraintCheck check = new MultiVariateChecker(expression).check(instance);

            // then
            Assertions.assertEquals(isSatisfied, check instanceof ConstraintCheck.Satisfied, check::toString);
        }
    }

    @Nested
    @DisplayName("given a path to an attribute of type int (PathEvaluator)")
    public class GivenAPath {
        private final Instance instance = (Instance) constant(module("1"), "instance").getValue();

        @Test
        public void theValueOfAnIntIsCut() {
            Assertions.assertEquals(List.of(2), PathEvaluator.evaluate("n", instance));
        }

        @Test
        public void eachElementOfAnArrayOfIntIsCut() {
            Assertions.assertEquals(List.of(2, 3), PathEvaluator.evaluate("ns", instance));
        }

        @Test
        public void theValueOfARealIsNotCut() {
            Assertions.assertEquals(List.of(2.5), PathEvaluator.evaluate("r", instance));
        }
    }
}
