package de.evoal.core.api.languages;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.DataDescription;
import de.evoal.languages.v202704.base.expressions.Call;
import de.evoal.languages.v202704.base.expressions.Expression;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;

public class ParameterEvaluatorTest {
    /**
     * @return The parameter of a call in the {@code constraints} section of a DDL module. The
     *   called function is not defined, which does not matter here.
     */
    private static Expression parameter(final String text) {
        final String ddl = """
                module test {
                    data:
                        quotient real data 'x';

                    constraints:
                        'declare'(%s);
                }
                """.formatted(text);
        final DataDescriptionModule module = LanguageHelper.parseAllowingErrors("test.ddl", ddl);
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
            final Expression division = parameter("1 / 2");
            final Expression negation = parameter("-(2 + 1)");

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
            final Expression concatenation = parameter("\"a\" + \"b\"");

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
            final Expression reference = parameter("data 'x'");

            // when
            final DataDescription description = ParameterEvaluator.evaluate(reference, DataDescription.class, "data");

            // then
            Assertions.assertEquals("x", description.getName());
        }

        @Test
        public void anArrayIsAListOfDescriptions() {
            // given
            final Expression array = parameter("[data 'x', data 'x']");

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
        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"1 / 0", "-1 / 0", "0 / 0", "\"a\"", "5 % 0"})
        public void anythingElseIsRejectedWithTheParameter(final String text) {
            // given
            final Expression parameter = parameter(text);

            // when
            final Executable evaluation = () -> ParameterEvaluator.evaluateFiniteNumber(parameter);

            // then
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class, evaluation);
            Assertions.assertEquals("'" + text + "' is no finite number.", e.getMessage());
        }

        @Test
        public void itIsComputed() {
            // given
            final Expression negation = parameter("-(1 / 2)");

            // when
            final Number number = ParameterEvaluator.evaluateFiniteNumber(negation);

            // then
            Assertions.assertEquals(-0.5, number);
        }
    }

    @Nested
    @DisplayName("given a parameter that is no number")
    public class GivenNoNumber {
        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {
                "\"a\"",
                "true",
                "data 'x'",
                "data 'x' + 1",
                "-\"a\"",
                "\"a\" * 2",
                "1 AND 0",
                "5 % 0",
                "[1, 2]",
                "other(1)",
                "path \"a\"",
                "self.'a'"
        })
        public void theErrorNamesTheParameter(final String text) {
            // given
            final Expression parameter = parameter(text);

            // when
            final Executable evaluation = () -> ParameterEvaluator.evaluate(parameter, Number.class, "number");

            // then
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class, evaluation);
            Assertions.assertEquals("'" + text + "' is no number.", e.getMessage());
        }
    }
}
