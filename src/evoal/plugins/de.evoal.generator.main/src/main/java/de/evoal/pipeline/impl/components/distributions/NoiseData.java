package de.evoal.pipeline.impl.components.distributions;

import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.NonNull;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.pipeline.api.distribution.Distribution;
import de.evoal.pipeline.api.distribution.DistributionFactory;
import de.evoal.pipeline.api.model.CalculatingComponent;
import de.evoal.pipeline.api.model.PipelineComponentImpl;

/**
 * The step {@code 'noise-data'}: adds the values of its distributions to the written data of a row, in the
 *   order of the distributions and their values.
 */
@Dependent
@Named("de.evoal.pipeline.distributions.noise-data")
public class NoiseData extends CalculatingComponent {
    /**
     * The different distributions to apply.
     */
    private List<Distribution> distributions;

    @Inject
    private DistributionFactory factory;

    @Override
    public @NonNull TypedEObject apply(@NonNull TypedEObject object) {
        final Iterator<EStructuralFeature> iterator = getWrites().iterator();
        int distributionIndex = 0;
        int sampleIndex = 0;
        double [] sample = distributions.get(distributionIndex).sample();

        while(iterator.hasNext()) {
            final EStructuralFeature feature = iterator.next();

            if(sampleIndex == sample.length) {
                sampleIndex = 0;
                distributionIndex += 1;
                sample = distributions.get(distributionIndex).sample();
            }

            object.eSet(feature, object.eGetAsDouble(feature) + sample[sampleIndex++]);
        }

        return object;
    }

    /**
     * Sets the distributions, e.g., for tests.
     *
     * @throws InitializationException if a distribution draws the literals of an enum.
     */
    void configure(final List<Distribution> distributions) throws InitializationException {
        if(distributions.stream().anyMatch(NoiseData::drawsLiterals)) {
            throw new InitializationException("'noise-data' adds numbers, so its distributions cannot draw the "
                                              + "literals of an enum.");
        }

        this.distributions = distributions;
    }

    private static boolean drawsLiterals(final Distribution distribution) {
        return IntStream.range(0, distribution.dimension())
                        .mapToObj(distribution::enumOf)
                        .anyMatch(Optional::isPresent);
    }

    @Override
    public PipelineComponentImpl init(final EObject configuration) throws InitializationException {
        super.init(configuration);

        final List<Distribution> distributions = factory.readDistributions(configuration, "distributions");
        configure(distributions);

        return this;
    }
}
