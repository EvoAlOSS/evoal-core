package de.evoal.core.main.validation.constraints;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.languages.v202704.base.definitions.DefinitionsFactory;
import de.evoal.languages.v202704.base.definitions.RepresentationType;
import de.evoal.languages.v202704.base.definitions.ScaleType;
import de.evoal.languages.v202704.base.definitions.StructuredDataDescription;
import de.evoal.languages.v202704.base.expressions.Attribute;
import de.evoal.languages.v202704.base.expressions.Instance;
import de.evoal.languages.v202704.ol.AlgorithmInstance;
import de.evoal.languages.v202704.ol.OptimisationModule;

import de.evoal.core.api.validation.constraints.ConstraintCheck;
import de.evoal.core.junit.dsl.LanguageHelper;

/**
 * The checkers of {@code @RequiresScale}, {@code @RequiresRepresentation} and
 *   {@code @RequiresBoundaries} on {@code configuration.ol} in {@code de/evoal/core/test/paths}:
 *   the search variables x and y of the problem are quotient real data without boundaries. The
 *   'others' are 'bounded' (both sides), 'positive' (lower only) and 'colour' (nominal integer).
 */
public class FeatureRequirementCheckersTest {
    private static final String CONFIGURATION = "de/evoal/core/test/paths/configuration.ol";

    private static final String OTHERS = "../others";

    private static final String SEARCH_VARIABLES = "/algorithm/problem/searchSpace";

    private final OptimisationModule module = LanguageHelper.loadFromClasspath(CONFIGURATION);

    private final Instance mover = instanceAssignedTo(module, "mover");

    private static void assertViolated(final ConstraintCheck check, final String message) {
        final ConstraintCheck.Violated violated = Assertions.assertInstanceOf(ConstraintCheck.Violated.class, check);

        Assertions.assertEquals(message, violated.message());
    }

    /**
     * @return The instance that the algorithm of the module assigns to the attribute.
     */
    private static Instance instanceAssignedTo(final OptimisationModule module, final String attributeName) {
        final AlgorithmInstance algorithm = module.getAlgorithm();
        final Attribute attribute = algorithm.findAttribute(attributeName);

        return (Instance) attribute.getValue();
    }

    @Nested
    @DisplayName("given requirements on data of an ordinal enum")
    public class GivenAnEnum {
        private static final String ENUMS = "../enums";

        @Test
        public void itNeedsNoBoundaries() {
            // given
            final RequiresBoundariesChecker checker = new RequiresBoundariesChecker(ENUMS, true, true);

            // when
            final ConstraintCheck check = checker.check(mover);

            // then
            Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, check);
        }

