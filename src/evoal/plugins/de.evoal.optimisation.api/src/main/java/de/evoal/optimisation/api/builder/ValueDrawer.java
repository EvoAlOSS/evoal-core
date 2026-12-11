package de.evoal.optimisation.api.builder;

import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;

import lombok.NonNull;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;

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
 *   undrawable. The draws are the ones the random population made for tabular search spaces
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
     * Creates a drawer without names: a marked string attribute cannot be drawn.
     *
     * @param boundaries The boundaries of the numeric attributes.
     */
    public ValueDrawer(final @NonNull FeatureBoundaries boundaries) {
        this.boundaries = boundaries;
        this.names = null;
    }

    /**
     * @param boundaries The boundaries of the numeric attributes.
     * @param names The names that the marked string attributes can take in the run.
     */
    public ValueDrawer(final @NonNull FeatureBoundaries boundaries, final @NonNull AttributeNameSource names) {
        this.boundaries = boundaries;
        this.names = names;
    }

    /**
     * Draws a value for the attribute. The attribute has to pass {@link #problemOf}.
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
        final int numberOfNames = attributeNames.size();
        if(numberOfNames == 1) {
            return attributeNames.getFirst();
        }

        final int index = randomness.nextInt(numberOfNames);

        return attributeNames.get(index);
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
            if(attributeNames.size() == 1) {
                return attributeNames.getFirst();
            }

            final int position = attributeNames.indexOf(current);
            final int other = (int) drawOther(0, attributeNames.size() - 1, position, randomness);

            return attributeNames.get(other);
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
            final long lower = lowestInteger(bounds);
            final long upper = highestInteger(bounds);

            return (int) drawOther(lower, upper, (Integer) current, randomness);
        }

        return draw(attribute, randomness);
    }

    private static long highestInteger(final FeatureBoundaries.Boundaries bounds) {
        final long upper = bounds.upper().longValue();

        return bounds.upperIncluded() ? upper : upper - 1;
    }

    /**
     * @return {@code true} if the attribute is marked and the drawer has the names of a run.
     */
    private boolean isName(final EAttribute attribute) {
        return names != null && names.isMarked(attribute);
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
     *   name, e.g. {@code 'label'}, see {@link #problemOf(EAttribute, String)}.
     */
    public Optional<String> problemOf(final @NonNull EAttribute attribute) {
        final String name = attribute.getName();
        final String subject = "'" + name + "'";

        return problemOf(attribute, subject);
    }

    /**
     * @param attribute The attribute.
     * @param subject The attribute as the message names it, e.g. {@code 'Entry.label'}.
     * @return Why no value can be drawn for the attribute, or empty if one can: its type is no
     *   boolean, int, real or enum, or an integer attribute has no integer within its boundaries.
     *   A marked attribute is drawable if the names of the run give it names (see
     *   {@link AttributeNameSource#problemOf}, for {@code AttributeNames}: it is a string, and the
     *   problem gives structured data whose type has attributes). Without names, a marked string
     *   attribute is undrawable like every string.
     */
    public Optional<String> problemOf(final @NonNull EAttribute attribute, final @NonNull String subject) {
        if(isName(attribute)) {
            return names.problemOf(attribute, subject);
        }

        final EClassifier type = attribute.getEType();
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
            final FeatureBoundaries.Boundaries bounds = boundaries.get(attribute);
            final long lower = lowestInteger(bounds);
            final long upper = highestInteger(bounds);
            if(lower > upper) {
                return Optional.of(subject + " has no valid value");
            }
        }

        return Optional.empty();
    }
}
