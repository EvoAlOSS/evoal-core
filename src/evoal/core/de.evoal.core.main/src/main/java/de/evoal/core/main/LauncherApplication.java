package de.evoal.core.main;

import java.util.List;

/**
 * An application that a command of the launcher starts ({@link LauncherCommand}). core.main does not depend on the
 *   plugins, so the names of the applications and their keys are strings here. A test of the release compares them
 *   with the {@link de.evoal.core.api.cdi.Application} and {@link de.evoal.core.api.cdi.Commandline} declarations of
 *   the installation.
 *
 * @param name The name of the application ({@code -Bcore:main}).
 * @param plugin The plugin that installs the application, e.g. {@code optimisation.api}.
 * @param kind What a run of the application is, for the help and the messages, e.g. {@code "a search"}.
 * @param extension The extension of the file that {@code evoal run} starts with the application, e.g. {@code .ol},
 *   {@code null} for an application of a command with its own name.
 * @param selectingOption The option that selects the application instead of the one without it for the same
 *   extension, e.g. {@code --runs}, {@code null} if the extension alone selects it.
 * @param argumentKeys The keys that receive the arguments of the command, in their order.
 */
record LauncherApplication(String name,
                           String plugin,
                           String kind,
                           String extension,
                           String selectingOption,
                           List<String> argumentKeys) {
    /**
     * The conversion of an ARFF file into a data file ({@code evoal convert-arff}).
     */
    static final LauncherApplication CONVERSION =
            new LauncherApplication("convert-arff", "core.arff", "a conversion of an ARFF file", null, null,
                                    List.of("arff:input", "arff:ddl-specification", "arff:output"));

    /**
     * The evaluation of a search, which runs it several times ({@code evoal run <file>.ol --runs <n>}).
     */
    static final LauncherApplication EVALUATION =
            new LauncherApplication("heuristic-search-evaluation", "optimisation.api", "an evaluation", ".ol",
                                    "--runs", List.of("optimisation:optimisation-configuration-file"));

    /**
     * The extraction of a DDL file from an ARFF file ({@code evoal arff-to-ddl}).
     */
    static final LauncherApplication EXTRACTION =
            new LauncherApplication("extract-data-definition-from-arff", "core.arff",
                                    "an extraction of a DDL file from an ARFF file", null, null,
                                    List.of("arff:input", "arff:output"));

    /**
     * The pipelines of a generator file ({@code evoal run <file>.generator}).
     */
    static final LauncherApplication PIPELINE =
            new LauncherApplication("de.evoal.pipeline.pipeline-runner", "generator.main", "a pipeline", ".generator",
                                    null, List.of("pipeline:configuration-file"));

    /**
     * A heuristic search ({@code evoal run <file>.ol}).
     */
    static final LauncherApplication SEARCH =
            new LauncherApplication("heuristic-search", "optimisation.api", "a search", ".ol", null,
                                    List.of("optimisation:optimisation-configuration-file"));

    /**
     * The training of a surrogate ({@code evoal run <file>.mll}).
     */
    static final LauncherApplication TRAINING =
            new LauncherApplication("surrogate-training", "surrogate.api", "a training", ".mll", null,
                                    List.of("surrogate:configuration-file"));

    /**
     * Every application that the launcher starts.
     */
    static final List<LauncherApplication> ALL = List.of(SEARCH, EVALUATION, TRAINING, PIPELINE, CONVERSION,
                                                         EXTRACTION);

    /**
     * The applications of {@code evoal run}.
     */
    static final List<LauncherApplication> RUNS = List.of(SEARCH, EVALUATION, TRAINING, PIPELINE);

    /**
     * @return The kind of the run with the name of the application, e.g. {@code a search (heuristic-search)}.
     */
    String description() {
        return kind + " (" + name + ")";
    }
}
