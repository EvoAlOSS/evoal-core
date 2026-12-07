package de.evoal.optimisation.main.stopping;

import java.lang.reflect.Field;
import java.util.List;

import org.eclipse.emf.ecore.EObject;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import org.mockito.Mockito;

import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.models.v202704.optimisation.execution.TerminationCriterion;
import de.evoal.models.v202704.optimisation.execution.impl.TerminationCriterionImpl;
import de.evoal.models.v202704.optimisation.memory.Iteration;
import de.evoal.models.v202704.optimisation.memory.MemoryFactory;

import de.evoal.optimisation.api.evaluation.BudgetDeclaring;
import de.evoal.optimisation.api.evaluation.EvaluationCount;
import de.evoal.optimisation.api.evaluation.EvaluationService;
import de.evoal.optimisation.api.evaluation.ExhaustionPolicy;

/**
 * The combinations of stopping criteria {@link AnyOfCriterion} and {@link AllOfCriterion}.
 */
public class CriteriaCombinationTest {
    private final Iteration iteration = MemoryFactory.eINSTANCE.createIteration();

    /**
     * A criterion that declares a budget of the real evaluations.
     */
    private static final class Budget extends TerminationCriterionImpl implements BudgetDeclaring {
        private final long maximum;

        Budget(final long maximum) {
            this.maximum = maximum;
        }

        @Override
        public void declareBudget(final EvaluationService service) {
            service.limit(EvaluationCount.REAL, maximum, ExhaustionPolicy.CUT_OFF);
        }

        @Override
        public boolean shouldTerminate(final Iteration iteration) {
            return false;
        }
    }

    /**
     * A criterion with a fixed result that counts how often it was checked.
     */
    private static final class Fixed extends TerminationCriterionImpl {
        private int checks;

        private final boolean result;

        Fixed(final boolean result) {
            this.result = result;
        }

        @Override
        public boolean shouldTerminate(final Iteration iteration) {
            checks += 1;
            return result;
        }
    }

    @Nested
    @DisplayName("given criteria with fixed results")
    class FixedCriteria {
        @Test
        public void allOfNeedsAllCriteria() {
            // given
            final List<TerminationCriterion> allTrue = List.of(new Fixed(true), new Fixed(true));
            final List<TerminationCriterion> oneFalse = List.of(new Fixed(true), new Fixed(false));
            final AllOfCriterion satisfied = new AllOfCriterion(allTrue);
            final AllOfCriterion unsatisfied = new AllOfCriterion(oneFalse);

            // when
            final boolean satisfiedTerminates = satisfied.shouldTerminate(iteration);
            final boolean unsatisfiedTerminates = unsatisfied.shouldTerminate(iteration);

            // then
            Assertions.assertTrue(satisfiedTerminates);
            Assertions.assertFalse(unsatisfiedTerminates);
        }

        @Test
        public void anyOfIsSatisfiedByOneCriterion() {
            // given
            final List<TerminationCriterion> oneTrue = List.of(new Fixed(false), new Fixed(true));
            final List<TerminationCriterion> allFalse = List.of(new Fixed(false), new Fixed(false));
            final AnyOfCriterion satisfied = new AnyOfCriterion(oneTrue);
            final AnyOfCriterion unsatisfied = new AnyOfCriterion(allFalse);

            // when
            final boolean satisfiedTerminates = satisfied.shouldTerminate(iteration);
            final boolean unsatisfiedTerminates = unsatisfied.shouldTerminate(iteration);

            // then
            Assertions.assertTrue(satisfiedTerminates);
            Assertions.assertFalse(unsatisfiedTerminates);
        }

