package de.evoal.core.main.provenance;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.eclipse.emf.common.util.URI;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import de.evoal.core.api.provenance.RunRecord;
import de.evoal.core.main.credits.InstalledJars.InstalledJar;

public class RunRecordWriterTest {
    @TempDir
    private Path folder;

    private static RunRecord record() {
        return new RunRecord(Clock.fixed(Instant.parse("2026-11-23T10:00:00Z"), ZoneOffset.UTC));
    }

    /**
     * @return The texts of the array.
     */
    private static List<String> texts(final JsonNode array) {
        final List<String> texts = new ArrayList<>();
        array.forEach(element -> texts.add(element.asString()));

        return texts;
    }

    @Nested
    @DisplayName("given a run record")
    class Record {
        @Test
        public void filesKeepTheirFirstRoleAndOrder() {
            // given
            final RunRecord record = record();

            // when
            record.input(folder.resolve("data.csv"));
            record.output(folder.resolve("model.pson"));
            record.output(folder.resolve("data.csv"));

            // then
            Assertions.assertEquals(List.of(RunRecord.Role.INPUT, RunRecord.Role.OUTPUT), List.copyOf(record.files().values()));
        }

        @Test
        public void onlyFileUrisAreConfigurationFiles() {
            // given
            final RunRecord record = record();

            // when
            record.configuration(URI.createFileURI(folder.resolve("search.ol").toString()));
            record.configuration(URI.createURI("classpath:/de/evoal/core/math.dl"));

            // then
            Assertions.assertEquals(List.of(folder.resolve("search.ol")), record.configurationFiles());
        }

        @Test
        public void withoutFolderNothingIsWritten() {
            // given
            final RunRecord record = record();

            // then
            Assertions.assertEquals(Optional.empty(), record.folder());
            Assertions.assertDoesNotThrow(() -> RunRecordWriter.write(record, "app", List.of(), null, null));
        }
    }

    @Nested
    @DisplayName("given the files of a run")
    class Files_ {
        @Test
        public void pathsAreRelativeToTheExecutionFolder() {
            final RecordedPaths paths = new RecordedPaths(folder, folder.resolve("evoal"), folder.resolve("home"));

            Assertions.assertEquals("output/data.csv", paths.relative(folder.resolve("output/data.csv")));
            Assertions.assertEquals("../data.csv", paths.relative(folder.getParent().resolve("data.csv")));
        }

        @Test
        public void existingFilesGetSizeAndHashMissingOnesNull() throws IOException {
            // given
            final Path data = folder.resolve("data.csv");
            Files.writeString(data, "abc", StandardCharsets.UTF_8);
            final Map<Path, RunRecord.Role> files = new LinkedHashMap<>();
            files.put(data, RunRecord.Role.INPUT);
            files.put(folder.resolve("missing.csv"), RunRecord.Role.OUTPUT);

            // when
            final RecordedPaths paths = new RecordedPaths(folder, folder.resolve("evoal"), folder.resolve("home"));
            final ArrayNode array = RunRecordWriter.files(files, paths);

            // then: SHA-256 of "abc"
            Assertions.assertEquals("data.csv", array.get(0).get("path").asString());
            Assertions.assertEquals("input", array.get(0).get("role").asString());
            Assertions.assertEquals(3, array.get(0).get("size").asLong());
            Assertions.assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                                    array.get(0).get("sha256").asString());
            Assertions.assertTrue(array.get(1).get("sha256").isNull());
        }

        @Test
        public void configurationCopiesKeepTheirPathsAndExternalFilesGoToExternal() throws IOException {
            // given
            final Path execution = Files.createDirectories(folder.resolve("execution"));
            final Path inside = Files.createDirectories(execution.resolve("model")).resolve("search.ol");
            final Path outside = folder.resolve("shared.ddl");
            Files.writeString(inside, "ol");
            Files.writeString(outside, "ddl");
            final Path target = folder.resolve("record/configuration");

            // when
            RunRecordWriter.copyConfiguration(List.of(inside, outside), pathsOf(execution), target);

            // then
            Assertions.assertEquals("ol", Files.readString(target.resolve("model/search.ol")));
            Assertions.assertEquals("ddl", Files.readString(target.resolve("external/up-1/shared.ddl")));
        }

        @Test
        public void externalFilesOfOneNameKeepTheirFolders() throws IOException {
            // given
            final Path execution = Files.createDirectories(folder.resolve("execution"));
            final Path first = Files.createDirectories(folder.resolve("a")).resolve("data.ddl");
            final Path second = Files.createDirectories(folder.resolve("b")).resolve("data.ddl");
            Files.writeString(first, "first");
            Files.writeString(second, "second");
            final Path target = folder.resolve("record/configuration");

            // when
            RunRecordWriter.copyConfiguration(List.of(first, second), pathsOf(execution), target);

            // then
            Assertions.assertEquals("first", Files.readString(target.resolve("external/up-1/a/data.ddl")));
            Assertions.assertEquals("second", Files.readString(target.resolve("external/up-1/b/data.ddl")));
        }

