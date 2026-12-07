package de.evoal.core.api.languages;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.base.definitions.Definition;
import de.evoal.languages.v202704.base.definitions.EnumDefinition;
import de.evoal.languages.v202704.dl.DefinitionModule;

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
        public void aTypeWithoutLiteratureInItsHierarchyHasNoKeys() {
            // given
            final DefinitionModule module = LanguageHelper.parse("test.dl", MODULE);
            final ClassDefinition plain = type(module, "plain");

            // when
            final List<String> keys = LiteratureReader.keysOf(plain);

            // then
            Assertions.assertEquals(List.of(), keys);
        }

        @Test
        public void theOwnKeysOfAnAnnotatedTypeComeBeforeThoseOfItsSuperTypesEachOnce() {
            // given
            final DefinitionModule module = LanguageHelper.parse("test.dl", MODULE);
            final ClassDefinition exponentialRanking = type(module, "exponential-ranking");

            // when
            final List<String> keys = LiteratureReader.keysOf(exponentialRanking);

            // then
            Assertions.assertEquals(List.of("blickle1995mathematical", "baker1985adaptive"), keys);
        }

        @Test
        public void aTypeWithoutAnnotationHasTheKeysOfItsSuperType() {
            // given
            final DefinitionModule module = LanguageHelper.parse("test.dl", MODULE);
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
        public void anAnnotatedDeclarationHasTheKeysOfItsAnnotation() {
            // given
            final DefinitionModule module = LanguageHelper.parse("test.dl", MODULE);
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
        public void anAnnotatedEnumerationNamesItsLiterature() {
            // given
            final DefinitionModule module = LanguageHelper.parse("test.dl", MODULE);
            final EnumDefinition representation = module.getEnums().getFirst();

            // when
            final List<String> keys = LiteratureReader.keysOf(representation);

            // then
            Assertions.assertEquals(List.of("deb2002fast"), keys);
        }
    }
}
