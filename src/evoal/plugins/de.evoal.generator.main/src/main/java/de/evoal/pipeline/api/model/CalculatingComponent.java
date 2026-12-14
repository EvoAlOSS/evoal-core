package de.evoal.pipeline.api.model;

import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Stream;

import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.models.core.exceptions.InitializationException;

/**
 * A component that calculates with numbers, e.g. a benchmark. The data it reads and writes cannot
 *   be enums or models.
 */
public abstract class CalculatingComponent extends PipelineComponentImpl {
    /**
     * @throws InitializationException if the component reads or writes the data of an enum or
     *   structured data.
     */
    @Override
    public PipelineComponentImpl init(final EObject configuration) throws InitializationException {
        super.init(configuration);

        final List<String> enums = namesOfData(feature -> feature.getEType() instanceof EEnum);
        requireNone(configuration, "enum", enums);
        final List<String> models = namesOfData(EReference.class::isInstance);
        requireNone(configuration, "structured", models);

        return this;
    }

    private List<String> namesOfData(final Predicate<EStructuralFeature> condition) {
        return Stream.concat(getReads().stream(), getWrites().stream())
                     .filter(condition)
                     .map(EStructuralFeature::getName)
                     .distinct()
                     .toList();
    }

    private static void requireNone(final EObject configuration, final String kind, final List<String> names)
            throws InitializationException {
        if(names.isEmpty()) {
            return;
        }

        final String component = configuration.eClass()
                                              .getName();
        throw new InitializationException("'" + component + "' calculates with numbers and cannot use the " + kind
                                          + " data " + names + ".");
    }
}
