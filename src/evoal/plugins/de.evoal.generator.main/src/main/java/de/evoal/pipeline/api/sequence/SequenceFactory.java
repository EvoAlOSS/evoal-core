package de.evoal.pipeline.api.sequence;

import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.utils.AttributeHelper;

/**
 * Creates the sequences of a configuration, e.g. those of 'sequence-generator', each with the component that its DL
 *   type names.
 */
@ApplicationScoped
public class SequenceFactory {
    @Inject
    private AttributeHelper helper;

    /**
     * @param instance The configuration with the sequences.
     * @param name The name of the attribute that holds them.
     * @return The sequences, configured, in the order of the attribute.
     */
    public List<Sequence> readSequence(final EObject instance, final String name) {
        final List<EObject> sequences = helper.lookup(instance, name);

        return sequences.stream()
                .map(i -> BeanFactory.createComponent(Sequence.class, i))
                .toList();
    }
}
