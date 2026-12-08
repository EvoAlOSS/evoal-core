package de.evoal.optimisation.main.initial;

import java.util.List;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;
import java.util.stream.Stream;

import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.ecore.stream.EObjectStreamSupplier;
import de.evoal.core.api.random.RandomService;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.optimisation.api.model.InitialCandidatesProvider;

/**
 * Base of the initial populations of given candidates ({@code 'specify-candidates'},
 *   {@code 'candidates-from-file'}): the candidates are drawn uniformly with repetition
 *   ({@code random}), or one after the other, starting again after the last one.
 */
@Slf4j
public abstract class GivenInitialCandidates implements InitialCandidatesProvider {
    @Inject
    protected AttributeHelper helper;

    /**
     * Whether the candidates are drawn uniformly with repetition.
     */
    private boolean random;

    @Inject
    private RandomService randomService;

    @Inject
    @Named("search-space")
    protected Space searchSpace;

    /**
     * The name of the random stream of this instance ({@link RandomService#streamName}).
     */
    private String streamName;

    /**
     * Supplies the given candidates.
     */
    private EObjectStreamSupplier streamSupplier;

    /**
     * @param supplier The supplier of the given candidates.
     * @param searchSpace The space of the candidates.
     * @param source The source of the candidates, for the message.
     * @return The candidates with a value for every feature.
     * @throws IllegalStateException for the first candidate without a value for an enum.
     */
    static List<TypedEObject> candidatesOf(final EObjectStreamSupplier supplier,
                                           final Space searchSpace,
                                           final String source) {
        final List<TypedEObject> candidates = supplier.get().toList();
        requireEnumValues(candidates, searchSpace, source);

        return supplier.apply(searchSpace).toList();
    }

    @Override
    public Stream<TypedEObject> create() {
        final String source = getClass().getSimpleName();
        final List<TypedEObject> candidates = candidatesOf(streamSupplier, searchSpace, source);
        final RandomGenerator generator = random ? randomService.random(streamName) : null;

        return order(candidates, generator, source);
    }

    /**
     * @return A candidate drawn uniformly from the candidates.
     */
    private static TypedEObject drawnFrom(final List<TypedEObject> candidates, final RandomGenerator random) {
        final int size = candidates.size();
        final int index = random.nextInt(size);

        return candidates.get(index);
    }

    @Override
    public InitialCandidatesProvider init(final EObject configuration) {
        random = helper.lookup(configuration, "random");
        final String streamPrefix = stream();
        streamName = RandomService.streamName(streamPrefix, configuration);
        streamSupplier = supplier(configuration);

        return this;
    }

    /**
     * @param candidates The given candidates.
     * @param random The generator for drawing with repetition, {@code null} for one after the
     *   other.
     * @param source The source of the candidates, for the message.
     * @return An unlimited stream of the candidates.
     * @throws IllegalStateException if there are no candidates.
     */
    static Stream<TypedEObject> order(final List<TypedEObject> candidates,
                                      final RandomGenerator random,
                                      final String source) {
        if(candidates.isEmpty()) {
            throw new IllegalStateException("The initial population " + source + " has no candidates.");
        }

        if(random != null) {
            log.info("Drawing the given candidates uniformly with repetition.");
            final Supplier<TypedEObject> draw = () -> drawnFrom(candidates, random);
            final TypedEObject first = draw.get();

            return Stream.iterate(first, previous -> draw.get());
        }

        log.info("Taking the given candidates one after the other.");

        return Stream.iterate(0, i -> (i + 1) % candidates.size())
                     .map(candidates::get);
    }

    /**
     * @throws IllegalStateException for the first candidate without a value for an enum.
     */
    private static void requireEnumValues(final List<TypedEObject> candidates,
                                          final Space searchSpace,
                                          final String source) {
        for(final EStructuralFeature feature : searchSpace) {
            if(!(feature.getEType() instanceof EEnum)) {
                continue;
            }

            for(int i = 0; i < candidates.size(); ++i) {
                if(!candidates.get(i).eIsSet(feature)) {
                    throw new IllegalStateException("Candidate " + (i + 1) + " of the initial population " + source
                                                    + " has no value for '" + feature.getName() + "'.");
                }
            }
        }
    }

    /**
     * @return The CDI name of the source, the start of the name of its random stream.
     */
    protected abstract String stream();

    /**
     * @param configuration The configuration of the population.
     * @return The supplier of the given candidates.
     */
    protected abstract EObjectStreamSupplier supplier(EObject configuration);
}
