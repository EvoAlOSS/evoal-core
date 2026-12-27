package de.evoal.core.main;

import java.util.List;
import java.util.SequencedMap;
import java.util.Set;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

public class CommandlineArgumentsTest {
    private static final Set<String> KNOWN = Set.of("core:main", "core:seed", "core:logging", "core:override",
                                                    "optimisation:evaluation-output-folder");

    private static final Set<String> REPEATABLE = Set.of("core:override");

    @Nested
    @DisplayName("given well-formed arguments with known keys")
    public class GivenWellFormedArguments {
        @Test
        public void theValuesKeepTheOrderOfTheArguments() {
            // given
            final List<String> arguments = List.of("-Bcore:main=heuristic-search", "-Bcore:seed=42",
                                                   "-Boptimisation:evaluation-output-folder=a=b");

            // when
            final SequencedMap<String, Object> values = CommandlineArguments.parse(arguments, KNOWN, REPEATABLE);

            // then
            Assertions.assertEquals(List.of("core:main", "core:seed", "optimisation:evaluation-output-folder"),
                                    List.copyOf(values.keySet()));
            Assertions.assertEquals("a=b", values.get("optimisation:evaluation-output-folder"));
        }

        @Test
        public void theLastValueOfAKeyGivenTwiceWins() {
            // given
            final List<String> arguments = List.of("-Bcore:seed=1", "-Bcore:seed=42");

            // when
            final SequencedMap<String, Object> values = CommandlineArguments.parse(arguments, KNOWN, REPEATABLE);

            // then
            Assertions.assertEquals("42", values.get("core:seed"));
        }

        @Test
        public void aRepeatableKeyKeepsAllValuesInTheirOrderAndTheOtherKeysTheirLastValue() {
            // given
            final List<String> arguments = List.of("-Bcore:override=/algorithm/'a' := 1", "-Bcore:seed=1",
                                                   "-Bcore:override=/algorithm/'b' += 'x' {}",
                                                   "-Bcore:override=/algorithm/'c' -= [2]", "-Bcore:seed=42",
                                                   "-Bcore:override=/algorithm/'d' := \"a=b\"");

            // when
            final SequencedMap<String, Object> values = CommandlineArguments.parse(arguments, KNOWN, REPEATABLE);

            // then
            Assertions.assertEquals(List.of("core:override", "core:seed"), List.copyOf(values.keySet()));
            Assertions.assertEquals(List.of("/algorithm/'a' := 1", "/algorithm/'b' += 'x' {}",
                                            "/algorithm/'c' -= [2]", "/algorithm/'d' := \"a=b\""),
                                    values.get("core:override"));
            Assertions.assertEquals("42", values.get("core:seed"));
        }

        @Test
        public void anEmptyLoggingLevelIsAccepted() {
            // given
            final List<String> arguments = List.of("-Bcore:logging=");

            // when
            final SequencedMap<String, Object> values = CommandlineArguments.parse(arguments, KNOWN, REPEATABLE);

            // then
            Assertions.assertEquals("", values.get("core:logging"));
        }
    }

    @Nested
    @DisplayName("given a malformed argument")
    public class GivenAMalformedArgument {
        @ParameterizedTest
        @ValueSource(strings = { "foo", "-Bcore:seed", "-B=1", "Bcore:seed=1" })
        public void theErrorNamesTheArgumentAndTheExpectedForm(final String argument) {
            // when
            final IllegalArgumentException exception = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> CommandlineArguments.parse(List.of(argument), KNOWN, REPEATABLE));

            // then
            Assertions.assertEquals("The argument '" + argument + "' is not of the form -B<key>=<value>.",
                                    exception.getMessage());
        }
    }

    @Nested
    @DisplayName("given an unknown key")
    public class GivenAnUnknownKey {
        @Test
        public void theErrorProposesTheKnownKeysThatAreClose() {
            // when
            final IllegalArgumentException exception = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> CommandlineArguments.parse(List.of("-Bcore:sed=42"), KNOWN, REPEATABLE));

            // then
            Assertions.assertEquals("The parameter 'core:sed' is unknown. Did you mean 'core:seed', 'core:main'?",
                                    exception.getMessage());
        }

        @Test
        public void theErrorPointsToTheHelpWhenNoKnownKeyIsClose() {
            // when
            final IllegalArgumentException exception = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> CommandlineArguments.parse(List.of("-Bsurrogate:training-data=x"), KNOWN, REPEATABLE));

            // then
            Assertions.assertEquals("The parameter 'surrogate:training-data' is unknown. "
                                    + "Run EvoAl without arguments for the known parameters.",
                                    exception.getMessage());
        }
    }

    @Nested
    @DisplayName("given an unknown logging level")
    public class GivenAnUnknownLoggingLevel {
        @Test
        public void theErrorNamesTheUnknownLoggingLevel() {
            // when
            final IllegalArgumentException exception = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> CommandlineArguments.parse(List.of("-Bcore:logging=verbose"), KNOWN, REPEATABLE));

            // then
            Assertions.assertTrue(exception.getMessage().startsWith("The logging level 'verbose'"),
                                  exception.getMessage());
        }
    }

    @Nested
    @DisplayName("given two texts")
    public class GivenTwoTexts {
        @Test
        public void theDistanceIsTheNumberOfEdits() {
            Assertions.assertEquals(0, CommandlineArguments.distance("seed", "seed"));
            Assertions.assertEquals(1, CommandlineArguments.distance("sed", "seed"));
            Assertions.assertEquals(3, CommandlineArguments.distance("kitten", "sitting"));
            Assertions.assertEquals(4, CommandlineArguments.distance("", "main"));
        }
    }
}
