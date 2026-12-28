package de.evoal.core.main;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import de.evoal.core.api.cdi.Commandline;

public class LauncherArgumentsTest {
    /**
     * The folder of the run with a file of every kind.
     */
    @TempDir
    private Path folder;

    @BeforeEach
    void createFiles() throws IOException {
        for(final String name : List.of("search.ol", "surrogate.mll", "data.generator", "input.arff", "data.ddl",
                                        "notes.txt")) {
            Files.writeString(folder.resolve(name), "");
        }
    }

    private static List<String> arguments(final String ... arguments) {
        return List.of(arguments);
    }

    private IllegalArgumentException failure(final String ... arguments) {
        final List<String> list = List.of(arguments);

        return Assertions.assertThrows(IllegalArgumentException.class, () -> LauncherArguments.parse(list, folder));
    }

    /**
     * @return A repeatable option {@code --tries <n>} without key whose values are integers of at least 3.
     */
    private static LauncherOption integerOptionWithMinimumThree() {
        return new LauncherOption("--tries", "<n>", true, LauncherValueKind.INTEGER, List.of(), 3L, true, null, null,
                                  LauncherApplication.ALL, List.of(), "The tries.");
    }

    /**
     * @return An option {@code --count <n>} without key whose values are integers without minimum.
     */
    private static LauncherOption integerOptionWithoutMinimum() {
        return new LauncherOption("--count", "<n>", true, LauncherValueKind.INTEGER, List.of(), null, false, null, null,
                                  LauncherApplication.ALL, List.of(), "The count.");
    }

    /**
     * @return The logging levels that a tool offers ({@link LauncherOption#values()} of {@code --logging}) and names of
     *   them in other cases.
     */
    private static Stream<String> loggingLevelsInAnyCase() {
        final Stream<String> offered = LauncherOptions.LOGGING.values()
                                                              .stream();
        final Stream<String> otherCases = Stream.of("trace", "Debug", "warn", "WARNING", "error", "off");

        return Stream.concat(offered, otherCases);
    }

    /**
     * @return An option {@code --budget <n>} without key whose values are long values of at least 10.
     */
    private static LauncherOption longOptionWithMinimumTen() {
        return new LauncherOption("--budget", "<n>", true, LauncherValueKind.LONG, List.of(), 10L, false, null, null,
                                  LauncherApplication.ALL, List.of(), "The budget.");
    }

    private LauncherInvocation parse(final String ... arguments) {
        final List<String> list = List.of(arguments);

        return LauncherArguments.parse(list, folder);
    }

    @Nested
    @DisplayName("given a file of every kind of run")
    public class GivenFilesOfEveryKind {
        @Test
        public void anOlFileStartsASearchWithItsFileAndOutputFolder() {
            // when
            final LauncherInvocation invocation = parse("run", "search.ol", "--output", "out");

            // then
            Assertions.assertEquals(LauncherApplication.SEARCH, invocation.application());
            Assertions.assertEquals(arguments("-Bcore:main=heuristic-search",
                                              "-Boptimisation:optimisation-configuration-file=search.ol",
                                              "-Boptimisation:evaluation-output-folder=out"),
                                    invocation.arguments());
        }

        @Test
        public void anOlFileWithRunsStartsAnEvaluation() {
            // when
            final LauncherInvocation invocation = parse("run", "search.ol", "--output", "out", "--runs", "5");

            // then
            Assertions.assertEquals(LauncherApplication.EVALUATION, invocation.application());
            Assertions.assertEquals(arguments("-Bcore:main=heuristic-search-evaluation",
                                              "-Boptimisation:optimisation-configuration-file=search.ol",
                                              "-Boptimisation:evaluation-output-folder=out",
                                              "-Boptimisation:evaluation-iterations=5"),
                                    invocation.arguments());
        }

        @Test
        public void anMllFileStartsATraining() {
            // when
            final LauncherInvocation invocation = parse("run", "surrogate.mll");

            // then
            Assertions.assertEquals(arguments("-Bcore:main=surrogate-training",
                                              "-Bsurrogate:configuration-file=surrogate.mll"),
                                    invocation.arguments());
        }

        @Test
        public void aGeneratorFileStartsAPipeline() {
            // when
            final LauncherInvocation invocation = parse("run", "data.generator");

            // then
            Assertions.assertEquals(arguments("-Bcore:main=de.evoal.pipeline.pipeline-runner",
                                              "-Bpipeline:configuration-file=data.generator"),
                                    invocation.arguments());
        }

