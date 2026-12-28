package de.evoal.core.main;

import java.io.PrintStream;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.board.CoreBlackboardEntries;

/**
 * The options of the launcher ({@link LauncherOption}), its help and its description as JSON
 *   ({@code evoal run --describe}). The options, the commands ({@link LauncherCommand}) and the applications
 *   ({@link LauncherApplication}) are the contract of the launcher with the tools that start EvoAl, versioned by
 *   {@link #CONTRACT_VERSION}.
 */
final class LauncherOptions {
    /**
     * The version of the contract, {@code major.minor}. A change that a tool must follow increases the major version,
     *   e.g. a renamed or removed option, another kind of an option ({@link LauncherOption#kind()}), fewer values
     *   ({@link LauncherOption#values()}) or a higher minimum ({@link LauncherOption#minimum()}). A change that a tool
     *   may ignore increases the minor version: a new option or field, a new kind, more values or a lower minimum. A
     *   tool treats a kind that it does not know as {@code text}.
     */
    static final String CONTRACT_VERSION = "1.1";

    /**
     * {@code --folder <folder>}: the folder of the run.
     */
    static final LauncherOption FOLDER =
            new LauncherOption("--folder", "<folder>", true, LauncherValueKind.FOLDER, List.of(), null, false, null,
                               null, LauncherApplication.ALL, List.of(),
                               """
                               Runs in the folder instead of the current folder. Relative paths of the file, of the
                               options and of the -B arguments are relative to it.""");

    /**
     * {@code --jdwp[=<[host:]port>]}: waits for a Java debugger.
     */
    static final LauncherOption JDWP =
            new LauncherOption("--jdwp", "<[host:]port>", false, LauncherValueKind.TEXT, List.of(), null, false,
                               null, null, LauncherApplication.ALL, List.of(),
                               """
                               Waits for a Java debugger (JDWP) on the port, 1044 by default, before EvoAl starts, so
                               also before EvoAl checks the other arguments. The value needs '=' and is <port> or
                               <host>:<port> with a port from 1 to 65535, an IPv6 host in brackets, e.g.
                               --jdwp='[::1]:5005'. Without a host, only this machine can connect. The host * (also
                               0.0.0.0, [::] or ::) opens the port on all network interfaces, and anyone who reaches it
                               can run code in EvoAl. Quote * in the shell, e.g. --jdwp='*:5005'.""");

    /**
     * {@code --jvm <option>}: an option of the Java virtual machine.
     */
    static final LauncherOption JVM =
            new LauncherOption("--jvm", "<option>", true, LauncherValueKind.TEXT, List.of(), null, true, null, null,
                               LauncherApplication.ALL, List.of(),
                               """
                               Passes one option to the Java virtual machine, e.g. --jvm -Xmx4g. The option may
                               contain spaces.""");

    /**
     * {@code --logging <level>}: the logging level.
     */
    static final LauncherOption LOGGING =
            new LauncherOption("--logging", "<level>", true, LauncherValueKind.TEXT, Blackboard.LOGGING_LEVELS, null,
                               false, CoreBlackboardEntries.LOGGING_LEVEL, "core.main", LauncherApplication.ALL,
                               List.of(),
                               "The logging level: TRACE, DEBUG, INFO, WARN, ERROR (the default) or OFF.");

    private static final JsonNodeFactory NODES = JsonNodeFactory.instance;

    /**
     * {@code --output <folder>}: the output folder of a search or an evaluation.
     */
    static final LauncherOption OUTPUT =
            new LauncherOption("--output", "<folder>", true, LauncherValueKind.FOLDER, List.of(), null, false,
                               "optimisation:evaluation-output-folder", "optimisation.api",
                               List.of(LauncherApplication.SEARCH, LauncherApplication.EVALUATION),
                               List.of(LauncherApplication.SEARCH, LauncherApplication.EVALUATION),
                               """
                               The folder for the output. The statistics of a run go to <folder>/<name of the OL file
                               without .ol>.""");

