package de.evoal.pipeline.impl.components.distributions;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.NonNull;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.ecore.misc.EClassifierHelper;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.pipeline.api.distribution.Distribution;
import de.evoal.pipeline.api.distribution.DistributionFactory;
import de.evoal.pipeline.api.model.CalculatingComponent;
import de.evoal.pipeline.api.model.PipelineComponentImpl;

/**
 * The step {@code 'noise-data'}: adds the i-th value of its distributions to the i-th read data and writes the sum
 *   into the i-th written data, in the order of the distributions and their values. It reads all values before it
 *   writes the first, so {@code reads [a, b] writes [b, a]} swaps them. Reading and writing the same data adds the
 *   noise in place. The data is real. evoal-lang checks the data and the values per sample before the run,
 *   {@link #init(EObject)} again for the Java API.
 */
@Dependent
@Named("de.evoal.pipeline.distributions.noise-data")
public class NoiseData extends CalculatingComponent {
    private static final String COMPONENT = "'noise-data'";

    /**
     * The different distributions to apply.
     */
    private List<Distribution> distributions;

    @Inject
    private DistributionFactory factory;

    /**
     * Adds the noise to the read data and writes the sums into the written data.
     */
    @Override
    public @NonNull TypedEObject apply(final @NonNull TypedEObject object) {
        final double [] sums = new double[getReads().size()];
        int index = 0;
        for(final Distribution distribution : distributions) {
            for(final double noise : distribution.sample()) {
                sums[index] = noise;
                ++index;
            }
        }

        index = 0;
        for(final EStructuralFeature read : getReads()) {
            sums[index] += object.eGetAsDouble(read);
            ++index;
        }

        index = 0;
        for(final EStructuralFeature written : getWrites()) {
            object.eSet(written, sums[index]);
            ++index;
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

    /**
     * @throws InitializationException if the step reads another number of data than it writes, uses data that is
     *   not real, if a distribution draws the literals of an enum or if the distributions do not give one value per
     *   written data.
     */
    @Override
    public PipelineComponentImpl init(final EObject configuration) throws InitializationException {
        super.init(configuration);

        final int read = getReads().size();
        final int written = getWrites().size();
        if(read != written) {
            throw new InitializationException(COMPONENT + " reads " + read + " data, but writes " + written + " data. "
                                              + "It adds the i-th noise to the i-th read data and writes the sum "
                                              + "into the i-th written data.");
        }

        final List<EStructuralFeature> data = Stream.concat(getReads().stream(), getWrites().stream())
                                                    .distinct()
                                                    .toList();
        for(final EStructuralFeature feature : data) {
            if(!EClassifierHelper.isDouble(feature.getEType())) {
                throw new InitializationException(COMPONENT + " adds real numbers, but '" + feature.getName()
                                                  + "' is no real data.");
            }
        }

        final List<Distribution> distributions = factory.readDistributions(configuration, "distributions");
        configure(distributions);

        final int values = distributions.stream()
                                        .mapToInt(Distribution::dimension)
                                        .sum();
        if(values != written) {
            throw new InitializationException(COMPONENT + " writes " + written + " data, but its distributions give "
                                              + values + " values per sample.");
        }

        return this;
    }
}
