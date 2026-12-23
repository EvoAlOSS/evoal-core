package de.evoal.pipeline.impl.components.split;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.random.RandomService;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.pipeline.api.split.SplitPart;
import de.evoal.pipeline.api.split.SplitRounding;
import de.evoal.pipeline.api.split.SplitScheme;
import de.evoal.pipeline.api.split.SplitUnits;

/**
 * The hold-out method extended to several parts (DL type {@code 'random-split'}): the units of every stratum are
 *   shuffled with Fisher-Yates and dealt to the parts in their order, as many as {@link SplitRounding} gives each
 *   part of the stratum. The random numbers come from the stream {@code de.evoal.pipeline.split.random-split@<path>}
 *   of the {@link RandomService}, in this order: the order of equal remainders of the totals, the order of the
 *   strata in the rounding, then the shuffle of each stratum.
 */
@Slf4j
@Dependent
@Named(RandomSplit.NAME)
public class RandomSplit implements SplitScheme {
    /**
     * The CDI name of the scheme, which also names its random stream.
     */
    static final String NAME = "de.evoal.pipeline.split.random-split";

    /**
     * The name of the data of the groups, {@code null} for none.
     */
    private String groups;

    /**
     * The random stream of the scheme.
     */
    private RandomGenerator random;

    @Inject
    private RandomService randomService;

    /**
     * The name of the data of the strata, {@code null} for none.
     */
    private String strata;

    /**
     * Creates a scheme that is configured by {@link #init(EObject)}.
     */
    public RandomSplit() {
    }

    /**
     * Creates a configured scheme, e.g. for tests.
     *
     * @param random The random stream.
     * @param groups The name of the data of the groups, {@code null} for none.
     * @param strata The name of the data of the strata, {@code null} for none.
     */
    public RandomSplit(final @NonNull RandomGenerator random, final String groups, final String strata) {
        this.random = random;
        this.groups = groups;
        this.strata = strata;
    }

    @Override
    public int[] assign(final @NonNull List<TypedEObject> rows, final @NonNull List<SplitPart> parts) {
        final SplitUnits units = SplitUnits.of(rows, "random-split", groups, strata);
        final double[] shares = parts.stream()
                                     .mapToDouble(SplitPart::share)
                                     .toArray();
        final int[] tieOrder = permutation(parts.size());
        final int[] totals = SplitRounding.totals(units.numberOfUnits(), shares, tieOrder);
        final List<List<Integer>> unitsOfStrata = units.unitsOfStrata();
        final int[] sizes = unitsOfStrata.stream()
                                         .mapToInt(List::size)
                                         .toArray();
        final int[] strataOrder = permutation(sizes.length);
        final int[][] counts = SplitRounding.counts(sizes, shares, totals, strataOrder);

        final int[] partsOfUnits = new int[units.numberOfUnits()];
        for(int stratum = 0; stratum < sizes.length; ++stratum) {
            final List<Integer> unitsOfStratum = unitsOfStrata.get(stratum);
            final List<Integer> shuffled = new ArrayList<>(unitsOfStratum);
            shuffle(shuffled);
            deal(shuffled, counts[stratum], partsOfUnits);
            warnIfSmall(units, stratum, counts[stratum], parts);
        }

        return IntStream.range(0, rows.size())
                        .map(row -> partsOfUnits[units.unitOf(row)])
                        .toArray();
    }

    /**
     * Gives the units to the parts in their order, as many as the counts say.
     */
    static void deal(final List<Integer> units, final int[] counts, final int[] partsOfUnits) {
        int position = 0;
        for(int part = 0; part < counts.length; ++part) {
            for(int unit = 0; unit < counts[part]; ++unit) {
                final int index = units.get(position);
                partsOfUnits[index] = part;
                ++position;
            }
        }
    }

    @Override
    public RandomSplit init(final EObject configuration) throws InitializationException {
        groups = SplitData.nameOf(configuration, "groups");
        strata = SplitData.nameOf(configuration, "strata");
        final String stream = RandomService.streamName(NAME, configuration);
        random = randomService.random(stream);

        return this;
    }

    /**
     * @return A random permutation of 0, ..., size - 1 (Fisher-Yates).
     */
    private int[] permutation(final int size) {
        final List<Integer> values = IntStream.range(0, size)
                                              .boxed()
                                              .collect(Collectors.toCollection(ArrayList::new));
        shuffle(values);

        return values.stream()
                     .mapToInt(Integer::intValue)
                     .toArray();
    }

    /**
     * Shuffles the values with Fisher-Yates (Durstenfeld's form): from the last position down, each value is
     *   swapped with one at a random position up to it.
     */
    private void shuffle(final List<Integer> values) {
        for(int position = values.size() - 1; position > 0; --position) {
            final int other = random.nextInt(position + 1);
            final Integer value = values.get(position);
            final Integer otherValue = values.get(other);
            values.set(position, otherValue);
            values.set(other, value);
        }
    }

    /**
     * Warns about a stratum with fewer units than parts: some parts get no unit of it.
     */
    private static void warnIfSmall(final SplitUnits units, final int stratum, final int[] counts,
                                    final List<SplitPart> parts) {
        final int size = IntStream.of(counts)
                                  .sum();
        if(size >= parts.size()) {
            return;
        }

        final List<String> without = IntStream.range(0, parts.size())
                                              .filter(part -> counts[part] == 0)
                                              .mapToObj(parts::get)
                                              .map(SplitPart::description)
                                              .toList();
        final String stratumText = units.describeStratum(stratum);
        final String sizeText = units.unitsText(size);
        final String verb = without.size() == 1 ? "gets" : "get";
        final String withoutText = String.join(" and ", without);
        log.warn("'random-split': {} has only {}, fewer than the {} parts, so {} {} none of it.", stratumText,
                 sizeText, parts.size(), withoutText, verb);
    }
}
