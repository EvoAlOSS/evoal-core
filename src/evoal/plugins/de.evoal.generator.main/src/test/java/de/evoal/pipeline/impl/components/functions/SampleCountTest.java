package de.evoal.pipeline.impl.components.functions;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import de.evoal.core.api.interpreter.InterpreterState;
import de.evoal.core.api.interpreter.ProgramExecutionSwitch;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.execution.CallStatement;
import de.evoal.languages.v202704.generator.GeneratorModule;
import de.evoal.models.v202704.pipeline.ConcreteStep;
import de.evoal.models.v202704.pipeline.PipelineDefinition;
import de.evoal.models.v202704.pipeline.PipelineModule;

import de.evoal.pipeline.api.values.FileNameVariables;
import de.evoal.pipeline.impl.internal.GeneratorConversions;

/**
 * The number of samples of {@code write ... with n samples} is an expression (#399): it is
 *   evaluated whenever the statement runs, and an invalid value stops the run before the file is
 *   created.
 */
public class SampleCountTest {
    private static final String MODULE = """
            import "definitions" from 'de.evoal.pipeline.base';
            import "definitions" from 'de.evoal.pipeline.misc';
            import "definitions" from 'de.evoal.pipeline.test.constants';
            import "definitions" from 'de.evoal.pipeline.test.probe';
            import "data" from 'de.evoal.pipeline.test.data';

            module test {
                pipeline 'main' [
                ]

                pipeline 'limit-count' [
                    step { component 'constants' { constants := [2.0]; } }
                ]

                begin
                    %s
                end
            }
            """;

    /**
     * The counts of the limits that a file is written with, in the order of the pipelines. The
     *   limit of the write statement is the last one. A file that is not created is missing.
     */
    private final Map<String, List<Integer>> limitsOfFiles = new TreeMap<>();

    /**
     * The number of rows that the pipelines deliver.
     */
    private int rows = Integer.MAX_VALUE;

    /**
     * The DL types of the steps that a file is written with, in the order of the pipelines.
     */
    private final Map<String, List<String>> stepsOfFiles = new TreeMap<>();

    private static Integer countOf(final EObject limit) {
        final EStructuralFeature feature = limit.eClass()
                                                .getEStructuralFeature("count");

        return (Integer) limit.eGet(feature);
    }

    private static List<Integer> limitsOf(final List<PipelineDefinition> pipelines) {
        return pipelines.stream()
                        .map(PipelineDefinition::getSteps)
                        .flatMap(List::stream)
                        .map(ConcreteStep.class::cast)
                        .map(ConcreteStep::getConfiguration)
                        .filter(configuration -> "limit".equals(configuration.eClass().getName()))
                        .map(SampleCountTest::countOf)
                        .toList();
    }

    private void run(final String statements) {
        final String text = MODULE.formatted(statements);
        final GeneratorModule module = LanguageHelper.parse("test.generator", text);
        final PipelineModule converted = GeneratorConversions.convert(module);
        final GenerateFunction function = new RecordingFunction();
        final InterpreterState state = new InterpreterState();
        final ProgramExecutionSwitch interpreter = new ProgramExecutionSwitch(state) {
            @Override
            public Object caseCallStatement(final CallStatement statement) {
                return function.call(context, argumentsOf(statement.getCall()));
            }
        };

        interpreter.doSwitch(converted.getProgram());
    }

    private static List<String> stepsOf(final List<PipelineDefinition> pipelines) {
        return pipelines.stream()
                        .map(PipelineDefinition::getSteps)
                        .flatMap(List::stream)
                        .map(ConcreteStep.class::cast)
                        .map(ConcreteStep::getConfiguration)
                        .map(EObject::eClass)
                        .map(EClass::getName)
                        .toList();
    }

    private void write(final String count) {
        run("write \"data.csv\" with " + count + " samples from executing ['main'];");
    }

    @Nested
    @DisplayName("given a whole number")
    public class GivenAWholeNumber {
        @ParameterizedTest(name = "{0}")
        @CsvSource({"0, 0", "5, 5", "1e3, 1000", "0.8 * 1000, 800", "29 * 100 / 100, 29", "2 * 3 + 1, 7", "i, 42"})
        public void itLimitsTheRows(final String count, final int expected) {
            // when
            write(count);

            // then
            Assertions.assertEquals(Map.of("data.csv", List.of(expected)), limitsOfFiles);
        }
    }

    @Nested
    @DisplayName("given a division of integers")
    public class GivenADivisionOfIntegers {
        @ParameterizedTest(name = "{0}")
        @CsvSource({"5 / 2, 2", "0 - 1 / 2, 0", "1 / 2 * 5, 2", "i / 4, 10", "10 / 2, 5"})
        public void itsFractionIsCut(final String count, final int expected) {
            // when
            write(count);

            // then
            Assertions.assertEquals(Map.of("data.csv", List.of(expected)), limitsOfFiles);
        }

        @Test
        public void aNegativeNumberAfterTheCutIsRejected() {
            // when: the number is known only during the run
            final IllegalArgumentException e = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> run("for n in [0] begin write \"data.csv\" with n - 3 / 2 samples from executing ['main']; "
                              + "end"));

            // then
            Assertions.assertEquals("The number of samples of 'write \"data.csv\"' has to be a whole number from 0 to "
                                    + "2147483647, but it is '-1'.", e.getMessage());
        }