        @Test
        public void convertArffStartsTheConversionWithItsThreeFiles() {
            // when
            final LauncherInvocation invocation = parse("convert-arff", "input.arff", "data.ddl", "data.json");

            // then
            Assertions.assertEquals(arguments("-Bcore:main=convert-arff", "-Barff:input=input.arff",
                                              "-Barff:ddl-specification=data.ddl", "-Barff:output=data.json"),
                                    invocation.arguments());
        }

        @Test
        public void arffToDdlStartsTheExtractionWithItsTwoFiles() {
            // when
            final LauncherInvocation invocation = parse("arff-to-ddl", "input.arff", "input.ddl", "--seed", "3");

            // then
            Assertions.assertEquals(arguments("-Bcore:main=extract-data-definition-from-arff",
                                              "-Barff:input=input.arff", "-Barff:output=input.ddl",
                                              "-Bcore:seed=3"),
                                    invocation.arguments());
        }

        @Test
        public void aFileInASubfolderIsFoundRelativeToTheFolderOfTheRun() throws IOException {
            // given
            Files.createDirectories(folder.resolve("configurations"));
            Files.writeString(folder.resolve("configurations/other.ol"), "");

            // when
            final LauncherInvocation invocation = parse("run", "configurations/other.ol", "--output", "out");

            // then
            Assertions.assertTrue(invocation.arguments()
                                            .contains("-Boptimisation:optimisation-configuration-file="
                                                      + "configurations/other.ol"));
        }
    }

    @Nested
    @DisplayName("given options")
    public class GivenOptions {
        @Test
        public void everyOptionSetsItsKeyInTheOrderOfTheOptions() {
            // when
            final LauncherInvocation invocation = parse("run", "search.ol", "--output", "out", "--runs", "3",
                                                        "--target-points", "targets.json", "--training-data",
                                                        "data.json", "--search-path", "lib", "--seed", "42",
                                                        "--threads", "2", "--logging", "WARN");

            // then
            Assertions.assertEquals(arguments("-Bcore:main=heuristic-search-evaluation",
                                              "-Boptimisation:optimisation-configuration-file=search.ol",
                                              "-Boptimisation:evaluation-output-folder=out",
                                              "-Boptimisation:evaluation-iterations=3",
                                              "-Boptimisation:target-points-file=targets.json",
                                              "-Bsurrogate:training-data-file=data.json",
                                              "-Bcore:search-path=lib",
                                              "-Bcore:seed=42",
                                              "-Bcore:evaluation-threads=2",
                                              "-Bcore:logging=WARN"),
                                    invocation.arguments());
        }

        @Test
        public void theGivenOptionsAreListed() {
            // when
            final LauncherInvocation invocation = parse("run", "search.ol", "--output", "out", "--seed", "1");

            // then
            Assertions.assertEquals(List.of(LauncherOptions.OUTPUT, LauncherOptions.SEED), invocation.options());
        }

        @Test
        public void theSearchPathsOfARepeatedOptionAreJoinedWithThePathSeparator() {
            // when
            final LauncherInvocation invocation = parse("run", "surrogate.mll", "--search-path", "a",
                                                        "--search-path=b");

            // then
            Assertions.assertEquals("-Bcore:search-path=a" + File.pathSeparator + "b",
                                    invocation.arguments().getLast());
        }

        @Test
        public void theValueAfterASpaceAndTheValueAfterAnEqualsSignAreTheSame() {
            // when
            final LauncherInvocation spaced = parse("run", "search.ol", "--output", "out", "--seed", "1");
            final LauncherInvocation joined = parse("run", "search.ol", "--output=out", "--seed=1");

            // then
            Assertions.assertEquals(spaced.arguments(), joined.arguments());
        }

        @Test
        public void anEqualsSignKeepsTheRestOfItsValue() {
            // when
            final LauncherInvocation invocation = parse("run", "search.ol", "--output=a=b");

            // then
            Assertions.assertEquals("-Boptimisation:evaluation-output-folder=a=b", invocation.arguments().getLast());
        }

        @Test
        public void optionsBeforeTheFileAreRead() {
            // when
            final LauncherInvocation before = parse("run", "--output", "out", "--seed", "1", "search.ol");
            final LauncherInvocation after = parse("run", "search.ol", "--output", "out", "--seed", "1");

            // then
            Assertions.assertEquals(after.arguments(), before.arguments());
        }

