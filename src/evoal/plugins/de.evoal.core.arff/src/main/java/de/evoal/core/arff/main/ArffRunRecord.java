package de.evoal.core.arff.main;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import lombok.extern.slf4j.Slf4j;

import de.evoal.core.api.literature.CitationList;
import de.evoal.core.api.literature.ConfigurationLiterature;
import de.evoal.core.api.provenance.RunRecord;
import de.evoal.languages.v202704.base.definitions.Definition;

/**
 * The provenance of a run of an ARFF application. The record of the run goes to
 *   {@code provenance/<output file name>} in the execution folder, so that several conversions
 *   of one data set keep their own records. A later run with the same output file name replaces
 *   the record, as for the other applications.
 */
@Slf4j
final class ArffRunRecord {
    private ArffRunRecord() {
    }

    /**
     * Names the folder of the record and writes the literature of the run into it, the citations
     *   of core and of this module with its library Weka.
     *
     * @param executionFolder The folder the application runs in.
     * @param output The file the application writes.
     * @return The folder of the record.
     */
    static Path start(final Path executionFolder, final File output) {
        final Path records = executionFolder.resolve(RunRecord.FOLDER);
        final String name = output.getName();
        final Path folder = records.resolve(name);
        RunRecord.current().setFolder(folder);

        final List<Definition> noDefinitions = List.of();
        final CitationList citations = ConfigurationLiterature.citationsOf(noDefinitions);
        citations.addModuleOf(ArffRunRecord.class);

        try {
            citations.write(folder);
        } catch(final IOException e) {
            log.warn("Failed to write the literature of the run to '{}'.", folder, e);
        }

        return folder;
    }
}
