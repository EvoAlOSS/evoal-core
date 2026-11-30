package de.evoal.optimisation.main.fitness;

import java.lang.reflect.Field;
import java.util.Set;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import de.evoal.models.v202704.optimisation.execution.OptimisationFunction;
import de.evoal.optimisation.api.evaluation.EvaluationSource;
import de.evoal.optimisation.api.evaluation.EvaluationSourceProvider;

public class ProblemOptimisationFunctionTest {
    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    public void forwardsTheThreadSafetyOfItsDelegate(final boolean threadSafe) throws Exception {
        // given
        final OptimisationFunction delegate = Mockito.mock(OptimisationFunction.class);
        Mockito.when(delegate.isThreadSafe()).thenReturn(threadSafe);

        final ProblemOptimisationFunction function = new ProblemOptimisationFunction();
        final Field delegateField = ProblemOptimisationFunction.class.getDeclaredField("delegate");
        delegateField.setAccessible(true);
        delegateField.set(function, delegate);

        // when, then
        Assertions.assertEquals(threadSafe, function.isThreadSafe());
    }

    @Test
    public void forwardsTheSourcesOfItsDelegate() throws Exception {
        // given: a problem that maps with a surrogate
        final OptimisationFunction delegate = Mockito.mock(OptimisationFunction.class,
                Mockito.withSettings().extraInterfaces(EvaluationSourceProvider.class));
        Mockito.when(((EvaluationSourceProvider) delegate).getEvaluationSources()).thenReturn(Set.of(EvaluationSource.SURROGATE));

        final ProblemOptimisationFunction function = new ProblemOptimisationFunction();
        final Field delegateField = ProblemOptimisationFunction.class.getDeclaredField("delegate");
        delegateField.setAccessible(true);
        delegateField.set(function, delegate);

        // when, then: the evaluations count as surrogate predictions, not as real evaluations
        Assertions.assertEquals(Set.of(EvaluationSource.SURROGATE), EvaluationSource.of(function));
    }
}
