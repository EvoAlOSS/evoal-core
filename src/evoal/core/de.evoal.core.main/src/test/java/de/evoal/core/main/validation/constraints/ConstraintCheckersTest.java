package de.evoal.core.main.validation.constraints;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;

import org.eclipse.emf.ecore.EObject;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.base.definitions.DefinitionsFactory;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.languages.v202704.dl.DefinitionModule;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.dynamic.ValueConverter;
import de.evoal.core.api.validation.constraints.ConfigurationChecker;
import de.evoal.core.api.validation.constraints.ConfiguredChecker;
import de.evoal.core.api.validation.constraints.ConstraintCheck;
import de.evoal.core.api.validation.constraints.ConstraintCheckerComponent;
import de.evoal.core.api.validation.constraints.ConstraintCheckers;
import de.evoal.core.api.validation.constraints.RuntimeChecker;
import de.evoal.core.api.validation.constraints.Severity;
import de.evoal.core.junit.dsl.LanguageHelper;

/**
 * The checkers of the boundary and element-count annotations in both roles, on computed values
 *   of the configuration and on values of a run, and the roles that {@link ConstraintCheckers}
 *   creates the checkers for.
 */
public class ConstraintCheckersTest {
    private static void assertNotCheckable(final ConstraintCheck result) {
        Assertions.assertInstanceOf(ConstraintCheck.NotCheckable.class, result, result.toString());
    }

