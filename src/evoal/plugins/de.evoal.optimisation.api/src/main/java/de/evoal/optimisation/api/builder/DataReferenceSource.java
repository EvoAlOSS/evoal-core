package de.evoal.optimisation.api.builder;

import java.util.List;
import java.util.Optional;
import java.util.SequencedMap;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.ecore.info.FeatureBoundaries.Boundaries;

/**
 * What the random builder needs to know about the features of a model that refer to data of the
 *   problem ({@code @OneOf}) and about the numbers whose boundaries come from such data
 *   ({@code @WithinBoundariesOf}). {@link ValueDrawer} draws the values of both from it. The classes of
 *   DL types and of Ecore metamodels answer it from their annotations and the data of the problem of
 *   the run ({@code DataReferences} in {@code api.models}).
 */
public interface DataReferenceSource {
    /**
     * @param object An object of a model, with a value for the reference that the attribute names.
     * @param attribute A dependent attribute ({@link #isDependent}) of its class.
     * @return The boundaries of the attribute in the object: those of the data and of the attribute, the
     *   tighter one on each side. Both are inclusive, and of an integer attribute whole numbers in the
     *   range of int.
     * @throws IllegalStateException with the reason if the data gives no boundaries.
     */
    Boundaries boundariesOf(EObject object, EAttribute attribute);

    /**
     * @param attribute A dependent attribute ({@link #isDependent}) of a class.
     * @return Every data that the attribute can take its boundaries from, with the boundaries that
     *   {@link #boundariesOf} gives in an object with that data, in their order: the data that the reference of
     *   the same class can take, or the single data that the annotation names.
     * @throws IllegalStateException with the reason if the problem does not give the data or a data gives no
     *   boundaries.
     */
    SequencedMap<EStructuralFeature, Boundaries> boundariesByData(EAttribute attribute);

    /**
     * @param reference A reference ({@link #isReference}).
     * @return The data that the reference can take, in their order.
     * @throws IllegalStateException with the reason if there is none.
     */
    List<EStructuralFeature> dataOf(EStructuralFeature reference);

    /**
     * @param eClass The class of an object.
     * @param reference A reference of the class.
     * @return The attributes of the class whose boundaries come from the data that the reference takes, in
     *   their order.
     */
    List<EAttribute> dependentsOf(EClass eClass, EStructuralFeature reference);

    /**
     * @param feature A feature of a model class.
     * @return {@code true} if the boundaries of the feature come from data of the problem.
     */
    boolean isDependent(EStructuralFeature feature);

    /**
     * @param feature A feature of a model class.
     * @return {@code true} if the feature is single-valued and refers to one of the data of the problem.
     */
    boolean isReference(EStructuralFeature feature);

    /**
     * @param feature A feature of a model class.
     * @param subject The feature as the message names it, e.g. {@code 'comparison.signal'}.
     * @return Why the reference or the dependent attribute cannot get a value, or that a feature of another
     *   kind must not have the annotation. Empty for a feature without annotation and for an attribute of a DL
     *   type, which {@code evoal-lang} checks.
     */
    Optional<String> problemOf(EStructuralFeature feature, String subject);
}
