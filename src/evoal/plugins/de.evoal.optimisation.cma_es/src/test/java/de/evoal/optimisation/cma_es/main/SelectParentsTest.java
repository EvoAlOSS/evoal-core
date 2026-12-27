package de.evoal.optimisation.cma_es.main;

import java.util.Arrays;
import java.util.List;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.impl.MinimalEObjectImpl;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.optimisation.execution.OptimisationValue;

import de.evoal.optimisation.api.fitness.Evaluation;
import de.evoal.optimisation.api.fitness.Fitness;
import de.evoal.optimisation.api.fitness.FitnessLayout;
import de.evoal.optimisation.api.run.Candidate;
import de.evoal.optimisation.api.run.Lineage;

/**
 * Tests {@link SelectParents#best}, the mu best members of the population.
 */
public class SelectParentsTest {
    private final Space space;

    public SelectParentsTest() {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
        ePackage.getEClassifiers().add(eClass);
        space = new Space(eClass);
    }

    private Candidate candidate(final double value) {
        final TypedEObject input = space.newEObject();
        final TypedEObject output = space.newEObject();
        final double[] noValues = new double[0];
        final Fitness fitness = new Fitness(FitnessLayout.EMPTY, noValues);
        final OptimisationValue optimisationValue = new Value(value);
        final Evaluation evaluation = new Evaluation(output, fitness, optimisationValue);

        return Candidate.evaluated(input, evaluation, Lineage.NONE);
    }

    private List<Candidate> population(final double... values) {
        return Arrays.stream(values)
                     .mapToObj(this::candidate)
                     .toList();
    }

    @Nested
    @DisplayName("given members of different values")
    class DifferentValues {
        @Test
        public void theBestComeFirstAndEqualOnesKeepTheirOrder() {
            // given
            final List<Candidate> population = population(1.0, 2.0, 2.0, 0.0);

            // when
            final List<Candidate> parents = SelectParents.best(population, 3);

            // then
            final List<Candidate> expected = List.of(population.get(1), population.get(2), population.get(0));
            Assertions.assertEquals(expected, parents);
        }
    }

    @Nested
    @DisplayName("given members of equal values")
    class EqualValues {
        @Test
        public void theParentsAreTheFirstMembersOfThePopulation() {
            // given
            final List<Candidate> population = population(5.0, 5.0, 5.0, 5.0);

            // when
            final List<Candidate> parents = SelectParents.best(population, 2);

            // then
            final List<Candidate> expected = population.subList(0, 2);
            Assertions.assertEquals(expected, parents);
        }
    }

    /**
     * An optimisation value with a single number, greater values are better.
     */
    private static final class Value extends MinimalEObjectImpl.Container implements OptimisationValue {
        private final double number;

        Value(final double number) {
            this.number = number;
        }

        @Override
        public int compareTo(final OptimisationValue other) {
            return Double.compare(number, ((Value) other).number);
        }

        @Override
        public boolean isBetter(final OptimisationValue other) {
            return compareTo(other) > 0;
        }

        @Override
        public boolean isEqual(final OptimisationValue other) {
            return compareTo(other) == 0;
        }

        @Override
        public boolean isWorse(final OptimisationValue other) {
            return compareTo(other) < 0;
        }

        @Override
        public TypedEObject toOptimisationSpace() {
            return null;
        }

        @Override
        public List<Object> toStatistics() {
            return List.of(number);
        }
    }
}
