package de.evoal.optimisation.main.fitness;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.mockito.Mockito;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.languages.v202704.base.definitions.DataDescription;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;

/**
 * The configuration of {@code 'search-space-distance'} with the search space {@code x} and the
 *   optimisation space {@code y}.
 */
public class SearchSpaceDistanceFitnessTest {
    private final EAnnotationHelper annotations = Mockito.mock(EAnnotationHelper.class);

    private final AttributeHelper attributes = Mockito.mock(AttributeHelper.class);

    private final EObject configuration = Mockito.mock(EObject.class);

    private final SearchSpaceDistanceFitness function = new SearchSpaceDistanceFitness();

    private final EObject mapping = Mockito.mock(EObject.class);

    private final Space optimisationSpace = space("Objectives", "y");

    private final Space searchSpace = space("Variables", "x");

    private final EAttribute x = (EAttribute) searchSpace.getEClass().getEStructuralFeature("x");

    private final EAttribute y = (EAttribute) optimisationSpace.getEClass().getEStructuralFeature("y");

    /**
     * Configures the targets of the given values of {@code x}.
     */
    private void configureTargets(final double... values) {
        final List<EObject> targets = new ArrayList<>();

        for(final double value : values) {
            final EObject target = Mockito.mock(EObject.class);
            Mockito.<Object>when(attributes.lookup(target, "var"))
                   .thenReturn(x);
            Mockito.<Object>when(attributes.lookup(target, "val"))
                   .thenReturn(value);
            targets.add(target);
        }

        Mockito.<Object>when(attributes.lookup(configuration, "target"))
               .thenReturn(targets);
    }

    private void inject(final String name, final Object value) throws ReflectiveOperationException {
        final Field field = SearchSpaceDistanceFitness.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(function, value);
    }

    @BeforeEach
    public void setUp() throws Exception {
        inject("annotations", annotations);
        inject("attributes", attributes);
        inject("optimisationSpace", optimisationSpace);
        inject("searchSpace", searchSpace);

        final DataDescription dataOfX = Mockito.mock(DataDescription.class);
        final DataDescription dataOfY = Mockito.mock(DataDescription.class);
        final Optional<DataDescription> descriptionOfX = Optional.of(dataOfX);
        final Optional<DataDescription> descriptionOfY = Optional.of(dataOfY);
        final Map<DataDescription, EStructuralFeature> searchFeatures = Map.of(dataOfX, x);
        final Map<DataDescription, EStructuralFeature> optimisationFeatures = Map.of(dataOfY, y);
        Mockito.when(annotations.featuresOf(searchSpace))
               .thenReturn(searchFeatures);
        Mockito.when(annotations.featuresOf(optimisationSpace))
               .thenReturn(optimisationFeatures);
        Mockito.when(annotations.dataDescriptionOf(x))
               .thenReturn(descriptionOfX);
        Mockito.when(annotations.dataDescriptionOf(y))
               .thenReturn(descriptionOfY);

        final List<EObject> mappings = List.of(mapping);
        Mockito.<Object>when(attributes.lookup(mapping, "input"))
               .thenReturn(x);
        Mockito.<Object>when(attributes.lookup(mapping, "output"))
               .thenReturn(y);
        Mockito.<Object>when(attributes.lookup(configuration, "mapping"))
               .thenReturn(mappings);
    }

    /**
     * @return A space of real data with the names.
     */
    private static Space space(final String name, final String... names) {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        eClass.setName(name);

        for(final String dataName : names) {
            final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
            attribute.setName(dataName);
            attribute.setEType(EcorePackage.Literals.EDOUBLE);
            eClass.getEStructuralFeatures().add(attribute);
        }

        final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
        ePackage.getEClassifiers().add(eClass);

        return new Space(eClass);
    }

    @Nested
    @DisplayName("given a mapped input without a target value")
    class MissingTarget {
        @BeforeEach
        public void setUp() {
            configureTargets();
        }

        @Test
        public void theConfigurationIsRejectedWithTheInput() {
            // when
            final InitializationException e = Assertions.assertThrows(InitializationException.class,
                    () -> function.init(configuration));

            // then
            final String message = e.getMessage();
            final boolean namesTheInput = message.contains("'x'");
            Assertions.assertTrue(namesTheInput, message);
        }
    }

    @Nested
    @DisplayName("given a target that names a data twice")
    class TwoTargetsOfOneData {
        @BeforeEach
        public void setUp() {
            configureTargets(1.0, 2.0);
        }

        @Test
        public void theConfigurationIsRejectedWithTheData() {
            // when
            final InitializationException e = Assertions.assertThrows(InitializationException.class,
                    () -> function.init(configuration));

            // then
            final String message = e.getMessage();
            final boolean namesTheData = message.contains("'x'");
            final boolean namesTheList = message.contains("'target'");
            Assertions.assertTrue(namesTheData, message);
            Assertions.assertTrue(namesTheList, message);
        }
    }

    @Nested
    @DisplayName("given a target value for every mapped input")
    class ValidConfiguration {
        @BeforeEach
        public void setUp() throws Exception {
            configureTargets(2.0);
            function.init(configuration);
        }

        @Test
        public void theOutputIsTheDistanceToTheTarget() {
            // given
            final TypedEObject candidate = searchSpace.newEObject();
            candidate.eSet(x, 5.0);

            // when
            final TypedEObject objectives = function.evaluate(candidate);

            // then
            final Object distance = objectives.eGet(y);
            Assertions.assertEquals(3.0, distance);
        }
    }
}
