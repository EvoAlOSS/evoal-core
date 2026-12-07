package de.evoal.optimisation.api.execution;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;

import jakarta.enterprise.inject.Instance;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EcoreFactory;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import org.mockito.Mockito;

import de.evoal.core.api.reproducibility.ReproducibilityProtocol;
import de.evoal.models.v202704.optimisation.memory.Execution;
import de.evoal.models.v202704.optimisation.memory.FitnessComponentDefinition;
import de.evoal.models.v202704.optimisation.memory.Iteration;
import de.evoal.models.v202704.optimisation.memory.MemoryFactory;
import de.evoal.models.v202704.optimisation.memory.MetricDefinition;
import de.evoal.models.v202704.optimisation.memory.MetricKind;
import de.evoal.models.v202704.optimisation.memory.MetricScope;
import de.evoal.models.v202704.optimisation.memory.MetricValueType;
import de.evoal.models.v202704.optimisation.memory.PropertyDefinition;
import de.evoal.models.v202704.optimisation.memory.PropertyScope;
import de.evoal.models.v202704.optimisation.memory.PropertyValueType;
import de.evoal.models.v202704.optimisation.memory.ReproducibilityNote;

import de.evoal.optimisation.api.fitness.FitnessComponent;
import de.evoal.optimisation.api.fitness.FitnessLayout;
import de.evoal.optimisation.api.fitness.Goal;

/**
 * The recorder of the execution ({@link ExecutionRecorder}): its phases, the metric, fitness and
 *   property definitions, the metrics of the contributors and the reproducibility notes.
 */
public class ExecutionRecorderTest {
    private final FakeContributor contributor = new FakeContributor();

    private final ReproducibilityProtocol protocol = new ReproducibilityProtocol();

    private final ExecutionRecorder recorder = new ExecutionRecorder();

    /**
     * Whether the recorder knows a metric of the given name.
     */
    private boolean defines(final String name) {
        final Optional<MetricDefinition> definition = recorder.findDefinition(name);

        return definition.isPresent();
    }

    private static MetricDefinition definition(final String name, final MetricScope scope) {
        final MetricDefinition definition = MemoryFactory.eINSTANCE.createMetricDefinition();
        definition.setName(name);
        definition.setKind(MetricKind.COUNTER);
        definition.setValueType(MetricValueType.INTEGER);
        definition.setScope(scope);
        definition.setDescription(name);

        return definition;
    }

    /**
     * The execution metric of the given name.
     */
    private Number executionMetric(final String name) {
        final Execution execution = recorder.getExecution();

        return execution.getMetrics()
                        .get(name);
    }

    @BeforeEach
    @SuppressWarnings("unchecked")
    public void injectContributors() throws Exception {
        final Instance<MetricContributor> contributors = Mockito.mock(Instance.class, Mockito.CALLS_REAL_METHODS);
        Mockito.doAnswer(invocation -> List.<MetricContributor>of(contributor).iterator())
               .when(contributors)
               .iterator();

        final Field field = ExecutionRecorder.class.getDeclaredField("contributors");
        field.setAccessible(true);
        field.set(recorder, contributors);

        final Field protocolField = ExecutionRecorder.class.getDeclaredField("reproducibility");
        protocolField.setAccessible(true);
        protocolField.set(recorder, protocol);
    }

    private static Iteration iteration() {
        return MemoryFactory.eINSTANCE.createIteration();
    }

    /**
     * @return A layout with the component of a goal for the objective {@code y} and the
     *   component {@code violation} without goal.
     */
    private static FitnessLayout layout() {
        final EAttribute objective = EcoreFactory.eINSTANCE.createEAttribute();
        objective.setName("y");

        final FitnessComponent goal = FitnessComponent.of(new Goal.Minimise(objective));
        final FitnessComponent violation = FitnessComponent.named("violation");
        final List<FitnessComponent> components = List.of(goal, violation);

        return new FitnessLayout(components);
    }

