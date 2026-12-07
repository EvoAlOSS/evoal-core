package de.evoal.optimisation.main.initial;

import java.util.Collections;
import java.util.List;
import java.util.random.RandomGenerator;
import java.util.random.RandomGeneratorFactory;
import java.util.stream.Stream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.models.core.ecore.TypedEObject;

/**
 * The order of given candidates ({@link GivenInitialCandidates#order}).
 */
public class GivenInitialCandidatesTest {
    @Nested
    @DisplayName("given two candidates and no random generator")
    class TwoCandidatesWithoutRandom {
        private final List<TypedEObject> candidates = Collections.nCopies(2, null);

        @Test
        public void theCandidatesComeOneAfterTheOther() {
            // when
            final Stream<TypedEObject> ordered = GivenInitialCandidates.order(candidates, null, "test");

            // then
            // the stream does not end after the last candidate
            final long count = ordered.limit(5)
                                      .count();
            Assertions.assertEquals(5, count);
        }
    }

    @Nested
    @DisplayName("given no candidates")
    class NoCandidates {
        @Test
        public void theCandidatesAreRejected() {
            // given
            final List<TypedEObject> candidates = List.of();
            final RandomGeneratorFactory<RandomGenerator> factory = RandomGeneratorFactory.of("L64X128MixRandom");
            final RandomGenerator random = factory.create(1);

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                    () -> GivenInitialCandidates.order(candidates, random, "test"));

            // then
            final String message = e.getMessage();
            final boolean namesTheProblem = message.contains("has no candidates");
            Assertions.assertTrue(namesTheProblem, message);
        }
    }
}
