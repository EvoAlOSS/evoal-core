package de.evoal.core.main;

import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SequencedMap;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.spi.Bean;

import lombok.extern.slf4j.Slf4j;

import org.apache.deltaspike.cdise.api.CdiContainer;
import org.apache.deltaspike.cdise.api.CdiContainerLoader;
import org.apache.deltaspike.core.api.provider.BeanProvider;
import org.apache.deltaspike.core.util.metadata.AnnotationInstanceProvider;

import org.slf4j.bridge.SLF4JBridgeHandler;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.board.BlackboardEntries;
import de.evoal.core.api.board.CoreBlackboardEntries;
import de.evoal.core.api.cdi.Application;
import de.evoal.core.api.cdi.BeanFactory;
import de.evoal.core.api.cdi.Commandline;
import de.evoal.core.api.cdi.MainClass;
import de.evoal.core.api.provenance.RunRecord;
import de.evoal.core.api.utils.EvoAlShutDownException;
import de.evoal.core.main.credits.CreditsCommand;
import de.evoal.core.main.provenance.RunRecordWriter;

/**
 * Main class for EvoAl. It takes two forms of arguments:
 * <ul>
 *   <li>a command of the launcher, e.g. {@code run search.ol --output out --seed 1}, which {@link LauncherArguments}
 *     translates into arguments of the command line,</li>
 *   <li>the arguments of the command line themselves, {@code -B<key>=<value>} ({@link CommandlineArguments}), whose
 *     key {@code core:main} names the application to run.</li>
 * </ul>
 * The credits, {@code --version}, the help of a command ({@code <command> --help}) and the description of the
 *   launcher ({@code run --describe}) need no CDI container. So do the checks of a command that need no installation,
 *   whose errors end EvoAl with exit code {@value CommandlineArguments#EXIT_CODE} before the container boots. Without
 *   arguments or with {@code --help} alone, EvoAl prints the full help with the commands and the applications and
 *   parameters of the installation.
 */
@Slf4j
public final class Evoal {
    private Evoal() {
    }

    private static Application applicationOf(final Bean<MainClass> bean) {
        final Class<?> beanClass = bean.getBeanClass();

        return beanClass.getAnnotation(Application.class);
    }

    /**
     * @return The names of the installed applications, sorted.
     */
    private static SortedSet<String> applications() {
        final Set<Bean<MainClass>> beans = BeanProvider.getBeanDefinitions(MainClass.class, true, true);

        return beans.stream()
                    .map(Evoal::applicationOf)
                    .map(Application::name)
                    .collect(Collectors.toCollection(TreeSet::new));
    }

    /**
     * @return The booted CDI container with its application context.
     */
    private static CdiContainer bootContainer() {
        log.info("Starting up EvoAl");

        log.info("Booting CDI container");
        final CdiContainer cdiContainer = CdiContainerLoader.getCdiContainer();
        cdiContainer.boot();
        cdiContainer.getContextControl()
                    .startContext(ApplicationScoped.class);

        return cdiContainer;
    }

    /**
     * Some libraries use Java's unified logging facility. This method installs
     *   a logging bridge that reroutes all logging from JUL to SLF4J.
     */
    private static void installJavaLoggingToSLF4JBridge() {
        SLF4JBridgeHandler.removeHandlersForRootLogger();
        SLF4JBridgeHandler.install();
    }

    /**
     * Starts EvoAl with the arguments and ends the Java virtual machine with the exit code.
     */
    public static void main(final String ... args) {
        installJavaLoggingToSLF4JBridge();
        final List<String> arguments = List.of(args);

        // the credits need no CDI container and their output is not mixed with log messages
        final boolean isCreditsSwitch = args.length > 0 && CreditsCommand.isCreditsSwitch(args[0]);
        if(isCreditsSwitch) {
            final int exitCode = CreditsCommand.run(arguments, System.out);
            System.exit(exitCode);
        }

        final List<String> versionRequest = List.of(LauncherArguments.VERSION);
        final boolean isVersion = arguments.equals(versionRequest);
        if(isVersion) {
            final Module module = Evoal.class.getModule();
            final String version = LauncherArguments.versionText(module);
            System.out.println(version);
            System.exit(0);
        }

        final Optional<LauncherCommand> command = LauncherArguments.commandOf(arguments);
        if(command.isPresent()) {
            final LauncherCommand namedCommand = command.get();
            final int exitCode = runCommand(namedCommand, arguments);
            System.exit(exitCode);
        }

        if(LauncherArguments.isUnknownCommand(arguments)) {
            final String message = LauncherArguments.unknownCommandMessage(arguments);
            System.err.println(message);
            System.exit(CommandlineArguments.EXIT_CODE);
        }

        final CdiContainer cdiContainer = bootContainer();

        final List<String> helpRequest = List.of(LauncherArguments.HELP);
        final boolean isHelp = arguments.isEmpty() || arguments.equals(helpRequest);
        int errorCode = 0;
        if(isHelp) {
            printUsage();
        } else {
            errorCode = run(arguments, (parameters, applications) -> {});
        }

        shutDown(cdiContainer);
        System.exit(errorCode);
    }

