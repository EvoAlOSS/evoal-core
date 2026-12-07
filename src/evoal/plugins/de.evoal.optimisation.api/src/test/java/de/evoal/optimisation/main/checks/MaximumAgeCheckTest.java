package de.evoal.optimisation.main.checks;

import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.mockito.Mockito;

import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.optimisation.api.checks.CheckPoint;
import de.evoal.optimisation.api.checks.CheckReaction;
import de.evoal.optimisation.api.run.Candidate;
import de.evoal.optimisation.api.run.Lineage;

/**
 * The {@link MaximumAgeCheck}: the ages it allows, its message and its check point and reactions.
 */
public class MaximumAgeCheckTest {
    /**
     * @return A candidate that was carried over into {@code age} iterations unchanged.
     */
    private static Candidate aged(final int age) {
        final TypedEObject input = Mockito.mock(TypedEObject.class);
        Candidate candidate = new Candidate(input, Lineage.NONE);
        for(int i = 0; i < age; ++i) {
            candidate = candidate.survivor();
        }

        return candidate;
    }

    @Nested
    @DisplayName("given a maximum age of 2 iterations with the reaction replace")
    class MaximumAgeOfTwo {
        private final MaximumAgeCheck check = new MaximumAgeCheck(2, CheckReaction.REPLACE);

        @Test
        public void anOlderCandidateFails() {
            // given
            final Candidate candidate = aged(3);

            // when
            final Optional<String> failure = check.test(candidate);

            // then
            final Optional<String> expected = Optional.of("age 3 exceeds 2 iterations");
            Assertions.assertEquals(expected, failure);
        }

        @Test
        public void theCheckTestsThePopulationAndWarnsOrReplaces() {
            // when
            final CheckPoint checkPoint = check.checkPoint();
            final Set<CheckReaction> reactions = check.supportedReactions();
            final String name = check.name();

            // then
            final Set<CheckReaction> expectedReactions = Set.of(CheckReaction.WARN, CheckReaction.REPLACE);
            Assertions.assertEquals(CheckPoint.POPULATION, checkPoint);
            Assertions.assertEquals(expectedReactions, reactions);
            Assertions.assertEquals("maximum-age", name);
        }

        @Test
        public void theMaximumAgeIsAllowed() {
            // given
            final Candidate newCandidate = aged(0);
            final Candidate oldestCandidate = aged(2);

            // when
            final Optional<String> newFailure = check.test(newCandidate);
            final Optional<String> oldestFailure = check.test(oldestCandidate);

            // then
            final Optional<String> expected = Optional.empty();
            Assertions.assertEquals(expected, newFailure);
            Assertions.assertEquals(expected, oldestFailure);
        }
    }
}
