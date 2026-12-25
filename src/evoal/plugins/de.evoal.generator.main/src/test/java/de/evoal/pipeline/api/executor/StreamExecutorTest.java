package de.evoal.pipeline.api.executor;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.DoublePredicate;
import java.util.stream.Stream;

import lombok.NonNull;

import org.eclipse.emf.ecore.EStructuralFeature;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.api.dynamic.EClassProvider;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.pipeline.api.model.FiniteComponent;
import de.evoal.pipeline.api.model.PipelineComponent;
import de.evoal.pipeline.api.model.PipelineComponentImpl;
import de.evoal.pipeline.api.model.PipelineComposite;
import de.evoal.pipeline.api.model.PipelineFilterImpl;
import de.evoal.pipeline.api.model.PipelineSource;
import de.evoal.pipeline.api.model.PipelineStreamProcessor;
import de.evoal.pipeline.impl.components.misc.Limit;

/**
 * Filters, stream processors and finite components in the {@link StreamExecutor}: a filter
 *   drops rows, a limit after it counts the rows that passed, a stream processor sees all rows
 *   first, and the stream ends before a finite component that has no more rows.
 */
public class StreamExecutorTest {
    private final Space space = new Space(new EClassProvider().eClassFor(
            LanguageHelper.<DataDescriptionModule>loadFromClasspath("de/evoal/pipeline/test/data.ddl")));

    private final EStructuralFeature x = space.find("x").orElseThrow();

    private static PipelineComposite pipeline(final PipelineComponent... components) {
        return new PipelineComposite(List.of(components));
    }

    /**
     * An endless source of the rows x = 0, 1, 2, ...
     */
    private final class Counter extends PipelineComponentImpl implements PipelineSource {
        @Override
        public @NonNull Stream<@NonNull TypedEObject> toStream() {
            return Stream.iterate(0.0, value -> value + 1.0)
                         .map(value -> {
                             final TypedEObject row = space.newEObject();
                             row.eSet(x, value);
                             return row;
                         });
        }

        @Override
        public @NonNull TypedEObject apply(final @NonNull TypedEObject object) {
            return object;
        }
    }

    /**
     * Passes on the rows whose x satisfies a condition.
     */
    private final class Condition extends PipelineFilterImpl {
        private final DoublePredicate condition;

        private Condition(final int maximumConsecutiveRejections, final DoublePredicate condition) {
            super("condition", maximumConsecutiveRejections);
            this.condition = condition;
        }

        @Override
        protected Optional<String> violation(final @NonNull TypedEObject row) {
            final double value = (Double) row.eGet(x);

            return condition.test(value) ? Optional.empty() : Optional.of("has x = " + value);
        }
    }

    /**
     * Records the x of every row it sees.
     */
    private static final class Recorder extends PipelineComponentImpl {
        private final EStructuralFeature feature;

        private final List<Double> values = new ArrayList<>();

        private Recorder(final EStructuralFeature feature) {
            this.feature = feature;
        }

        @Override
        public @NonNull TypedEObject apply(final @NonNull TypedEObject object) {
            values.add((Double) object.eGet(feature));
            return object;
        }
    }

    /**
     * Holds back the whole stream and passes on its rows with x shifted by their mean, as a
     *   step that fits on all rows before it changes the first one.
     */
    private final class Centering extends PipelineComponentImpl implements PipelineStreamProcessor {
        @Override
        public @NonNull Stream<@NonNull TypedEObject> process(final @NonNull Stream<@NonNull TypedEObject> rows) {
            return Stream.of(rows)
                         .flatMap(stream -> {
                             final List<TypedEObject> collected = stream.toList();
                             final double mean = collected.stream()
                                                          .mapToDouble(r -> (Double) r.eGet(x))
                                                          .average()
                                                          .orElse(0.0);
                             collected.forEach(r -> r.eSet(x, (Double) r.eGet(x) - mean));
                             return collected.stream();
                         });
        }

        @Override
        public @NonNull TypedEObject apply(final @NonNull TypedEObject object) {
            throw new IllegalStateException("the executor calls process");
        }
    }

    /**
     * Delivers a fixed number of rows: it adds its row number to x, as a 'reader' in the middle
     *   of a pipeline fills the rows of an endless source.
     */
    private final class Rows extends PipelineComponentImpl implements FiniteComponent {
        private final int rows;

        private int delivered;

        private Rows(final int rows) {
            this.rows = rows;
        }

        @Override
        public boolean hasMoreRows() {
            return delivered < rows;
        }

        @Override
        public String describe() {
            return rows + " rows";
        }

