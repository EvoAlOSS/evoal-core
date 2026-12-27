package de.evoal.core.junit.dsl;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.JarURLConnection;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLClassLoader;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;

import de.evoal.core.language.api.ExportedModels;
import de.evoal.core.language.main.EvoalLang;
import de.evoal.core.language.main.EvoalLangException;

/**
 * Loads and parses DSL files of EvoAl for tests: files from the class path
 *   ({@link #loadFromClasspath(String)}, also with a class loader of its own), files from the file
 *   system ({@link #loadFromFile(Path)}) and texts ({@link #parse(String, String)}). The extension
 *   of the file name selects the language: {@code ddl}, {@code dl}, {@code generator}, {@code mll}
 *   or {@code ol}, compared as written ({@code x.OL} is unknown). Tests load DSL files with this
 *   helper instead of a resource set of their own.
 * <p>
 * The helper reads every file as a run does: the command-line tool {@code evoal-lang} exports it with the
 *   files that it imports ({@link EvoalLang}), and {@link ExportedModels} reads the models of the export
 *   with the line of each element and the text of each expression. The tool checks the syntax, the
 *   references and all checks of the languages, and the helper fails on an error. Warnings are logged and do
 *   not fail the load. Every load reads new models, so tests share no model objects. The tool runs once per
 *   input and JVM: a load of the same file, module or text with the same search places reads the models anew
 *   from a copy of the first export, as long as the files that the export read and the jars of the search places
 *   are unchanged. A new file that the tool would find before one that the export read is not noticed: the load
 *   still reads the first export. The models of {@code @EcoreType} ({@code .ecore}) are not compared, as the
 *   tool does not read them and the export does not depend on them. The copies are deleted when the JVM ends,
 *   the other temporary folders after reading.
 * <p>
 * The tool runs with the Node.js of the folder that the environment variable {@value EvoalLang#HOME_VARIABLE}
 *   names, a folder with {@code node/} and {@code language-server/}, which {@code ci/setup-evoal-lang.sh <folder>}
 *   of evoal-core fills. Without it every load fails at once with a message that names the variable and the
 *   script.
 * <p>
 * The tool finds imported files in these places, in this order: the working folder of the test, the folder of
 *   the class path that the loaded file comes from, the folder of the class path that the calling test class
 *   comes from (Surefire patches {@code target/test-classes} into the module under test, so the module path
 *   does not name it), the folders of the class loader of {@link #loadFromClasspath(String, ClassLoader)} and
 *   those of the module path and the class path of the JVM, and the jars with DSL files in the same order, after
 *   the jar that the loaded file comes from. The tool searches every folder before the jars, so a file in a
 *   folder of the JVM still precedes one of the same name in a jar of the class loader.
 */
@Slf4j
public final class LanguageHelper {
    /**
     * The exports of this JVM by their input and search places.
     */
    private static final Map<String, CachedExport> EXPORTS = new ConcurrentHashMap<>();

    /**
     * The extensions of the languages.
     */
    private static final List<String> EXTENSIONS = List.of("ddl", "dl", "generator", "mll", "ol");

    /**
     * Whether a jar holds a DL, DDL or OL file, which an import can name, by the jar with its size and the time
     *   of its last change ({@link SearchPlaces#stateOf(Path)}). Each jar is opened once per JVM, and again
     *   after a change.
     */
    private static final Map<String, Boolean> HAS_DSL_FILES = new ConcurrentHashMap<>();

    /**
     * The message for a folder of {@value EvoalLang#HOME_VARIABLE} without Node.js or the tool. {@code %s} is
     *   the folder.
     */
    static final String INCOMPLETE_HOME = "The folder %s of the environment variable " + EvoalLang.HOME_VARIABLE
                                          + " has no Node.js (node/bin/node) or no evoal-lang "
                                          + "(language-server/evoal-lang.cjs), but the tests read their DSL files "
                                          + "through evoal-lang. Fill it with the script of evoal-core "
                                          + "ci/setup-evoal-lang.sh <folder>.";

    /**
     * A message of the tool, e.g. {@code search.ol:12:5: error: 'rate' expects a real}.
     */
    private static final Pattern MESSAGE = Pattern.compile("^.*?:\\d+:\\d+: (error|warning): .*$");

    /**
     * The message for a missing {@value EvoalLang#HOME_VARIABLE}.
     */
    static final String MISSING_HOME = "The environment variable " + EvoalLang.HOME_VARIABLE + " is not set, but "
                                       + "the tests read their DSL files through evoal-lang. Set it to a folder "
                                       + "with Node.js (node/bin/node) and evoal-lang "
                                       + "(language-server/evoal-lang.cjs), which the script of evoal-core "
                                       + "ci/setup-evoal-lang.sh <folder> fills: "
                                       + "export " + EvoalLang.HOME_VARIABLE
                                       + "=$(ci/setup-evoal-lang.sh <folder>).";

