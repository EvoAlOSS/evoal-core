package de.evoal.pipeline.api.board;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Named;

import de.evoal.core.api.board.BlackboardEntries;
import de.evoal.core.api.cdi.Commandline;

import de.evoal.pipeline.impl.PipelineRunner;

/**
 * The blackboard entries of the pipelines: the generator file of a run and the DDL modules it imports.
 */
@ApplicationScoped
@Named("de.evoal.pipeline.blackboard-entries")
public class PipelineBlackboardEntries implements BlackboardEntries {
    /**
     * The DDL modules that the generator or the MLL module of the run imports (a list of
     *   {@code DataDescriptionModule}, set when the configuration is loaded). The models of a memory model
     *   refer to their data by name. The entry of a search
     *   ({@code OptimisationBlackboardEntries.IMPORTED_DATA_MODULES}) is another one, since its modules
     *   also add their constraints to the problem, and a pipeline has only those of the data that it reads.
     */
    public static final String IMPORTED_DATA_MODULES = "pipeline:imported-data-modules";

    /**
     * Configuration file for the data generator.
     */
    @Commandline(main = PipelineRunner.NAME, name = "pipeline:configuration-file",
                 doc = "The generator file whose pipelines and write statements are run, e.g., "
                       + "training-data.generator.")
    public static final String PIPELINE_CONFIGURATION_FILE = "pipeline:configuration-file";
}
