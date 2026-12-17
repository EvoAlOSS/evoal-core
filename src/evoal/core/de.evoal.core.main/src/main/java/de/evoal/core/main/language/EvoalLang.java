package de.evoal.core.main.language;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import de.evoal.core.main.credits.InstalledJars;

/**
 * Starts the command-line tool {@code evoal-lang} ({@code language-server/evoal-lang.cjs}) with the Node.js of
 *   the installation ({@code node/bin/node}, {@code node.exe} on Windows), as {@code bin/evoal-lang.sh} does,
 *   but without a shell. Before the first call, it makes the checks of {@code evoal-lang.sh} with the same
 *   messages, once per Node.js and process. The installation is the folder above core.main's jar, unless the
 *   environment variable {@value #HOME_VARIABLE} names another folder with {@code node/} and
 *   {@code language-server/}, e.g. for a run outside an installation.
 * <p>
 * The tool finds imported files as a run does: in the working folder of the run, in the folders of the
 *   search path, in the folders of the run's module path, e.g. {@code target/classes} of a launch from an IDE,
 *   which follow the search path with the same layout as a jar, and in the jars of the run's module path that
 *   hold DSL files ({@code --jar}).
 */
@Slf4j
public final class EvoalLang {
    /**
     * The exit code of the tool for errors in the files.
     */
    public static final int ERRORS = 1;

    /**
     * The exit code of the tool for wrong arguments or a failure.
     */
    public static final int FAILURE = 2;

    /**
     * The environment variable that names a folder with {@code node/} and {@code language-server/} instead
     *   of the installation.
     */
    public static final String HOME_VARIABLE = "EVOAL_LANG_HOME";

    /**
     * The entries of the search path that were left out with a warning, so that each is named once per process.
     */
    private static final Set<String> LEFT_OUT_ENTRIES = ConcurrentHashMap.newKeySet();

    /**
     * The message of {@code evoal-lang.sh} for an installation without Node.js or the tool. {@code %s} is the
     *   folder.
     */
    static final String MISSING = "The installation %s has no Node.js (node/bin/) or no evoal-lang "
                                  + "(language-server/evoal-lang.cjs).";

    /**
     * The versions of the Node.js executables whose checks passed, so that each is checked once per process.
     */
    private static final Map<Path, String> NODE_VERSIONS = new ConcurrentHashMap<>();

    /**
     * The message of {@code evoal-lang.sh} for a Node.js that does not start. {@code %s} is the executable.
     */
    static final String NOT_RUNNING = "The Node.js of the installation (%s) does not run on this system. Use the "
                                      + "package of your platform (linux-x86_64, linux-arm64, macosx-arm64, "
                                      + "macosx-x86_64 or windows-x86_64). On Linux, Node.js needs the library "
                                      + "libatomic1 (e.g. apt-get install libatomic1).";

    /**
     * The tool of the run with the jars of the module path, see {@link #current()}.
     */
    private static EvoalLang current;

    /**
     * The folder with {@code node/} and {@code language-server/}.
     */
    private final Path home;

    /**
     * The jars that the tool searches for imported files.
     */
    private final List<Path> jars;

    /**
     * The folders of the module path, which the tool searches for imported files after the folders of the
     *   search path.
     */
    private final List<Path> moduleFolders;

    /**
     * @param home The folder with {@code node/} and {@code language-server/}.
     * @param jars The jars that the tool searches for imported files, in their order.
     */
    public EvoalLang(final @NonNull Path home, final @NonNull List<Path> jars) {
        this(home, jars, List.of());
    }

    /**
     * @param home The folder with {@code node/} and {@code language-server/}.
     * @param jars The jars that the tool searches for imported files, in their order.
     * @param moduleFolders The folders of the module path, which the tool searches for imported files after
     *   the folders of the search path, in their order.
     */
    public EvoalLang(final @NonNull Path home, final @NonNull List<Path> jars,
                     final @NonNull List<Path> moduleFolders) {
        this.home = home.toAbsolutePath().normalize();
        this.jars = List.copyOf(jars);
        this.moduleFolders = List.copyOf(moduleFolders);
    }

