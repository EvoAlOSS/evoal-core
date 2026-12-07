package de.evoal.optimisation.main.producer;

import java.io.File;
import java.util.Map;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.enterprise.inject.spi.InjectionPoint;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.cdi.BlackboardValue;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.optimisation.api.board.OptimisationBlackboardEntries;

/**
 * Produces the values of blackboard entries that components inject with
 *   {@link BlackboardValue}. The value of the entry named by the annotation is cast or converted
 *   to the type of the injection point.
 */
@ApplicationScoped
public class BlackboardValueProducer {
    /**
     * @return The object as the type of the injection point.
     */
    private <T> T castValue(final Object object) {
        return (T) object;
    }

    /**
     * @param ip The injection point with its {@link BlackboardValue}.
     * @param board The blackboard.
     * @return The value of the blackboard entry as an object.
     */
    @Produces
    @BlackboardValue(OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION)
    public TypedEObject injectEObject(final InjectionPoint ip, final Blackboard board) {
        final Object result = valueAt(ip, board);

        return castValue(result);
    }

    /**
     * @param ip The injection point with its {@link BlackboardValue}.
     * @param board The blackboard.
     * @return The value of the blackboard entry as a file.
     */
    @Produces
    @BlackboardValue(OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION)
    public File injectFileValue(final InjectionPoint ip, final Blackboard board) {
        final Object result = valueAt(ip, board);
        final String path = result.toString();

        return new File(path);
    }

    /**
     * @param ip The injection point with its {@link BlackboardValue}.
     * @param board The blackboard.
     * @return The value of the blackboard entry as an integer.
     * @throws IllegalArgumentException if the value is neither a number nor the text of an integer.
     */
    @Produces
    @BlackboardValue(OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION)
    public Integer injectIntegerValue(final InjectionPoint ip, final Blackboard board) {
        final BlackboardValue value = ip.getAnnotated().getAnnotation(BlackboardValue.class);
        final String entry = value.value();
        final Object result = board.get(entry);

        if(result instanceof Number number) {
            return number.intValue();
        } else if(result instanceof String text) {
            return parseInteger(entry, text);
        }

        throw new IllegalArgumentException("Unable to handle type " + result.getClass());
    }

    /**
     * @param ip The injection point with its {@link BlackboardValue}.
     * @param board The blackboard.
     * @return The value of the blackboard entry as a map.
     */
    @Produces
    @BlackboardValue(OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION)
    public Map<String, Object> injectMapValue(final InjectionPoint ip, final Blackboard board) {
        final Object result = valueAt(ip, board);

        return castValue(result);
    }

    /**
     * @param ip The injection point with its {@link BlackboardValue}.
     * @param board The blackboard.
     * @return The value of the blackboard entry as a space.
     */
    @Produces
    @BlackboardValue(OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION)
    public Space injectSpace(final InjectionPoint ip, final Blackboard board) {
        final Object result = valueAt(ip, board);

        return castValue(result);
    }

    /**
     * @param ip The injection point with its {@link BlackboardValue}.
     * @param board The blackboard.
     * @return The value of the blackboard entry as a string.
     */
    @Produces
    @BlackboardValue(OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION)
    public String injectStringValue(final InjectionPoint ip, final Blackboard board) {
        final Object result = valueAt(ip, board);

        return castValue(result);
    }

    /**
     * Parses the text of a blackboard entry as an integer.
     *
     * @param key The key of the blackboard entry.
     * @param text The value of the entry.
     * @return The integer.
     * @throws IllegalArgumentException if the text is not an integer, naming the key and the value.
     */
    private static Integer parseInteger(final String key, final String text) {
        try {
            return Integer.valueOf(text);
        } catch(final NumberFormatException e) {
            throw new IllegalArgumentException("The value '" + text + "' of '" + key + "' is not an integer.", e);
        }
    }

    /**
     * @param ip The injection point with its {@link BlackboardValue}.
     * @param board The blackboard.
     * @return The value of the blackboard entry the injection point names.
     */
    private static Object valueAt(final InjectionPoint ip, final Blackboard board) {
        final BlackboardValue value = ip.getAnnotated().getAnnotation(BlackboardValue.class);
        final String entry = value.value();

        return board.get(entry);
    }
}
