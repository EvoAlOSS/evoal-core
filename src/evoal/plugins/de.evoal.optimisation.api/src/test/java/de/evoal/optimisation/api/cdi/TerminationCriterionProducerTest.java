package de.evoal.optimisation.api.cdi;

import java.lang.reflect.Field;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.v202704.core.Configuration;
import de.evoal.models.v202704.optimisation.execution.TerminationCriterion;
import de.evoal.models.v202704.optimisation.execution.impl.TerminationCriterionImpl;
import de.evoal.models.v202704.optimisation.memory.Iteration;

import de.evoal.optimisation.api.evaluation.BudgetDeclaring;
import de.evoal.optimisation.api.evaluation.EvaluationCount;
import de.evoal.optimisation.api.evaluation.EvaluationService;
import de.evoal.optimisation.api.evaluation.ExhaustionPolicy;

/**
 * The {@link TerminationCriterionProducer}: the criteria of an algorithm declare their evaluation budgets.
 */
public class TerminationCriterionProducerTest {
    private final EObject algorithm = Mockito.mock(EObject.class);

    private final Configuration budgetConfiguration = Mockito.mock(Configuration.class);

    private final EvaluationService evaluationService = Mockito.mock(EvaluationService.class);

    private final AttributeHelper helper = Mockito.mock(AttributeHelper.class);

    private final TerminationCriterionProducer producer = new TerminationCriterionProducer();

    private void inject(final String name, final Object value) throws Exception {
        final Field field = TerminationCriterionProducer.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(producer, value);
    }

    @BeforeEach
    public void injectDependencies() throws Exception {
        inject("evaluationService", evaluationService);
        inject("helper", helper);
    }

    /**
     * A criterion that declares a budget of 300 real evaluations.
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

    @Nested
    @DisplayName("given an algorithm with an evaluation budget")
    class AlgorithmWithBudget {
        @BeforeEach
        public void configureTheBudget() {
            final List<Configuration> configurations = List.of(budgetConfiguration);

            Mockito.when(helper.lookup(algorithm, "stopping-criteria"))
                   .thenReturn(configurations);
        }

        @Test
        public void theTerminationCriterionDeclaresTheBudget() {
            // given
            final Budget budget = new Budget();

            try(final MockedStatic<BeanFactory> factory = Mockito.mockStatic(BeanFactory.class)) {
                factory.when(() -> BeanFactory.createComponent(TerminationCriterion.class, budgetConfiguration))
                       .thenReturn(budget);

                // when
                producer.create(algorithm);
            }

            // then
            Mockito.verify(evaluationService).limit(EvaluationCount.REAL, 300, ExhaustionPolicy.CUT_OFF);
        }
    }
}
