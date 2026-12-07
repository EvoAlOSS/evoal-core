package de.evoal.optimisation.main.search;

import java.io.File;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * The output folder of the runs of an OL file ({@link HeuristicSearchUtils#calculateOutputBaseDir}).
 */
public class HeuristicSearchUtilsTest {
    private static final File OUTPUT_FOLDER = new File("output");

    /**
     * @return The output folder of the runs of the OL file with the name.
     */
    private static File outputBaseDirOf(final String fileName) {
        final File configurationFile = new File("configurations", fileName);

        return HeuristicSearchUtils.calculateOutputBaseDir(OUTPUT_FOLDER, configurationFile);
    }

    @Nested
    @DisplayName("given an OL file with dots in its name")
    class DottedName {
        @Test
        public void aNameThatStartsWithADotGetsItsOwnFolder() {
            // when
            final File folder = outputBaseDirOf(".hidden.ol");

            // then
            final File expected = new File(OUTPUT_FOLDER, ".hidden");
            Assertions.assertEquals(expected, folder);
        }

        @Test
        public void filesThatDifferAfterTheFirstDotGetTheirOwnFolders() {
            // when
            final File first = outputBaseDirOf("search.a.ol");
            final File second = outputBaseDirOf("search.b.ol");

            // then
            Assertions.assertNotEquals(first, second);
        }

        @Test
        public void onlyTheTrailingExtensionIsRemoved() {
            // when
            final File folder = outputBaseDirOf("search.v2.ol");

            // then
            final File expected = new File(OUTPUT_FOLDER, "search.v2");
            Assertions.assertEquals(expected, folder);
        }
    }

    @Nested
    @DisplayName("given an OL file whose extension is in upper case")
    class UpperCaseExtension {
        @Test
        public void theExtensionIsRemoved() {
            // when
            final File folder = outputBaseDirOf("search.OL");

            // then
            final File expected = new File(OUTPUT_FOLDER, "search");
            Assertions.assertEquals(expected, folder);
        }
    }

    @Nested
    @DisplayName("given a file without the extension .ol")
    class WithoutExtension {
        @Test
        public void aNameOfOnlyTheExtensionIsKeptWhole() {
            // when
            final File folder = outputBaseDirOf(".ol");

            // then
            final File expected = new File(OUTPUT_FOLDER, ".ol");
            Assertions.assertEquals(expected, folder);
        }

        @Test
        public void aNameWithAnotherExtensionIsKeptWhole() {
            // when
            final File folder = outputBaseDirOf("search.txt");

            // then
            final File expected = new File(OUTPUT_FOLDER, "search.txt");
            Assertions.assertEquals(expected, folder);
        }

        @Test
        public void aNameWithoutDotIsKeptWhole() {
            // when
            final File folder = outputBaseDirOf("search");

            // then
            final File expected = new File(OUTPUT_FOLDER, "search");
            Assertions.assertEquals(expected, folder);
        }
    }
}