    /**
     * Makes the checks of {@code evoal-lang.sh}: Node.js and the tool exist, and {@code node --version} works.
     *
     * @param node The Node.js executable.
     * @return The version of Node.js.
     * @throws EvoalLangException If a check fails, with the message of {@code evoal-lang.sh}.
     */
    private String checkNode(final Path node) {
        final Path tool = tool();
        final boolean isMissing = !Files.isRegularFile(node) || !Files.isRegularFile(tool);
        if(isMissing) {
            final String missing = MISSING.formatted(home);
            throw new EvoalLangException(missing);
        }

        final String notRunning = NOT_RUNNING.formatted(node);
        final String executable = node.toString();
        final Process process;
        try {
            process = new ProcessBuilder(executable, "--version").redirectErrorStream(true)
                                                                 .start();
        } catch(final IOException e) {
            throw new EvoalLangException(notRunning, e);
        }

        try {
            final InputStream standardOutput = process.getInputStream();
            final byte[] bytes = standardOutput.readAllBytes();
            final String output = new String(bytes, StandardCharsets.UTF_8);
            final int exitCode = process.waitFor();
            if(exitCode != 0) {
                throw new EvoalLangException(notRunning);
            }

            return output.strip();
        } catch(final IOException e) {
            throw new EvoalLangException(notRunning, e);
        } catch(final InterruptedException e) {
            destroy(process);
            Thread.currentThread().interrupt();
            throw new EvoalLangException("The check of Node.js (" + node + ") was interrupted.", e);
        }
    }

    /**
     * @return The command that exports the file and the modules into the output folder. The folders of the
     *   module path follow the folders of the search path.
     */
    List<String> command(final Optional<Path> file, final List<String> modules, final List<Path> searchPath,
                         final Path output) {
        final Path node = node();
        final Path tool = tool();
        final List<String> command = new ArrayList<>();
        command.add(node.toString());
        command.add(tool.toString());
        command.add("export");
        file.map(Path::toAbsolutePath)
            .map(Path::toString)
            .ifPresent(command::add);
        for(final String module : modules) {
            command.add("--module");
            command.add(module);
        }

        command.add("--output");
        command.add(output.toString());
        final List<Path> folders = new ArrayList<>(searchPath);
        folders.addAll(moduleFolders);
        for(final Path folder : folders) {
            command.add("--search-path");
            command.add(folder.toString());
        }

        for(final Path jar : jars) {
            command.add("--jar");
            command.add(jar.toString());
        }

        return command;
    }

    /**
     * @return The tool of this run: the folder of {@value #HOME_VARIABLE} or the installation, the jars of the
     *   module path that hold DSL files and the folders of the module path. The jars are opened once per
     *   process, when the tool is created.
     */
    public static synchronized EvoalLang current() {
        if(current == null) {
            final String variable = System.getenv(HOME_VARIABLE);
            final Path home = homeOf(variable);
            final List<Path> jars = InstalledJars.moduleJars()
                                                 .stream()
                                                 .filter(EvoalLang::hasDslFiles)
                                                 .toList();
            final List<Path> moduleFolders = InstalledJars.moduleFolders();
            current = new EvoalLang(home, jars, moduleFolders);
        }

        return current;
    }