    /**
     * The number of the next copy of an export in the cache folder.
     */
    private static final AtomicInteger NEXT_COPY = new AtomicInteger();

    /**
     * The folder with the copies of the exports, created by the first export and deleted when the JVM ends.
     */
    private static Path cacheFolder;

    /**
     * The search places of the JVM, read once.
     */
    private static SearchPlaces jvmPlaces;

    private LanguageHelper() {}

    /**
     * @return The folder with the copies of the exports, created on the first call and deleted when the JVM
     *   ends.
     */
    private static synchronized Path cacheFolder() {
        if(cacheFolder == null) {
            final Path folder = temporaryFolder("evoal-lang-cache-");
            final Thread deletion = new Thread(() -> deleteFolder(folder), "evoal-lang cache deletion");
            Runtime.getRuntime().addShutdownHook(deletion);
            cacheFolder = folder;
        }

        return cacheFolder;
    }

    /**
     * @return The folder of the class path that the first class outside this helper on the stack comes from,
     *   e.g. {@code target/test-classes} of the calling test.
     */
    private static Optional<Path> callerFolder() {
        final StackWalker walker = StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE);
        final Optional<Class<?>> caller = walker.walk(frames -> frames.map(StackWalker.StackFrame::getDeclaringClass)
                                                                      .filter(type -> type != LanguageHelper.class)
                                                                      .findFirst());

