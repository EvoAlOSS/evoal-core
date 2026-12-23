package de.evoal.surrogate.api.io;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.SortedSet;
import java.util.function.IntFunction;

import lombok.NonNull;

import tools.jackson.databind.JsonNode;

import de.evoal.surrogate.api.io.pson.SurrogateConfiguration;

/**
 * The model type and the format revision of its state that a model file names. A reader checks them before it reads
 *   the state, so that a file of another revision stops with an error that asks to train the model again instead of
 *   loading as a wrong model or failing on an entry of the old format.
 *
 * @param modelType The model type, the qualified DL type of the file's {@code name}, {@code null} for a model in
 *   memory whose configuration names none.
 * @param revision The format revision of the state, {@link SurrogateConfiguration#FIRST_FORMAT_REVISION} if the file
 *   names none.
 */
public record FormatRevision(String modelType, int revision) {
    /**
     * The key of the format revision in the model information.
     */
    public static final String KEY = "formatRevision";

    /**
     * Reads the model type and the format revision from the model information of a model file (the content of a PSON
     *   file), without its state.
     *
     * @param information The model information.
     * @return The model type and the format revision, {@link SurrogateConfiguration#FIRST_FORMAT_REVISION} if the
     *   model information names none.
     * @throws IllegalStateException if the model information has no name or a format revision that is no integer.
     */
    public static FormatRevision of(final @NonNull JsonNode information) {
        final JsonNode name = information.get("name");
        if(name == null || !name.isString()) {
            throw new IllegalStateException("The model information has no 'name'.");
        }

        final JsonNode revision = information.get(KEY);
        if(revision == null || revision.isNull()) {
            return new FormatRevision(name.asString(), SurrogateConfiguration.FIRST_FORMAT_REVISION);
        }
        if(!revision.isInt()) {
            throw new IllegalStateException("The '" + KEY + "' of the model information is no integer: " + revision
                                            + ".");
        }

        return new FormatRevision(name.asString(), revision.asInt());
    }

    /**
     * @param configuration The model information of a loaded model file.
     * @return Its model type and format revision.
     */
    public static FormatRevision of(final @NonNull SurrogateConfiguration configuration) {
        return new FormatRevision(configuration.getName(), configuration.formatRevisionOrFirst());
    }

    /**
     * Checks that a reader reads the format revision.
     *
     * @param model The model for the message, e.g. {@code model file '<file>'} or {@code model in memory}.
     * @param readable The format revisions that the reader reads, at least one.
     * @throws IllegalStateException naming the model, the model type, the revision and the readable revisions if the
     *   reader does not read the revision.
     */
    public void requireReadable(final @NonNull String model, final @NonNull SortedSet<Integer> readable) {
        requireReadable(model, readable, revision -> Optional.empty());
    }

    /**
     * Checks that a reader reads the format revision, and appends the reader's advice for the revision to the error.
     *
     * @param model The model for the message, e.g. {@code model file '<file>'} or {@code model in memory}.
     * @param readable The format revisions that the reader reads, at least one.
     * @param adviceForRevision The advice of the reader for a revision that it does not read, e.g. which preparation
     *   step the model needs now, empty for none.
     * @throws IllegalStateException naming the model, the model type, the revision and the readable revisions, followed
     *   by the advice, if the reader does not read the revision.
     */
    public void requireReadable(final @NonNull String model, final @NonNull SortedSet<Integer> readable,
                                final @NonNull IntFunction<Optional<String>> adviceForRevision) {
        if(readable.contains(revision)) {
            return;
        }

        final String revisions = readable.size() == 1 ? "the revision " + readable.first()
                                                      : "the revisions " + enumerate(readable);
        final String advice = adviceForRevision.apply(revision)
                                               .map(text -> " " + text)
                                               .orElse("");
        throw new IllegalStateException("The " + model + " stores the model type '" + modelType + "' in the format "
                                        + "revision " + revision + ", but EvoAl reads it in " + revisions + ". Train "
                                        + "the model again." + advice);
    }

    /**
     * @return The revisions as {@code 1, 2 and 3}.
     */
    private static String enumerate(final SortedSet<Integer> revisions) {
        final List<String> numbers = new ArrayList<>();
        revisions.forEach(number -> numbers.add(String.valueOf(number)));
        final String last = numbers.removeLast();

        return String.join(", ", numbers) + " and " + last;
    }
}
