package de.evoal.core.api.board;

import de.evoal.core.api.cdi.Commandline;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Named;

@ApplicationScoped
@Named("core-entries")
public class CoreBlackboardEntries implements BlackboardEntries {
    /**
     * The overrides that the entry point of the application applied to its configuration file, the list of their texts
     *   in their order, missing if it applied none. {@link de.evoal.core.api.languages.ModuleLoaderBase} binds it when
     *   it loaded a file with overrides. The provenance of the run and the memory model record these overrides
     *   ({@link de.evoal.core.api.provenance.RecordedOverrides}), not those of {@value #OVERRIDES}.
     */
    public static final String APPLIED_OVERRIDES = "core:applied-overrides";

    /**
     * The logging level, one of {@link Blackboard#LOGGING_LEVELS} in any case ({@link Blackboard#loggingLevelOf}).
     */
    @Commandline(main = "",  name = "core:logging", doc = "The logging level: " + Blackboard.LOGGING_LEVEL_NAMES)
    public static final String LOGGING_LEVEL = "core:logging";

    /**
     * Name of the main to run.
     */
    public static final String MAIN = "core:main";

    /**
     * Overrides of values of the configuration file of the application, applied in their order before the file is
     *   checked, e.g. {@code /algorithm/'size-of-population' := 40}. The value is the list of the texts (see
     *   {@link de.evoal.core.api.languages.Overrides}). An application without a configuration file stops if it is
     *   given ({@link de.evoal.core.api.languages.Overrides#rejectIfGiven}).
     */
    @Commandline(main = "", name = "core:override", repeatable = true,
                 doc = """
                       Changes a value of the configuration file of the application before it is checked, e.g.
                       "/algorithm/'size-of-population' := 40". <path> := <expression> sets a value, <path> += <expression>
                       appends one element to an array, <path> -= <filters> removes one element, e.g. "-= [2]". The
                       overrides apply in their order, to the file of the application only, not to the files that it
                       imports. An application without a configuration file rejects it.""")
    public static final String OVERRIDES = "core:override";

    @Commandline(main="", name="core:search-path", doc="Additional search path entries for DSL lookup.")
    public static final String SEARCH_PATH = "core:search-path";

    /**
     * Seed for all random numbers. Without a seed, a random seed is chosen and logged.
     */
    @Commandline(main="", name="core:seed", doc="Seed for all random numbers (a long value). Without a seed, a random seed is chosen and logged.")
    public static final String SEED = "core:seed";

    /**
     * Number of threads that evaluate candidates or run other parallel work, such as the Kennard-Stone split. The
     *   results do not depend on it.
     */
    @Commandline(main="", name="core:evaluation-threads", doc="Number of threads that evaluate candidates or run other parallel work, such as the Kennard-Stone split (default: number of processors). The results do not depend on it.")
    public static final String EVALUATION_THREADS = "core:evaluation-threads";
}
