package de.evoal.core.main.provenance;

import java.io.File;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.StreamSupport;

import lombok.NonNull;

import de.evoal.core.main.credits.InstalledJars;

/**
 * Writes paths into the record of a run without absolute paths, which could contain a user
 *   name. A path below the execution folder becomes relative to it, a path below the
 *   installation {@code ${EVOAL_HOME}/…}, a path below the user's home {@code ~/…}, and any
 *   other absolute path {@code <absolute>/<file name>}. The paths of files may also be relative
 *   above the execution folder ({@code ../shared/data.ddl}), unless that would name the folders
 *   of the user's home or the installation from outside.
 * <p>
 * It is public for {@link de.evoal.core.api.provenance.RecordedOverrides}, whose overrides the memory model of a
 *   search records as the run record does. The package is not exported.
 */
public final class RecordedPaths {
    /**
     * The start of an absolute path that is below no known folder.
     */
    static final String ABSOLUTE = "<absolute>";

    /**
     * The characters that end a path in a text: white space, {@code =}, {@code ,} and the
     *   separator of path lists ({@code :} or {@code ;}).
     */
    private static final String DELIMITERS = "\\s=,\\Q" + File.pathSeparator + "\\E";

    /**
     * The folder below the copies of the configuration files for the files outside the
     *   execution folder.
     */
    static final String EXTERNAL = "external";

    /**
     * The folder of {@value #EXTERNAL} for a file on another drive, followed by the drive.
     */
    static final String EXTERNAL_DRIVE = "drive-";

    /**
     * The folder of {@value #EXTERNAL} for a file below the user's home.
     */
    static final String EXTERNAL_HOME = "home";

    /**
     * The folder of {@value #EXTERNAL} for a file below the installation.
     */
    static final String EXTERNAL_INSTALLATION = "installation";

    /**
     * The folder of {@value #EXTERNAL} for a file above the execution folder, followed by the
     *   number of {@code ..} of its relative path.
     */
    static final String EXTERNAL_UP = "up-";

    /**
     * The start of a path below the installation.
     */
    static final String INSTALLATION = "${EVOAL_HOME}";

    /**
     * A string literal of the languages with its content (group 1), or a quoted name, which is skipped, so that a
     *   {@code "} inside it starts no string ({@code STRING} and {@code QUOTED_ID} of {@code BaseLanguage.langium}).
     */
    private static final Pattern QUOTED = Pattern.compile("\"((?:\\\\[\\s\\S]|[^\"\\\\])*)\""
                                                          + "|'(?:\\\\[\\s\\S]|[^'\\\\])*'");

    /**
     * The start of a path below the user's home.
     */
    static final String USER_HOME = "~";

    /**
     * The parts of a text that may be paths: everything between the {@link #DELIMITERS}.
     */
    private static final Pattern WORD = Pattern.compile("[^" + DELIMITERS + "]+");

    /**
     * The execution folder.
     */
    private final Path executionFolder;

    /**
     * The installation folder.
     */
    private final Path installation;

    /**
     * The known folders of a text with the start that replaces them, the longest folder first,
     *   so that the most specific one wins.
     */
    private final List<KnownFolder> knownFolders;

    /**
     * The user's home folder.
     */
    private final Path userHome;

    /**
     * @param executionFolder The execution folder (the working directory).
     * @param installation The installation folder.
     * @param userHome The user's home folder.
     */
    RecordedPaths(final @NonNull Path executionFolder, final @NonNull Path installation, final @NonNull Path userHome) {
        this.executionFolder = executionFolder.toAbsolutePath().normalize();
        this.installation = installation.toAbsolutePath().normalize();
        this.userHome = userHome.toAbsolutePath().normalize();

        final Comparator<KnownFolder> longestFirst = Comparator.comparingInt(KnownFolder::length).reversed();
        this.knownFolders = List.of(KnownFolder.of(this.executionFolder, "", "."),
                                    KnownFolder.of(this.installation, INSTALLATION + "/", INSTALLATION),
                                    KnownFolder.of(this.userHome, USER_HOME + "/", USER_HOME))
                                .stream()
                                .sorted(longestFirst)
                                .toList();
    }

