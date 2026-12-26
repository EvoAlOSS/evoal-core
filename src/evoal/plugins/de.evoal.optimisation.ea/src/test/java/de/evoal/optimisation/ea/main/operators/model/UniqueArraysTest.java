package de.evoal.optimisation.ea.main.operators.model;

import java.util.HashSet;
import java.util.List;
import java.util.random.RandomGenerator;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.core.api.ecore.info.FeatureBoundaries;

import de.evoal.optimisation.api.builder.BuildSettings;
import de.evoal.optimisation.api.builder.ModelTypeSource;
import de.evoal.optimisation.api.builder.ModelTypes;
import de.evoal.optimisation.api.builder.ValueDrawer;
import de.evoal.optimisation.ea.ModelSpace;
import de.evoal.optimisation.ea.api.genotype.BoundaryHandling;
import de.evoal.optimisation.ea.api.genotype.ModelChromosome;
import de.evoal.optimisation.ea.api.genotype.ModelGenes;
import de.evoal.optimisation.ea.main.operators.BitFlipMutation;

/**
 * The model operators on the unique arrays of a class as an Ecore metamodel has them: {@code Sets} with
 *   a unique boolean array {@code flags} [0..2], an int array {@code numbers} [2..5] with the values 0 to 3
 *   and a real array {@code reals} [0..3] with the values 0 to 1.
 */
public class UniqueArraysTest {
    private final FeatureBoundaries boundaries = new FeatureBoundaries();

    private final EClass sets = EcoreFactory.eINSTANCE.createEClass();

    private final EAttribute flags = array("flags", EcorePackage.Literals.EBOOLEAN, 0, 2);

    private final EAttribute numbers = array("numbers", EcorePackage.Literals.EINT, 2, 5);

    private final EAttribute reals = array("reals", EcorePackage.Literals.EDOUBLE, 0, 3);

    private final ModelGenes.Context context = context();

    private EAttribute array(final String name, final EDataType type, final int lower, final int upper) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(type);
        attribute.setLowerBound(lower);
        attribute.setUpperBound(upper);
        sets.getEStructuralFeatures().add(attribute);

