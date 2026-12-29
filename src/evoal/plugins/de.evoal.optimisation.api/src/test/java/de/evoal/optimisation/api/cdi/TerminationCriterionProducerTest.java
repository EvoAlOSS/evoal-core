package de.evoal.optimisation.api.cdi;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

import org.eclipse.emf.common.util.EMap;
import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.v202704.core.Configuration;
import de.evoal.models.v202704.optimisation.execution.TerminationCriterion;
import de.evoal.models.v202704.optimisation.execution.impl.TerminationCriterionImpl;
import de.evoal.models.v202704.optimisation.memory.Iteration;
import de.evoal.models.v202704.optimisation.memory.MetricDefinition;
import de.evoal.models.v202704.optimisation.memory.MetricKind;
import de.evoal.models.v202704.optimisation.memory.MetricScope;
import de.evoal.models.v202704.optimisation.memory.MetricValueType;

import de.evoal.optimisation.api.evaluation.BudgetDeclaring;
import de.evoal.optimisation.api.evaluation.EvaluationCount;
import de.evoal.optimisation.api.evaluation.EvaluationService;
import de.evoal.optimisation.api.evaluation.ExhaustionPolicy;
import de.evoal.optimisation.api.execution.ExecutionRecorder;
import de.evoal.optimisation.api.run.IterationBudgetReporting;

/**
 * The {@link TerminationCriterionProducer}: it defines the plan metrics of the run, lets the criteria of
 *   an algorithm declare their evaluation budgets and records the iteration maximum.
 */
public class TerminationCriterionProducerTest {
    /**
     * The plan metrics in the order of their definition.
     */
    private static final List<String> PLAN_METRICS = List.of("iterations.budget",
                                                             "evaluations.real.budget",
                                                             "evaluations.surrogate.budget",
                                                             "evaluations.all.budget");

    private final EObject algorithm = Mockito.mock(EObject.class);

    private final EvaluationService evaluationService = new EvaluationService();

    private final AttributeHelper helper = Mockito.mock(AttributeHelper.class);

    private final TerminationCriterionProducer producer = new TerminationCriterionProducer();

    private final ExecutionRecorder recorder = new ExecutionRecorder();

    /**
     * Configures the stopping criteria of the algorithm and creates the termination criterion, with
     *   {@link BeanFactory} giving the criterion of each configuration.
     *
     * @param numberOfCalls How often the producer creates the termination criterion in the run.
     */
    private void create(final Map<Configuration, TerminationCriterion> criteria, final int numberOfCalls) {
        final List<Configuration> configurations = List.copyOf(criteria.keySet());
        Mockito.when(helper.lookup(algorithm, "stopping-criteria"))
               .thenReturn(configurations);

        try(final MockedStatic<BeanFactory> factory = Mockito.mockStatic(BeanFactory.class)) {
            criteria.forEach((configuration, criterion) ->
                    factory.when(() -> BeanFactory.createComponent(TerminationCriterion.class, configuration))
                           .thenReturn(criterion));

            for(int call = 0; call < numberOfCalls; ++call) {
                producer.create(algorithm);
            }
        }
    }

    /**
     * @return The names of the execution metrics of the run, in the order of their definition.
     */
    private List<String> executionMetricNames() {
        return recorder.getExecution()
                       .getMetricDefinitions()
                       .stream()
                       .filter(definition -> definition.getScope() == MetricScope.EXECUTION)
                       .map(MetricDefinition::getName)
                       .toList();
    }

