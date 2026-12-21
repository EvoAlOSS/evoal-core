package de.evoal.surrogate.api.io.pson;

import java.io.File;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.mockito.Mockito;

/**
 * How a reader reads the entries of the state of a model.
 */
public class AbstractPSONReaderTest {
    private static final Parameter DEGREE = new Parameter("degree", 2);

    private static SurrogateConfiguration configuration() {
        final SurrogateConfiguration configuration = new SurrogateConfiguration();
        configuration.setState(List.of(DEGREE));

        return configuration;
    }

    @Nested
    @DisplayName("given a model file with the entry 'degree'")
    class ModelFile {
        private final File file = new File("/models/model.pson");
        private final PSONModelStorage storage = Mockito.mock(PSONModelStorage.class);

        ModelFile() {
            final Optional<SurrogateConfiguration> configuration = Optional.of(configuration());
            Mockito.when(storage.getConfiguration()).thenReturn(configuration);
            Mockito.when(storage.getFile()).thenReturn(Optional.of(file));
        }

        @Test
        public void theFileIsLoadedAndTheEntryIsRead() {
            // when
            final int degree = AbstractPSONReader.readStateEntry(storage, "degree", Integer.class);

            // then
            Assertions.assertEquals(2, degree);
            Mockito.verify(storage).load();
        }

        @Test
        public void aMissingEntryIsNamedWithTheFile() {
            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                    () -> AbstractPSONReader.readStateEntry(storage, "slope", Double.class));

            // then
            final String message = e.getMessage();
            Assertions.assertEquals("The model file '" + file + "' has no entry 'slope' in its state. Train the model "
                                    + "again.", message);
        }

        @Test
        public void anEntryOfAnotherTypeIsNamedWithTheFile() {
            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                    () -> AbstractPSONReader.readStateEntry(storage, "degree", double[].class));

            // then
            final String message = e.getMessage();
            Assertions.assertEquals("The entry 'degree' in the state of the model file '" + file + "' has the type "
                                    + "Integer, but needs double[]. Train the model again.", message);
        }
    }

    @Nested
    @DisplayName("given a model in memory")
    class ModelInMemory {
        @Test
        public void aMissingEntryIsNamed() {
            // given
            final PSONModelStorage storage = new PSONModelStorage().keepInMemory();
            storage.store(configuration());

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                    () -> AbstractPSONReader.readStateEntry(storage, "slope", Double.class));

            // then
            final String message = e.getMessage();
            Assertions.assertEquals("The model in memory has no entry 'slope' in its state. Train the model again.",
                                    message);
        }
    }
}
