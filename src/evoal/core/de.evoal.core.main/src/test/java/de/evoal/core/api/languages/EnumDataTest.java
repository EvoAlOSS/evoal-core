package de.evoal.core.api.languages;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.stream.StreamSupport;

import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.interpreter.InvalidComparisonException;
import de.evoal.languages.v202704.base.definitions.DataDescription;
import de.evoal.languages.v202704.base.definitions.EnumDataDescription;
import de.evoal.languages.v202704.base.definitions.EnumDefinition;
import de.evoal.languages.v202704.base.definitions.RepresentationType;
import de.evoal.languages.v202704.base.definitions.ScaleType;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;
import de.evoal.models.core.ecore.Space;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.core.api.dynamic.EClassProvider;
import de.evoal.core.api.dynamic.ValueConverter;
import de.evoal.core.api.languages.base.DynamicSwitch;

/**
 * Data of an enum (#402): its model, and its values in expressions. {@code evoal-lang} tests its
 *   syntax, which names link and which comparisons are allowed.
 */
public class EnumDataTest {
    /**
     * A module with data of a nominal and of an ordinal enum. The call of {@code 'flag'} holds a
     *   boolean expression.
     */
    private static final String DDL = """
            import "definitions" from 'de.evoal.core.test.parameters.evaluated';

            module test {
                types:
                    nominal enum 'colour' ( red, green, blue );
                    ordinal enum 'size' ( small, medium, large );

                data:
                    data 'c' of enum 'colour';
                    data 'd' of enum 'colour';
                    data 's' of enum 'size';

                constraints:
                    'flag'(%s);
            }
            """;

    private static DataDescriptionModule parse(final String text) {
        return LanguageHelper.parse("test.ddl", text);
    }

    @Nested
    @DisplayName("given data of an enum")
    class EnumData {
        @Test
        public void theDataHasTheScaleOfItsEnum() {
            // when
            final DataDescriptionModule module = parse("""
                    module test {
                        types:
                            ordinal enum 'size' ( small, large );
                        data:
                            data 's' of enum 'size';
                    }
                    """);

            // then
            final EnumDataDescription data = (EnumDataDescription) module.getDescriptions().getFirst();
            Assertions.assertEquals(RepresentationType.ENUM, data.getRepresentation());
            Assertions.assertEquals(ScaleType.ORDINAL, data.getScale());
            Assertions.assertEquals("size", data.getType().getName());
        }

        @Test
        public void theEnumCanBeImported() {
            // when
            final DataDescriptionModule module = parse("""
                    import "data" from 'de.evoal.core.test.enums.colours';

                    module test {
                        data:
                            data 'wall' of enum 'colour';
                    }
                    """);

            // then
            final EnumDataDescription data = (EnumDataDescription) module.getDescriptions().getFirst();
            Assertions.assertEquals("colour", data.getType().getName());
            Assertions.assertEquals(ScaleType.NOMINAL, data.getScale());
        }

        @Test
        public void theDataCanHaveTheNameOfItsEnum() {
            // when
            final DataDescriptionModule module = parse("""
                    module test {
                        types:
                            nominal enum 'colour' ( red, green );
                        data:
                            data 'colour' of enum 'colour';
                    }
                    """);

            // then
            final EnumDataDescription data = (EnumDataDescription) module.getDescriptions().getFirst();
            final Iterable<EObject> contents = module::eAllContents;
            final EnumDefinition colour = StreamSupport.stream(contents.spliterator(), false)
                                                       .filter(EnumDefinition.class::isInstance)
                                                       .map(EnumDefinition.class::cast)
                                                       .findFirst()
                                                       .orElseThrow();
            Assertions.assertSame(colour, data.getType());
        }
    }

    @Nested
    @DisplayName("given a comparison of enum literals")
    class Comparison {
        private static Object evaluate(final String expression) {
            return new ValueConverter().doSwitch(parseExpression(expression));
        }

        private static Expression parseExpression(final String expression) {
            final DataDescriptionModule module = parse(DDL.formatted(expression));

            return module.getConstraints()
                         .getFirst()
                         .getParameters()
                         .getFirst();
        }

        /** Evaluates the expression on a row. A value that is {@code null} is missing. */
        private static Object evaluate(final String expression, final String c, final String d, final String s) {
            final Expression parsed = parseExpression(expression);
            final DataDescriptionModule module = (DataDescriptionModule) EcoreUtil.getRootContainer(parsed);
            final EClassProvider classes = new EClassProvider(new DynamicEClassProvider());
            final Space space = new Space(classes.eClassFor(module));
            final Map<DataDescription, EStructuralFeature> features = new EAnnotationHelper().featuresOf(space);

            final Map<EStructuralFeature, Object> row = new HashMap<>();
            put(row, space, "c", c);
            put(row, space, "d", d);
            put(row, space, "s", s);

            return new DynamicSwitch(row, features).doSwitch(parsed);
        }

        private static void put(final Map<EStructuralFeature, Object> row,
                                final Space space,
                                final String name,
                                final String literal) {
            final EStructuralFeature feature = space.find(name).orElseThrow();
            final EEnum type = (EEnum) feature.getEType();
            row.put(feature, literal == null ? null : Objects.requireNonNull(type.getEEnumLiteral(literal)));
        }

        @ParameterizedTest(name = "{0} is {1}")
        @CsvSource(quoteCharacter = '"', value = {
                "'colour.red' = 'colour.red', true",
                "'colour.red' = 'colour.blue', false",
                "'colour.red' != 'colour.blue', true",
                "'size.small' = 'size.small', true",
                "'size.small' < 'size.large', true",
                "'size.large' <= 'size.medium', false",
                "'size.large' > 'size.medium', true",
                "'size.small' >= 'size.small', true"})
        public void literalsOfTheSameEnumAreCompared(final String expression, final boolean expected) {
            // when
            final Object result = evaluate(expression);

            // then
            Assertions.assertEquals(expected, result);
        }

        @ParameterizedTest(name = "{0} is {1}")
        @CsvSource(quoteCharacter = '"', value = {
                "data 'c' = 'colour.red', true",
                "'colour.green' = data 'd', true",
                "data 'c' = data 'd', false",
                "data 'c' != 'colour.red', false",
                "data 's' > 'size.small', true",
                "data 's' < 'size.medium', false"})
        public void theValuesOfARowAreCompared(final String expression, final boolean expected) {
            // when
            final Object result = evaluate(expression, "red", "green", "medium");

            // then
            Assertions.assertEquals(expected, result);
        }

        @ParameterizedTest(name = "{0} is {1}")
        @CsvSource(quoteCharacter = '"', value = {
                "data 'c' = 'colour.red', false",
                "data 'c' != 'colour.red', true",
                "data 'c' = data 'd', false",
                "data 'c' != data 'd', true"})
        public void aMissingValueIsEqualToNothing(final String expression, final boolean expected) {
            // when
            final Object result = evaluate(expression, null, null, null);

            // then
            Assertions.assertEquals(expected, result);
        }

        @Test
        public void aMissingValueHasNoOrder() {
            // when
            final InvalidComparisonException error = Assertions.assertThrows(
                    InvalidComparisonException.class,
                    () -> evaluate("data 's' < 'size.large'", null, null, null));

            // then
            Assertions.assertEquals("Cannot compare data 's' with 'size.large': the data 's' has no value.",
                                    error.getMessage());
        }
    }
}
