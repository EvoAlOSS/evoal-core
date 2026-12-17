package de.evoal.core.api.validation.context;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.common.util.URI;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.api.languages.ExportedModels;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.expressions.ExpressionsFactory;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;

/**
 * The text of the context of a diagnostic of an object ({@link EObjectContext}): the file, the line and the path.
 */
public class EObjectContextTest {
    private static final String TEXT = """
            module test {
                data:

                    quotient real data 'x';
            }
            """;

    private static String describe(final EObject object) {
        final Resource resource = new ResourceImpl(URI.createFileURI(new java.io.File("test.ddl").getAbsolutePath()));

        return new EObjectContext(new ResourceContext(resource), "data", object).toString();
    }

    @Nested
    @DisplayName("given an object of an export of evoal-lang")
    class Exported {
        @Test
        void theLineComesFromTheExport() {
            // given
            final DataDescriptionModule module = (DataDescriptionModule) ExportedModels
                    .read(java.nio.file.Path.of(exportFolder()))
                    .getLast()
                    .getContents()
                    .getFirst();

            // when
            final String text = describe(module.getDescriptions().getFirst());

            // then
            Assertions.assertTrue(text.endsWith(" Line: 6 Path: \"data\""), text);
        }

        private static java.net.URI exportFolder() {
            try {
                return EObjectContextTest.class.getClassLoader()
                                               .getResource("de/evoal/core/exported/ddl-imports/export")
                                               .toURI();
            } catch(final java.net.URISyntaxException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    @Nested
    @DisplayName("given an object that Xtext parsed")
    class Parsed {
        @Test
        void theLineComesFromTheNodeModel() {
            // given
            final DataDescriptionModule module = LanguageHelper.parse("test.ddl", TEXT);

            // when
            final String text = describe(module.getDescriptions().getFirst());

            // then
            Assertions.assertTrue(text.endsWith(" Line: 4 Path: \"data\""), text);
        }
    }

    @Nested
    @DisplayName("given an object without a source")
    class WithoutSource {
        @Test
        void theTextHasNoLine() {
            // given
            final EObject object = ExpressionsFactory.eINSTANCE.createIntegerLiteral();

            // when
            final String text = describe(object);

            // then
            Assertions.assertFalse(text.contains("Line:"), text);
            Assertions.assertTrue(text.endsWith(" Path: \"data\""), text);
        }
    }
}