    /**
     * {@code --runs <n>}: runs a search several times as an evaluation.
     */
    static final LauncherOption RUNS =
            new LauncherOption("--runs", "<n>", true, LauncherValueKind.INTEGER, List.of(), 1L, false,
                               "optimisation:evaluation-iterations", "optimisation.api",
                               List.of(LauncherApplication.EVALUATION), List.of(),
                               """
                               Runs the search of the OL file n times as an evaluation, for every target point if
                               --target-points is given. n is a positive integer.""");

    /**
     * {@code --search-path <folder>}: a folder in which a run looks for DSL files.
     */
    static final LauncherOption SEARCH_PATH =
            new LauncherOption("--search-path", "<folder>", true, LauncherValueKind.FOLDER, List.of(), null, true,
                               CoreBlackboardEntries.SEARCH_PATH, "core.main", LauncherApplication.ALL, List.of(),
                               """
                               A folder in which the run looks for DSL files, after the folder of the run and before
                               the plugins. The folders are searched in the order of the options.""");

    /**
     * {@code --seed <n>}: the seed of all random numbers.
     */
    static final LauncherOption SEED =
            new LauncherOption("--seed", "<n>", true, LauncherValueKind.LONG, List.of(), null, false,
                               CoreBlackboardEntries.SEED, "core.main", LauncherApplication.ALL, List.of(),
                               """
                               The seed of all random numbers (a long value). Without a seed, EvoAl chooses one and
                               prints it.""");

    /**
     * {@code --target-points <file>}: the target points of an evaluation.
     */
    static final LauncherOption TARGET_POINTS =
            new LauncherOption("--target-points", "<file>", true, LauncherValueKind.FILE, List.of(), null, false,
                               "optimisation:target-points-file", "optimisation.api",
                               List.of(LauncherApplication.EVALUATION), List.of(),
                               """
                               A data file (e.g. JSON or CSV) with one target per row: values of the search and
                               optimisation features. The evaluation runs the search for every target.""");

    /**
     * {@code --threads <n>}: the number of threads.
     */
    static final LauncherOption THREADS =
            new LauncherOption("--threads", "<n>", true, LauncherValueKind.INTEGER, List.of(), 1L, false,
                               CoreBlackboardEntries.EVALUATION_THREADS, "core.main", LauncherApplication.ALL,
                               List.of(),
                               """
                               The number of threads that evaluate candidates or run other parallel work (default:
                               the number of processors). The results do not depend on it. n is a positive
                               integer.""");

    /**
     * {@code --training-data <file>}: the training data of a search with a surrogate.
     */
    static final LauncherOption TRAINING_DATA =
            new LauncherOption("--training-data", "<file>", true, LauncherValueKind.FILE, List.of(), null, false,
                               "surrogate:training-data-file", "surrogate.api",
                               List.of(LauncherApplication.SEARCH, LauncherApplication.EVALUATION), List.of(),
                               """
                               The training data of a 'training-population' without 'training-file' in a search with
                               a surrogate.""");

    /**
     * Every option, in the order of the help.
     */
    static final List<LauncherOption> ALL = List.of(OUTPUT, RUNS, TARGET_POINTS, TRAINING_DATA, SEARCH_PATH, SEED,
                                                    THREADS, LOGGING, JVM, JDWP, FOLDER);

    private LauncherOptions() {
    }

    /**
     * @return The applications in their JSON form for {@link #describe()}.
     */
    private static ArrayNode applicationsOf(final LauncherCommand command) {
        final ArrayNode applications = NODES.arrayNode();

        for(final LauncherApplication application : command.applications()) {
            final String name = application.name();
            final String plugin = application.plugin();
            final String extension = application.extension();
            final String selectingOption = application.selectingOption();
            final List<String> argumentKeys = application.argumentKeys();
            final ArrayNode argumentKeysNode = stringArray(argumentKeys);
            final List<String> required = requiredFor(application).stream()
                                                                  .map(LauncherOption::name)
                                                                  .toList();
            final ArrayNode requiredNode = stringArray(required);

            final ObjectNode node = applications.addObject();
            node.put("name", name);
            node.put("plugin", plugin);
            node.put("extension", extension);
            node.put("selectingOption", selectingOption);
            node.set("argumentKeys", argumentKeysNode);
            node.set("requiredOptions", requiredNode);
        }

        return applications;
    }

