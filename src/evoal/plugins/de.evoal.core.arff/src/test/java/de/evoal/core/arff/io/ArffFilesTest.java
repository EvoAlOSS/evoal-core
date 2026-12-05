package de.evoal.core.arff.io;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.GZIPOutputStream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import weka.core.Instances;

/**
 * Reading ARFF files in UTF-8, also compressed ones (#404).
 */
public class ArffFilesTest {
    private static final String ARFF = """
            @relation greetings
            @attribute s string
            @data
            'Grüße €'
            """;

    @TempDir
    private Path folder;

    @Nested
    @DisplayName("given an ARFF file with non-ASCII strings")
    class NonAscii {
        @Test
        void aPlainFileIsReadAsUtf8() throws Exception {
            // given
            final Path file = folder.resolve("greetings.arff");
            Files.writeString(file, ARFF, StandardCharsets.UTF_8);

            // when
            final Instances data = ArffFiles.read(file.toFile());

            // then
            Assertions.assertEquals("Grüße €", data.get(0).stringValue(0));
        }

        @Test
        void aCompressedFileIsRead() throws Exception {
            // given
            final Path file = folder.resolve("greetings.arff.gz");
            final byte[] bytes = ARFF.getBytes(StandardCharsets.UTF_8);
            final OutputStream fileStream = Files.newOutputStream(file);
            try(final OutputStream output = new GZIPOutputStream(fileStream)) {
                output.write(bytes);
            }

            // when
            final Instances data = ArffFiles.read(file.toFile());

            // then
            Assertions.assertEquals("greetings", data.relationName());
            Assertions.assertEquals("Grüße €", data.get(0).stringValue(0));
        }
    }
}
