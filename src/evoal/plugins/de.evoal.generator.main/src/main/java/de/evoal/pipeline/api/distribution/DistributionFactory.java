package de.evoal.pipeline.api.distribution;

import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.utils.AttributeHelper;

/**
 * Creates the distributions of a configuration, e.g. those of 'distribution-based-data' or of
 *   'noise-data'.
 */
@ApplicationScoped
public class DistributionFactory {
    private DistributionFactory() {}

    /**
     * @param instance The configuration with the distributions.
     * @param name The name of the attribute that holds them.
     * @return The distributions, configured, in the order of the attribute.
     */
    public List<Distribution> readDistributions(final EObject instance, final String name) {
        final AttributeHelper helper = BeanFactory.create(AttributeHelper.class);

        final List<EObject> distributions = helper.lookup(instance, name);

        return distributions.stream()
                .map(i -> BeanFactory.createComponent(Distribution.class, i))
                .toList();
    }
}
