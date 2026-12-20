package de.evoal.surrogate.main.gof.rmse;

import de.evoal.languages.v202704.base.definitions.DefinitionsFactory;
import de.evoal.languages.v202704.base.definitions.EnumDefinition;
import de.evoal.languages.v202704.base.definitions.EnumLiteralDefinition;

/**
 * Creates the arguments of {@code rrse(enum 'reference-mean' mean)} as a run passes them: a literal of
 *   the enum {@code 'reference-mean'}.
 */
public final class RRSECalculatorArguments {
    private RRSECalculatorArguments() {
    }

    /**
     * @param literal The name of the literal, {@code assessment} or {@code training}.
     * @return The arguments of the call.
     */
    public static Object[] mean(final String literal) {
        final EnumDefinition definition = DefinitionsFactory.eINSTANCE.createEnumDefinition();
        definition.setName("reference-mean");
        final EnumLiteralDefinition result = DefinitionsFactory.eINSTANCE.createEnumLiteralDefinition();
        result.setName(literal);
        definition.getLiterals().add(result);

        return new Object[] {result};
    }
}
