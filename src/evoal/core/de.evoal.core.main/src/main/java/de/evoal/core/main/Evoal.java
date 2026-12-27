package de.evoal.core.main;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.SequencedMap;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;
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
 * Main class for EvoAl. The concrete runtime behaviour depends on the used blackboard
 *   configuration.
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
     * Some libraries use Java's unified logging facility. This method installs
     *   a logging bridge that reroutes all logging from JUL to SLF4J.
     */
    private static void installJavaLoggingToSLF4JBridge() {
        SLF4JBridgeHandler.removeHandlersForRootLogger();
        SLF4JBridgeHandler.install();
    }

    public static void main(final String ... args) {
        installJavaLoggingToSLF4JBridge();

        // the credits need no CDI container and their output is not mixed with log messages
        final boolean isCreditsSwitch = args.length > 0 && CreditsCommand.isCreditsSwitch(args[0]);
        if(isCreditsSwitch) {
            final int exitCode = CreditsCommand.run(List.of(args), System.out);
            System.exit(exitCode);
        }

        log.info("Starting up EvoAl");

        log.info("Booting CDI container");
        final CdiContainer cdiContainer = CdiContainerLoader.getCdiContainer();
        cdiContainer.boot();
        cdiContainer.getContextControl()
                    .startContext(ApplicationScoped.class);

        final boolean isHelp = args.length == 0 || args.length == 1 && "--help".equals(args[0]);
        int errorCode = 0;
        if(isHelp) {
            printUsage();
        } else {
            errorCode = run(List.of(args));
        }

        log.info("Shutting down CDI container");
        cdiContainer.shutdown();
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

    private static void printUsage() {
        System.out.println();
        System.out.println();
        System.out.println("EvoAl is a launcher application for different functions.");
        System.out.println("  To invoke EvoAl correctly, you first have to specify the function you want to");
        System.out.println("  use and the necessary parameters. All parameters are passed by using the -B ");
        System.out.println("  switch, e.g., '-Bcore:main=heuristic-search'. The part after the -B specifies");
        System.out.println("  the parameter name and the corresponding value is given after the equals sign.");
        System.out.println("  Your EvoAl installation supports the following functions and parameters:");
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
     * Checks the arguments, binds them and runs the application.
     *
     * @return The exit code.
     */
    private static int run(final List<String> args) {
        final String applicationName;
        final SequencedMap<String, Object> arguments;
        try {
            final Map<String, List<Commandline>> parameters = parameters();
            final Set<String> knownKeys = CommandlineParameters.keys(parameters);
            final Set<String> repeatableKeys = CommandlineParameters.repeatableKeys(parameters);
            arguments = CommandlineArguments.parse(args, knownKeys, repeatableKeys);

            final SortedSet<String> applications = applications();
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

    private static List<Commandline> sortedByName(final List<Commandline> parameters) {
        return parameters.stream()
                         .sorted(Comparator.comparing(Commandline::name))
                         .toList();
    }
}
