package de.evoal.core.api.languages;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.xtext.EcoreUtil2;
import org.eclipse.xtext.resource.XtextSyntaxDiagnostic;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.interpreter.InvalidComparisonException;
import de.evoal.languages.v202704.base.definitions.DataDescription;
import de.evoal.languages.v202704.base.definitions.EnumDataDescription;
import de.evoal.languages.v202704.base.definitions.EnumDefinition;
import de.evoal.languages.v202704.base.definitions.EnumLiteralDefinition;
import de.evoal.languages.v202704.base.definitions.RepresentationType;
import de.evoal.languages.v202704.base.definitions.ScaleType;
import de.evoal.languages.v202704.base.expressions.Attribute;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.base.expressions.ValueDefinitionReference;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;
import de.evoal.models.core.ecore.Space;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.core.api.dynamic.EClassProvider;
import de.evoal.core.api.dynamic.ValueConverter;
import de.evoal.core.api.languages.base.DynamicSwitch;

/**
 * Data of an enum (#402): its syntax in the DDL, and its values in expressions.
 */
public class EnumDataTest {
    /** A module with data of a nominal and of an ordinal enum. The annotation holds an expression. */
    private static final String DDL = """
            module test {
                types:
                    nominal enum 'colour' ( red, green, blue );
                    nominal enum 'paint' ( red, green, blue );
                    ordinal enum 'size' ( small, medium, large );

                data:
                    data 'c' of enum 'colour';
                    data 'd' of enum 'colour';
                    data 's' of enum 'size';

                    @A { 'a' := %s; }
                    quotient real data 'x';
            }
            """;

    private static DataDescriptionModule parse(final String text) {
        return LanguageHelper.parse("test.ddl", text);
    }

    private static List<String> syntaxErrorsOf(final String content) {
        final EObject module = LanguageHelper.parseAllowingErrors("test.ddl", "module test { " + content + " }");

        return module.eResource()
                     .getErrors()
                     .stream()
                     .filter(XtextSyntaxDiagnostic.class::isInstance)
                     .map(Resource.Diagnostic::getMessage)
                     .toList();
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
            final EnumDefinition colour = EcoreUtil2.eAllOfType(module, EnumDefinition.class).getFirst();
            Assertions.assertSame(colour, data.getType());
        }

        @ParameterizedTest
        @ValueSource(strings = {"string data 'c' of enum 'colour';", "nominal data 'c' of enum 'colour';",
                                "data 'c' of type 'colour';", "data 'c' of enum;"})
        public void otherFormsAreSyntaxErrors(final String data) {
            // when
            final List<String> errors = syntaxErrorsOf("types: nominal enum 'colour' ( red ); data: " + data);

            // then
            Assertions.assertFalse(errors.isEmpty());
        }

        @ParameterizedTest
        @ValueSource(strings = {"types: quotient type 't'; data: data 'c' of enum 't';",
                                "types: nominal enum 't' ( red ); data: real data 'c' of type 't';"})
        public void theOtherKindOfTypeIsNotFound(final String content) {
            // when
            final IllegalStateException error = Assertions.assertThrows(
                    IllegalStateException.class,
                    () -> parse("module test { " + content + " }"));

            // then
            Assertions.assertTrue(error.getMessage().contains("'t'"), error.getMessage());
        }
    }

    @Nested
    @DisplayName("given the literal of a DDL enum in a file of another language")
    class LiteralInAnotherFile {
        private static final String IMPORT = "import \"data\" from 'de.evoal.core.test.enums.colours';\n";

        @ParameterizedTest
        @CsvSource(quoteCharacter = '"', value = {
                "ol, \"configure 'a' for 'p' { 'b' := 'colour.red'; }\"",
                "generator, \"pipeline 'p' [ step { component 'a' { 'b' := 'colour.red'; } } ]\"",
                "mll, \"specify learning-task { input features 'c' output features 'c' } "
                      + "specify model 'a' { 'b' := 'colour.red'; }\""})
        public void theLiteralIsFound(final String extension, final String content) {
            // when
            final EObject module = LanguageHelper.parseAllowingErrors("test." + extension,
                                                                      IMPORT + "module test { " + content + " }");

            // then
            final ValueDefinitionReference reference = EcoreUtil2.eAllOfType(module, ValueDefinitionReference.class)
                                                                 .getFirst();
            final EnumLiteralDefinition literal = Assertions.assertInstanceOf(EnumLiteralDefinition.class,
                                                                              reference.getDefinition());
            Assertions.assertEquals("red", literal.getName());
        }
    }

    @Nested
    @DisplayName("given a comparison of enum literals")
    class Comparison {
        private static Object evaluate(final String expression) {
            return new ValueConverter().doSwitch(parseExpression(expression));
        }

        private static Expression parseExpression(final String expression) {
            final EObject module = LanguageHelper.parseAllowingErrors("test.ddl", DDL.formatted(expression));

            return EcoreUtil2.eAllOfType(module, Attribute.class)
                             .getFirst()
                             .getValue();
        }

        /** Evaluates the expression on a row. A value that is {@code null} is missing. */
        private static Object evaluate(final String expression, final String c, final String d, final String s) {
            final Expression parsed = parseExpression(expression);
            final DataDescriptionModule module = EcoreUtil2.getContainerOfType(parsed, DataDescriptionModule.class);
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

        @ParameterizedTest(name = "{0}")
        @CsvSource(quoteCharacter = '`', value = {
                "'colour.red' < 'colour.blue', `'colour.red' with 'colour.blue': the literals of the nominal enum "
                + "'colour' have no order`",
                "'colour.red' = \"red\", `'colour.red' with \"red\": both have to be literals of the same enum`",
                "1 = 'colour.red', `1 with 'colour.red': both have to be literals of the same enum`",
                "'colour.red' != 'paint.red', `'colour.red' with 'paint.red': both have to be literals of the same "
                + "enum`"})
        public void otherComparisonsAreErrorsWithBothValues(final String expression, final String message) {
            // when
            final InvalidComparisonException error = Assertions.assertThrows(InvalidComparisonException.class,
                                                                             () -> evaluate(expression));

            // then
            Assertions.assertEquals("Cannot compare " + message + ".", error.getMessage());
        }

        @Test
        public void aWrongLiteralForARowIsAnError() {
            // when
            final InvalidComparisonException error = Assertions.assertThrows(
                    InvalidComparisonException.class,
                    () -> evaluate("data 'c' = 'size.small'", "red", "red", "small"));

            // then
            Assertions.assertEquals("Cannot compare 'colour.red' with 'size.small': both have to be literals of the "
                                    + "same enum.", error.getMessage());
        }
    }
}
