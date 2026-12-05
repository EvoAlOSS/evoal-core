package de.evoal.core.arff.cdi;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Named;

import de.evoal.core.api.board.BlackboardEntries;
import de.evoal.core.api.cdi.Commandline;

import de.evoal.core.arff.main.ConvertArff;
import de.evoal.core.arff.main.ExtractDataDefinition;

/**
 * The command-line parameters of the ARFF applications.
 */
@ApplicationScoped
@Named("arff-entries")
public class ArffBlackboardEntries implements BlackboardEntries {
    /**
     * The ARFF file to read.
     */
    @Commandline(main = {ConvertArff.NAME, ExtractDataDefinition.NAME}, name = "arff:input",
                 doc = "The ARFF file to read.")
    public static final String ARFF_INPUT = "arff:input";

    /**
     * The DDL file that describes the data to convert.
     */
    @Commandline(main = ConvertArff.NAME, name = "arff:ddl-specification",
                 doc = "The DDL file that describes the data to convert.")
    public static final String DDL_SPECIFICATION = "arff:ddl-specification";

    /**
     * The file to write: the JSON, CSV or ARFF file of a conversion, the DDL file of an
     *   extraction.
     */
    @Commandline(main = {ConvertArff.NAME, ExtractDataDefinition.NAME}, name = "arff:output",
                 doc = "The file to write: the JSON, CSV or ARFF file of a conversion (by its extension), the DDL file"
                       + " of an extraction.")
    public static final String OUTPUT_FILE = "arff:output";

    private ArffBlackboardEntries() {
    }
}