    /**
     * @return The description of the commands, applications and options as JSON, with the version of the contract
     *   ({@code evoal run --describe}).
     */
    static String describe() {
        final ObjectNode root = NODES.objectNode();
        root.put("contract", CONTRACT_VERSION);

        final ArrayNode commands = root.putArray("commands");
        for(final LauncherCommand command : LauncherCommand.ALL) {
            final ObjectNode node = commands.addObject();
            putCommand(node, command);
        }

        final ArrayNode options = root.putArray("options");
        for(final LauncherOption option : ALL) {
            final ObjectNode node = options.addObject();
            putOption(node, option);
        }

        final JsonMapper mapper = JsonMapper.builder().build();

        return mapper.writerWithDefaultPrettyPrinter()
                     .writeValueAsString(root);
    }

    /**
     * @return The applications of the option as a phrase, e.g. {@code a search (heuristic-search) and an evaluation
     *   (heuristic-search-evaluation)}.
     */
    private static String descriptionsOf(final List<LauncherApplication> applications) {
        return applications.stream()
                           .map(LauncherApplication::description)
                           .collect(Collectors.joining(" and "));
    }

    /**
     * @return The option of the name, e.g. {@code --seed}, empty if the launcher has none.
     */
    static Optional<LauncherOption> named(final String name) {
        return ALL.stream()
                  .filter(option -> option.name().equals(name))
                  .findFirst();
    }

    /**
     * Prints the help of a command: its usage, its applications and its options.
     */
    static void printCommandHelp(final LauncherCommand command, final PrintStream out) {
        final String usage = command.usage();
        final String summary = command.summary();
        out.println(usage);
        printIndented(out, 2, summary);

        final boolean selectsByExtension = command.applications()
                                                  .stream()
                                                  .anyMatch(application -> application.extension() != null);
        if(selectsByExtension) {
            printExtensions(command, out);
        } else {
            final LauncherApplication application = command.applications()
                                                           .getFirst();
            final String runs = "It runs " + application.description() + ".";
            printIndented(out, 2, runs);
        }

        out.println();
        printIndented(out, 2, "Options, as --name <value> or --name=<value>, before or after the arguments:");
        for(final LauncherOption option : ALL) {
            final boolean isValid = command.applications()
                                           .stream()
                                           .anyMatch(option::isValidFor);
            if(isValid) {
                printOption(command, option, out);
            }
        }

        out.println();
        printIndented(out, 2, """
                The -B arguments after -- go to the application unchanged, e.g. -Bcore:override=... They must not set
                a key that an option or an argument of the command sets already. Relative paths are relative to the
                folder of the run (--folder, otherwise the current folder).""");
    }

    /**
     * Prints the extensions of the files of the command and the applications that they select.
     */
    private static void printExtensions(final LauncherCommand command, final PrintStream out) {
        for(final LauncherApplication application : command.applications()) {
            final String selection = application.selectingOption() == null
                                     ? ""
                                     : " with " + application.selectingOption();
            final String extension = application.extension();
            final String paddedExtension = String.format("%-12s", extension);
            final String line = "    " + paddedExtension + application.description() + selection;
            out.println(line);
        }
    }

    /**
     * Prints the overview of the launcher: its usage, the commands with their options and the exit codes.
     */
    static void printHelp(final PrintStream out) {
        out.println("Usage:");
        for(final LauncherCommand command : LauncherCommand.ALL) {
            final String usage = "  " + command.usage();
            out.println(usage);
        }
        out.println("  evoal <command> --help        prints the help of a command");
        out.println("  evoal run --describe          prints the commands and options as JSON with the version of");
        out.println("                                their contract");
        out.println("  evoal --version               prints the version of EvoAl");
        out.println("  evoal --help                  prints this help");
        out.println("  evoal -B<key>=<value> ...     starts an application with its parameters, see below");
        out.println();
        printIndented(out, 2, """
                bin/evoal handles --jvm, --jdwp and --folder before Java starts, for every command and for the
                -B form. Exit codes: 0 success, 1 failing application, 2 wrong argument, 3 invalid
                configuration.""");

        for(final LauncherCommand command : LauncherCommand.ALL) {
            out.println();
            out.println("--------------------------------------------------------------------------------");
            printCommandHelp(command, out);
        }
    }

