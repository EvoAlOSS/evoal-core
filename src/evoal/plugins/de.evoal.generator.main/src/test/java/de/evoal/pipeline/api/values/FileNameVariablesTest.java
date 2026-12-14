package de.evoal.pipeline.api.values;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import de.evoal.core.api.interpreter.InterpreterState;
import de.evoal.languages.v202704.base.definitions.DefinitionsFactory;
import de.evoal.languages.v202704.base.definitions.EnumLiteralDefinition;
import de.evoal.languages.v202704.execution.ExecutionFactory;
import de.evoal.languages.v202704.execution.NamedVariable;
import de.evoal.models.v202704.pipeline.PipelineDefinition;
import de.evoal.models.v202704.pipeline.PipelineFactory;

public class FileNameVariablesTest {
    private final InterpreterState variables = new InterpreterState();

    private void bind(final String name, final Object value) {
        final NamedVariable variable = ExecutionFactory.eINSTANCE.createNamedVariable();
        variable.setName(name);
        variables.put(variable, value);
    }

    private String problemOf(final String fileName) {
        final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                   () -> resolve(fileName));

        return e.getMessage();
    }

    private String resolve(final String fileName) {
        return FileNameVariables.resolve(fileName, variables);
    }

    @Nested
    @DisplayName("given a variable without digits")
    class WithoutDigits {
        @Test
        public void anEnumLiteralIsWrittenWithItsName() {
            // given
            final EnumLiteralDefinition literal = DefinitionsFactory.eINSTANCE.createEnumLiteralDefinition();
            literal.setName("red");
            bind("colour", literal);

            // when, then
            Assertions.assertEquals("data-red.csv", resolve("data-${colour}.csv"));
        }

        @Test
        public void aNameWithAColonIsFoundFirst() {
            // given
            bind("x", 3);
            bind("x:2", 5);

            // when, then
            Assertions.assertEquals("5-003", resolve("${x:2}-${x:3}"));
        }

        @Test
        public void aPipelineIsAnError() {
            // given
            final PipelineDefinition pipeline = PipelineFactory.eINSTANCE.createPipelineDefinition();
            pipeline.setName("main");
            variables.put(pipeline, pipeline);

            // when, then
            Assertions.assertEquals("The file name 'data-${main}.csv' uses 'main', which is no number, string, "
                                    + "boolean or enum literal.", problemOf("data-${main}.csv"));
        }

        @Test
        public void aValueIsNotReplacedAgain() {
            // given
            bind("a", "${b}$1\\");
            bind("b", "wrong");

            // when, then
            Assertions.assertEquals("${b}$1\\-wrong", resolve("${a}-${b}"));
        }

        @Test
        public void itsValueIsWritten() {
            // given
            bind("i", 7);
            bind("real", 7.0);
            bind("text", "a b");
            bind("flag", true);

            // when, then
            Assertions.assertEquals("out/7-7.0-a b-true-7.csv", resolve("out/${i}-${real}-${text}-${flag}-${i}.csv"));
        }

        @Test
        public void otherTextStays() {
            Assertions.assertEquals("a$b{c}${d", resolve("a$b{c}${d"));
        }

        @Test
        public void theValuesOfThePipelinesAreAnError() {
            // given
            PipelineValues.of(variables);

            // when, then
            final String problem = problemOf("${pipeline-values}");
            Assertions.assertTrue(problem.contains("is no number, string, boolean or enum literal"), problem);
        }

        @ParameterizedTest(name = "{0}")
        @CsvSource({"${n}, n", "${n:2}, n", "${}, ''"})
        public void anUnknownVariableIsAnError(final String fileName, final String name) {
            Assertions.assertEquals("The file name '" + fileName + "' uses the variable '" + name + "', which has no "
                                    + "value here. Only the variables of the loops around the statement can be used.",
                                    problemOf(fileName));
        }
    }

    @Nested
    @DisplayName("given a variable with a number of digits")
    class WithDigits {
        @Test
        public void aNumberHasAtLeastTheDigits() {
            final List<Object> values = List.of(0, 7, 29, 100, 7.0, 29L, -0.0, 1e3);
            final List<String> expected = List.of("00", "07", "29", "100", "07", "29", "00", "1000");

            for(int i = 0; i < values.size(); i++) {
                bind("v" + i, values.get(i));
                Assertions.assertEquals(expected.get(i), resolve("${v" + i + ":2}"));
            }
        }

        @Test
        public void aNameWithAColonCanHaveDigits() {
            // given
            bind("x:0", 5);

            // when, then
            Assertions.assertEquals("5-005", resolve("${x:0}-${x:0:3}"));
        }

        @ParameterizedTest(name = "\"{0}\"")
        @ValueSource(strings = {"0", "02", "100", "-1", "two", "", "1.5"})
        public void aWrongNumberOfDigitsIsAnError(final String digits) {
            // given
            bind("i", 7);

            // when, then
            final String fileName = "data-${i:" + digits + "}.csv";
            Assertions.assertEquals("The file name '" + fileName + "' has a wrong number of digits in '${i:" + digits
                                    + "}'. It has to be a whole number from 1 to 99, e.g. '${i:2}'.",
                                    problemOf(fileName));
        }

        @Test
        public void anythingButAWholeNumberThatIsNotNegativeIsAnError() {
            for(final Object value : List.of(7.5, -1, "7", true, Double.NaN, Double.POSITIVE_INFINITY)) {
                bind("v" + value, value);

                final String fileName = "${v" + value + ":2}";
                Assertions.assertEquals("The file name '" + fileName + "' needs a whole number that is not negative "
                                                                       + "for '"
                                        + fileName + "', but the value of 'v" + value + "' is '" + value + "'.",
                                        problemOf(fileName));
            }
        }
    }
}
