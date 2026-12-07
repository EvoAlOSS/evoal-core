package de.evoal.core.api.languages;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.mockito.Mockito;

import de.evoal.languages.v202704.base.definitions.DataDescription;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;

import de.evoal.core.api.ecore.info.BoundaryExtractor;
import de.evoal.core.api.ecore.info.BoundaryExtractor.Bound;
import de.evoal.core.api.ecore.info.BoundaryExtractor.Extracted;
import de.evoal.core.api.validation.components.MetaValidationComponent;

/**
 * The SI unit types of {@code de.evoal.core.si} and the boundaries they give their data (#404).
 */
public class SiUnitsTest {
    @TempDir
    private Path folder;

    private DataDescriptionModule module;

    @BeforeEach
    void loadData() throws IOException {
        final Path file = folder.resolve("units.ddl");
        Files.writeString(file, """
                import "data" from 'de.evoal.core.si';

                module 'si-units' {
                    data:
                        real data 'temperature' of type kelvin;
                        real data 'room temperature' of type celsius;
                        integer data 'rounded temperature' of type celsius;
                        real data 'force' of type newton;
                        integer data 'length' of type meter;
                }
                """);

        final DataDescriptionModuleLoader loader = new DataDescriptionModuleLoader();
        loader.validator = Mockito.mock(MetaValidationComponent.class);
        module = loader.load(file.toString());
    }

    private Extracted boundariesOf(final String name) {
        final DataDescription description = module.getDescriptions()
                                                  .stream()
                                                  .filter(data -> name.equals(data.getName()))
                                                  .findFirst()
                                                  .orElseThrow();

        return BoundaryExtractor.extract(description);
    }

    @Nested
    @DisplayName("given data of the SI unit types")
    class GivenDataOfUnitTypes {
        @Test
        void theBoundariesOfAKelvinStartAtTheAbsoluteZero() {
            // when
            final Extracted boundaries = boundariesOf("temperature");

            // then
            Assertions.assertEquals(Optional.of(new Bound(0.0, true)), boundaries.lower());
            Assertions.assertEquals(Optional.empty(), boundaries.upper());
        }

        @Test
        void theBoundariesOfRealCelsiusDataStartAtTheAbsoluteZero() {
            // when
            final Extracted boundaries = boundariesOf("room temperature");

            // then
            Assertions.assertEquals(Optional.of(new Bound(-273.15, true)), boundaries.lower());
        }

        @Test
        void theBoundariesOfIntegerCelsiusDataAreRoundedInwards() {
            // when
            final Extracted boundaries = boundariesOf("rounded temperature");

            // then
            Assertions.assertEquals(Optional.of(new Bound(-273.0, true)), boundaries.lower());
        }

        @Test
        void aForceHasNoBoundaries() {
            // when
            final Extracted boundaries = boundariesOf("force");

            // then
            Assertions.assertTrue(boundaries.isEmpty(), boundaries.toString());
        }

        @Test
        void integerMeterDataKeepsTheLowerBoundaryZero() {
            // when
            final Extracted boundaries = boundariesOf("length");

            // then
            Assertions.assertEquals(Optional.of(new Bound(0.0, true)), boundaries.lower());
        }
    }
}
