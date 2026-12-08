package de.evoal.languages.utils.converter;

import java.util.stream.Collectors;

import org.eclipse.xtext.conversion.IValueConverter;
import org.eclipse.xtext.conversion.ValueConverterException;
import org.eclipse.xtext.nodemodel.INode;

import de.evoal.languages.v202704.base.expressions.SiPrefix;

/**
 * Converts the SI prefix after a number, e.g. the {@code k} of {@code 2.5k}, into its
 *   {@link SiPrefix} and back. It is the value converter of the rule {@code SiPrefixRule} of
 *   {@code BaseLanguage.xtext}, which accepts any name, so that single letters such as {@code k}
 *   or {@code c} can be names elsewhere.
 *
 * The converter accepts exactly the symbols of {@link SiPrefix}. Micro can be written with the
 *   micro sign (U+00B5) or the Greek mu (U+03BC), and is written back with the micro sign.
 */
public class SiPrefixConverter implements IValueConverter<SiPrefix> {
    /** The Greek small letter mu U+03BC, a second spelling of micro. */
    private static final String GREEK_MU = "μ";

    /**
     * @return The prefix with the symbol, {@link SiPrefix#NONE} if there is none.
     */
    private static SiPrefix prefixOf(final String symbol) {
        if(GREEK_MU.equals(symbol)) {
            return SiPrefix.MICRO;
        }

        final SiPrefix prefix = SiPrefix.get(symbol);

        return prefix == null ? SiPrefix.NONE : prefix;
    }

    /**
     * @return The spellings of a prefix for a message, e.g. {@code µ (or μ)} for micro.
     */
    private static String spellings(final SiPrefix prefix) {
        final String symbol = prefix.getLiteral();

        return prefix == SiPrefix.MICRO ? symbol + " (or " + GREEK_MU + ")" : symbol;
    }

    @Override
    public String toString(final SiPrefix value) {
        if(value == null || value == SiPrefix.NONE) {
            throw new ValueConverterException("The SI prefix " + value + " has no symbol.", null, null);
        }

        return value.getLiteral();
    }

    @Override
    public SiPrefix toValue(final String string, final INode node) {
        final SiPrefix prefix = prefixOf(string);
        if(prefix == SiPrefix.NONE) {
            final String message = unknownPrefixMessage(string);
            throw new ValueConverterException(message, node, null);
        }

        return prefix;
    }

    /**
     * @return The message for a name after a number that is no SI prefix, with the allowed
     *   symbols and a hint at the likely mistake: the name follows a missing {@code ;}.
     */
    private static String unknownPrefixMessage(final String string) {
        final String allowed = SiPrefix.VALUES.stream()
                                              .filter(prefix -> prefix != SiPrefix.NONE)
                                              .map(SiPrefixConverter::spellings)
                                              .collect(Collectors.joining(", "));

        return "Unknown SI prefix '" + string + "'. Allowed: " + allowed + ". Is a ';' missing before '" + string
               + "'?";
    }
}