    /**
     * Defines the iteration metric {@code counter} and the execution metric {@code limit},
     *   and writes the value 7 for {@code counter} (or the metric in {@code writtenMetric}).
     */
    private static class FakeContributor implements MetricContributor {
        private ExecutionRecorder recorder;

        private String writtenMetric = "counter";

        @Override
        public void contributeDefinitions(final ExecutionRecorder recorder) {
            this.recorder = recorder;

            final MetricDefinition counter = definition("counter", MetricScope.ITERATION);
            final MetricDefinition limit = definition("limit", MetricScope.EXECUTION);
            recorder.define(counter);
            recorder.define(limit);
        }

        @Override
        public void contributeTo(final Iteration iteration) {
            iteration.getMetrics()
                     .put(writtenMetric, 7L);
        }
    }

    @Nested
    @DisplayName("given a new recorder")
    class NewRecorder {
        @Test
        public void everyRecorderHasItsOwnExecution() {
            // given
            final ExecutionRecorder other = new ExecutionRecorder();

            // when
            final Execution execution = recorder.getExecution();
            final Execution otherExecution = other.getExecution();

            // then
            Assertions.assertNotSame(execution, otherExecution);
        }

        @Test
        public void itIsInItsDefinitionPhase() {
            // given
            final MetricDefinition definition = definition("early", MetricScope.ITERATION);

            // when
            recorder.define(definition);

            // then
            final boolean definesEarly = defines("early");
            Assertions.assertTrue(definesEarly);
        }

        @Test
        public void theContributorsDefineTheirMetricsWhenTheContainerCreatesIt() {
            // given
            final boolean definedBefore = defines("counter");
            Assertions.assertFalse(definedBefore);

            // when
            recorder.defineContributions();

            // then
            final boolean definedAfter = defines("counter");
            Assertions.assertTrue(definedAfter);
        }
    }

    @Nested
    @DisplayName("given a run in its definition phase")
    class DefinitionPhase {
        @Test
        public void aMetricIsDefinedOnce() {
            // given
            final MetricDefinition duplicate = definition("counter", MetricScope.ITERATION);

            // when
            final Executable definition = () -> recorder.define(duplicate);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, definition);
        }

        @Test
        public void aNewFitnessDefinitionReplacesTheOldOne() {
            // given
            final FitnessLayout layout = layout();
            recorder.defineFitness(layout);

            // when
            recorder.defineFitness(FitnessLayout.EMPTY);

            // then
            final Execution execution = recorder.getExecution();
            final List<FitnessComponentDefinition> components = execution.getFitnessComponents();
            final boolean noComponents = components.isEmpty();
            Assertions.assertTrue(noComponents);
        }

        @Test
        public void anExecutionMetricIsRecordedInTheExecution() {
            // when
            recorder.recordExecutionMetric("limit", 5L);

            // then
            final Number limit = executionMetric("limit");
            Assertions.assertEquals(5L, limit);
        }

        @Test
        public void anIterationMetricIsNotRecordedInTheExecution() {
            // when
            final Executable recording = () -> recorder.recordExecutionMetric("counter", 5L);

            // then
            Assertions.assertThrows(IllegalStateException.class, recording);
        }

        @BeforeEach
        public void defineContributions() {
            recorder.defineContributions();
        }

        @Test
        public void iterationsCannotBeRecorded() {
            // given
            final Iteration iteration = iteration();

            // when
            final Executable recording = () -> recorder.recordMetrics(iteration);

            // then
            Assertions.assertThrows(IllegalStateException.class, recording);
        }

        @Test
        public void theContributorsDefineTheirMetrics() {
            // when
            final boolean definesCounter = defines("counter");
            final boolean definesLimit = defines("limit");

            // then
            Assertions.assertSame(recorder, contributor.recorder);
            Assertions.assertTrue(definesCounter);
            Assertions.assertTrue(definesLimit);
        }

