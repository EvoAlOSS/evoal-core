package de.evoal.optimisation.main.stopping;

import java.lang.reflect.Field;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import org.mockito.Mockito;

import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EcoreFactory;

import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.v202704.optimisation.memory.Iteration;
import de.evoal.models.v202704.optimisation.memory.MemoryFactory;

import de.evoal.optimisation.api.evaluation.EvaluationCount;
import de.evoal.optimisation.api.evaluation.EvaluationService;
import de.evoal.optimisation.api.evaluation.ExhaustionPolicy;

/**
 * The stopping criterion {@link EvaluationBudgetCriterion}, which stops the run at a budget of evaluations.
 */
public class EvaluationBudgetCriterionTest {
    private final EObject configuration = Mockito.mock(EObject.class);

    private final EvaluationBudgetCriterion criterion = new EvaluationBudgetCriterion();

    private final EvaluationService evaluationService = Mockito.mock(EvaluationService.class);

    private final AttributeEvaluator evaluator = Mockito.mock(AttributeEvaluator.class);

    private final AttributeHelper helper = Mockito.mock(AttributeHelper.class);

    /**
     * Configures the criterion with the given maximum and exhaustion literal, counting the real
     *   evaluations (the default of the DL).
     */
    private void configure(final int maximumEvaluations, final String exhaustion) {
        configure(maximumEvaluations, exhaustion, "real");
    }

    /**
     * Configures the criterion with the given maximum, exhaustion literal and counted evaluations.
     */
    private void configure(final int maximumEvaluations, final String exhaustion, final String counted) {
        final EEnumLiteral exhaustionLiteral = literal(exhaustion);
        final EEnumLiteral countedLiteral = literal(counted);
        Mockito.when(evaluator.attributeToInteger(configuration, "maximum-evaluations"))
               .thenReturn(maximumEvaluations);
        Mockito.when(helper.<EEnumLiteral>lookup(configuration, "exhaustion"))
               .thenReturn(exhaustionLiteral);
        Mockito.when(helper.<EEnumLiteral>lookup(configuration, "counted-evaluations"))
               .thenReturn(countedLiteral);
    }

    private void inject(final String fieldName, final Object value) throws ReflectiveOperationException {
        final Field field = EvaluationBudgetCriterion.class.getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(criterion, value);
    }

    private static Iteration iteration(final long numberOfRealEvaluations) {
        return iteration(numberOfRealEvaluations, 0);
    }

    private static Iteration iteration(final long numberOfRealEvaluations, final long numberOfSurrogateEvaluations) {
        final Iteration iteration = MemoryFactory.eINSTANCE.createIteration();
        iteration.getMetrics().put("evaluations.real", numberOfRealEvaluations);
        iteration.getMetrics().put("evaluations.surrogate", numberOfSurrogateEvaluations);

        return iteration;
    }

    private static EEnumLiteral literal(final String name) {
        final EEnumLiteral literal = EcoreFactory.eINSTANCE.createEEnumLiteral();
        literal.setName(name);

        return literal;
    }

    @BeforeEach
    public void setUp() throws ReflectiveOperationException {
        inject("evaluator", evaluator);
        inject("helper", helper);
    }

    @Nested
    @DisplayName("given a budget of 5 evaluations that finishes the iteration")
    class FinishIteration {
        @Test
        public void anIterationWithoutEvaluationCountIsRejected() {
            // given
            final Iteration iteration = MemoryFactory.eINSTANCE.createIteration();

            // when
            final Executable check = () -> criterion.shouldTerminate(iteration);

            // then
            Assertions.assertThrows(IllegalStateException.class, check);
        }

        @Test
        public void declaringTheBudgetLimitsTheRealEvaluations() {
            // when
            criterion.declareBudget(evaluationService);

            // then
            Mockito.verify(evaluationService).limit(EvaluationCount.REAL, 5, ExhaustionPolicy.FINISH_ITERATION);
        }

        @Test
        public void readingTheConfigurationDeclaresNoBudget() {
            // when: the set-up read the configuration

            // then
            Mockito.verifyNoInteractions(evaluationService);
        }

        @BeforeEach
        public void setUp() {
            configure(5, "finish-iteration");
            criterion.init(configuration);
        }

        @Test
        public void surrogateEvaluationsDoNotCount() {
            // given
            final Iteration iteration = iteration(4, 100);

            // when
            final boolean terminates = criterion.shouldTerminate(iteration);

            // then
            Assertions.assertFalse(terminates);
        }

