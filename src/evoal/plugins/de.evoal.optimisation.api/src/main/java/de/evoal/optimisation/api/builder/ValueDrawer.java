package de.evoal.optimisation.api.builder;

import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;

import lombok.NonNull;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.core.api.ecore.misc.EClassifierHelper;

/**
 * Draws a random value for an attribute: a real number uniformly within its boundaries, an
 *   integer uniformly among the integers within its boundaries, a boolean and an enum literal
 *   uniformly. A side without boundary uses the range of the attribute's type. A string attribute
 *   marked with {@code @AttributeName} gets one of the names of the run (an
 *   {@link AttributeNameSource}, {@code AttributeNames} of {@code api.models} in a run) drawn
 *   uniformly, and a single name without a random number. So with one name the builder (the
 *   random population, subtree mutation and the repairs) draws the same random numbers as for a
 *   type without attributes. An operator that draws per attribute does not: e.g.
 *   {@code 'random-reset-mutation'} draws a random number per gene, and a marked attribute is
 *   a gene also with one name. Without the names of a run every string attribute stays
 *   undrawable.
 * <p>
 * In a model, a feature marked with {@code @OneOf} gets one of the data of the problem
 *   ({@link DataReferenceSource}, {@code DataReferences} of {@code api.models} in a run) like a name: a
 *   single one without a random number. A number marked with {@code @WithinBoundariesOf} is drawn within
 *   the boundaries of its object ({@link #boundariesOf}), so a model draws with the object.
 * <p>
 * The draws of all other values are the ones the random population made for tabular search spaces
 *   before models were supported, so the same seed gives the same tabular candidates.
 */
public final class ValueDrawer {
    /**
     * The boundaries of the numeric attributes.
     */
    private final FeatureBoundaries boundaries;

    /**
     * The names that the marked attributes can take, {@code null} without names.
     */
    private final AttributeNameSource names;

    /**
     * The data of the problem that models refer to, {@code null} without data.
     */
    private final DataReferenceSource references;

    /**
     * Creates a drawer without names and data: a marked attribute cannot be drawn.
     *
     * @param boundaries The boundaries of the numeric attributes.
     */
    public ValueDrawer(final @NonNull FeatureBoundaries boundaries) {
        this(boundaries, null, null);
    }

    /**
     * @param boundaries The boundaries of the numeric attributes.
     * @param names The names that the marked string attributes can take in the run.
     */
    public ValueDrawer(final @NonNull FeatureBoundaries boundaries, final @NonNull AttributeNameSource names) {
        this(boundaries, names, null);
    }

    /**
     * @param boundaries The boundaries of the numeric attributes.
     * @param names The names that the marked string attributes can take in the run, {@code null} for none.
     * @param references The data of the problem that models refer to, {@code null} for none.
     */
    public ValueDrawer(final @NonNull FeatureBoundaries boundaries, final AttributeNameSource names,
                       final DataReferenceSource references) {
        this.boundaries = boundaries;
        this.names = names;
        this.references = references;
    }

    /**
     * @param object An object of a model. Its references to data have values.
     * @param attribute A numeric attribute of its class.
     * @return The boundaries of the attribute in the object: for an attribute marked with
     *   {@code @WithinBoundariesOf} those of {@link DataReferenceSource#boundariesOf}, for every other
     *   attribute its own, which are the same in all objects.
     */
    public FeatureBoundaries.Boundaries boundariesOf(final @NonNull EObject object,
                                                     final @NonNull EStructuralFeature attribute) {
        if(isDependent(attribute)) {
            return references.boundariesOf(object, (EAttribute) attribute);
        }

        return boundaries.get(attribute);
    }

    /**
     * @param feature A feature.
     * @return The data of the problem that the feature can refer to, in their order, empty for a feature
     *   that refers to no data or has a problem ({@link #problemOf}).
     */
    public List<EStructuralFeature> dataOf(final @NonNull EStructuralFeature feature) {
        if(!isReference(feature) || problemOf(feature).isPresent()) {
            return List.of();
        }

        return references.dataOf(feature);
    }

    /**
     * @param eClass The class of an object.
     * @param reference A feature of the class that refers to data.
     * @return The attributes whose boundaries follow the data that the feature refers to.
     */
    public List<EAttribute> dependentsOf(final @NonNull EClass eClass, final @NonNull EStructuralFeature reference) {
        return references == null ? List.of() : references.dependentsOf(eClass, reference);
    }

