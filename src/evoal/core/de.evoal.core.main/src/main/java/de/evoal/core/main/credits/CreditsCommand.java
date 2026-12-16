package de.evoal.core.main.credits;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/**
 * The switches {@code --credits}, {@code --praise} and {@code --licenses} of EvoAl, which run
 *   without the CDI container:
 * <ul>
 *   <li>{@code --credits}: lists the libraries of the installation, the npm packages of its
 *     language server and evoal-lang and its Node.js if it has them ({@link CreditsPrinter}).</li>
 *   <li>{@code --credits bibtex}: prints the citations as BibTeX.</li>
 *   <li>{@code --credits release-files <folder>}: writes the licence files of a release
 *     ({@link ReleaseFiles}).</li>
 * </ul>
 * The installation consists of the jars of the module path ({@code modules/} and the folders
 *   in {@code plugins/}), so the libraries of installed external plugins are included. Its
 *   language server and evoal-lang are in {@value LanguageServerPackages#FOLDER}{@code /} and its
 *   Node.js in {@value ReleaseNode#FOLDER}{@code /} next to {@code modules/}, which the list and
 *   the release files read in the same way ({@link LanguageServerPackages}, {@link ReleaseNode}).
 *   Without them, e.g. in the Maven build, the list has no npm packages and no Node.js.
 */
public final class CreditsCommand {
    /**
     * The argument that prints the citations as BibTeX.
     */
    public static final String BIBTEX = "bibtex";

    /**
     * The argument that writes the licence files of a release.
     */
    public static final String RELEASE_FILES = "release-files";

    /**
     * The switches that run this command, which are aliases.
     */
    public static final Set<String> SWITCHES = Set.of("--credits", "--praise", "--licenses");

    private CreditsCommand() {
    }

    /**
     * @return Whether the argument is one of the {@link #SWITCHES}.
     */
    public static boolean isCreditsSwitch(final String argument) {
        return SWITCHES.contains(argument);
    }

    /**
     * @return The message of the failure, followed by a line {@code   Caused by: <cause>} for each
     *   of its causes, e.g. {@code   Caused by: java.nio.file.NoSuchFileException: /opt/evoal/x}.
     */
    private static String messagesOf(final Throwable failure) {
        final String ownMessage = failure.getMessage();
        final String message = ownMessage == null ? failure.toString() : ownMessage;
        final String lineSeparator = System.lineSeparator();
        final List<Throwable> chain = new ArrayList<>();
        chain.add(failure);
        final StringBuilder messages = new StringBuilder(message);

        for(Throwable cause = failure.getCause(); cause != null && !chain.contains(cause); cause = cause.getCause()) {
            chain.add(cause);
            messages.append(lineSeparator)
                    .append("  Caused by: ")
                    .append(cause);
        }

        return messages.toString();
    }

    /**
     * Runs the command for the installation of core.main's jar.
     *
     * @param arguments The command line: a switch of {@link #SWITCHES}, optionally followed by
     *   {@value #BIBTEX} or by {@value #RELEASE_FILES} and a folder.
     * @param out Receives the output.
     * @return The exit code: 0 on success, 1 for wrong arguments or a failure.
     */
    public static int run(final List<String> arguments, final PrintStream out) {
        final List<Path> jars = InstalledJars.moduleJars();

        return run(arguments, out, jars, InstalledJars::coreFolder);
    }

    /**
     * Runs the command for an installation. A failure is printed with the messages of its causes.
     *
     * @param arguments The command line, as for {@link #run(List, PrintStream)}.
     * @param out Receives the output.
     * @param jars The jars of the installation.
     * @param coreFolder Gives the folder of core.main's jar, {@code modules/} of the installation,
     *   once the arguments are valid. It throws an {@link IllegalStateException} if the folder
     *   cannot be found.
     * @return The exit code: 0 on success, 1 for wrong arguments or a failure, e.g. a language
     *   server or a Node.js whose files are incomplete or a folder for the release files that is no
     *   path.
     */
    static int run(final List<String> arguments,
                   final PrintStream out,
                   final List<Path> jars,
                   final Supplier<Path> coreFolder) {
        final List<String> options = arguments.subList(1, arguments.size());
        final boolean listsCredits = options.isEmpty();
        final boolean printsBibTeX = options.equals(List.of(BIBTEX));
        final boolean writesReleaseFiles = options.size() == 2 && options.get(0).equals(RELEASE_FILES);

        if(!listsCredits && !printsBibTeX && !writesReleaseFiles) {
            out.println("Usage: " + arguments.get(0) + " [" + BIBTEX + " | " + RELEASE_FILES + " <folder>]");

            return 1;
        }

        final String failure = writesReleaseFiles ? "Cannot write the release files to " + options.get(1)
                                                  : "Cannot collect the credits";
        try {
            final Path modulesFolder = coreFolder.get();
            final InstalledCredits credits = CreditsCollector.collect(jars, modulesFolder);

            if(printsBibTeX) {
                CreditsPrinter.printBibTeX(out, credits);
            } else if(writesReleaseFiles) {
                final Path folder = Path.of(options.get(1));
                ReleaseFiles.write(credits, folder);
            } else {
                final Path installation = modulesFolder.getParent();
                final List<SbomComponent> serverPackages = LanguageServerPackages.read(installation);
                final List<SbomComponent> node = ReleaseNode.read(installation)
                                                            .stream()
                                                            .toList();
                CreditsPrinter.printCredits(out, credits, serverPackages, node);
            }

            return 0;
        } catch(final IOException | IllegalStateException | InvalidPathException e) {
            final String messages = messagesOf(e);
            out.println(failure + ": " + messages);

            return 1;
        }
    }
}
