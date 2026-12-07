package de.evoal.optimisation.main.constraints;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;

import de.evoal.optimisation.api.constraints.Constraints;
import de.evoal.optimisation.api.constraints.TestConstraints;

/**
 * The {@link ConstraintGroupCheck}: the groups an algorithm configuration names and their
 *   check against the groups of the DDL.
 */
public class ConstraintGroupCheckTest {
    private static final EcoreFactory ECORE = EcoreFactory.eINSTANCE;

    /**
     * An algorithm type with a single and a list reference to handlings, both not containment
     *   (like the configurations of EvoAl).
     */
    private final EClass algorithm = ECORE.createEClass();

    /**
     * A handling type with a {@code group} attribute.
     */
    private final EClass handling = ECORE.createEClass();

    private final EReference list = ECORE.createEReference();

    private final EReference single = ECORE.createEReference();

    {
        final EAttribute group = ECORE.createEAttribute();
        group.setName("group");
        group.setEType(EcorePackage.Literals.ESTRING);
        handling.setName("handling");
        handling.getEStructuralFeatures().add(group);

        single.setName("comparator");
        single.setEType(handling);
        list.setName("fitness-pipeline");
        list.setEType(handling);
        list.setUpperBound(-1);
        algorithm.setName("algorithm");
        final List<EReference> references = List.of(single, list);
        algorithm.getEStructuralFeatures().addAll(references);

        final EPackage ePackage = ECORE.createEPackage();
        final List<EClass> classes = List.of(handling, algorithm);
        ePackage.getEClassifiers().addAll(classes);
    }

    private EObject handlingOf(final String group) {
        final EObject instance = EcoreUtil.create(handling);
        final EStructuralFeature groupFeature = handling.getEStructuralFeature("group");
        instance.eSet(groupFeature, group);

        return instance;
    }

    @Nested
    @DisplayName("given an algorithm with handlings of the groups 'a', 'b' and 'a'")
    class Handlings {
        @Test
        @SuppressWarnings("unchecked")
        public void theGroupsOfAllHandlingsAreCollectedOnce() {
            // given
            final EObject configuration = EcoreUtil.create(algorithm);
            final EObject singleHandling = handlingOf("a");
            final EObject firstListHandling = handlingOf("b");
            final EObject secondListHandling = handlingOf("a");
            final List<EObject> listHandlings = List.of(firstListHandling, secondListHandling);
            configuration.eSet(single, singleHandling);
            ((List<EObject>) configuration.eGet(list)).addAll(listHandlings);

            // when
            final Set<String> groups = ConstraintGroupCheck.handledGroups(configuration);

            // then
            final List<String> groupList = List.copyOf(groups);
            final List<String> expected = List.of("a", "b");
            Assertions.assertEquals(expected, groupList);
        }
    }

    @Nested
    @DisplayName("given the DDL groups 'strict' and 'vague'")
    class Groups {
        private final Constraints constraints = TestConstraints.constraints("strict", "vague");

        @Test
        public void anUndeclaredGroupIsRejected() {
            // given
            final Set<String> handled = Set.of("strict", "typo");

            // when
            final Executable check = () -> ConstraintGroupCheck.check(constraints, handled);

            // then
            Assertions.assertThrows(IllegalArgumentException.class, check);
        }

        @Test
        public void anUnhandledGroupIsOnlyAWarning() {
            // given
            final Set<String> handled = Set.of("strict");

            // when
            final Executable check = () -> ConstraintGroupCheck.check(constraints, handled);

            // then
            Assertions.assertDoesNotThrow(check);
        }

        @Test
        public void handlingAllGroupsIsAccepted() {
            // given
            final Set<String> handled = Set.of("strict", "vague");

            // when
            final Executable check = () -> ConstraintGroupCheck.check(constraints, handled);

            // then
            Assertions.assertDoesNotThrow(check);
        }
    }
}
