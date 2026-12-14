package de.evoal.pipeline.api.values;

import java.math.BigDecimal;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import lombok.NonNull;

import org.eclipse.emf.ecore.EEnumLiteral;

import de.evoal.core.api.interpreter.InterpreterState;
import de.evoal.languages.v202704.base.definitions.EnumLiteralDefinition;

/**
 * Replaces the variables of a program in a file name, e.g. in the one of {@code write} or of the step
 *   {@code writer}:
 * <ul>
 * <li>{@code ${i}} is the value of the variable {@code i}: a number, a string, a boolean or the
 *     name of an enum literal.</li>
 * <li>{@code ${i:2}} is a whole number that is not negative, with at least two digits, e.g.
 *     {@code 07}, {@code 29} and {@code 100}. The number of digits is from 1 to 99. A real number
 *     without a fraction, e.g. {@code 7.0}, counts as a whole number.</li>
 * </ul>
 * A variable whose name is the whole text between the braces comes first, since names can contain a
 *   colon. All variables are replaced in one pass, so a value that contains <code>${</code> is not
 *   replaced again.
 * <p>
 * The steps of {@code 'resample'} and of a prediction pipeline run with a state of their own, which has
 *   no variables of the program.
 */
public final class FileNameVariables {
    /**
     * The smallest number of digits: 1 to 99.
     */
    private static final Pattern DIGITS = Pattern.compile("[1-9][0-9]?");

    private static final Pattern VARIABLE = Pattern.compile("\\$\\{([^}]*)}");

    private FileNameVariables() {
    }

    private static IllegalArgumentException problem(final String fileName, final String problem) {
        return new IllegalArgumentException("The file name '" + fileName + "' " + problem);
    }

    /**
     * Replaces the variables of a file name.
     *
     * @param fileName The file name, e.g. {@code output/training-${n}.csv}.
     * @param variables The state with the variables.
     * @return The file name with the values of the variables.
     * @throws IllegalArgumentException if a variable has no value or one that cannot be a part of a file
     *   name, the number of digits is wrong, or digits are given for a value that is no whole number or is
     *   negative.
     */
    public static String resolve(final @NonNull String fileName, final @NonNull InterpreterState variables) {
        final Matcher matcher = VARIABLE.matcher(fileName);

        return matcher.replaceAll(match -> {
            final String reference = match.group(1);
            final String text = textOf(fileName, reference, variables);

            return Matcher.quoteReplacement(text);
        });
    }

    /**
     * @param reference The text between the braces.
     * @return The text that replaces the reference.
     */
    private static String textOf(final String fileName, final String reference, final InterpreterState variables) {
        final Object value = variables.getByName(reference);
        if(value != null) {
            return textOf(fileName, reference, value);
        }

        final int colon = reference.lastIndexOf(':');
        final String name = colon < 0 ? reference : reference.substring(0, colon);
        final Object number = variables.getByName(name);
        if(number == null) {
            throw problem(fileName, "uses the variable '" + name + "', which has no value here. Only the variables of "
                                    + "the loops around the statement can be used.");
        }

        final String digits = reference.substring(colon + 1);
        final boolean isNumberOfDigits = DIGITS.matcher(digits)
                                               .matches();
        if(!isNumberOfDigits) {
            throw problem(fileName, "has a wrong number of digits in '${" + reference + "}'. It has to be a whole "
                                    + "number from 1 to 99, e.g. '${" + name + ":2}'.");
        }

        final int numberOfDigits = Integer.parseInt(digits);
        final String wholeNumber = wholeNumberOf(number);
        if(wholeNumber == null) {
            final String text = textOf(fileName, name, number);
            throw problem(fileName, "needs a whole number that is not negative for '${" + reference + "}', but the "
                                    + "value of '" + name + "' is '" + text + "'.");
        }

        final int numberOfZeros = Math.max(0, numberOfDigits - wholeNumber.length());

        return "0".repeat(numberOfZeros) + wholeNumber;
    }

    private static String textOf(final String fileName, final String name, final Object value) {
        return switch(value) {
            case Boolean flag -> flag.toString();
            case EEnumLiteral literal -> literal.getName();
            case EnumLiteralDefinition literal -> literal.getName();
            case Number number -> number.toString();
            case String text -> text;
            default -> throw problem(fileName, "uses '" + name + "', which is no number, string, boolean or enum "
                                               + "literal.");
        };
    }

    /**
     * @return The digits of the value, {@code null} if it is no whole number or negative.
     */
    private static String wholeNumberOf(final Object value) {
        if(!(value instanceof Number number) || !Double.isFinite(number.doubleValue())) {
            return null;
        }

        final String text = number.toString();
        final BigDecimal decimal = new BigDecimal(text);
        final boolean isWhole = decimal.stripTrailingZeros()
                                       .scale() <= 0;
        if(!isWhole || decimal.signum() < 0) {
            return null;
        }

        return decimal.toBigInteger()
                      .toString();
    }
}
