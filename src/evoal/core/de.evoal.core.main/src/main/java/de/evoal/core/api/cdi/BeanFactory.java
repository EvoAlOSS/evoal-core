package de.evoal.core.api.cdi;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import jakarta.enterprise.inject.spi.Bean;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import org.apache.deltaspike.core.api.provider.BeanProvider;

import org.eclipse.emf.ecore.EObject;

import de.evoal.models.core.cdi.EvoalComponent;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.models.core.utils.FQNProvider;
import de.evoal.models.v202704.core.Configuration;

import de.evoal.core.api.dynamic.ConfigurationPath;
import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.core.api.utils.Requirements;
import de.evoal.core.api.validation.model.Validator;


/**
 * Deltaspike wrapper for reducing dependencies in extensions.
 */
@Slf4j
public final class BeanFactory {
    /**
     * Orders beans by the fully-qualified name of their bean class.
     */
    static final Comparator<Bean<?>> BY_CLASS_NAME = Comparator.comparing(bean -> bean.getBeanClass().getName());

    /**
     * For generating fully qualified names.
     */
    private static final FQNProvider NAMES = new FQNProvider();

    private BeanFactory() {
    }

    /**
     * Creates bean of the given {@code type}.
     *
     * @param type Class of the bean type.
     * @return A valid bean instance.
     *
     * @param <T> Type literal of the bean.
     */
    public static <T> @NonNull T create(final Class<T> type) {
        Requirements.requireNotNull(type);

        log.debug("Creating bean of type {}.", type);
        try {
            return BeanProvider.getContextualReference(type);
        } catch(final IllegalStateException | IllegalArgumentException e) {
            final String message = "Cannot create a bean of type '" + type.getName() + "'. " + knownBeansOf(type);
            throw failure(e, message);
        }
    }

    /**
     * @return The same kind of exception as the cause, with the message.
     */
    private static RuntimeException failure(final RuntimeException cause, final String message) {
        if(cause instanceof IllegalArgumentException) {
            return new IllegalArgumentException(message, cause);
        }

        return new IllegalStateException(message, cause);
    }

    /**
     * @return The sentence that names the known beans of the type, for an error message.
     */
    private static <T> String knownBeansOf(final Class<T> type) {
        final Set<Bean<T>> beans = BeanProvider.getBeanDefinitions(type, true, true);
        final String names = beans.stream()
                                  .map(Bean::getName)
                                  .filter(Objects::nonNull)
                                  .sorted()
                                  .collect(Collectors.joining(", "));

        return "Known beans of type '" + type.getName() + "': " + names + ".";
    }

    /**
     * Returns an instance of the given {@code type} and the given {@code name}.
     * If necessary, the instance is created.
     *
     * @param name Name of the instance.
     * @param type Type of the instance
     * @param <T> The actual type
     * @return A valid instance
     */
    public static <T> T create(final String name, final Class<T> type) {
        Requirements.requireNotNull(name);
        Requirements.requireNotNull(type);

        log.debug("Creating bean of type '{}' with name '{}'.", type, name);

        try {
            return BeanProvider.getContextualReference(name, false, type);
        } catch(final IllegalStateException | IllegalArgumentException e) {
            final String message = "Cannot create the bean '" + name + "' of type '" + type.getName() + "'. "
                                   + knownBeansOf(type);
            throw failure(e, message);
        }
    }

    /**
     * Creates the component of the given name and initialises it with its configuration.
     *
     * @param type The component type.
     * @param name The CDI name of the component.
     * @param configuration The configuration of the component.
     * @return The initialised component, the result of its {@code init}.
     * @throws IllegalArgumentException if the configuration cannot configure the component type.
     * @throws IllegalStateException if the component cannot be initialised, with the
     *   {@link InitializationException} as cause.
     */
    public static <T extends EvoalComponent<T>> T createComponent(final Class<T> type, final String name, final EObject configuration) {
        return createComponent(type, name, configuration, BeanFactory::noPreparation);
    }

