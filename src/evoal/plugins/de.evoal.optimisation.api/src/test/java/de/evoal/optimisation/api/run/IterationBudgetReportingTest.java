package de.evoal.optimisation.api.run;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.models.v202704.optimisation.memory.MetricDefinition;
import de.evoal.models.v202704.optimisation.memory.MetricKind;
import de.evoal.models.v202704.optimisation.memory.MetricScope;
import de.evoal.models.v202704.optimisation.memory.MetricValueType;

/**
 * The definition of the execution metric {@code iterations.budget} ({@link IterationBudgetReporting}).
 */
public class IterationBudgetReportingTest {
    @Nested
    @DisplayName("given the definition of the iteration budget")
    class BudgetDefinition {
        @Test
        public void eachCallReturnsANewDefinition() {
            // when
            final MetricDefinition first = IterationBudgetReporting.budgetDefinition();
            final MetricDefinition second = IterationBudgetReporting.budgetDefinition();

            // then
            Assertions.assertNotSame(first, second);
        }

        @Test
        public void isAnIntegerMeasureOfTheExecutionNamedIterationsBudget() {
            // when
            final MetricDefinition definition = IterationBudgetReporting.budgetDefinition();

            // then
            Assertions.assertEquals("iterations.budget", definition.getName());
            Assertions.assertEquals(MetricKind.MEASURE, definition.getKind());
            Assertions.assertEquals(MetricValueType.INTEGER, definition.getValueType());
            Assertions.assertEquals(MetricScope.EXECUTION, definition.getScope());
        }

        @Test
        public void saysThatIterationZeroIsTheInitialPopulation() {
            // when
            final MetricDefinition definition = IterationBudgetReporting.budgetDefinition();

            // then
            final String description = definition.getDescription();
            Assertions.assertTrue(description.contains("Iteration 0 is the initial population"));
        }
    }
}