        @Test
        public void theFitnessComponentsAreRecordedInTheirOrder() {
            // given
            final FitnessLayout layout = layout();

            // when
            recorder.defineFitness(layout);

            // then
            final Execution execution = recorder.getExecution();
            final List<FitnessComponentDefinition> components = execution.getFitnessComponents();
            final List<String> names = components.stream()
                                                 .map(FitnessComponentDefinition::getName)
                                                 .toList();
            final String objective = components.get(0)
                                               .getObjective()
                                               .getName();
            final FitnessComponentDefinition violation = components.get(1);
            final Object violationObjective = violation.getObjective();

            final List<String> expected = List.of("y", "violation");
            Assertions.assertEquals(expected, names);
            Assertions.assertEquals("y", objective);
            Assertions.assertNull(violationObjective);
        }

        @Test
        public void theRunCannotBeFinished() {
            // when
            final Executable finishing = recorder::finishRun;

            // then
            Assertions.assertThrows(IllegalStateException.class, finishing);
        }
    }

    @Nested
    @DisplayName("given components that reported reproducibility notes")
    class ReproducibilityNotes {
        @Test
        public void theNotesAreRecordedWhenTheExecutionBegins() {
            // given
            recorder.defineContributions();
            protocol.reportNativeLibraries("prediction-interval");

            // when
            recorder.beginExecution();

            // then
            final List<String> components = recorder.getExecution()
                                                    .getReproducibilityNotes()
                                                    .stream()
                                                    .map(ReproducibilityNote::getComponent)
                                                    .toList();
            final List<String> expected = List.of("prediction-interval");
            Assertions.assertEquals(expected, components);
        }

        @Test
        public void withoutNotesNothingIsRecorded() {
            // when
            recorder.defineContributions();
            recorder.beginExecution();

            // then
            final Execution execution = recorder.getExecution();
            final List<ReproducibilityNote> notes = execution.getReproducibilityNotes();
            final boolean noNotes = notes.isEmpty();
            Assertions.assertTrue(noNotes);
        }
    }

    @Nested
    @DisplayName("given a run in its execution phase")
    class ExecutionPhase {
        @Test
        public void anExecutionMetricCanStillBeRecorded() {
            // when
            recorder.recordExecutionMetric("limit", 5L);

            // then
            final Number limit = executionMetric("limit");
            Assertions.assertEquals(5L, limit);
        }

        @Test
        public void anExecutionMetricIsRejectedInAnIteration() {
            // given
            contributor.writtenMetric = "limit";
            final Iteration iteration = iteration();

            // when
            final Executable recording = () -> recorder.recordMetrics(iteration);

            // then
            Assertions.assertThrows(IllegalStateException.class, recording);
        }

        @Test
        public void anUndefinedMetricIsRejected() {
            // given
            contributor.writtenMetric = "unknown";
            final Iteration iteration = iteration();

            // when
            final Executable recording = () -> recorder.recordMetrics(iteration);

            // then
            Assertions.assertThrows(IllegalStateException.class, recording);
        }

        @BeforeEach
        public void beginExecution() {
            recorder.defineContributions();
            recorder.beginExecution();
        }

        @Test
        public void metricsCannotBeDefined() {
            // given
            final MetricDefinition definition = definition("late", MetricScope.ITERATION);

            // when
            final Executable defining = () -> recorder.define(definition);

            // then
            Assertions.assertThrows(IllegalStateException.class, defining);
        }

        @Test
        public void theContributorsWriteTheirValuesIntoTheIteration() {
            // given
            final Iteration iteration = iteration();

            // when
            recorder.recordMetrics(iteration);

            // then
            final Number counter = iteration.getMetrics()
                                            .get("counter");
            Assertions.assertEquals(7L, counter);
        }

        @Test
        public void theFitnessCannotBeDefined() {
            // given
            final FitnessLayout layout = layout();

            // when
            final Executable defining = () -> recorder.defineFitness(layout);

            // then
            Assertions.assertThrows(IllegalStateException.class, defining);
        }
    }

    @Nested
    @DisplayName("given a finished run")
    class FinishedRun {
        @Test
        public void executionMetricsCannotBeRecorded() {
            // when
            final Executable recording = () -> recorder.recordExecutionMetric("limit", 5L);

            // then
            Assertions.assertThrows(IllegalStateException.class, recording);
        }

        @BeforeEach
        public void finishRun() {
            recorder.defineContributions();
            recorder.beginExecution();
            recorder.finishRun();
        }

        @Test
        public void iterationsCannotBeRecorded() {
            // given
            final Iteration iteration = iteration();

            // when
            final Executable recording = () -> recorder.recordMetrics(iteration);

            // then
            Assertions.assertThrows(IllegalStateException.class, recording);
        }
    }

    @Nested
    @DisplayName("given properties of individuals and relationships")
    class Properties {
        @Test
        public void aNameCanBeDefinedOncePerScope() {
            // when
            recorder.defineProperty("reason", PropertyScope.INDIVIDUAL, PropertyValueType.TEXT, false, "Why.");

            // then
            final Executable again = () -> recorder.defineProperty("reason", PropertyScope.RELATIONSHIP,
                                                                   PropertyValueType.TEXT, false, "Again.");
            Assertions.assertThrows(IllegalArgumentException.class, again);
        }

        @BeforeEach
        public void defineProperties() {
            recorder.defineContributions();
            recorder.defineProperty("reason", PropertyScope.RELATIONSHIP, PropertyValueType.TEXT, false, "Why.");
            recorder.defineProperty("sizes", PropertyScope.INDIVIDUAL, PropertyValueType.INTEGER, true, "Sizes.");
        }

        @Test
        public void propertiesCannotBeDefinedDuringTheExecution() {
            // given
            recorder.beginExecution();

            // when
            final Executable defining = () -> recorder.defineProperty("age", PropertyScope.INDIVIDUAL,
                                                                      PropertyValueType.INTEGER, false, "Age.");

            // then
            Assertions.assertThrows(IllegalStateException.class, defining);
        }

        @Test
        public void theDefinitionsAreRecordedInOrder() {
            // when
            final List<String> names = recorder.getExecution()
                                               .getPropertyDefinitions()
                                               .stream()
                                               .map(PropertyDefinition::getName)
                                               .toList();

            // then
            final List<String> expected = List.of("reason", "sizes");
            Assertions.assertEquals(expected, names);
        }

        @Test
        public void undefinedPropertiesAreRejected() {
            // when
            final Executable otherScope = () -> recorder.requireProperty("reason", PropertyScope.INDIVIDUAL,
                                                                         "too old");
            final Executable otherName = () -> recorder.requireProperty("age", PropertyScope.INDIVIDUAL, 1L);

            // then
            Assertions.assertThrows(IllegalStateException.class, otherScope);
            Assertions.assertThrows(IllegalStateException.class, otherName);
        }

        @Test
        public void valuesOfAnotherTypeAreRejected() {
            // given
            final List<Integer> integers = List.of(1, 2);

            // when
            final Executable numberAsText = () -> recorder.requireProperty("reason", PropertyScope.RELATIONSHIP, 1L);
            final Executable singleNumber = () -> recorder.requireProperty("sizes", PropertyScope.INDIVIDUAL, 1L);
            final Executable integerList = () -> recorder.requireProperty("sizes", PropertyScope.INDIVIDUAL,
                                                                          integers);

            // then
            Assertions.assertThrows(IllegalStateException.class, numberAsText);
            Assertions.assertThrows(IllegalStateException.class, singleNumber);
            Assertions.assertThrows(IllegalStateException.class, integerList);
        }

        @Test
        public void valuesOfTheDefinedTypeAreAccepted() {
            // given
            final List<Long> sizes = List.of(1L, 2L);

            // when
            final Executable text = () -> recorder.requireProperty("reason", PropertyScope.RELATIONSHIP, "too old");
            final Executable longList = () -> recorder.requireProperty("sizes", PropertyScope.INDIVIDUAL, sizes);

            // then
            Assertions.assertDoesNotThrow(text);
            Assertions.assertDoesNotThrow(longList);
        }
    }
}
