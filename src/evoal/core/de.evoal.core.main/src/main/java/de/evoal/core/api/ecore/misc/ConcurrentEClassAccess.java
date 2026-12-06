package de.evoal.core.api.ecore.misc;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Stream;

import lombok.NonNull;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;

import de.evoal.core.api.dynamic.DynamicEClassProvider;

/**
 * Prepares {@link EClass}es for the use by several threads.
 * <p>
 * EMF builds several caches of a class lazily and without synchronisation, e.g., the list
 *   of all features, the feature ids, the map from names to features and the setting
 *   delegates of the features. If several threads use a class for the first time at once,
 *   they build these caches concurrently. {@link #prepare(EClass)} builds them on the calling
 *   thread for the class and every class that its instances can contain; afterwards, creating
 *   instances of these classes and reading and writing their features only reads the caches.
 *   Threads that are started (or receive tasks) after the preparation see the caches.
 */
public final class ConcurrentEClassAccess {
    private ConcurrentEClassAccess() {
    }

    /**
     * Builds the lazily created caches of the class, of its features and of every class that
     *   an instance of it can contain, transitively: the type of each containment, its
     *   non-abstract subclasses in the package tree of the type and, for a DL type, the created
     *   classes of its concrete DL subtypes in the modules loaded with it, e.g. the nodes of a GP
     *   example that extend the nodes of the GP library.
     *
     * @param eClass The class to prepare.
     */
    public static void prepare(final @NonNull EClass eClass) {
        final Set<EClass> prepared = new HashSet<>();
        final Deque<EClass> pending = new ArrayDeque<>();
        pending.add(eClass);

        while(!pending.isEmpty()) {
            final EClass next = pending.poll();
            if(prepared.add(next)) {
                prepareClass(next);
                containedClassesOf(next).forEach(pending::add);
            }
        }
    }

    /**
     * @return The classes whose instances an instance of the class can contain directly.
     */
    static Stream<EClass> containedClassesOf(final EClass eClass) {
        return eClass.getEAllContainments()
                     .stream()
                     .map(EReference::getEReferenceType)
                     .flatMap(ConcurrentEClassAccess::withSubclasses);
    }

    /**
     * @return The type, its existing non-abstract subclasses in the package tree of the type and
     *   the created classes of its DL subtypes in other modules. The classes of Ecore itself are
     *   left out.
     */
    private static Stream<EClass> withSubclasses(final EClass type) {
        final EPackage typePackage = type.getEPackage();
        final boolean isEcore = typePackage == null || typePackage == EcorePackage.eINSTANCE;
        if(isEcore) {
            return Stream.empty();
        }

        final Stream<EClass> subclasses = packageTreeOf(typePackage).flatMap(p -> p.getEClassifiers().stream())
                                                                     .filter(EClass.class::isInstance)
                                                                     .map(EClass.class::cast)
                                                                     .filter(c -> !c.isAbstract() && !c.isInterface())
                                                                     .filter(type::isSuperTypeOf);

        final Stream<EClass> otherModules = DynamicEClassProvider.createdSubclassesOf(type).stream();
        final Stream<EClass> withOwnSubclasses = Stream.concat(Stream.of(type), subclasses);

        return Stream.concat(withOwnSubclasses, otherModules);
    }

    /**
     * @return The root package of the package and all packages below the root.
     */
    private static Stream<EPackage> packageTreeOf(final EPackage ePackage) {
        final EPackage root = Stream.iterate(ePackage, p -> p != null, EPackage::getESuperPackage)
                                    .reduce((child, parent) -> parent)
                                    .orElse(ePackage);

        return withSubpackages(root);
    }

    private static Stream<EPackage> withSubpackages(final EPackage ePackage) {
        final Stream<EPackage> below = ePackage.getESubpackages()
                                               .stream()
                                               .flatMap(ConcurrentEClassAccess::withSubpackages);

        return Stream.concat(Stream.of(ePackage), below);
    }

    /**
     * Builds the lazily created caches of the class and its features.
     */
    private static void prepareClass(final EClass eClass) {
        eClass.getEAllSuperTypes();
        eClass.getEAllGenericSuperTypes();
        eClass.getEAllAttributes();
        eClass.getEAllReferences();
        eClass.getEAllContainments();
        eClass.getEAllOperations();
        eClass.getFeatureCount();
        eClass.getOperationCount();

        for(final EStructuralFeature feature : eClass.getEAllStructuralFeatures()) {
            eClass.getFeatureID(feature);
            eClass.getEStructuralFeature(feature.getName());
            feature.getDefaultValue();
            feature.isMany();
            feature.getEType();
            ((EStructuralFeature.Internal)feature).getSettingDelegate();
        }

        if(eClass.isAbstract() || eClass.isInterface()) {
            return;
        }

        // reading and writing every feature of an instance builds the remaining caches
        final EObject instance = EcoreUtil.create(eClass);
        for(final EStructuralFeature feature : eClass.getEAllStructuralFeatures()) {
            final Object value = instance.eGet(feature);

            if(feature.isChangeable() && !feature.isMany()) {
                instance.eSet(feature, value);
            }
            instance.eIsSet(feature);
        }
    }
}