        @Test
        public void theArgumentsAfterTheSeparatorPassUnchanged() {
            // when
            final LauncherInvocation invocation = parse("run", "search.ol", "--output", "out", "--",
                                                        "-Bcore:override=/algorithm/'a' := 1", "--seed",
                                                        "-Bcore:override=/algorithm/'b' := 2");

            // then
            Assertions.assertEquals(arguments("-Bcore:main=heuristic-search",
                                              "-Boptimisation:optimisation-configuration-file=search.ol",
                                              "-Boptimisation:evaluation-output-folder=out",
                                              "-Bcore:override=/algorithm/'a' := 1", "--seed",
                                              "-Bcore:override=/algorithm/'b' := 2"),
                                    invocation.arguments());
        }

        @ParameterizedTest
        @MethodSource("de.evoal.core.main.LauncherArgumentsTest#loggingLevelsInAnyCase")
        public void aLoggingLevelInAnyCasePasses(final String level) {
            // when
            final LauncherInvocation invocation = parse("run", "surrogate.mll", "--logging", level);

            // then
            Assertions.assertEquals("-Bcore:logging=" + level, invocation.arguments().getLast());
        }

        @ParameterizedTest
        @ValueSource(strings = {" ", "   ", " info ", "WARNING "})
        public void aBlankLoggingLevelOrALevelWithSpacesAroundItPasses(final String level) {
            // when
            final LauncherInvocation invocation = parse("run", "surrogate.mll", "--logging", level);

            // then
            Assertions.assertEquals("-Bcore:logging=" + level, invocation.arguments().getLast());
        }

        @ParameterizedTest
        @ValueSource(strings = {"0", "-7", "9223372036854775807", "-9223372036854775808"})
        public void aSeedThatIsALongValuePasses(final String seed) {
            // when
            final LauncherInvocation invocation = parse("run", "surrogate.mll", "--seed", seed);

            // then
            Assertions.assertEquals("-Bcore:seed=" + seed, invocation.arguments().getLast());
        }

        @ParameterizedTest
        @ValueSource(strings = {"1", "2147483647"})
        public void runsFromOneToTheLargestIntegerPass(final String runs) {
            // when
            final LauncherInvocation invocation = parse("run", "search.ol", "--output", "out", "--runs", runs);

            // then
            Assertions.assertEquals("-Boptimisation:evaluation-iterations=" + runs, invocation.arguments().getLast());
        }

        @Test
        public void aPositiveNumberOfThreadsPasses() {
            // when
            final LauncherInvocation invocation = parse("run", "data.generator", "--threads=1");

            // then
            Assertions.assertEquals("-Bcore:evaluation-threads=1", invocation.arguments().getLast());
        }

        @Test
        public void aKeyAfterTheSeparatorThatTheCommandDoesNotSetPasses() {
            // when
            final LauncherInvocation invocation = parse("run", "surrogate.mll", "--", "-Bcore:seed=7");

            // then
            Assertions.assertEquals("-Bcore:seed=7", invocation.arguments().getLast());
        }
    }

    @Nested
    @DisplayName("given wrong options")
    public class GivenWrongOptions {
        @Test
        public void anUnknownOptionIsReportedWithTheClosestOption() {
            // when
            final IllegalArgumentException exception = failure("run", "search.ol", "--output", "out", "--seeed", "1");

            // then
            Assertions.assertEquals("The option '--seeed' is unknown for evoal run. Did you mean --seed?",
                                    exception.getMessage());
        }

        @Test
        public void anUnknownOptionWithoutCloseOptionPointsToTheHelp() {
            // when
            final IllegalArgumentException exception = failure("run", "search.ol", "--xyzzy-plugh");

            // then
            Assertions.assertEquals("The option '--xyzzy-plugh' is unknown for evoal run. "
                                    + "Run evoal run --help for its options.",
                                    exception.getMessage());
        }

        @Test
        public void anOptionAtTheEndWithoutValueIsReported() {
            // when
            final IllegalArgumentException exception = failure("run", "search.ol", "--output");

            // then
            Assertions.assertEquals("The option --output needs a value: --output <folder>.", exception.getMessage());
        }

        @Test
        public void anOptionFollowedByAnotherOptionHasNoValue() {
            // when
            final IllegalArgumentException exception = failure("run", "search.ol", "--output", "--seed", "1");

            // then
            Assertions.assertEquals("The option --output needs a value: --output <folder>.", exception.getMessage());
        }

