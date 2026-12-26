package de.evoal.optimisation.api.builder;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.SequencedMap;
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
     * How often {@link #drawAbsent} draws a real before it gives up.
     */
    private static final int MAXIMUM_DRAWS_OF_ABSENT_REAL = 1000;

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

        return drawNumber(type, bounds, randomness);
    }

    /**
     * Draws a value for a new element of a unique array of an object of a model
     *   ({@link EAttribute#isUnique()}, only an array of a class of an Ecore metamodel) that no element of
     *   the array holds yet. A boolean, an enum literal, a name and a whole number are drawn uniformly
     *   among the absent values within the boundaries in the object, with one random number, and a single
     *   absent value without one. A real is drawn as by {@link #draw(EObject, EStructuralFeature,
     *   RandomGenerator)} and drawn again while the array holds it, which practically never happens, up to
     *   {@value #MAXIMUM_DRAWS_OF_ABSENT_REAL} draws.
     *
     * @param object The object.
     * @param attribute A multi-valued attribute of its class that passes {@link #problemOf}.
     * @param present The values that the array holds.
     * @param randomness The source of the random numbers.
     * @return The value, of the Java type of the attribute, empty if the array holds every value.
     * @throws IllegalStateException naming the attribute, its boundaries in the object and the number of values
     *   that the array holds if no draw of a real gives an absent value, e.g. since the boundaries allow only a
     *   few doubles.
     */
    public Optional<Object> drawAbsent(final @NonNull EObject object,
                                       final @NonNull EAttribute attribute,
                                       final @NonNull Collection<?> present,
                                       final @NonNull RandomGenerator randomness) {
        final Optional<List<Object>> finite = finiteValuesOf(object, attribute);
        if(finite.isPresent()) {
            final List<Object> absent = finite.get()
                                              .stream()
                                              .filter(value -> !present.contains(value))
                                              .toList();

            if(absent.isEmpty()) {
                return Optional.empty();
            }

            final Object drawn = drawOne(absent, randomness);

            return Optional.of(drawn);
        }

        final EClassifier type = attribute.getEType();
        if(EClassifierHelper.isInteger(type)) {
            final FeatureBoundaries.Boundaries bounds = boundariesOf(object, attribute);

            return drawAbsentWhole(bounds, present, randomness);
        }

        for(int i = 0; i < MAXIMUM_DRAWS_OF_ABSENT_REAL; ++i) {
            final Object drawn = draw(object, attribute, randomness);
            if(!present.contains(drawn)) {
                return Optional.of(drawn);
            }
        }

        throw noAbsentReal(object, attribute, present);
    }

    /**
     * @return An int drawn uniformly among the whole numbers within the boundaries that are not present,
     *   empty if all are.
     */
    private static Optional<Object> drawAbsentWhole(final FeatureBoundaries.Boundaries bounds,
                                                    final Collection<?> present,
                                                    final RandomGenerator randomness) {
        final long lowest = bounds.lowestWhole();
        final long highest = bounds.highestWhole();
        final List<Long> held = heldWholeNumbers(present, lowest, highest);
        final long numberOfAbsent = highest - lowest + 1 - held.size();
        if(numberOfAbsent <= 0) {
            return Optional.empty();
        }

        final long position = numberOfAbsent == 1 ? 0 : randomness.nextLong(numberOfAbsent);
        // the position counts the absent numbers, so every held number up to the value shifts it
        long value = lowest + position;
        for(final long number : held) {
            if(number > value) {
                break;
            }

            ++value;
        }

        return Optional.of((int) value);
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
     * @param type The type of a number, int or double. A float attribute is not drawable
     *   ({@link #problemOf}).
     * @return A number drawn uniformly within the boundaries, a real between the smallest and the
     *   largest real within them, so never an excluded bound.
     */
    private static Object drawNumber(final EClassifier type, final FeatureBoundaries.Boundaries bounds,
                                     final RandomGenerator randomness) {
        if(EClassifierHelper.isDouble(type)) {
            final double lowest = bounds.lowest();
            final double highest = bounds.highest();

            // interpolation does not overflow, even for the full range of double
            final double ratio = randomness.nextDouble();
            final double interpolated = ratio * highest + (1.0 - ratio) * lowest;

            // its rounding may leave the value an ulp outside
            return Math.clamp(interpolated, lowest, highest);
        }

        // integer: the bounds are within the int range, so long arithmetic cannot overflow
        final long lower = bounds.lowestWhole();
        final long upper = bounds.highestWhole();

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
        final long lower = bounds.lowestWhole();
        final long upper = bounds.highestWhole();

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

    /**
     * @param object An object of a model.
     * @param attribute An attribute of its class that passes {@link #problemOf}.
     * @return The values that the attribute can take in the object if they are few enough to list: the
     *   names of a marked attribute, both booleans, the literals of an enum and the single real of
     *   boundaries that allow only one, empty for other numbers.
     */
    private Optional<List<Object>> finiteValuesOf(final EObject object, final EAttribute attribute) {
        if(isName(attribute)) {
            final List<String> namesOfAttribute = names.namesOf(attribute);
            final List<Object> attributeNames = List.copyOf(namesOfAttribute);

            return Optional.of(attributeNames);
        }

        final EClassifier type = attribute.getEType();
        if(EClassifierHelper.isBoolean(type)) {
            final List<Object> booleans = List.of(false, true);

            return Optional.of(booleans);
        }

        if(type instanceof EEnum eEnum) {
            final List<Object> literals = eEnum.getELiterals()
                                               .stream()
                                               .map(literal -> (Object) literal.getInstance())
                                               .toList();

            return Optional.of(literals);
        }

        if(EClassifierHelper.isDouble(type)) {
            final FeatureBoundaries.Boundaries bounds = boundariesOf(object, attribute);
            final double lowest = bounds.lowest();
            final boolean isSingle = lowest == bounds.highest();
            if(!isSingle) {
                return Optional.empty();
            }

            final List<Object> single = List.of(lowest);

            return Optional.of(single);
        }

        return Optional.empty();
    }

    /**
     * @param object An object of a model.
     * @param attribute A multi-valued attribute of its class that passes {@link #problemOf}.
     * @param present The values that the array holds.
     * @return Whether {@link #drawAbsent} finds a value that the array does not hold.
     */
    public boolean hasAbsent(final @NonNull EObject object,
                             final @NonNull EAttribute attribute,
                             final @NonNull Collection<?> present) {
        final Optional<List<Object>> finite = finiteValuesOf(object, attribute);
        if(finite.isPresent()) {
            return finite.get()
                         .stream()
                         .anyMatch(value -> !present.contains(value));
        }

        final EClassifier type = attribute.getEType();
        if(!EClassifierHelper.isInteger(type)) {
            return true;
        }

        final FeatureBoundaries.Boundaries bounds = boundariesOf(object, attribute);
        final long lowest = bounds.lowestWhole();
        final long highest = bounds.highestWhole();
        final List<Long> held = heldWholeNumbers(present, lowest, highest);

        return highest - lowest + 1 > held.size();
    }

    /**
     * @return The distinct whole numbers of the values between the lowest and the highest one, in
     *   ascending order.
     */
    private static List<Long> heldWholeNumbers(final Collection<?> present, final long lowest, final long highest) {
        return present.stream()
                      .map(value -> ((Number) value).longValue())
                      .filter(number -> lowest <= number && number <= highest)
                      .distinct()
                      .sorted()
                      .toList();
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

    /**
     * @return The failure of {@link #drawAbsent} to draw a real that the array does not hold.
     */
    private IllegalStateException noAbsentReal(final EObject object, final EAttribute attribute,
                                               final Collection<?> present) {
        final String className = attribute.getEContainingClass()
                                          .getName();
        final String name = attribute.getName();
        final FeatureBoundaries.Boundaries bounds = boundariesOf(object, attribute);
        final double lowest = bounds.lowest();
        final double highest = bounds.highest();
        final int numberOfHeld = present.size();

        return new IllegalStateException("'" + className + "." + name + "' is a unique array, but "
                                         + MAXIMUM_DRAWS_OF_ABSENT_REAL + " draws within [" + lowest + ", "
                                         + highest + "] gave only values of the " + numberOfHeld
                                         + " values that it holds.");
    }

    /**
     * @param attribute An attribute that passes {@link #problemOf}.
     * @return How many different values the attribute can take with its own boundaries: the number of
     *   names of a marked attribute, 2 for a boolean, the number of literals of an enum, the number of
     *   whole numbers within the boundaries of an integer, 1 for a real whose boundaries allow a single
     *   value and {@link Long#MAX_VALUE} for every other real.
     */
    public long numberOfValues(final @NonNull EAttribute attribute) {
        if(isName(attribute)) {
            return names.namesOf(attribute)
                        .size();
        }

        final EClassifier type = attribute.getEType();
        if(EClassifierHelper.isBoolean(type)) {
            return 2;
        }

        if(type instanceof EEnum eEnum) {
            return eEnum.getELiterals()
                        .size();
        }

        final FeatureBoundaries.Boundaries bounds = boundaries.get(attribute);

        return numberOfNumbers(type, bounds);
    }

    /**
     * @param attribute A dependent attribute ({@link #isDependent}) that passes {@link #problemOf}.
     * @return For every data that the attribute can take its boundaries from
     *   ({@link DataReferenceSource#boundariesByData}), how many different values the attribute can take within
     *   these boundaries, counted as by {@link #numberOfValues}, in the order of the data.
     */
    public SequencedMap<EStructuralFeature, Long> numberOfValuesByData(final @NonNull EAttribute attribute) {
        final EClassifier type = attribute.getEType();
        final SequencedMap<EStructuralFeature, FeatureBoundaries.Boundaries> boundariesByData =
                references.boundariesByData(attribute);
        final SequencedMap<EStructuralFeature, Long> numbersByData = new LinkedHashMap<>();
        boundariesByData.forEach((data, bounds) -> numbersByData.put(data, numberOfNumbers(type, bounds)));

        return numbersByData;
    }

    /**
     * @param type The type of a number, int or double.
     * @return The number of whole numbers within the boundaries for an int, 1 for a double whose boundaries
     *   allow a single value and {@link Long#MAX_VALUE} for every other double.
     */
    private static long numberOfNumbers(final EClassifier type, final FeatureBoundaries.Boundaries bounds) {
        if(EClassifierHelper.isInteger(type)) {
            return bounds.highestWhole() - bounds.lowestWhole() + 1;
        }

        final boolean isSingle = bounds.lowest() == bounds.highest();

        return isSingle ? 1 : Long.MAX_VALUE;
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
     *   boolean, int, double or enum, or a number attribute has no value within its boundaries.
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
            final long lower = bounds.lowestWhole();
            final long upper = bounds.highestWhole();
            if(lower > upper) {
                return Optional.of(subject + " has no valid value");
            }
        }

        if(EClassifierHelper.isDouble(type)) {
            final FeatureBoundaries.Boundaries bounds = boundaries.get(feature);
            final double lowest = bounds.lowest();
            final double highest = bounds.highest();
            if(lowest > highest) {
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