    private static void assertSatisfied(final ConstraintCheck result) {
        Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, result, result.toString());
    }

    private static String assertViolated(final ConstraintCheck result) {
        return Assertions.assertInstanceOf(ConstraintCheck.Violated.class, result, result.toString()).message();
    }

    @Nested
    @DisplayName("given an inclusive lower boundary of 0")
    public class GivenAnInclusiveLowerBoundary {
        private final LowerBoundaryChecker checker = new LowerBoundaryChecker(0, true);

        @Test
        public void anIntegerBoundIsComparedWithAReal() {
            // when
            final ConstraintCheck check = checker.check(1.0E-9);

            // then
            assertSatisfied(check);
        }

        @Test
        public void notANumberIsRejected() {
            // when
            final ConstraintCheck check = checker.check(Double.NaN);

            // then
            assertViolated(check);
        }

        @Test
        public void smallerValuesAreRejected() {
            // when
            final ConstraintCheck check = checker.check(-1);

            // then
            Assertions.assertEquals("is -1, but must be >= 0", assertViolated(check));
        }

        @Test
        public void theBoundIsAccepted() {
            // when
            final ConstraintCheck integer = checker.check(0);
            final ConstraintCheck real = checker.check(0.0);

            // then
            assertSatisfied(integer);
            assertSatisfied(real);
        }
    }

    @Nested
    @DisplayName("given an exclusive lower boundary of 0.0")
    public class GivenAnExclusiveLowerBoundary {
        private final LowerBoundaryChecker checker = new LowerBoundaryChecker(0.0, false);

        @Test
        public void largerValuesAreAccepted() {
            // when
            final ConstraintCheck check = checker.check(1.0E-9);

            // then
            assertSatisfied(check);
        }

        @Test
        public void theBoundIsRejected() {
            // when
            final ConstraintCheck check = checker.check(0.0);

            // then
            Assertions.assertEquals("is 0.0, but must be > 0.0", assertViolated(check));
        }
    }

    @Nested
    @DisplayName("given an exclusive lower boundary of 1.0 and an integer value")
    public class GivenAnIntegerOnAnExclusiveRealBoundary {
        @Test
        public void theIntegerIsComparedWithTheReal() {
            // given
            final LowerBoundaryChecker checker = new LowerBoundaryChecker(1.0, false);

            // when
            final ConstraintCheck check = checker.check(1);

            // then
            assertViolated(check);
        }
    }

    @Nested
    @DisplayName("given an upper boundary of 1.0")
    public class GivenAnUpperBoundary {
        @Test
        public void anExclusiveBoundRejectsTheBound() {
            // given
            final UpperBoundaryChecker checker = new UpperBoundaryChecker(1.0, false);

            // when
            final ConstraintCheck check = checker.check(1.0);

            // then
            Assertions.assertEquals("is 1.0, but must be < 1.0", assertViolated(check));
        }

        @Test
        public void anInclusiveBoundAcceptsTheBound() {
            // given
            final UpperBoundaryChecker checker = new UpperBoundaryChecker(1.0, true);

            // when
            final ConstraintCheck check = checker.check(1.0);

            // then
            assertSatisfied(check);
        }

        @Test
        public void largerValuesAreRejected() {
            // given
            final UpperBoundaryChecker checker = new UpperBoundaryChecker(1.0, true);

            // when
            final ConstraintCheck check = checker.check(1.3);

            // then
            Assertions.assertEquals("is 1.3, but must be <= 1.0", assertViolated(check));
        }
    }

    @Nested
    @DisplayName("given a boundary on an array")
    public class GivenABoundaryOnAnArray {
        @Test
        public void anEmptyArrayHasNoViolatingElement() {
            // given
            final LowerBoundaryChecker checker = new LowerBoundaryChecker(0.0, true);

            // when
            final ConstraintCheck check = checker.check(List.of());

            // then
            assertSatisfied(check);
        }

        @Test
        public void everyElementIsChecked() {
            // given
            final LowerBoundaryChecker checker = new LowerBoundaryChecker(0.0, true);

            // when
            final ConstraintCheck valid = checker.check(List.of(0.0, 1.0, 2.0));
            final ConstraintCheck invalid = checker.check(List.of(0.0, -1.0));

            // then
            assertSatisfied(valid);
            Assertions.assertEquals("has the element [1] = -1.0, but must be >= 0.0", assertViolated(invalid));
        }

        @Test
        public void nestedArraysAreChecked() {
            // given
            final UpperBoundaryChecker checker = new UpperBoundaryChecker(1.0, true);

            // when
            final ConstraintCheck check = checker.check(List.of(List.of(0.5), List.of(2.0)));

            // then
            Assertions.assertEquals("has the element [1][0] = 2.0, but must be <= 1.0", assertViolated(check));
        }
    }

    @Nested
    @DisplayName("given a value of the configuration that is only known during the run")
    public class GivenAValueOfTheRunInTheConfiguration {
        @Test
        public void aBoundaryCannotCheckADefinition() {
            // given a data reference, which ConstantEvaluator returns as its definition
            final LowerBoundaryChecker checker = new LowerBoundaryChecker(0.0, true);

            // when
            final ConstraintCheck check = checker.check(DefinitionsFactory.eINSTANCE.createAttributeDefinition());

            // then
            assertNotCheckable(check);
        }

        @Test
        public void anElementCountCannotCheckANonArray() {
            // given
            final MinimumNumberOfElementsChecker checker = new MinimumNumberOfElementsChecker(1);

            // when
            final ConstraintCheck check = checker.check(DefinitionsFactory.eINSTANCE.createAttributeDefinition());

            // then
            assertNotCheckable(check);
        }
    }

    @Nested
    @DisplayName("given a minimum and a maximum number of elements")
    public class GivenElementCounts {
        @Test
        public void aMaximumIsChecked() {
            // given
            final MaximumNumberOfElementsChecker checker = new MaximumNumberOfElementsChecker(2);

            // when
            final ConstraintCheck valid = checker.check(List.of(1, 2));
            final ConstraintCheck invalid = checker.check(List.of(1, 2, 3));

            // then
            assertSatisfied(valid);
            Assertions.assertEquals("has 3 elements, but may have at most 2", assertViolated(invalid));
        }

        @Test
        public void aMinimumIsChecked() {
            // given
            final MinimumNumberOfElementsChecker checker = new MinimumNumberOfElementsChecker(1);

            // when
            final ConstraintCheck valid = checker.check(List.of("a"));
            final ConstraintCheck invalid = checker.check(List.of());

            // then
            assertSatisfied(valid);
            Assertions.assertEquals("has 0 elements, but needs at least 1", assertViolated(invalid));
        }
    }

    @Nested
    @DisplayName("given a boundary that checks values of a run")
    public class GivenABoundaryAtRunTime {
        private final RuntimeChecker checker = new LowerBoundaryChecker(0.0, true);

        @Test
        public void aNumberIsChecked() {
            // when
            final ConstraintCheck valid = checker.checkRuntimeValue(0.5);
            final ConstraintCheck invalid = checker.checkRuntimeValue(-0.5);

            // then
            assertSatisfied(valid);
            Assertions.assertEquals("is -0.5, but must be >= 0.0", assertViolated(invalid));
        }

        @Test
        public void aValueThatIsNoNumberIsRejected() {
            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> checker.checkRuntimeValue("x"));

            // then
            Assertions.assertTrue(e.getMessage().contains("checks numbers"), e.getMessage());
        }

        @Test
        public void everyElementOfAListIsChecked() {
            // when
            final ConstraintCheck check = checker.checkRuntimeValue(List.of(1.0, -1.0));

            // then
            Assertions.assertEquals("has the element [1] = -1.0, but must be >= 0.0", assertViolated(check));
        }
    }

    @Nested
    @DisplayName("given a number of elements that is checked on values of a run")
    public class GivenAnElementCountAtRunTime {
        private final RuntimeChecker checker = new MaximumNumberOfElementsChecker(1);

        @Test
        public void aListIsChecked() {
            // when
            final ConstraintCheck valid = checker.checkRuntimeValue(List.of(1.0));
            final ConstraintCheck invalid = checker.checkRuntimeValue(List.of(1.0, 2.0));

            // then
            assertSatisfied(valid);
            Assertions.assertEquals("has 2 elements, but may have at most 1", assertViolated(invalid));
        }

        @Test
        public void aValueThatIsNoListIsRejected() {
            // when and then
            Assertions.assertThrows(IllegalArgumentException.class, () -> checker.checkRuntimeValue(1.0));
        }
    }

    /**
     * The annotated types of {@link #MODULE}, with checkers of {@code @MultiVariateConstraint} and
     *   {@code @Requires} and the annotations converted as in a run, but without CDI.
     */
    @Nested
    @DisplayName("given the checkers of annotations created for a role")
    public class GivenTheRoles {
        /**
         * One annotated type per case. The placeholder is the condition of {@code 'selecting'}.
         */
        private static final String MODULE = """
                import "definitions" from 'de.evoal.core.constraints';

                module test {
                    @MultiVariateConstraint {
                        'expression' := self.'lower' < self.'upper';
                        severity := Severity.warning;
                    }
                    type 'range' {
                        'lower' : real := 0.0;
                        'upper' : real := 1.0;
                    }

                    @MultiVariateConstraint { 'expression' := self.'lower' < 1.0 AND exists(path "../range"); }
                    type 'with-path' {
                        'lower' : real := 0.0;
                    }

                    @MultiVariateConstraint { 'expression' := %s; }
                    type 'selecting' {}

                    @Requires { selection := path "../range"; }
                    type 'requiring' {}

                    @Literature { keys := ["test"]; }
                    type 'cited' {}
                }
                """;

        /**
         * Creates the checkers of {@code @MultiVariateConstraint} and {@code @Requires}, and
         *   converts the annotations with a {@link ValueConverter} as a run does.
         */
        private final ConstraintCheckers checkers = new ConstraintCheckers() {
            @Override
            protected Optional<ConstraintCheckerComponent> componentNamed(final String name) {
                return switch(name) {
                    case "de.evoal.core.constraints.MultiVariateConstraint" -> Optional.of(new MultiVariateChecker());
                    case "de.evoal.core.constraints.Requires" -> Optional.of(new RequiresChecker());
                    default -> Optional.empty();
                };
            }

            @Override
            protected EObject configurationOf(final Instance annotation) {
                final ValueConverter converter = converter();

                return (EObject) converter.setTargetType(null)
                                          .convert(annotation);
            }
        };

        @Test
        public void aConditionOnAttributesHasBothRolesWithItsSeverity() throws InitializationException {
            // given
            final Instance range = annotationOf("range");

            // when
            final Optional<ConfiguredChecker<ConfigurationChecker>> configuration = checkers.forConfiguration(range);
            final Optional<ConfiguredChecker<RuntimeChecker>> runtime = checkers.forRuntime(range);

            // then
            Assertions.assertEquals(Severity.WARNING, configuration.orElseThrow().severity());
            Assertions.assertEquals(Severity.WARNING, runtime.orElseThrow().severity());
        }

        @ParameterizedTest
        @ValueSource(strings = {"path \"../range\" = path \"../range\"",
                                "count(path \"../range\") >= 0",
                                "exists(path \"../range\")",
                                "min(path \"../range/lower\") >= 0.0",
                                "max(path \"../range/lower\") >= 0.0"})
        public void aConditionOnTheConfigurationTreeFailsForTheRun(final String condition) {
            // given
            final Instance selecting = annotationOf("selecting", condition);

            // when
            final InitializationException e = Assertions.assertThrows(InitializationException.class,
                                                                      () -> checkers.forRuntime(selecting));

            // then
            Assertions.assertTrue(e.getMessage().contains("@MultiVariateConstraint"), e.getMessage());
            Assertions.assertTrue(e.getMessage().contains("configuration tree"), e.getMessage());
        }

        @Test
        public void aConditionWithAPathFailsForTheRun() throws InitializationException {
            // given
            final Instance withPath = annotationOf("with-path");

            // when
            final Optional<ConfiguredChecker<ConfigurationChecker>> configuration =
                    checkers.forConfiguration(withPath);
            final InitializationException e = Assertions.assertThrows(InitializationException.class,
                                                                      () -> checkers.forRuntime(withPath));

            // then
            Assertions.assertTrue(configuration.isPresent());
            Assertions.assertTrue(e.getMessage().startsWith("The annotation @MultiVariateConstraint cannot be checked "
                                                            + "at run time: "), e.getMessage());
            Assertions.assertTrue(e.getMessage().contains("'exists'"), e.getMessage());
        }

        @Test
        public void anAnnotationThatOnlyTheConfigurationChecksFailsForTheRun() throws InitializationException {
            // given
            final Instance requiring = annotationOf("requiring");

            // when
            final Optional<ConfiguredChecker<ConfigurationChecker>> configuration =
                    checkers.forConfiguration(requiring);
            final InitializationException e = Assertions.assertThrows(InitializationException.class,
                                                                      () -> checkers.forRuntime(requiring));

            // then
            Assertions.assertTrue(configuration.isPresent());
            Assertions.assertEquals("The annotation @Requires cannot be checked at run time: it is only checked when "
                                    + "the configuration is loaded.", e.getMessage());
        }

        @Test
        public void anAnnotationWithoutCheckerHasNoCheckerInEitherRole() throws InitializationException {
            // given
            final Instance cited = annotationOf("cited");

            // when
            final Optional<ConfiguredChecker<ConfigurationChecker>> configuration = checkers.forConfiguration(cited);
            final Optional<ConfiguredChecker<RuntimeChecker>> runtime = checkers.forRuntime(cited);

            // then
            Assertions.assertTrue(configuration.isEmpty());
            Assertions.assertTrue(runtime.isEmpty());
        }

        /**
         * @return The annotation of the type of the module, with the condition of
         *   {@code 'selecting'}.
         */
        private static Instance annotationOf(final String type, final String condition) {
            final String text = MODULE.formatted(condition);
            final DefinitionModule module = LanguageHelper.parse("test.dl", text);
            final ClassDefinition definition = module.getTypes()
                                                     .stream()
                                                     .filter(candidate -> type.equals(candidate.getName()))
                                                     .findFirst()
                                                     .orElseThrow();

            return definition.getConstraints()
                             .getFirst();
        }

        private static Instance annotationOf(final String type) {
            return annotationOf(type, "true");
        }

        /**
         * @return A converter whose (normally injected) provider of classes is set.
         */
        private static ValueConverter converter() {
            final ValueConverter converter = new ValueConverter();
            try {
                final Field field = ValueConverter.class.getDeclaredField("provider");
                field.setAccessible(true);
                field.set(converter, new DynamicEClassProvider());
            } catch(final ReflectiveOperationException e) {
                throw new IllegalStateException("Cannot set the provider of the converter.", e);
            }

            return converter;
        }

        @Test
        public void theConfigurationKeepsItsChecksOfTheConfigurationTree() throws InitializationException {
            // given
            final Instance selecting = annotationOf("selecting", "count(path \"../range\") >= 0");

            // when
            final Optional<ConfiguredChecker<ConfigurationChecker>> configuration =
                    checkers.forConfiguration(selecting);

            // then
            Assertions.assertEquals(Severity.ERROR, configuration.orElseThrow().severity());
            Assertions.assertInstanceOf(MultiVariateChecker.class, configuration.get().checker());
        }
    }
}
