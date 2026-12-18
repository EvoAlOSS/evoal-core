package de.evoal.core.junit.dsl;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import de.evoal.languages.v202704.base.Module;

public class LanguageHelperTest {
    private static final String FIXTURES = "de/evoal/core/junit/dsl/";

    /**
     * @param fileName A file name, e.g. {@code data.ddl}.
     * @return The file name without its extension, e.g. {@code data}.
     */
    private static String baseNameOf(final String fileName) {
        return fileName.substring(0, fileName.lastIndexOf('.'));
    }

    /**
     * @param name The name of the fixture below the fixture folder, e.g. {@code valid/data.ddl}.
     * @return The text of the fixture.
     */
    private static String fixture(final String name) throws IOException {
        final ClassLoader loader = LanguageHelperTest.class.getClassLoader();
        try(final InputStream input = loader.getResourceAsStream(FIXTURES + name)) {
            Assertions.assertNotNull(input, name);
            final byte[] bytes = input.readAllBytes();

            return new String(bytes, StandardCharsets.UTF_8);
        }
    }

    /**
     * @param name The name of the fixture below the fixture folder, e.g. {@code valid/data.ddl}.
     * @param module The module that the text declares instead of the module of the fixture, e.g. {@code data} for a
     *   text that a test parses as {@code data.ddl}, so that the module name matches the file name.
     * @return The text of the fixture with the other module name.
     */
    private static String fixture(final String name, final String module) throws IOException {
        final String fileName = name.substring(name.lastIndexOf('/') + 1);
        final String path = name.substring(0, name.lastIndexOf('.'));
        final String fixtureModule = "'" + (FIXTURES + path).replace('/', '.') + "'";
        final String text = fixture(name);
        Assertions.assertTrue(text.contains("module " + fixtureModule), fileName);

        return text.replace("module " + fixtureModule, "module '" + module + "'");
    }

    @Nested
    @DisplayName("given a valid file")
    class ValidFile {
        @ParameterizedTest
        @ValueSource(strings = {"data.ddl", "types.dl", "pipeline.generator", "training.mll", "search.ol"})
        public void itsModuleIsReturned(final String file) {
            // when
            final EObject module = LanguageHelper.loadFromClasspath(FIXTURES + "valid/" + file);

            // then
            Assertions.assertInstanceOf(Module.class, module);
        }
    }

    @Nested
    @DisplayName("given a file with a syntax error")
    class SyntaxError {
        @ParameterizedTest
        @ValueSource(strings = {"ddl", "dl", "generator", "mll", "ol"})
        public void theErrorIsReportedWithFileAndLine(final String extension) {
            // given
            final String name = FIXTURES + "syntax/syntax." + extension;

            // when
            final IllegalStateException error = Assertions.assertThrows(IllegalStateException.class,
                                                                        () -> LanguageHelper.loadFromClasspath(name));

            // then
            final String message = error.getMessage();
            final boolean namesTheFile = message.contains("'" + name + "'");
            final boolean namesTheLine = message.contains(name + ":");
            Assertions.assertTrue(namesTheFile, message);
            Assertions.assertTrue(namesTheLine, message);
        }

        @Test
        public void theTextOfTheErrorIsReported() {
            // when
            final IllegalStateException error = Assertions.assertThrows(IllegalStateException.class,
                    () -> LanguageHelper.loadFromClasspath(FIXTURES + "syntax/syntax.generator"));

            // then
            final String message = error.getMessage();
            final boolean namesTheLine = message.contains("syntax.generator:3: ");
            final boolean namesTheToken = message.contains("'begin'");
            Assertions.assertTrue(namesTheLine, message);
            Assertions.assertTrue(namesTheToken, message);
        }
    }

    @Nested
    @DisplayName("given a file with an unresolved reference")
    class LinkingError {
        @ParameterizedTest
        @ValueSource(strings = {"ddl", "dl", "generator", "mll", "ol"})
        public void theUnresolvedNameIsReported(final String extension) {
            // given
            final String name = FIXTURES + "linking/linking." + extension;

            // when
            final IllegalStateException error = Assertions.assertThrows(IllegalStateException.class,
                                                                        () -> LanguageHelper.loadFromClasspath(name));

            // then
            final String message = error.getMessage();
            final boolean namesTheFile = message.contains("'" + name + "'");
            final boolean namesTheReference = message.contains("'unknown'");
            Assertions.assertTrue(namesTheFile, message);
            Assertions.assertTrue(namesTheReference, message);
        }
    }

    @Nested
    @DisplayName("given a file name with an unknown extension")
    class UnknownExtension {
        @ParameterizedTest
        @ValueSource(strings = {"valid/search.OL", "valid/search.ol.txt", "valid/search", "valid.v1/search"})
        public void theFileIsRejected(final String file) {
            // given
            final String name = FIXTURES + file;

            // when
            final IllegalArgumentException error = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> LanguageHelper.loadFromClasspath(name));

