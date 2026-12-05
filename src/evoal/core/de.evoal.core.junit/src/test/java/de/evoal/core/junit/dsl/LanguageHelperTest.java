package de.evoal.core.junit.dsl;

import org.eclipse.emf.ecore.EObject;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import de.evoal.languages.model.base.Module;

public class LanguageHelperTest {
    private static final String FIXTURES = "de/evoal/core/junit/dsl/";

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
            Assertions.assertTrue(message.contains("'" + name + "'"), message);
            Assertions.assertTrue(message.contains(name + ":"), message);
        }

        @Test
        public void theTextOfTheErrorIsReported() {
            // when
            final IllegalStateException error = Assertions.assertThrows(IllegalStateException.class,
                    () -> LanguageHelper.loadFromClasspath(FIXTURES + "syntax/syntax.generator"));

            // then
            final String message = error.getMessage();
            Assertions.assertTrue(message.contains("syntax.generator:3: "), message);
            Assertions.assertTrue(message.contains("'begin'"), message);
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
            Assertions.assertTrue(message.contains("'" + name + "'"), message);
            Assertions.assertTrue(message.contains("'unknown'"), message);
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
            Assertions.assertTrue(message.contains("unknown extension"), message);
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
            Assertions.assertTrue(message.contains("'" + name + "'"), message);
        }
    }

    @Nested
    @DisplayName("given a broken file that a test loads on purpose")
    class AllowingErrors {
        @Test
        public void thePartialModuleIsReturned() {
            // when
            final EObject module = LanguageHelper.loadFromClasspathAllowingErrors(FIXTURES + "linking/linking.dl");

            // then
            Assertions.assertInstanceOf(Module.class, module);
        }
    }
}
