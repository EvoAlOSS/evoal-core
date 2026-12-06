package de.evoal.core.api.languages;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.xtext.resource.XtextResourceSet;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.languages.model.base.definitions.ClassDefinition;
import de.evoal.languages.model.base.definitions.Definition;
import de.evoal.languages.model.base.definitions.EnumDefinition;
import de.evoal.languages.model.dl.DefinitionModule;
import de.evoal.languages.model.dl.dsl.DefinitionLanguageStandaloneSetup;

public class LiteratureReaderTest {
    /**
     * A DL module with the annotation type, annotated types and an annotated declaration.
     */
    private static final String MODULE = """
            module test {
                type Literature {
                    keys : array string;
                }

                @Literature { keys := ["baker1985adaptive"]; }
                abstract type ranking {}

                @Literature { keys := ["blickle1995mathematical", "baker1985adaptive"]; }
                type 'exponential-ranking' extends ranking {}

                type 'linear-ranking' extends ranking {}

                type plain {}

                @Literature { keys := ["harik1996learning"]; }
                def void 'building-block'(array data features);

                def void correlation(data feature1, data feature2, real coefficient);

                @Literature { keys := ["deb2002fast"]; }
                nominal enum representation ( 'double', 'integer' );
            }
            """;

    private static Definition function(final DefinitionModule module, final String name) {
        return module.getFunctions()
                     .stream()
                     .filter(function -> name.equals(function.getName()))
                     .findFirst()
                     .orElseThrow();
    }

    private static DefinitionModule parse() throws Exception {
        final XtextResourceSet resourceSet = new DefinitionLanguageStandaloneSetup()
                .createInjectorAndDoEMFRegistration()
                .getInstance(XtextResourceSet.class);
        final Resource resource = resourceSet.createResource(URI.createURI("test.dl"));
        resource.load(new ByteArrayInputStream(MODULE.getBytes(StandardCharsets.UTF_8)), Map.of());
        EcoreUtil.resolveAll(resource);

        Assertions.assertEquals(List.of(), resource.getErrors(), "The module has errors.");
        return (DefinitionModule) resource.getContents().getFirst();
    }

    private static ClassDefinition type(final DefinitionModule module, final String name) {
        return module.getTypes()
                     .stream()
                     .filter(type -> name.equals(type.getName()))
                     .findFirst()
                     .orElseThrow();
    }

    @Nested
    @DisplayName("given types with and without literature")
    public class GivenTypes {
        @Test
        public void aTypeWithoutLiteratureInItsHierarchyHasNoKeys() throws Exception {
            // given
            final DefinitionModule module = parse();
            final ClassDefinition plain = type(module, "plain");

            // when
            final List<String> keys = LiteratureReader.keysOf(plain);

            // then
            Assertions.assertEquals(List.of(), keys);
        }

        @Test
        public void theOwnKeysOfAnAnnotatedTypeComeBeforeThoseOfItsSuperTypesEachOnce() throws Exception {
            // given
            final DefinitionModule module = parse();
            final ClassDefinition exponentialRanking = type(module, "exponential-ranking");

            // when
            final List<String> keys = LiteratureReader.keysOf(exponentialRanking);

            // then
            Assertions.assertEquals(List.of("blickle1995mathematical", "baker1985adaptive"), keys);
        }

        @Test
        public void aTypeWithoutAnnotationHasTheKeysOfItsSuperType() throws Exception {
            // given
            final DefinitionModule module = parse();
            final ClassDefinition linearRanking = type(module, "linear-ranking");

            // when
            final List<String> keys = LiteratureReader.keysOf(linearRanking);
            final List<String> ownKeys = LiteratureReader.ownKeysOf(linearRanking);

            // then
            Assertions.assertEquals(List.of("baker1985adaptive"), keys);
            Assertions.assertEquals(List.of(), ownKeys);
        }
    }

    @Nested
    @DisplayName("given declarations with and without literature")
    public class GivenDeclarations {
        @Test
        public void anAnnotatedDeclarationHasTheKeysOfItsAnnotation() throws Exception {
            // given
            final DefinitionModule module = parse();
            final Definition buildingBlock = function(module, "building-block");
            final Definition correlation = function(module, "correlation");

            // when
            final List<String> keys = LiteratureReader.keysOf(buildingBlock);
            final List<String> none = LiteratureReader.keysOf(correlation);

            // then
            Assertions.assertEquals(List.of("harik1996learning"), keys);
            Assertions.assertEquals(List.of(), none);
        }

        @Test
        public void anAnnotatedEnumerationNamesItsLiterature() throws Exception {
            // given
            final DefinitionModule module = parse();
            final EnumDefinition representation = module.getEnums().getFirst();

            // when
            final List<String> keys = LiteratureReader.keysOf(representation);

            // then
            Assertions.assertEquals(List.of("deb2002fast"), keys);
        }
    }
}