        @Test
        public void externalFilesWhosePathsLookAlikeKeepApart() throws IOException {
            // given: '../up/data.ddl' and '../../data.ddl'
            final Path execution = Files.createDirectories(folder.resolve("x/execution"));
            final Path first = Files.createDirectories(folder.resolve("x/up")).resolve("data.ddl");
            final Path second = folder.resolve("data.ddl");
            Files.writeString(first, "first");
            Files.writeString(second, "second");
            final Path target = folder.resolve("record/configuration");

            // when
            RunRecordWriter.copyConfiguration(List.of(first, second), pathsOf(execution), target);

            // then
            Assertions.assertEquals("first", Files.readString(target.resolve("external/up-1/up/data.ddl")));
            Assertions.assertEquals("second", Files.readString(target.resolve("external/up-2/data.ddl")));
        }

        @Test
        public void aFileOfTheHomeIsCopiedBelowHomeIfTheExecutionFolderIsOutsideIt() {
            // given
            final Path home = folder.resolve("users/someone");
            final RecordedPaths paths = new RecordedPaths(folder.resolve("run"), folder.resolve("evoal"), home);

            // when
            final Path copy = paths.copyOf(home.resolve("data.ddl"));

            // then
            Assertions.assertEquals(Path.of("external", "home", "data.ddl"), copy);
        }

        @Test
        public void aFileOfTheInstallationIsCopiedBelowInstallationIfTheExecutionFolderIsOutsideIt() {
            // given
            final Path installation = folder.resolve("evoal");
            final RecordedPaths paths = new RecordedPaths(folder.resolve("run"), installation, folder.resolve("home"));

            // when
            final Path copy = paths.copyOf(installation.resolve("definitions/data.ddl"));

            // then
            Assertions.assertEquals(Path.of("external", "installation", "definitions", "data.ddl"), copy);
        }

        @Test
        public void theCopyOfAnExternalFileMirrorsItsPathInFilesJson() {
            // given
            final Path execution = folder.resolve("execution");
            final Path file = folder.resolve("shared/x.ddl");

            // when
            final Path copy = pathsOf(execution).copyOf(file);

            // then
            Assertions.assertEquals(Path.of("external", "up-1", "shared", "x.ddl"), copy);
        }

