package de.evoal.core.main;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

public class LauncherOptionTest {
    /**
     * @return An option {@code --option <value>} without key of the kind with the values and the minimum.
     */
    private static LauncherOption optionOf(final LauncherValueKind kind, final List<String> values,
                                           final Long minimum) {
        return new LauncherOption("--option", "<value>", true, kind, values, minimum, false, null, null,
                                  LauncherApplication.ALL, List.of(), "The option.");
    }

    @Nested
    @DisplayName("given the components of an option")
    public class GivenTheComponents {
        @Test
        public void anOptionWithoutListOfValuesIsRejected() {
            // when
            final IllegalArgumentException exception = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> optionOf(LauncherValueKind.TEXT, null, null));

            // then
            Assertions.assertEquals("The option --option has no list of values. It is empty for any value of the "
                                    + "kind.",
                                    exception.getMessage());
        }

        @ParameterizedTest
        @EnumSource(value = LauncherValueKind.class, names = {"FILE", "FOLDER", "TEXT"})
        public void aMinimumOfAnOptionThatIsNoNumberIsRejected(final LauncherValueKind kind) {
            // when
            final IllegalArgumentException exception = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> optionOf(kind, List.of(), 1L));

            // then
            Assertions.assertEquals("The option --option has the minimum 1, but only an option of kind integer or "
                                    + "long has a minimum.",
                                    exception.getMessage());
        }

        @ParameterizedTest
        @EnumSource(value = LauncherValueKind.class, names = {"INTEGER", "LONG"})
        public void aMinimumOfAnOptionThatIsANumberIsAccepted(final LauncherValueKind kind) {
            // when
            final Executable creation = () -> optionOf(kind, List.of(), 1L);

            // then
            Assertions.assertDoesNotThrow(creation);
        }

        @ParameterizedTest
        @EnumSource(LauncherValueKind.class)
        public void anOptionWithoutMinimumIsAcceptedForEveryKind(final LauncherValueKind kind) {
            // when
            final Executable creation = () -> optionOf(kind, List.of(), null);

            // then
            Assertions.assertDoesNotThrow(creation);
        }
    }
}
