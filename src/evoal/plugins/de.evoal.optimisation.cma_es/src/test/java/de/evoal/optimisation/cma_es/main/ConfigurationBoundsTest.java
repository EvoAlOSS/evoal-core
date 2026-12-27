package de.evoal.optimisation.cma_es.main;

import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import de.evoal.core.junit.dsl.LanguageHelper;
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

    private void checkComponents(final String type, final int components) throws InitializationException {
        final List<FitnessComponent> named = IntStream.range(0, components)
                                                      .mapToObj(index -> FitnessComponent.named("f" + index))
                                                      .toList();
        final FitnessLayout layout = new FitnessLayout(named);
        final ClassDefinition definition = typeOf(type);
        final List<ClassDefinition> types = List.of(definition);

        FitnessComponentRequirements.check(types, layout);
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
            Assertions.assertDoesNotThrow(() -> checkComponents("cma-es", 1));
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
