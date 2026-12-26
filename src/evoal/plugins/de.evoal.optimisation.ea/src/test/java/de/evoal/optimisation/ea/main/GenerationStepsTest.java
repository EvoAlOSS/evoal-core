package de.evoal.optimisation.ea.main;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.ecore.EAttribute;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.api.random.RandomService;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.optimisation.memory.Iteration;
import de.evoal.models.v202704.optimisation.memory.MemoryFactory;

import de.evoal.optimisation.api.correlations.BuildingBlock;
import de.evoal.optimisation.api.correlations.LinkageGroup;
import de.evoal.optimisation.api.evaluation.ConfiguredEvaluationStrategy;
import de.evoal.optimisation.api.fitness.Evaluation;
import de.evoal.optimisation.api.run.Candidate;
import de.evoal.optimisation.api.run.Lineage;
import de.evoal.optimisation.api.steps.Acceptance;
import de.evoal.optimisation.api.steps.Adaption;
import de.evoal.optimisation.api.steps.SearchState;
import de.evoal.optimisation.ea.Candidates;
import de.evoal.optimisation.ea.api.genotype.BoundaryHandling;
import de.evoal.optimisation.ea.api.genotype.DoubleChromosome;
import de.evoal.optimisation.ea.api.genotype.Genotype;
import de.evoal.optimisation.ea.api.operators.MutationOperator;
import de.evoal.optimisation.ea.api.operators.RecombinationOperator;
import de.evoal.optimisation.ea.api.selection.CrowdedOrder;
import de.evoal.optimisation.ea.main.operators.SinglePointCrossover;
import de.evoal.optimisation.ea.main.statistics.LinkageStatistics;

/**
 * The steps of a generation of the evolutionary algorithm ({@link GenerationSteps}).
 */
class GenerationStepsTest {
    @Nested
    @DisplayName("given an odd lambda and linkage statistics")
    class RecombineAnOddLambda {
        private final EAttribute x = Candidates.real("x");

        private final EAttribute y = Candidates.real("y");

        private final Space space = Candidates.space(x, y);

        private final Genotype genotype = new Genotype(List.of(new DoubleChromosome(List.of(x, y),
                                                                                    new double[] {-1.0, -1.0},
                                                                                    new double[] {1.0, 1.0})),
                                                       space);

        private Candidate parent(final double xValue, final double yValue) {
            final TypedEObject input = space.newEObject();
            input.eSet(x, xValue);
            input.eSet(y, yValue);
            final Evaluation evaluation = Candidates.withFitness(0.0)
                                                    .evaluation();

            return Candidate.evaluated(input, evaluation, Lineage.NONE);
        }

        @Test
        public void theDroppedSecondChildOfTheLastPairIsNotCounted() {
            // given: lambda 3, so two pairs, and a crossover that always fires
            final LinkageStatistics statistics = new LinkageStatistics();
            final List<LinkageGroup> groups = List.of(new BuildingBlock(1, List.of(x, y)));
            statistics.setUp(groups);
            final SinglePointCrossover crossover = new SinglePointCrossover(1.0);
            final OperatorUse<RecombinationOperator> use = new OperatorUse<>(crossover, 0, "test/recombination");
            final OperatorPlan plan = new OperatorPlan(List.of(use), List.<OperatorUse<MutationOperator>>of());
            final RandomService random = RandomService.withSeed(3);
            final Variation variation = new Variation(genotype, plan, BoundaryHandling.STICK, random, statistics);
            final SearchState state = new SearchState();
            state.setCandidates(List.of(parent(0.1, 0.2), parent(0.3, 0.4), parent(0.5, 0.6), parent(0.7, 0.8)));
            final Adaption step = GenerationSteps.recombine(variation, 3);

            // when
            step.execute(state);

            // then
            final Iteration iteration = MemoryFactory.eINSTANCE.createIteration();
            iteration.setNumber(1);
            statistics.contributeTo(iteration);
            Assertions.assertEquals(3, state.getCandidates().size());
            Assertions.assertEquals(3L, iteration.getMetrics().get(LinkageStatistics.CHILDREN + "building-block-1"));
        }
    }

    @Nested
    @DisplayName("given NSGA-II with 're-evaluation'")
    class SortIntoFrontsAfterReEvaluation {
        private final CrowdedOrder order = new CrowdedOrder();

        private final SearchState state = new SearchState();