        @Test
        public void anOptionBeforeTheSeparatorHasNoValue() {
            // when
            final IllegalArgumentException exception = failure("run", "search.ol", "--output", "out", "--seed", "--",
                                                               "-Bcore:override=/a := 1");

            // then
            Assertions.assertEquals("The option --seed needs a value: --seed <n>.", exception.getMessage());
        }

        @Test
        public void anEmptyValueAfterAnEqualsSignIsReported() {
            // when
            final IllegalArgumentException exception = failure("run", "search.ol", "--output=");

            // then
            Assertions.assertEquals("The option --output needs a value: --output <folder>.", exception.getMessage());
        }

        @Test
        public void anOptionGivenTwiceIsReported() {
            // when
            final IllegalArgumentException exception = failure("run", "search.ol", "--output", "a", "--output", "b");

            // then
            Assertions.assertEquals("The option --output is given twice.", exception.getMessage());
        }

        @ParameterizedTest
        @ValueSource(strings = {"--jvm", "--jdwp", "--folder"})
        public void anOptionOfTheScriptThatReachesJavaIsReported(final String name) {
            // when
            final IllegalArgumentException exception = failure("run", "surrogate.mll", name + "=x");

            // then
            Assertions.assertEquals("The option " + name + " is handled by bin/evoal before Java starts. "
                                    + "Start EvoAl with bin/evoal.",
                                    exception.getMessage());
        }

        @Test
        public void anArgumentOfTheCommandLineBeforeTheSeparatorIsReported() {
            // when
            final IllegalArgumentException exception = failure("run", "surrogate.mll", "-Bcore:seed=1");

            // then
            Assertions.assertEquals("The argument '-Bcore:seed=1' belongs after --, e.g. "
                                    + "evoal run ... -- -Bcore:seed=1.",
                                    exception.getMessage());
        }

        @Test
        public void theTrainingDataAreNotValidForATraining() {
            // when
            final IllegalArgumentException exception = failure("run", "surrogate.mll", "--training-data", "d.json");

            // then
            Assertions.assertEquals("The option --training-data is not valid for a training (surrogate-training). "
                                    + "It is valid for a search (heuristic-search) and an evaluation "
                                    + "(heuristic-search-evaluation) with --runs.",
                                    exception.getMessage());
        }

        @Test
        public void theTargetPointsAreNotValidWithoutRuns() {
            // when
            final IllegalArgumentException exception = failure("run", "search.ol", "--output", "out",
                                                               "--target-points", "targets.json");

            // then
            Assertions.assertEquals("The option --target-points is not valid for a search (heuristic-search). "
                                    + "It is valid for an evaluation (heuristic-search-evaluation) with --runs.",
                                    exception.getMessage());
        }

        @Test
        public void theOutputFolderIsNotValidForAPipeline() {
            // when
            final IllegalArgumentException exception = failure("run", "data.generator", "--output", "out");

            // then
            Assertions.assertEquals("The option --output is not valid for a pipeline "
                                    + "(de.evoal.pipeline.pipeline-runner). It is valid for a search "
                                    + "(heuristic-search) and an evaluation (heuristic-search-evaluation) with --runs.",
                                    exception.getMessage());
        }

        @Test
        public void theRunsAreNotValidForAConversion() {
            // when
            final IllegalArgumentException exception = failure("convert-arff", "input.arff", "data.ddl", "out.json",
                                                               "--runs", "2");

            // then
            Assertions.assertEquals("The option --runs is not valid for a conversion of an ARFF file (convert-arff). "
                                    + "It is valid for an evaluation (heuristic-search-evaluation).",
                                    exception.getMessage());
        }

        @ParameterizedTest
        @ValueSource(strings = {"0", "-1", "two", "1.5", "2147483648", "99999999999"})
        public void runsThatAreNoPositiveIntegerAreReported(final String runs) {
            // when
            final IllegalArgumentException exception = failure("run", "search.ol", "--output", "out", "--runs=" + runs);

            // then
            Assertions.assertEquals("The value '" + runs + "' of --runs is no positive integer.",
                                    exception.getMessage());
        }

        @ParameterizedTest
        @ValueSource(strings = {"0", "-2", "many", "1.5", "99999999999"})
        public void threadsThatAreNoPositiveIntegerAreReported(final String threads) {
            // when
            final IllegalArgumentException exception = failure("run", "surrogate.mll", "--threads", threads);

            // then
            Assertions.assertEquals("The value '" + threads + "' of --threads is no positive integer.",
                                    exception.getMessage());
        }