    /**
     * Draws a value for the attribute, e.g. of tabular data. The attribute has to pass {@link #problemOf}.
     *   The boundaries of data of the problem do not apply, since they need an object of a model.
     *
     * @param attribute The attribute.
     * @param randomness The source of the random numbers.
     * @return The value, of the Java type of the attribute.
     */
    public Object draw(final @NonNull EAttribute attribute, final @NonNull RandomGenerator randomness) {
        if(isName(attribute)) {
            return drawName(attribute, randomness);
        }

        final EClassifier type = attribute.getEType();

        if(EClassifierHelper.isBoolean(type)) {
            return randomness.nextBoolean();
        }

        if(type instanceof EEnum eEnum) {
            return drawLiteral(eEnum, randomness);
        }

        final FeatureBoundaries.Boundaries bounds = boundaries.get(attribute);

        return drawNumber(type, bounds, randomness);
    }

    /**
     * Draws a value for a feature of an object of a model. The feature has to pass {@link #problemOf}, and
     *   the references of the object to data have values if the boundaries of the feature follow them.
     *
     * @param object The object.
     * @param feature A feature of its class that holds values ({@link ModelFeatures#valuesOf}).
     * @param randomness The source of the random numbers.
     * @return The value, of the Java type of the feature.
     */
    public Object draw(final @NonNull EObject object,
                       final @NonNull EStructuralFeature feature,
                       final @NonNull RandomGenerator randomness) {
        if(isReference(feature)) {
            final List<EStructuralFeature> data = references.dataOf(feature);

            return drawOne(data, randomness);
        }

        final EAttribute attribute = (EAttribute) feature;
        if(!isDependent(attribute)) {
            return draw(attribute, randomness);
        }

        final EClassifier type = attribute.getEType();
        final FeatureBoundaries.Boundaries bounds = references.boundariesOf(object, attribute);
        final Object value = drawNumber(type, bounds, randomness);
        if(!(value instanceof Double real)) {
            return value;
        }

        // rounding of the interpolation may leave the value an ulp outside
        final double lower = bounds.lower().doubleValue();
        final double upper = bounds.upper().doubleValue();

        return Math.clamp(real, lower, upper);
    }

    private static Object drawLiteral(final EEnum eEnum, final RandomGenerator randomness) {
        final List<EEnumLiteral> literals = eEnum.getELiterals();
        final int numberOfLiterals = literals.size();
        final int index = randomness.nextInt(numberOfLiterals);

        return literals.get(index)
                       .getInstance();
    }

    /**
     * @return A name drawn uniformly, a single name without a random number.
     */
    private Object drawName(final EAttribute attribute, final RandomGenerator randomness) {
        final List<String> attributeNames = names.namesOf(attribute);

        return drawOne(attributeNames, randomness);
    }

    /**
     * @param type The type of a number, int or double.
     * @return A number drawn uniformly within the boundaries.
     */
    private static Object drawNumber(final EClassifier type, final FeatureBoundaries.Boundaries bounds,
                                     final RandomGenerator randomness) {
        if(EClassifierHelper.isDouble(type)) {
            final double lower = bounds.lower().doubleValue();
            final double upper = bounds.upper().doubleValue();

            // interpolation does not overflow, even for the full range of double
            final double ratio = randomness.nextDouble();

            return ratio * upper + (1.0 - ratio) * lower;
        }

        // integer: the bounds are within the int range, so long arithmetic cannot overflow
        final long lower = lowestInteger(bounds);
        final long upper = highestInteger(bounds);

        return (int) randomness.nextLong(lower, upper + 1);
    }

    /**
     * @return A choice drawn uniformly, a single one without a random number.
     */
    private static Object drawOne(final List<?> choices, final RandomGenerator randomness) {
        final int numberOfChoices = choices.size();
        if(numberOfChoices == 1) {
            return choices.getFirst();
        }

        final int index = randomness.nextInt(numberOfChoices);

        return choices.get(index);
    }

    /**
     * @param lower The lowest value.
     * @param upper The highest value.
     * @param current The value that is not drawn.
     * @param randomness The source of the random numbers.
     * @return A value drawn uniformly from the other values, the current one if there is no other.
     */
    public static long drawOther(final long lower,
                                 final long upper,
                                 final long current,
                                 final @NonNull RandomGenerator randomness) {
        if(current < lower || current > upper) {
            return randomness.nextLong(lower, upper + 1);
        }

        if(lower == upper) {
            return current;
        }

        final long drawn = randomness.nextLong(lower, upper);

        return drawn < current ? drawn : drawn + 1;
    }

