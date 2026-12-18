package de.evoal.releng.regressions;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Compares, in the assembled release, the jars that a run passes to {@code evoal-lang} with {@code --jar} (the
 *   jars of its module path that hold DSL files) with the jars that {@code evoal-lang.sh} reads with
 *   {@code --home} ({@code modules/*.jar} and {@code plugins/<plugin>/*.jar}): both have to give the same DL
 *   modules. The jars of the run are the arguments of a stub of Node.js ({@code EVOAL_LANG_HOME}) that a search
 *   calls instead of the tool: the stub writes them into a file and reports an error in the configuration, so
 *   that the run ends right after the call of the tool.
 * <p>
 * It also checks that the release ships no jar of Xtext, as {@code evoal-lang} reads the configurations.</p>
 *
 * <p>System properties: {@code evoal.regressions.root} (root folder of the repository) and
 *   {@code evoal.regressions.shell} (default {@code bash}), as for {@link RegressionIT}.</p>
 */
public class ReleaseJarsIT {
    /**
     * The names of the jars that no release may have: those with {@code xtext}, {@code xtend}, {@code antlr} or
     *   {@code guice} in the name, and the jars of EvoAl's languages for Xtext, which are
     *   {@code de.evoal.languages.<language>.dsl} and {@code de.evoal.languages.utils}. Other libraries that
     *   Xtext needs, e.g. Guava, are not covered.
     */
    private static final Pattern JAR_OF_XTEXT
            = Pattern.compile(".*(xtext|xtend|antlr|guice).*\\.jar"
                              + "|de\\.evoal\\.languages\\.([^.]+\\.dsl|utils)-.*\\.jar");

    /**
     * The sources of the files in the {@code index.json} of an export.
     */
    private static final Pattern SOURCE = Pattern.compile("\"source\"\\s*:\\s*\"([^\"]*)\"");

    /**
     * The stub of Node.js: {@code --version} prints a version, every other call writes its arguments, one per
     *   line, into the file {@code arguments} next to the stub and exits with the code of the tool for errors in
     *   the files.
     */
    private static final String STUB = """
            #!/bin/sh
            if [ "$1" = "--version" ]; then
              echo v26.0.0-stub
              exit 0
            fi
            : > "$(dirname "$0")/arguments"
            for argument in "$@"; do printf '%s\\n' "$argument" >> "$(dirname "$0")/arguments"; done
            exit 1
            """;

    /**
     * The jars that the run passed with {@code --jar}.
     */
    private static List<Path> jarsOfTheRun;

    /**
     * The assembled release, with its links resolved.
     */
    private static Path release;

    @TempDir
    static Path temporary;

    /**
     * @return The entries of the jars that are DSL files, each as {@code <jar relative to the release>!/<entry>}.
     */
    private static SortedSet<String> dslEntriesOf(final List<Path> jars) throws IOException {
        final SortedSet<String> entries = new TreeSet<>();
        for(final Path jar : jars) {
            final String relative = release.relativize(jar.toRealPath()).toString();
            try(ZipFile zip = new ZipFile(jar.toFile())) {
                zip.stream()
                   .map(ZipEntry::getName)
                   .filter(ReleaseJarsIT::isDslFile)
                   .forEach(name -> entries.add(relative + "!/" + name));
            }
        }

        return entries;
    }

    /**
     * Runs {@code evoal-lang export} with the modules and the arguments in an empty folder.
     *
     * @return The sources of the exported files, in the order of {@code index.json}.
     */
    private static List<String> export(final List<String> command, final List<String> modules, final String name,
                                       final List<String> arguments) throws IOException, InterruptedException {
        final Path work = Files.createDirectories(temporary.resolve(name + "-work"));
        final Path output = temporary.resolve(name);
        final List<String> full = new ArrayList<>(command);
        full.add("export");
        modules.forEach(module -> {
            full.add("--module");
            full.add(module);
        });
        full.add("--output");
        full.add(output.toString());
        full.addAll(arguments);

        final String text = run(new ProcessBuilder(full).directory(work.toFile()), 0);
        final String index = Files.readString(output.resolve("index.json"));
        final Matcher sources = SOURCE.matcher(index);
        final List<String> found = new ArrayList<>();
        while(sources.find()) {
            found.add(sources.group(1));
        }

        Assertions.assertFalse(found.isEmpty(), text);

        return found;
    }

    /**
     * @return The jars that {@code evoal-lang} reads with {@code --home}: {@code modules/*.jar} and
     *   {@code plugins/<plugin>/*.jar} of plugin folders whose names do not start with a dot.
     */
    private static List<Path> homeJars() throws IOException {
        final List<Path> jars = new ArrayList<>(jarsIn(release.resolve("modules")));
        try(Stream<Path> plugins = Files.list(release.resolve("plugins"))) {
            for(final Path plugin : plugins.sorted().toList()) {
                final boolean isPlugin = Files.isDirectory(plugin) && !plugin.getFileName().toString().startsWith(".");
                if(isPlugin) {
                    jars.addAll(jarsIn(plugin));
                }
            }
        }

        return jars;
    }

    private static boolean isDslFile(final String name) {
        return name.endsWith(".dl") || name.endsWith(".ddl") || name.endsWith(".ol");
    }

    /**
     * @return The jars in the folder, sorted.
     */
    private static List<Path> jarsIn(final Path folder) throws IOException {
        try(Stream<Path> files = Files.list(folder)) {
            return files.filter(Files::isRegularFile)
                        .filter(file -> file.getFileName().toString().endsWith(".jar"))
                        .sorted()
                        .toList();
        }
    }

    /**
     * @param arguments The arguments of a call of the tool.
     * @return The values of its {@code --jar} options.
     */
    private static List<Path> jarsOf(final List<String> arguments) {
        final List<Path> jars = new ArrayList<>();
        for(int i = 0; i + 1 < arguments.size(); ++i) {
            if("--jar".equals(arguments.get(i))) {
                final String jar = arguments.get(i + 1);
                jars.add(Path.of(jar));
            }
        }

        return jars;
    }

    /**
     * Starts a search with the stub of Node.js and reads the jars of the call of the tool from the arguments
     *   that the stub wrote.
     */
    @BeforeAll
    static void readTheJarsOfARun() throws IOException, InterruptedException {
        final Path root = Path.of(System.getProperty("evoal.regressions.root", "../../../.."));
        release = root.resolve("evoal").toRealPath();

        final Path stubHome = stubHome();
        final Path configuration = Files.createDirectories(temporary.resolve("configuration"));
        Files.writeString(configuration.resolve("search.ol"), "module search {}");
        final Path output = Files.createDirectories(temporary.resolve("output"));
        final String shell = System.getProperty("evoal.regressions.shell", "bash");
        final ProcessBuilder builder = new ProcessBuilder(shell, release.resolve("bin/evoal-search.sh").toString(),
                                                          configuration.toString(), "search.ol", output.toString());
        builder.environment().put("EVOAL_HOME", release.toString());
        builder.environment().put("EVOAL_LANG_HOME", stubHome.toString());

        final String text = run(builder, 3);
        final Path arguments = stubHome.resolve("node/bin/arguments");
        Assertions.assertTrue(Files.isRegularFile(arguments), "the run called the stub of evoal-lang:\n" + text);

        final List<String> lines = Files.readAllLines(arguments);
        jarsOfTheRun = jarsOf(lines);
    }

    /**
     * Runs the process and checks its exit code.
     *
     * @return Its standard output and standard error.
     */
    private static String run(final ProcessBuilder builder, final int exitCode)
            throws IOException, InterruptedException {
        builder.redirectErrorStream(true);
        final Process process = builder.start();
        final String text = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        Assertions.assertTrue(process.waitFor(5, TimeUnit.MINUTES), "the process ends");
        Assertions.assertEquals(exitCode, process.exitValue(), text);

        return text;
    }

    /**
     * @return A folder with the stub of Node.js as {@code node/bin/node} and an empty
     *   {@code language-server/evoal-lang.cjs}, for {@code EVOAL_LANG_HOME}.
     */
    private static Path stubHome() throws IOException {
        final Path home = temporary.resolve("stub");
        final Path node = home.resolve("node/bin/node");
        final Path tool = home.resolve("language-server/evoal-lang.cjs");
        Files.createDirectories(node.getParent());
        Files.createDirectories(tool.getParent());
        Files.writeString(node, STUB);
        Files.createFile(tool);
        final Set<PosixFilePermission> executable = PosixFilePermissions.fromString("rwxr-xr-x");
        Files.setPosixFilePermissions(node, executable);

        return home;
    }

    @Nested
    @DisplayName("given the jars of a run and the jars of the installation")
    public class GivenTheJarsOfARun {
        @Test
        public void bothHaveTheSameDslFiles() throws IOException {
            // given
            final List<Path> installation = homeJars();

            // when
            final SortedSet<String> ofTheRun = dslEntriesOf(jarsOfTheRun);
            final SortedSet<String> ofTheInstallation = dslEntriesOf(installation);

            // then
            Assertions.assertFalse(ofTheRun.isEmpty());
            Assertions.assertEquals(ofTheInstallation, ofTheRun);
        }

        @Test
        public void theToolExportsEachDlModuleFromTheSameFile() throws IOException, InterruptedException {
            // given
            final List<String> modules = dslEntriesOf(homeJars()).stream()
                                                                 .map(entry -> entry.substring(entry.indexOf("!/") + 2))
                                                                 .filter(entry -> entry.endsWith(".dl"))
                                                                 .map(entry -> entry.substring(0, entry.length() - 3))
                                                                 .map(entry -> entry.replace('/', '.'))
                                                                 .distinct()
                                                                 .toList();
            final List<String> script = List.of(release.resolve("bin/evoal-lang.sh").toString());
            final List<String> tool = List.of(release.resolve("node/bin/node").toString(),
                                              release.resolve("language-server/evoal-lang.cjs").toString());
            final List<String> jarArguments = jarsOfTheRun.stream()
                                                          .flatMap(jar -> Stream.of("--jar", jar.toString()))
                                                          .toList();

            // when
            final List<String> withHome = export(script, modules, "home", List.of());
            final List<String> withJars = export(tool, modules, "jars", jarArguments);

            // then
            Assertions.assertEquals(withHome, withJars);
        }
    }

    @Nested
    @DisplayName("given the jars of the release")
    public class GivenTheJarsOfTheRelease {
        @Test
        public void noneIsAJarOfXtext() throws IOException {
            // when
            final List<String> jars;
            try(Stream<Path> files = Files.walk(release)) {
                jars = files.map(file -> file.getFileName().toString())
                            .filter(name -> name.endsWith(".jar"))
                            .toList();
            }

            // then
            final List<String> jarsOfXtext = jars.stream()
                                                 .filter(name -> JAR_OF_XTEXT.matcher(name).matches())
                                                 .toList();
            Assertions.assertFalse(jars.isEmpty());
            Assertions.assertEquals(List.of(), jarsOfXtext);
        }
    }
}
