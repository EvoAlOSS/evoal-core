package de.evoal.surrogate.api.io;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import lombok.NonNull;

import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.models.core.ecore.Space;

/**
 * Chooses the features that a trained model is loaded with: the configured features of a run's
 *   space, in the order of the model file. The surrogate of a search and the
 *   {@code 'trained-model'} step of a generator use the same rule, because the models read their
 *   inputs and write their outputs by position.
 */
public final class ModelSpaces {

    private ModelSpaces() {
    }

    /**
     * Who configures the features of a model, for messages.
     *
     * @param user The user of the model, e.g. {@code surrogate}.
     * @param file The model file.
     * @param attribute The configured attribute, e.g. {@code 'input-space'}.
     * @param spaceName The name of the space that holds the features, e.g. {@code search space}.
     */
    public record Origin(@NonNull String user, @NonNull File file, @NonNull String attribute,
                         @NonNull String spaceName) {
    }

    /**
     * The space that the model is loaded with: the configured features of the run's space, in
     *   the order of the model file. The configured features must be features of the space, and
     *   they must name exactly the model's features, in any order. A model file that stores no
     *   features (a foreign ONNX model) takes the configured order.
     *
     * @param origin Who configures the features, for messages.
     * @param configured The names of the configured features.
     * @param stored The names of the model's features in the order of the model file, empty if
     *   the file stores none.
     * @param space The space of the run that holds the features.
     * @return The sub-space of {@code space} with the features, in the order of the model file.
     * @throws IllegalArgumentException if a configured feature is no feature of the space, or the
     *   configured features and the model's differ.
     */
    public static Space modelSpace(final @NonNull Origin origin,
                                   final @NonNull List<String> configured,
                                   final @NonNull Optional<List<String>> stored,
                                   final @NonNull Space space) {
        requireInSpace(origin, configured, space);
        stored.ifPresent(names -> requireSameNames(origin, configured, names));

        final List<String> order = stored.orElse(configured);
        final List<EStructuralFeature> features = order.stream()
                                                       .map(name -> space.find(name).orElseThrow())
                                                       .toList();

        return space.subSpace(features);
    }

    /**
     * @param features Features of a space.
     * @return The names of the features, in their order.
     */
    public static List<String> namesOf(final @NonNull Iterable<EStructuralFeature> features) {
        final List<String> result = new ArrayList<>();
        features.forEach(feature -> result.add(feature.getName()));

        return result;
    }

    private static void requireInSpace(final Origin origin, final List<String> configured, final Space space) {
        final List<String> outside = configured.stream()
                                               .filter(name -> space.find(name).isEmpty())
                                               .toList();
        if(outside.isEmpty()) {
            return;
        }

        final String verb = outside.size() == 1 ? "is no feature" : "are no features";
        final List<String> available = namesOf(space);
        throw new IllegalArgumentException("The " + origin.user() + " of the model file '" + origin.file()
                + "' has the '" + origin.attribute() + "' " + outside + ", which " + verb + " of the "
                + origin.spaceName() + " " + available + ".");
    }

    private static void requireSameNames(final Origin origin, final List<String> configured,
                                         final List<String> stored) {
        final Set<String> wanted = new LinkedHashSet<>(stored);
        final Set<String> given = new LinkedHashSet<>(configured);
        if(wanted.equals(given)) {
            return;
        }

        final List<String> missing = new ArrayList<>(wanted);
        missing.removeAll(given);
        final List<String> extra = new ArrayList<>(given);
        extra.removeAll(wanted);

        throw new IllegalArgumentException("The '" + origin.attribute() + "' " + configured + " of the "
                + origin.user() + " does not name the features " + stored + " of the model file '"
                + origin.file() + "': missing " + missing + ", not in the model " + extra + ".");
    }
}