        @Test
        public void theRunContinuesBelowTheBudget() {
            // given
            final Iteration iteration = iteration(4);

            // when
            final boolean terminates = criterion.shouldTerminate(iteration);

            // then
            Assertions.assertFalse(terminates);
        }

        @Test
        public void theRunTerminatesAboveTheBudget() {
            // given
            final Iteration iteration = iteration(7);

            // when
            final boolean terminates = criterion.shouldTerminate(iteration);

            // then
            Assertions.assertTrue(terminates);
        }

        @Test
        public void theRunTerminatesAtTheBudget() {
            // given
            final Iteration iteration = iteration(5);

            // when
            final boolean terminates = criterion.shouldTerminate(iteration);

            // then
            Assertions.assertTrue(terminates);
        }
    }

    @Nested
    @DisplayName("given a budget that cuts off")
    class CutOff {
        @Test
        public void declaresACutOffBudget() {
            // given
            configure(3, "cut-off");

            criterion.init(configuration);

            // when
            criterion.declareBudget(evaluationService);

            // then
            Mockito.verify(evaluationService).limit(EvaluationCount.REAL, 3, ExhaustionPolicy.CUT_OFF);
        }
    }

    @Nested
    @DisplayName("given a budget of 5 surrogate evaluations")
    class SurrogateBudget {
        @Test
        public void declaringTheBudgetLimitsTheSurrogateEvaluations() {
            // when
            criterion.declareBudget(evaluationService);

            // then
            Mockito.verify(evaluationService).limit(EvaluationCount.SURROGATE, 5, ExhaustionPolicy.FINISH_ITERATION);
        }

        @Test
        public void realEvaluationsDoNotCount() {
            // given
            final Iteration iteration = iteration(100, 4);

            // when
            final boolean terminates = criterion.shouldTerminate(iteration);

            // then
            Assertions.assertFalse(terminates);
        }

        @BeforeEach
        public void setUp() {
            configure(5, "finish-iteration", "surrogate");
            criterion.init(configuration);
        }

        @Test
        public void theRunTerminatesAtTheBudget() {
            // given
            final Iteration iteration = iteration(0, 5);

            // when
            final boolean terminates = criterion.shouldTerminate(iteration);

            // then
            Assertions.assertTrue(terminates);
        }
    }

    @Nested
    @DisplayName("given a budget of 5 evaluations of all sources")
    class AllBudget {
        @Test
        public void anIterationWithoutSurrogateCountIsRejected() {
            // given
            final Iteration iteration = MemoryFactory.eINSTANCE.createIteration();
            iteration.getMetrics().put("evaluations.real", 2L);

            // when
            final Executable check = () -> criterion.shouldTerminate(iteration);

            // then
            Assertions.assertThrows(IllegalStateException.class, check);
        }

        @Test
        public void declaringTheBudgetLimitsAllEvaluations() {
            // when
            criterion.declareBudget(evaluationService);

            // then
            Mockito.verify(evaluationService).limit(EvaluationCount.ALL, 5, ExhaustionPolicy.CUT_OFF);
        }

        @BeforeEach
        public void setUp() {
            configure(5, "cut-off", "all");
            criterion.init(configuration);
        }

        @Test
        public void theRunContinuesBelowTheBudget() {
            // given
            final Iteration iteration = iteration(2, 2);

            // when
            final boolean terminates = criterion.shouldTerminate(iteration);

            // then
            Assertions.assertFalse(terminates);
        }

        @Test
        public void theSumOfBothSourcesReachesTheBudget() {
            // given
            final Iteration iteration = iteration(2, 3);

            // when
            final boolean terminates = criterion.shouldTerminate(iteration);

            // then
            Assertions.assertTrue(terminates);
        }
    }

    @Nested
    @DisplayName("given unknown counted evaluations")
    class UnknownCount {
        @Test
        public void theConfigurationIsRejected() {
            // given
            configure(3, "cut-off", "some");

            // when
            final Executable initialisation = () -> criterion.init(configuration);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, initialisation);
        }
    }

    @Nested
    @DisplayName("given an unknown exhaustion")
    class UnknownExhaustion {
        @Test
        public void theConfigurationIsRejected() {
            // given
            configure(3, "stop-somehow");

            // when
            final Executable initialisation = () -> criterion.init(configuration);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, initialisation);
        }
    }
}