    private static String below(final String start, final Path base, final Path path) {
        final Path relative = base.relativize(path);
        final String text = slashes(relative);

        return text.isEmpty() ? start : start + "/" + text;
    }

    /**
     * @param file A configuration file.
     * @return The path of its copy below the folder of the copies: its path relative to the
     *   execution folder, and for a file outside it a path below {@value #EXTERNAL}, whose first
     *   folder says where the rest of the path starts. A file above the execution folder goes
     *   to {@code external/up-<n>/…} with the number of {@code ..} of its relative path, e.g.
     *   {@code ../shared/data.ddl} to {@code external/up-1/shared/data.ddl}. A file that
     *   {@link #enters} the installation or the user's home goes to
     *   {@code external/installation/…} or {@code external/home/…}, and a file on another drive
     *   to {@code external/drive-<drive>/…}. So two files never get the same copy.
     */
    Path copyOf(final @NonNull Path file) {
        final Path normalised = file.toAbsolutePath().normalize();
        if(normalised.startsWith(executionFolder)) {
            return executionFolder.relativize(normalised);
        }

        final Path external = Path.of(EXTERNAL);
        if(enters(normalised, installation)) {
            final Path relative = installation.relativize(normalised);

            return external.resolve(EXTERNAL_INSTALLATION).resolve(relative);
        }
        if(enters(normalised, userHome)) {
            final Path relative = userHome.relativize(normalised);

            return external.resolve(EXTERNAL_HOME).resolve(relative);
        }

        try {
            final Path relative = executionFolder.relativize(normalised);
            final int ups = (int) StreamSupport.stream(relative.spliterator(), false)
                                               .takeWhile(part -> "..".equals(part.toString()))
                                               .count();
            final Path rest = relative.subpath(ups, relative.getNameCount());

            return external.resolve(EXTERNAL_UP + ups).resolve(rest);
        } catch(final IllegalArgumentException e) {
            final Path root = normalised.getRoot();
            final String drive = root.toString().replaceAll("[:\\\\/]", "");
            final Path belowRoot = root.relativize(normalised);

            return external.resolve(EXTERNAL_DRIVE + drive).resolve(belowRoot.toString());
        }
    }

    /**
     * @return {@code true} if the path is below the folder, but the execution folder is not,
     *   so that a path relative to the execution folder would name the folders of the folder.
     */
    private boolean enters(final Path path, final Path folder) {
        return path.startsWith(folder) && !executionFolder.startsWith(folder);
    }

    /**
     * @param path A path of the installation, e.g. a jar.
     * @return The path relative to the installation, with {@code /} as separator.
     */
    String inInstallation(final Path path) {
        final Path normalised = path.toAbsolutePath().normalize();
        final Path relative = installation.relativize(normalised);

        return slashes(relative);
    }

    /**
     * @param path An absolute path.
     * @return The path as the record writes it.
     */
    String of(final Path path) {
        final Path normalised = path.toAbsolutePath().normalize();

        if(normalised.startsWith(executionFolder)) {
            final Path relative = executionFolder.relativize(normalised);
            final String text = slashes(relative);

            return text.isEmpty() ? "." : text;
        }
        if(normalised.startsWith(installation)) {
            return below(INSTALLATION, installation, normalised);
        }
        if(normalised.startsWith(userHome)) {
            return below(USER_HOME, userHome, normalised);
        }

        final Path fileName = normalised.getFileName();
        final String name = fileName == null ? "" : fileName.toString();

        return ABSOLUTE + "/" + name;
    }