            // then
            final String message = error.getMessage();
            final boolean namesTheExtension = message.contains("unknown extension");
            Assertions.assertTrue(namesTheExtension, message);
        }
    }

    @Nested
    @DisplayName("given a file that is not on the class path")
    class MissingFile {
        @Test
        public void theFileIsRejected() {
            // given
            final String name = FIXTURES + "missing.ol";

            // when
            final IllegalArgumentException error = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> LanguageHelper.loadFromClasspath(name));

            // then
            final String message = error.getMessage();
            final boolean namesTheFile = message.contains("'" + name + "'");
            Assertions.assertTrue(namesTheFile, message);
        }
    }

    @Nested
    @DisplayName("given the text of a valid file")
    class ValidText {
        @ParameterizedTest
        @ValueSource(strings = {"data.ddl", "types.dl", "pipeline.generator", "training.mll", "search.ol"})
        public void itsModuleIsReturned(final String file) throws IOException {
            // given
            final String text = fixture("valid/" + file, baseNameOf(file));

            // when
            final EObject module = LanguageHelper.parse(file, text);

            // then
            Assertions.assertInstanceOf(Module.class, module);
        }

        @Test
        public void theFileNameIsTheUriOfTheResource() throws IOException {
            // given
            final String text = fixture("valid/data.ddl", "renamed");

            // when
            final EObject module = LanguageHelper.parse("renamed.ddl", text);

            // then
            final Resource resource = module.eResource();
            final URI uri = resource.getURI();
            final String uriText = uri.toString();
            Assertions.assertEquals("renamed.ddl", uriText);
        }
    }

    @Nested
    @DisplayName("given a text with a syntax error")
    class TextWithSyntaxError {
        @ParameterizedTest
        @ValueSource(strings = {"ddl", "dl", "generator", "mll", "ol"})
        public void theErrorIsReportedWithFileAndLine(final String extension) throws IOException {
            // given
            final String text = fixture("syntax/syntax." + extension, "broken");
            final String fileName = "broken." + extension;

            // when
            final IllegalStateException error = Assertions.assertThrows(IllegalStateException.class,
                                                                        () -> LanguageHelper.parse(fileName, text));

            // then
            final String message = error.getMessage();
            final boolean namesTheLine = message.contains(fileName + ":");
            Assertions.assertTrue(namesTheLine, message);
        }
    }

    @Nested
    @DisplayName("given a text with an unresolved reference")
    class TextWithLinkingError {
        @ParameterizedTest
        @ValueSource(strings = {"ddl", "dl", "generator", "mll", "ol"})
        public void theUnresolvedNameIsReported(final String extension) throws IOException {
            // given
            final String text = fixture("linking/linking." + extension, "linking");
            final String fileName = "linking." + extension;

            // when
            final IllegalStateException error = Assertions.assertThrows(IllegalStateException.class,
                                                                        () -> LanguageHelper.parse(fileName, text));

            // then
            final String message = error.getMessage();
            final boolean namesTheReference = message.contains("'unknown'");
            Assertions.assertTrue(namesTheReference, message);
        }
    }

    @Nested
    @DisplayName("given a text whose file name has an unknown extension")
    class TextWithUnknownExtension {
        @Test
        public void theTextIsRejected() {
            // when
            final IllegalArgumentException error = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> LanguageHelper.parse("data.txt", ""));

            // then
            final String message = error.getMessage();
            final boolean namesTheExtension = message.contains("unknown extension");
            Assertions.assertTrue(namesTheExtension, message);
        }
    }

    @Nested
    @DisplayName("given a valid file outside the class path")
    class FileOutsideTheClasspath {
        @TempDir
        Path folder;

        @Test
        public void aFileOfTheClassPathOfAClassLoaderIsLoaded() throws IOException {
            // given
            final Path file = folder.resolve("other/data.ddl");
            final Path parent = file.getParent();
            Files.createDirectories(parent);
            final String text = fixture("valid/data.ddl", "other.data");
            Files.writeString(file, text);
            final URL root = folder.toUri().toURL();

            // when
            final EObject module;
            try(final URLClassLoader classpath = new URLClassLoader(new URL[] {root}, null)) {
                module = LanguageHelper.loadFromClasspath("other/data.ddl", classpath);
            }

            // then
            Assertions.assertInstanceOf(Module.class, module);
        }

        @Test
        public void aFileOfTheFileSystemIsLoaded() throws IOException {
            // given
            final Path file = folder.resolve("data.ddl");
            final String text = fixture("valid/data.ddl", "data");
            Files.writeString(file, text);

            // when
            final EObject module = LanguageHelper.loadFromFile(file);

            // then
            Assertions.assertInstanceOf(Module.class, module);
        }
    }
}
