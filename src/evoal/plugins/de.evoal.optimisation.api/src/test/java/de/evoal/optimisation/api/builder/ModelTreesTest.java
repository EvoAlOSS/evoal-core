package de.evoal.optimisation.api.builder;

import java.util.List;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.ETypedElement;
import org.eclipse.emf.ecore.util.EcoreUtil;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * The hash of a tree ({@link ModelTrees#hash}), which has to agree with {@link EcoreUtil#equals}. The
 *   measures are tested in {@link LimitRepairsTest}.
 */
public class ModelTreesTest {
    @Nested
    @DisplayName("given a class with a value, a list of values, children, a derived value and a reference")
    class Nodes {
        private final EReference children = reference("children", true);

        private final EAttribute derived = attribute("derived", 1);

        private final EClass node = EcoreFactory.eINSTANCE.createEClass();

        private final EReference other = reference("other", false);

        private final EAttribute value = attribute("value", 1);

        private final EAttribute values = attribute("values", ETypedElement.UNBOUNDED_MULTIPLICITY);

        @Test
        public void aDerivedValueIsIgnored() {
            // given
            final EObject first = node(1.0);
            final EObject second = node(1.0);
            second.eSet(derived, 3.0);

            // then
            assertEqualWithEqualHashes(first, second);
        }

        @Test
        public void aReferencedObjectOutsideTheTreeIsNotHashed() {
            // given: two equal objects with equal, but different targets, and a cycle
            final EObject first = node(1.0);
            final EObject second = node(1.0);
            final EObject targetOfFirst = node(2.0);
            final EObject targetOfSecond = node(2.0);
            first.eSet(other, targetOfFirst);
            second.eSet(other, targetOfSecond);
            targetOfFirst.eSet(other, first);
            targetOfSecond.eSet(other, second);

            // then
            assertEqualWithEqualHashes(first, second);
        }

        private EAttribute attribute(final String name, final int upperBound) {
            final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
            attribute.setName(name);
            attribute.setEType(EcorePackage.Literals.EDOUBLE);
            attribute.setUpperBound(upperBound);
            attribute.setUnique(false);

            return attribute;
        }

        private void assertEqualWithEqualHashes(final EObject first, final EObject second) {
            final boolean areEqual = EcoreUtil.equals(first, second);
            final int hashOfFirst = ModelTrees.hash(first);
            final int hashOfSecond = ModelTrees.hash(second);

            Assertions.assertTrue(areEqual);
            Assertions.assertEquals(hashOfFirst, hashOfSecond);
        }

        @BeforeEach
        public void createClass() {
            final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
            ePackage.getEClassifiers().add(node);
            children.setEType(node);
            children.setUpperBound(ETypedElement.UNBOUNDED_MULTIPLICITY);
            other.setEType(node);
            derived.setDerived(true);
            for(final EStructuralFeature feature : new EStructuralFeature[] {value, values, children, derived, other}) {
                node.getEStructuralFeatures().add(feature);
            }
        }

        @Test
        public void equalTreesHaveTheSameHash() {
            // given
            final EObject first = node(1.0, node(2.0), node(3.0, node(4.0)));
            final EObject second = node(1.0, node(2.0), node(3.0, node(4.0)));
            first.eSet(values, List.of(0.5, 0.25));
            second.eSet(values, List.of(0.5, 0.25));

            // then
            assertEqualWithEqualHashes(first, second);
        }

        private EObject node(final double valueOfNode, final EObject... childrenOfNode) {
            final EObject object = EcoreUtil.create(node);
            object.eSet(value, valueOfNode);
            object.eSet(children, List.of(childrenOfNode));

            return object;
        }

        private EReference reference(final String name, final boolean containment) {
            final EReference reference = EcoreFactory.eINSTANCE.createEReference();
            reference.setName(name);
            reference.setContainment(containment);

            return reference;
        }

        @Test
        public void theHashDependsOnTheValuesAndTheOrderOfTheChildren() {
            // given
            final EObject tree = node(1.0, node(2.0), node(3.0));
            final EObject otherValue = node(1.0, node(2.0), node(4.0));
            final EObject otherOrder = node(1.0, node(3.0), node(2.0));
            final EObject otherShape = node(1.0, node(2.0, node(3.0)));

            // when
            final int hash = ModelTrees.hash(tree);
            final int hashOfOtherValue = ModelTrees.hash(otherValue);
            final int hashOfOtherOrder = ModelTrees.hash(otherOrder);
            final int hashOfOtherShape = ModelTrees.hash(otherShape);

            // then
            Assertions.assertNotEquals(hash, hashOfOtherValue);
            Assertions.assertNotEquals(hash, hashOfOtherOrder);
            Assertions.assertNotEquals(hash, hashOfOtherShape);
        }

        @Test
        public void theDefaultValueCountsAsUnset() {
            // given
            final EObject unset = EcoreUtil.create(node);
            final EObject withDefault = node(0.0);

            // then
            assertEqualWithEqualHashes(unset, withDefault);
        }
    }
}
