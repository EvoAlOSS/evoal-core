package de.evoal.core.api.languages;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import de.evoal.core.language.main.EvoalLang;

/**
 * A folder with a stub of {@code node/bin/node} and an empty {@code language-server/evoal-lang.cjs}, so that
 *   the loaders that start {@link EvoalLang} can be tested without Node.js. The stub is a shell script:
 *   {@code node --version} counts its calls and prints the version, and a call of the tool counts its calls,
 *   waits for a process of its own if it {@link #hangs()}, writes its arguments into {@code arguments}, copies
 *   the file of {@code --override-file} ({@link #overrideFile()}), prints
 *   the files {@code stdout} and {@code stderr}, copies the folder {@code export} into the output folder, with
 *   the sources {@code file:/work/} of its {@code index.json} replaced by the folder of {@link #work(Path)},
 *   and exits with the code of {@link #exitCode(int)}.
 * <p>
 * It is a copy of the stub in the tests of core.language, as the test classes of a module are not part of
 *   its jar.
 */
public final class StubTool {
    /**
     * The message of {@code evoal-lang} for a module of {@code --module} that is not found, in the wording of
     *   {@code documentsOfModules} of {@code src/languages-ts/language-node/src/cli/evoal-lang.ts}, which its
     *   test {@code a module that is not found is named} pins with the exit code {@value EvoalLang#FAILURE}.
     *   {@code DefinitionModules} recognises it, so the tests of both sides fail if the wording drifts.
     */
    public static final String MODULE_NOT_FOUND = "evoal-lang: The module de.evoal.test.other of --module is not "
                                                  + "found: no folder and no jar has de/evoal/test/other.dl.";

    private static final String SCRIPT = """
            #!/bin/sh
            here=$(cd "$(dirname "$0")/../.." && pwd)
            if [ "$1" = "--version" ]; then
              versions=$(cat "$here/versions" 2>/dev/null || echo 0)
              echo $((versions + 1)) > "$here/versions"
              if [ -f "$here/broken" ]; then exit 1; fi
              echo v26.0.0-stub
              exit 0
            fi
            count=$(cat "$here/calls" 2>/dev/null || echo 0)
            echo $((count + 1)) > "$here/calls"
            if [ -f "$here/hanging" ]; then
              sleep 300 &
              echo $! > "$here/child"
              wait
            fi
            : > "$here/arguments"
            for argument in "$@"; do printf '%s\\n' "$argument" >> "$here/arguments"; done
            rm -f "$here/override-file"
            output=""
            previous=""
            for argument in "$@"; do
              if [ "$previous" = "--output" ]; then output="$argument"; fi
              if [ "$previous" = "--override-file" ]; then cp "$argument" "$here/override-file"; fi
              previous="$argument"
            done
            if [ -f "$here/stdout" ]; then cat "$here/stdout"; fi
            if [ -f "$here/stderr" ]; then cat "$here/stderr" >&2; fi
            code=$(cat "$here/exit-code" 2>/dev/null || echo 0)
            if [ "$code" = "0" ] && [ -d "$here/export" ]; then
              mkdir -p "$output"
              cp -R "$here/export/." "$output/"
              work=$(cat "$here/work" 2>/dev/null || echo /work)
              sed "s|file:/work/|file:$work/|g" "$here/export/index.json" > "$output/index.json"
            fi
            exit "$code"
            """;

    private final Path home;

    private StubTool(final Path home) {
        this.home = home;
    }

