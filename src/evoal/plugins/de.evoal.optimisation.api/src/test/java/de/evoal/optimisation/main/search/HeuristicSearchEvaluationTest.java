package de.evoal.optimisation.main.search;

import java.io.File;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mockito;
import org.mockito.invocation.InvocationOnMock;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.board.CoreBlackboardEntries;
import de.evoal.core.api.cdi.ScopeControl;
import de.evoal.models.v202704.optimisation.model.OptimisationModule;

import de.evoal.optimisation.api.board.OptimisationBlackboardEntries;
import de.evoal.optimisation.api.execution.EvaluationPosition;
import de.evoal.optimisation.api.run.RunParameters;
import de.evoal.optimisation.api.run.SearchRunner;
import de.evoal.optimisation.api.statistics.writer.Column;
import de.evoal.optimisation.api.statistics.writer.WriterContext;

/**
 * The check of the number of runs of {@link HeuristicSearchEvaluation} and its runs without
 *   target points, with a search runner that only records the runs.
 */
public class HeuristicSearchEvaluationTest {
    /**
     * @return An application whose {@code optimisation:evaluation-iterations} is the given number.
     */
    private static HeuristicSearchEvaluation evaluationWithIterations(final int iterations)
            throws ReflectiveOperationException {
        final HeuristicSearchEvaluation evaluation = new HeuristicSearchEvaluation();
        inject(evaluation, "iterations", iterations);

        return evaluation;
    }

    private static void inject(final HeuristicSearchEvaluation evaluation, final String name, final Object value)
            throws ReflectiveOperationException {
        final Field field = HeuristicSearchEvaluation.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(evaluation, value);
    }

    @Nested
    @DisplayName("given fewer than one run per target")
    class TooFewIterations {
        @ParameterizedTest
        @ValueSource(ints = {0, -1})
        public void theRunIsRejectedWithTheNameOfTheParameter(final int iterations)
                throws ReflectiveOperationException {
            // given
            final HeuristicSearchEvaluation evaluation = evaluationWithIterations(iterations);

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class, evaluation::run);

            // then
            final String message = e.getMessage();
            final boolean namesTheParameter = message.contains(OptimisationBlackboardEntries.EVALUATION_ITERATIONS);
            Assertions.assertTrue(namesTheParameter, message);
        }
    }

    @Nested
    @DisplayName("given three runs of the OL file configurations/search.ol without target points")
    class RunsWithoutTargets {
        private static final File OUTPUT_FOLDER = new File("output", "search");

        private final Blackboard board = Mockito.mock(Blackboard.class);

        private final OptimisationModule configuration = Mockito.mock(OptimisationModule.class);

        private final WriterContext context = new WriterContext();

        private HeuristicSearchEvaluation evaluation;

        /**
         * The value of the column {@code repetition} during each run.
         */
        private final List<Object> repetitions = new ArrayList<>();

        private final SearchRunner runner = Mockito.mock(SearchRunner.class);

        @Test
        public void everyRunHasItsNumberTheFolderOfTheFileAndItsRepetition() {
            // when
            evaluation.run();

            // then
            final ArgumentCaptor<RunParameters> parameters = ArgumentCaptor.forClass(RunParameters.class);
            Mockito.verify(runner, Mockito.times(3))
                   .run(Mockito.same(configuration), parameters.capture());

            final List<RunParameters> runs = parameters.getAllValues();
            for(int i = 0; i < runs.size(); ++i) {
                final RunParameters run = runs.get(i);
                final long number = run.number();
                final File outputFolder = run.outputFolder();
                final EvaluationPosition position = run.position();
                final EvaluationPosition expectedPosition = EvaluationPosition.withoutTarget(i, 3);
                final Object target = run.target();

                Assertions.assertEquals(i, number);
                Assertions.assertEquals(OUTPUT_FOLDER, outputFolder);
                Assertions.assertEquals(expectedPosition, position);
                Assertions.assertNull(target);
            }
        }

        /**
         * Records the value of the column {@code repetition} of the run.
         */
        private Object recordRepetition(final InvocationOnMock invocation) {
            final List<Column> columns = context.getColumns();
            final Column repetition = columns.getFirst();
            final Object value = context.get(repetition);
            repetitions.add(value);

            return null;
        }

        /**
         * Runs the body of the evaluation as {@link SearchRunner#evaluate} does.
         */
        private Object runBody(final InvocationOnMock invocation) throws Throwable {
            final ScopeControl.Body<?> body = invocation.getArgument(1);
            body.run();

            return null;
        }

        @BeforeEach
        public void setUp() throws Throwable {
            evaluation = evaluationWithIterations(3);
            inject(evaluation, "board", board);
            inject(evaluation, "context", context);
            inject(evaluation, "olFile", "configurations/search.ol");
            inject(evaluation, "runner", runner);

            Mockito.<Object>when(board.get(OptimisationBlackboardEntries.EVALUATION_OUTPUT_FOLDER))
                   .thenReturn("output");
            Mockito.when(runner.setUp("configurations/search.ol", List.of()))
                   .thenReturn(configuration);
            Mockito.doAnswer(this::runBody)
                   .when(runner)
                   .evaluate(Mockito.any(), Mockito.any());
            Mockito.doAnswer(this::recordRepetition)
                   .when(runner)
                   .run(Mockito.any(), Mockito.any());
        }

        @Test
        public void theRunsShareOneEvaluationInTheFolderOfTheFile() throws Throwable {
            // when
            evaluation.run();

            // then
            final InOrder order = Mockito.inOrder(runner);
            order.verify(runner)
                 .setUp("configurations/search.ol", List.of());
            order.verify(runner)
                 .evaluate(Mockito.eq(OUTPUT_FOLDER), Mockito.any());
            order.verify(runner, Mockito.times(3))
                 .run(Mockito.any(), Mockito.any());
        }

        @Test
        public void theOverridesOfTheBlackboardChangeTheConfiguration() throws Throwable {
            // given
            final List<String> overrides = List.of("/algorithm/'size' := 40");
            Mockito.<Object>when(board.getOrNull(CoreBlackboardEntries.OVERRIDES))
                   .thenReturn(overrides);
            Mockito.when(runner.setUp("configurations/search.ol", overrides))
                   .thenReturn(configuration);

            // when
            evaluation.run();

            // then
            Mockito.verify(runner)
                   .setUp("configurations/search.ol", overrides);
        }

        @Test
        public void theStatisticsGetTheRepetitionButNoTarget() {
            // when
            evaluation.run();

            // then
            final List<Column> columns = context.getColumns();
            final List<String> names = columns.stream()
                                              .map(Column::getName)
                                              .toList();
            final List<String> expectedNames = List.of("repetition");
            final List<Object> expectedRepetitions = List.of(0, 1, 2);
            Assertions.assertEquals(expectedNames, names);
            Assertions.assertEquals(expectedRepetitions, repetitions);
        }
    }
}
