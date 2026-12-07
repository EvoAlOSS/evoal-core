package de.evoal.core.api.cdi;

import lombok.extern.slf4j.Slf4j;

import de.evoal.languages.v202704.base.definitions.FunctionDefinition;
import de.evoal.models.core.utils.FQNProvider;

/**
 * Deltaspike wrapper for reducing dependencies in extension.
 */
@Slf4j
public final class FunctionFactory {
    /**
     * For generating fully qualified names.
     */
    private static final FQNProvider NAMES = new FQNProvider();

    private FunctionFactory() {
    }

    public static <T extends EvoalBuiltinFunction<T>> T createBuiltinFunction(final Class<T> type, final FunctionDefinition definition) {
        final String name = NAMES.get(definition);

        log.debug("Creating EvoAl builtin function {}", name);

        return BeanFactory.create(name, type);
    }
}
