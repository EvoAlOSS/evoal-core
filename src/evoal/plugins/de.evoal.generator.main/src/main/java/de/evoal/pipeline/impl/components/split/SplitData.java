package de.evoal.pipeline.impl.components.split;

import java.util.List;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.languages.v202704.base.definitions.DataDescription;

/**
 * Reads the {@code data} attributes of a split scheme, e.g. {@code groups := data 'trace';} or
 *   {@code features := [data 'x', data 'y'];}, and names data in messages.
 */
final class SplitData {
    private SplitData() {
    }

    /**
     * @param names Names of data, at least one.
     * @return The names for a message, e.g. {@code 'x'}, {@code 'x' and 'y'} or {@code 'x', 'y' and 'z'}.
     */
    static String listOf(final List<String> names) {
        final List<String> quoted = names.stream()
                                         .map(name -> "'" + name + "'")
                                         .toList();
        if(quoted.size() == 1) {
            return quoted.getFirst();
        }

        final String allButLast = String.join(", ", quoted.subList(0, quoted.size() - 1));

        return allButLast + " and " + quoted.getLast();
    }

    /**
     * @param configuration The configuration of the scheme.
     * @param attribute The name of the attribute, e.g. {@code groups}.
     * @return The name of the data that the attribute names, {@code null} if it is not set.
     */
    static String nameOf(final EObject configuration, final String attribute) {
        final EStructuralFeature feature = configuration.eClass()
                                                        .getEStructuralFeature(attribute);
        if(feature == null || !configuration.eIsSet(feature)) {
            return null;
        }

        final Object value = configuration.eGet(feature);

        return nameOfValue(value);
    }

    /**
     * @return The name of the data, {@code null} for any other value.
     */
    private static String nameOfValue(final Object value) {
        return switch(value) {
            case EStructuralFeature data -> data.getName();
            case DataDescription description -> description.getName();
            case null, default -> null;
        };
    }

    /**
     * @param configuration The configuration of the scheme.
     * @param attribute The name of an attribute of type {@code array data}, e.g. {@code features}.
     * @return The names of the data that the attribute names, in their order, empty if it is not set.
     */
    static List<String> namesOf(final EObject configuration, final String attribute) {
        final EStructuralFeature feature = configuration.eClass()
                                                        .getEStructuralFeature(attribute);
        if(feature == null || !configuration.eIsSet(feature)) {
            return List.of();
        }

        final Object value = configuration.eGet(feature);
        if(!(value instanceof List<?> list)) {
            return List.of();
        }

        return list.stream()
                   .map(SplitData::nameOfValue)
                   .toList();
    }
}