    private static void inject(final Class<?> type, final Object target, final String name, final Object value)
            throws ReflectiveOperationException {
        final Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    @BeforeEach
    public void injectDependencies() throws ReflectiveOperationException {
        inject(TerminationCriterionProducer.class, producer, "evaluationService", evaluationService);
        inject(TerminationCriterionProducer.class, producer, "helper", helper);
        inject(TerminationCriterionProducer.class, producer, "recorder", recorder);
        inject(EvaluationService.class, evaluationService, "recorder", recorder);
    }

    /**
     * A criterion that declares a budget of 300 real evaluations, e.g. {@code 'evaluation-budget'}.
     */
    private static final class Budget extends TerminationCriterionImpl implements BudgetDeclaring {
        @Override
        public void declareBudget(final EvaluationService service) {
            service.limit(EvaluationCount.REAL, 300, ExhaustionPolicy.CUT_OFF);
        }

        @Override
        public boolean shouldTerminate(final Iteration iteration) {
            return false;
        }
    }

    /**
     * A criterion with the iteration maximum 20, e.g. {@code 'iteration-count'}.
     */
    private static final class IterationMaximum extends TerminationCriterionImpl
                                                implements IterationBudgetReporting {
        @Override
        public OptionalLong maximumIteration() {
            return OptionalLong.of(20);
        }

        @Override
        public boolean shouldTerminate(final Iteration iteration) {
            return false;
        }
    }

    /**
     * A criterion without a maximum, e.g. {@code 'stagnation'}.
     */
    private static final class WithoutMaximum extends TerminationCriterionImpl {
        @Override
        public boolean shouldTerminate(final Iteration iteration) {
            return false;
        }
    }

    @Nested
    @DisplayName("given an algorithm with 'iteration-count' 20 and 'evaluation-budget' 300 on real")
    class AlgorithmWithMaxima {
        private final Map<Configuration, TerminationCriterion> criteria =
                Map.of(Mockito.mock(Configuration.class), new IterationMaximum(),
                       Mockito.mock(Configuration.class), new Budget());

        @Test
        public void aSecondCallInTheSameRunFails() {
            // when
            final Executable creatingTwice = () -> create(criteria, 2);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, creatingTwice);
        }

        @Test
        public void theMaximaAreRecordedAndTheOtherBudgetsHaveNoValue() {
            // when
            create(criteria, 1);

            // then
            final EMap<String, Number> metrics = recorder.getExecution()
                                                         .getMetrics();
            final boolean hasSurrogateBudget = metrics.containsKey("evaluations.surrogate.budget");
            final boolean hasBudgetOfAll = metrics.containsKey("evaluations.all.budget");
            Assertions.assertEquals(20L, metrics.get("iterations.budget"));
            Assertions.assertEquals(300L, metrics.get("evaluations.real.budget"));
            Assertions.assertFalse(hasSurrogateBudget);
            Assertions.assertFalse(hasBudgetOfAll);
        }

        @Test
        public void thePlanMetricsAreDefinedInTheirOrder() {
            // when
            create(criteria, 1);

            // then
            final List<String> names = executionMetricNames();
            Assertions.assertEquals(PLAN_METRICS, names);
        }

        @Test
        public void thePlanMetricsAreIntegerMeasuresWithADescription() {
            // when
            create(criteria, 1);

            // then
            for(final String name : PLAN_METRICS) {
                final MetricDefinition definition = recorder.findDefinition(name)
                                                            .orElseThrow();
                final MetricKind kind = definition.getKind();
                final MetricValueType valueType = definition.getValueType();
                final boolean hasDescription = !definition.getDescription().isBlank();
                Assertions.assertEquals(MetricKind.MEASURE, kind);
                Assertions.assertEquals(MetricValueType.INTEGER, valueType);
                Assertions.assertTrue(hasDescription, name);
            }
        }
    }

    @Nested
    @DisplayName("given an algorithm that only stops by a criterion without a maximum, e.g. 'stagnation'")
    class AlgorithmWithoutMaxima {
        private final Map<Configuration, TerminationCriterion> criteria =
                Map.of(Mockito.mock(Configuration.class), new WithoutMaximum());

        @Test
        public void thePlanMetricsAreDefinedWithoutValues() {
            // when
            create(criteria, 1);

            // then
            final List<String> names = executionMetricNames();
            final boolean noValues = recorder.getExecution()
                                             .getMetrics()
                                             .isEmpty();
            Assertions.assertEquals(PLAN_METRICS, names);
            Assertions.assertTrue(noValues);
        }
    }
}
