package de.evoal.core.api.ecore.io;

import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import de.evoal.core.api.utils.EvoalIOException;

/**
 * The format and the compression of a data file are taken from its name (#404).
 */
public class DataFilesTest {
    private static final String CONTENT = "a,b\n1,2\n";

    @TempDir
    private Path folder;

    private static String writeAndRead(final File file) throws Exception {
        final byte[] bytes = CONTENT.getBytes(StandardCharsets.UTF_8);
        try(final OutputStream output = DataFiles.newOutputStream(file)) {
            output.write(bytes);
        }

        try(final InputStream input = DataFiles.newInputStream(file)) {
            final byte[] read = input.readAllBytes();

            return new String(read, StandardCharsets.UTF_8);
        }
    }

    @Nested
    @DisplayName("given a name with a format extension")
    class FormatExtension {
        @Test
        void theFormatIsTheExtensionInLowerCase() throws Exception {
            // given
            final File plain = new File("data.csv");
            final File upperCase = new File("Data.ARFF");
            final File dotted = new File("out/a.b.Json");

            // when
            final String plainFormat = DataFiles.formatOf(plain);
            final String upperCaseFormat = DataFiles.formatOf(upperCase);
            final String dottedFormat = DataFiles.formatOf(dotted);

            // then
            Assertions.assertEquals("csv", plainFormat);
            Assertions.assertEquals("arff", upperCaseFormat);
            Assertions.assertEquals("json", dottedFormat);
        }

        @Test
        void theFormatOfACompressedFileIsTheExtensionBeforeTheCompression() throws Exception {
            // given
            final File csv = new File("data.csv.gz");
            final File arff = new File("data.ARFF.GZ");

            // when
            final String csvFormat = DataFiles.formatOf(csv);
            final String arffFormat = DataFiles.formatOf(arff);

            // then
            Assertions.assertEquals("csv", csvFormat);
            Assertions.assertEquals("arff", arffFormat);
        }
    }

    @Nested
    @DisplayName("given a name without a format extension")
    class NoFormatExtension {
        @Test
        void aDotInTheFolderIsNoExtension() {
            // given
            final File file = new File("a.b", "data");

            // when
            final EvoalIOException e = Assertions.assertThrows(EvoalIOException.class, () -> DataFiles.formatOf(file));

            // then
            Assertions.assertTrue(e.getMessage().contains(file.toString()), e.getMessage());
        }

        @Test
        void aNameWithoutExtensionOrOnlyACompressionHasNoFormat() {
            // given
            final File noExtension = new File("data");
            final File onlyCompressed = new File("data.gz");
            final File trailingDot = new File("data.");

            // when, then
            Assertions.assertThrows(EvoalIOException.class, () -> DataFiles.formatOf(noExtension));
            Assertions.assertThrows(EvoalIOException.class, () -> DataFiles.formatOf(onlyCompressed));
            Assertions.assertThrows(EvoalIOException.class, () -> DataFiles.formatOf(trailingDot));
        }
    }

    @Nested
    @DisplayName("given a plain or a compressed file")
    class Streams {
        @Test
        void aPlainFileIsWrittenAsItIs() throws Exception {
            // given
            final File file = folder.resolve("data.csv").toFile();

            // when
            final String read = writeAndRead(file);

            // then
            final String stored = Files.readString(file.toPath());
            Assertions.assertEquals(CONTENT, read);
            Assertions.assertEquals(CONTENT, stored);
        }

        @Test
        void aGzFileIsCompressed() throws Exception {
            // given
            final File file = folder.resolve("data.csv.GZ").toFile();

            // when
            final String read = writeAndRead(file);

            // then: the GZIP magic bytes
            final byte[] bytes = Files.readAllBytes(file.toPath());
            Assertions.assertEquals(CONTENT, read);
            Assertions.assertEquals((byte) 0x1f, bytes[0]);
            Assertions.assertEquals((byte) 0x8b, bytes[1]);
        }

        @Test
        void aMissingFileIsANoSuchFileException() {
            // given
            final File file = folder.resolve("missing.csv.gz").toFile();

            // when, then
            Assertions.assertThrows(NoSuchFileException.class, () -> DataFiles.newInputStream(file).close());
        }
    }
}