    /**
     * @return The paths of the record of this execution: its working folder as the execution folder, the folder
     *   above core.main's jar as the installation and the user's home of the JVM.
     * @throws IllegalStateException If the jar of core.main cannot be found, see {@link InstalledJars#coreFolder()}.
     */
    public static RecordedPaths ofThisExecution() {
        final Path executionFolder = Path.of("").toAbsolutePath();
        final Path installation = InstalledJars.coreFolder().getParent();
        final Path userHome = Path.of(System.getProperty("user.home"));

        return new RecordedPaths(executionFolder, installation, userHome);
    }

    /**
     * @param path A path, e.g. of a file of the run.
     * @return The path relative to the execution folder, also above it ({@code ../data.csv}),
     *   or as {@link #of} writes it if it {@link #enters} the installation or the user's home
     *   or has no relative path, e.g. on another drive.
     */
    String relative(final Path path) {
        final Path normalised = path.toAbsolutePath().normalize();
        if(enters(normalised, installation) || enters(normalised, userHome)) {
            return of(normalised);
        }

        try {
            final Path relative = executionFolder.relativize(normalised);

            return slashes(relative);
        } catch(final IllegalArgumentException e) {
            return of(path);
        }
    }

    /**
     * Rewrites the absolute paths in a text, e.g., a command line argument or the value of an
     *   environment variable. The known folders are replaced as text first, so that a path with
     *   a space below them is rewritten as a whole. Other text stays.
     *
     * @param text The text.
     * @return The text without absolute paths.
     */
    String rewrite(final @NonNull String text) {
        final String known = knownFolders.stream()
                                         .reduce(text,
                                                 (replaced, folder) -> folder.replaceIn(replaced),
                                                 (first, second) -> second);

        final Matcher matcher = WORD.matcher(known);
        final StringBuilder result = new StringBuilder();

        while(matcher.find()) {
            final String word = matcher.group();
            final String replacement = rewriteWord(word);
            matcher.appendReplacement(result, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(result);

        return result.toString();
    }

    /**
     * Rewrites the absolute paths in an override of a configuration value, e.g.
     *   {@code /problem/'file' := "/home/someone/data.csv"}: only the content of each string literal, as one path. The
     *   rest stays as it is, so a path of the path language that starts with {@code /} or {@code //} is kept.
     *
     * @param override The text of the override.
     * @return The text without absolute paths in its string literals.
     */
    public String rewriteOverride(final @NonNull String override) {
        final Matcher matcher = QUOTED.matcher(override);
        final StringBuilder result = new StringBuilder();

        while(matcher.find()) {
            final String content = matcher.group(1);
            final String replacement = content == null ? matcher.group() : "\"" + rewriteWord(content) + "\"";
            matcher.appendReplacement(result, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(result);

        return result.toString();
    }

    private String rewriteWord(final String word) {
        try {
            final Path path = Path.of(word);
            if(!path.isAbsolute()) {
                return word;
            }

            return of(path);
        } catch(final InvalidPathException e) {
            return word;
        }
    }

    private static String slashes(final Path path) {
        return path.toString().replace('\\', '/');
    }

    /**
     * A folder whose absolute path a text may contain.
     *
     * @param pattern The absolute path of the folder as a whole path of a text, followed by a
     *   separator (group 1) or by the end of the path.
     * @param below The start that replaces the folder and the separator.
     * @param itself The text that replaces the folder at the end of a path.
     * @param length The length of the absolute path.
     */
    private record KnownFolder(Pattern pattern, String below, String itself, int length) {
        static KnownFolder of(final Path folder, final String below, final String itself) {
            final String text = folder.toString();
            final String start = "(?<![^" + DELIMITERS + "])";
            final String end = "(?:([/\\\\])|(?![^" + DELIMITERS + "]))";
            final String quoted = Pattern.quote(text);
            final Pattern pattern = Pattern.compile(start + quoted + end);

            return new KnownFolder(pattern, below, itself, text.length());
        }

        String replaceIn(final String text) {
            final Matcher matcher = pattern.matcher(text);

            return matcher.replaceAll(match -> {
                final String replacement = match.group(1) == null ? itself : below;

                return Matcher.quoteReplacement(replacement);
            });
        }
    }
}
