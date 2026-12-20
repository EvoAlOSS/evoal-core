package de.evoal.surrogate.api.io;

import java.io.File;
import java.net.URI;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The format of a model file is the extension of its name, in any case.
 */
public class ModelStorageFactoryTest {
    @Nested
    @DisplayName("given a file name with an extension")
    class NameWithExtension {
        @ParameterizedTest(name = "{0}")
        @CsvSource({
                "model.pson, pson",
                "Model.PSON, pson",
                "model.v2.onnx, onnx",
                "out.put/model.onnx, onnx",
                "my model #1.pson, pson",
                ".pson, pson"
        })
        public void theExtensionIsTheFormatInLowerCase(final String name, final String format) {
            // given
            final URI location = new File(name).toURI();

            // when
            final String extension = ModelStorageFactory.extensionOf(location);

            // then
            Assertions.assertEquals(format, extension);
        }
    }

    @Nested
    @DisplayName("given a file name without an extension")
    class NameWithoutExtension {
        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"model", "model.", "out.put/model"})
        public void theFileIsRejectedWithItsName(final String name) {
            // given
            final File file = new File(name).getAbsoluteFile();
            final URI location = file.toURI();

            // when
            final IllegalArgumentException e =
                    Assertions.assertThrows(IllegalArgumentException.class,
                                            () -> ModelStorageFactory.extensionOf(location));

            // then
            Assertions.assertEquals("The name of the model file '" + file + "' has no extension that names its format. "
                                    + "Add one, e.g. '.pson' or '.onnx'.", e.getMessage());
        }
    }
}
