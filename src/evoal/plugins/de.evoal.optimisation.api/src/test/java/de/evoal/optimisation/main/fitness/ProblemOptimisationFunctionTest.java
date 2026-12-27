package de.evoal.optimisation.main.fitness;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.mockito.MockSettings;
import org.mockito.Mockito;

import de.evoal.models.v202704.optimisation.execution.OptimisationFunction;

import de.evoal.optimisation.api.evaluation.EvaluationSource;
import de.evoal.optimisation.api.evaluation.EvaluationSourceProvider;

/**
 * The optimisation function of the problem ({@link ProblemOptimisationFunction}) forwards the properties of the
 *   function it delegates to.
 */
public class ProblemOptimisationFunctionTest {
    /**
     * Creates the problem function with the given delegate.
     */
    private static ProblemOptimisationFunction delegatingTo(final OptimisationFunction delegate)
            throws ReflectiveOperationException {
        final ProblemOptimisationFunction function = new ProblemOptimisationFunction();
        final Field delegateField = ProblemOptimisationFunction.class.getDeclaredField("delegate");
        delegateField.setAccessible(true);
        delegateField.set(function, delegate);

        return function;
    }

    @Nested
    @DisplayName("given a delegate that is or is not thread-safe")
    class ThreadSafety {
        @ParameterizedTest
        @ValueSource(booleans = { true, false })
        public void forwardsTheThreadSafetyOfItsDelegate(final boolean threadSafe)
                throws ReflectiveOperationException {
            // given
            final OptimisationFunction delegate = Mockito.mock(OptimisationFunction.class);
            Mockito.when(delegate.isThreadSafe()).thenReturn(threadSafe);

            final ProblemOptimisationFunction function = delegatingTo(delegate);

            // when
            final boolean forwarded = function.isThreadSafe();

            // then
            Assertions.assertEquals(threadSafe, forwarded);
        }
    }

    @Nested
    @DisplayName("given a problem that maps with a surrogate")
    class SurrogateProblem {
        @Test
        public void forwardsTheSourcesOfItsDelegate() throws ReflectiveOperationException {
            // given
            final MockSettings settings = Mockito.withSettings()
                                                 .extraInterfaces(EvaluationSourceProvider.class);
            final OptimisationFunction delegate = Mockito.mock(OptimisationFunction.class, settings);
            final Set<EvaluationSource> surrogate = Set.of(EvaluationSource.SURROGATE);
            Mockito.when(((EvaluationSourceProvider) delegate).getEvaluationSources()).thenReturn(surrogate);

            final ProblemOptimisationFunction function = delegatingTo(delegate);

            // when
            final Set<EvaluationSource> sources = EvaluationSource.of(function);

            // then: the evaluations count as surrogate predictions, not as real evaluations
            Assertions.assertEquals(surrogate, sources);
        }

        @Test
        public void itsOnlyDelegateIsTheFunctionOfTheProblem() throws ReflectiveOperationException {
            // given
            final OptimisationFunction delegate = Mockito.mock(OptimisationFunction.class);
            final ProblemOptimisationFunction function = delegatingTo(delegate);

            // when
            final List<OptimisationFunction> delegates = function.delegates();

            // then
            Assertions.assertEquals(List.of(delegate), delegates);
        }
    }
}
