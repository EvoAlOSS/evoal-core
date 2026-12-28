package de.evoal.releng.regressions;

import java.io.IOException;
import java.io.InputStream;
import java.lang.classfile.Annotation;
import java.lang.classfile.AnnotationElement;
import java.lang.classfile.AnnotationValue;
import java.lang.classfile.AttributedElement;
import java.lang.classfile.Attributes;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.FieldModel;
import java.lang.classfile.attribute.RuntimeVisibleAnnotationsAttribute;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Runs the help of the assembled release ({@code bin/evoal --help}) and checks that every application lists the
 *   parameters it reads (#365), and that no documented parameter names an application that is not installed. It
 *   also compares the description of the launcher ({@code bin/evoal run --describe}, #434) with the installation:
 *   the plugin that the description names for an application or an option declares the application
 *   ({@code @Application}) and the key ({@code @Commandline}) for the same applications, and the help lists these
 *   keys. The launcher holds the names of the applications and keys as strings, so this test fails when a plugin
 *   renames one.
 *
 * <p>The declarations are read from the class files of the jars of the release, without loading the classes.</p>
 *
 * <p>System properties: {@code evoal.regressions.root} (root folder of the repository) and
 *   {@code evoal.regressions.shell} (default {@code bash}), as for {@link RegressionIT}.</p>
 */
public class HelpIT {
    /**
     * The line that starts the section of an application.
     */
    private static final String APPLICATION = "  -Bcore:main=";

    /**
     * The descriptor of the annotation {@code @Application} of core.main.
     */
    private static final String APPLICATION_ANNOTATION = "Lde/evoal/core/api/cdi/Application;";

    /**
     * The descriptor of the annotation {@code @Commandline} of core.main.
     */
    private static final String COMMANDLINE_ANNOTATION = "Lde/evoal/core/api/cdi/Commandline;";

    /**
     * The plugin whose jar is in {@code modules/} instead of {@code plugins/}.
     */
    private static final String CORE_MAIN = "core.main";

    /**
     * The application of a general parameter, in the help and in {@code @Commandline}.
     */
    private static final String GENERAL = "";

    /**
     * The line that starts the section of the general parameters.
     */
    private static final String GENERAL_PARAMETERS = "  General parameters:";

    /**
     * The declarations of the plugins that the description names, by plugin.
     */
    private static Map<String, Declarations> declarations;

    /**
     * The output of {@code evoal run --describe}.
     */
    private static JsonNode description;

    /**
     * The output of the help.
     */
    private static String help;

    /**
     * @param annotated A class or a field.
     * @param descriptor The descriptor of the annotation type, e.g. {@link #COMMANDLINE_ANNOTATION}.
     * @return The annotations of the type.
     */
    private static List<Annotation> annotationsOf(final AttributedElement annotated, final String descriptor) {
        return annotated.findAttribute(Attributes.runtimeVisibleAnnotations())
                        .map(RuntimeVisibleAnnotationsAttribute::annotations)
                        .orElse(List.of())
                        .stream()
                        .filter(annotation -> descriptor.equals(annotation.classSymbol().descriptorString()))
                        .toList();
    }

    /**
     * @return The applications of all commands of the description.
     */
    private static List<JsonNode> applications() {
        return description.get("commands")
                          .valueStream()
                          .flatMap(command -> command.get("applications").valueStream())
                          .toList();
    }

    private static void assertParameters(final String application, final String ... expected) {
        final List<String> listed = parametersByApplication().get(application);

        Assertions.assertNotNull(listed, "the help lists the application " + application + ":\n" + help);
        Assertions.assertEquals(List.of(expected).stream().sorted().toList(), listed.stream().sorted().toList(),
                                "parameters of " + application);
    }

    /**
     * Reads the {@code @Application} and {@code @Commandline} annotations of the class files of a jar.
     */
    private static Declarations declarationsOf(final Path jar) throws IOException {
        final Set<String> applications = new TreeSet<>();
        final Map<String, Set<String>> applicationsByKey = new TreeMap<>();

        try(ZipFile zip = new ZipFile(jar.toFile())) {
            final List<? extends ZipEntry> classes = zip.stream()
                                                        .filter(entry -> entry.getName().endsWith(".class"))
                                                        .toList();
            for(final ZipEntry entry : classes) {
                final byte[] bytes;
                try(InputStream input = zip.getInputStream(entry)) {
                    bytes = input.readAllBytes();
                }
                final ClassModel model = ClassFile.of().parse(bytes);
                for(final Annotation annotation : annotationsOf(model, APPLICATION_ANNOTATION)) {
                    applications.add(stringOf(annotation, "name"));
                }
                for(final FieldModel field : model.fields()) {
                    for(final Annotation annotation : annotationsOf(field, COMMANDLINE_ANNOTATION)) {
                        final String key = stringOf(annotation, "name");
                        final List<String> mains = stringsOf(annotation, "main");
                        applicationsByKey.computeIfAbsent(key, ignored -> new TreeSet<>())
                                         .addAll(mains);
                    }
                }
            }
        }

        return new Declarations(applications, applicationsByKey);
    }

    /**
     * @return The applications that the {@code @Commandline} of the key of the option names, {@link #GENERAL} for
     *   every application. Empty if the plugin of the option does not declare the key.
     */
    private static Set<String> declaredApplicationsOf(final JsonNode option) {
        final String plugin = option.get("plugin").asString();
        final String key = option.get("key").asString();

        return declarations.get(plugin)
                           .applicationsByKey()
                           .getOrDefault(key, Set.of());
    }

    /**
     * @return The value of an element of the annotation.
     */
    private static AnnotationValue elementOf(final Annotation annotation, final String name) {
        return annotation.elements()
                         .stream()
                         .filter(element -> element.name().equalsString(name))
                         .map(AnnotationElement::value)
                         .findFirst()
                         .orElseThrow();
    }

    @Test
    public void everyParameterNamesAnInstalledApplication() {
        Assertions.assertFalse(help.contains("which is not installed"), help);
    }

    /**
     * @return Whether the {@code @Commandline} of the key of the option is general, i.e. names every application.
     */
    private static boolean isGeneral(final JsonNode option) {
        return declaredApplicationsOf(option).contains(GENERAL);
    }

    /**
     * @return The jar of the plugin in the release.
     */
    private static Path jarOf(final Path release, final String plugin) throws IOException {
        final boolean isCoreMain = CORE_MAIN.equals(plugin);
        final Path folder = isCoreMain ? release.resolve("modules") : release.resolve("plugins").resolve(plugin);
        final String prefix = plugin + "-";

        try(Stream<Path> files = Files.list(folder)) {
            return files.filter(file -> file.getFileName().toString().startsWith(prefix))
                        .filter(file -> file.getFileName().toString().endsWith(".jar"))
                        .findFirst()
                        .orElseThrow(() -> new AssertionError("the release has the jar of " + plugin));
        }
    }

    /**
     * @return The output of the launcher {@code bin/evoal} of the release with the arguments, which ends with exit
     *   code 0.
     */
    private static String launch(final Path release, final String... arguments)
            throws IOException, InterruptedException {
        final String shell = System.getProperty("evoal.regressions.shell", "bash");
        final Path launcher = release.resolve("bin/evoal");
        final List<String> command = new ArrayList<>(List.of(shell, launcher.toString()));
        command.addAll(List.of(arguments));

        final ProcessBuilder builder = new ProcessBuilder(command);
        builder.environment().put("EVOAL_HOME", release.toString());
        builder.environment().remove("EVOAL_DEBUG");
        builder.environment().remove("EVOAL_VM");
        builder.redirectErrorStream(true);

        final Process process = builder.start();
        final String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        Assertions.assertTrue(process.waitFor(2, TimeUnit.MINUTES), "the launcher ends");
        Assertions.assertEquals(0, process.exitValue(), output);

        return output;
    }

    /**
     * @return The name of the application or option, with its plugin.
     */
    private static String nameWithPlugin(final JsonNode entry) {
        return entry.get("name").asString() + " (" + entry.get("plugin").asString() + ")";
    }

    /**
     * @return The options of the description that set a key.
     */
    private static List<JsonNode> optionsWithKey() {
        return description.get("options")
                          .valueStream()
                          .filter(option -> !option.get("key").isNull())
                          .toList();
    }

    /**
     * @return The parameters ({@code -B<name>=} lines) of every application section, and of the general
     *   parameters under {@link #GENERAL}.
     */
    private static Map<String, List<String>> parametersByApplication() {
        final Map<String, List<String>> parameters = new HashMap<>();
        List<String> current = null;

        for(final String line : help.split("\\r?\\n")) {
            if(line.startsWith(APPLICATION)) {
                current = new ArrayList<>();
                parameters.put(line.substring(APPLICATION.length()).strip(), current);
            } else if(line.startsWith(GENERAL_PARAMETERS)) {
                current = new ArrayList<>();
                parameters.put(GENERAL, current);
            } else if(line.startsWith("-----")) {
                current = null;
            } else if(current != null && line.startsWith("    -B") && line.strip().endsWith("=")) {
                final String parameter = line.strip();
                current.add(parameter.substring(2, parameter.length() - 1));
            }
        }

        return parameters;
    }

    @BeforeAll
    static void runHelpAndDescription() throws IOException, InterruptedException {
        final Path root = Path.of(System.getProperty("evoal.regressions.root", "../../../.."));
        final Path release = root.resolve("evoal").toAbsolutePath();

        help = launch(release, "--help");
        final String json = launch(release, "run", "--describe");
        description = JsonMapper.builder()
                                .build()
                                .readTree(json);

        final Set<String> plugins = new TreeSet<>();
        applications().forEach(application -> plugins.add(application.get("plugin").asString()));
        optionsWithKey().forEach(option -> plugins.add(option.get("plugin").asString()));
        declarations = new HashMap<>();
        for(final String plugin : plugins) {
            final Path jar = jarOf(release, plugin);
            declarations.put(plugin, declarationsOf(jar));
        }
    }

    /**
     * @param array A JSON array of strings.
     * @return Its values, sorted.
     */
    private static List<String> sortedStrings(final JsonNode array) {
        return array.valueStream()
                    .map(JsonNode::asString)
                    .sorted()
                    .toList();
    }

    /**
     * @return The string value of an element of the annotation.
     */
    private static String stringOf(final Annotation annotation, final String name) {
        final AnnotationValue value = elementOf(annotation, name);

        return ((AnnotationValue.OfString) value).stringValue();
    }

    /**
     * @return The string values of an array element of the annotation.
     */
    private static List<String> stringsOf(final Annotation annotation, final String name) {
        final AnnotationValue value = elementOf(annotation, name);

        return ((AnnotationValue.OfArray) value).values()
                                                .stream()
                                                .map(element -> ((AnnotationValue.OfString) element).stringValue())
                                                .toList();
    }

    @Test
    public void theArffApplicationsListTheirParameters() {
        assertParameters("convert-arff", "arff:input", "arff:ddl-specification", "arff:output");
        assertParameters("extract-data-definition-from-arff", "arff:input", "arff:output");
    }

    @Test
    public void theEvaluationListsItsParameters() {
        assertParameters("heuristic-search-evaluation",
                         "optimisation:optimisation-configuration-file", "optimisation:evaluation-output-folder",
                         "optimisation:evaluation-iterations", "optimisation:target-points-file",
                         "surrogate:training-data-file");
    }

    @Test
    public void thePipelineRunnerListsItsParameters() {
        assertParameters("de.evoal.pipeline.pipeline-runner", "pipeline:configuration-file");
    }

    @Test
    public void theSearchListsItsParameters() {
        assertParameters("heuristic-search",
                         "optimisation:optimisation-configuration-file", "optimisation:evaluation-output-folder",
                         "surrogate:training-data-file");
    }

    @Test
    public void theTrainingListsItsParameters() {
        assertParameters("surrogate-training", "surrogate:configuration-file");
    }

    /**
     * The applications and keys that a plugin declares.
     *
     * @param applications The names of its {@code @Application} classes.
     * @param applicationsByKey The applications ({@code main}) of its {@code @Commandline} fields by key.
     */
    private record Declarations(Set<String> applications, Map<String, Set<String>> applicationsByKey) {
    }

    @Nested
    @DisplayName("given the description of the launcher (evoal run --describe)")
    public class GivenTheDescriptionOfTheLauncher {
        /**
         * @return The applications of the option as its plugin declares them for its key, each application of the
         *   description for a general key, sorted.
         */
        private List<String> declaredApplicationsOfOption(final JsonNode option) {
            if(isGeneral(option)) {
                return applications().stream()
                                     .map(application -> application.get("name").asString())
                                     .sorted()
                                     .toList();
            }

            return declaredApplicationsOf(option).stream()
                                                 .sorted()
                                                 .toList();
        }

        /**
         * @return Whether the plugin of the application declares the key for the application.
         */
        private boolean declaresKeyFor(final JsonNode application, final String key) {
            final String plugin = application.get("plugin").asString();
            final String name = application.get("name").asString();
            final Set<String> applicationsOfKey = declarations.get(plugin)
                                                              .applicationsByKey()
                                                              .getOrDefault(key, Set.of());

            return applicationsOfKey.contains(name);
        }

        @Test
        public void everyApplicationIsDeclaredByItsPlugin() {
            // when
            final List<String> undeclared = applications().stream()
                                                          .filter(this::isUndeclared)
                                                          .map(HelpIT::nameWithPlugin)
                                                          .toList();

            // then
            Assertions.assertEquals(List.of(), undeclared, "applications that their plugin does not declare");
        }

        @Test
        public void everyKeyOfAnApplicationIsDeclaredByItsPluginForTheApplication() {
            // when
            final List<String> undeclared = applications().stream()
                                                          .flatMap(this::undeclaredArgumentKeysOf)
                                                          .toList();

            // then
            Assertions.assertEquals(List.of(), undeclared,
                                    "keys of applications that their plugin does not declare for the application");
        }

        @Test
        public void everyKeyOfAnOptionIsDeclaredByItsPluginForTheApplicationsOfTheOption() {
            // when
            final List<String> declared = optionsWithKey().stream()
                                                          .map(option -> nameWithPlugin(option) + ": "
                                                                         + declaredApplicationsOfOption(option))
                                                          .toList();
            final List<String> described = optionsWithKey().stream()
                                                           .map(option -> nameWithPlugin(option) + ": "
                                                                          + sortedStrings(option.get("applications")))
                                                           .toList();

            // then
            Assertions.assertEquals(declared, described,
                                    "applications of the options as their plugins declare them for their keys");
        }

        private boolean isUndeclared(final JsonNode application) {
            final String plugin = application.get("plugin").asString();
            final String name = application.get("name").asString();

            return !declarations.get(plugin).applications().contains(name);
        }

        /**
         * @return The keys of the arguments of the application and of the options that are not general and name it,
         *   sorted.
         */
        private List<String> keysOf(final JsonNode application) {
            final String name = application.get("name").asString();
            final List<String> keys = new ArrayList<>(sortedStrings(application.get("argumentKeys")));
            optionsWithKey().stream()
                            .filter(option -> !isGeneral(option))
                            .filter(option -> sortedStrings(option.get("applications")).contains(name))
                            .map(option -> option.get("key").asString())
                            .forEach(keys::add);

            return keys.stream()
                       .sorted()
                       .toList();
        }

        /**
         * @return The parameters that the help lists for the application, sorted, missing if the help has no
         *   section of the application.
         */
        private List<String> listedKeysOf(final JsonNode application) {
            final String name = application.get("name").asString();
            final List<String> listed = parametersByApplication().get(name);
            if(listed == null) {
                return List.of("<missing>");
            }

            return listed.stream()
                         .sorted()
                         .toList();
        }

        @Test
        public void theHelpListsTheKeysOfEveryApplicationAsTheDescriptionDoes() {
            // when
            final List<String> described = applications().stream()
                                                          .map(application -> nameWithPlugin(application) + ": "
                                                                              + keysOf(application))
                                                          .toList();
            final List<String> listed = applications().stream()
                                                      .map(application -> nameWithPlugin(application) + ": "
                                                                          + listedKeysOf(application))
                                                      .toList();

            // then
            Assertions.assertEquals(described, listed, "parameters of the applications in the help:\n" + help);
        }

        @Test
        public void theHelpListsTheKeysOfTheGeneralOptionsAsGeneralParameters() {
            // given
            final List<String> expected = optionsWithKey().stream()
                                                          .filter(HelpIT::isGeneral)
                                                          .map(option -> option.get("key").asString())
                                                          .toList();

            // when
            final List<String> listed = parametersByApplication().getOrDefault(GENERAL, List.of());

            // then
            Assertions.assertFalse(expected.isEmpty(), "the description has options of general parameters");
            Assertions.assertTrue(listed.containsAll(expected), "general parameters: " + listed);
        }

        /**
         * @return The keys of the application that its plugin does not declare for it, each with the application.
         */
        private Stream<String> undeclaredArgumentKeysOf(final JsonNode application) {
            final String described = nameWithPlugin(application);

            return sortedStrings(application.get("argumentKeys")).stream()
                                                                 .filter(key -> !declaresKeyFor(application, key))
                                                                 .map(key -> key + " of " + described);
        }
    }
}
