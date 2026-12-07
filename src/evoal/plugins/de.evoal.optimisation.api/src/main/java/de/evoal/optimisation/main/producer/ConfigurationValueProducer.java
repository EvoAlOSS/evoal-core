package de.evoal.optimisation.main.producer;

import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.enterprise.inject.Typed;
import jakarta.enterprise.inject.spi.InjectionPoint;
import jakarta.inject.Inject;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.cdi.ConfigurationValue;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.languages.model.base.definitions.Definition;
import de.evoal.languages.model.interpreter.numeric.NumericConversions;
import de.evoal.models.v202704.core.Configuration;
import de.evoal.models.v202704.optimisation.model.OptimisationModule;

import de.evoal.optimisation.api.board.OptimisationBlackboardEntries;

/**
 * Produces the values of the configuration of the run that components inject with
 *   {@link ConfigurationValue}. The value is looked up by the path {@code access} in the runtime
 *   model of the blackboard entry {@code entry}. Numbers are converted to the type of the
 *   injection point with {@link NumericConversions}.
 */
@ApplicationScoped
@Slf4j
public class ConfigurationValueProducer {
    @Inject
    private AttributeHelper helper;

    /**
     * @return The exception for a configuration value that does not fit its injection point.
     */
    private static IllegalArgumentException cannotInject(final String access,
                                                         final String type,
                                                         final IllegalArgumentException cause) {
        final String reason = cause.getMessage();

        return new IllegalArgumentException("The configuration value '" + access + "' cannot be injected as "
                                            + type + ": " + reason, cause);
    }

    /**
     * @param ip The injection point with its {@link ConfigurationValue}.
     * @param board The blackboard with the configuration.
     * @return The configuration value as a {@code Boolean}.
     */
    @Produces
    @ConfigurationValue(entry = OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION, access = "")
    public Boolean injectBooleanValue(final InjectionPoint ip, final Blackboard board) {
        return valueAt(ip, board);
    }

    /**
     * @param ip The injection point with its {@link ConfigurationValue}.
     * @param board The blackboard with the configuration.
     * @return The configuration value as a {@link Configuration}.
     */
    @Produces
    @Typed(Configuration.class)
    @ConfigurationValue(entry = OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION, access = "")
    public Configuration injectConfigurationValue(final InjectionPoint ip, final Blackboard board) {
        return valueAt(ip, board);
    }

    /**
     * @param ip The injection point with its {@link ConfigurationValue}.
     * @param board The blackboard with the configuration.
     * @return The configuration value as a list of definitions.
     */
    @Produces
    @ConfigurationValue(entry = OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION, access = "")
    public List<Definition> injectDefinitionListValue(final InjectionPoint ip, final Blackboard board) {
        return valueAt(ip, board);
    }

    /**
     * @return The configuration value as {@code Double}.
     * @throws IllegalArgumentException if the value is not a number.
     */
    @Produces
    @ConfigurationValue(entry = OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION, access = "")
    public Double injectDoubleValue(final InjectionPoint ip, final Blackboard board) {
        final ConfigurationValue value = ip.getAnnotated().getAnnotation(ConfigurationValue.class);
        final String entry = value.entry();
        final OptimisationModule model = board.get(entry);
        final String access = value.access();
        final Object number = lookup(model, access);

        return toDouble(number, access);
    }

    /**
     * @param ip The injection point with its {@link ConfigurationValue}.
     * @param board The blackboard with the configuration.
     * @return The configuration value as an enumeration literal.
     */
    @Produces
    @Typed(EEnumLiteral.class)
    @ConfigurationValue(entry = OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION, access = "")
    public EEnumLiteral injectEnumLiteralValue(final InjectionPoint ip, final Blackboard board) {
        return valueAt(ip, board);
    }

    /**
     * @param ip The injection point with its {@link ConfigurationValue}.
     * @param board The blackboard with the configuration.
     * @return The configuration value as a list of objects.
     */
    @Produces
    @ConfigurationValue(entry = OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION, access = "")
    public List<EObject> injectEObjectListValue(final InjectionPoint ip, final Blackboard board) {
        return valueAt(ip, board);
    }

    /**
     * @param ip The injection point with its {@link ConfigurationValue}.
     * @param board The blackboard with the configuration.
     * @return The configuration value as an object.
     */
    @Produces
    @ConfigurationValue(entry = OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION, access = "")
    public EObject injectEObjectValue(final InjectionPoint ip, final Blackboard board) {
        return valueAt(ip, board);
    }

    /**
     * @return The configuration value as {@code Integer}, converted without losing information.
     * @throws IllegalArgumentException if the value does not fit an {@code Integer}.
     */
    @Produces
    @ConfigurationValue(entry = OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION, access = "")
    public Integer injectIntegerValue(final InjectionPoint ip, final Blackboard board) {
        final ConfigurationValue value = ip.getAnnotated().getAnnotation(ConfigurationValue.class);
        final String entry = value.entry();
        final OptimisationModule model = board.get(entry);
        final String access = value.access();
        final Object number = lookup(model, access);

        return toInteger(number, access);
    }

    /**
     * @param ip The injection point with its {@link ConfigurationValue}.
     * @param board The blackboard with the configuration.
     * @return The configuration value as a {@code String}.
     */
    @Produces
    @ConfigurationValue(entry = OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION, access = "")
    public String injectStringValue(final InjectionPoint ip, final Blackboard board) {
        return valueAt(ip, board);
    }

    /**
     * Looks up a configuration value.
     *
     * @param model The runtime model of the configuration.
     * @param access The path of the value, e.g. {@code algorithm.size}.
     * @return The value.
     */
    public <T> T lookup(final OptimisationModule model, final String access) {
        log.debug("Looking up configuration value {}", access);

        return helper.lookup(model, access);
    }

    /**
     * Converts a configuration value to a {@code Double} injection point.
     *
     * @param number The configuration value, a number of any numeric type or {@code null}.
     * @param access The path of the configuration value, for the error message.
     * @return The value as {@code Double}, {@code null} for {@code null}.
     * @throws IllegalArgumentException if the value is not a number.
     */
    private static Double toDouble(final Object number, final String access) {
        if(number == null) {
            return null;
        }

        try {
            return NumericConversions.toDouble(number);
        } catch(final IllegalArgumentException e) {
            throw cannotInject(access, "a double", e);
        }
    }

    /**
     * Converts a configuration value to an {@code Integer} injection point without losing
     *   information, e.g. a {@code Long} or the {@code Double} {@code 2.0}.
     *
     * @param number The configuration value, a number of any numeric type or {@code null}.
     * @param access The path of the configuration value, for the error message.
     * @return The value as {@code Integer}, {@code null} for {@code null}.
     * @throws IllegalArgumentException if the value is not a number, not integral or exceeds the
     *   {@code int} range.
     */
    private static Integer toInteger(final Object number, final String access) {
        if(number == null) {
            return null;
        }

        try {
            return NumericConversions.toInteger(number);
        } catch(final IllegalArgumentException e) {
            throw cannotInject(access, "an integer", e);
        }
    }

    /**
     * Looks up the configuration value of an injection point.
     *
     * @param ip The injection point with its {@link ConfigurationValue}.
     * @param board The blackboard with the configuration.
     * @return The value.
     */
    private <T> T valueAt(final InjectionPoint ip, final Blackboard board) {
        final ConfigurationValue value = ip.getAnnotated().getAnnotation(ConfigurationValue.class);
        final String entry = value.entry();
        final OptimisationModule model = board.get(entry);
        final String access = value.access();

        return lookup(model, access);
    }
}
