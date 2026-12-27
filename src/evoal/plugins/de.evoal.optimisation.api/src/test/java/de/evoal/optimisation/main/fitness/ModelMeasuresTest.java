package de.evoal.optimisation.main.fitness;

import java.lang.reflect.Field;
import java.util.List;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.mockito.Mockito;

import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

/**
 * The size and the depth of a model candidate as objectives ({@link ModelMeasures}): the search
 *   space has the model {@code tree} of nodes and the real data {@code x}, the optimisation
 *   space the integer data {@code size}, the real data {@code depth} and the string data
 *   {@code label}.
 */
public class ModelMeasuresTest {
    private final AttributeHelper attributes = Mockito.mock(AttributeHelper.class);

    private final EClass configurationClass = configurationClass();

    private final EObject configuration = EcoreUtil.create(configurationClass);

    private final ModelMeasures function = new ModelMeasures();

    private final EClass nodeClass = nodeClass();

    private final EReference children = (EReference) nodeClass.getEStructuralFeature("children");

    private final Space optimisationSpace = optimisationSpace();

    private final Space searchSpace = searchSpace(nodeClass);

    private static EAttribute attribute(final EClass owner, final String name, final EClassifier type) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(type);
        owner.getEStructuralFeatures().add(attribute);

        return attribute;
    }

    /**
     * @return The class of a {@code 'model-measures'} configuration with the attributes
     *   {@code model}, {@code size} and {@code depth}.
     */
    private static EClass configurationClass() {
        final EClass eClass = newClass("model-measures");
        final EClassifier type = EcorePackage.Literals.ESTRING;
        attribute(eClass, "model", type);
        attribute(eClass, "size", type);
        attribute(eClass, "depth", type);

        return eClass;
    }

    /**
     * Names the data of an attribute of the configuration, as {@code data 'name'} in the OL file.
     *   The required {@code model} is read by a lookup, the optional {@code size} and
     *   {@code depth} by an optional lookup.
     */
    private void configure(final String attribute, final Space space, final String data) {
        final EStructuralFeature configured = configurationClass.getEStructuralFeature(attribute);
        configuration.eSet(configured, data);

        final EStructuralFeature feature = space.find(data)
                                                .orElseThrow();
        if("model".equals(attribute)) {
            Mockito.<Object>when(attributes.lookup(configuration, attribute))
                   .thenReturn(feature);
        } else {
            Mockito.<Object>when(attributes.lookupOptional(configuration, attribute))
                   .thenReturn(feature);
        }
    }

    /**
     * Evaluates a candidate whose model is the tree of the root.
     */
    private TypedEObject evaluate(final EObject root) {
        final TypedEObject candidate = searchSpace.newEObject();
        final EStructuralFeature tree = searchSpace.find("tree")
                                                   .orElseThrow();
        candidate.eSet(tree, root);

        return function.evaluate(candidate);
    }

    private void inject(final String name, final Object value) throws ReflectiveOperationException {
        final Field field = ModelMeasures.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(function, value);
    }

    private static EClass newClass(final String name) {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        eClass.setName(name);

        final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
        ePackage.setName(name);
        ePackage.getEClassifiers().add(eClass);

        return eClass;
    }

    /**
     * @return A new node that contains the given nodes.
     */
    @SuppressWarnings("unchecked")
    private EObject node(final EObject... contents) {
        final EObject node = EcoreUtil.create(nodeClass);
        final List<EObject> nodeChildren = (List<EObject>) node.eGet(children);
        final List<EObject> given = List.of(contents);
        nodeChildren.addAll(given);

        return node;
    }

    /**
     * @return The class {@code Node} with the containment {@code children}.
     */
    private static EClass nodeClass() {
        final EClass eClass = newClass("Node");

        final EReference reference = EcoreFactory.eINSTANCE.createEReference();
        reference.setName("children");
        reference.setEType(eClass);
        reference.setContainment(true);
        reference.setUpperBound(-1);
        eClass.getEStructuralFeatures().add(reference);

        return eClass;
    }

    private static Space optimisationSpace() {
        final EClass eClass = newClass("Objectives");
        final EClassifier integerType = EcorePackage.Literals.EINT;
        final EClassifier realType = EcorePackage.Literals.EDOUBLE;
        final EClassifier stringType = EcorePackage.Literals.ESTRING;
        attribute(eClass, "size", integerType);
        attribute(eClass, "depth", realType);
        attribute(eClass, "label", stringType);

        return new Space(eClass);
    }

    private static Space searchSpace(final EClass nodeClass) {
        final EClass eClass = newClass("Variables");

        final EReference tree = EcoreFactory.eINSTANCE.createEReference();
        tree.setName("tree");
        tree.setEType(nodeClass);
        tree.setContainment(true);
        eClass.getEStructuralFeatures().add(tree);

        final EClassifier realType = EcorePackage.Literals.EDOUBLE;
        attribute(eClass, "x", realType);

        return new Space(eClass);
    }

    @BeforeEach
    public void setUp() throws ReflectiveOperationException {
        inject("attributes", attributes);
        inject("optimisationSpace", optimisationSpace);
        inject("searchSpace", searchSpace);
    }

    @Nested
    @DisplayName("given a size and a depth objective")
    class SizeAndDepth {
        @Test
        public void aSingleObjectHasSizeOneAndDepthZero() {
            // given
            final EObject root = node();

            // when
            final TypedEObject result = evaluate(root);

            // then
            final EStructuralFeature size = optimisationSpace.find("size")
                                                             .orElseThrow();
            final EStructuralFeature depth = optimisationSpace.find("depth")
                                                              .orElseThrow();
            final Object sizeValue = result.eGet(size);
            final Object depthValue = result.eGet(depth);
            Assertions.assertEquals(1, sizeValue);
            Assertions.assertEquals(0.0, depthValue);
        }

        @BeforeEach
        public void setUp() {
            configure("model", searchSpace, "tree");
            configure("size", optimisationSpace, "size");
            configure("depth", optimisationSpace, "depth");
            function.init(configuration);
        }

        @Test
        public void theFunctionIsThreadSafe() {
            // when
            final boolean threadSafe = function.isThreadSafe();

            // then
            Assertions.assertTrue(threadSafe);
        }

        @Test
        public void theSizeCountsTheObjectsAndTheDepthIsTheDepthOfTheDeepestObject() {
            // given
            final EObject grandchild = node();
            final EObject deepChild = node(grandchild);
            final EObject leaf = node();
            final EObject root = node(leaf, deepChild);

            // when
            final TypedEObject result = evaluate(root);

            // then
            final EStructuralFeature size = optimisationSpace.find("size")
                                                             .orElseThrow();
            final EStructuralFeature depth = optimisationSpace.find("depth")
                                                              .orElseThrow();
            final Object sizeValue = result.eGet(size);
            final Object depthValue = result.eGet(depth);
            Assertions.assertEquals(4, sizeValue);
            Assertions.assertEquals(2.0, depthValue);
        }
    }

    @Nested
    @DisplayName("given only a size objective")
    class OnlySize {
        @BeforeEach
        public void setUp() {
            configure("model", searchSpace, "tree");
            configure("size", optimisationSpace, "size");
            function.init(configuration);
        }

        @Test
        public void theDepthIsNotComputed() {
            // given
            final EObject child = node();
            final EObject root = node(child);

            // when
            final TypedEObject result = evaluate(root);

            // then
            final EStructuralFeature size = optimisationSpace.find("size")
                                                             .orElseThrow();
            final EStructuralFeature depth = optimisationSpace.find("depth")
                                                              .orElseThrow();
            final Object sizeValue = result.eGet(size);
            final boolean depthIsSet = result.eIsSet(depth);
            Assertions.assertEquals(2, sizeValue);
            Assertions.assertFalse(depthIsSet);
        }
    }

    @Nested
    @DisplayName("given a configuration that does not fit the spaces")
    class InvalidConfiguration {
        @Test
        public void aConfigurationWithoutObjectivesIsRejected() {
            // given
            configure("model", searchSpace, "tree");

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> function.init(configuration));

            // then
            final String message = e.getMessage();
            Assertions.assertEquals("'model-measures' needs a 'size' or a 'depth' objective.", message);
        }

        @Test
        public void aModelThatIsNotStructuredDataIsRejected() {
            // given
            configure("model", searchSpace, "x");
            configure("size", optimisationSpace, "size");

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> function.init(configuration));

            // then
            final String message = e.getMessage();
            Assertions.assertEquals("The 'model' of 'model-measures' has to be structured search data, but 'x' is not.",
                                    message);
        }

        @Test
        public void anObjectiveOfSearchDataIsRejected() {
            // given
            configure("model", searchSpace, "tree");
            configure("size", searchSpace, "x");

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> function.init(configuration));

            // then
            final String message = e.getMessage();
            Assertions.assertEquals("The 'size' of 'model-measures' has to be optimisation data, but 'x' is not.",
                                    message);
        }

        @Test
        public void anObjectiveThatIsNotNumericIsRejected() {
            // given
            configure("model", searchSpace, "tree");
            configure("depth", optimisationSpace, "label");

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                    () -> function.init(configuration));

            // then
            final String message = e.getMessage();
            Assertions.assertEquals("The 'depth' of 'model-measures' has to be numeric data, but 'label' is EString.",
                                    message);
        }
    }
}
