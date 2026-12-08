package de.evoal.optimisation.main.constraints;

import java.util.List;
import java.util.Map;

import org.apache.commons.math3.util.Pair;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EStructuralFeature;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.core.api.dynamic.EClassProvider;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.DataDescription;
import de.evoal.languages.v202704.base.expressions.ExpressionsFactory;
import de.evoal.languages.v202704.base.expressions.TypeDefinitionReference;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;
import de.evoal.languages.v202704.ol.MinimiseGoal;
import de.evoal.languages.v202704.ol.OLFactory;
import de.evoal.languages.v202704.ol.ProblemInstance;

import de.evoal.optimisation.api.constraints.Constraint;
import de.evoal.optimisation.api.constraints.Constraints;
import de.evoal.optimisation.api.correlations.Correlation;
import de.evoal.optimisation.api.correlations.CorrelationKind;
import de.evoal.optimisation.api.correlations.CorrelationRange;
import de.evoal.optimisation.api.correlations.Correlations;

/**
 * The parameters of the declarations in the {@code constraints} section of a DDL module: the
 *   {@link ConstraintCompiler} and the {@link CorrelationCompiler} compute them and reject values
 *   of the wrong kind. The problem searches for {@code x0}, {@code x1} and the ordinal enum
 *   {@code s}, and minimises {@code y}.
 */
public class DeclarationParametersTest {
    /**
     * The features of a problem.
     *
     * @param searched The search features.
     * @param objectives The objectives.
     */
    private record Features(List<EStructuralFeature> searched, List<EStructuralFeature> objectives) {
        private static Features of(final String declaration) {
            final String text = """
                    import "definitions" from 'de.evoal.optimisation.constraint';

                    module test {
                        types:
                            ordinal enum 'size' ( small, large );

                        data:
                            quotient real data 'x0';
                            quotient real data 'x1';
                            quotient real data 'y';
                            data 's' of enum 'size';

                        constraints:
                            %s;
                    }
                    """.formatted(declaration);
            final DataDescriptionModule module = LanguageHelper.parse("test.ddl", text);
            final List<DataDescription> descriptions = module.getDescriptions();

            final TypeDefinitionReference x0 = reference(descriptions.get(0));
            final TypeDefinitionReference x1 = reference(descriptions.get(1));
            final TypeDefinitionReference y = reference(descriptions.get(2));
            final TypeDefinitionReference s = reference(descriptions.get(3));
            final MinimiseGoal goal = OLFactory.eINSTANCE.createMinimiseGoal();
            goal.setData(y);
            final ProblemInstance problem = OLFactory.eINSTANCE.createProblemInstance();
            problem.getSearchSpace().add(x0);
            problem.getSearchSpace().add(x1);
            problem.getSearchSpace().add(s);
            problem.getOptimisationSpace().add(goal);

            final Pair<EClass, EClass> spaces = new EClassProvider(new DynamicEClassProvider()).eClassFor(problem);
            final List<EStructuralFeature> searched = spaces.getFirst().getEAllStructuralFeatures();
            final List<EStructuralFeature> objectives = spaces.getSecond().getEAllStructuralFeatures();

            return new Features(searched, objectives);
        }

        private static TypeDefinitionReference reference(final DataDescription description) {
            final TypeDefinitionReference reference = ExpressionsFactory.eINSTANCE.createTypeDefinitionReference();
            reference.setDefinition(description);

            return reference;
        }
    }

    private static Constraints constraints(final String declaration) {
        final Features features = Features.of(declaration);
        final ConstraintCompiler compiler = new ConstraintCompiler(new EAnnotationHelper());

        return compiler.compile(features.searched(), features.objectives());
    }

    private static Correlations correlations(final String declaration) {
        final Features features = Features.of(declaration);
        final CorrelationCompiler compiler = new CorrelationCompiler(new EAnnotationHelper());

        return compiler.compile(features.searched(), features.objectives());
    }

    private static void assertRejected(final Executable compilation, final String... parts) {
        final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class, compilation);