        /**
         * @return The members of the next population: survivors of the given candidates of the union, which
         *   {@code 'nsga2-selection'} sorted into fronts.
         */
        private static List<Candidate> survivors(final List<Candidate> union, final String group,
                                                 final int... selected) {
            CrowdedOrder.assign(union, group);

            final List<Candidate> members = new ArrayList<>();
            for(final int index : selected) {
                final Candidate candidate = union.get(index);
                final Candidate survivor = candidate.survivor();
                members.add(survivor);
            }

            return members;
        }

        /**
         * @return The members, re-evaluated with the evaluations of the values.
         */
        private static List<Candidate> reEvaluated(final List<Candidate> members, final List<Candidate> values) {
            final List<Candidate> population = new ArrayList<>();
            for(int i = 0; i < members.size(); ++i) {
                final Evaluation evaluation = values.get(i)
                                                    .evaluation();
                final Candidate member = members.get(i)
                                                .reEvaluated(evaluation, ConfiguredEvaluationStrategy.RE_EVALUATED);
                population.add(member);
            }

            return population;
        }

        @Test
        public void aReEvaluationThatTurnsTheOrderAroundGivesNewFrontsForTheParentSelection() {
            // given: a chain of three fronts, re-evaluated in the reverse order
            final List<Candidate> union = List.of(Candidates.withTwoComponents(1.0, 1.0),
                                                  Candidates.withTwoComponents(2.0, 2.0),
                                                  Candidates.withTwoComponents(3.0, 3.0));
            final List<Candidate> members = survivors(union, null, 0, 1, 2);
            final List<Candidate> values = List.of(Candidates.withTwoComponents(3.0, 3.0),
                                                   Candidates.withTwoComponents(2.0, 2.0),
                                                   Candidates.withTwoComponents(1.0, 1.0));
            state.setPopulation(reEvaluated(members, values));
            final Acceptance step = GenerationSteps.sortIntoFrontsAfterReEvaluation(null);

            // when
            step.execute(state);

            // then
            final List<Candidate> population = state.getPopulation();
            Assertions.assertEquals(2L, population.getFirst().properties().get(CrowdedOrder.FRONT));
            Assertions.assertEquals(0L, population.getLast().properties().get(CrowdedOrder.FRONT));
            Assertions.assertTrue(order.isBetter(population.getLast(), population.getFirst()));
        }

        @Test
        public void aReEvaluationThatChangesNothingKeepsTheFrontsAndDistancesOfTheUnion() {
            // given: one front of four, of which the first three survive
            final List<Candidate> union = List.of(Candidates.withTwoComponents(0.0, 3.0),
                                                  Candidates.withTwoComponents(1.0, 2.0),
                                                  Candidates.withTwoComponents(2.0, 1.0),
                                                  Candidates.withTwoComponents(3.0, 0.0));
            final List<Candidate> members = survivors(union, null, 0, 1, 2);
            state.setPopulation(reEvaluated(members, union.subList(0, 3)));
            final Acceptance step = GenerationSteps.sortIntoFrontsAfterReEvaluation(null);

            // when
            step.execute(state);

            // then: the members are not sorted again, so the third keeps its distance 4/3 of the union
            //   instead of Infinity at the end of the front of three
            final List<Candidate> population = state.getPopulation();
            Assertions.assertTrue(population.stream()
                                            .noneMatch(member -> member.properties().containsKey(CrowdedOrder.FRONT)));
            Assertions.assertEquals(0, order.compare(population.get(1), population.get(2)));
            Assertions.assertTrue(order.isBetter(population.get(0), population.get(2)));
        }

        @Test
        public void aReEvaluationThatChangesOnlyAViolationOfTheConstraintGroupGivesNewFronts() {
            // given: the same fitness, the first member becomes infeasible
            final List<Candidate> union = List.of(Candidates.withTwoComponents(1.0, 1.0, 0.0),
                                                  Candidates.withTwoComponents(2.0, 2.0, 0.0));
            final List<Candidate> members = survivors(union, Candidates.GROUP, 0, 1);
            final List<Candidate> values = List.of(Candidates.withTwoComponents(1.0, 1.0, 0.5),
                                                   Candidates.withTwoComponents(2.0, 2.0, 0.0));
            state.setPopulation(reEvaluated(members, values));
            final Acceptance step = GenerationSteps.sortIntoFrontsAfterReEvaluation(Candidates.GROUP);

            // when
            step.execute(state);

            // then
            final List<Candidate> population = state.getPopulation();
            Assertions.assertEquals(1L, population.getFirst().properties().get(CrowdedOrder.FRONT));
            Assertions.assertEquals(0L, population.getLast().properties().get(CrowdedOrder.FRONT));
        }
    }
}
