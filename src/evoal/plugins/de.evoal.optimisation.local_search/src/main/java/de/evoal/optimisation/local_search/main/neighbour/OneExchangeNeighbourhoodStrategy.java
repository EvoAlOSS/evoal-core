package de.evoal.optimisation.local_search.main.neighbour;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.random.RandomGenerator;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.ecore.info.FeatureScales;
import de.evoal.core.api.ecore.misc.EClassifierHelper;
import de.evoal.core.api.random.RandomService;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.core.api.utils.Requirements;
import de.evoal.languages.v202704.base.definitions.ScaleType;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.optimisation.local_search.api.neighbour.NeighbourChoosingStrategy;

/**
 * The one-exchange neighbourhood of a candidate (DL type {@code 'one-exchange-neighbourhood'}): every
 *   neighbour differs from the candidate in the value of exactly one feature (Hutter et al. 2009, Hutter
 *   et al. 2011, Hoos and Stützle 2005). A nominal enum gets every other literal, an ordinal enum the next
 *   and the previous one, a boolean the other value, and a number the values of its
 *   {@link NumberNeighbours}.
 * <p>
 * The new values of all features are known before the first neighbour is evaluated, so the random numbers of
 *   {@link GaussianSamples} do not depend on how many neighbours the search evaluates. The random order draws
 *   one number for each neighbour that the search asks for. The candidate is only copied for such a neighbour.
 * <p>
 * {@link #randomNeighbour(TypedEObject)} chooses uniformly from all neighbours (van Laarhoven, Aarts and
 *   Lenstra 1992).
 */
@Dependent
@Named(OneExchangeNeighbourhoodStrategy.NAME)
public class OneExchangeNeighbourhoodStrategy implements NeighbourChoosingStrategy {
    /**
     * The name of the literal {@code fixed} of the DL enum {@code 'neighbour-order'}.
     */
    private static final String FIXED_ORDER = "fixed";

    /**
     * The CDI name of the strategy and the start of the name of its random stream.
     */
    static final String NAME = "de.evoal.optimisation.local_search.optimisation.one-exchange-neighbourhood";

    @Inject
    private AttributeHelper helper;

    /**
     * Creates the new values of the numbers.
     */
    private NumberNeighbours numberNeighbours;

    /**
     * The generator of the random order and of {@link #randomNeighbour}.
     */
    private RandomGenerator random;

    /**
     * Whether {@link #neighbours} returns the neighbours in a random order ({@code 'neighbour-order'}).
     */
    private boolean randomOrder;

    @Inject
    private RandomService randomService;

    @Inject @Named("search-space")
    private Space space;

    public OneExchangeNeighbourhoodStrategy() {
    }

    /**
     * @param space The search space.
     * @param numberNeighbours Creates the new values of the numbers.
     * @param randomOrder Whether the neighbours have a random order.
     * @param random The generator of the random order and of the random neighbour.
     */
    OneExchangeNeighbourhoodStrategy(final Space space,
                                     final NumberNeighbours numberNeighbours,
                                     final boolean randomOrder,
                                     final RandomGenerator random) {
        this.space = space;
        this.numberNeighbours = numberNeighbours;
        this.randomOrder = randomOrder;
        this.random = random;
    }

    /**
     * @return The exchanges that lead to the neighbours of the candidate, in the order of the features.
     */
    private List<Exchange> exchangesOf(final TypedEObject candidate) {
        return space.stream()
                    .flatMap(feature -> exchangesOf(feature, candidate))
                    .toList();
    }

    private Stream<Exchange> exchangesOf(final EStructuralFeature feature, final TypedEObject candidate) {
        final Object current = candidate.eGet(feature);
        final List<?> values = valuesAround(feature, current);

        return values.stream()
                     .map(value -> new Exchange(feature, value));
    }

