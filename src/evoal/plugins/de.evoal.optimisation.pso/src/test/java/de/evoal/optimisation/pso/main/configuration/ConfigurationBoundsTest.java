package de.evoal.optimisation.pso.main.configuration;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.ol.OptimisationModule;

/**
 * The DL requirements and bounds of 'particle-swarm-optimisation', its swarms and its movers
 *   (#404), checked on the configurations of {@code de/evoal/optimisation/pso/test/bounds}. Each
 *   configuration differs from {@code valid.ol} or {@code arpso-valid.ol} in the values its
 *   name gives.
 */
public class ConfigurationBoundsTest {
    /**
     * @return The violated annotations of the configuration.
     */
    private static List<String> violationsOf(final String configuration) {
        final String file = "de/evoal/optimisation/pso/test/bounds/" + configuration + ".ol";
        final OptimisationModule module = LanguageHelper.loadFromClasspath(file);

        return ConstraintViolationsHelper.of(module);
    }

    @Nested
    @DisplayName("given a basic swarm within all bounds")
    class ValidBasicSwarm {
        @Test
        public void nothingIsViolated() {
            // when
            final List<String> violations = violationsOf("valid");

            // then
            Assertions.assertEquals(List.of(), violations);
        }
    }

    @Nested
    @DisplayName("given an ARPSO swarm within all bounds")
    class ValidArpsoSwarm {
        @Test
        public void nothingIsViolated() {
            // when
            final List<String> violations = violationsOf("arpso-valid");

            // then
            Assertions.assertEquals(List.of(), violations);
        }
    }

    @Nested
    @DisplayName("given a search variable without an upper boundary")
    class OneSidedVariable {
        @Test
        public void theAlgorithmRejectsIt() {
            // when
            final List<String> violations = violationsOf("one-sided-variable");

            // then
            final List<String> expected = List.of(
                    "'particle-swarm-optimisation' needs a lower and an upper boundary for its data, "
                    + "but 'z' has no upper boundary");
            Assertions.assertEquals(expected, violations);
        }
    }

    @Nested
    @DisplayName("given the size of the swarm and of the neighbourhood")
    class Sizes {
        @Test
        public void aNeighbourhoodLargerThanTheSwarmIsRejected() {
            // when
            final List<String> violations = violationsOf("larger-neighbourhood");

            // then
            final List<String> expected = List.of(
                    "'particle-swarm-optimisation' violates "
                    + "'self.'neighborhood-size' <= self.'size-of-population''");
            Assertions.assertEquals(expected, violations);
        }

        @Test
        public void zeroViolatesTheLowerBoundOfBoth() {
            // when
            final List<String> violations = violationsOf("empty-swarm");

            // then
            final List<String> expected = List.of(
                    "'size-of-population' is 0, but must be >= 1",
                    "'neighborhood-size' is 0, but must be >= 1");
            Assertions.assertEquals(expected, violations);
        }
    }

    @Nested
    @DisplayName("given the acceleration coefficients of a mover")
    class Coefficients {
        @Test
        public void aNegativeCoefficientIsRejected() {
            // when
            final List<String> violations = violationsOf("negative-c1");

            // then
            final List<String> expected = List.of(
                    "'c1' is -0.5, but must be >= 0.0");
            Assertions.assertEquals(expected, violations);
        }

        @Test
        public void aSumOfZeroIsRejectedByTheArpsoMover() {
            // when
            final List<String> violations = violationsOf("arpso-zero-coefficients");

            // then
            final List<String> expected = List.of(
                    "'arpso-mover' violates 'self.'c1' + self.'c2' > 0.0'");
            Assertions.assertEquals(expected, violations);
        }

        @Test
        public void aSumOfZeroIsRejectedByTheBasicMover() {
            // when
            final List<String> violations = violationsOf("zero-coefficients");

            // then
            final List<String> expected = List.of(
                    "'basic-mover' violates 'self.'c1' + self.'c2' > 0.0'");
            Assertions.assertEquals(expected, violations);
        }
    }

    @Nested
    @DisplayName("given an inertia weight")
    class Inertia {
        @Test
        public void aStartAboveOneIsAccepted() {
            // when
            final List<String> violations = violationsOf("inertia-start-above-one");

            // then
            Assertions.assertEquals(List.of(), violations);
        }

        @Test
        public void anEndOfMinusOneIsRejected() {
            // when
            final List<String> violations = violationsOf("inertia-end-minus-one");

            // then
            final List<String> expected = List.of(
                    "'inertia-end' is -1.0, but must be > -1.0");
            Assertions.assertEquals(expected, violations);
        }
    }

    @Nested
    @DisplayName("given phi = 4, where the constriction factor is 1")
    class ConstrictionAtFour {
        @Test
        public void theConstrictionFactorMoverRejectsIt() {
            // when
            final List<String> violations = violationsOf("constriction-4");

            // then
            final List<String> expected = List.of(
                    "'constriction-factor-mover' violates 'self.'c1' + self.'c2' > 4.0'");
            Assertions.assertEquals(expected, violations);
        }

        @Test
        public void theFipsMoverRejectsIt() {
            // when
            final List<String> violations = violationsOf("fips-phi-4");

            // then
            final List<String> expected = List.of(
                    "'phi' is 4.0, but must be > 4.0");
            Assertions.assertEquals(expected, violations);
        }
    }

    @Nested
    @DisplayName("given phi = 4.1")
    class ConstrictionAboveFour {
        @Test
        public void theConstrictionFactorMoverAcceptsIt() {
            // when
            final List<String> violations = violationsOf("constriction-4-1");

            // then
            Assertions.assertEquals(List.of(), violations);
        }

        @Test
        public void theFipsMoverAcceptsIt() {
            // when
            final List<String> violations = violationsOf("fips-phi-4-1");

            // then
            Assertions.assertEquals(List.of(), violations);
        }
    }

    @Nested
    @DisplayName("given the diversity thresholds of an ARPSO swarm")
    class Diversity {
        @Test
        public void aHighThresholdOfOneHalfIsRejected() {
            // when
            final List<String> violations = violationsOf("arpso-diversity-range");

            // then
            final List<String> expected = List.of(
                    "'diversity-high' is 0.5, but must be < 0.5");
            Assertions.assertEquals(expected, violations);
        }

        @Test
        public void aLowThresholdAboveTheHighOneIsRejected() {
            // when
            final List<String> violations = violationsOf("arpso-diversity-order");

            // then
            final List<String> expected = List.of(
                    "'arpso-swarm' violates 'self.'diversity-low' < self.'diversity-high''");
            Assertions.assertEquals(expected, violations);
        }
    }
}