        @ParameterizedTest
        @ValueSource(strings = {"abc", "1.5", "0x10", "9223372036854775808", " 42"})
        public void aSeedThatIsNoLongValueIsReported(final String seed) {
            // when
            final IllegalArgumentException exception = failure("arff-to-ddl", "input.arff", "out.ddl",
                                                               "--seed=" + seed);

            // then
            Assertions.assertEquals("The value '" + seed + "' of --seed is no long value (a whole number from "
                                    + "-9223372036854775808 to 9223372036854775807).",
                                    exception.getMessage());
        }

        @ParameterizedTest
        @ValueSource(strings = {"verbose", "WARN2", "FATAL"})
        public void anUnknownLoggingLevelIsReportedWithTheValidLevels(final String level) {
            // when
            final IllegalArgumentException exception = failure("run", "data.generator", "--logging", level);

            // then
            Assertions.assertEquals("The value '" + level + "' of --logging is no logging level. "
                                    + "Use TRACE, DEBUG, INFO, WARN, ERROR or OFF.",
                                    exception.getMessage());
        }

        @Test
        public void theValuesAreCheckedInTheOrderOfTheOptionsOfTheHelp() {
            // when
            final IllegalArgumentException exception = failure("run", "search.ol", "--output", "out",
                                                               "--logging", "LOUD", "--runs", "0");

            // then
            Assertions.assertEquals("The value '0' of --runs is no positive integer.", exception.getMessage());
        }

        @Test
        public void theSeedIsCheckedBeforeTheThreadsAsInTheHelp() {
            // when
            final IllegalArgumentException exception = failure("run", "surrogate.mll", "--threads", "0", "--seed", "x");

            // then
            Assertions.assertEquals("The value 'x' of --seed is no long value (a whole number from "
                                    + "-9223372036854775808 to 9223372036854775807).",
                                    exception.getMessage());
        }

        @Test
        public void anEmptyLoggingLevelAfterAnEqualsSignIsReportedAsForEveryOption() {
            // when
            final IllegalArgumentException exception = failure("run", "surrogate.mll", "--logging=");

            // then
            Assertions.assertEquals("The option --logging needs a value: --logging <level>.", exception.getMessage());
        }

        @Test
        public void anEmptyLoggingLevelIsReportedAsForEveryOption() {
            // when
            final IllegalArgumentException exception = failure("run", "surrogate.mll", "--logging", "");

            // then
            Assertions.assertEquals("The option --logging needs a value: --logging <level>.", exception.getMessage());
        }
    }

    @Nested
    @DisplayName("given an option whose values are integers without minimum")
    public class GivenAnIntegerOptionWithoutMinimum {
        private final LauncherOption option = integerOptionWithoutMinimum();

        @Test
        public void negativeIntegersPass() {
            // given
            final List<String> values = List.of("-2147483648", "0");

            // when
            final Executable check = () -> LauncherArguments.requireValidValuesOf(option, values);

            // then
            Assertions.assertDoesNotThrow(check);
        }

        @Test
        public void aValueThatIsNoIntegerIsReportedWithTheRangeOfTheIntegers() {
            // given
            final List<String> values = List.of("2147483648");

            // when
            final IllegalArgumentException exception = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> LauncherArguments.requireValidValuesOf(option, values));

