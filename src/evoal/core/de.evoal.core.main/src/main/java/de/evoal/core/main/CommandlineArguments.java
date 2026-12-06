package de.evoal.core.main;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.SequencedMap;
import java.util.Set;
import java.util.stream.Collectors;

import lombok.NonNull;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.board.CoreBlackboardEntries;

/**
 * Reads the command line arguments of EvoAl. Every argument has the form {@code -B<key>=<value>}
 *   with a key that an installed plugin declares ({@link de.evoal.core.api.cdi.Commandline}).
 *   The arguments are checked completely before anything is bound, so a mistyped key or level
 *   stops EvoAl instead of being ignored.
 */
final class CommandlineArguments {
    /**
     * The exit code of EvoAl for wrong command line arguments.
     */
    static final int EXIT_CODE = 2;

    /**
     * The largest edit distance of a proposed key.
     */
    private static final int MAXIMUM_PROPOSAL_DISTANCE = 4;

    /**
     * The number of known keys that an error for an unknown key proposes at most.
     */
    private static final int MAXIMUM_PROPOSALS = 3;

    /**
     * The prefix of every argument.
     */
    private static final String PREFIX = "-B";

    private CommandlineArguments() {
    }

    /**
     * @return The Levenshtein distance of the two texts.
     */
    static int distance(final String first, final String second) {
        int[] previous = new int[second.length() + 1];
        int[] current = new int[second.length() + 1];
        for(int j = 0; j <= second.length(); ++j) {
            previous[j] = j;
        }

        for(int i = 1; i <= first.length(); ++i) {
            current[0] = i;
            for(int j = 1; j <= second.length(); ++j) {
                final int substitution = first.charAt(i - 1) == second.charAt(j - 1) ? 0 : 1;
                final int replaced = previous[j - 1] + substitution;
                final int deleted = previous[j] + 1;
                final int inserted = current[j - 1] + 1;
                current[j] = Math.min(replaced, Math.min(deleted, inserted));
            }

            final int[] swap = previous;
            previous = current;
            current = swap;
        }

        return previous[second.length()];
    }

    /**
     * Reads the arguments. A key given twice keeps the value of its last argument.
     *
     * @param arguments The command line arguments.
     * @param knownKeys The keys of the installed plugins.
     * @return The values by key, in the order of the arguments.
     * @throws IllegalArgumentException with a message for the user if an argument has the wrong
     *   form, names an unknown key or an unknown logging level.
     */
    static SequencedMap<String, String> parse(final @NonNull List<String> arguments,
                                              final @NonNull Set<String> knownKeys) {
        final SequencedMap<String, String> values = new LinkedHashMap<>();

        for(final String argument : arguments) {
            final int separator = argument.indexOf('=');
            final boolean hasForm = argument.startsWith(PREFIX) && separator > PREFIX.length();
            if(!hasForm) {
                throw new IllegalArgumentException("The argument '" + argument
                                                   + "' is not of the form -B<key>=<value>.");
            }

            final String key = argument.substring(PREFIX.length(), separator);
            final String value = argument.substring(separator + 1);
            if(!knownKeys.contains(key)) {
                throw new IllegalArgumentException(unknownKeyMessage(key, knownKeys));
            }

            values.put(key, value);
        }

        final String level = values.get(CoreBlackboardEntries.LOGGING_LEVEL);
        if(level != null) {
            Blackboard.loggingLevelOf(level);
        }

        return values;
    }

    /**
     * @return The message for an unknown key, with the closest known keys.
     */
    static String unknownKeyMessage(final String key, final Set<String> knownKeys) {
        final List<String> proposals = knownKeys.stream()
                                                .filter(known -> distance(key, known) <= MAXIMUM_PROPOSAL_DISTANCE)
                                                .sorted(Comparator.comparingInt((String known) -> distance(key, known))
                                                                  .thenComparing(Comparator.naturalOrder()))
                                                .limit(MAXIMUM_PROPOSALS)
                                                .toList();
        final String message = "The parameter '" + key + "' is unknown.";
        if(proposals.isEmpty()) {
            return message + " Run EvoAl without arguments for the known parameters.";
        }

        final String alternatives = proposals.stream()
                                             .map(proposal -> "'" + proposal + "'")
                                             .collect(Collectors.joining(", "));

        return message + " Did you mean " + alternatives + "?";
    }
}
