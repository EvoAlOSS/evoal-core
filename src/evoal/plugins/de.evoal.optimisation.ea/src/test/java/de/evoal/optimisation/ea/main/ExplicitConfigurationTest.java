package de.evoal.optimisation.ea.main;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.AttributeDefinition;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.dl.DefinitionModule;

/**
 * The configuration of the evolutionary algorithm states every mapping (#311): the attributes
 *   below have neither a default nor are they optional, so a configuration that leaves one out
 *   is reported by evoal-lang before the run, with the name of the attribute.
 */
class ExplicitConfigurationTest {
    private static final DefinitionModule MODULE =
            LanguageHelper.loadFromClasspath("de/evoal/optimisation/ea/optimisation.dl");

    /**
     * Checks that the attribute exists and has neither a default nor is optional.
     */
    private static void assertRequired(final AttributeDefinition definition, final String type,
                                       final String attribute) {
        Assertions.assertNotNull(definition, "'" + type + "' has no attribute '" + attribute + "'.");
        Assertions.assertFalse(definition.isOptional(), "'" + attribute + "' of '" + type + "' is optional.");
        Assertions.assertNull(definition.getInitialisation(), "'" + attribute + "' of '" + type + "' has a default.");
    }

    /**
     * @return The attribute of the type, or {@code null} if the type has no such attribute.
     */
    private static AttributeDefinition attribute(final String type, final String attribute) {
        return type(type).findAttribute(attribute);
    }

    private static ClassDefinition type(final String name) {
        return MODULE.getTypes()
                     .stream()
                     .filter(type -> name.equals(type.getName()))
                     .findFirst()
                     .orElseThrow(() -> new AssertionError("The DL has no type '" + name + "'."));
    }

    @Nested
    @DisplayName("given the type 'evolutionary-algorithm'")
    class AlgorithmType {
        @Test
        public void theGenotypeIsRequired() {
            // when
            final AttributeDefinition genotype = attribute("evolutionary-algorithm", "genotype");

            // then
            assertRequired(genotype, "evolutionary-algorithm", "genotype");
        }

        @Test
        public void theAlgorithmHasNoOperatorsOfItsOwn() {
            // when
            final AttributeDefinition recombination = attribute("evolutionary-algorithm", "recombination");
            final AttributeDefinition mutation = attribute("evolutionary-algorithm", "mutation");

            // then
            Assertions.assertNull(recombination);
            Assertions.assertNull(mutation);
        }
    }

    @Nested
    @DisplayName("given the types of the chromosomes and operators")
    class Operators {
        @Test
        public void everyChromosomeListsItsOperators() {
            // when
            final AttributeDefinition recombination = attribute("chromosome", "recombination");
            final AttributeDefinition mutation = attribute("chromosome", "mutation");

            // then
            assertRequired(recombination, "chromosome", "recombination");
            assertRequired(mutation, "chromosome", "mutation");
        }

        @Test
        public void theWeightsOfTheSingleChoiceMutationAreRequired() {
            // when
            final AttributeDefinition weights = attribute("single-choice-mutation", "weights");

            // then
            assertRequired(weights, "single-choice-mutation", "weights");
        }

        @Test
        public void theGeneProbabilityKeepsItsLiteratureDefault() {
            // when
            final AttributeDefinition geneProbability = attribute("mutation", "gene-probability");

            // then
            Assertions.assertTrue(geneProbability.isOptional());
        }
    }
}
