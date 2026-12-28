package de.evoal.core.api.board;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.SequencedMap;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;

import org.slf4j.LoggerFactory;

/**
 * The blackboard is a large map of {@link BlackboardEntry} to arbitrary objects.
 * For each entry change the blackboard will fire an event parametrized with the
 * entry that was changed. The board is application-scoped to allow every one to
 * access it if necessary.
 */
@Slf4j
@ApplicationScoped
public class Blackboard {

    /**
     * The logging levels by their names in upper case.
     */
    private static final Map<String, Level> LEVELS = Map.of("TRACE", Level.TRACE,
                                                            "DEBUG", Level.DEBUG,
                                                            "INFO", Level.INFO,
                                                            "WARN", Level.WARN,
                                                            "WARNING", Level.WARN,
                                                            "ERROR", Level.ERROR,
                                                            "OFF", Level.OFF);

    /**
     * The names of the logging levels for messages and annotations, e.g. of a wrong level: {@link #LOGGING_LEVELS} as
     *   a phrase.
     */
    public static final String LOGGING_LEVEL_NAMES = "TRACE, DEBUG, INFO, WARN, ERROR or OFF";

    /**
     * The names of the logging levels from the most to the fewest messages. {@link #isLoggingLevel} also takes them
     *   in any case, {@code WARNING} and an empty name.
     */
    public static final List<String> LOGGING_LEVELS = List.of("TRACE", "DEBUG", "INFO", "WARN", "ERROR", "OFF");

    /**
     * The internal map.
     */
    private final Map<String, Object> board = new HashMap<>();

    /**
     * Means to fire events if necessary.
     */
    @Inject
    private Event<BlackboardEntry> entryEvent;

    /**
     * Setup a clean blackboard
     */
    public Blackboard() {
        board.put("EVALUATION", "none");
    }

    /**
     * Fetches a value from the board.
     *
     * @param entry The element to fetch.
     * @param <T> The element's type.
     * @return The stored object.
     *
     * @throws IllegalStateException iff the entry is {@code null}.
     */
    public <T> @NonNull T get(final BlackboardEntry entry) {
        return get(entry.getLabel());
    }

    /**
     * Fetches a value from the board.
     *
     * @param entry The element to fetch.
     * @param <T> The element's type.
     * @return The stored object.
     *
     * @throws IllegalStateException iff the entry is {@code null}.
     */
    public <T> @NonNull T get(final String entry) {
        final T value = (T) board.get(entry);

        if(value == null) {
            throw new IllegalStateException("Value of " + entry + " is null.");
        }

        return value;
    }

    /**
     * Fetches a value from the board or returns null.
     *
     * @param entry The element to fetch.
     * @param <T> The element's type.
     * @return The stored object.
     */
    public <T> T getOrNull(final String entry) {
        return (T) board.get(entry);
    }

    /**
     * Binds an entry to a new value. A call to this function will trigger an
     * CDI event with the passed {@code entry} to inform consumers of that
     * entry.
     *
     * @param entry The entry to bind.
     * @param element The element to bind.
     */
    public void bind(final String entry, final Object element) {
        log.info("Binding entry {} to {}.", entry, element);

        board.put(entry, element);
        entryEvent.fire(BlackboardEntry.of(entry));
    }

    /**
     * @param name The name of a level in any case, see {@link #loggingLevelOf}.
     * @return Whether {@link #loggingLevelOf} reads the name: a level of {@link #LOGGING_LEVEL_NAMES}, {@code WARNING}
     *   or an empty name.
     */
    public static boolean isLoggingLevel(final @NonNull String name) {
        final String trimmed = name.trim();
        final String upperCase = trimmed.toUpperCase(Locale.ROOT);

        return trimmed.isEmpty() || LEVELS.containsKey(upperCase);
    }

    /**
     * Reads a logging level of {@link CoreBlackboardEntries#LOGGING_LEVEL}.
     *
     * @param name The name of the level in any case, empty for the default {@code ERROR}.
     * @return The level.
     * @throws IllegalArgumentException if the name is no level.
     */
    public static Level loggingLevelOf(final @NonNull String name) {
        if(!isLoggingLevel(name)) {
            throw new IllegalArgumentException("The logging level '" + name + "' of "
                                               + CoreBlackboardEntries.LOGGING_LEVEL
                                               + " is unknown. Use " + LOGGING_LEVEL_NAMES + ".");
        }

        final String trimmed = name.trim();
        final String upperCase = trimmed.toUpperCase(Locale.ROOT);

        return LEVELS.getOrDefault(upperCase, Level.ERROR);
    }

    /**
     * Binds the command line arguments. The logging level is set first, so that binding the
     *   other entries is logged at the chosen level.
     *
     * @param arguments The values by key, in the order of the command line: a {@code String}, or for a repeatable
     *   key the {@code List<String>} of its values, e.g. of {@link CoreBlackboardEntries#OVERRIDES}.
     * @throws IllegalArgumentException if the logging level is unknown.
     */
    public void bindArguments(final @NonNull SequencedMap<String, ?> arguments) {
        final String levelName = (String) arguments.get(CoreBlackboardEntries.LOGGING_LEVEL);
        if(levelName != null) {
            final Level level = loggingLevelOf(levelName);
            final Logger root = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
            root.setLevel(level);
        }

        logLoadedPlugins();

        arguments.forEach(this::bind);
    }

    private static void logLoadedPlugins() {
        log.info("Logging all loaded modules for:");

        ModuleLayer.boot()
                   .configuration()
                   .modules()
                   .forEach(module -> log.info("Loaded module {}", module.name()));
    }
}
