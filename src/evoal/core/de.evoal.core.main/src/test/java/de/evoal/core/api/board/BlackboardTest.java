package de.evoal.core.api.board;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.SequencedMap;

import jakarta.enterprise.event.Event;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import org.slf4j.LoggerFactory;

@ExtendWith(MockitoExtension.class)
public class BlackboardTest {
    @Mock
    private Event<BlackboardEntry> event;

    @InjectMocks
    private Blackboard blackboard;

    private final Logger root = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);

    private Level levelBefore;

    @BeforeEach
    public void rememberLevel() {
        levelBefore = root.getLevel();
    }

    @AfterEach
    public void restoreLevel() {
        root.setLevel(levelBefore);
    }

    @Nested
    @DisplayName("given an empty blackboard")
    public class GivenAnEmptyBlackboard {
        @Test
        public void readingAMissingEntryFails() {
            Assertions.assertThrows(IllegalStateException.class, () -> blackboard.get("non-existing-entry"));
        }

        @Test
        public void boundArgumentsAreOnTheBoardAndAnnounced() {
            // given
            final SequencedMap<String, String> arguments = new LinkedHashMap<>();
            arguments.put(CoreBlackboardEntries.SEED, "42");
            arguments.put(CoreBlackboardEntries.MAIN, "heuristic-search");

            // when
            blackboard.bindArguments(arguments);

            // then
            Assertions.assertEquals("42", blackboard.get(CoreBlackboardEntries.SEED));
            Assertions.assertEquals("heuristic-search", blackboard.get(CoreBlackboardEntries.MAIN));
            Mockito.verify(event, Mockito.times(2)).fire(Mockito.any());
        }

        @Test
        public void aRepeatableArgumentIsBoundAsItsList() {
            // given
            final SequencedMap<String, Object> arguments = new LinkedHashMap<>();
            arguments.put(CoreBlackboardEntries.OVERRIDES, List.of("/algorithm/'a' := 1", "/algorithm/'b' := 2"));

            // when
            blackboard.bindArguments(arguments);

            // then
            Assertions.assertEquals(List.of("/algorithm/'a' := 1", "/algorithm/'b' := 2"),
                                    blackboard.get(CoreBlackboardEntries.OVERRIDES));
        }

        @Test
        public void theRootLoggerUsesTheBoundLoggingLevel() {
            // given
            final SequencedMap<String, String> arguments = new LinkedHashMap<>();
            arguments.put(CoreBlackboardEntries.LOGGING_LEVEL, "debug");

            // when
            blackboard.bindArguments(arguments);

            // then
            Assertions.assertEquals(Level.DEBUG, root.getLevel());
        }
    }

    @Nested
    @DisplayName("given the name of a logging level")
    public class GivenTheNameOfALoggingLevel {
        @ParameterizedTest
        @CsvSource({ "trace,TRACE", "DEBUG,DEBUG", "Info,INFO", "warn,WARN", "warning,WARN", "error,ERROR", "off,OFF" })
        public void theNameGivesTheLevelInAnyCase(final String name, final String expected) {
            // when
            final Level level = Blackboard.loggingLevelOf(name);

            // then
            Assertions.assertEquals(Level.toLevel(expected), level);
        }

        @ParameterizedTest
        @ValueSource(strings = { "", "  " })
        public void anEmptyNameGivesTheDefaultLevelError(final String name) {
            // when
            final Level level = Blackboard.loggingLevelOf(name);

            // then
            Assertions.assertEquals(Level.ERROR, level);
        }

        @ParameterizedTest
        @CsvSource({ "trace,true", "Warning,true", "' off ',true", "'',true", "verbose,false", "WARN2,false" })
        public void theNameIsALoggingLevelIfItGivesALevel(final String name, final boolean expected) {
            // when
            final boolean isLevel = Blackboard.isLoggingLevel(name);

            // then
            Assertions.assertEquals(expected, isLevel);
        }

        @Test
        public void anUnknownNameFailsWithTheKnownLevels() {
            // when
            final IllegalArgumentException exception = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> Blackboard.loggingLevelOf("verbose"));

            // then
            Assertions.assertEquals("The logging level 'verbose' of core:logging is unknown. "
                                    + "Use TRACE, DEBUG, INFO, WARN, ERROR or OFF.",
                                    exception.getMessage());
        }
    }

    @Nested
    @DisplayName("given the list of the logging levels")
    public class GivenTheListOfTheLoggingLevels {
        @Test
        public void theNamesForMessagesListTheLevelsInTheirOrder() {
            // given
            final int last = Blackboard.LOGGING_LEVELS.size() - 1;
            final List<String> allButLast = Blackboard.LOGGING_LEVELS.subList(0, last);
            final String lastLevel = Blackboard.LOGGING_LEVELS.get(last);

            // when
            final String phrase = String.join(", ", allButLast) + " or " + lastLevel;

            // then
            Assertions.assertEquals(phrase, Blackboard.LOGGING_LEVEL_NAMES);
        }

        @Test
        public void everyLevelOfTheListIsALoggingLevel() {
            // when
            final List<String> unknown = Blackboard.LOGGING_LEVELS.stream()
                                                                  .filter(level -> !Blackboard.isLoggingLevel(level))
                                                                  .toList();

            // then
            Assertions.assertEquals(List.of(), unknown);
        }
    }
}