        /**
         * @return The paths of a record whose installation and home lie outside the files.
         */
        private RecordedPaths pathsOf(final Path execution) {
            final Path installation = folder.resolve("installation");
            final Path home = folder.resolve("home");

            return new RecordedPaths(execution, installation, home);
        }
    }

    @Nested
    @DisplayName("given the environment of a run")
    class Environment {
        @Test
        public void onlyEvoalVariablesWithoutTheInstallationFolderAreRecorded() throws IOException {
            // given
            final Path jar = Files.createDirectories(folder.resolve("modules")).resolve("x-1.0.jar");
            Files.writeString(jar, "jar");
            final Map<String, String> variables = Map.of("EVOAL_SEED", "42", "EVOAL_HOME", "/home/someone/evoal", "USER", "someone");

            // when
            final RecordedPaths paths = new RecordedPaths(folder.resolve("execution"), folder,
                                                          Path.of("/home/someone"));
            final List<String> arguments = List.of("-Bcore:seed=42");
            final ObjectNode environment = RunRecordWriter.environment(record(), "heuristic-search", arguments,
                                                                       List.of(), "42", List.of(), variables, paths,
                                                                       List.of(new InstalledJar(jar, "x", Optional.of("1.0"))));

            // then
            final JsonNode recorded = environment.get("environment");
            Assertions.assertEquals("42", recorded.get("EVOAL_SEED").asString());
            Assertions.assertFalse(recorded.has("EVOAL_HOME"));
            Assertions.assertFalse(recorded.has("USER"));
            Assertions.assertFalse(environment.toString().contains("someone"));

            final JsonNode module = environment.get("modules").get(0);
            Assertions.assertEquals("modules/x-1.0.jar", module.get("file").asString());
            Assertions.assertEquals("x", module.get("module").asString());
            Assertions.assertEquals(64, module.get("sha256").asString().length());

            Assertions.assertEquals("2026-11-23T10:00:00Z", environment.get("start").asString());
            Assertions.assertEquals("42", environment.get("seed").asString());
        }
    }

    @Nested
    @DisplayName("given an execution folder, an installation and a home folder")
    class Paths {
        private final Path home = Path.of("/home/someone");

        private final Path installation = home.resolve("evoal");

        private final Path execution = home.resolve("runs/one");

        private final RecordedPaths paths = new RecordedPaths(execution, installation, home);

        @Test
        public void aFileOfTheExecutionFolderIsRecordedAsRelativePath() {
            // when
            final String recorded = paths.rewrite("-Boptimisation:optimisation-configuration-file="
                                                  + execution.resolve("search.ol"));

            // then
            Assertions.assertEquals("-Boptimisation:optimisation-configuration-file=search.ol", recorded);
        }

        @Test
        public void everyPathOfAVariableWithSeveralOptionsIsRewritten() {
            // given
            final String vm = "-javaagent:" + installation.resolve("lib/jacoco.jar") + "=destfile="
                              + home.resolve("a.exec")
                              + " -Xmx2g -Dfile=/scratch/someone/b.txt";

            // when
            final String recorded = paths.rewrite(vm);

            // then
            Assertions.assertEquals("-javaagent:${EVOAL_HOME}/lib/jacoco.jar=destfile=~/a.exec "
                                    + "-Xmx2g -Dfile=<absolute>/b.txt", recorded);
        }

        @Test
        public void eachEntryOfASearchPathIsRewritten() {
            // given
            final String searchPath = execution.resolve("ddl") + File.pathSeparator + home.resolve("shared");

            // when
            final String recorded = paths.rewrite("-Bcore:search-path=" + searchPath);

            // then
            Assertions.assertEquals("-Bcore:search-path=ddl" + File.pathSeparator + "~/shared", recorded);
        }

        @Test
        public void aFileAboveTheExecutionFolderInTheHomeIsRecordedAsRelativePath() {
            // when
            final String recorded = paths.relative(home.resolve("runs/shared/x.ddl"));

            // then
            Assertions.assertEquals("../shared/x.ddl", recorded);
        }

        @Test
        public void aFolderThatOnlyStartsLikeTheHomeIsNoPathOfTheHome() {
            // when
            final String recorded = paths.rewrite("-Bx=/home/someoneelse/x.ol");

            // then
            Assertions.assertEquals("-Bx=<absolute>/x.ol", recorded);
        }

        @Test
        public void theAppliedOverridesAreRecordedAndTheOverridesOfTheArgumentsKeepTheirPaths() {
            // given
            final List<String> arguments = List.of("-Bcore:seed=1",
                                                   "-Bcore:override=//'size-of-population' := 40",
                                                   "-Bcore:override=/problem/'file' := \"" + home.resolve("d b.csv")
                                                   + "\"",
                                                   "-Bcore:override=/x/'a\"b' := \"" + home.resolve("y") + "\"");
            final List<String> applied = List.of("//'size-of-population' := 40", "/problem/'file' := \"~/d b.csv\"");

            // when
            final ObjectNode environment = RunRecordWriter.environment(record(), "heuristic-search", arguments,
                                                                       applied, null, List.of(), Map.of(), paths,
                                                                       List.of());

            // then
            Assertions.assertEquals(applied, texts(environment.get("overrides")));
            Assertions.assertEquals(List.of("-Bcore:seed=1", "-Bcore:override=//'size-of-population' := 40",
                                            "-Bcore:override=/problem/'file' := \"~/d b.csv\"",
                                            "-Bcore:override=/x/'a\"b' := \"~/y\""),
                                    texts(environment.get("arguments")));
        }

        @Test
        public void theArgumentsOfTheVirtualMachineAreRecordedWithoutAbsolutePaths() {
            // given
            final List<String> jvmArguments = List.of("-Xss4m", "-Dx=a b",
                                                      "-Djdk.module.path=" + installation.resolve("modules")
                                                      + File.pathSeparator + installation.resolve("plugins/p"),
                                                      "-javaagent:" + home.resolve("jacoco.jar") + "=destfile="
                                                      + execution.resolve("a.exec"),
                                                      "-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,"
                                                      + "address=1044");

            // when
            final ObjectNode environment = RunRecordWriter.environment(record(), "heuristic-search", List.of(),
                                                                       List.of(), null, jvmArguments, Map.of(), paths,
                                                                       List.of());

            // then
            Assertions.assertEquals(List.of("-Xss4m", "-Dx=a b",
                                            "-Djdk.module.path=${EVOAL_HOME}/modules" + File.pathSeparator
                                            + "${EVOAL_HOME}/plugins/p",
                                            "-javaagent:~/jacoco.jar=destfile=a.exec",
                                            "-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=1044"),
                                    texts(environment.get("java").get("arguments")));
        }

        @Test
        public void theAddressOfTheDebuggerIsRecordedWithItsPortOnly() {
            // given
            final String agent = "-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=";
            final List<String> jvmArguments = List.of(agent + "buildhost:5005", agent + "127.0.0.1:5006",
                                                      agent + "*:5007", agent + "[::1]:5008", agent + "5009",
                                                      "-Xrunjdwp:transport=dt_socket,address=buildhost:5010,server=y");

            // when
            final ObjectNode environment = RunRecordWriter.environment(record(), "heuristic-search", List.of(),
                                                                       List.of(), null, jvmArguments, Map.of(), paths,
                                                                       List.of());

            // then
            Assertions.assertEquals(List.of(agent + "5005", agent + "5006", agent + "5007", agent + "5008",
                                            agent + "5009", "-Xrunjdwp:transport=dt_socket,address=5010,server=y"),
                                    texts(environment.get("java").get("arguments")));
        }

        @Test
        public void anOverrideKeepsItsPathAndOnlyItsStringsAreRewritten() {
            // when
            final String recorded = paths.rewriteOverride("/x/'a\"b' := [\"" + home.resolve("y") + "\", \"z\"]");

            // then
            Assertions.assertEquals("/x/'a\"b' := [\"~/y\", \"z\"]", recorded);
        }

        @Test
        public void withoutAppliedOverridesTheRecordHasNoOverrides() {
            // given
            final List<String> arguments = List.of("-Bcore:seed=1", "-Bcore:override=//'size-of-population' := 40");

            // when
            final ObjectNode environment = RunRecordWriter.environment(record(), "heuristic-search", arguments,
                                                                       List.of(), null, List.of(), Map.of(), paths,
                                                                       List.of());

            // then
            Assertions.assertFalse(environment.has("overrides"));
        }

        @Test
        public void theRecordHoldsNoUserName() {
            // given
            final Map<String, String> variables = Map.of("EVOAL_VM", "-Dx=" + home.resolve("x"));
            final List<String> arguments = List.of("-Boptimisation:evaluation-output-folder=" + home.resolve("out"));

            // when
            final ObjectNode environment = RunRecordWriter.environment(record(), "heuristic-search", arguments,
                                                                       List.of(), null, List.of(), variables, paths,
                                                                       List.of());

            // then
            Assertions.assertFalse(environment.toString().contains("someone"), environment.toString());
        }
    }

    @Nested
    @DisplayName("given an execution folder outside a home folder with a space")
    class ExecutionOutsideTheHome {
        private final Path home = Path.of("/Users/Some One");

        private final RecordedPaths paths = new RecordedPaths(Path.of("/tmp/run"), Path.of("/opt/evoal"), home);

        @Test
        public void anArgumentWithAPathOfTheHomeIsRecordedBelowTheHome() {
            // when
            final String recorded = paths.rewrite("-Boptimisation:optimisation-configuration-file="
                                                  + home.resolve("a b/x.ol"));

            // then
            Assertions.assertEquals("-Boptimisation:optimisation-configuration-file=~/a b/x.ol", recorded);
        }

        @Test
        public void aFileOfTheHomeIsRecordedBelowTheHome() {
            // when
            final String recorded = paths.relative(home.resolve("data.csv"));

            // then
            Assertions.assertEquals("~/data.csv", recorded);
        }

        @Test
        public void aFileOutsideTheHomeIsRecordedAsRelativePath() {
            // when
            final String recorded = paths.relative(Path.of("/tmp/shared/data.csv"));

            // then
            Assertions.assertEquals("../shared/data.csv", recorded);
        }
    }

    @Nested
    @DisplayName("given a run that wrote a record")
    class Written {
        @Test
        public void theThreeFilesOfTheRecordExist() throws IOException {
            // given
            final RunRecord record = record();
            final Path recordFolder = folder.resolve("provenance");
            record.setFolder(recordFolder);
            final Path configuration = folder.resolve("search.ol");
            Files.writeString(configuration, "ol");
            final URI configurationUri = URI.createFileURI(configuration.toString());
            record.configuration(configurationUri);

            // when
            RunRecordWriter.write(record, "heuristic-search", List.of(), "42", null);

            // then
            Assertions.assertTrue(Files.isRegularFile(recordFolder.resolve(RunRecordWriter.ENVIRONMENT)));
            Assertions.assertTrue(Files.isRegularFile(recordFolder.resolve(RunRecordWriter.FILES)));
            Assertions.assertTrue(Files.isDirectory(recordFolder.resolve(RunRecordWriter.CONFIGURATION)));
        }
    }
}
