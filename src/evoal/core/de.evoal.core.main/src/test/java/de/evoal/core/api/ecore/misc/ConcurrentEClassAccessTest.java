package de.evoal.core.api.ecore.misc;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.util.EcoreUtil;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.evoal.languages.v202704.base.definitions.ClassDefinition;
import de.evoal.languages.v202704.base.definitions.DefinitionsFactory;
import de.evoal.languages.v202704.dl.DefinitionModule;
import de.evoal.languages.v202704.dl.DlFactory;

import de.evoal.core.api.dynamic.DynamicEClassProvider;

public class ConcurrentEClassAccessTest {
    /**
     * @return A new class with 50 double attributes {@code f0}, ..., {@code f49}.
     */
    private static EClass createClass() {
        final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
        ePackage.setName("test");
        ePackage.setNsURI("urn:test:concurrent-access");
        ePackage.setNsPrefix("test");

        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        eClass.setName("Point");
        ePackage.getEClassifiers().add(eClass);

        for(int i = 0; i < 50; ++i) {
            final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
            attribute.setName("f" + i);
            attribute.setEType(EcorePackage.eINSTANCE.getEDouble());
            eClass.getEStructuralFeatures().add(attribute);
        }

        return eClass;
    }

    @Test
    public void preparedClassesCanBeUsedConcurrently() throws Exception {
        final ExecutorService executor = Executors.newFixedThreadPool(8);

        try {
            for(int round = 0; round < 20; ++round) {
                // given
                final EClass eClass = createClass();
                ConcurrentEClassAccess.prepare(eClass);

                // when
                final List<Future<Double>> results = new ArrayList<>();
                for(int task = 0; task < 32; ++task) {
                    final double value = task;
                    results.add(executor.submit(() -> {
                        final EObject object = EcoreUtil.create(eClass);
                        for(final EStructuralFeature feature : eClass.getEAllStructuralFeatures()) {
                            object.eSet(eClass.getEStructuralFeature(feature.getName()), value);
                        }
                        return (Double) object.eGet(eClass.getEStructuralFeature("f49"));
                    }));
                }

                // then
                for(int task = 0; task < results.size(); ++task) {
                    Assertions.assertEquals(task, results.get(task).get());
                }
            }
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    public void abstractClassesArePreparedWithoutInstances() {
        final EClass eClass = createClass();
        eClass.setAbstract(true);

        Assertions.assertDoesNotThrow(() -> ConcurrentEClassAccess.prepare(eClass));
    }

    @Nested
    @DisplayName("given a class that contains an abstract type with two subclasses in a sub-package")
    public class GivenANestedModel {
        private final EClass shape = newClass("Shape", true);

        private final EClass circle = newClass("Circle", false);

        private final EClass square = newClass("Square", false);

        private final EClass drawing = newClass("Drawing", false);

        GivenANestedModel() {
            final EPackage root = newPackage("root");
            final EPackage shapes = newPackage("shapes");
            root.getESubpackages().add(shapes);

            root.getEClassifiers().add(drawing);
            shapes.getEClassifiers().add(shape);
            shapes.getEClassifiers().add(circle);
            shapes.getEClassifiers().add(square);

            circle.getESuperTypes().add(shape);
            square.getESuperTypes().add(shape);
            addAttribute(circle, "radius");
            addAttribute(square, "side");

            final EReference shapesOfDrawing = EcoreFactory.eINSTANCE.createEReference();
            shapesOfDrawing.setName("shapes");
            shapesOfDrawing.setEType(shape);
            shapesOfDrawing.setContainment(true);
            shapesOfDrawing.setUpperBound(-1);
            drawing.getEStructuralFeatures().add(shapesOfDrawing);
        }

        @Test
        public void theContainedClassesAreTheTypeAndItsSubclasses() {
            // when
            final Set<EClass> contained = ConcurrentEClassAccess.containedClassesOf(drawing)
                                                                .collect(Collectors.toSet());

            // then
            Assertions.assertEquals(Set.of(shape, circle, square), contained);
        }

        @Test
        public void drawingsBuiltByThreadsAfterThePreparationAreComplete() throws Exception {
            // given
            ConcurrentEClassAccess.prepare(drawing);
            final ExecutorService executor = Executors.newFixedThreadPool(8);

            try {
                // when
                final List<Future<Integer>> results = new ArrayList<>();
                for(int task = 0; task < 32; ++task) {
                    results.add(executor.submit(this::buildDrawing));
                }

                // then
                for(final Future<Integer> result : results) {
                    Assertions.assertEquals(2, result.get());
                }
            } finally {
                executor.shutdownNow();
            }
        }

        /**
         * @return The number of shapes of a new drawing with a circle and a square.
         */
        @SuppressWarnings("unchecked")
        private int buildDrawing() {
            final EObject drawingObject = EcoreUtil.create(drawing);
            final EObject circleObject = EcoreUtil.create(circle);
            final EObject squareObject = EcoreUtil.create(square);
            final EStructuralFeature radius = circle.getEStructuralFeature("radius");
            final EStructuralFeature side = square.getEStructuralFeature("side");
            circleObject.eSet(radius, 1.0);
            squareObject.eSet(side, 2.0);

            final EStructuralFeature shapesOfDrawing = drawing.getEStructuralFeature("shapes");
            final List<EObject> shapes = (List<EObject>) drawingObject.eGet(shapesOfDrawing);
            shapes.add(circleObject);
            shapes.add(squareObject);

            return shapes.size();
        }

        private static EClass newClass(final String name, final boolean isAbstract) {
            final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
            eClass.setName(name);
            eClass.setAbstract(isAbstract);

            return eClass;
        }

        private static EPackage newPackage(final String name) {
            final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
            ePackage.setName(name);
            ePackage.setNsURI("urn:test:concurrent-access:" + name);
            ePackage.setNsPrefix(name);

            return ePackage;
        }

        private static void addAttribute(final EClass eClass, final String name) {
            final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
            attribute.setName(name);
            attribute.setEType(EcorePackage.eINSTANCE.getEDouble());
            eClass.getEStructuralFeatures().add(attribute);
        }
    }

    @Nested
    @DisplayName("given a DL type whose subtypes lie in another module of the same resource set")
    public class GivenDlSubtypesInAnotherModule {
        private final DynamicEClassProvider provider = new DynamicEClassProvider();

        private final ClassDefinition node = typeIn("library.gp", "node", null);

        private final ClassDefinition variable = typeIn("example", "x", node);

        private final ClassDefinition constant = typeIn("example", "c", node);

        private final EClass holder = EcoreFactory.eINSTANCE.createEClass();

        GivenDlSubtypesInAnotherModule() {
            node.setAbstract(true);
            final ResourceSet resourceSet = new ResourceSetImpl();
            final Resource library = new ResourceImpl(URI.createURI("library.dl"));
            final Resource example = new ResourceImpl(URI.createURI("example.dl"));
            resourceSet.getResources().add(library);
            resourceSet.getResources().add(example);
            library.getContents().add(node.eContainer());
            example.getContents().add(variable.eContainer());
            example.getContents().add(constant.eContainer());

            final EReference root = EcoreFactory.eINSTANCE.createEReference();
            root.setName("root");
            final EClass nodeClass = provider.toEClass(node);
            root.setEType(nodeClass);
            root.setContainment(true);
            holder.setName("holder");
            holder.getEStructuralFeatures().add(root);
        }

        @Test
        public void theCreatedClassesOfTheSubtypesAreContainedClasses() {
            // given
            final EClass nodeClass = provider.toEClass(node);
            final EClass variableClass = provider.toEClass(variable);

            // when
            final Set<EClass> contained = ConcurrentEClassAccess.containedClassesOf(holder)
                                                                .collect(Collectors.toSet());

            // then: the class of 'c' was not created, so there is nothing to prepare
            Assertions.assertEquals(Set.of(nodeClass, variableClass), contained);
        }

        /**
         * @return A type {@code name} in a new module {@code module}, with the given super type.
         */
        private static ClassDefinition typeIn(final String module, final String name, final ClassDefinition superType) {
            final DefinitionModule definitions = DlFactory.eINSTANCE.createDefinitionModule();
            definitions.setName(module);
            final ClassDefinition type = DefinitionsFactory.eINSTANCE.createClassDefinition();
            type.setName(name);
            type.setSuperType(superType);
            definitions.getTypes().add(type);

            return type;
        }
    }
}