        @Test
        public void aLoopVariableDividedIsCutInEveryRun() {
            // when
            run("""
                for n in [1 to 8 increment by 3] begin
                    write "data-${n}.csv" with n / 4 samples from executing ['main'];
                end
                """);

            // then
            Assertions.assertEquals(Map.of("data-1.csv", List.of(0), "data-4.csv", List.of(1),
                                           "data-7.csv", List.of(1)),
                                    limitsOfFiles);
        }
    }

    @Nested
    @DisplayName("given a loop variable")
    public class GivenALoopVariable {
        @Test
        public void everyRunHasItsOwnLimit() {
            // when
            run("""
                for n in [4, 2, 6] begin
                    write "data-${n}.csv" with n samples from executing ['main'];
                end
                """);

            // then
            Assertions.assertEquals(Map.of("data-4.csv", List.of(4), "data-2.csv", List.of(2),
                                           "data-6.csv", List.of(6)),
                                    limitsOfFiles);
        }

        @Test
        public void nestedLoopsHaveTheirOwnLimits() {
            // when
            run("""
                for n in [1, 2] begin
                    for k in [n to 2 increment by 1] begin
                        write "data-${n}-${k}.csv" with 10 * n + k samples from executing ['main'];
                    end
                    write "data-${n}.csv" with n samples from executing ['main'];
                end
                """);

            // then
            Assertions.assertEquals(Map.of("data-1-1.csv", List.of(11), "data-1-2.csv", List.of(12),
                                           "data-1.csv", List.of(1), "data-2-2.csv", List.of(22),
                                           "data-2.csv", List.of(2)),
                                    limitsOfFiles);
        }
    }

    @Nested
    @DisplayName("given anything else")
    public class GivenAnythingElse {
        @Test
        public void aCallIsRejectedByTheInterpreter() {
            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                                                                    () -> write("'number'()"));

            // then
            Assertions.assertEquals("Not yet implemented", e.getMessage());
            Assertions.assertEquals(Map.of(), limitsOfFiles);
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"'main'", "'limit-count'"})
        public void aPipelineIsRejectedBeforeTheFileIsCreated(final String pipeline) {
            // given: evoal-lang rejects a pipeline as the number, but not a loop variable over pipelines
            final String statements = "for p in [%s] begin write \"data.csv\" with p samples from executing "
                                      + "['main']; end";

            // when
            final IllegalArgumentException e = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> run(statements.formatted(pipeline)));

            // then
            Assertions.assertTrue(e.getMessage().startsWith("The number of samples of 'write \"data.csv\"'"),
                                  e.getMessage());
            Assertions.assertEquals(Map.of(), limitsOfFiles);
        }

        @ParameterizedTest(name = "{1} with n = {0}")
        @CsvSource(delimiter = '|', value = {"2.5 | n | 2.5", "-1 | n | -1", "1e10 | n | 1.0E10",
                                             "0.29 | n * 100 | 28.999999999999996", "1 | n / 0 | Infinity"})
        public void itIsRejectedBeforeTheFileIsCreated(final String loopValue, final String count, final String value) {
            // given: the number is known only during the run
            final String statements = "for n in [%s] begin write \"data.csv\" with %s samples from executing "
                                      + "['main']; end";

            // when
            final IllegalArgumentException e = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> run(statements.formatted(loopValue, count)));

            // then
            Assertions.assertEquals("The number of samples of 'write \"data.csv\"' has to be a whole number from 0 to "
                                    + "2147483647, but it is '" + value + "'.", e.getMessage());
            Assertions.assertEquals(Map.of(), limitsOfFiles);
        }
    }

    @Nested
    @DisplayName("given a pipeline with the name of the limit")
    public class GivenThePipelineLimitCount {
        @Test
        public void itKeepsItsOwnSteps() {
            // when
            run("write \"data.csv\" with 5 samples from executing ['limit-count', 'main'];");

            // then
            Assertions.assertEquals(Map.of("data.csv", List.of("empty", "constants", "limit", "writer")), stepsOfFiles);
            Assertions.assertEquals(Map.of("data.csv", List.of(5)), limitsOfFiles);
        }
    }

    @Nested
    @DisplayName("given a finite component with fewer rows")
    public class GivenTooFewRows {
        @Test
        public void theMessageNamesTheEvaluatedNumber() {
            // given
            rows = 3;

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class, () -> run("""
                    for n in [2, 4] begin
                        write "data-${n}.csv" with n + 1 samples from executing ['main'];
                    end
                    """));

            // then
            Assertions.assertTrue(e.getMessage().startsWith("'write \"data-4.csv\" with 5 samples' wrote only 3 rows"),
                                  e.getMessage());
        }
    }

    /**
     * Records the limits instead of running the pipelines.
     */
    private final class RecordingFunction extends GenerateFunction {
        @Override
        protected Result run(final InterpreterState context, final String configuredName,
                             final List<PipelineDefinition> pipelines) {
            final String filename = FileNameVariables.resolve(configuredName, context);
            final List<Integer> limits = limitsOf(pipelines);
            limitsOfFiles.put(filename, limits);
            final List<String> steps = stepsOf(pipelines);
            stepsOfFiles.put(filename, steps);

            final int written = Math.min(rows, limits.getLast());

            return new Result(written, List.of("the file 'rows.csv' (3 rows)"));
        }
    }
}