    /**
     * Creates the component of the given name, prepares it and initialises it with its
     *   configuration.
     *
     * @param type The component type.
     * @param name The CDI name of the component.
     * @param configuration The configuration of the component.
     * @param preInit Prepares the component before its {@code init}.
     * @return The initialised component, the result of its {@code init}.
     * @throws IllegalArgumentException if the configuration cannot configure the component type.
     * @throws IllegalStateException if the component cannot be initialised, with the
     *   {@link InitializationException} as cause.
     */
    public static <T extends EvoalComponent<T>> T createComponent(final Class<T> type, final String name,
                                                                  final EObject configuration,
                                                                  final Consumer<T> preInit) {
        Requirements.requireNotNull(configuration);
        Requirements.requireNotNull(preInit);

        final T instance = create(name, type);
        checkConfiguration(type, configuration);
        preInit.accept(instance);

        try {
            return instance.init(configuration);
        } catch(final InitializationException e) {
            final String path = ConfigurationPath.of(configuration);
            throw new IllegalStateException("Cannot initialise the component '" + name
                                            + "' of the configuration '" + path + "': "
                                            + e.getMessage(), e);
        }
    }

    public static <T extends EvoalComponent<T>> T createComponent(final Class<T> type, final EObject configuration,
                                                                  final String suffix,
                                                                  final Consumer<T> preInit) {
        final String name = nameOf(configuration) + suffix;

        return createComponent(type, name, configuration, preInit);
    }

    public static <T extends EvoalComponent<T>> T createComponent(final Class<T> type, final EObject configuration) {
        final String name = nameOf(configuration);

        return createComponent(type, name, configuration);
    }

    public static <T extends EvoalComponent<T>> T createComponent(final Class<T> type, final EObject configuration, final Consumer<T> preInit) {
        final String name = nameOf(configuration);

        return createComponent(type, name, configuration, preInit);
    }

    public static <T extends EvoalComponent<T>> T createComponent(final Class<T> type, final EObject configuration, final String nameSuffix) {
        final String name = nameOf(configuration) + nameSuffix;

        return createComponent(type, name, configuration);
    }

    /**
     * @return The CDI name of the component that the configuration configures, the fully
     *   qualified name of its DL type.
     */
    private static String nameOf(final EObject configuration) {
        Requirements.requireNotNull(configuration);

        return NAMES.get(configuration);
    }

    private static <T> void noPreparation(final T instance) {
    }

    public static <T extends EvoalComponent<T>> T createComponentForAttribute(final Class<T> type, final EObject configuration, final String attributeName) {
        final AttributeHelper helper = BeanFactory.create(AttributeHelper.class);
        final Configuration child = helper.lookup(configuration, attributeName);

        return createComponent(type, child);
    }

    /**
     * Checks that the configuration is an instance of the DL type that configures components
     *   of the given type (see {@link DynamicEClassProvider#findConfiguringType(Class)}).
     *
     * @param type The component type.
     * @param configuration The configuration passed to the component.
     *
     * @throws IllegalArgumentException if the configuration is not an instance of the configuring DL type.
     */
    private static void checkConfiguration(final Class<?> type, final EObject configuration) {
        final Optional<String> expected = BeanProvider.getContextualReference(DynamicEClassProvider.class)
                                                      .findConfiguringType(type);
        if(expected.isEmpty()) {
            return;
        }

        if(!(configuration instanceof Configuration)) {
            log.warn("Unable to check configuration '{}' of component type '{}', since it is no DL configuration.", configuration.eClass().getName(), type.getName());
            return;
        }

        if(!DynamicEClassProvider.isInstanceOf(configuration, expected.get())) {
            throw new IllegalArgumentException("Configuration of type '" + DynamicEClassProvider.dlTypeOf(configuration) + "' cannot configure a component of type '" + type.getName() + "', which requires a configuration of type '" + expected.get() + "'.");
        }
    }

    public static <T> T injectFields(final T instance) {
        return BeanProvider.injectFields(instance);
    }

    /**
     * Creates a reference to every bean of a validator type.
     *
     * @param clazz The validator type.
     * @return The validators, ordered by the name of their bean class. The order does not depend
     *   on the order in which the CDI container finds the beans.
     */
    public static <T extends Validator> List<? extends T> createComponents(final Class<T> clazz) {
        final List<Bean<T>> beans = BeanProvider.getBeanDefinitions(clazz, true, true)
                                                .stream()
                                                .sorted(BY_CLASS_NAME)
                                                .toList();
        beans.forEach(bean -> log.debug("Creating bean {}.", bean.getBeanClass().getSimpleName()));

        return beans.stream()
                    .map(bean -> BeanProvider.getContextualReference(clazz, bean))
                    .toList();
    }
}
