package de.evoal.optimisation.ea.main.replacement;

import java.util.List;
import java.util.random.RandomGenerator;
import java.util.random.RandomGeneratorFactory;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.optimisation.api.run.Candidate;
import de.evoal.optimisation.ea.api.selection.CandidateOrder;
import de.evoal.optimisation.ea.Candidates;
import de.evoal.optimisation.ea.main.selection.EliteSelection;
import de.evoal.optimisation.ea.main.selection.RandomSelection;

public class ReplacementTest {
    /**
     * Selects the best candidates.
     */
    private final EliteSelection best = new EliteSelection(100, new RandomSelection());

    private final RandomGenerator random = RandomGeneratorFactory.of("L64X128MixRandom").create(1);

    @Nested
    @DisplayName("given the parents 5, 1, 3, 7 and the children 2, 6")
    class ParentsAndChildren {
        private final List<Candidate> children = Candidates.withFitness(2.0, 6.0);

        private final List<Candidate> parents = Candidates.withFitness(5.0, 1.0, 3.0, 7.0);

        @Test
        @DisplayName("survivor replacement keeps all children and the selected parents")
        public void survivorReplacementKeepsAllChildrenAndTheSelectedParents() {
            // given
            final SurvivorReplacement replacement = new SurvivorReplacement(best);

            // when
            final List<Candidate> next = replacement.replace(parents, children, 4, CandidateOrder.BY_VALUE, random);

            // then
            Assertions.assertEquals(List.of(parents.get(1), parents.get(2), children.get(0), children.get(1)), next);
        }

        @Test
        @DisplayName("plus replacement selects from parents and children")
        public void plusReplacementSelectsFromParentsAndChildren() {
            // given
            final PlusReplacement replacement = new PlusReplacement(best);

            // when
            final List<Candidate> next = replacement.replace(parents, children, 4, CandidateOrder.BY_VALUE, random);

            // then
            Assertions.assertEquals(List.of(parents.get(1), children.get(0), parents.get(2), parents.get(0)), next);
        }

        @Test
        @DisplayName("comma replacement selects from the children only")
        public void commaReplacementSelectsFromTheChildrenOnly() {
            // given
            final CommaReplacement replacement = new CommaReplacement(best);

            // when
            final List<Candidate> next = replacement.replace(parents, children, 2, CandidateOrder.BY_VALUE, random);

            // then
            Assertions.assertEquals(List.of(children.get(0), children.get(1)), next);
        }
    }

    @Nested
    @DisplayName("given a population of 4")
    class PopulationOfFour {
        @Test
        @DisplayName("the number of children must fit the replacement")
        public void theNumberOfChildrenMustFitTheReplacement() {
            // given
            final SurvivorReplacement survivor = new SurvivorReplacement(best);
            final CommaReplacement comma = new CommaReplacement(best);
            final PlusReplacement plus = new PlusReplacement(best);

            // when
            final Executable survivorWithFive = () -> survivor.check(4, 5);
            final Executable survivorWithFour = () -> survivor.check(4, 4);
            final Executable commaWithThree = () -> comma.check(4, 3);
            final Executable commaWithFour = () -> comma.check(4, 4);
            final Executable plusWithOne = () -> plus.check(4, 1);

            // then
            Assertions.assertThrows(InitializationException.class, survivorWithFive);
            Assertions.assertDoesNotThrow(survivorWithFour);
            Assertions.assertThrows(InitializationException.class, commaWithThree);
            Assertions.assertDoesNotThrow(commaWithFour);
            Assertions.assertDoesNotThrow(plusWithOne);
        }
    }
}