        @Test
        public void itHasTheRepresentationEnum() {
            // given
            final RequiresRepresentationChecker enums =
                    new RequiresRepresentationChecker(ENUMS, List.of(RepresentationType.ENUM));
            final RequiresRepresentationChecker strings =
                    new RequiresRepresentationChecker(ENUMS, List.of(RepresentationType.STRING));

            // when
            final ConstraintCheck enumCheck = enums.check(mover);
            final ConstraintCheck stringCheck = strings.check(mover);

            // then
            Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, enumCheck);
            assertViolated(stringCheck, "needs string data, but 's' is enum data");
        }

        @Test
        public void itHasTheScaleOfItsEnum() {
            // given
            final RequiresScaleChecker ordinal = new RequiresScaleChecker(ENUMS, ScaleType.ORDINAL);
            final RequiresScaleChecker cardinal = new RequiresScaleChecker(ENUMS, ScaleType.CARDINAL);

            // when
            final ConstraintCheck ordinalCheck = ordinal.check(mover);
            final ConstraintCheck cardinalCheck = cardinal.check(mover);

            // then
            Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, ordinalCheck);
            Assertions.assertInstanceOf(ConstraintCheck.Violated.class, cardinalCheck);
        }
    }

    @Nested
    @DisplayName("given a boundary requirement on the mover")
    public class GivenABoundaryRequirement {
        @Test
        public void aBoundaryOnTheRequiredSideIsEnough() {
            // given
            // 'positive' passes with only a lower boundary, so 'colour' is the first violation
            final RequiresBoundariesChecker bothSides = new RequiresBoundariesChecker(OTHERS, true, true);
            final RequiresBoundariesChecker lowerSide = new RequiresBoundariesChecker(OTHERS, true, false);

            // when
            final ConstraintCheck bothSidesCheck = bothSides.check(mover);
            final ConstraintCheck lowerSideCheck = lowerSide.check(mover);

            // then
            assertViolated(bothSidesCheck,
                           "needs a lower and an upper boundary for its data, but 'positive' has no upper boundary");
            assertViolated(lowerSideCheck, "needs a lower boundary for its data, but 'colour' has no lower boundary");
        }

        @Test
        public void dataWithoutBoundariesIsRejected() {
            // given
            final RequiresBoundariesChecker checker = new RequiresBoundariesChecker(SEARCH_VARIABLES, true, true);

            // when
            final ConstraintCheck check = checker.check(mover);

            // then
            assertViolated(check,
                           "needs a lower and an upper boundary for its data, but 'x' has neither a lower nor an upper "
                           + "boundary");
        }

        @Test
        public void anEmptySelectionMeetsTheRequirement() {
            // given
            final RequiresBoundariesChecker checker = new RequiresBoundariesChecker("../unknown", true, true);

            // when
            final ConstraintCheck check = checker.check(mover);

            // then
            Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, check);
        }
    }

    @Nested
    @DisplayName("given a scale requirement on the mover")
    public class GivenAScaleRequirement {
        @Test
        public void aSelectionOfNoDataIsAViolation() {
            // given
            final RequiresScaleChecker checker = new RequiresScaleChecker("../swarm", ScaleType.NOMINAL);

            // when
            final ConstraintCheck check = checker.check(mover);

            // then
            final ConstraintCheck.Violated violated = Assertions.assertInstanceOf(ConstraintCheck.Violated.class,
                                                                                  check);
            Assertions.assertTrue(violated.message().contains("which is no data"), violated.message());
        }

        @Test
        public void scalesAreComparedInTheirOrder() {
            // given
            final RequiresScaleChecker quotient = new RequiresScaleChecker(SEARCH_VARIABLES, ScaleType.QUOTIENT);
            final RequiresScaleChecker cardinal = new RequiresScaleChecker(OTHERS, ScaleType.CARDINAL);
            final RequiresScaleChecker nominal = new RequiresScaleChecker(OTHERS, ScaleType.NOMINAL);

            // when
            final ConstraintCheck quotientCheck = quotient.check(mover);
            final ConstraintCheck cardinalCheck = cardinal.check(mover);
            final ConstraintCheck nominalCheck = nominal.check(mover);

            // then
            Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, quotientCheck);
            assertViolated(cardinalCheck, "needs data of at least cardinal scale, but 'colour' is nominal");
            Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, nominalCheck);
        }
    }

    @Nested
    @DisplayName("given a representation requirement on the mover")
    public class GivenARepresentationRequirement {
        @Test
        public void onlyAllowedRepresentationsAreAccepted() {
            // given
            final List<RepresentationType> realOnly = List.of(RepresentationType.REAL);
            final List<RepresentationType> realOrIntegerOnly = List.of(RepresentationType.REAL,
                                                                       RepresentationType.INTEGER);
            final RequiresRepresentationChecker real = new RequiresRepresentationChecker(SEARCH_VARIABLES, realOnly);
            final RequiresRepresentationChecker realOrInteger = new RequiresRepresentationChecker(OTHERS,
                                                                                                  realOrIntegerOnly);
            final RequiresRepresentationChecker othersReal = new RequiresRepresentationChecker(OTHERS, realOnly);

            // when
            final ConstraintCheck realCheck = real.check(mover);
            final ConstraintCheck realOrIntegerCheck = realOrInteger.check(mover);
            final ConstraintCheck othersRealCheck = othersReal.check(mover);

            // then
            Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, realCheck);
            Assertions.assertInstanceOf(ConstraintCheck.Satisfied.class, realOrIntegerCheck);
            assertViolated(othersRealCheck, "needs real data, but 'colour' is integer data");
        }
    }

    @Nested
    @DisplayName("given a structured data description")
    public class GivenAStructuredDataDescription {
        @Test
        public void boundaryAndScaleRequirementsAreMet() {
            // given
            // a model has no boundaries and no scale itself, its attributes are checked where they change
            final StructuredDataDescription model = DefinitionsFactory.eINSTANCE.createStructuredDataDescription();
            model.setName("policy");
            final RequiresBoundariesChecker boundaries = new RequiresBoundariesChecker(SEARCH_VARIABLES, true, true);
            final RequiresScaleChecker scale = new RequiresScaleChecker(SEARCH_VARIABLES, ScaleType.QUOTIENT);

            // when
            final Optional<String> boundaryProblem = boundaries.problemOf(model);
            final Optional<String> scaleProblem = scale.problemOf(model);

            // then
            Assertions.assertTrue(boundaryProblem.isEmpty());
            Assertions.assertTrue(scaleProblem.isEmpty());
        }
    }
}
