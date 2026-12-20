package de.evoal.optimisation.api.builder;

import java.util.List;
import java.util.stream.Stream;

import lombok.NonNull;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcorePackage;

/**
 * The features of a model class that the search fills and changes, in the order of
 *   {@code getEAllStructuralFeatures}. Left out are the features whose values follow from others or
 *   are not part of the model: the reference to the container (the opposite of a containment),
 *   derived, volatile and transient features and features that cannot be changed. The classes of
 *   DL types have none of them, so their models see every feature. The builder, the value and
 *   structure operators, the checks and the memory model use these features.
 * <p>
 * A feature of the type {@code data} refers to data of the problem. It is an attribute in a class of a DL
 *   type and a reference without containment in a class of an Ecore metamodel ({@link #isData}). The
 *   {@link ModelTypes} reject one without {@code @OneOf}, so every such feature of a model has it.
 */
public final class ModelFeatures {
    private ModelFeatures() {
    }

    /**
     * @return The searched attributes of the class.
     */
    public static List<EAttribute> attributesOf(final @NonNull EClass eClass) {
        return of(eClass).stream()
                         .filter(EAttribute.class::isInstance)
                         .map(EAttribute.class::cast)
                         .toList();
    }

    /**
     * @return The searched containments of the class.
     */
    public static List<EReference> containmentsOf(final @NonNull EClass eClass) {
        return of(eClass).stream()
                         .filter(EReference.class::isInstance)
                         .map(EReference.class::cast)
                         .filter(EReference::isContainment)
                         .toList();
    }

    /**
     * @return The searched features of the class in the order in which an object gets its values: the
     *   references to data of the problem first, since the boundaries of other attributes can depend on
     *   them, then the others. Without references, this is the order of {@link #of}.
     */
    public static List<EStructuralFeature> inOrderOfValues(final @NonNull EClass eClass) {
        final List<EStructuralFeature> features = of(eClass);
        final boolean hasData = features.stream()
                                        .anyMatch(ModelFeatures::isData);
        if(!hasData) {
            return features;
        }

        final Stream<EStructuralFeature> references = features.stream()
                                                              .filter(ModelFeatures::isData);
        final Stream<EStructuralFeature> others = features.stream()
                                                          .filter(feature -> !isData(feature));

        return Stream.concat(references, others)
                     .toList();
    }

    /**
     * @return {@code true} if the feature has the type {@code data}, so its values are data of the problem
     *   and not objects of the model: an attribute of a DL type, or a reference of an Ecore class to
     *   {@code ecore::EStructuralFeature} without containment.
     */
    public static boolean isData(final @NonNull EStructuralFeature feature) {
        final boolean isContainment = feature instanceof EReference reference && reference.isContainment();

        return !isContainment && feature.getEType() == EcorePackage.Literals.ESTRUCTURAL_FEATURE;
    }

    /**
     * @return {@code true} if the search fills and changes the feature.
     */
    public static boolean isSearched(final @NonNull EStructuralFeature feature) {
        final boolean isContainer = feature instanceof EReference reference && reference.isContainer();

        return !isContainer
            && !feature.isDerived()
            && !feature.isVolatile()
            && !feature.isTransient()
            && feature.isChangeable();
    }

    /**
     * @return The searched features of the class.
     */
    public static List<EStructuralFeature> of(final @NonNull EClass eClass) {
        return eClass.getEAllStructuralFeatures()
                     .stream()
                     .filter(ModelFeatures::isSearched)
                     .toList();
    }

    /**
     * @return The searched features of the class that hold values instead of objects, i.e. the references
     *   to data of the problem, then the other attributes ({@link #inOrderOfValues}).
     */
    public static List<EStructuralFeature> valuesOf(final @NonNull EClass eClass) {
        return inOrderOfValues(eClass).stream()
                                      .filter(feature -> feature instanceof EAttribute || isData(feature))
                                      .toList();
    }
}
