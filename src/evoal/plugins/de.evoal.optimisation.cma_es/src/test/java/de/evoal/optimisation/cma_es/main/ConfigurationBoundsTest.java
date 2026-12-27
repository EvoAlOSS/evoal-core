package de.evoal.optimisation.cma_es.main;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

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
            LanguageHelper.loadFromClasspath("de/evoal/optimisation/cma_es/optimisation.dl");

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

    private static Extracted interval(final double lowest,
                                      final boolean lowerInclusive,
                                      final double highest,
                                      final boolean upperInclusive) {
        final Bound lowerBound = new Bound(lowest, lowerInclusive);
        final Bound upperBound = new Bound(highest, upperInclusive);
        final Optional<Bound> lower = Optional.of(lowerBound);
        final Optional<Bound> upper = Optional.of(upperBound);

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
    @DisplayName("given a fitness with one component")
    class OneComponent {
        @Test
        public void cmaEsAcceptsIt() {
            // when
            final Executable check = () -> checkComponents("cma-es", 1);

            // then
            Assertions.assertDoesNotThrow(check);
        }
    }

    @Nested
    @DisplayName("given the strategy parameters")
    class Parameters {
        @Test
        public void theDampingParameterIsPositive() {
            // when
            final Extracted bounds = boundsOf("strategy-parameters", "d-sigma");

            // then
            final Bound zero = new Bound(0.0, false);
            final Optional<Bound> lower = Optional.of(zero);
            final Optional<Bound> upper = Optional.empty();
            final Extracted expected = new Extracted(lower, upper);
            Assertions.assertEquals(expected, bounds);
        }

        @ParameterizedTest(name = "{0} lies in its interval of the unit interval")
        @CsvSource({"c-sigma, false, false", "c-c, false, true", "c-1, true, true", "c-mu, true, true",
                    "c-m, false, true"})
        public void everyRateLiesInTheUnitInterval(final String attribute,
                                                   final boolean lowerInclusive,
                                                   final boolean upperInclusive) {
            // when
            final Extracted bounds = boundsOf("strategy-parameters", attribute);

            // then
            final Extracted expected = interval(0.0, lowerInclusive, 1.0, upperInclusive);
            Assertions.assertEquals(expected, bounds);
        }
    }

    @Nested
    @DisplayName("given the termination criteria")
    class Termination {
        @Test
        public void theLimitOfConditionCovLiesAboveOneAndBelowTheFloorOfTheCovarianceModels() {
            // when
            final Extracted bounds = boundsOf("cma-es-termination", "condition-cov");

            // then
            final Extracted expected = interval(1.0, false, 1.0e20, false);
            Assertions.assertEquals(expected, bounds);
        }
    }

    @Nested
    @DisplayName("given a fitness with two components that only the run knows")
    class TwoComponents {
        @Test
        public void cmaEsRejectsIt() {
            // given: evoal-lang rejects two goals without a scalarisation, so only a fitness
            // pipeline that the run computes, e.g. by a call, gives this layout

            // when
            final Executable check = () -> checkComponents("cma-es", 2);

            // then
            final InitializationException e = Assertions.assertThrows(InitializationException.class, check);
            Assertions.assertEquals("'cma-es' needs exactly 1 fitness component, but the fitness of the problem has "
                                    + "2. A scalarisation in the 'fitness-pipeline' (e.g. 'weighted-sum') reduces "
                                    + "the fitness to one component.", e.getMessage());
        }
    }
}
