package de.evoal.surrogate.adaption.api;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import jakarta.inject.Named;

import lombok.NonNull;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.optimisation.execution.OptimisationFunction;
import de.evoal.models.v202704.optimisation.execution.impl.OptimisationFunctionImpl;
import de.evoal.optimisation.api.fitness.Fitness;
import de.evoal.optimisation.api.fitness.FitnessComponent;
import de.evoal.optimisation.api.fitness.FitnessContext;
import de.evoal.optimisation.api.fitness.FitnessLayout;
import de.evoal.optimisation.api.fitness.Goal;
import de.evoal.optimisation.api.fitness.TargetDistance;
import de.evoal.optimisation.main.fitness.MixedFunction;
import de.evoal.optimisation.main.fitness.NoisyFunction;
import de.evoal.optimisation.main.fitness.ProblemOptimisationFunction;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.api.function.ModelFunctionData;
import de.evoal.surrogate.api.function.SurrogateModelProvider;

/**
 * The conversion of the goals by the base class of the adaptions, the goals it prepares the step with and the lookup
 *   of the surrogate.
 */
public class AdaptionStepTest {
    /**
     * The test adaption does not look at the candidate.
     */
    private static final FitnessContext CONTEXT = new FitnessContext(null, null, null);

    private static final EStructuralFeature Y = feature("y");

    private static final EStructuralFeature Z = feature("z");

    private static double adaptedFitnessOf(final Goal goal, final double canonical) {
        final FitnessLayout layout = new FitnessLayout(List.of(FitnessComponent.of(goal)));
        final Fitness fitness = new Fitness(layout, new double[] {canonical});

        final Fitness adapted = new AddingOne().apply(CONTEXT, fitness);

        return adapted.value(0);
    }

    /**
     * @return A feature of the name, without a type.
     */
    private static EStructuralFeature feature(final String name) {
        final EAttribute feature = EcoreFactory.eINSTANCE.createEAttribute();
        feature.setName(name);

        return feature;
    }

    /**
     * @return A problem function whose function of the problem is the given one.
     */
    private static ProblemOptimisationFunction problemFunctionOf(final OptimisationFunction function) {
        return new ProblemOptimisationFunction() {
            @Override
            public List<OptimisationFunction> delegates() {
                return List.of(function);
            }
        };
    }

    /**
     * @return A space with one real feature of the name.
     */
    private static Space space(final String name) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(EcorePackage.Literals.EDOUBLE);

        final EClass type = EcoreFactory.eINSTANCE.createEClass();
        type.setName("data");
        type.getEStructuralFeatures().add(attribute);

        final EPackage pkg = EcoreFactory.eINSTANCE.createEPackage();
        pkg.setName("test");
        pkg.setNsURI("http://www.evoal.de/test/adaption-step");
        pkg.getEClassifiers().add(type);