        @Test
        public void combinationsCanBeNested() {
            // given: any-of(all-of(true, false), all-of(true, true))
            final List<TerminationCriterion> trueAndFalse = List.of(new Fixed(true), new Fixed(false));
            final List<TerminationCriterion> trueAndTrue = List.of(new Fixed(true), new Fixed(true));
            final List<TerminationCriterion> combinations = List.of(new AllOfCriterion(trueAndFalse),
                                                                    new AllOfCriterion(trueAndTrue));
            final TerminationCriterion nested = new AnyOfCriterion(combinations);

            // when
            final boolean terminates = nested.shouldTerminate(iteration);

            // then
            Assertions.assertTrue(terminates);
        }

        @Test
        public void everyCriterionIsCheckedAlthoughTheResultIsDecided() {
            // given
            final Fixed afterTrue = new Fixed(false);
            final Fixed afterFalse = new Fixed(true);
            final List<TerminationCriterion> trueFirst = List.of(new Fixed(true), afterTrue);
            final List<TerminationCriterion> falseFirst = List.of(new Fixed(false), afterFalse);
            final AnyOfCriterion anyOf = new AnyOfCriterion(trueFirst);
            final AllOfCriterion allOf = new AllOfCriterion(falseFirst);

            // when
            anyOf.shouldTerminate(iteration);
            allOf.shouldTerminate(iteration);

            // then
            Assertions.assertEquals(1, afterTrue.checks);
            Assertions.assertEquals(1, afterFalse.checks);
        }
    }

    @Nested
    @DisplayName("given a combination without criteria")
    class WithoutCriteria {
        @Test
        public void aCombinationWithoutCriteriaIsRejected() throws ReflectiveOperationException {
            // given
            final EObject configuration = Mockito.mock(EObject.class, Mockito.RETURNS_DEEP_STUBS);
            Mockito.when(configuration.eClass().getName()).thenReturn("all-of");
            final AttributeHelper helper = Mockito.mock(AttributeHelper.class);
            final List<Object> noCriteria = List.of();
            Mockito.when(helper.lookup(configuration, "criteria")).thenReturn(noCriteria);

            final AllOfCriterion criterion = new AllOfCriterion();
            final Field field = CriteriaCombination.class.getDeclaredField("helper");
            field.setAccessible(true);
            field.set(criterion, helper);
            final List<TerminationCriterion> none = List.of();

            // when
            final Executable initialisation = () -> criterion.init(configuration);
            final Executable creation = () -> new AnyOfCriterion(none);

            // then
            Assertions.assertThrows(InitializationException.class, initialisation);
            Assertions.assertThrows(IllegalArgumentException.class, creation);
        }
    }

    @Nested
    @DisplayName("given an evaluation budget inside a combination")
    class BudgetInsideCombination {
        private final EvaluationService service = Mockito.mock(EvaluationService.class);

        @Test
        public void aNestedAllOfDeclaresTheBudget() {
            // given
            final List<TerminationCriterion> inner = List.of(new Fixed(true), new Budget(5));
            final AllOfCriterion allOf = new AllOfCriterion(inner);
            final List<TerminationCriterion> outer = List.of(new Fixed(false), allOf);
            final AnyOfCriterion anyOf = new AnyOfCriterion(outer);

            // when
            anyOf.declareBudget(service);

            // then
            Mockito.verify(service).limit(EvaluationCount.REAL, 5, ExhaustionPolicy.CUT_OFF);
        }

        @Test
        public void anyOfDeclaresTheBudget() {
            // given
            final List<TerminationCriterion> criteria = List.of(new Fixed(false), new Budget(5));
            final AnyOfCriterion anyOf = new AnyOfCriterion(criteria);

            // when
            anyOf.declareBudget(service);

            // then
            Mockito.verify(service).limit(EvaluationCount.REAL, 5, ExhaustionPolicy.CUT_OFF);
        }

        @Test
        public void creatingTheCombinationDeclaresNoBudget() {
            // given
            final List<TerminationCriterion> criteria = List.of(new Budget(5));

            // when
            new AnyOfCriterion(criteria);

            // then
            Mockito.verifyNoInteractions(service);
        }
    }
}