        return caller.flatMap(LanguageHelper::classPathFolderOf);
    }

    /**
     * @param name The name of an entry of the class path or a path.
     * @return The folder of the class path that holds the entry: the URL of the entry without the name.
     */
    private static Optional<Path> classPathFolderOf(final URL url, final String name) {
        final String text = url.toString();
        final boolean isFolderEntry = isFile(url) && text.endsWith(name);
        if(!isFolderEntry) {
            return Optional.empty();
        }

        final int folderLength = text.length() - name.length();
        final String folder = text.substring(0, folderLength);
        try {
            final java.net.URI uri = new java.net.URI(folder);
            final Path path = Path.of(uri);

            return Optional.of(path);
        } catch(final URISyntaxException | IllegalArgumentException e) {
            log.debug("Cannot read the folder of '{}'.", url, e);

            return Optional.empty();
        }
    }

    /**
     * @param type A class.
     * @return The folder of the class path that the class file comes from, nothing for a jar.
     */
    private static Optional<Path> classPathFolderOf(final Class<?> type) {
        final String classFile = type.getName().replace('.', '/') + ".class";
        final URL url = type.getResource("/" + classFile);
        if(url == null) {
            return Optional.empty();
        }

        return classPathFolderOf(url, classFile);
    }

    /**
     * Copies an export into the cache folder.
     *
     * @param folder The folder of the export.
     * @return The copy.
     * @throws IllegalStateException If the export cannot be copied.
     */
    private static Path copyToCache(final Path folder) {
        final int number = NEXT_COPY.getAndIncrement();
        final String copyName = Integer.toString(number);
        final Path copy = cacheFolder().resolve(copyName);
        try(Stream<Path> files = Files.walk(folder)) {
            for(final Path file : files.toList()) {
                final String relative = folder.relativize(file)
                                              .toString();
                final Path target = copy.resolve(relative);
                if(Files.isDirectory(file)) {
                    Files.createDirectories(target);
                } else {
                    Files.copy(file, target);
                }
            }
        } catch(final IOException e) {
            throw new IllegalStateException("Cannot copy the export " + folder + " to " + copy + ": "
                                            + e.getMessage(), e);
        }

        return copy;
    }

    /**
     * Deletes a folder with its files, and logs a failure.
     */
    private static void deleteFolder(final Path folder) {
        try(Stream<Path> files = Files.walk(folder)) {
            final List<Path> deepestFirst = files.sorted((first, second) -> second.compareTo(first))
                                                 .toList();
            for(final Path file : deepestFirst) {
                Files.deleteIfExists(file);
            }
        } catch(final IOException e) {
            log.warn("Cannot delete the temporary folder '{}'.", folder, e);
        }
    }

    /**
     * @param messages The messages of the tool.
     * @return The errors among them, and the lines that are no message, e.g. the continuation of one.
     */
    private static List<String> errorsOf(final List<String> messages) {
        return messages.stream()
                       .filter(message -> !isWarning(message))
                       .toList();
    }

    /**
     * Exports a file or modules and reads the models of the export. An export of the same input with the same
     *   search places is read again from the copy of an earlier export, as long as the files that it read are
     *   unchanged, so that the tool runs once per input and JVM. The models are read anew each time.
     *
     * @param input The file or modules.
     * @param places The search places.
     * @return The resources of the export, each after the files that it imports.
     * @throws IllegalStateException If a file has errors or the tool fails.
     */
    private static List<Resource> export(final Input input, final SearchPlaces places) {
        final Path home = home();
        final String name = input.name();
        final String key = input.identity() + "\n" + places.identity();
        final CachedExport cached = EXPORTS.get(key);
        if(cached != null && cached.isCurrent()) {
            return cached.read(name);
        }

        final List<Path> jars = places.jars();
        final List<Path> moduleFolders = places.moduleFolders();
        final EvoalLang tool = new EvoalLang(home, jars, moduleFolders);
        final List<String> searchPath = places.searchPath()
                                              .stream()
                                              .map(Path::toString)
                                              .toList();

        final Path inputFile = input.file();
        final Optional<Path> file = Optional.ofNullable(inputFile);
        final List<String> modules = input.modules();
        final List<String> overrides = input.overrides();
        final Path temporary = input.temporary();

        try(EvoalLang.Export export = tool.export(file, modules, searchPath, overrides)) {
            final String errorOutput = export.errorOutput();
            final List<String> messages = export.messages()
                                                .stream()
                                                .map(message -> withoutFolder(message, temporary))
                                                .toList();
            logWarnings(errorOutput, messages);
            if(!export.isValid()) {
                final List<String> errors = errorsOf(messages);
                final String errorList = String.join("\n", errors);

                throw new IllegalStateException("The model file '" + name + "' or a file it imports has errors:\n"
                                                + errorList);
            }

            final Path folder = export.folder();
            final List<Resource> resources = read(name, folder);
            final Map<Path, String> readFiles = readFilesOf(resources, temporary);
            final Path copy = copyToCache(folder);
            final CachedExport newExport = new CachedExport(copy, errorOutput, messages, readFiles);
            EXPORTS.put(key, newExport);

            return resources;
        } catch(final EvoalLangException e) {
            throw new IllegalStateException("evoal-lang cannot export the model file '" + name + "': "
                                            + e.getMessage(), e);
        }
    }

    /**
     * @param name The file name, a class path name or a path.
     * @return The extension of the file name, or an empty string if it has none.
     */
    private static String extensionOf(final String name) {
        final int fileNameStart = name.lastIndexOf('/') + 1;
        final String fileName = name.substring(fileNameStart);
        final int dot = fileName.lastIndexOf('.');

        if(dot < 0) {
            return "";
        }

        final int extensionStart = dot + 1;

        return fileName.substring(extensionStart);
    }

    /**
     * @param jar A jar.
     * @return Whether the jar holds a DL, DDL or OL file. A jar that cannot be read is kept, so that the tool
     *   names it.
     */
    private static boolean hasDslFiles(final Path jar) {
        final File file = jar.toFile();
        try(ZipFile zip = new ZipFile(file)) {
            return zip.stream()
                      .map(ZipEntry::getName)
                      .anyMatch(LanguageHelper::isImportable);
        } catch(final IOException e) {
            return true;
        }
    }

    /**
     * @param bytes The content of a file or a text.
     * @return Its SHA-256 hash, hexadecimal.
     */
    private static String hashOf(final byte[] bytes) {
        try {
            final MessageDigest digest = MessageDigest.getInstance("SHA-256");
            final byte[] hash = digest.digest(bytes);

            return HexFormat.of().formatHex(hash);
        } catch(final NoSuchAlgorithmException e) {
            throw new IllegalStateException("The JVM has no SHA-256.", e);
        }
    }

    /**
     * @param file A file.
     * @return The hash of its content, nothing if it cannot be read.
     */
    private static Optional<String> hashOfFile(final Path file) {
        try {
            final byte[] bytes = Files.readAllBytes(file);
            final String hash = hashOf(bytes);

            return Optional.of(hash);
        } catch(final IOException e) {
            return Optional.empty();
        }
    }

    /**
     * @return The folder of {@value EvoalLang#HOME_VARIABLE}.
     * @throws IllegalStateException If the variable is not set or its folder has no Node.js or no tool.
     */
    private static Path home() {
        final String variable = System.getenv(EvoalLang.HOME_VARIABLE);

        return homeOf(variable);
    }

    /**
     * @param variable The value of {@value EvoalLang#HOME_VARIABLE}, {@code null} if it is not set.
     * @return The absolute folder of the variable, a relative one resolved against the working folder.
     * @throws IllegalStateException If the variable is not set or blank ({@link #MISSING_HOME}), or its folder
     *   has no Node.js or no tool ({@link #INCOMPLETE_HOME}).
     */
    static Path homeOf(final String variable) {
        if(variable == null || variable.isBlank()) {
            throw new IllegalStateException(MISSING_HOME);
        }

        final Path home = Path.of(variable).toAbsolutePath().normalize();
        final Path node = home.resolve("node").resolve("bin").resolve("node");
        final Path windowsNode = node.resolveSibling("node.exe");
        final Path tool = home.resolve("language-server").resolve("evoal-lang.cjs");
        final boolean hasNode = Files.isRegularFile(node) || Files.isRegularFile(windowsNode);
        final boolean hasTool = Files.isRegularFile(tool);
        if(!hasNode || !hasTool) {
            final String message = INCOMPLETE_HOME.formatted(home);
            throw new IllegalStateException(message);
        }

        return home;
    }

    /**
     * @param url A URL of a class loader.
     * @return Whether it is a {@code file:} URL.
     */
    private static boolean isFile(final URL url) {
        final String protocol = url.getProtocol();

        return "file".equals(protocol);
    }

    /**
     * @param name The name of an entry of a jar.
     * @return Whether the entry is a DL, DDL or OL file, which an import can name.
     */
    private static boolean isImportable(final String name) {
        return name.endsWith(".dl") || name.endsWith(".ddl") || name.endsWith(".ol");
    }

    /**
     * @param message A message of the tool.
     * @return Whether it is a warning.
     */
    private static boolean isWarning(final String message) {
        final Matcher matcher = MESSAGE.matcher(message);
        if(!matcher.matches()) {
            return false;
        }

        final String severity = matcher.group(1);

        return "warning".equals(severity);
    }

    /**
     * @param url The URL of an entry of the class path.
     * @return The jar that holds the entry, nothing for an entry of a folder.
     */
    private static Optional<Path> jarOf(final URL url) {
        try {
            final URLConnection connection = url.openConnection();
            if(connection instanceof final JarURLConnection jarConnection) {
                final URL jar = jarConnection.getJarFileURL();

                return pathOf(jar);
            }
        } catch(final IOException e) {
            log.debug("Cannot read the jar of '{}'.", url, e);
        }

        return Optional.empty();
    }

    /**
     * @return The search places of the JVM: the entries of the module path and the class path, read once.
     */
    private static synchronized SearchPlaces jvmPlaces() {
        if(jvmPlaces == null) {
            final List<Path> entries = Stream.of("jdk.module.path", "java.class.path")
                                             .map(System::getProperty)
                                             .flatMap(LanguageHelper::pathEntriesOf)
                                             .toList();
            final List<Path> searchPath = List.of();
            jvmPlaces = SearchPlaces.of(searchPath, entries);
        }

        return jvmPlaces;
    }

    /**
     * Loads a file of the class path of a class loader.
     *
     * @param name The file name on the class path.
     * @param classpath The class loader.
     * @param entries The jars and folders of the class loader, which are searched before those of the JVM.
     * @param jvm The search places of the JVM, which a test can replace.
     */
    static <T extends EObject> T load(final String name, final ClassLoader classpath, final List<Path> entries,
                                      final SearchPlaces jvm) {
        requireKnownExtension(name);
        final URL url = classpath.getResource(name);
        if(url == null) {
            throw new IllegalArgumentException("Unable to read the model file '" + name + "'.");
        }

        final Optional<Path> folder = classPathFolderOf(url, name);
        if(folder.isPresent()) {
            final Path classPathFolder = folder.get();
            final Path file = classPathFolder.resolve(name);
            final List<Path> folders = List.of(classPathFolder);
            final SearchPlaces places = placesOf(folders, entries, jvm);
            final Input input = Input.ofFile(name, file, List.of());
            final List<Resource> resources = export(input, places);
            final Resource resource = resources.getLast();

            return moduleOf(name, resource);
        }

        // the jar that the class loader chose comes first, as the tool finds a DL file by its name only
        final List<Path> folders = List.of();
        final List<Path> orderedEntries = new ArrayList<>();
        jarOf(url).ifPresent(orderedEntries::add);
        orderedEntries.addAll(entries);
        final SearchPlaces places = placesOf(folders, orderedEntries, jvm);
        if(name.endsWith(".dl")) {
            return loadModule(name, places);
        }

        final String text = textOf(url, name);
        final URI uri = URI.createURI("classpath:/" + name);

        return parse(name, text, uri, places);
    }

    /**
     * Loads a DSL file from the class path and fails if the file or one of the files it imports has an
     *   error.
     *
     * @param name The file name on the class path, for example {@code de/evoal/x/search.ol}.
     * @return The module of the file.
     * @param <T> The type of the module.
     *
     * @throws IllegalArgumentException if the extension is unknown or the file cannot be read.
     * @throws IllegalStateException if a loaded file has errors. The message names the file, the
     *   line and the text of each error.
     */
    public static <T extends EObject> T loadFromClasspath(final String name) {
        final ClassLoader context = Thread.currentThread().getContextClassLoader();
        final ClassLoader classpath = context == null ? LanguageHelper.class.getClassLoader() : context;
        final List<Path> entries = List.of();
        final SearchPlaces jvm = jvmPlaces();

        return load(name, classpath, entries, jvm);
    }

    /**
     * Loads a DSL file from the class path of a class loader, e.g. a jar that a test builds, and
     *   fails if the file or one of the files it imports has an error. The jars and folders of the class
     *   loader, if it is a {@link URLClassLoader}, are searched for imported files before those of the JVM.
     *
     * @param name The file name on the class path, for example {@code de/evoal/x/types.dl}.
     * @param classpath The class loader whose class path the file and its imports are read from.
     * @return The module of the file.
     * @param <T> The type of the module.
     *
     * @throws IllegalArgumentException if the extension is unknown or the file cannot be read.
     * @throws IllegalStateException if a loaded file has errors, see {@link #loadFromClasspath(String)}.
     */
    public static <T extends EObject> T loadFromClasspath(final String name, final ClassLoader classpath) {
        final List<Path> entries = new ArrayList<>();
        if(classpath instanceof final URLClassLoader urls) {
            final URL[] urlsOfTheLoader = urls.getURLs();
            Arrays.stream(urlsOfTheLoader)
                  .map(LanguageHelper::pathOf)
                  .flatMap(Optional::stream)
                  .forEach(entries::add);
        }

        final SearchPlaces jvm = jvmPlaces();

        return load(name, classpath, entries, jvm);
    }

    /**
     * Loads a DSL file from the file system, e.g. one that a test writes, and fails if the file or
     *   one of the files it imports has an error. Files that the module refers to by a relative path, e.g.
     *   the models of {@code @EcoreType}, are resolved against the folder of the file. Imported DSL files are
     *   not: they are looked up in the places of the class, as for every other method.
     *
     * @param file The file.
     * @return The module of the file.
     * @param <T> The type of the module.
     *
     * @throws IllegalArgumentException if the extension is unknown or the file cannot be read.
     * @throws IllegalStateException if a loaded file has errors, see {@link #loadFromClasspath(String)}.
     */
    public static <T extends EObject> T loadFromFile(final Path file) {
        return loadFromFile(file, List.of());
    }

    /**
     * Loads a DSL file from the file system as {@link #loadFromFile(Path)} does, after the overrides changed values
     *   of the file in their order, as {@code -Bcore:override} does for a run.
     *
     * @param file The file.
     * @param overrides The overrides, e.g. {@code /algorithm/'size-of-population' := 40}.
     * @return The module of the file, with the overridden values.
     * @param <T> The type of the module.
     *
     * @throws IllegalArgumentException if the extension is unknown or the file cannot be read.
     * @throws IllegalStateException if a loaded file or an override has errors, see
     *   {@link #loadFromClasspath(String)}.
     */
    public static <T extends EObject> T loadFromFile(final Path file, final List<String> overrides) {
        final String name = file.toString();
        requireKnownExtension(name);
        if(!Files.isRegularFile(file) || !Files.isReadable(file)) {
            throw new IllegalArgumentException("Unable to read the model file '" + name + "'.");
        }

        final Path absolute = file.toAbsolutePath().normalize();
        final SearchPlaces places = placesOfTheJvm();
        final Input input = Input.ofFile(name, absolute, overrides);
        final List<Resource> resources = export(input, places);
        final Resource resource = resources.getLast();

        return moduleOf(name, resource);
    }

    /**
     * Loads a DL file of a jar by the name of its module, as an import finds it.
     */
    private static <T extends EObject> T loadModule(final String name, final SearchPlaces places) {
        final int pathLength = name.length() - ".dl".length();
        final String path = name.substring(0, pathLength);
        final String module = path.replace('/', '.');
        final Input input = Input.ofModule(name, module);
        final List<Resource> resources = export(input, places);
        final String suffix = "/" + name;
        final Resource resource = resources.stream()
                                           .filter(each -> each.getURI().toString().endsWith(suffix))
                                           .findFirst()
                                           .orElseGet(resources::getLast);

        return moduleOf(name, resource);
    }

    /**
     * Logs the standard error of the tool and the warnings among its messages.
     */
    private static void logWarnings(final String errorOutput, final List<String> messages) {
        if(!errorOutput.isBlank()) {
            final String text = errorOutput.strip();
            log.warn("evoal-lang: {}", text);
        }

        messages.stream()
                .filter(LanguageHelper::isWarning)
                .forEach(warning -> log.warn("Warning while loading: {}", warning));
    }

    /**
     * @param name The file name for messages.
     * @param resource The resource of the file.
     * @return The first root object of the resource, the module.
     * @param <T> The type of the module.
     */
    @SuppressWarnings("unchecked")
    private static <T extends EObject> T moduleOf(final String name, final Resource resource) {
        if(resource.getContents().isEmpty()) {
            throw new IllegalStateException("The model file '" + name + "' contains no module.");
        }

        return (T) resource.getContents().get(0);
    }

    /**
     * Parses a text as a DSL file of the given name and fails if the text or one of the files it
     *   imports has an error. The name selects the language by its extension, and the text is checked as a
     *   file of that name, e.g. its module name has to match the name. The name is the URI of the resource.
     *
     * @param fileName The name of the file the text stands for, for example {@code search.ol}.
     * @param text The text of the file.
     * @return The module of the text.
     * @param <T> The type of the module.
     *
     * @throws IllegalArgumentException if the extension is unknown.
     * @throws IllegalStateException if the text or an imported file has errors. The message names
     *   the file, the line and the text of each error.
     */
    public static <T extends EObject> T parse(final String fileName, final String text) {
        requireKnownExtension(fileName);
        final URI uri = URI.createURI(fileName);
        final SearchPlaces places = placesOfTheJvm();

        return parse(fileName, text, uri, places);
    }

    /**
     * Writes the text under its name into a temporary folder, exports it and deletes the folder.
     *
     * @param uri The URI that the resource of the text gets.
     */
    private static <T extends EObject> T parse(final String fileName, final String text, final URI uri,
                                               final SearchPlaces places) {
        final Path folder = temporaryFolder("evoal-text-");
        try {
            final Path file = folder.resolve(fileName).normalize();
            if(!file.startsWith(folder)) {
                throw new IllegalArgumentException("The file name '" + fileName + "' leaves its folder.");
            }

            final Path parent = file.getParent();
            Files.createDirectories(parent);
            Files.writeString(file, text);
            final Input input = Input.ofText(fileName, text, file, folder);
            final List<Resource> resources = export(input, places);
            final Resource resource = resources.getLast();
            resource.setURI(uri);

            return moduleOf(fileName, resource);
        } catch(final IOException e) {
            throw new IllegalArgumentException("Unable to write the text of '" + fileName + "' to " + folder + ".", e);
        } finally {
            deleteFolder(folder);
        }
    }

    /**
     * @param value The value of a path property, {@code null} if it is not set.
     * @return Its entries.
     */
    private static Stream<Path> pathEntriesOf(final String value) {
        if(value == null) {
            return Stream.empty();
        }

        final String[] entries = value.split(File.pathSeparator);

        return Arrays.stream(entries)
                     .filter(entry -> !entry.isBlank())
                     .map(Path::of);
    }

    /**
     * @param url A URL of a class loader.
     * @return The jar or folder of a {@code file:} URL.
     */
    private static Optional<Path> pathOf(final URL url) {
        if(!isFile(url)) {
            return Optional.empty();
        }

        try {
            final java.net.URI uri = url.toURI();
            final Path path = Path.of(uri);

            return Optional.of(path);
        } catch(final URISyntaxException | IllegalArgumentException e) {
            log.debug("Cannot read the path of '{}'.", url, e);

            return Optional.empty();
        }
    }

    /**
     * @param folders The folders of the class path that come first, e.g. the folder of the loaded file.
     * @param entries The jars and folders of a class loader, which come before those of the JVM.
     * @param jvm The places of the JVM.
     * @return The search places of a load: the folders, the folder of the calling class, then the entries and
     *   the places of the JVM.
     */
    private static SearchPlaces placesOf(final List<Path> folders, final List<Path> entries, final SearchPlaces jvm) {
        final List<Path> searchPath = new ArrayList<>(folders);
        callerFolder().ifPresent(searchPath::add);
        final SearchPlaces first = SearchPlaces.of(searchPath, entries);

        return first.followedBy(jvm);
    }

    /**
     * @return The search places of a load without a class loader: the folder of the calling class, then the
     *   places of the JVM.
     */
    private static SearchPlaces placesOfTheJvm() {
        final List<Path> none = List.of();
        final SearchPlaces jvm = jvmPlaces();

        return placesOf(none, none, jvm);
    }

    /**
     * Reads the models of an export.
     *
     * @throws IllegalStateException If the export cannot be read.
     */
    private static List<Resource> read(final String name, final Path folder) {
        try {
            return ExportedModels.read(folder);
        } catch(final IllegalArgumentException e) {
            throw new IllegalStateException("The export of the model file '" + name + "' cannot be read: "
                                            + e.getMessage(), e);
        }
    }

    /**
     * @param resources The resources of an export.
     * @param temporary The folder of a text, whose files are left out, or {@code null}.
     * @return The hashes of the files of the resources by their paths, without the files of jars.
     */
    private static Map<Path, String> readFilesOf(final List<Resource> resources, final Path temporary) {
        final Map<Path, String> hashes = new HashMap<>();
        for(final Resource resource : resources) {
            final URI uri = resource.getURI();
            if(!uri.isFile()) {
                continue;
            }

            final String fileName = uri.toFileString();
            final Path file = Path.of(fileName);
            final boolean isTemporary = temporary != null && file.startsWith(temporary);
            if(isTemporary) {
                continue;
            }

            hashOfFile(file).ifPresent(hash -> hashes.put(file, hash));
        }

        return hashes;
    }

    /**
     * @param name The file name.
     * @throws IllegalArgumentException If its extension is none of the languages.
     */
    private static void requireKnownExtension(final String name) {
        final String extension = extensionOf(name);
        if(!EXTENSIONS.contains(extension)) {
            final String knownExtensions = String.join(", ", EXTENSIONS);

            throw new IllegalArgumentException("The model file '" + name + "' has the unknown extension '"
                                               + extension + "'. Known extensions: " + knownExtensions + ".");
        }
    }

    /**
     * @param prefix The start of the name of the folder.
     * @return A new temporary folder.
     */
    private static Path temporaryFolder(final String prefix) {
        try {
            return Files.createTempDirectory(prefix);
        } catch(final IOException e) {
            throw new IllegalStateException("Cannot create a temporary folder: " + e.getMessage(), e);
        }
    }

    /**
     * @return The text of an entry of the class path.
     * @throws IllegalArgumentException If it cannot be read.
     */
    private static String textOf(final URL url, final String name) {
        try(InputStream input = url.openStream()) {
            final byte[] bytes = input.readAllBytes();

            return new String(bytes, StandardCharsets.UTF_8);
        } catch(final IOException e) {
            throw new IllegalArgumentException("Unable to read the model file '" + name + "'.", e);
        }
    }

    /**
     * @param message A message of the tool.
     * @param folder A temporary folder, or {@code null}.
     * @return The message without the path of the folder, so that it names the file as the test does.
     */
    private static String withoutFolder(final String message, final Path folder) {
        if(folder == null) {
            return message;
        }

        final String prefix = folder + File.separator;

        return message.replace(prefix, "");
    }

    /**
     * An export in the cache folder.
     *
     * @param folder The copy of the export.
     * @param errorOutput The standard error of the tool.
     * @param messages The messages of the tool, its warnings.
     * @param readFiles The hashes of the files that the export read, by their paths, without the files of jars
     *   and of a text.
     */
    private record CachedExport(Path folder, String errorOutput, List<String> messages, Map<Path, String> readFiles) {
        /**
         * @return Whether every file that the export read still has the same content.
         */
        boolean isCurrent() {
            return readFiles.entrySet()
                            .stream()
                            .allMatch(CachedExport::isUnchanged);
        }

        /**
         * @param readFile A file with the hash of the content that the export read.
         */
        private static boolean isUnchanged(final Map.Entry<Path, String> readFile) {
            final Path file = readFile.getKey();
            final String hash = readFile.getValue();

            return hashOfFile(file).filter(hash::equals)
                                   .isPresent();
        }

        /**
         * Logs the warnings of the export again and reads its models anew.
         *
         * @param name The file name for messages.
         */
        List<Resource> read(final String name) {
            logWarnings(errorOutput, messages);

            return LanguageHelper.read(name, folder);
        }
    }

    /**
     * What the tool exports.
     *
     * @param name The file name for messages.
     * @param file The file to export, {@code null} to export only modules.
     * @param modules The names of DL modules to export.
     * @param temporary A folder whose path the messages leave out, e.g. the folder of a text, or {@code null}.
     * @param identity The input as the key of the cache, e.g. the path and the hash of the content of a file.
     */
    private record Input(String name, Path file, List<String> modules, List<String> overrides, Path temporary,
                         String identity) {
        /**
         * @param name The file name for messages.
         * @param file The absolute file.
         * @param overrides The overrides of values of the file, in their order.
         * @return The export of the file, identified by its path, its content and the overrides.
         * @throws IllegalArgumentException If the file cannot be read.
         */
        static Input ofFile(final String name, final Path file, final List<String> overrides) {
            final String hash = hashOfFile(file).orElseThrow(
                    () -> new IllegalArgumentException("Unable to read the model file '" + name + "'."));
            final List<String> copies = List.copyOf(overrides);
            // an override can contain a line break, so each is hashed
            final String overrideHashes = copies.stream()
                                                .map(override -> override.getBytes(StandardCharsets.UTF_8))
                                                .map(LanguageHelper::hashOf)
                                                .map(overrideHash -> " override " + overrideHash)
                                                .collect(Collectors.joining());
            final String identity = "file " + file + " " + hash + overrideHashes;
            final List<String> modules = List.of();

            return new Input(name, file, modules, copies, null, identity);
        }

        /**
         * @param name The file name for messages.
         * @param module The name of a DL module.
         * @return The export of the module, identified by its name.
         */
        static Input ofModule(final String name, final String module) {
            final List<String> modules = List.of(module);
            final String identity = "module " + module;

            return new Input(name, null, modules, List.of(), null, identity);
        }

        /**
         * @param name The file name for messages.
         * @param text The text.
         * @param file The file with the text.
         * @param folder The temporary folder of the file.
         * @return The export of the text, identified by its file name and content.
         */
        static Input ofText(final String name, final String text, final Path file, final Path folder) {
            final byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
            final String identity = "text " + name + " " + hashOf(bytes);
            final List<String> modules = List.of();

            return new Input(name, file, modules, List.of(), folder, identity);
        }
    }

    /**
     * The places in which the tool finds imported files: the folders of the search path, which come first,
     *   the module folders and the jars with DSL files.
     *
     * @param searchPath The folders of the search path, in their order.
     * @param moduleFolders The folders of the module path or class path, in their order.
     * @param jars The jars with DSL files, in their order.
     */
    record SearchPlaces(List<Path> searchPath, List<Path> moduleFolders, List<Path> jars) {
        /**
         * Keeps copies of the lists.
         */
        SearchPlaces {
            searchPath = List.copyOf(searchPath);
            moduleFolders = List.copyOf(moduleFolders);
            jars = List.copyOf(jars);
        }

        /**
         * @param others The places that follow, e.g. those of the JVM.
         * @return The places of both, each place once, these first.
         */
        SearchPlaces followedBy(final SearchPlaces others) {
            final List<Path> allSearchPath = union(searchPath, others.searchPath);
            final List<Path> allModuleFolders = union(moduleFolders, others.moduleFolders);
            allModuleFolders.removeAll(allSearchPath);
            final List<Path> allJars = union(jars, others.jars);

            return new SearchPlaces(allSearchPath, allModuleFolders, allJars);
        }

        /**
         * @return Whether the jar holds DSL files, read once per state of the jar.
         */
        private static boolean hasDslFilesOnce(final Path jar) {
            final String state = stateOf(jar);

            return HAS_DSL_FILES.computeIfAbsent(state, key -> hasDslFiles(jar));
        }

        /**
         * @return The places as the key of the cache, each jar with its size and the time of its last change.
         */
        String identity() {
            final String jarStates = jars.stream()
                                         .map(SearchPlaces::stateOf)
                                         .collect(Collectors.joining(File.pathSeparator));

            return searchPath + "\n" + moduleFolders + "\n" + jarStates;
        }

        /**
         * @param searchPath The folders of the search path.
         * @param entries The jars and folders of a module path or class path. Missing entries and jars
         *   without DSL files are left out.
         */
        static SearchPlaces of(final List<Path> searchPath, final List<Path> entries) {
            final List<Path> moduleFolders = new ArrayList<>();
            final List<Path> jars = new ArrayList<>();
            for(final Path entry : entries) {
                final Path absolute = entry.toAbsolutePath().normalize();
                if(Files.isDirectory(absolute)) {
                    moduleFolders.add(absolute);
                } else if(Files.isRegularFile(absolute) && hasDslFilesOnce(absolute)) {
                    jars.add(absolute);
                }
            }

            return new SearchPlaces(searchPath, moduleFolders, jars);
        }

        /**
         * @return The jar with its size and the time of its last change, so that a jar that a test writes again
         *   is read and exported again.
         */
        private static String stateOf(final Path jar) {
            try {
                final long size = Files.size(jar);
                final FileTime modified = Files.getLastModifiedTime(jar);

                return jar + "@" + size + "@" + modified.toMillis();
            } catch(final IOException e) {
                return jar.toString();
            }
        }

        /**
         * @return The paths of both lists, each once, the first ones first.
         */
        private static List<Path> union(final List<Path> first, final List<Path> second) {
            final Set<Path> all = new LinkedHashSet<>(first);
            all.addAll(second);

            return new ArrayList<>(all);
        }
    }
}