    /**
     * @return The parameters by application, see {@link CommandlineParameters#byApplication}.
     */
    private static Map<String, List<Commandline>> parameters() {
        final Set<Bean<BlackboardEntries>> entriesBeans = BeanProvider.getBeanDefinitions(BlackboardEntries.class,
                                                                                          true, true);
        final List<Class<?>> entries = entriesBeans.stream()
                                                   .<Class<?>>map(Bean::getBeanClass)
                                                   .toList();

        return CommandlineParameters.byApplication(entries);
    }

    private static void printIndented(final int indentation, final String text) {
        final String indent = " ".repeat(indentation);
        for(final String part : text.split("\\r?\\n")) {
            System.out.println(indent + part);
        }
    }

    private static void printParameter(final int indentation, final Commandline parameter) {
        System.out.println();
        System.out.println(" ".repeat(indentation) + "-B" + parameter.name() + "=");
        printIndented(indentation + 2, parameter.doc());
        if(parameter.repeatable()) {
            // a line of its own: the line of the key ends with '=', which the help regression reads
            printIndented(indentation + 2, "(repeatable)");
        }
    }

    /**
     * Prints the full help: the commands of the launcher with their options, then the applications of the
     *   installation with their parameters, the general parameters and the credits.
     */
    private static void printUsage() {
        System.out.println();
        LauncherOptions.printHelp(System.out);

        System.out.println();
        System.out.println("--------------------------------------------------------------------------------");
        System.out.println("The -B form: evoal -B<key>=<value> ...");
        System.out.println("  EvoAl also starts a function with its parameters directly. All parameters are");
        System.out.println("  passed by using the -B switch, e.g., '-Bcore:main=heuristic-search'. The part");
        System.out.println("  after the -B specifies the parameter name and the corresponding value is given");
        System.out.println("  after the equals sign. The commands above translate their arguments and options");
        System.out.println("  into these parameters. Your EvoAl installation supports the following functions");
        System.out.println("  and parameters:");
        System.out.println();

        final Map<String, List<Commandline>> parameters = parameters();
        final SortedSet<String> applications = applications();
        CommandlineParameters.unknownApplications(parameters, applications)
                             .forEach((application, names) ->
                                     log.error("The parameters {} name the application '{}', which is not installed.", names, application));

        final Set<Bean<MainClass>> beans = BeanProvider.getBeanDefinitions(MainClass.class, true, true);
        final List<Application> installed = beans.stream()
                                                 .map(Evoal::applicationOf)
                                                 .sorted(Comparator.comparing(Application::name))
                                                 .toList();
        for(final Application application : installed) {
            System.out.println();
            System.out.println("--------------------------------------------------------------------------------");
            System.out.println("  -B" + CoreBlackboardEntries.MAIN + "=" + application.name());
            printIndented(4, application.documentation());

            final List<Commandline> own = parameters.getOrDefault(application.name(), List.of());
            sortedByName(own).forEach(parameter -> printParameter(4, parameter));
        }

        System.out.println();
        System.out.println("--------------------------------------------------------------------------------");
        System.out.println("  General parameters:");
        final List<Commandline> general = parameters.getOrDefault(CommandlineParameters.GENERAL, List.of());
        sortedByName(general).forEach(parameter -> printParameter(4, parameter));

        System.out.println();
        System.out.println("--------------------------------------------------------------------------------");
        System.out.println("  Credits (bin/evoal-credits.sh):");
        System.out.println("    --credits, --praise, --licenses");
        printIndented(6, """
                Lists the libraries of the installation with version, licence, project link,
                the plugins that use them and what for, and how EvoAl and the libraries are cited.""");
        System.out.println("    --credits " + CreditsCommand.BIBTEX);
        printIndented(6, "Prints the citations as BibTeX.");
        System.out.println("    --credits " + CreditsCommand.RELEASE_FILES + " <folder>");
        printIndented(6, "Writes licenses/, NOTICE and sbom.json of a release into the folder.");
    }

