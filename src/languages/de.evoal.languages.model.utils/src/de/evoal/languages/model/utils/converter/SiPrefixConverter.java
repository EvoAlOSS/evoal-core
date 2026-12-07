package de.evoal.languages.model.utils.converter;

import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

import org.eclipse.xtext.conversion.IValueConverter;
import org.eclipse.xtext.conversion.ValueConverterException;
import org.eclipse.xtext.nodemodel.INode;

import de.evoal.languages.v202704.base.expressions.Factor;

/**
 * Converts the SI prefix after a number, e.g. the {@code k} of {@code 2.5k}, into its
 *   {@link Factor} and back. It is the value converter of the rule {@code SiPrefix} of
 *   {@code BaseLanguage.xtext}, which accepts any name, so that single letters such as {@code k}
 *   or {@code c} can be names elsewhere.
 *
 * The converter accepts exactly the 20 symbols of the SI prefixes. It compares the text as
 *   written, so that an escaped name such as {@code ^k} is no prefix. Micro can be written with
 *   the micro sign (U+00B5) or the Greek mu (U+03BC), and is written back with the micro sign.
 */
public class SiPrefixConverter implements IValueConverter<Factor> {
    /** The factor of each symbol, including the second spelling of micro. */
    private static final Map<String, Factor> FACTORS;

    /** The Greek small letter mu U+03BC, a second spelling of micro. */
    private static final String GREEK_MU = "μ";

    /** The micro sign U+00B5. */
    private static final String MICRO_SIGN = "µ";

    /** The symbol of each prefix, ordered from yotta to yocto. */
    private static final Map<Factor, String> SYMBOLS;

    static {
        final Map<Factor, String> symbols = new EnumMap<>(Factor.class);
        symbols.put(Factor.YOTTA, "Y");
        symbols.put(Factor.ZETTA, "Z");
        symbols.put(Factor.EXA, "E");
        symbols.put(Factor.PETA, "P");
        symbols.put(Factor.TERA, "T");
        symbols.put(Factor.GIGA, "G");
        symbols.put(Factor.MEGA, "M");
        symbols.put(Factor.KILO, "k");
        symbols.put(Factor.HECTO, "h");
        symbols.put(Factor.DEKA, "da");
        symbols.put(Factor.DECI, "d");
        symbols.put(Factor.CENTI, "c");
        symbols.put(Factor.MILLI, "m");
        symbols.put(Factor.MICRO, MICRO_SIGN);
        symbols.put(Factor.NANO, "n");
        symbols.put(Factor.PIKO, "p");
        symbols.put(Factor.FEMTO, "f");
        symbols.put(Factor.ATTO, "a");
        symbols.put(Factor.ZEPTO, "z");
        symbols.put(Factor.YOCTO, "y");
        SYMBOLS = Collections.unmodifiableMap(symbols);

        final Map<String, Factor> factors = new LinkedHashMap<>();
        symbols.forEach((factor, symbol) -> factors.put(symbol, factor));
        factors.put(GREEK_MU, Factor.MICRO);
        FACTORS = Collections.unmodifiableMap(factors);
    }

    /**
     * @return The spellings of a symbol for a message, e.g. {@code µ (or μ)} for micro.
     */
    private static String spellings(final String symbol) {
        return MICRO_SIGN.equals(symbol) ? symbol + " (or " + GREEK_MU + ")" : symbol;
    }

    /**
     * @param factor The factor of a number literal.
     * @return The symbol of the factor as written in the languages, e.g. {@code µ} (the micro
     *   sign) for {@link Factor#MICRO}, or an empty string for {@link Factor#NONE}.
     */
    public static String symbolOf(final Factor factor) {
        return SYMBOLS.getOrDefault(factor, "");
    }

    @Override
    public String toString(final Factor value) {
        if(value == null || value == Factor.NONE) {
            throw new ValueConverterException("The factor " + value + " has no SI prefix.", null, null);
        }

        return symbolOf(value);
    }

    @Override
    public Factor toValue(final String string, final INode node) {
        final Factor factor = string == null ? null : FACTORS.get(string);
        if(factor == null) {
            final String message = unknownPrefixMessage(string);
            throw new ValueConverterException(message, node, null);
        }

        return factor;
    }

    /**
     * @return The message for a name after a number that is no SI prefix, with the allowed
     *   symbols and a hint at the likely mistake: an escaped name such as {@code ^x} is meant
     *   as a power, any other name likely follows a missing {@code ;}.
     */
    private static String unknownPrefixMessage(final String string) {
        final String allowed = SYMBOLS.values()
                                      .stream()
                                      .map(SiPrefixConverter::spellings)
                                      .collect(Collectors.joining(", "));
        final boolean escapedName = string != null && string.startsWith("^");
        final String hint = escapedName
                ? " For a power, write a space between '^' and the name."
                : " Is a ';' missing before '" + string + "'?";

        return "Unknown SI prefix '" + string + "'. Allowed: " + allowed + "." + hint;
    }
}
