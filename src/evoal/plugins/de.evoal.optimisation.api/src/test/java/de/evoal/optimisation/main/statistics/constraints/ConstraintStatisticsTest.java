package de.evoal.optimisation.main.statistics.constraints;

import java.lang.reflect.Field;

import org.eclipse.emf.common.util.EMap;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.models.v202704.optimisation.memory.IndividualRecord;
import de.evoal.models.v202704.optimisation.memory.Iteration;
import de.evoal.models.v202704.optimisation.memory.MemoryFactory;
import de.evoal.models.v202704.optimisation.memory.Rank;

import de.evoal.optimisation.api.constraints.ConstraintEvaluation;
import de.evoal.optimisation.api.constraints.Constraints;
import de.evoal.optimisation.api.constraints.TestConstraints;

/**
 * The rows of the {@link ConstraintStatistics}.
 */
public class ConstraintStatisticsTest {
    private static IndividualRecord individual(final double first, final double second, final double third) {
        final IndividualRecord individual = MemoryFactory.eINSTANCE.createIndividualRecord();
        final EMap<String, Object> properties = individual.getProperties();
        properties.put("violation-1", first);
        properties.put("violation-2", second);
        properties.put("violation-3", third);

        return individual;
    }

    @Nested
    @DisplayName("given the group b of the constraints 1 and 3 and the group a of constraint 2")
    class TwoGroups {
        /**
         * Groups in DDL order: "b" (constraints 1, 3), "a" (constraint 2).
         */
        private final Constraints constraints = TestConstraints.constraints("b", "a", "b");

        @Test
        public void everyGroupHasTheNumberOfInfeasibleIndividualsAndTheirViolation() {
            // given
            // two ranks of the population
            final Iteration iteration = MemoryFactory.eINSTANCE.createIteration();
            iteration.setNumber(4);

            final IndividualRecord feasible = individual(0.0, 0.0, 0.0);
            final IndividualRecord violatesB = individual(0.5, 0.0, 0.25);
            final IndividualRecord violatesBoth = individual(0.0, 2.0, 1.0);
            final Rank first = MemoryFactory.eINSTANCE.createRank();
            first.getMembers().add(feasible);
            first.getMembers().add(violatesB);
            final Rank second = MemoryFactory.eINSTANCE.createRank();
            second.getMembers().add(violatesBoth);
            iteration.getRanks().add(first);
            iteration.getRanks().add(second);

            final ConstraintStatistics statistics = new ConstraintStatistics(constraints);

            // when
            final Object[] record = statistics.toRecord(iteration);

            // then
            // iteration, then "b" (2 individuals, 0.75 + 1.0), then "a" (1 individual, 2.0)
            Assertions.assertArrayEquals(new Object[] {4, 2L, 1.75, 1L, 2.0}, record);
        }
    }

    @Nested
    @DisplayName("given a problem without constraints")
    class NoConstraints {
        private ConstraintStatistics statistics;

        @BeforeEach
        public void setUp() throws ReflectiveOperationException {
            statistics = new ConstraintStatistics();
            final ConstraintEvaluation evaluation = new ConstraintEvaluation();
            evaluation.setUp(Constraints.NONE, null);

            final Field field = ConstraintStatistics.class.getDeclaredField("evaluation");
            field.setAccessible(true);
            field.set(statistics, evaluation);
        }

        @Test
        public void theStatisticsAreRejected() {
            // when
            final Executable initialisation = () -> statistics.init(null);

            // then
            Assertions.assertThrows(InitializationException.class, initialisation);
        }
    }
}