        for(final String part : parts) {
            Assertions.assertTrue(e.getMessage().contains(part), e.getMessage());
        }
    }

    @Nested
    @DisplayName("given parameters with operators")
    public class GivenOperators {
        @Test
        public void theCoefficientOfACorrelationIsComputed() {
            // when
            final Correlation correlation = correlations("correlation(data 'x0', data 'x1', -(1 / 2))").all()
                                                                                                      .getFirst();

            // then
            Assertions.assertEquals(-0.5, correlation.coefficient());
        }

        @Test
        public void theBoundsOfARangeAreComputed() {
            // when
            final Correlation correlation = correlations(
                    "'ranged-correlation'(data 'x0', range(1 / 2, 2), data 'x1', range(-1 - 1, 2 * 3), 0.9)").all()
                                                                                                            .getFirst();

            // then
            final CorrelationRange expectedFirst = new CorrelationRange(0.5, 2.0);
            final CorrelationRange expectedSecond = new CorrelationRange(-2.0, 6.0);
            Assertions.assertEquals(expectedFirst, correlation.firstRange());
            Assertions.assertEquals(expectedSecond, correlation.secondRange());
        }

        @Test
        public void theGroupOfAConstraintIsComputed() {
            // when
            final Constraint constraint = constraints("constraint(data 'x0' < data 'x1', \"a\" + \"b\")").get(1);

            // then
            Assertions.assertEquals("ab", constraint.group());
        }

        @Test
        public void theStandardDeviationIsComputed() {
            // given
            final String declarations = "'standard-deviation'(data 'x0', 1 / 4); "
                                        + "constraint(data 'x0' < data 'x1', \"strict\")";

            // when
            final Constraint constraint = constraints(declarations).get(1);

            // then
            final Map<EStructuralFeature, Double> deviations = constraint.deviations();
            Assertions.assertEquals(List.of(0.25), List.copyOf(deviations.values()));
        }
    }

    @Nested
    @DisplayName("given an ordinal enum")
    public class GivenAnOrdinalEnum {
        @Test
        public void aConstraintRejectsIt() {
            // given
            final String declaration = "constraint(data 's' < data 'x1', \"strict\")";

            // when, then
            assertRejected(() -> constraints(declaration),
                           "The constraint 'data 's' < data 'x1''",
                           "the data 's' is an enum, and a constraint can only use numbers.");
        }

        @Test
        public void aCorrelationIsOneOfRanks() {
            // when
            final Correlation correlation = correlations("correlation(data 's', data 'x1', 0.5)").all()
                                                                                                .getFirst();

            // then
            Assertions.assertEquals(CorrelationKind.RANK, correlation.kind());
        }
    }

    @Nested
    @DisplayName("given parameters of the wrong kind")
    public class GivenTheWrongKind {
        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"1", "data 'x0'", "range(1, 2)", "path \"a\""})
        public void aGroupThatIsNoStringIsRejected(final String group) {
            // given
            final String declaration = "constraint(data 'x0' < data 'x1', " + group + ")";

            // when, then
            assertRejected(() -> constraints(declaration),
                           "The group of the constraint 'data 'x0' < data 'x1''",
                           "'" + group + "' is no string.");
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"\"a\"", "data 'x0'", "range(1, 2)", "path \"a\""})
        public void aDeviationThatIsNoNumberIsRejected(final String deviation) {
            // given
            final String declaration = "'standard-deviation'(data 'x0', " + deviation + ")";

            // when, then
            assertRejected(() -> constraints(declaration),
                           "The standard deviation ''standard-deviation'(",
                           "'" + deviation + "' is no number.");
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"1", "data 'x1' + 1", "range(1, 2)", "path \"a\""})
        public void aFeatureThatIsNoDataIsRejected(final String feature) {
            // given
            final String correlation = "correlation(data 'x0', " + feature + ", 0.5)";
            final String deviation = "'standard-deviation'(" + feature + ", 0.5)";

            // when, then
            assertRejected(() -> correlations(correlation), "The correlation '", "'" + feature + "' is no data.");
            assertRejected(() -> constraints(deviation), "The standard deviation '", "'" + feature + "' is no data.");
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"\"a\"", "data 'x0'", "range(1, 2)", "path \"a\""})
        public void aCoefficientThatIsNoNumberIsRejected(final String coefficient) {
            // given
            final String declaration = "correlation(data 'x0', data 'x1', " + coefficient + ")";

            // when, then
            assertRejected(() -> correlations(declaration),
                           "The correlation '",
                           "'" + coefficient + "' is no number.");
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"1", "data 'x0'", "[1, 2]", "range(1, 2)", "path \"a\""})
        public void aBuildingBlockThatIsNoArrayOfDataIsRejected(final String features) {
            // given
            final String declaration = "'building-block'(" + features + ")";

            // when, then
            assertRejected(() -> correlations(declaration),
                           "The building block '",
                           "'" + features + "' is no array of data");
        }
    }
}
