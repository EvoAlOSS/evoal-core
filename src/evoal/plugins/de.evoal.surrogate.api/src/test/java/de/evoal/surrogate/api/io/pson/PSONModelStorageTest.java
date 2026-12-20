package de.evoal.surrogate.api.io.pson;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EcoreFactory;

import de.evoal.models.core.ecore.Space;

/**
 * Where a PSON storage writes its file.
 */
public class PSONModelStorageTest {
    private final SurrogateConfiguration configuration = new SurrogateConfiguration();

    @TempDir
    private Path folder;

    @BeforeEach
    public void setUp() {
        final EClass row = EcoreFactory.eINSTANCE.createEClass();
        final Space space = new Space(row);
        configuration.setName("model");
        configuration.setInputData(space);
        configuration.setOutputData(space);
    }

    private void store(final Path file) {
        final PSONModelStorage storage = new PSONModelStorage();
        storage.setLocation(file.toUri());
        storage.store(configuration);
    }

    @Nested
    @DisplayName("given a file in a folder")
    class FileInAFolder {
        @ParameterizedTest
        @ValueSource(strings = {"model.pson", "my model.pson", "model #1.pson", "missing/sub folder/model.pson"})
        public void theFileHasItsNameAndItsFoldersAreCreated(final String name) {
            // given
            final Path file = folder.resolve(name);

            // when
            store(file);

            // then
            Assertions.assertTrue(Files.isRegularFile(file));
        }
    }

    @Nested
    @DisplayName("given a file in place of the folder")
    class FileInPlaceOfTheFolder {
        @Test
        public void theFolderIsNamed() throws IOException {
            // given
            final Path wrongFolder = Files.createFile(folder.resolve("models"));
            final Path file = wrongFolder.resolve("model.pson");

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class, () -> store(file));

            // then
            Assertions.assertEquals("Cannot create the folder '" + wrongFolder + "' for the model file 'model.pson'. "
                                    + "Check that no file has the name of the folder and that the folder above it is "
                                    + "writable.", e.getMessage());
        }
    }
}
