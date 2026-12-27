package de.evoal.core.arff.main;

import java.io.File;
import java.nio.file.Path;
import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EClass;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.cdi.Application;
import de.evoal.core.api.cdi.BlackboardValue;
import de.evoal.core.api.cdi.MainClass;
import de.evoal.core.api.dynamic.EClassProvider;
import de.evoal.core.api.ecore.io.EObjectIOFactory;
import de.evoal.core.api.ecore.io.EObjectReader;
import de.evoal.core.api.ecore.io.EObjectWriter;
import de.evoal.core.api.languages.DataDescriptionModuleLoader;
import de.evoal.core.api.languages.Overrides;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.core.arff.cdi.ArffBlackboardEntries;

/**
 * Converts the data of an ARFF file that a DDL file describes into a JSON, CSV or ARFF file.
 *   The extension of the output file selects its format. A missing value stays missing.
 * <p>
 * The DDL file is loaded and validated with its imports, an error of the validation ends the
 *   run with exit code 3. The record of the run goes to {@code provenance/<output file name>}.
 */
@Slf4j
@ApplicationScoped
@Application(
        name = ConvertArff.NAME,
        documentation = """
Converts the data of an ARFF file (arff:input) that a DDL file (arff:ddl-specification)
describes into a JSON, CSV or ARFF file (arff:output). The extension of the output file
selects its format. A missing value stays missing.
"""
)
public class ConvertArff implements MainClass {
    /**
     * The name of the application, the value of {@code -Bcore:main}.
     */
    public static final String NAME = "convert-arff";

    @Inject
    @BlackboardValue(ArffBlackboardEntries.ARFF_INPUT)
    private File arffFile;

    @Inject
    private Blackboard board;

    @Inject
    @BlackboardValue(ArffBlackboardEntries.DDL_SPECIFICATION)
    private File ddlFile;

    @Inject
    private EClassProvider dynamicEClassProvider;

    @Inject
    private DataDescriptionModuleLoader loader;

    @Inject
    @BlackboardValue(ArffBlackboardEntries.OUTPUT_FILE)
    private File outputFile;

    /**
     * Reads every row of the input and writes it to the output, in the formats of their
     *   extensions.
     *
     * @param input The data file to read.
     * @param space The features to convert.
     * @param output The data file to write.
     * @throws Exception if a file cannot be read or written.
     */
    static void convert(final File input, final Space space, final File output) throws Exception {
        try(final EObjectReader reader = EObjectIOFactory.reader(input, space);
            final EObjectWriter writer = EObjectIOFactory.writer(output, space)) {
            while(reader.hasNext()) {
                final TypedEObject row = reader.next();
                writer.add(row);
            }
        }
    }

    /**
     * Converts the file.
     *
     * @throws IllegalStateException if the conversion fails, so the application ends with an
     *   error code. An error in the DDL file ends it with exit code 3.
     */
    @Override
    public void run() {
        final Path executionFolder = Path.of("");
        ArffRunRecord.start(executionFolder, outputFile);

        // outside the try, so that the exit code 3 of an invalid DDL file is kept
        final String ddlPath = ddlFile.getPath();
        final List<String> overrides = Overrides.of(board);
        final DataDescriptionModule model = loader.load(ddlPath, overrides);
        final EClass eClass = dynamicEClassProvider.eClassFor(model);
        final Space space = new Space(eClass);

        try {
            convert(arffFile, space, outputFile);
        } catch(final Exception e) {
            throw new IllegalStateException("Failed to convert " + arffFile + " to " + outputFile + ".", e);
        }
    }
}