        return new Space(type);
    }

    /**
     * An adaption of the objective {@code y} that adds 1 to its value.
     */
    private static final class AddingOne extends AdaptionStep {
        @Override
        protected double adapt(final FitnessContext context, final Goal goal, final double value) {
            return value + 1.0;
        }

        @Override
        public AddingOne init(final EObject configuration) {
            return this;
        }

        @Override
        protected Set<String> prepare(final List<Goal> goals) {
            return Set.of("y");
        }
    }

    /**
     * An optimisation function that is no surrogate and wraps no other function.
     */
    private static final class Benchmark extends OptimisationFunctionImpl {
    }

    /**
     * An optimisation function backed by a surrogate model that predicts nothing.
     */
    private static final class Surrogate extends OptimisationFunctionImpl implements SurrogateModelProvider {
        private final ModelFunctionData data;

        private Surrogate() {
            final Space space = space("y");
            final ModelFunction model = new ModelFunction("silent", space, space) {
                @Override
                public void apply(final @NonNull TypedEObject input, final @NonNull TypedEObject output) {
                }
            };
            data = new ModelFunctionData(model, Optional.empty(), Optional.empty());
        }

        @Override
        public ModelFunctionData getModelFunctionData() {
            return data;
        }
    }

    /**
     * A subclass of the problem function with a bean name of its own, as a plugin would declare
     *   it for a DL subtype of {@code 'problem-function'}.
     */
    @Named("de.evoal.test.special-problem-function")
    private static final class SpecialProblemFunction extends ProblemOptimisationFunction {
        private final OptimisationFunction function;

        private SpecialProblemFunction(final OptimisationFunction function) {
            this.function = function;
        }

        @Override
        public List<OptimisationFunction> delegates() {
            return List.of(function);
        }
    }

    @Nested
    @DisplayName("given a minimise goal of an adapted objective")
    class MinimiseGoal {
        @Test
        public void theObjectiveValueIsAdapted() {
            // when: the fitness 2 is the objective value 2, which becomes 3
            final double adapted = adaptedFitnessOf(new Goal.Minimise(Y), 2.0);

            // then: the fitness 3
            Assertions.assertEquals(3.0, adapted);
        }
    }

    @Nested
    @DisplayName("given a maximise goal of an adapted objective")
    class MaximiseGoal {
        @Test
        public void theObjectiveValueIsAdaptedAndTurnedBackIntoTheFitness() {
            // when: the fitness -2 is the objective value 2, which becomes 3
            final double adapted = adaptedFitnessOf(new Goal.Maximise(Y), -2.0);

            // then: the fitness -3
            Assertions.assertEquals(-3.0, adapted);
        }
    }

    @Nested
    @DisplayName("given a layout with an adapted objective, another objective and a component without a goal")
    class OtherComponents {
        @Test
        public void theComponentsOfTheOtherObjectivesStayUnchanged() {
            // given
            final FitnessLayout layout = new FitnessLayout(List.of(FitnessComponent.of(new Goal.Minimise(Y)),
                                                                   FitnessComponent.of(new Goal.Minimise(Z)),
                                                                   FitnessComponent.named("helper")));
            final Fitness fitness = new Fitness(layout, new double[] {1.0, 1.0, 1.0});

            // when
            final Fitness adapted = new AddingOne().apply(CONTEXT, fitness);

            // then
            Assertions.assertArrayEquals(new double[] {2.0, 1.0, 1.0}, adapted.values());
            Assertions.assertSame(layout, adapted.layout());
        }
    }

    @Nested
    @DisplayName("given a target goal of an objective that the step does not adapt")
    class TargetGoalOfAnotherObjective {
        @Test
        public void theLayoutIsAccepted() {
            // given
            final TargetDistance absolute = (value, target) -> Math.abs(value - target);
            final Goal target = new Goal.Target(Z, 1.0, absolute);
            final FitnessLayout layout = new FitnessLayout(List.of(FitnessComponent.of(target)));
            final AddingOne step = new AddingOne();

            // when
            final FitnessLayout resolved = step.layout(layout);

            // then
            Assertions.assertSame(layout, resolved);
        }
    }

    @Nested
    @DisplayName("given a target goal of an adapted objective")
    class TargetGoal {
        @Test
        public void theCanonicalTargetDistanceIsAdapted() {
            // given
            final TargetDistance absolute = (value, target) -> Math.abs(value - target);
            final Goal target = new Goal.Target(Y, 1.0, absolute);

            // when: the distance 2 is adapted as it is, without a conversion into the value of the objective
            final double adapted = adaptedFitnessOf(target, 2.0);

            // then
            Assertions.assertEquals(3.0, adapted);
        }
    }

    @Nested
    @DisplayName("given goals of which one is an output of the surrogate")
    class GoalsAndOutputs {
        @Test
        public void onlyTheGoalsAmongTheOutputsAreAdapted() {
            // given
            final Space outputs = space("y");
            final EStructuralFeature y = outputs.find("y").orElseThrow();
            final List<Goal> goals = List.of(new Goal.Minimise(y), new Goal.Minimise(Z));

            // when
            final Set<String> adapted = AdaptionStep.goalsAmongOutputs(goals, outputs);

            // then
            Assertions.assertEquals(Set.of("y"), adapted);
        }
    }

    @Nested
    @DisplayName("given a layout with two goals and a component without a goal")
    class TwoGoals {
        /**
         * An adaption that records the goals it is prepared with and adapts none.
         */
        private static final class Recording extends AdaptionStep {
            private List<Goal> preparedGoals;

            @Override
            protected double adapt(final FitnessContext context, final Goal goal, final double value) {
                return value;
            }

            @Override
            public Recording init(final EObject configuration) {
                return this;
            }

            @Override
            protected Set<String> prepare(final List<Goal> goals) {
                preparedGoals = goals;

                return Set.of();
            }
        }

        @Test
        public void theStepIsPreparedWithTheGoalsInTheOrderOfTheLayout() {
            // given
            final Goal minimiseZ = new Goal.Minimise(Z);
            final Goal maximiseY = new Goal.Maximise(Y);
            final FitnessLayout layout = new FitnessLayout(List.of(FitnessComponent.of(minimiseZ),
                                                                   FitnessComponent.named("helper"),
                                                                   FitnessComponent.of(maximiseY)));
            final Recording step = new Recording();

            // when
            step.layout(layout);

            // then
            final List<Goal> expected = List.of(minimiseZ, maximiseY);

            Assertions.assertEquals(expected, step.preparedGoals);
        }
    }

    @Nested
    @DisplayName("given a surrogate as optimisation function")
    class DirectSurrogate {
        @Test
        public void theSurrogateIsTheOptimisationFunction() {
            // given
            final Surrogate surrogate = new Surrogate();

            // when
            final ModelFunctionData found = AdaptionStep.surrogateOf(surrogate);

            // then
            Assertions.assertSame(surrogate.getModelFunctionData(), found);
        }
    }

    @Nested
    @DisplayName("given a problem function that maps with a surrogate")
    class ProblemFunctionAroundSurrogate {
        @Test
        public void theSurrogateIsFoundThroughTheProblemFunction() {
            // given
            final Surrogate surrogate = new Surrogate();
            final ProblemOptimisationFunction problemFunction = problemFunctionOf(surrogate);

            // when
            final ModelFunctionData found = AdaptionStep.surrogateOf(problemFunction);

            // then
            Assertions.assertSame(surrogate.getModelFunctionData(), found);
        }
    }

    @Nested
    @DisplayName("given a subclass of the problem function with a bean name of its own that maps with a surrogate")
    class ProblemFunctionSubclassAroundSurrogate {
        @Test
        public void theSurrogateIsFoundThroughTheSubclass() {
            // given
            final Surrogate surrogate = new Surrogate();
            final SpecialProblemFunction specialFunction = new SpecialProblemFunction(surrogate);

            // when
            final ModelFunctionData found = AdaptionStep.surrogateOf(specialFunction);

            // then
            Assertions.assertSame(surrogate.getModelFunctionData(), found);
        }
    }

    @Nested
    @DisplayName("given a problem function without a surrogate")
    class ProblemFunctionWithoutSurrogate {
        @Test
        public void theErrorSaysThatTheSurrogateIsMissing() {
            // given
            final Benchmark benchmark = new Benchmark();
            final ProblemOptimisationFunction problemFunction = problemFunctionOf(benchmark);

            // when
            final Executable lookup = () -> AdaptionStep.surrogateOf(problemFunction);

            // then
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class, lookup);
            final String message = e.getMessage();

            Assertions.assertTrue(message.contains("needs a 'surrogate'"), message);
            Assertions.assertTrue(message.contains("'problem-function' has none"), message);
        }
    }

    @Nested
    @DisplayName("given a noisy function around a surrogate")
    class NoisyFunctionAroundSurrogate {
        @Test
        public void theErrorNamesTheNoisyFunction() {
            // given
            final Surrogate surrogate = new Surrogate();
            final NoisyFunction noisyFunction = new NoisyFunction() {
                @Override
                public List<OptimisationFunction> delegates() {
                    return List.of(surrogate);
                }
            };
            final ProblemOptimisationFunction problemFunction = problemFunctionOf(noisyFunction);

            // when
            final Executable lookup = () -> AdaptionStep.surrogateOf(problemFunction);

            // then
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class, lookup);
            final String message = e.getMessage();

            Assertions.assertTrue(message.contains("does not support a 'surrogate' inside 'noisy-function' yet"),
                                  message);
        }
    }

    @Nested
    @DisplayName("given a mixed function with a surrogate part")
    class MixedFunctionWithSurrogatePart {
        @Test
        public void theErrorNamesTheMixedFunction() {
            // given
            final Surrogate surrogate = new Surrogate();
            final Space space = space("y");
            final List<MixedFunction.Part> parts = List.of(new MixedFunction.Part(surrogate, List.of("y")));
            final MixedFunction mixedFunction = new MixedFunction(space, parts);

            // when
            final Executable lookup = () -> AdaptionStep.surrogateOf(mixedFunction);

            // then
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class, lookup);
            final String message = e.getMessage();

            Assertions.assertTrue(message.contains("does not support a 'surrogate' inside 'mixed-function' yet"),
                                  message);
        }
    }
}
