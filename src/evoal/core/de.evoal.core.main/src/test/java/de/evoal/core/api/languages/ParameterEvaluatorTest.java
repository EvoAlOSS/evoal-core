package de.evoal.core.api.languages;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.DataDescription;
import de.evoal.languages.v202704.base.expressions.Call;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;

/**
 * Tests {@link ParameterEvaluator} on the parameters of calls in the section {@code constraints}
 *   of a DDL module. The functions of {@code de/evoal/core/test/parameters/evaluated.dl} take one
 *   parameter each, of the type that the test needs.
 */
public class ParameterEvaluatorTest {
    /**
     * @return The parameter of a call of the function in the {@code constraints} section of a DDL
     *   module.
     */
    private static Expression parameter(final String function, final String text) {
        final String ddl = """
                import "definitions" from 'de.evoal.core.test.parameters.evaluated';

                module test {
                    data:
                        quotient real data 'x';

                    constraints:
                        '%s'(%s);
                }
                """.formatted(function, text);
        final DataDescriptionModule module = LanguageHelper.parse("test.ddl", ddl);
        final Call call = module.getConstraints()
                                .getFirst();

        return call.getParameters()
                   .getFirst();
    }

    @Nested
    @DisplayName("given a parameter with operators")
    public class GivenOperators {
        @Test
        public void aNumberIsComputed() {
            // given
            final Expression division = parameter("number", "1 / 2");
            final Expression negation = parameter("number", "-(2 + 1)");

            // when
            final Number quotient = ParameterEvaluator.evaluate(division, Number.class, "number");
            final Number negative = ParameterEvaluator.evaluate(negation, Number.class, "number");

            // then
            Assertions.assertEquals(0.5, quotient);
            Assertions.assertEquals(-3, negative);
        }

        @Test
        public void stringsAreConcatenated() {
            // given
            final Expression concatenation = parameter("text", "\"a\" + \"b\"");

            // when
            final String value = ParameterEvaluator.evaluate(concatenation, String.class, "string");

            // then
            Assertions.assertEquals("ab", value);
        }
    }

    @Nested
    @DisplayName("given a reference to data")
    public class GivenData {
        @Test
        public void theValueIsItsDescription() {
            // given
            final Expression reference = parameter("one", "data 'x'");

            // when
            final DataDescription description = ParameterEvaluator.evaluate(reference, DataDescription.class, "data");

            // then
            Assertions.assertEquals("x", description.getName());
        }

        @Test
        public void anArrayIsAListOfDescriptions() {
            // given
            final Expression array = parameter("all", "[data 'x', data 'x']");

            // when
            final List<?> descriptions = ParameterEvaluator.evaluate(array, List.class, "array of data");

            // then
            Assertions.assertEquals(2, descriptions.size());
            Assertions.assertInstanceOf(DataDescription.class, descriptions.getFirst());
        }
    }

    @Nested
    @DisplayName("given a parameter that has to be a finite number")
    public class GivenAFiniteNumber {
        @ParameterizedTest(name = "{1}")
        @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
                "number | 1 / 0", "number | -1 / 0", "number | 0 / 0", "text | \"a\"", "number | 5 % 0"})
        public void anythingElseIsRejectedWithTheParameter(final String function, final String text) {
            // given
            final Expression parameter = parameter(function, text);

            // when
            final Executable evaluation = () -> ParameterEvaluator.evaluateFiniteNumber(parameter);

            // then
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class, evaluation);
            Assertions.assertEquals("'" + text + "' is no finite number.", e.getMessage());
        }

        @Test
        public void itIsComputed() {
            // given
            final Expression negation = parameter("number", "-(1 / 2)");

            // when
            final Number number = ParameterEvaluator.evaluateFiniteNumber(negation);

            // then
            Assertions.assertEquals(-0.5, number);
        }
    }

    @Nested
    @DisplayName("given a parameter that is no number")
    public class GivenNoNumber {
        @ParameterizedTest(name = "{1}")
        @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
                "text | \"a\"",
                "flag | true",
                "one | data 'x'",
                "number | 5 % 0",
                "numbers | [1, 2]",
                "selection | path \"a\""
        })
        public void theErrorNamesTheParameter(final String function, final String text) {
            // given
            final Expression parameter = parameter(function, text);

            // when
            final Executable evaluation = () -> ParameterEvaluator.evaluate(parameter, Number.class, "number");

            // then
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class, evaluation);
            Assertions.assertEquals("'" + text + "' is no number.", e.getMessage());
        }
    }
}
