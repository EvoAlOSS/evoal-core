package de.evoal.optimisation.api.model;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * The identifiers of the individuals ({@link IndividualIDGenerator}): a sequence from 0 per generator.
 */
public class IndividualIDGeneratorTest {
    @Nested
    @DisplayName("given a new generator")
    class NewGenerator {
        private IndividualIDGenerator generator;

        @Test
        public void idsFormASequence() {
            // when
            final int first = generator.nextId();
            final int second = generator.nextId();
            final int third = generator.nextId();

            // then
            Assertions.assertEquals(0, first);
            Assertions.assertEquals(1, second);
            Assertions.assertEquals(2, third);
        }

        @BeforeEach
        public void setUp() {
            generator = new IndividualIDGenerator();
        }
    }

    @Nested
    @DisplayName("given a generator that already handed out identifiers")
    class UsedGenerator {
        @Test
        public void aNewGeneratorStartsAtZero() {
            // when
            final IndividualIDGenerator second = new IndividualIDGenerator();
            final int id = second.nextId();

            // then
            Assertions.assertEquals(0, id);
        }

        @BeforeEach
        public void setUp() {
            // every run has its own generator
            final IndividualIDGenerator first = new IndividualIDGenerator();
            first.nextId();
            first.nextId();
        }
    }
}
