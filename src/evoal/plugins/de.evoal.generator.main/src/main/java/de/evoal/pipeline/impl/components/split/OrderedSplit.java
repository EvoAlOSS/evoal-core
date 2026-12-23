package de.evoal.pipeline.impl.components.split;

import java.util.List;
import java.util.stream.IntStream;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import lombok.NonNull;

import org.eclipse.emf.ecore.EObject;

import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.pipeline.api.split.SplitPart;
import de.evoal.pipeline.api.split.SplitRounding;
import de.evoal.pipeline.api.split.SplitScheme;
import de.evoal.pipeline.api.split.SplitUnits;

/**
 * The ordered split (DL type {@code 'ordered-split'}): the first units go to the first part, the next to the second,
 *   and so on, as many as {@link SplitRounding#totals} gives each part. Remainders of the same size go to the earlier
 *   part. It uses no random numbers.
 */
@Dependent
@Named(OrderedSplit.NAME)
public class OrderedSplit implements SplitScheme {
    /**
     * The CDI name of the scheme.
     */
    static final String NAME = "de.evoal.pipeline.split.ordered-split";

    /**
     * The name of the data of the groups, {@code null} for none.
     */
    private String groups;

    /**
     * Creates a scheme that is configured by {@link #init(EObject)}.
     */
    public OrderedSplit() {
    }

    /**
     * Creates a configured scheme, e.g. for tests.
     *
     * @param groups The name of the data of the groups, {@code null} for none.
     */
    public OrderedSplit(final String groups) {
        this.groups = groups;
    }

    @Override
    public int[] assign(final @NonNull List<TypedEObject> rows, final @NonNull List<SplitPart> parts) {
        final SplitUnits units = SplitUnits.of(rows, "ordered-split", groups, null);
        final double[] shares = parts.stream()
                                     .mapToDouble(SplitPart::share)
                                     .toArray();
        final int[] earlierFirst = IntStream.range(0, parts.size())
                                            .toArray();
        final int[] totals = SplitRounding.totals(units.numberOfUnits(), shares, earlierFirst);
        final int[] partsOfUnits = new int[units.numberOfUnits()];
        int unit = 0;
        for(int part = 0; part < totals.length; ++part) {
            for(int count = 0; count < totals[part]; ++count) {
                partsOfUnits[unit] = part;
                ++unit;
            }
        }

        return IntStream.range(0, rows.size())
                        .map(row -> partsOfUnits[units.unitOf(row)])
                        .toArray();
    }

    @Override
    public OrderedSplit init(final EObject configuration) throws InitializationException {
        groups = SplitData.nameOf(configuration, "groups");

        return this;
    }
}
