package de.evoal.core.main.language;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import de.evoal.core.language.main.EvoalLang;

import de.evoal.core.main.credits.InstalledJars;

/**
 * The command-line tool {@code evoal-lang} of this run ({@link EvoalLang}), built once per process from the
 *   installation: the folder of {@value EvoalLang#HOME_VARIABLE} or the installation (the folder above
 *   core.main's jar), the jars of the module path that hold DSL files and the folders of the module path.
 */
public final class EvoalLangOfRun {
    /**
     * The tool of the run, created by the first call of {@link #get()}.
     */
    private static EvoalLang tool;

    private EvoalLangOfRun() {
    }

    /**
     * @return The tool of this run. The jars are opened once per process, when the tool is created.
     */
    public static synchronized EvoalLang get() {
        if(tool == null) {
            final String variable = System.getenv(EvoalLang.HOME_VARIABLE);
            final Path home = homeOf(variable);
            final List<Path> jars = InstalledJars.moduleJars()
                                                 .stream()
                                                 .filter(EvoalLangOfRun::hasDslFiles)
                                                 .toList();
            final List<Path> moduleFolders = InstalledJars.moduleFolders();
            tool = new EvoalLang(home, jars, moduleFolders);
        }

        return tool;
    }

    /**
     * @return Whether the jar holds a DL, DDL or OL file, which an import can name. A jar that cannot be read
     *   is kept, so that the tool names it.
     */
    static boolean hasDslFiles(final Path jar) {
        try(ZipFile zip = new ZipFile(jar.toFile())) {
            return zip.stream()
                      .map(ZipEntry::getName)
                      .anyMatch(EvoalLangOfRun::isDslFile);
        } catch(final IOException e) {
            return true;
        }
    }

    /**
     * @param variable The value of {@value EvoalLang#HOME_VARIABLE}, {@code null} if it is not set.
     * @return The folder of the variable, or the installation if the variable is not set or blank.
     */
    static Path homeOf(final String variable) {
        if(variable == null || variable.isBlank()) {
            return InstalledJars.coreFolder().getParent();
        }

        return Path.of(variable);
    }

    /**
     * @param name The name of an entry of a jar.
     * @return Whether the entry is a DL, DDL or OL file.
     */
    private static boolean isDslFile(final String name) {
        return name.endsWith(".dl") || name.endsWith(".ddl") || name.endsWith(".ol");
    }
}
