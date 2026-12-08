package de.evoal.core.arff.io;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.function.DoubleFunction;
import java.util.stream.IntStream;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EStructuralFeature;

import weka.core.Attribute;
import weka.core.Instance;
import weka.core.Instances;

import de.evoal.core.api.ecore.io.EObjectReader;
import de.evoal.core.api.ecore.misc.EClassifierHelper;
import de.evoal.core.api.utils.EvoalIOException;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

/**
 * Reads the rows of an ARFF file. Every feature of the space needs an attribute of its name,
 *   other attributes are skipped. A missing value ({@code ?}) leaves the feature unset, i.e.
 *   without a value.
 * <p>
 * A numeric attribute sets a real feature ({@code double}, {@code float}) or a whole-number
 *   feature ({@code int}, {@code long}, {@code short}, {@code byte}, only with whole numbers in
 *   its range). A nominal or string attribute sets a string feature, or an enum feature if its
 *   values are literals of the enum. A nominal attribute with the values {@code false} and
 *   {@code true} sets a boolean feature. Weka holds every number as a
 *   {@code double}, so a {@code long} beyond 2^53 does not keep all its digits in an ARFF file.
 */
@Slf4j
@Dependent
@Named("arff-eObject-reader")
public class ArffEObjectReader implements EObjectReader {
    /**
     * The rows of the file.
     */
    private Instances data;

    /**
     * The index of the next row.
     */
    private int nextRow = 0;

    /**
     * The space of the objects that are read.
     */
    private Space readerSpace;

    /**
     * The setters of the features of the space.
     */
    private final List<Setter> setters = new ArrayList<>();

    /**
     * @return The names of the attributes of the file, in their order.
     */
    private List<String> attributeNames() {
        return IntStream.range(0, data.numAttributes())
                        .mapToObj(data::attribute)
                        .map(Attribute::name)
                        .toList();
    }

    @Override
    public void close() throws Exception {
    }

    /**
     * Creates a setter for every feature of the space from the attribute of its name.
     *
     * @throws IllegalArgumentException if a feature has no attribute, or an attribute cannot set
     *   its feature.
     */
    private void createMapping() {
        final List<String> missing = new ArrayList<>();

        for(final EStructuralFeature feature : readerSpace) {
            final String name = feature.getName();
            final Attribute attribute = data.attribute(name);

            if(attribute == null) {
                missing.add(name);
                continue;
            }

            final int index = attribute.index();
            final Setter setter = setterFor(index, attribute, feature);
            setters.add((row, object) -> {
                if(!row.isMissing(index)) {
                    setter.set(row, object);
                }
            });
        }

        final List<String> names = attributeNames();
        if(!missing.isEmpty()) {
            final String missingNames = String.join("', '", missing);
            throw new IllegalArgumentException("The file has no attribute '" + missingNames + "'. Its attributes are "
                                               + names + ".");
        }

        names.stream()
             .filter(name -> readerSpace.find(name).isEmpty())
             .forEach(name -> log.debug("Skipping the attribute '{}'.", name));
    }

    @Override
    public boolean hasNext() {
        return nextRow < data.size();
    }

    /**
     * Reads the file and maps its attributes to the features of the space.
     *
     * @throws EvoalIOException if the file does not exist, cannot be read or is no valid ARFF file.
     * @throws IllegalArgumentException if a feature of the space has no attribute, or an attribute
     *   cannot set its feature.
     */
    @Override
    public ArffEObjectReader init(final File inputFile, final Space space) throws EvoalIOException {
        log.info("Reading the ARFF file {} for {}.", inputFile, space);

        readerSpace = space;
        data = ArffFiles.read(inputFile);
        createMapping();

        return this;
    }

    /**
     * @return The literal of the enum with the name.
     * @throws IllegalArgumentException if the enum has no such literal.
     */
    private static EEnumLiteral literal(final String name, final EEnum type, final Attribute attribute) {
        try {
            return EClassifierHelper.toNamedLiteral(type, name);
        } catch(final IllegalArgumentException e) {
            final String attributeName = attribute.name();
            final String reason = e.getMessage();
            throw new IllegalArgumentException("Cannot read the value '" + name + "' of the attribute '"
                                               + attributeName + "': " + reason + ".", e);
        }
    }

    /**
     * @throws NoSuchElementException if there is no further row.
     */
    @Override
    public TypedEObject next() {
        if(!hasNext()) {
            throw new NoSuchElementException("The ARFF file has no further row.");
        }

        final Instance row = data.get(nextRow++);
        final TypedEObject object = readerSpace.newEObject();
        setters.forEach(setter -> setter.set(row, object));

        return object;
    }

