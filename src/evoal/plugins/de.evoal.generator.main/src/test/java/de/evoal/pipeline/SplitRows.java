package de.evoal.pipeline;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.dynamic.EClassProvider;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.generator.GeneratorModule;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.pipeline.api.split.SplitPart;

/**
 * The rows of {@code split.ddl}: the reals {@code x} and {@code y}, the trace {@code trace} that a row belongs to,
 *   and the label {@code label} of the trace.
 */
public final class SplitRows {
    /**
     * The module that writes the data.
     */
    public final GeneratorModule module =
            LanguageHelper.loadFromClasspath("de/evoal/pipeline/test/split-write.generator");

    /**
     * The data of the module.
     */
    public final Space space;

    /**
     * Loads the module and creates its data.
     */
    public SplitRows() {
        final EClassProvider provider = new EClassProvider(new DynamicEClassProvider());
        final EClass type = provider.eClassFor(module);
        space = new Space(type);
    }

    private EStructuralFeature feature(final String name) {
        return space.find(name)
                    .orElseThrow();
    }

    /**
     * @param shares The shares of the parts.
     * @return The parts {@code part 1}, {@code part 2}, ... with the shares.
     */
    public static List<SplitPart> parts(final double... shares) {
        final List<SplitPart> parts = new ArrayList<>();
        for(int part = 0; part < shares.length; ++part) {
            final String description = "part " + (part + 1);
            parts.add(new SplitPart(description, shares[part]));
        }

        return parts;
    }

    /**
     * @return A row with the values, without {@code y} and without the data whose value is {@code null}.
     */
    public TypedEObject row(final double x, final Integer trace, final Integer label) {
        return row(x, null, trace, label);
    }

    /**
     * @return A row with the values, without the data whose value is {@code null}.
     */
    public TypedEObject row(final double x, final Double y, final Integer trace, final Integer label) {
        final TypedEObject row = space.newEObject();
        set(row, "x", x);
        set(row, "y", y);
        set(row, "trace", trace);
        set(row, "label", label);

        return row;
    }

    /**
     * @param traces The trace of every row.
     * @param labels The label of every row.
     * @return The rows, whose {@code x} is their position.
     */
    public List<TypedEObject> rows(final int[] traces, final int[] labels) {
        final List<TypedEObject> rows = new ArrayList<>();
        for(int position = 0; position < traces.length; ++position) {
            final TypedEObject row = row(position, traces[position], labels[position]);
            rows.add(row);
        }

        return rows;
    }

    private void set(final TypedEObject row, final String data, final Object value) {
        if(value != null) {
            final EStructuralFeature feature = feature(data);
            row.eSet(feature, value);
        }
    }

    /**
     * @return The value of the data in the row.
     */
    public Object valueOf(final TypedEObject row, final String data) {
        final EStructuralFeature feature = feature(data);

        return row.eGet(feature);
    }
}