    @Override
    public OneExchangeNeighbourhoodStrategy init(final EObject configuration) {
        space.forEach(OneExchangeNeighbourhoodStrategy::requireSupportedType);

        numberNeighbours = BeanFactory.createComponentForAttribute(NumberNeighbours.class,
                                                                   configuration,
                                                                   "number-neighbours");

        final EEnumLiteral order = helper.lookup(configuration, "neighbour-order");
        final String orderName = order.getName();
        randomOrder = !FIXED_ORDER.equals(orderName);

        final String streamName = RandomService.streamName(NAME, configuration);
        random = randomService.random(streamName);

        return this;
    }

    /**
     * @return The other literals of a nominal enum, the next and the previous literal of an ordinal one.
     */
    private static List<EEnumLiteral> literalsAround(final EStructuralFeature feature,
                                                     final EEnum type,
                                                     final Object current) {
        final int position = EClassifierHelper.toNumber(current).intValue();
        final boolean isOrdinal = FeatureScales.scaleOf(feature) == ScaleType.ORDINAL;
        if(!isOrdinal) {
            return type.getELiterals()
                       .stream()
                       .filter(literal -> literal.getValue() != position)
                       .toList();
        }

        final int nextPosition = position + 1;
        final int previousPosition = position - 1;
        final EEnumLiteral next = type.getEEnumLiteral(nextPosition);
        final EEnumLiteral previous = type.getEEnumLiteral(previousPosition);

        return Stream.of(next, previous)
                     .filter(Objects::nonNull)
                     .toList();
    }

    @Override
    public Stream<TypedEObject> neighbours(final TypedEObject candidate) {
        final List<Exchange> exchanges = exchangesOf(candidate);
        final int numberOfExchanges = exchanges.size();
        final IntStream indices = randomOrder ? RandomOrder.of(numberOfExchanges, random)
                                              : IntStream.range(0, numberOfExchanges);

        return indices.mapToObj(exchanges::get)
                      .map(exchange -> toNeighbour(candidate, exchange));
    }

    @Override
    public Optional<TypedEObject> randomNeighbour(final TypedEObject candidate) {
        final List<Exchange> exchanges = exchangesOf(candidate);
        if(exchanges.isEmpty()) {
            return Optional.empty();
        }

        final int numberOfExchanges = exchanges.size();
        final int index = random.nextInt(numberOfExchanges);
        final Exchange exchange = exchanges.get(index);
        final TypedEObject neighbour = toNeighbour(candidate, exchange);

        return Optional.of(neighbour);
    }

    /**
     * @throws IllegalArgumentException if the neighbourhood has no neighbours for the type of the feature.
     */
    private static void requireSupportedType(final EStructuralFeature feature) {
        final EClassifier type = feature.getEType();
        final boolean isSupported = type instanceof EEnum
                                    || EClassifierHelper.isBoolean(type)
                                    || EClassifierHelper.isNumeric(type);
        Requirements.requireTrue(isSupported,
                                 () -> "'one-exchange-neighbourhood' supports numbers, booleans and enums, but '"
                                       + feature.getName() + "' is none of them.");
    }

    /**
     * @return A copy of the candidate with the exchanged value.
     */
    private TypedEObject toNeighbour(final TypedEObject candidate, final Exchange exchange) {
        final TypedEObject neighbour = space.newEObject();
        for(final EStructuralFeature feature : space) {
            final Object value = candidate.eGet(feature);
            neighbour.eSet(feature, value);
        }

        neighbour.eSet(exchange.feature(), exchange.value());

        return neighbour;
    }

    /**
     * @return The values of the feature in the neighbours of a candidate with the current value.
     */
    private List<?> valuesAround(final EStructuralFeature feature, final Object current) {
        final EClassifier type = feature.getEType();

        if(type instanceof EEnum eEnum) {
            return literalsAround(feature, eEnum, current);
        }

        if(EClassifierHelper.isBoolean(type)) {
            final boolean otherValue = !(Boolean) current;

            return List.of(otherValue);
        }

        return numberNeighbours.valuesAround(feature, current);
    }

    /**
     * What a neighbour changes.
     *
     * @param feature The feature.
     * @param value Its new value.
     */
    private record Exchange(EStructuralFeature feature, Object value) {}
}