        return attribute;
    }

    private ModelGenes.Context context() {
        sets.setName("Sets");
        EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(sets);
        boundaries.add(numbers, new FeatureBoundaries.Boundaries(0, true, 3, true));
        boundaries.add(reals, new FeatureBoundaries.Boundaries(0.0, true, 1.0, true));

        final ModelTypeSource source = new ModelTypeSource() {
            @Override
            public List<EClass> concreteSubtypesOf(final EClass type) {
                return List.of(type);
            }

            @Override
            public boolean isOptional(final EStructuralFeature feature) {
                return false;
            }
        };
        final ValueDrawer values = new ValueDrawer(boundaries);
        final List<EClass> roots = List.of(sets);
        final ModelTypes types = new ModelTypes(source, values, roots);

        return new ModelGenes.Context(types, values, boundaries, BoundaryHandling.STICK, roots);
    }

    private ModelGenes genes(final List<Boolean> flagValues, final List<Integer> numberValues,
                             final List<Double> realValues) {
        final EObject root = EcoreUtil.create(sets);
        valuesOf(root, flags).addAll(flagValues);
        valuesOf(root, numbers).addAll(numberValues);
        valuesOf(root, reals).addAll(realValues);

        return new ModelGenes(new EObject[] {root}, context);
    }

    @SuppressWarnings("unchecked")
    private static List<Object> valuesOf(final EObject object, final EAttribute attribute) {
        return (List<Object>) object.eGet(attribute);
    }

    @Test
    public void theArraysAreUniqueAndTheTypesHaveNoProblem() {
        // then
        Assertions.assertTrue(flags.isUnique() && numbers.isUnique() && reals.isUnique());
        Assertions.assertEquals(List.of(), context.types().problems());
    }

    @Nested
    @DisplayName("given 'array-size-mutation'")
    class ArraySize {
        private final ArraySizeMutation mutation = new ArraySizeMutation(1.0, (BuildSettings) null);

        @Test
        public void aNewElementIsAValueThatTheArrayDoesNotHoldYet() {
            // given
            final RandomGenerator random = ModelSpace.random(4);

            for(int i = 0; i < 200; ++i) {
                final ModelGenes genes = genes(List.of(), List.of(0, 1), List.of(0.5));

                // when
                mutation.mutate(genes, 1.0, random);

                // then
                final List<Object> after = valuesOf(genes.root(0), numbers);
                Assertions.assertEquals(after.size(), new HashSet<>(after).size(), "distinct: " + after);
            }
        }

        @Test
        public void anArrayThatHoldsEveryValueOnlyLosesAnElement() {
            // given: numbers hold 0 to 3 below their maximum 5, flags both booleans at their maximum 2, and
            //   reals stay at their maximum
            final RandomGenerator random = ModelSpace.random(5);

            for(int i = 0; i < 50; ++i) {
                final ModelGenes genes = genes(List.of(false, true), List.of(0, 1, 2, 3), List.of(0.1, 0.2, 0.3));

                // when
                mutation.mutate(genes, 1.0, random);

                // then
                final int numbersAfter = valuesOf(genes.root(0), numbers).size();
                final int flagsAfter = valuesOf(genes.root(0), flags).size();
                final int realsAfter = valuesOf(genes.root(0), reals).size();
                Assertions.assertTrue(numbersAfter <= 4 && flagsAfter <= 2 && realsAfter <= 3);
                Assertions.assertEquals(8, numbersAfter + flagsAfter + realsAfter, "one element less");
            }
        }
    }

    @Nested
    @DisplayName("given a value mutation")
    class ValueMutation {
        @Test
        public void aNewValueThatAnotherElementHoldsLeavesTheElementUnchanged() {
            // given
            final BitFlipMutation mutation = new BitFlipMutation(1.0, 1.0);
            final ModelGenes genes = genes(List.of(false, true), List.of(0, 1), List.of());
            final RandomGenerator random = ModelSpace.random(6);

            // when: each flip gives the value of the other element
            mutation.mutate(genes, 1.0, random);

            // then
            Assertions.assertEquals(List.of(false, true), valuesOf(genes.root(0), flags));
        }
    }

    @Nested
    @DisplayName("given the boundary handling 'stick'")
    class Stick {
        private final ModelChromosome chromosome = chromosome();

        private ModelChromosome chromosome() {
            final EReference model = EcoreFactory.eINSTANCE.createEReference();
            model.setName("model");
            model.setContainment(true);
            model.setEType(sets);
            final List<EStructuralFeature> features = List.of(model);

            return new ModelChromosome(features, context);
        }

        @Test
        public void anIntegerMovesToTheNearestFreeWholeNumberInside() {
            // given: 5 is above 3, which 3 holds, and 2 is free
            final ModelGenes genes = genes(List.of(), List.of(3, 5), List.of());

            // when
            chromosome.handleBoundaries(genes, BoundaryHandling.STICK);

            // then
            Assertions.assertEquals(List.of(3, 2), valuesOf(genes.root(0), numbers));
        }

        @Test
        public void anIntegerSkipsSeveralHeldNumbers() {
            // given: -1 is below 0, and 0 and 1 are held
            final ModelGenes genes = genes(List.of(), List.of(0, 1, -1), List.of());

            // when
            chromosome.handleBoundaries(genes, BoundaryHandling.STICK);

            // then
            Assertions.assertEquals(List.of(0, 1, 2), valuesOf(genes.root(0), numbers));
        }

        @Test
        public void aRealMovesToTheNextFreeDoubleInside() {
            // given: 1.5 is above 1, which the first element holds
            final ModelGenes genes = genes(List.of(), List.of(0, 1), List.of(1.0, 1.5));

            // when
            chromosome.handleBoundaries(genes, BoundaryHandling.STICK);

            // then
            Assertions.assertEquals(List.of(1.0, Math.nextDown(1.0)), valuesOf(genes.root(0), reals));
        }
    }
}
