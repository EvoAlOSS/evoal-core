package de.evoal.pipeline.api.model;

import java.util.List;

import lombok.NonNull;

import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.models.core.ecore.Space;

/**
 * Finds structured data ({@code data 'f' of instance T}), whose values are models. The data files
 *   (CSV, JSON, ARFF) cannot hold models, so the components that read or write such a file reject
 *   the data before they open it.
 */
public final class StructuredData {
    private StructuredData() {
    }

    /**
     * @param action The component and what it cannot do, e.g. {@code 'writer' cannot write}.
     * @param names The names of the structured data.
     * @param solution What to do instead, one or more sentences.
     * @return The message of a component that reads or writes a data file.
     */
    public static String messageFor(final @NonNull String action, final @NonNull List<String> names,
                                    final @NonNull String solution) {
        return action + " the structured data " + names + ", since a data file cannot hold models. " + solution;
    }

    /**
     * @return The names of the structured data of the space, in its order.
     */
    public static List<String> namesIn(final @NonNull Space space) {
        return space.stream()
                    .filter(EReference.class::isInstance)
                    .map(EStructuralFeature::getName)
                    .toList();
    }
}
