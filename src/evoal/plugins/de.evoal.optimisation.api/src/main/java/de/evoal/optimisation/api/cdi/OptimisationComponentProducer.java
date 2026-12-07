package de.evoal.optimisation.api.cdi;

import java.lang.reflect.Type;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.Dependent;
import jakarta.enterprise.inject.Produces;
import jakarta.enterprise.inject.Typed;
import jakarta.enterprise.inject.spi.Annotated;
import jakarta.enterprise.inject.spi.InjectionPoint;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.cdi.Component;
import de.evoal.core.api.cdi.ComponentProducer;
import de.evoal.core.api.cdi.ConfigurationValue;
import de.evoal.models.core.cdi.EvoalComponent;
import de.evoal.models.v202704.optimisation.execution.OptimisationFunction;
import de.evoal.models.v202704.optimisation.model.OptimisationModule;

import de.evoal.optimisation.api.board.OptimisationBlackboardEntries;
import de.evoal.optimisation.api.model.OptimisationValueComparator;
import de.evoal.optimisation.main.producer.ConfigurationValueProducer;

/**
 * Produces the configured components of the optimisation: the component is created from the
 *   configuration that a path selects in the runtime model of a blackboard entry.
 */
@ApplicationScoped
public class OptimisationComponentProducer {
    @Inject
    private Blackboard board;

    @Inject
    private ComponentProducer producer;

    @Inject
    private ConfigurationValueProducer valueProducer;

    /**
     * @param clazz The type of the component.
     * @param entry The blackboard entry with the runtime model of the configuration.
     * @param access The path of the configuration of the component in the runtime model.
     * @return The component, initialised with its configuration.
     */
    public <T extends EvoalComponent<T>> T create(final Class<T> clazz, final String entry, final String access) {
        final OptimisationModule model = board.get(entry);
        final EObject configuration = valueProducer.lookup(model, access);

        return producer.create(clazz, configuration);
    }

    /**
     * @param ip An injection point with a {@link ConfigurationValue} annotation that names the
     *   blackboard entry and the path of the configuration.
     * @return The component of the type of the injection point, initialised with its
     *   configuration.
     */
    public <T extends EvoalComponent<T>> T create(final InjectionPoint ip) {
        final Annotated annotated = ip.getAnnotated();
        final ConfigurationValue annotation = annotated.getAnnotation(ConfigurationValue.class);
        final Type baseType = annotated.getBaseType();
        final String entry = annotation.entry();
        final String access = annotation.access();

        return create((Class<T>) baseType, entry, access);
    }

    /**
     * @param ip The injection point.
     * @return The comparator of the algorithm, {@code algorithm.comparator}.
     */
    @Produces
    @Dependent
    @Component
    public OptimisationValueComparator createComparator(final InjectionPoint ip) {
        return create(OptimisationValueComparator.class, OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION,
                      "algorithm.comparator");
    }

    /**
     * @param ip The injection point.
     * @return The optimisation function of the algorithm, {@code algorithm.optimisation-function}.
     */
    @Produces
    @Dependent
    @Component
    @Named("optimisation-function")
    @ConfigurationValue(entry = OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION,
                        access = "algorithm.optimisation-function")
    // OptimisationFunction is an EObject, which would clash with ConfigurationValueProducer
    @Typed(OptimisationFunction.class)
    public OptimisationFunction createOptimisationFunction(final InjectionPoint ip) {
        return create(OptimisationFunction.class, OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION,
                      "algorithm.optimisation-function");
    }
}
