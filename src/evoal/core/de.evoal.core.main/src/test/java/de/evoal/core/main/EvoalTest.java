package de.evoal.core.main;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.SequencedMap;
import java.util.SortedSet;
import java.util.TreeSet;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

public class EvoalTest {
    @Nested
    @DisplayName("given the installed applications heuristic-search and surrogate-training")
    public class GivenInstalledApplications {
        private final SortedSet<String> applications = new TreeSet<>(List.of("surrogate-training", "heuristic-search"));

        private final SequencedMap<String, String> arguments = new LinkedHashMap<>();

        @Test
        public void theNamedInstalledApplicationIsChosen() {
            // given
            arguments.put("core:main", "heuristic-search");

            // when
            final String application = Evoal.requireApplication(arguments, applications);

            // then
            Assertions.assertEquals("heuristic-search", application);
        }

        @Test
        public void aMissingApplicationIsReportedWithTheInstalledOnes() {
            // when
            final IllegalArgumentException exception = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> Evoal.requireApplication(arguments, applications));

            // then
            Assertions.assertEquals("No application given. Pass -Bcore:main=<name>. "
                                    + "Installed applications: heuristic-search, surrogate-training.",
                                    exception.getMessage());
        }

        @Test
        public void anUnknownApplicationIsReportedWithTheInstalledOnes() {
            // given
            arguments.put("core:main", "search");

            // when
            final IllegalArgumentException exception = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> Evoal.requireApplication(arguments, applications));

            // then
            Assertions.assertEquals("The application 'search' is not installed. "
                                    + "Installed applications: heuristic-search, surrogate-training.",
                                    exception.getMessage());
        }
    }
}