    private static void printIndented(final PrintStream out, final int indentation, final String text) {
        final String indent = " ".repeat(indentation);
        for(final String part : text.split("\\r?\\n")) {
            out.println(indent + part);
        }
    }

    /**
     * Prints an option with its help and the applications of the command that it is valid for or that need it.
     */
    private static void printOption(final LauncherCommand command, final LauncherOption option,
                                    final PrintStream out) {
        final String synopsis = option.synopsis();
        final String help = option.help();
        out.println();
        printIndented(out, 4, synopsis);
        printIndented(out, 8, help);

        final boolean isValidForAll = command.applications()
                                             .stream()
                                             .allMatch(option::isValidFor);
        if(!isValidForAll) {
            final List<LauncherApplication> valid = option.applications();
            final String applications = descriptionsOf(valid);
            final String onlyFor = "Only for " + applications + ".";
            printIndented(out, 8, onlyFor);
        }

        final List<LauncherApplication> required = option.requiredFor();
        if(!required.isEmpty()) {
            final String applications = descriptionsOf(required);
            final String requiredFor = "Required for " + applications + ".";
            printIndented(out, 8, requiredFor);
        }

        if(option.repeatable()) {
            printIndented(out, 8, "(repeatable)");
        }
    }

    /**
     * Puts the command into the node of {@link #describe()}: its name, usage, arguments, inputs and applications.
     */
    private static void putCommand(final ObjectNode node, final LauncherCommand command) {
        final String name = command.name();
        final String usage = command.usage();
        final List<String> arguments = command.arguments();
        final ArrayNode argumentsNode = stringArray(arguments);
        final List<String> inputs = command.inputs();
        final ArrayNode inputsNode = stringArray(inputs);
        final ArrayNode applications = applicationsOf(command);

        node.put("name", name);
        node.put("usage", usage);
        node.set("arguments", argumentsNode);
        node.set("inputs", inputsNode);
        node.set("applications", applications);
    }

    /**
     * Puts the option into the node of {@link #describe()}.
     */
    private static void putOption(final ObjectNode node, final LauncherOption option) {
        final String name = option.name();
        final String value = option.value();
        final boolean valueRequired = option.valueRequired();
        final String kindName = option.kind()
                                      .jsonName();
        final List<String> values = option.values();
        final JsonNode valuesNode = values.isEmpty()
                                    ? NODES.nullNode()
                                    : stringArray(values);
        final Long minimum = option.minimum();
        final boolean repeatable = option.repeatable();
        final boolean handledByScript = option.isHandledByScript();
        final String key = option.key();
        final String plugin = option.plugin();
        final List<String> applications = option.applications()
                                                .stream()
                                                .map(LauncherApplication::name)
                                                .toList();
        final ArrayNode applicationsNode = stringArray(applications);
        final String help = option.help();
        final String singleLineHelp = singleLine(help);

        node.put("name", name);
        node.put("value", value);
        node.put("valueRequired", valueRequired);
        node.put("kind", kindName);
        node.set("values", valuesNode);
        node.put("minimum", minimum);
        node.put("repeatable", repeatable);
        node.put("handledByScript", handledByScript);
        node.put("key", key);
        node.put("plugin", plugin);
        node.set("applications", applicationsNode);
        node.put("help", singleLineHelp);
    }

    /**
     * @return The options that the application needs.
     */
    static List<LauncherOption> requiredFor(final LauncherApplication application) {
        return ALL.stream()
                  .filter(option -> option.requiredFor().contains(application))
                  .toList();
    }

    /**
     * @return The text with its lines joined by spaces.
     */
    private static String singleLine(final String text) {
        final String[] lines = text.split("\\r?\\n");

        return String.join(" ", lines);
    }

    private static ArrayNode stringArray(final List<String> values) {
        final ArrayNode array = NODES.arrayNode();
        values.forEach(array::add);

        return array;
    }
}
