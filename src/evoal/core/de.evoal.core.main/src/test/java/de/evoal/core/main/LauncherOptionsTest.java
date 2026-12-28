package de.evoal.core.main;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.StreamSupport;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

public class LauncherOptionsTest {
    /**
     * @return The help of the command as {@link LauncherOptions#printCommandHelp} prints it.
     */
    private static String commandHelp(final LauncherCommand command) {
        final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        final PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        LauncherOptions.printCommandHelp(command, out);

        return bytes.toString(StandardCharsets.UTF_8);
    }

    private static List<String> texts(final JsonNode array) {
        return StreamSupport.stream(array.spliterator(), false)
                            .map(JsonNode::asString)
                            .toList();
    }

    @Nested
    @DisplayName("given the help of evoal run")
    public class GivenTheHelpOfRun {
        private final String help = commandHelp(LauncherCommand.RUN);

        @Test
        public void itStartsWithTheUsage() {
            // then
            Assertions.assertTrue(help.startsWith("evoal run <file> [options] [-- <-B arguments>]"), help);
        }

        @Test
        public void itListsEveryOptionWithItsValue() {
            // when
            final List<String> missing = LauncherOptions.ALL.stream()
                                                            .map(LauncherOption::synopsis)
                                                            .filter(synopsis -> !help.contains("    " + synopsis))
                                                            .toList();

            // then
            Assertions.assertEquals(List.of(), missing, help);
            Assertions.assertTrue(help.contains("    --jdwp[=<[host:]port>]"), help);
        }

        @Test
        public void itListsTheExtensionsWithTheirApplications() {
            // then
            Assertions.assertTrue(help.contains(".ol         an evaluation (heuristic-search-evaluation) with --runs"),
                                  help);
            Assertions.assertTrue(help.contains(".mll        a training (surrogate-training)"), help);
            Assertions.assertTrue(help.contains(".generator  a pipeline (de.evoal.pipeline.pipeline-runner)"), help);
        }

        @Test
        public void itNamesTheApplicationsOfAnOptionThatIsNotValidForEveryRun() {
            // then
            Assertions.assertTrue(help.contains("Only for an evaluation (heuristic-search-evaluation)."), help);
            Assertions.assertTrue(help.contains("Required for a search (heuristic-search) and an evaluation "
                                                + "(heuristic-search-evaluation)."),
                                  help);
        }
    }

    @Nested
    @DisplayName("given the help of evoal convert-arff")
    public class GivenTheHelpOfConvertArff {
        private final String help = commandHelp(LauncherCommand.CONVERT_ARFF);

        @Test
        public void itListsTheSharedOptionsOnly() {
            // then
            Assertions.assertTrue(help.contains("    --seed <n>"), help);
            Assertions.assertTrue(help.contains("    --folder <folder>"), help);
            Assertions.assertFalse(help.contains("--output"), help);
            Assertions.assertFalse(help.contains("--runs"), help);
        }

        @Test
        public void itNamesItsApplication() {
            // then
            Assertions.assertTrue(help.contains("It runs a conversion of an ARFF file (convert-arff)."), help);
        }
    }

    @Nested
    @DisplayName("given the description of the launcher")
    public class GivenTheDescription {
        private final JsonNode description = JsonMapper.builder()
                                                       .build()
                                                       .readTree(LauncherOptions.describe());

        @Test
        public void itHasAContractVersionWithMajorAndMinor() {
            // when
            final String contract = description.get("contract").asString();

            // then
            Assertions.assertTrue(contract.matches("\\d+\\.\\d+"), contract);
            Assertions.assertEquals(LauncherOptions.CONTRACT_VERSION, contract);
        }

        @Test
        public void itListsEveryCommand() {
            // when
            final List<String> commands = StreamSupport.stream(description.get("commands").spliterator(), false)
                                                       .map(command -> command.get("name").asString())
                                                       .toList();

            // then
            Assertions.assertEquals(List.of("run", "convert-arff", "arff-to-ddl"), commands);
        }

        @Test
        public void itListsEveryOptionInTheOrderOfTheHelp() {
            // when
            final List<String> options = StreamSupport.stream(description.get("options").spliterator(), false)
                                                      .map(option -> option.get("name").asString())
                                                      .toList();

            // then
            final List<String> expected = LauncherOptions.ALL.stream()
                                                             .map(LauncherOption::name)
                                                             .toList();
            Assertions.assertEquals(expected, options);
        }

        @Test
        public void anOptionNamesItsKeyAndApplications() {
            // when
            final JsonNode output = description.get("options").get(0);

            // then
            Assertions.assertEquals("--output", output.get("name").asString());
            Assertions.assertEquals("optimisation:evaluation-output-folder", output.get("key").asString());
            Assertions.assertEquals("optimisation.api", output.get("plugin").asString());
            Assertions.assertEquals(List.of("heuristic-search", "heuristic-search-evaluation"),
                                    texts(output.get("applications")));
            Assertions.assertTrue(output.get("valueRequired").asBoolean());
            Assertions.assertFalse(output.get("handledByScript").asBoolean());
        }

        @Test
        public void anOptionOfTheScriptHasNoKey() {
            // when
            final JsonNode jdwp = description.get("options").get(LauncherOptions.ALL.indexOf(LauncherOptions.JDWP));

            // then
            Assertions.assertEquals("--jdwp", jdwp.get("name").asString());
            Assertions.assertTrue(jdwp.get("key").isNull());
            Assertions.assertTrue(jdwp.get("handledByScript").asBoolean());
            Assertions.assertFalse(jdwp.get("valueRequired").asBoolean());
        }

        @Test
        public void theApplicationsOfRunNameTheirExtensionAndKeys() {
            // when
            final JsonNode evaluation = description.get("commands").get(0).get("applications").get(1);

            // then
            Assertions.assertEquals("heuristic-search-evaluation", evaluation.get("name").asString());
            Assertions.assertEquals(".ol", evaluation.get("extension").asString());
            Assertions.assertEquals("--runs", evaluation.get("selectingOption").asString());
            Assertions.assertEquals(List.of("optimisation:optimisation-configuration-file"),
                                    texts(evaluation.get("argumentKeys")));
            Assertions.assertEquals(List.of("--output"), texts(evaluation.get("requiredOptions")));
        }
    }
}
