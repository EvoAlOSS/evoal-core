package de.evoal.optimisation.local_search.main;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import de.evoal.core.api.ecore.info.BoundaryExtractor;
import de.evoal.core.api.ecore.info.BoundaryExtractor.Bound;
import de.evoal.core.api.ecore.info.BoundaryExtractor.Extracted;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.AttributeDefinition;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.dl.DefinitionModule;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.optimisation.api.fitness.FitnessComponent;
import de.evoal.optimisation.api.fitness.FitnessComponentRequirements;
import de.evoal.optimisation.api.fitness.FitnessLayout;

/**
 * The bounds and requirements that {@code optimisation.dl} declares.
 */
public class ConfigurationBoundsTest {
    private final DefinitionModule module =
            LanguageHelper.loadFromClasspath("de/evoal/optimisation/local_search/optimisation.dl");

    private Extracted boundsOf(final String type, final String attribute) {
        final AttributeDefinition definition = typeOf(type).findAttribute(attribute);

        return BoundaryExtractor.extract(definition);
    }

    private void checkComponents(final String type, final int components) throws InitializationException {
        final List<FitnessComponent> named = IntStream.range(0, components)
                                                      .mapToObj(index -> FitnessComponent.named("f" + index))
                                                      .toList();
        final FitnessLayout layout = new FitnessLayout(named);
        final ClassDefinition definition = typeOf(type);
        final List<ClassDefinition> types = List.of(definition);

        FitnessComponentRequirements.check(types, layout);
    }

    private static Extracted lower(final double value, final boolean inclusive) {
        final Bound bound = new Bound(value, inclusive);
        final Optional<Bound> lower = Optional.of(bound);
        final Optional<Bound> upper = Optional.empty();

        return new Extracted(lower, upper);
    }

    private ClassDefinition typeOf(final String name) {
        return module.getTypes()
                     .stream()
                     .filter(type -> name.equals(type.getName()))
                     .findFirst()
                     .orElseThrow();
    }

    @Nested
    @DisplayName("given the accepting strategies")
    class AcceptingStrategies {
        @Test
        public void theInitialTemperatureIsPositive() {
            // when
            final Extracted bounds = boundsOf("simulated-annealing", "initial-temperature");

            // then
            final Extracted expected = lower(0.0, false);
            Assertions.assertEquals(expected, bounds);
        }

        @Test
        public void theInitialThresholdIsNotNegative() {
            // when
            final Extracted bounds = boundsOf("threshold-accepting", "initial-threshold");

            // then
            final Extracted expected = lower(0.0, true);
            Assertions.assertEquals(expected, bounds);
        }
    }

    @Nested
    @DisplayName("given the block evaluation")
    class BlockEvaluation {
        @Test
        public void theBlockSizeIsAtLeastOneWithoutAnUpperBound() {
            // when
            final Extracted bounds = boundsOf("block-evaluation", "block-size");

            // then: the warning for 1 does not bound the space
            final Extracted expected = lower(1.0, true);
            Assertions.assertEquals(expected, bounds);
        }
    }

    @Nested
    @DisplayName("given the decreasing functions")
    class DecreasingFunctions {
        @Test
        public void theArithmeticRateIsNotNegative() {
            // when
            final Extracted bounds = boundsOf("arithmetic-decrease", "rate");

            // then
            final Extracted expected = lower(0.0, true);
            Assertions.assertEquals(expected, bounds);
        }

        @Test
        public void theGeometricRateIsBetweenZeroAndOne() {
            // when
            final Extracted bounds = boundsOf("geometric-decrease", "decrease-rate");

            // then
            final Bound zero = new Bound(0.0, true);
            final Bound one = new Bound(1.0, true);
            final Optional<Bound> lower = Optional.of(zero);
            final Optional<Bound> upper = Optional.of(one);
            final Extracted expected = new Extracted(lower, upper);
            Assertions.assertEquals(expected, bounds);
        }
    }

    @Nested
    @DisplayName("given a fitness with one component")
    class OneComponent {
        @Test
        public void theMetropolisCriterionAcceptsIt() {
            Assertions.assertDoesNotThrow(() -> checkComponents("metropolis-criterion", 1));
        }

        @Test
        public void thresholdAcceptingAcceptsIt() {
            Assertions.assertDoesNotThrow(() -> checkComponents("threshold-accepting", 1));
        }
    }

    @Nested
    @DisplayName("given a fitness with two components")
    class TwoComponents {
        @Test
        public void hillClimbingAcceptsIt() {
            Assertions.assertDoesNotThrow(() -> checkComponents("hill-climber", 2));
        }

        @Test
        public void theMetropolisCriterionRejectsIt() {
            // when
            final Executable check = () -> checkComponents("metropolis-criterion", 2);

            // then
            Assertions.assertThrows(InitializationException.class, check);
        }

        @Test
        public void thresholdAcceptingRejectsIt() {
            // when
            final Executable check = () -> checkComponents("threshold-accepting", 2);

            // then
            Assertions.assertThrows(InitializationException.class, check);
        }
    }
}
