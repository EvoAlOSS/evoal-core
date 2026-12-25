package de.evoal.pipeline.impl.internal;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import jakarta.inject.Named;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.dl.DefinitionModule;

import de.evoal.pipeline.api.model.FiniteComponent;
import de.evoal.pipeline.impl.components.io.Reader;
import de.evoal.pipeline.impl.components.optimisation.MemoryModelSource;

/**
 * The DL annotation {@code @Finite} and the Java interface {@link FiniteComponent} belong
 *   together: every DL type of the generator with {@code @Finite} has a bean that implements
 *   the interface, so the check of {@code 'generate-all'} and the end of the stream agree.
 */
public class FiniteTypesTest {
    /**
     * The finite DL types and their beans.
     */
    private static final Map<String, Class<?>> FINITE = Map.of("memory-model-reader", MemoryModelSource.class,
                                                                 "reader", Reader.class);

    private static Set<String> finiteTypesOfTheDl() throws IOException, URISyntaxException {
        final Path folder = Path.of(FiniteTypesTest.class.getResource("/de/evoal/pipeline/io.dl").toURI())
                                .getParent();
        final Set<String> result = new TreeSet<>();

        try(Stream<Path> files = Files.list(folder)) {
            for(final Path file : files.filter(path -> path.toString().endsWith(".dl")).toList()) {
                final String path = "de/evoal/pipeline/" + file.getFileName();
                final DefinitionModule module = LanguageHelper.loadFromClasspath(path);

                module.getTypes()
                      .stream()
                      .filter(ClassDefinition.class::isInstance)
                      .map(ClassDefinition.class::cast)
                      .filter(FiniteSteps::isFinite)
                      .map(ClassDefinition::getName)
                      .forEach(result::add);
            }
        }

        return result;
    }

    @Nested
    @DisplayName("given the DL files of the generator")
    class DlFilesOfTheGenerator {
        @Test
        public void everyFiniteTypeOfTheDlHasAFiniteBean() throws IOException, URISyntaxException {
            // when
            final Set<String> types = finiteTypesOfTheDl();

            // then
            Assertions.assertEquals(new TreeSet<>(FINITE.keySet()), types);
        }
    }

    @Nested
    @DisplayName("given the beans of the finite types")
    class BeansOfTheFiniteTypes {
        @Test
        public void theBeansAreFiniteComponentsWithTheNameOfTheirType() {
            for(final Map.Entry<String, Class<?>> entry : FINITE.entrySet()) {
                // when
                final Class<?> bean = entry.getValue();
                final String name = bean.getAnnotation(Named.class).value();

                // then
                Assertions.assertTrue(FiniteComponent.class.isAssignableFrom(bean), bean.getName());
                Assertions.assertTrue(name.endsWith("." + entry.getKey()), bean.getName());
            }
        }
    }
}
