package de.evoal.core.main;

import java.util.List;
import java.util.Optional;

/**
 * A command of the launcher, e.g. {@code evoal run <file>} ({@link LauncherArguments}).
 *
 * @param name The name of the command, the first argument of EvoAl.
 * @param arguments The names of the arguments of the command in their order, e.g. {@code <file>}.
 * @param inputs The arguments that name a file that the run reads, which has to exist.
 * @param applications The applications that the command can start. The extension of the first argument and the
 *   options select one of them ({@link LauncherApplication#extension()},
 *   {@link LauncherApplication#selectingOption()}).
 * @param summary What the command does, for the help.
 */
record LauncherCommand(String name,
                       List<String> arguments,
                       List<String> inputs,
                       List<LauncherApplication> applications,
                       String summary) {
    /**
     * {@code evoal arff-to-ddl}: extracts the data definition of an ARFF file.
     */
    static final LauncherCommand ARFF_TO_DDL =
            new LauncherCommand("arff-to-ddl", List.of("<input.arff>", "<output.ddl>"), List.of("<input.arff>"),
                                List.of(LauncherApplication.EXTRACTION),
                                "Writes the data definition (DDL) of the ARFF file.");

    /**
     * {@code evoal convert-arff}: converts an ARFF file into a data file.
     */
    static final LauncherCommand CONVERT_ARFF =
            new LauncherCommand("convert-arff", List.of("<input.arff>", "<specification.ddl>", "<output>"),
                                List.of("<input.arff>", "<specification.ddl>"),
                                List.of(LauncherApplication.CONVERSION),
                                "Converts the ARFF file with the data definition of the DDL file into a JSON, CSV or "
                                + "ARFF file, by the extension of <output>.");

    /**
     * {@code evoal run}: runs a file by its extension.
     */
    static final LauncherCommand RUN =
            new LauncherCommand("run", List.of("<file>"), List.of("<file>"), LauncherApplication.RUNS,
                                "Runs the file. Its extension selects the application.");

    /**
     * Every command of the launcher.
     */
    static final List<LauncherCommand> ALL = List.of(RUN, CONVERT_ARFF, ARFF_TO_DDL);

    /**
     * @return The command of the name, empty if the launcher has none.
     */
    static Optional<LauncherCommand> named(final String name) {
        return ALL.stream()
                  .filter(command -> command.name().equals(name))
                  .findFirst();
    }

    /**
     * @return The usage line, e.g. {@code evoal run <file> [options] [-- <-B arguments>]}.
     */
    String usage() {
        final String names = String.join(" ", arguments);

        return "evoal " + name + " " + names + " [options] [-- <-B arguments>]";
    }
}
