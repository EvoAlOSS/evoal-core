package de.evoal.releng.regressions;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Compares the output of a regression run with its references: both folders contain the
 *   same files (by relative path), and every file has the same lines. By default the
 *   comparison is exact. With a tolerance greater than 0, two different lines still match
 *   if they differ only in numbers, and every pair of numbers {@code a}, {@code b}
 *   satisfies {@code |a - b| <= tolerance * max(|a|, |b|)}.
 * <p>
 * Two kinds of values are masked, in the references and in the compared output, before the
 *   lines are compared:
 * <ul>
 *   <li>the EvoAl version in the memory model ({@code "evoalVersion" : "..."}) becomes
 *     {@value #VERSION_PLACEHOLDER}. It changes with every project version, while the results
 *     stay the same.</li>
 *   <li>the times of a run ({@code run.start}, {@code iteration.end} and {@code run.end}, see
 *     {@code RunTimes} of {@code de.evoal.optimisation.api}) become {@value #TIME_PLACEHOLDER}.
 *     They differ in every run. A time is found by its metric name: as a key in a JSON file and
 *     as a column, named in the header, in a CSV file. Only an integer is masked, so a time that
 *     is not an integer, an empty cell or a missing time still shows as a difference. The masked
 *     references stay valid memory models, in which every time is 1970-01-01T00:00:00Z and every
 *     duration is 0.</li>
 * </ul>
 * <p>
 * The provenance of a run (every folder named {@value #PROVENANCE}: environment, hashes,
 *   configuration copies) is neither compared nor written as a reference: it changes with
 *   every build and every execution.
 */
public final class OutputComparison {
    /**
     * Finds the EvoAl version in a line of the memory model.
     */
    private static final Pattern EVOAL_VERSION = Pattern.compile("(\"evoalVersion\" : \")[^\"]*(\")");

    /**
     * An integer, the only value of a time that is masked.
     */
    private static final Pattern INTEGER = Pattern.compile("-?\\d+");

    /**
     * Finds the numbers in a line, e.g. {@code 4.938389903142828E-16}.
     */
    private static final Pattern NUMBER = Pattern.compile("[-+]?(?:\\d+\\.?\\d*|\\.\\d+)(?:[eE][-+]?\\d+)?");

    /**
     * The name of the folders with the provenance of a run, which are skipped.
     */
    static final String PROVENANCE = "provenance";

    /**
     * The names of the metrics that hold the times of a run: {@code RUN_START}, {@code ITERATION_END} and
     *   {@code RUN_END} of {@code de.evoal.optimisation.api.run.RunTimes}. This module depends on the plugins
     *   only for the build order, so it repeats the names. If they are renamed there, the regressions fail
     *   with unmasked times.
     */
    static final List<String> TIME_METRICS = List.of("run.start", "iteration.end", "run.end");

    /**
     * The names of {@link #TIME_METRICS} as alternatives of a regular expression.
     */
    private static final String TIME_METRIC_ALTERNATIVES = alternativesOf(TIME_METRICS);

    /**
     * Finds an integer time in a JSON file, written as {@code "run.start" : 1798452000000}. The definition of
     *   a time names it as a value ({@code "name" : "run.start"}) and does not match.
     */
    private static final Pattern JSON_TIME = Pattern.compile("(\"(?:" + TIME_METRIC_ALTERNATIVES + ")\" : )"
                                                             + "-?\\d+(?![\\d.eE])");

    /**
     * Replaces the times of a run in the references: 0 milliseconds since 1970-01-01T00:00:00Z.
     */
    public static final String TIME_PLACEHOLDER = "0";

    /**
     * Replaces the EvoAl version in the references.
     */
    public static final String VERSION_PLACEHOLDER = "${evoal.version}";

    private OutputComparison() {
    }

    /**
     * Compares the output of a run with the references.
     *
     * @param expectedFolder The folder with the references.
     * @param actualFolder The output folder of the run.
     * @return A description of every difference; empty if the output equals the references.
     */
    public static List<String> differences(final Path expectedFolder, final Path actualFolder) {
        return differences(expectedFolder, actualFolder, 0.0);
    }

    /**
     * Compares the output of a run with the references, with a relative tolerance for
     *   numbers.
     *
     * @param expectedFolder The folder with the references.
     * @param actualFolder The output folder of the run.
     * @param tolerance The relative tolerance for numbers, 0 for an exact comparison.
     * @return A description of every difference; empty if the output matches the references.
     */
    public static List<String> differences(final Path expectedFolder, final Path actualFolder, final double tolerance) {
        final SortedSet<String> expectedFiles = filesIn(expectedFolder);
        final SortedSet<String> actualFiles = filesIn(actualFolder);
        final List<String> differences = new ArrayList<>();

        expectedFiles.stream()
                     .filter(file -> !actualFiles.contains(file))
                     .map(file -> "Missing file " + file + ".")
                     .forEach(differences::add);

        actualFiles.stream()
                   .filter(file -> !expectedFiles.contains(file))
                   .map(file -> "Unexpected file " + file + ".")
                   .forEach(differences::add);

        expectedFiles.stream()
                     .filter(actualFiles::contains)
                     .map(file -> differenceOf(file, expectedFolder, actualFolder, tolerance))
                     .flatMap(Optional::stream)
                     .forEach(differences::add);

        return differences;
    }

    /**
     * @param folder The output folder of a run.
     * @return {@code true} if the folder contains a file outside the {@value #PROVENANCE}
     *   folders, i.e. a file that is compared or written as a reference. A missing folder has
     *   no output.
     */
    public static boolean hasOutput(final Path folder) {
        return !filesIn(folder).isEmpty();
    }

    /**
     * Replaces the references with the output of a run.
     *
     * @param expectedFolder The folder with the references, replaced completely.
     * @param actualFolder The output folder of the run.
     */
    public static void replace(final Path expectedFolder, final Path actualFolder) {
        Folders.deleteRecursively(expectedFolder);

        for(final String file : filesIn(actualFolder)) {
            final Path source = actualFolder.resolve(file);
            final Path target = expectedFolder.resolve(file);

            copy(source, target);
        }
    }

    /**
     * @return The names as alternatives of a regular expression, each quoted.
     */
    private static String alternativesOf(final List<String> names) {
        return names.stream()
                    .map(Pattern::quote)
                    .collect(Collectors.joining("|"));
    }

    /**
     * @return The cells of a CSV line without its line end, as written, i.e. with their quotes. A comma
     *   inside double quotes belongs to the cell.
     */
    private static List<String> cellsOf(final String line) {
        final List<String> cells = new ArrayList<>();
        final StringBuilder cell = new StringBuilder();
        boolean quoted = false;

        for(int index = 0; index < line.length(); ++index) {
            final char character = line.charAt(index);
            final boolean separates = character == ',' && !quoted;

            if(separates) {
                cells.add(cell.toString());
                cell.setLength(0);
            } else {
                if(character == '"') {
                    quoted = !quoted;
                }
                cell.append(character);
            }
        }
        cells.add(cell.toString());

        return cells;
    }

    /**
     * Copies the file with the EvoAl version and the times masked. Everything else, including
     *   the line endings, is copied unchanged.
     */
    private static void copy(final Path source, final Path target) {
        try {
            final String content = Files.readString(source, StandardCharsets.UTF_8);
            final String file = source.toString();
            final String maskedContent = masked(file, content);
            final Path targetFolder = target.getParent();

            Files.createDirectories(targetFolder);
            Files.writeString(target, maskedContent, StandardCharsets.UTF_8);
        } catch(final IOException e) {
            throw new UncheckedIOException("Cannot copy " + source + " to " + target, e);
        }
    }

    /**
     * Compares a file that exists in both folders.
     *
     * @return The first difference of the file, if any.
     */
    private static Optional<String> differenceOf(final String file,
                                                 final Path expectedFolder,
                                                 final Path actualFolder,
                                                 final double tolerance) {
        final Path expectedFile = expectedFolder.resolve(file);
        final Path actualFile = actualFolder.resolve(file);
        final List<String> expectedLines = readLines(expectedFile);
        final List<String> actualLines = readLines(actualFile);
        final int commonLines = Math.min(expectedLines.size(), actualLines.size());

        for(int line = 0; line < commonLines; ++line) {
            final String expectedLine = expectedLines.get(line);
            final String actualLine = actualLines.get(line);

            if(!linesMatch(expectedLine, actualLine, tolerance)) {
                final int lineNumber = line + 1;

                return Optional.of(file + ", line " + lineNumber + ":\n"
                        + "  expected: " + expectedLine + "\n"
                        + "  actual:   " + actualLine);
            }
        }

        if(expectedLines.size() != actualLines.size()) {
            return Optional.of(file + ": " + expectedLines.size() + " lines expected, "
                    + actualLines.size() + " lines found.");
        }

        return Optional.empty();
    }

    /**
     * @return {@code true} if the lines are equal, or if they differ only in numbers that
     *   are equal within the relative tolerance.
     */
    static boolean linesMatch(final String expectedLine, final String actualLine, final double tolerance) {
        if(expectedLine.equals(actualLine)) {
            return true;
        }

        if(tolerance == 0.0) {
            return false;
        }

        final String expectedText = NUMBER.matcher(expectedLine).replaceAll("#");
        final String actualText = NUMBER.matcher(actualLine).replaceAll("#");
        if(!expectedText.equals(actualText)) {
            return false;
        }

        final List<Double> expectedNumbers = numbersIn(expectedLine);
        final List<Double> actualNumbers = numbersIn(actualLine);

        for(int index = 0; index < expectedNumbers.size(); ++index) {
            final double expected = expectedNumbers.get(index);
            final double actual = actualNumbers.get(index);

            if(!numbersMatch(expected, actual, tolerance)) {
                return false;
            }
        }

        return true;
    }

    private static boolean numbersMatch(final double expected, final double actual, final double tolerance) {
        final double difference = Math.abs(expected - actual);
        final double magnitude = Math.max(Math.abs(expected), Math.abs(actual));

        return difference <= tolerance * magnitude;
    }

    private static List<Double> numbersIn(final String line) {
        return NUMBER.matcher(line)
                     .results()
                     .map(MatchResult::group)
                     .map(Double::valueOf)
                     .toList();
    }

    /**
     * @return The paths of all files in the folder (recursively), relative to the folder,
     *   without those in a {@value #PROVENANCE} folder.
     */
    private static SortedSet<String> filesIn(final Path folder) {
        if(!Files.isDirectory(folder)) {
            return new TreeSet<>();
        }

        try(Stream<Path> paths = Files.walk(folder)) {
            return paths.filter(Files::isRegularFile)
                        .map(folder::relativize)
                        .filter(file -> !isProvenance(file))
                        .map(Path::toString)
                        .collect(Collectors.toCollection(TreeSet::new));
        } catch(final IOException e) {
            throw new UncheckedIOException("Cannot list the files of " + folder, e);
        }
    }

    /**
     * @return {@code true} if the line has a cell at the index and the cell is an integer.
     */
    private static boolean isIntegerCell(final List<String> cells, final int column) {
        if(column >= cells.size()) {
            return false;
        }

        final String cell = cells.get(column);

        return INTEGER.matcher(cell)
                      .matches();
    }

    /**
     * @return The line end of a line ({@code \r\n} or {@code \n}), empty for a last line without one.
     */
    private static String lineEndOf(final String line) {
        if(line.endsWith("\r\n")) {
            return "\r\n";
        }

        if(line.endsWith("\n")) {
            return "\n";
        }

        return "";
    }

    /**
     * Masks the content of a file: the EvoAl version in every file, the times in JSON and CSV files.
     *
     * @param file The path or name of the file, whose extension decides how the times are found.
     * @param content The content of the file.
     * @return The content with every EvoAl version replaced by {@value #VERSION_PLACEHOLDER} and every
     *   integer time replaced by {@value #TIME_PLACEHOLDER}. Everything else, including the line ends,
     *   is unchanged.
     */
    static String masked(final String file, final String content) {
        final String withoutVersion = maskedVersion(content);

        if(file.endsWith(".json")) {
            return maskedJsonTimes(withoutVersion);
        }

        if(file.endsWith(".csv")) {
            return maskedCsvTimes(withoutVersion);
        }

        return withoutVersion;
    }

    /**
     * @return The line with the integer cells of the time columns replaced by {@value #TIME_PLACEHOLDER},
     *   and its line end unchanged. The other cells keep their text and quotes.
     */
    private static String maskedCsvLine(final String line, final List<Integer> timeColumns) {
        final String lineEnd = lineEndOf(line);
        final int endOfCells = line.length() - lineEnd.length();
        final String cellsText = line.substring(0, endOfCells);
        final List<String> cells = cellsOf(cellsText);

        for(final int column : timeColumns) {
            final boolean isMasked = isIntegerCell(cells, column);

            if(isMasked) {
                cells.set(column, TIME_PLACEHOLDER);
            }
        }

        final String maskedCells = String.join(",", cells);

        return maskedCells + lineEnd;
    }

    /**
     * @return The CSV content with every integer in a time column replaced by {@value #TIME_PLACEHOLDER}.
     *   The columns are found by their names in the header (the first line), so a file without a time
     *   column stays as it is. Quoted cells that span lines are not supported, since a file with a time
     *   column holds only numbers.
     */
    private static String maskedCsvTimes(final String content) {
        // split after every line feed, so that each line keeps its line end
        final String[] lines = content.split("(?<=\n)");
        final String header = lines[0];
        final List<Integer> timeColumns = timeColumnsOf(header);
        if(timeColumns.isEmpty()) {
            return content;
        }

        final StringBuilder masked = new StringBuilder(header);
        Arrays.stream(lines)
              .skip(1)
              .map(line -> maskedCsvLine(line, timeColumns))
              .forEach(masked::append);

        return masked.toString();
    }

    /**
     * @return The JSON content with every integer value of a time replaced by {@value #TIME_PLACEHOLDER}.
     */
    private static String maskedJsonTimes(final String content) {
        final Matcher matcher = JSON_TIME.matcher(content);
        final String replacement = "$1" + Matcher.quoteReplacement(TIME_PLACEHOLDER);

        return matcher.replaceAll(replacement);
    }

    /**
     * @return The text with every EvoAl version replaced by {@value #VERSION_PLACEHOLDER}.
     */
    private static String maskedVersion(final String text) {
        final Matcher matcher = EVOAL_VERSION.matcher(text);
        final String replacement = "$1" + Matcher.quoteReplacement(VERSION_PLACEHOLDER) + "$2";

        return matcher.replaceAll(replacement);
    }

    /**
     * @return The lines of the file, with the EvoAl version and the times masked.
     */
    private static List<String> readLines(final Path file) {
        try {
            final String content = Files.readString(file, StandardCharsets.UTF_8);
            final String name = file.toString();
            final String maskedContent = masked(name, content);

            return maskedContent.lines()
                                .toList();
        } catch(final IOException e) {
            throw new UncheckedIOException("Cannot read " + file, e);
        }
    }

    /**
     * @return The indexes of the time columns in the header of a CSV file, in the order of
     *   {@link #TIME_METRICS}.
     */
    private static List<Integer> timeColumnsOf(final String header) {
        final String lineEnd = lineEndOf(header);
        final int endOfCells = header.length() - lineEnd.length();
        final String cellsText = header.substring(0, endOfCells);
        final List<String> names = cellsOf(cellsText).stream()
                                                     .map(OutputComparison::unquoted)
                                                     .toList();

        return TIME_METRICS.stream()
                           .map(names::indexOf)
                           .filter(index -> index >= 0)
                           .toList();
    }

    /**
     * @return The text of a CSV cell without its enclosing double quotes, with doubled quotes inside it
     *   undoubled.
     */
    private static String unquoted(final String cell) {
        final boolean isQuoted = cell.length() >= 2 && cell.startsWith("\"") && cell.endsWith("\"");
        if(!isQuoted) {
            return cell;
        }

        final int endOfText = cell.length() - 1;
        final String text = cell.substring(1, endOfText);

        return text.replace("\"\"", "\"");
    }

    /**
     * @return {@code true} if one of the folders of the relative path is {@value #PROVENANCE}.
     */
    private static boolean isProvenance(final Path file) {
        for(int i = 0; i < file.getNameCount() - 1; ++i) {
            if(PROVENANCE.equals(file.getName(i).toString())) {
                return true;
            }
        }

        return false;
    }
}