            // then
            Assertions.assertEquals("The value '2147483648' of --count is no integer (a whole number from "
                                    + "-2147483648 to 2147483647).",
                                    exception.getMessage());
        }
    }

    @Nested
    @DisplayName("given an option whose values are long values of at least 10")
    public class GivenALongOptionWithAMinimum {
        private final LauncherOption option = longOptionWithMinimumTen();

        @Test
        public void valuesOfAtLeastTheMinimumPass() {
            // given
            final List<String> values = List.of("10", "9223372036854775807");

            // when
            final Executable check = () -> LauncherArguments.requireValidValuesOf(option, values);

            // then
            Assertions.assertDoesNotThrow(check);
        }

        @Test
        public void aValueBelowTheMinimumIsReportedWithTheRangeFromTheMinimum() {
            // given
            final List<String> values = List.of("9");

            // when
            final IllegalArgumentException exception = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> LauncherArguments.requireValidValuesOf(option, values));

            // then
            Assertions.assertEquals("The value '9' of --budget is no long value (a whole number from 10 to "
                                    + "9223372036854775807).",
                                    exception.getMessage());
        }
    }

    @Nested
    @DisplayName("given an option whose values are integers of at least 3")
    public class GivenAnOptionWithAMinimumOtherThanOne {
        private final LauncherOption option = integerOptionWithMinimumThree();

        @Test
        public void valuesOfAtLeastTheMinimumPass() {
            // given
            final List<String> values = List.of("3", "2147483647");

            // when
            final Executable check = () -> LauncherArguments.requireValidValuesOf(option, values);

            // then
            Assertions.assertDoesNotThrow(check);
        }

        @Test
        public void aValueBelowTheMinimumIsReportedWithTheMinimum() {
            // given
            final List<String> values = List.of("2");

            // when
            final IllegalArgumentException exception = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> LauncherArguments.requireValidValuesOf(option, values));

            // then
            Assertions.assertEquals("The value '2' of --tries is no integer of at least 3.", exception.getMessage());
        }

        @Test
        public void everyValueOfARepeatedOptionIsChecked() {
            // given
            final List<String> values = List.of("5", "7", "1", "4");

            // when
            final IllegalArgumentException exception = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> LauncherArguments.requireValidValuesOf(option, values));

            // then
            Assertions.assertEquals("The value '1' of --tries is no integer of at least 3.", exception.getMessage());
        }
    }

    @Nested
    @DisplayName("given wrong arguments of a command")
    public class GivenWrongArguments {
        @Test
        public void aFileOfUnknownExtensionIsReportedWithTheKnownExtensions() {
            // when
            final IllegalArgumentException exception = failure("run", "notes.txt");

            // then
            Assertions.assertEquals("evoal run cannot start 'notes.txt': its extension is none of .ol (a search), "
                                    + ".mll (a training), .generator (a pipeline).",
                                    exception.getMessage());
        }

        @Test
        public void aMissingFileIsReportedWithTheFolderOfTheRun() {
            // when
            final IllegalArgumentException exception = failure("run", "missing.ol", "--output", "out");

            // then
            Assertions.assertEquals("The file 'missing.ol' (<file>) does not exist in the folder of the run "
                                    + folder.toAbsolutePath() + ".",
                                    exception.getMessage());
        }

        @Test
        public void aMissingInputOfAConversionIsReported() {
            // when
            final IllegalArgumentException exception = failure("convert-arff", "input.arff", "missing.ddl",
                                                               "out.json");

            // then
            Assertions.assertEquals("The file 'missing.ddl' (<specification.ddl>) does not exist in the folder of "
                                    + "the run " + folder.toAbsolutePath() + ".",
                                    exception.getMessage());
        }

        @Test
        public void aSearchWithoutOutputFolderIsReported() {
            // when
            final IllegalArgumentException exception = failure("run", "search.ol");

            // then
            Assertions.assertEquals("The option --output <folder> is required for a search (heuristic-search).",
                                    exception.getMessage());
        }

        @Test
        public void aRunWithoutFileIsReportedWithTheUsage() {
            // when
            final IllegalArgumentException exception = failure("run", "--seed", "1");

            // then
            Assertions.assertEquals("evoal run takes the arguments <file>, but got none. "
                                    + "Usage: evoal run <file> [options] [-- <-B arguments>]",
                                    exception.getMessage());
        }

        @Test
        public void tooManyArgumentsAreReportedWithTheUsage() {
            // when
            final IllegalArgumentException exception = failure("arff-to-ddl", "input.arff", "a.ddl", "b.ddl");

            // then
            Assertions.assertEquals("evoal arff-to-ddl takes the arguments <input.arff> <output.ddl>, but got 3 "
                                    + "(input.arff, a.ddl, b.ddl). "
                                    + "Usage: evoal arff-to-ddl <input.arff> <output.ddl> [options] "
                                    + "[-- <-B arguments>]",
                                    exception.getMessage());
        }
    }

    @Nested
    @DisplayName("given an argument after the separator that sets a key of the command")
    public class GivenContradictingArguments {
        @Test
        public void aKeyOfAnOptionIsReported() {
            // when
            final IllegalArgumentException exception = failure("run", "search.ol", "--output", "out", "--seed", "1",
                                                               "--", "-Bcore:seed=2");

            // then
            Assertions.assertEquals("The argument '-Bcore:seed=2' after -- sets core:seed, which --seed sets "
                                    + "already.",
                                    exception.getMessage());
        }

        @Test
        public void theApplicationIsReported() {
            // when
            final IllegalArgumentException exception = failure("run", "surrogate.mll", "--",
                                                               "-Bcore:main=heuristic-search");

            // then
            Assertions.assertEquals("The argument '-Bcore:main=heuristic-search' after -- sets core:main, which "
                                    + "evoal run sets already.",
                                    exception.getMessage());
        }

        @Test
        public void theKeyOfTheFileIsReported() {
            // when
            final IllegalArgumentException exception = failure("run", "surrogate.mll", "--",
                                                               "-Bsurrogate:configuration-file=other.mll");

            // then
            Assertions.assertEquals("The argument '-Bsurrogate:configuration-file=other.mll' after -- sets "
                                    + "surrogate:configuration-file, which <file> sets already.",
                                    exception.getMessage());
        }
    }

    @Nested
    @DisplayName("given the first argument")
    public class GivenTheFirstArgument {
        @Test
        public void theHelpOfACommandIsAskedForBeforeTheSeparator() {
            // then
            Assertions.assertTrue(LauncherArguments.isHelpRequest(arguments("run", "--help")));
            Assertions.assertTrue(LauncherArguments.isHelpRequest(arguments("convert-arff", "a.arff", "--help")));
            Assertions.assertFalse(LauncherArguments.isHelpRequest(arguments("run", "x.ol", "--", "--help")));
            Assertions.assertFalse(LauncherArguments.isHelpRequest(arguments("--help")));
        }

        @Test
        public void theDescriptionIsAskedForByRunOnly() {
            // then
            Assertions.assertTrue(LauncherArguments.isDescribeRequest(arguments("run", "--describe")));
            Assertions.assertFalse(LauncherArguments.isDescribeRequest(arguments("arff-to-ddl", "--describe")));
            Assertions.assertFalse(LauncherArguments.isDescribeRequest(arguments("run", "--", "--describe")));
        }

        @Test
        public void aFileInsteadOfACommandIsAnUnknownCommand() {
            // given
            final List<String> arguments = arguments("search.ol", "--output", "out");

            // when
            final boolean isUnknown = LauncherArguments.isUnknownCommand(arguments);
            final String message = LauncherArguments.unknownCommandMessage(arguments);

            // then
            Assertions.assertTrue(isUnknown);
            Assertions.assertEquals("'search.ol' is no command of EvoAl. The commands are run, convert-arff, "
                                    + "arff-to-ddl, and the -B form starts with -B<key>=<value>. "
                                    + "Run evoal --help for the usage.",
                                    message);
        }

        @ParameterizedTest
        @CsvSource(delimiter = '|', textBlock = """
                --seed     | 1           | --seed   | evoal run <file> --seed <n>
                --output=x | --threads=2 | --output | evoal run <file> --output <folder>
                """)
        public void anOptionOfACommandBeforeTheCommandBelongsAfterIt(final String option, final String next,
                                                                    final String name, final String example) {
            // given
            final List<String> arguments = arguments(option, next, "run", "search.ol");

            // when
            final boolean isUnknown = LauncherArguments.isUnknownCommand(arguments);
            final String message = LauncherArguments.unknownCommandMessage(arguments);

            // then
            Assertions.assertTrue(isUnknown);
            Assertions.assertEquals("The option " + name + " belongs after the command, e.g. " + example
                                    + ". Run evoal run --help for its options.",
                                    message);
        }

        @Test
        public void anOptionOfTheScriptBeforeTheCommandThatReachesJavaIsReported() {
            // given
            final List<String> arguments = arguments("--jvm=-Xmx1g", "run", "search.ol");

            // when
            final String message = LauncherArguments.unknownCommandMessage(arguments);

            // then
            Assertions.assertEquals("The option --jvm is handled by bin/evoal before Java starts. "
                                    + "Start EvoAl with bin/evoal.",
                                    message);
        }

        @Test
        public void theFormOfTheCommandLineTheHelpAndNoArgumentsAreNoUnknownCommands() {
            // then
            Assertions.assertFalse(LauncherArguments.isUnknownCommand(arguments("-Bcore:main=heuristic-search")));
            Assertions.assertFalse(LauncherArguments.isUnknownCommand(arguments("--help")));
            Assertions.assertFalse(LauncherArguments.isUnknownCommand(arguments()));
            Assertions.assertFalse(LauncherArguments.isUnknownCommand(arguments("run")));
        }
    }

    @Nested
    @DisplayName("given a module")
    public class GivenAModule {
        @Test
        public void theVersionLineNamesTheVersionOfTheModule() {
            // given
            final Module module = Object.class.getModule();
            final String version = module.getDescriptor().rawVersion().orElseThrow();

            // when
            final String line = LauncherArguments.versionText(module);

            // then
            Assertions.assertEquals("EvoAl " + version, line);
        }

        @Test
        public void anUnnamedModuleHasAnUnknownVersion() {
            // given
            final Module module = ClassLoader.getSystemClassLoader().getUnnamedModule();

            // when
            final String line = LauncherArguments.versionText(module);

            // then
            Assertions.assertEquals("EvoAl (unknown version)", line);
        }
    }

    static final class SearchEntries {
        @Commandline(main = {"heuristic-search", "heuristic-search-evaluation"},
                     name = "optimisation:optimisation-configuration-file", doc = "The OL file.")
        static final String CONFIGURATION_FILE = "optimisation:optimisation-configuration-file";

        @Commandline(main = {"heuristic-search", "heuristic-search-evaluation"},
                     name = "optimisation:evaluation-output-folder", doc = "The output.")
        static final String OUTPUT_FOLDER = "optimisation:evaluation-output-folder";

        @Commandline(main = "heuristic-search-evaluation", name = "optimisation:target-points-file",
                     doc = "The targets.")
        static final String TARGET_POINTS = "optimisation:target-points-file";
    }

    static final class EvaluationOutputEntries {
        @Commandline(main = {"heuristic-search", "heuristic-search-evaluation"},
                     name = "optimisation:optimisation-configuration-file", doc = "The OL file.")
        static final String CONFIGURATION_FILE = "optimisation:optimisation-configuration-file";

        @Commandline(main = "heuristic-search-evaluation", name = "optimisation:evaluation-output-folder",
                     doc = "The output of an evaluation only.")
        static final String OUTPUT_FOLDER = "optimisation:evaluation-output-folder";
    }

    static final class GeneralEntries {
        @Commandline(main = "", name = "core:seed", doc = "The seed.")
        static final String SEED = "core:seed";
    }

    @Nested
    @DisplayName("given an installation with a search and without surrogates")
    public class GivenAnInstallationWithoutSurrogates {
        private final Map<String, List<Commandline>> parameters =
                CommandlineParameters.byApplication(List.of(SearchEntries.class, GeneralEntries.class));

        private final Set<String> applications = Set.of("heuristic-search", "heuristic-search-evaluation");

        @Test
        public void aSearchWithItsOptionsPasses() {
            // given
            final LauncherInvocation invocation = parse("run", "search.ol", "--output", "out", "--seed", "1");

            // then
            Assertions.assertDoesNotThrow(() -> LauncherArguments.requireInstalled(invocation, parameters,
                                                                                   applications));
        }

        @Test
        public void theTrainingDataNameTheMissingPlugin() {
            // given
            final LauncherInvocation invocation = parse("run", "search.ol", "--output", "out", "--training-data",
                                                        "data.json");

            // when
            final IllegalArgumentException exception = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> LauncherArguments.requireInstalled(invocation, parameters, applications));

            // then
            Assertions.assertEquals("The option --training-data needs the plugin surrogate.api, which is not "
                                    + "installed.",
                                    exception.getMessage());
        }

        @Test
        public void aTrainingNamesTheMissingPlugin() {
            // given
            final LauncherInvocation invocation = parse("run", "surrogate.mll");

            // when
            final IllegalArgumentException exception = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> LauncherArguments.requireInstalled(invocation, parameters, applications));

            // then
            Assertions.assertEquals("evoal run cannot start a training (surrogate-training): the plugin "
                                    + "surrogate.api is not installed.",
                                    exception.getMessage());
        }

        @Test
        public void anOptionThatTheInstallationDeclaresForAnotherApplicationIsNotValid() {
            // given
            final Map<String, List<Commandline>> evaluationOutput =
                    CommandlineParameters.byApplication(List.of(EvaluationOutputEntries.class));
            final LauncherInvocation invocation = parse("run", "search.ol", "--output", "out");

            // when
            final IllegalArgumentException exception = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> LauncherArguments.requireInstalled(invocation, evaluationOutput, applications));

            // then
            Assertions.assertEquals("The option --output is not valid for a search (heuristic-search) in this "
                                    + "installation.",
                                    exception.getMessage());
        }
    }
}
