package de.evoal.surrogate.adaption.density.model;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.surrogate.api.io.pson.Parameter;

/**
 * The density of one feature's training values, calculated during training by a density
 *   estimation and stored with the surrogate model as information of the feature.
 */
public interface DensityData {

    /**
     * Stores the density as information of the feature.
     *
     * @param appender Adds one parameter to the information of the feature.
     */
    void attachTo(final Consumer<Parameter> appender);

    /**
     * @param value A value of the feature.
     * @return The density at the value, never negative.
     */
    double probability(final double value);

    /**
     * @return The range {@code max − min} of the training values of the feature, never negative.
     */
    double range();

    /**
     * Adds one parameter to the information of a feature.
     */
    static void attach(final Consumer<Parameter> appender, final String name, final Object value) {
        appender.accept(Parameter.builder()
                                 .name(name)
                                 .value(value)
                                 .build());
    }

    /**
     * Reads the stored information of a feature and checks that it has the keys a density
     *   needs.
     *
     * @param information The stored information of the feature, possibly {@code null}.
     * @param feature The feature.
     * @param step The density step that reads the information, e.g. {@code 'kernel-density'}.
     * @param estimation The estimation that stores the information, e.g.
     *   {@code 'kernel-density-estimation'}.
     * @param keys The keys the density needs.
     * @return The information by name.
     * @throws IllegalStateException naming the feature, the stored keys and the estimation if
     *   a key is missing.
     */
    static Map<String, Object> require(final Collection<Parameter> information,
                                       final EStructuralFeature feature,
                                       final String step,
                                       final String estimation,
                                       final String... keys) {
        final Map<String, Object> values = new LinkedHashMap<>();
        if(information != null) {
            information.forEach(parameter -> values.put(parameter.getName(), parameter.getValue()));
        }

        final boolean complete = List.of(keys)
                                     .stream()
                                     .allMatch(values::containsKey);
        if(!complete) {
            final Object stored = values.isEmpty() ? "nothing" : values.keySet();
            final List<String> needed = List.of(keys);
            throw new IllegalStateException("The surrogate model has no density information for '" + step
                                            + "' for the feature '" + feature.getName() + "' (it stores " + stored
                                            + ", '" + step + "' needs " + needed + "). Calculate it during training "
                                            + "with '" + estimation + "' in specify gof.");
        }

        return values;
    }
}