    /**
     * @return The conversion of a numeric value into the number type of the feature, empty if
     *   the feature is no number.
     */
    private static Optional<DoubleFunction<Object>> numericConversionOf(final EClassifier type,
                                                                        final Attribute attribute) {
        if(EClassifierHelper.isDouble(type)) {
            return Optional.of(value -> value);
        } else if(EClassifierHelper.isFloat(type)) {
            return Optional.of(value -> toFloat(value, attribute));
        } else if(EClassifierHelper.isInteger(type)) {
            return Optional.of(value -> (int) wholeNumber(value, attribute, "an int", Integer.MIN_VALUE,
                                                          Integer.MAX_VALUE));
        } else if(EClassifierHelper.isLong(type)) {
            return Optional.of(value -> (long) wholeNumber(value, attribute, "a long", Long.MIN_VALUE,
                                                           Long.MAX_VALUE));
        } else if(EClassifierHelper.isShort(type)) {
            return Optional.of(value -> (short) wholeNumber(value, attribute, "a short", Short.MIN_VALUE,
                                                            Short.MAX_VALUE));
        } else if(EClassifierHelper.isByte(type)) {
            return Optional.of(value -> (byte) wholeNumber(value, attribute, "a byte", Byte.MIN_VALUE,
                                                           Byte.MAX_VALUE));
        }

        return Optional.empty();
    }

    /**
     * @return A setter that converts the numeric value of the attribute and sets the feature.
     */
    private static Setter numericSetter(final int index, final EStructuralFeature feature,
                                        final DoubleFunction<Object> conversion) {
        return (row, object) -> {
            final double value = row.value(index);
            final Object converted = conversion.apply(value);
            object.eSet(feature, converted);
        };
    }

    /**
     * @return The setter of the feature from the attribute.
     * @throws IllegalArgumentException if the attribute cannot set the feature.
     */
    private static Setter setterFor(final int index, final Attribute attribute, final EStructuralFeature feature) {
        final EClassifier type = feature.getEType();
        final Optional<DoubleFunction<Object>> conversion = attribute.type() == Attribute.NUMERIC
                                                            ? numericConversionOf(type, attribute)
                                                            : Optional.empty();
        final boolean textual = attribute.isNominal() || attribute.isString();

        if(conversion.isPresent()) {
            return numericSetter(index, feature, conversion.get());
        } else if(textual && EClassifierHelper.isString(type)) {
            return (row, object) -> {
                final String value = row.stringValue(index);
                object.eSet(feature, value);
            };
        } else if(textual && type instanceof EEnum eEnum) {
            return (row, object) -> {
                final String name = row.stringValue(index);
                final EEnumLiteral literal = literal(name, eEnum, attribute);
                object.eSet(feature, literal);
            };
        } else if(attribute.isNominal() && EClassifierHelper.isBoolean(type)) {
            return (row, object) -> {
                final String text = row.stringValue(index);
                final boolean value = truthValue(text, attribute);
                object.eSet(feature, value);
            };
        }

        final String attributeType = Attribute.typeToString(attribute);
        final String attributeName = attribute.name();
        final String featureName = feature.getName();
        final String typeName = type.getName();
        throw new IllegalArgumentException("Cannot read the " + attributeType + " attribute '" + attributeName
                                           + "' into the feature '" + featureName + "' of type " + typeName + ".");
    }

    /**
     * @return The value as a {@code float}, rounded to the nearest one.
     * @throws IllegalArgumentException if a finite value rounds to an infinite {@code float}.
     *   {@code Float.MAX_VALUE} as the writer writes it ({@code 3.4028235E38}) is slightly above
     *   the exact maximum as a {@code double}, but rounds to it.
     */
    private static float toFloat(final double value, final Attribute attribute) {
        final float rounded = (float) value;
        final boolean overflow = Double.isFinite(value) && Float.isInfinite(rounded);

        if(overflow) {
            final String name = attribute.name();
            throw new IllegalArgumentException("The attribute '" + name + "' has the value " + value
                                               + ", but its feature is a float, which cannot hold it.");
        }

        return rounded;
    }

    /**
     * @return The value as a boolean.
     * @throws IllegalArgumentException if the value is neither {@code false} nor {@code true}.
     */
    private static boolean truthValue(final String value, final Attribute attribute) {
        final String lowerCase = value.toLowerCase(Locale.ROOT);

        return switch(lowerCase) {
            case "true" -> true;
            case "false" -> false;
            default -> {
                final String name = attribute.name();
                throw new IllegalArgumentException("The attribute '" + name + "' has the value '" + value
                                                   + "', but its feature is a boolean (false or true).");
            }
        };
    }

    /**
     * @param value The value of the attribute.
     * @param attribute The attribute, named in the message.
     * @param type The type of the feature, named in the message.
     * @param min The smallest value of the type.
     * @param max The largest value of the type.
     * @return The value, a whole number from {@code min} to {@code max}.
     * @throws IllegalArgumentException if the value is no whole number or outside the range. The
     *   upper bound is {@code max + 1} exclusive, which is exact in a {@code double} also for
     *   {@code long}, where {@code (double) Long.MAX_VALUE} is already 2^63.
     */
    private static double wholeNumber(final double value, final Attribute attribute, final String type,
                                      final long min, final long max) {
        final boolean fraction = value != Math.rint(value);
        final boolean outside = value < (double) min || value >= (double) max + 1.0;

        if(fraction || outside) {
            final String name = attribute.name();
            throw new IllegalArgumentException("The attribute '" + name + "' has the value " + value
                                               + ", but its feature is " + type + ", a whole number from " + min
                                               + " to " + max + ".");
        }

        return value;
    }

    /**
     * Sets the feature of one attribute from a row.
     */
    @FunctionalInterface
    private interface Setter {
        void set(Instance row, TypedEObject object);
    }
}
