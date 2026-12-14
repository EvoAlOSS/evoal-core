package de.evoal.core.api.ecore.io;

import java.math.BigInteger;
import java.util.List;

import lombok.NonNull;

import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EEnum;

import de.evoal.languages.interpreter.numeric.NumericConversions;

import de.evoal.core.api.ecore.misc.EClassifierHelper;

/**
 * Converts the plain values of JSON files (numbers, booleans and strings) to the type of the
 *   feature that gets them, without losing information: an integer number of a {@code double}
 *   feature becomes a {@code double}, and a number that does not fit the type is an error. For
 *   {@code float} and {@code double}, the strings {@code "NaN"}, {@code "Infinity"} and
 *   {@code "-Infinity"} stand for the special values, as EvoAl's JSON writers write them. An enum
 *   value is the name of one of its literals.
 */
public final class JsonValues {
    /**
     * The strings that EvoAl's JSON writers write for the special values of {@code float} and
     *   {@code double}.
     */
    private static final List<String> SPECIAL_VALUES = List.of("NaN", "Infinity", "-Infinity");

    private JsonValues() {
    }

    /**
     * Converts a value to a type.
     *
     * @param type The type of the feature.
     * @param value The value: a {@link Number}, a {@link Boolean} or a {@link String}.
     * @return The value as the type, an enum value as the literal. Values of other types than
     *   numbers, booleans, enums and strings are returned unchanged.
     * @throws IllegalArgumentException if the value is of the wrong kind or does not fit. The
     *   message names only the reason, since the readers embed it into theirs.
     */
    public static Object convert(final @NonNull EClassifier type, final @NonNull Object value) {
        final boolean isSpecialValue = value instanceof String text && SPECIAL_VALUES.contains(text);
        if(EClassifierHelper.isReal(type) && isSpecialValue) {
            final double specialValue = Double.parseDouble((String) value);

            return NumericConversions.toType(specialValue, type);
        }

        if(EClassifierHelper.isNumeric(type)) {
            if(!(value instanceof Number number)) {
                throw new IllegalArgumentException("a number is expected");
            }

            return convertNumber(type, number);
        } else if(EClassifierHelper.isBoolean(type) && !(value instanceof Boolean)) {
            throw new IllegalArgumentException("true or false is expected");
        } else if(EClassifierHelper.isString(type) && !(value instanceof String)) {
            throw new IllegalArgumentException("a string is expected");
        } else if(type instanceof EEnum eEnum) {
            final String name = String.valueOf(value);

            return EClassifierHelper.toNamedLiteral(eEnum, name);
        }

        return value;
    }

    private static Object convertNumber(final EClassifier type, final Number value) {
        final boolean isIntegerType = EClassifierHelper.isLongOrShorter(type);
        // JSON parsers return a BigInteger only for a number outside the range of a long
        if(isIntegerType && value instanceof BigInteger) {
            throw outsideRange(type);
        }

        if(EClassifierHelper.isShortOrShorter(type)) {
            return toShortOrByte(type, value);
        }

        // the text of the largest float is, read as a double, slightly larger than the largest float
        final Object converted = EClassifierHelper.isFloat(type)
                ? Float.valueOf(value.floatValue())
                : NumericConversions.toType(value, type);
        if(isInfinite(converted)) {
            throw outsideRange(type);
        }

        return converted;
    }

    /**
     * @return {@code true} if the value is an infinite {@code float} or {@code double}.
     */
    private static boolean isInfinite(final Object value) {
        return value instanceof Double d && d.isInfinite() || value instanceof Float f && f.isInfinite();
    }

    private static IllegalArgumentException outsideRange(final EClassifier type) {
        final String name = type.getInstanceClass()
                                .getSimpleName();

        return new IllegalArgumentException("the number is outside the range of a " + name);
    }

    private static Object toShortOrByte(final EClassifier type, final Number value) {
        final int number = NumericConversions.toInteger(value);
        final boolean isByte = EClassifierHelper.isByte(type);
        final int smallest = isByte ? Byte.MIN_VALUE : Short.MIN_VALUE;
        final int largest = isByte ? Byte.MAX_VALUE : Short.MAX_VALUE;
        if(number < smallest || number > largest) {
            throw outsideRange(type);
        }

        // no conditional operator: it would widen the byte to a short
        if(isByte) {
            return (byte) number;
        }

        return (short) number;
    }
}
