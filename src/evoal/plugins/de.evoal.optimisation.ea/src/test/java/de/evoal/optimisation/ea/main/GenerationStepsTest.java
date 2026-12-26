package de.evoal.optimisation.ea.main;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.optimisation.api.evaluation.ConfiguredEvaluationStrategy;
import de.evoal.optimisation.api.fitness.Evaluation;
import de.evoal.optimisation.api.run.Candidate;
import de.evoal.optimisation.api.steps.Acceptance;
import de.evoal.optimisation.api.steps.SearchState;
import de.evoal.optimisation.ea.Candidates;
import de.evoal.optimisation.ea.api.selection.CrowdedOrder;

/**
 * The steps of a generation of the evolutionary algorithm ({@link GenerationSteps}).
 */
class GenerationStepsTest {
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