    /**
     * Deletes a folder with its files, and logs a failure.
     */
    static void deleteFolder(final Path folder) {
        if(folder == null || !Files.exists(folder)) {
            return;
        }

        try {
            Files.walkFileTree(folder, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult postVisitDirectory(final Path directory, final IOException e)
                        throws IOException {
                    if(e != null) {
                        throw e;
                    }

                    Files.delete(directory);
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFile(final Path file, final BasicFileAttributes attributes)
                        throws IOException {
                    Files.delete(file);
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch(final IOException e) {
            log.warn("Cannot delete the temporary folder '{}'.", folder, e);
        }
    }

    /**
     * Ends the process and the processes that it started, e.g. after the thread that waits for it was
     *   interrupted, so that no Node.js keeps running without a reader.
     */
    private static void destroy(final Process process) {
        process.descendants()
               .forEach(ProcessHandle::destroyForcibly);
        process.destroyForcibly();
    }

    /**
     * @param searchPath The value of {@code core:search-path}, {@code null} if it is not set.
     * @return Its entries, separated by the {@link File#pathSeparator}. Empty entries, e.g. of a separator at
     *   the end or of two in a row, are left out.
     */
    public static List<String> entriesOf(final String searchPath) {
        if(searchPath == null) {
            return List.of();
        }

        return Arrays.stream(searchPath.split(File.pathSeparator))
                     .filter(entry -> !entry.isEmpty())
                     .toList();
    }

    /**
     * @param searchPath The entries of the search path.
     * @return The absolute folders of the entries, in their order. An empty entry is left out, a missing
     *   folder with a warning on the standard error, once per process, as the editor finds nothing in such a
     *   folder.
     */
    List<Path> existingFolders(final Collection<String> searchPath) {
        final List<Path> folders = new ArrayList<>();
        for(final String entry : searchPath) {
            if(entry == null || entry.isEmpty()) {
                continue;
            }

            final Path folder = Path.of(entry).toAbsolutePath().normalize();
            if(!Files.isDirectory(folder)) {
                warnOnce(entry);
                continue;
            }

            folders.add(folder);
        }

        return folders;
    }

    /**
     * Exports the models of a configuration and of DL modules into a new temporary folder, which the caller
     *   deletes by closing the result, also after an error. The tool runs in the working folder of the run,
     *   so imports are found as in the editor. No time limit applies: a long export is slow, not wrong. If the
     *   thread is interrupted, the tool is ended.
     *
     * @param file The configuration, nothing to export only modules.
     * @param modules The names of DL modules to export as well, e.g. {@code de.evoal.pipeline.base}.
     * @param searchPath The folders of the search path ({@code core:search-path}), in their order. Empty
     *   entries are left out, missing folders with a warning.
     * @return The exit code, the messages and the folder.
     * @throws EvoalLangException If Node.js is missing or does not start, the temporary folder cannot be
     *   created, or the tool fails (exit code {@value #FAILURE} or another unknown one). The message names the
     *   folder or the Node.js, or has the exit code and the standard error of the tool.
     */
    public Export export(final @NonNull Optional<Path> file, final @NonNull List<String> modules,
                         final @NonNull List<String> searchPath) {
        nodeVersion();

        final String systemTemporary = System.getProperty("java.io.tmpdir");
        final Path temporary = temporaryFolderIn(Path.of(systemTemporary));
        try {
            final Path output = temporary.resolve("export");
            final List<Path> folders = existingFolders(searchPath);
            final List<String> command = command(file, modules, folders, output);

            return run(command, output);
        } catch(final RuntimeException e) {
            deleteFolder(temporary);
            throw e;
        }
    }

    /**
     * @return Whether the jar holds a DL, DDL or OL file, which an import can name. A jar that cannot be read
     *   is kept, so that the tool names it.
     */
    static boolean hasDslFiles(final Path jar) {
        try(ZipFile zip = new ZipFile(jar.toFile())) {
            return zip.stream()
                      .map(ZipEntry::getName)
                      .anyMatch(EvoalLang::isDslFile);
        } catch(final IOException e) {
            return true;
        }
    }

    /**
     * @return The folder with {@code node/} and {@code language-server/}.
     */
    public Path home() {
        return home;
    }

    /**
     * @param variable The value of {@value #HOME_VARIABLE}, {@code null} if it is not set.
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

    /**
     * @return The Node.js executable.
     */
    Path node() {
        final Path node = home.resolve("node").resolve("bin").resolve("node");
        final Path windowsNode = node.resolveSibling("node.exe");

        return Files.isRegularFile(windowsNode) ? windowsNode : node;
    }

    /**
     * Makes the checks of {@code evoal-lang.sh} once per Node.js and process: Node.js and the tool exist, and
     *   {@code node --version} works.
     *
     * @return The version of Node.js, e.g. {@code v26.0.0}.
     * @throws EvoalLangException If a check fails, with the message of {@code evoal-lang.sh}.
     */
    public String nodeVersion() {
        final Path node = node();

        return NODE_VERSIONS.computeIfAbsent(node, this::checkNode);
    }

    /**
     * @return The content of the stream, read by a thread of its own, so that it does not wait for threads
     *   of a shared pool, e.g. of a parallel evaluation.
     */
    private static FutureTask<String> read(final InputStream stream) {
        final FutureTask<String> task = new FutureTask<>(() -> {
            try(stream) {
                final byte[] bytes = stream.readAllBytes();

                return new String(bytes, StandardCharsets.UTF_8);
            }
        });
        Thread.ofPlatform()
              .daemon()
              .name("evoal-lang output")
              .start(task);

        return task;
    }

    /**
     * Runs the tool and reads its standard output and standard error while it runs, so that a full pipe
     *   cannot block it.
     *
     * @return The exit code, the messages and the output folder.
     * @throws EvoalLangException If the tool does not start, fails, or the thread is interrupted, which ends
     *   the tool.
     */
    private Export run(final List<String> command, final Path output) {
        log.debug("Starting {}.", command);

        final Process process;
        try {
            process = new ProcessBuilder(command).start();
        } catch(final IOException e) {
            throw new EvoalLangException("Cannot start evoal-lang with " + node() + ": " + e.getMessage(), e);
        }

        try {
            process.getOutputStream().close();
            final FutureTask<String> standardOutput = read(process.getInputStream());
            final FutureTask<String> standardError = read(process.getErrorStream());
            final int exitCode = process.waitFor();
            final String out = standardOutput.get();
            final String err = standardError.get();
            if(exitCode != 0 && exitCode != ERRORS) {
                throw new EvoalLangException(exitCode, err);
            }

            final List<String> messages = out.lines()
                                             .filter(line -> !line.isBlank())
                                             .toList();

            return new Export(exitCode, messages, err, output);
        } catch(final IOException e) {
            destroy(process);
            throw new EvoalLangException("Cannot run evoal-lang with " + node() + ": " + e.getMessage(), e);
        } catch(final InterruptedException e) {
            destroy(process);
            Thread.currentThread().interrupt();
            throw new EvoalLangException("The export of the configuration was interrupted.", e);
        } catch(final ExecutionException e) {
            destroy(process);
            throw new EvoalLangException("Cannot read the output of evoal-lang: " + e.getCause().getMessage(), e);
        }
    }

    /**
     * Creates a new folder for an export.
     *
     * @param parent The folder in which it is created, e.g. the temporary folder of the system.
     * @return The new folder.
     * @throws EvoalLangException If the folder cannot be created, so that the run ends as for a failure of the
     *   tool.
     */
    static Path temporaryFolderIn(final Path parent) {
        try {
            return Files.createTempDirectory(parent, "evoal-lang-");
        } catch(final IOException e) {
            throw new EvoalLangException("Cannot create a temporary folder in " + parent + " for the models of "
                                         + "the configuration: " + e.getMessage(), e);
        }
    }

    /**
     * @return The bundled tool.
     */
    Path tool() {
        return home.resolve("language-server").resolve("evoal-lang.cjs");
    }

    /**
     * Warns on the standard error that an entry of the search path is left out, unless the process warned
     *   about it before. The warning goes to the standard error as the messages of the tool, since the log
     *   shows only errors by default.
     */
    private static void warnOnce(final String entry) {
        final boolean isNew = LEFT_OUT_ENTRIES.add(entry);
        if(isNew) {
            System.err.println("Warning: The folder '" + entry + "' of core:search-path is missing or no folder "
                               + "and is left out.");
        }
    }

    /**
     * The result of a call of the tool.
     *
     * @param exitCode The exit code of the tool: 0 without errors, {@value #ERRORS} with errors in the files.
     * @param messages The lines of the standard output, the errors and warnings of the files.
     * @param errorOutput The standard error, e.g. warnings about the installation.
     * @param folder The output folder, which has the models if the exit code is 0.
     */
    public record Export(int exitCode, List<String> messages, String errorOutput, Path folder)
            implements AutoCloseable {
        /**
         * Deletes the output folder.
         */
        @Override
        public void close() {
            deleteFolder(folder.getParent());
        }

        /**
         * @return Whether the files have no errors, so that the folder has their models.
         */
        public boolean isValid() {
            return exitCode == 0;
        }
    }
}