        @Override
        public @NonNull TypedEObject apply(final @NonNull TypedEObject object) {
            if(!hasMoreRows()) {
                throw new IllegalStateException("read past the end");
            }

            object.eSet(x, (Double) object.eGet(x) + 1000.0 * ++delivered);
            return object;
        }
    }

    @Nested
    @DisplayName("given a filter and a limit")
    class FilterAndLimit {
        @Test
        public void aFilterThatDropsTooManyRowsInARowStopsTheRun() {
            // given
            final PipelineComposite pipeline = pipeline(new Counter(), new Condition(3, value -> value >= 100.0),
                                                        new Limit(4));

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                                                                    () -> new StreamExecutor().execute(pipeline));

            // then
            Assertions.assertTrue(e.getMessage().contains("'condition' dropped 3 rows in a row"), e.getMessage());
            Assertions.assertTrue(e.getMessage().contains("x = 2.0"), e.getMessage());
        }

        @Test
        public void theLimitCountsTheRowsThatPassedTheFilter() {
            // given
            final Recorder recorder = new Recorder(x);
            final PipelineComposite pipeline = pipeline(new Counter(), new Condition(10, value -> value % 2.0 == 0.0),
                                                        new Limit(4), recorder);

            // when
            new StreamExecutor().execute(pipeline);

            // then
            Assertions.assertEquals(List.of(0.0, 2.0, 4.0, 6.0), recorder.values);
        }
    }

    @Nested
    @DisplayName("given empty pipelines before the source")
    class EmptyPipelines {
        @Test
        public void aPipelineStartsWithTheFirstComponentBehindEmptyPipelines() {
            // given
            final PipelineComposite empty = pipeline();
            final PipelineComposite nested = pipeline(empty);
            final Recorder recorder = new Recorder(x);
            final PipelineComposite pipeline = pipeline(nested, empty, new Counter(), new Limit(2), recorder);

            // when
            new StreamExecutor().execute(pipeline);

            // then
            Assertions.assertEquals(List.of(0.0, 1.0), recorder.values);
        }
    }

    @Nested
    @DisplayName("given a stream processor")
    class StreamProcessor {
        @Test
        public void aPipelineRunsOnGivenRows() {
            // given
            final TypedEObject row = space.newEObject();
            row.eSet(x, 3.0);

            // when
            final List<TypedEObject> result = new StreamExecutor().execute(pipeline(new Centering()), List.of(row));

            // then
            Assertions.assertEquals(List.of(0.0), result.stream().map(r -> (Double) r.eGet(x)).toList());
        }

        @Test
        public void aStreamProcessorSeesAllRowsBeforeTheNextStep() {
            // given
            final Recorder recorder = new Recorder(x);

            // when
            new StreamExecutor().execute(pipeline(new Counter(), new Limit(5), new Centering(), recorder));

            // then
            Assertions.assertEquals(List.of(-2.0, -1.0, 0.0, 1.0, 2.0), recorder.values);
        }
    }

    @Nested
    @DisplayName("given a finite component")
    class FiniteComponents {
        @Test
        public void aFiniteComponentAfterAFilterDeliversOnlyThePassedRows() {
            // given
            final PipelineComposite pipeline = pipeline(new Counter(), new Condition(10, value -> value % 2.0 == 0.0),
                                                        new Rows(4));

            // when
            final long written = new StreamExecutor().execute(pipeline);

            // then
            Assertions.assertEquals(4, written);
        }

        @Test
        public void aFiniteComponentInTheMiddleEndsTheStream() {
            // given
            final Recorder recorder = new Recorder(x);

            // when
            final long written = new StreamExecutor().execute(pipeline(new Counter(), new Rows(3), recorder));

            // then
            Assertions.assertEquals(3, written);
            Assertions.assertEquals(List.of(1000.0, 2001.0, 3002.0), recorder.values);
        }

        @Test
        public void aLimitBeforeTheEndOfAFiniteComponentEndsTheStream() {
            // given
            final Rows rows = new Rows(5);

            // when
            final long written = new StreamExecutor().execute(pipeline(new Counter(), rows, new Limit(3)));

            // then
            Assertions.assertEquals(3, written);
            Assertions.assertTrue(rows.hasMoreRows());
        }

        @Test
        public void theShortestOfTwoFiniteComponentsEndsTheStream() {
            // when
            final long written = new StreamExecutor().execute(pipeline(new Counter(), new Rows(5), new Rows(2)));

            // then
            Assertions.assertEquals(2, written);
        }
    }
}
