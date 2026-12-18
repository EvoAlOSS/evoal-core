package de.evoal.core.api.languages;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.stream.StreamSupport;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.xmi.impl.XMIResourceImpl;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.BaseDataDescription;
import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.base.definitions.EnumDataDescription;
import de.evoal.languages.v202704.base.definitions.EnumDefinition;
import de.evoal.languages.v202704.base.definitions.EnumLiteralDefinition;
import de.evoal.languages.v202704.base.definitions.RepresentationType;
import de.evoal.languages.v202704.base.definitions.ScaleType;
import de.evoal.languages.v202704.base.expressions.NumberLiteral;
import de.evoal.languages.v202704.base.expressions.SiPrefix;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;
import de.evoal.languages.v202704.dl.DefinitionModule;

import de.evoal.core.api.dynamic.DynamicEClassProvider;

/**
 * The models of the languages can be saved as XMI and loaded again.
 */
public class LanguageModelXmiTest {
    private static final Map<Object, Object> NO_OPTIONS = Map.of();

    /**
     * Saves a model as XMI and loads the result.
     *
     * @param root The root of the model.
     * @return The root of the loaded model.
     */
    private static EObject roundTrip(final EObject root) throws IOException {
        final URI uri = URI.createURI("model.xmi");
        final Resource saved = new XMIResourceImpl(uri);
        saved.getContents().add(root);
        final ByteArrayOutputStream output = new ByteArrayOutputStream();
        saved.save(output, NO_OPTIONS);

        final byte[] xmi = output.toByteArray();
        final ByteArrayInputStream input = new ByteArrayInputStream(xmi);
        final Resource loaded = new XMIResourceImpl(uri);
        loaded.load(input, NO_OPTIONS);

        return loaded.getContents().getFirst();
    }

    @Nested
    @DisplayName("given data with a scale")
    class ScaledData {
        @ParameterizedTest
        @EnumSource(mode = EnumSource.Mode.EXCLUDE, names = "UNKNOWN")
        public void theScaleIsKept(final ScaleType scale) throws IOException {
            // given
            final String literal = scale.getLiteral();
            final String text = """
                    module test {
                        data:
                            %s real data 'x';
                    }
                    """.formatted(literal);
            final DataDescriptionModule module = LanguageHelper.parse("test.ddl", text);

            // when
            final DataDescriptionModule loaded = (DataDescriptionModule) roundTrip(module);

            // then
            final BaseDataDescription data = (BaseDataDescription) loaded.getDescriptions().getFirst();
            final ScaleType loadedScale = data.getScale();
            Assertions.assertEquals(scale, loadedScale);
        }
    }

    @Nested
    @DisplayName("given an ordinal enum")
    class OrdinalEnum {
        @Test
        public void theScaleIsKept() throws IOException {
            // given
            final DefinitionModule module = LanguageHelper.parse("test.dl", """
                    module test {
                        ordinal enum 'size' ( 'small', 'large' );
                    }
                    """);

            // when
            final DefinitionModule loaded = (DefinitionModule) roundTrip(module);

            // then
            final EnumDefinition size = loaded.getEnums().getFirst();
            final ScaleType loadedScale = size.getScale();
            Assertions.assertEquals(ScaleType.ORDINAL, loadedScale);
        }

        @Test
        public void theRepresentationOfItsDataAndTheOrderOfItsLiteralsAreKept() throws IOException {
            // given
            final DataDescriptionModule module = LanguageHelper.parse("test.ddl", """
                    module test {
                        types:
                            ordinal enum 'size' ( small, medium, large );
                        data:
                            data 's' of enum 'size';
                    }
                    """);

            // when
            final DataDescriptionModule loaded = (DataDescriptionModule) roundTrip(module);

            // then
            final EnumDataDescription data = (EnumDataDescription) loaded.getDescriptions().getFirst();
            final List<String> literals = data.getType()
                                              .getLiterals()
                                              .stream()
                                              .map(EnumLiteralDefinition::getName)
                                              .toList();
            Assertions.assertEquals(RepresentationType.ENUM, data.getRepresentation());
            Assertions.assertEquals(List.of("small", "medium", "large"), literals);
        }
    }

    @Nested
    @DisplayName("given a number with an SI prefix")
    class PrefixedNumber {
        @ParameterizedTest
        @EnumSource(mode = EnumSource.Mode.EXCLUDE, names = "NONE")
        public void thePrefixIsKept(final SiPrefix prefix) throws IOException {
            // given
            final String symbol = prefix.getLiteral();
            final String text = """
                    module test {
                        const real 'limit' := 2 %s;
                    }
                    """.formatted(symbol);
            final DefinitionModule module = LanguageHelper.parse("test.dl", text);

            // when
            final EObject loaded = roundTrip(module);

            // then
            final Iterable<EObject> contents = loaded::eAllContents;
            final NumberLiteral number = StreamSupport.stream(contents.spliterator(), false)
                                                      .filter(NumberLiteral.class::isInstance)
                                                      .map(NumberLiteral.class::cast)
                                                      .findFirst()
                                                      .orElseThrow();
            final SiPrefix loadedPrefix = number.getPrefix();
            Assertions.assertEquals(prefix, loadedPrefix);
        }
    }

    @Nested
    @DisplayName("given a type that is linked to its class of the runtime model")
    class LinkedType {
        @Test
        public void theLinkIsNotSaved() throws IOException {
            // given
            final DefinitionModule module = LanguageHelper.parse("test.dl", """
                    module test {
                        type 'item' {
                            'size' : real;
                        }
                    }
                    """);
            final ClassDefinition item = (ClassDefinition) module.getTypes().getFirst();
            new DynamicEClassProvider().toEClass(item);
            final boolean linked = !item.getEAnnotations().isEmpty();

            // when
            final DefinitionModule loaded = (DefinitionModule) roundTrip(module);

            // then
            final ClassDefinition loadedItem = (ClassDefinition) loaded.getTypes().getFirst();
            final boolean loadedLink = !loadedItem.getEAnnotations().isEmpty();
            Assertions.assertTrue(linked);
            Assertions.assertFalse(loadedLink);
        }
    }
}