    /**
     * Draws a value other than the current one for the attribute, which has to pass
     *   {@link #problemOf}. An attribute with a single possible value keeps it, a marked one with
     *   a single name gets it without a random number. A real attribute gets any value, since it
     *   practically never gets the same one again.
     *
     * @param attribute The attribute.
     * @param current The current value.
     * @param randomness The source of the random numbers.
     * @return The value, of the Java type of the attribute.
     */
    public Object drawOther(final @NonNull EAttribute attribute,
                            final @NonNull Object current,
                            final @NonNull RandomGenerator randomness) {
        if(isName(attribute)) {
            final List<String> attributeNames = names.namesOf(attribute);

            return drawOtherOne(attributeNames, current, randomness);
        }

        final EClassifier type = attribute.getEType();

        if(EClassifierHelper.isBoolean(type)) {
            return !((Boolean) current);
        }

        if(type instanceof EEnum eEnum) {
            final List<EEnumLiteral> literals = eEnum.getELiterals();
            final int position = positionOf(current, literals);
            final int other = (int) drawOther(0, literals.size() - 1, position, randomness);

            return literals.get(other)
                           .getInstance();
        }

        if(EClassifierHelper.isInteger(type)) {
            final FeatureBoundaries.Boundaries bounds = boundaries.get(attribute);

            return drawOtherInteger(bounds, (Integer) current, randomness);
        }

        return draw(attribute, randomness);
    }

    /**
     * Draws a value other than the current one for a feature of an object of a model, as
     *   {@link #drawOther(EAttribute, Object, RandomGenerator)} does for an attribute. A reference to data
     *   with a single data gets it without a random number.
     *
     * @param object The object.
     * @param feature A feature of its class that holds values ({@link ModelFeatures#valuesOf}).
     * @param current The current value.
     * @param randomness The source of the random numbers.
     * @return The value, of the Java type of the feature.
     */
    public Object drawOther(final @NonNull EObject object,
                            final @NonNull EStructuralFeature feature,
                            final @NonNull Object current,
                            final @NonNull RandomGenerator randomness) {
        if(isReference(feature)) {
            final List<EStructuralFeature> data = references.dataOf(feature);

            return drawOtherOne(data, current, randomness);
        }

        final EAttribute attribute = (EAttribute) feature;
        if(!isDependent(attribute)) {
            return drawOther(attribute, current, randomness);
        }

        final EClassifier type = attribute.getEType();
        if(EClassifierHelper.isInteger(type)) {
            final FeatureBoundaries.Boundaries bounds = references.boundariesOf(object, attribute);

            return drawOtherInteger(bounds, (Integer) current, randomness);
        }

        return draw(object, attribute, randomness);
    }

    private static Object drawOtherInteger(final FeatureBoundaries.Boundaries bounds, final int current,
                                           final RandomGenerator randomness) {
        final long lower = lowestInteger(bounds);
        final long upper = highestInteger(bounds);

        return (int) drawOther(lower, upper, current, randomness);
    }

    /**
     * @return A choice other than the current one, a single choice without a random number.
     */
    private static Object drawOtherOne(final List<?> choices, final Object current,
                                       final RandomGenerator randomness) {
        if(choices.size() == 1) {
            return choices.getFirst();
        }

        final int position = choices.indexOf(current);
        final int lastPosition = choices.size() - 1;
        final int other = (int) drawOther(0, lastPosition, position, randomness);

        return choices.get(other);
    }

    private static long highestInteger(final FeatureBoundaries.Boundaries bounds) {
        final long upper = bounds.upper().longValue();

        return bounds.upperIncluded() ? upper : upper - 1;
    }

    /**
     * @param feature A feature of a model class.
     * @return {@code true} if the boundaries of the feature come from data of the problem.
     */
    public boolean isDependent(final @NonNull EStructuralFeature feature) {
        return references != null && references.isDependent(feature);
    }

    /**
     * @return {@code true} if the attribute is marked and the drawer has the names of a run.
     */
    private boolean isName(final EAttribute attribute) {
        return names != null && names.isMarked(attribute);
    }