    /**
     * Checks that the arguments name an installed application.
     *
     * @param arguments The values by key, see {@link CommandlineArguments#parse}.
     * @throws IllegalArgumentException with a message for the user otherwise.
     */
    static String requireApplication(final SequencedMap<String, Object> arguments,
                                     final SortedSet<String> applications) {
        final String installed = String.join(", ", applications);
        final String name = (String) arguments.get(CoreBlackboardEntries.MAIN);
        if(name == null) {
            throw new IllegalArgumentException("No application given. Pass -B"
                                               + CoreBlackboardEntries.MAIN + "=<name>. "
                                               + "Installed applications: " + installed + ".");
        }
        if(!applications.contains(name)) {
            throw new IllegalArgumentException("The application '" + name + "' is not installed. "
                                               + "Installed applications: " + installed + ".");
        }

        return name;
    }

    /**
     * Checks the arguments of the command line, binds them and runs the application.
     *
     * @param args The arguments of the command line ({@code -B<key>=<value>}), which the record of the run lists.
     * @param installationCheck Checks the installation before the arguments are read: it gets the parameters by
     *   application ({@link CommandlineParameters#byApplication}) and the names of the installed applications, and
     *   throws an {@link IllegalArgumentException} with a message for the user.
     * @return The exit code.
     */
    private static int run(final List<String> args,
                           final BiConsumer<Map<String, List<Commandline>>, SortedSet<String>> installationCheck) {
        final String applicationName;
        final SequencedMap<String, Object> arguments;
        try {
            final Map<String, List<Commandline>> parameters = parameters();
            final SortedSet<String> applications = applications();
            installationCheck.accept(parameters, applications);

            final Set<String> knownKeys = CommandlineParameters.keys(parameters);
            final Set<String> repeatableKeys = CommandlineParameters.repeatableKeys(parameters);
            arguments = CommandlineArguments.parse(args, knownKeys, repeatableKeys);

            applicationName = requireApplication(arguments, applications);
        } catch(final IllegalArgumentException e) {
            System.err.println(e.getMessage());
            return CommandlineArguments.EXIT_CODE;
        }

        log.info("Setting up black board");
        final Blackboard board = BeanProvider.getContextualReference(Blackboard.class);
        board.bind(CoreBlackboardEntries.LOGGING_LEVEL, "ERROR");
        board.bindArguments(arguments);

        try {
            final Application annotation = AnnotationInstanceProvider.of(Application.class,
                                                                         Map.of("name", applicationName));
            final MainClass main = BeanProvider.getContextualReference(MainClass.class, annotation);

            log.info("Handing over control to main.");
            main.run();
            log.info("Main finished processing.");

            final Object seed = board.getOrNull(CoreBlackboardEntries.SEED);
            final String seedText = seed == null ? null : seed.toString();
            final RunRecord record = RunRecord.current();
            RunRecordWriter.write(record, applicationName, args, seedText, board);

            return 0;
        } catch(final EvoAlShutDownException e) {
            return e.getErrorCode();
        } catch(final Throwable e) {
            log.error("The application '{}' failed.", applicationName, e);
            return 1;
        }
    }

    /**
     * Runs a command of the launcher: its help, the description of the launcher, or the application that it starts.
     *   The help, the description and the checks that need no installation run without the CDI container.
     *
     * @return The exit code.
     */
    private static int runCommand(final LauncherCommand command, final List<String> arguments) {
        if(LauncherArguments.isHelpRequest(arguments)) {
            LauncherOptions.printCommandHelp(command, System.out);

            return 0;
        }

        if(LauncherArguments.isDescribeRequest(arguments)) {
            final String description = LauncherOptions.describe();
            System.out.println(description);

            return 0;
        }

        final LauncherInvocation invocation;
        try {
            // the working folder is the folder of the run, see bin/evoal --folder
            final Path folder = Path.of("");
            invocation = LauncherArguments.parse(arguments, folder);
        } catch(final IllegalArgumentException e) {
            final String message = e.getMessage();
            System.err.println(message);

            return CommandlineArguments.EXIT_CODE;
        }

        final CdiContainer cdiContainer = bootContainer();
        final List<String> translated = invocation.arguments();
        final int exitCode = run(translated, (parameters, applications) ->
                LauncherArguments.requireInstalled(invocation, parameters, applications));
        shutDown(cdiContainer);

        return exitCode;
    }

    private static void shutDown(final CdiContainer cdiContainer) {
        log.info("Shutting down CDI container");
        cdiContainer.shutdown();
    }

    private static List<Commandline> sortedByName(final List<Commandline> parameters) {
        return parameters.stream()
                         .sorted(Comparator.comparing(Commandline::name))
                         .toList();
    }
}
