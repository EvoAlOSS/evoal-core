package de.evoal.core.api.dynamic;

import java.util.List;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.util.EcoreUtil;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

public class ConfigurationPathTest {
    @Nested
    @DisplayName("given an algorithm whose problem holds a mixed function with two parts")
    public class GivenANestedConfiguration {
        private final EClass configuration = newConfigurationClass();

        private final EReference algorithm = containment("algorithm", false);

        private final EReference problem = containment("problem", false);

        private final EReference parts = containment("parts", true);

        private final EObject root = EcoreUtil.create(configuration);

        private final EObject algorithmObject = EcoreUtil.create(configuration);

        private final EObject problemObject = EcoreUtil.create(configuration);

        private final EObject firstPart = EcoreUtil.create(configuration);

        private final EObject secondPart = EcoreUtil.create(configuration);

        @SuppressWarnings("unchecked")
        GivenANestedConfiguration() {
            root.eSet(algorithm, algorithmObject);
            algorithmObject.eSet(problem, problemObject);
            final List<EObject> list = (List<EObject>) problemObject.eGet(parts);
            list.add(firstPart);
            list.add(secondPart);
        }

        /**
         * @return A class in a package, so that it can be instantiated.
         */
        private static EClass newConfigurationClass() {
            final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
            ePackage.setName("paths");
            ePackage.setNsURI("urn:test:paths");

            final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
            eClass.setName("Configuration");
            ePackage.getEClassifiers().add(eClass);

            return eClass;
        }

        private EReference containment(final String name, final boolean isMany) {
            final EReference reference = EcoreFactory.eINSTANCE.createEReference();
            reference.setName(name);
            reference.setEType(configuration);
            reference.setContainment(true);
            if(isMany) {
                reference.setUpperBound(-1);
            }
            configuration.getEStructuralFeatures().add(reference);

            return reference;
        }

        @Test
        public void thePathOfTheRootIsTheSeparator() {
            // when
            final String path = ConfigurationPath.of(root);

            // then
            Assertions.assertEquals("/", path);
        }

        @Test
        public void thePathOfASingleValuedChildNamesTheFeatures() {
            // when
            final String path = ConfigurationPath.of(problemObject);

            // then
            Assertions.assertEquals("/algorithm/problem", path);
        }

        @Test
        public void thePathsOfTheListedPartsHoldTheIndices() {
            // when
            final String first = ConfigurationPath.of(firstPart);
            final String second = ConfigurationPath.of(secondPart);

            // then
            Assertions.assertEquals("/algorithm/problem/parts[0]", first);
            Assertions.assertEquals("/algorithm/problem/parts[1]", second);
        }
    }
}