    /**
     * @param feature A feature of a model class.
     * @return {@code true} if the feature is single-valued and refers to one of the data of the problem.
     */
    public boolean isReference(final @NonNull EStructuralFeature feature) {
        return references != null && references.isReference(feature);
    }

    private static long lowestInteger(final FeatureBoundaries.Boundaries bounds) {
        final long lower = bounds.lower().longValue();

        return bounds.lowerIncluded() ? lower : lower + 1;
    }

    /**
     * @param attribute An attribute.
     * @return The names that the attribute can take, in their order: the names of the run for a
     *   marked attribute that passes {@link #problemOf}, empty for every other attribute.
     */
    public List<String> namesOf(final @NonNull EAttribute attribute) {
        if(!isName(attribute) || names.problemOf(attribute).isPresent()) {
            return List.of();
        }

        return names.namesOf(attribute);
    }

    private static int positionOf(final Object literal, final List<EEnumLiteral> literals) {
        return literals.stream()
                       .map(EEnumLiteral::getInstance)
                       .toList()
                       .indexOf(literal);
    }

    /**
     * @return Why no value can be drawn for the attribute, with the attribute named by its quoted
     *   name, e.g. {@code 'label'}, see {@link #problemOf(EStructuralFeature, String)}.
     */
    public Optional<String> problemOf(final @NonNull EStructuralFeature attribute) {
        final String name = attribute.getName();
        final String subject = "'" + name + "'";

        return problemOf(attribute, subject);
    }

    /**
     * @param feature An attribute, or a reference to data of the problem.
     * @param subject The feature as the message names it, e.g. {@code 'Entry.label'}.
     * @return Why no value can be drawn for the attribute, or empty if one can: its type is no
     *   boolean, int, real or enum, or an integer attribute has no integer within its boundaries.
     *   A marked attribute is drawable if the names of the run give it names (see
     *   {@link AttributeNameSource#problemOf}, for {@code AttributeNames}: it is a string, and the
     *   problem gives structured data whose type has attributes). Without names, a marked string
     *   attribute is undrawable like every string. A feature of the type {@code data} is drawable if it
     *   is single-valued and marked with {@code @OneOf}. A class of an Ecore metamodel can also break the
     *   rules of {@code @OneOf} and {@code @WithinBoundariesOf} ({@link DataReferenceSource#problemOf}).
     */
    public Optional<String> problemOf(final @NonNull EStructuralFeature feature, final @NonNull String subject) {
        if(feature instanceof EAttribute attribute && isName(attribute)) {
            return names.problemOf(attribute, subject);
        }

        final Optional<String> problem = problemOfAnnotations(feature, subject);
        if(problem.isPresent() || isReference(feature)) {
            return problem;
        }

        if(ModelFeatures.isData(feature)) {
            final String reason = feature.isMany() ? " is an array of data, and only a single attribute can refer to "
                                                     + "data of the problem with @OneOf"
                                                   : " has the type data without @OneOf, which names the data that it "
                                                     + "can refer to";

            return Optional.of(subject + reason);
        }

        final EClassifier type = feature.getEType();
        final boolean isDrawable = EClassifierHelper.isBoolean(type)
                                   || EClassifierHelper.isDouble(type)
                                   || EClassifierHelper.isInteger(type)
                                   || type instanceof EEnum;
        if(!isDrawable) {
            final String typeName = type.getName();

            return Optional.of(subject + " has the type " + typeName + ", for which no random value can be drawn");
        }

        if(type instanceof EEnum eEnum && eEnum.getELiterals().isEmpty()) {
            return Optional.of(subject + " has an enum without literals");
        }

        if(EClassifierHelper.isInteger(type)) {
            final FeatureBoundaries.Boundaries bounds = boundaries.get(feature);
            final long lower = lowestInteger(bounds);
            final long upper = highestInteger(bounds);
            if(lower > upper) {
                return Optional.of(subject + " has no valid value");
            }
        }

        return Optional.empty();
    }

    /**
     * @param feature A feature of a model class, also one that holds objects.
     * @param subject The feature as the message names it, e.g. {@code 'Entry.label'}.
     * @return Why the feature breaks a rule of {@code @OneOf} or {@code @WithinBoundariesOf}
     *   ({@link DataReferenceSource#problemOf}), empty without these annotations.
     */
    Optional<String> problemOfAnnotations(final @NonNull EStructuralFeature feature, final @NonNull String subject) {
        return references == null ? Optional.empty() : references.problemOf(feature, subject);
    }
}
