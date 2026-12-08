package de.evoal.pipeline.api.model;

import java.util.List;
import java.util.stream.Stream;

import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.models.core.exceptions.InitializationException;

/**
 * A component that calculates with numbers, e.g. a benchmark. The data it reads and writes cannot
 *   be enums.
 */
public abstract class CalculatingComponent extends PipelineComponentImpl {
    /**
     * @throws InitializationException if the component reads or writes the data of an enum.
     */
    @Override
    public PipelineComponentImpl init(final EObject configuration) throws InitializationException {
        super.init(configuration);

        final List<String> enums = Stream.concat(getReads().stream(), getWrites().stream())
                                         .filter(feature -> feature.getEType() instanceof EEnum)
                                         .map(EStructuralFeature::getName)
                                         .distinct()
                                         .toList();

        if(!enums.isEmpty()) {
            final String name = configuration.eClass().getName();
            throw new InitializationException("'" + name + "' calculates with numbers and cannot use the enum data "
                                              + enums + ".");
        }

        return this;
    }
}
