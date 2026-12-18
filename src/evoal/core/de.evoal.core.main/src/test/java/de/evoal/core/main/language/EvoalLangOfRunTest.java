package de.evoal.core.main.language;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import de.evoal.core.language.main.EvoalLang;

/**
 * The parts of the tool of a run ({@link EvoalLangOfRun}) that do not depend on the module path: the folder of
 *   the tool and the jars that the tool searches.
 */
public class EvoalLangOfRunTest {
    @TempDir
    private Path folder;

    /**
     * Writes a jar with empty entries of the names.
     */
    private Path jarWith(final String... names) throws IOException {
        final Path jar = folder.resolve("a.jar");
        try(OutputStream output = Files.newOutputStream(jar);
            ZipOutputStream zip = new ZipOutputStream(output)) {
            for(final String name : names) {
                zip.putNextEntry(new ZipEntry(name));
                zip.closeEntry();
            }
        }

        return jar;
    }

    @Nested
    @DisplayName("given the variable " + EvoalLang.HOME_VARIABLE)
    class Variable {
        @Test
        void itNamesTheFolderOfTheTool() {
            // when
            final Path home = EvoalLangOfRun.homeOf("/opt/tools");

            // then
            Assertions.assertEquals(Path.of("/opt/tools"), home);
        }
    }

    @Nested
    @DisplayName("given a jar of the module path")
    class Jars {
        @Test
        void aJarWithADlFileIsSearched() throws IOException {
            // given
            final Path jar = jarWith("META-INF/MANIFEST.MF", "de/evoal/x/types.dl");

            // when
            final boolean searched = EvoalLangOfRun.hasDslFiles(jar);

            // then
            Assertions.assertTrue(searched);
        }

        @Test
        void aJarWithoutDslFilesIsLeftOut() throws IOException {
            // given
            final Path jar = jarWith("META-INF/MANIFEST.MF", "de/evoal/x/Type.class");

            // when
            final boolean searched = EvoalLangOfRun.hasDslFiles(jar);

            // then
            Assertions.assertFalse(searched);
        }

        @Test
        void aJarThatCannotBeReadIsSearchedSoThatTheToolNamesIt() throws IOException {
            // given
            final Path jar = Files.writeString(folder.resolve("broken.jar"), "no jar");

            // when
            final boolean searched = EvoalLangOfRun.hasDslFiles(jar);

            // then
            Assertions.assertTrue(searched);
        }
    }
}