    /**
     * @return The arguments of the last call of the tool, after the name of the bundled tool.
     */
    public List<String> arguments() {
        try {
            final List<String> lines = Files.readAllLines(home.resolve("arguments"));

            return lines.subList(1, lines.size());
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Lets {@code node --version} fail, as for the Node.js of another platform.
     */
    public StubTool broken() {
        return write("broken", "");
    }

    /**
     * @return How often the tool was called, without the checks of Node.js.
     */
    public int calls() {
        return count("calls");
    }

    /**
     * @return The process that a call of a tool that {@link #hangs()} waits for, once it was started.
     */
    public Optional<ProcessHandle> child() {
        try {
            final Path child = home.resolve("child");
            if(!Files.exists(child)) {
                return Optional.empty();
            }

            final String pid = Files.readString(child).strip();

            return pid.isEmpty() ? Optional.empty() : ProcessHandle.of(Long.parseLong(pid));
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * @return The number in the file of the stub, 0 if it does not exist.
     */
    private int count(final String name) {
        try {
            final Path file = home.resolve(name);

            return Files.exists(file) ? Integer.parseInt(Files.readString(file).strip()) : 0;
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Deletes a folder with its files, if it exists.
     */
    private static void deleteFolder(final Path folder) throws IOException {
        if(!Files.exists(folder)) {
            return;
        }

        try(Stream<Path> files = Files.walk(folder)) {
            final List<Path> deepestFirst = files.sorted(Comparator.reverseOrder())
                                                 .toList();
            for(final Path file : deepestFirst) {
                Files.delete(file);
            }
        }
    }

    /**
     * Lets every call of the tool exit with the code.
     */
    public StubTool exitCode(final int code) {
        return write("exit-code", Integer.toString(code));
    }

    /**
     * Lets every call copy an exported folder of the test resources, e.g. {@code de/evoal/core/exported/ddl-imports}
     *   (its folder {@code export}), instead of the folder of an earlier call of this method.
     */
    public StubTool export(final String resource) {
        try {
            final URL url = StubTool.class.getClassLoader().getResource(resource + "/export/index.json");
            if(url == null) {
                throw new IllegalArgumentException("The test resource " + resource + " is missing.");
            }

            final Path source = Path.of(url.toURI()).getParent();
            final Path target = home.resolve("export");
            deleteFolder(target);
            try(Stream<Path> files = Files.list(source)) {
                Files.createDirectories(target);
                for(final Path file : files.toList()) {
                    Files.copy(file, target.resolve(file.getFileName().toString()));
                }
            }

            return this;
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        } catch(final URISyntaxException e) {
            throw new IllegalArgumentException(e);
        }
    }

    /**
     * Lets every call of the tool start a process that runs for five minutes and wait for it, as a tool that
     *   does not end.
     */
    public StubTool hangs() {
        return write("hanging", "");
    }

    /**
     * @return The folder with {@code node/} and {@code language-server/}.
     */
    public Path home() {
        return home;
    }

    /**
     * Creates the stub in the folder.
     *
     * @param home An empty folder.
     * @return The stub.
     */
    public static StubTool in(final Path home) {
        try {
            final Path node = home.resolve("node/bin/node");
            Files.createDirectories(node.getParent());
            Files.writeString(node, SCRIPT);
            Files.setPosixFilePermissions(node, PosixFilePermissions.fromString("rwxr-xr-x"));
            final Path tool = home.resolve("language-server/evoal-lang.cjs");
            Files.createDirectories(tool.getParent());
            Files.writeString(tool, "");

            return new StubTool(home);
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * @return The content of the file of {@code --override-file} of the last call of the tool, nothing if that call
     *   had none.
     */
    public Optional<String> overrideFile() {
        try {
            final Path file = home.resolve("override-file");

            return Files.exists(file) ? Optional.of(Files.readString(file)) : Optional.empty();
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Lets every call print the text on the standard error.
     */
    public StubTool standardError(final String text) {
        return write("stderr", text);
    }

    /**
     * Lets every call print the text on the standard output.
     */
    public StubTool standardOutput(final String text) {
        return write("stdout", text);
    }

    /**
     * @return The tool with the stub and the jars.
     */
    public EvoalLang tool(final Path... jars) {
        return new EvoalLang(home, List.of(jars));
    }

    /**
     * @return How often {@code node --version} was called.
     */
    public int versionChecks() {
        return count("versions");
    }

    /**
     * Lets the sources {@code file:/work/} of the export name files in the folder instead.
     */
    public StubTool work(final Path folder) {
        return write("work", folder.toAbsolutePath().toString());
    }

    private StubTool write(final String name, final String content) {
        try {
            Files.writeString(home.resolve(name), content);

            return this;
        } catch(final IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
