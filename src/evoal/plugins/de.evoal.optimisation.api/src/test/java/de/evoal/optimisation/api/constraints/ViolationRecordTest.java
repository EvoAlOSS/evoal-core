package de.evoal.optimisation.api.constraints;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/**
 * The degrees, group violations and memory model properties of a {@link ViolationRecord}.
 */
public class ViolationRecordTest {
    private static Constraint constraint(final int number, final String group) {
        return new Constraint(number, group, "c" + number, ConstraintKind.INEQUALITY, false, List.of(), List.of(),
                              Map.of(), values -> 0.0, null);
    }

    @Nested
    @DisplayName("given three constraints in two groups")
    class TwoGroups {
        private final Constraints constraints = TestConstraints.constraints("strict", "vague", "strict");

        @Test
        public void aGroupWithoutDegreesIsFeasibleWhileTheOtherIsNot() {
            // given
            final ViolationRecord record = new ViolationRecord(constraints, new double[] {0.0, 1.0, 0.0});

            // when
            final boolean strictIsFeasible = record.isFeasible("strict");
            final boolean vagueIsFeasible = record.isFeasible("vague");
            final boolean recordIsFeasible = record.isFeasible();

            // then
            Assertions.assertTrue(strictIsFeasible);
            Assertions.assertFalse(vagueIsFeasible);
            Assertions.assertFalse(recordIsFeasible);
        }

        @Test
        public void aMissingDegreeIsRejected() {
            // when
            final Executable creation = () -> new ViolationRecord(constraints, new double[] {0.0, 1.0});

            // then
            Assertions.assertThrows(IllegalArgumentException.class, creation);
        }

        @Test
        public void aNegativeDegreeIsRejected() {
            // when
            final Executable creation = () -> new ViolationRecord(constraints, new double[] {0.0, -1.0, 0.0});

            // then
            Assertions.assertThrows(IllegalArgumentException.class, creation);
        }

        @Test
        public void anUnknownGroupIsRejected() {
            // given
            final ViolationRecord record = new ViolationRecord(constraints, new double[] {0.0, 0.0, 0.0});

            // when
            final Executable violation = () -> record.violation("unknown");

            // then
            Assertions.assertThrows(IllegalArgumentException.class, violation);
        }

        @Test
        public void theDegreesAreThePropertiesInTheOrderOfTheConstraints() {
            // given
            final ViolationRecord record = new ViolationRecord(constraints, new double[] {0.0, 1.0, 3.0});

            // when
            final Map<String, Double> properties = record.toProperties();

            // then
            final Set<String> keys = properties.keySet();
            final Collection<Double> propertyValues = properties.values();
            final List<String> names = List.copyOf(keys);
            final List<Double> values = List.copyOf(propertyValues);
            final List<String> expectedNames = List.of("violation-1", "violation-2", "violation-3");
            final List<Double> expectedValues = List.of(0.0, 1.0, 3.0);
            Assertions.assertEquals(expectedNames, names);
            Assertions.assertEquals(expectedValues, values);
        }

        @Test
        public void theSquaredViolationOfAGroupIsTheSumOfItsSquaredDegrees() {
            // given
            final ViolationRecord record = new ViolationRecord(constraints, new double[] {0.5, 2.0, 3.0});

            // when
            final double violation = record.squaredViolation("strict");
            final Executable unknownGroup = () -> record.squaredViolation("unknown");

            // then
            Assertions.assertEquals(0.25 + 9.0, violation);
            Assertions.assertThrows(IllegalArgumentException.class, unknownGroup);
        }

        @Test
        public void theViolationOfAGroupIsTheSumOfItsDegrees() {
            // given
            final ViolationRecord record = new ViolationRecord(constraints, new double[] {0.5, 2.0, 0.25});

            // when
            final double violation = record.violation("strict");

            // then
            Assertions.assertEquals(0.75, violation);
        }
    }

    @Nested
    @DisplayName("given constraints whose numbers are not their positions")
    class WrongNumbers {
        @Test
        public void theConstraintsAreRejected() {
            // given
            final Constraint constraint = constraint(2, "strict");
            final List<Constraint> constraints = List.of(constraint);

            // when
            final Executable creation = () -> new Constraints(constraints);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, creation);
        }
    }

    @Nested
    @DisplayName("given a problem without constraints")
    class NoConstraints {
        @Test
        public void theEmptyRecordIsFeasibleAndHasNoProperties() {
            // when
            final boolean isFeasible = ViolationRecord.NONE.isFeasible();
            final Map<String, Double> properties = ViolationRecord.NONE.toProperties();

            // then
            final boolean withoutProperties = properties.isEmpty();
            Assertions.assertTrue(isFeasible);
            Assertions.assertTrue(withoutProperties);
        }
    }
}
