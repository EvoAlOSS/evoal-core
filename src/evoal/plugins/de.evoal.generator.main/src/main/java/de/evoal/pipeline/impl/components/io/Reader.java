package de.evoal.pipeline.impl.components.io;

import java.io.File;
import java.util.Iterator;
import java.util.List;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.ecore.stream.FileBasedEObjectStreamSupplier;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.pipeline.api.model.PipelineComponentImpl;
import de.evoal.pipeline.api.model.RowSource;
import de.evoal.pipeline.api.model.StructuredData;

/**
 * Reads the rows of a file (DL type {@code reader}, see {@link RowSource}).
 */
@Slf4j
@Dependent
@Named("de.evoal.pipeline.io.reader")
public class Reader extends RowSource {
    @Inject
    private AttributeHelper helper;

    /**
     * Creates a step that is configured by {@link #init(EObject)}.
     */
    public Reader() {
    }

    /**
     * Creates a configured step, e.g., for tests.
     */
    Reader(final String filename, final List<TypedEObject> rows) {
        setRows("file '" + filename + "'", rows.iterator());
    }

    /**
     * @throws InitializationException if the step writes structured data or the file name uses an unknown
     *   variable.
     */
    @Override
    public PipelineComponentImpl init(final EObject configuration) throws InitializationException {
        super.init(configuration);

        final Space space = getWrites();
        final List<String> models = StructuredData.namesIn(space);
        if(!models.isEmpty()) {
            final String message = StructuredData.messageFor("'reader' cannot read", models,
                                                             "Remove it from the 'writes' of the step. The step "
                                                             + "'memory-model-reader' reads the models of a "
                                                             + "finished run.");
            throw new InitializationException(message);
        }

        final String configuredName = helper.lookup(configuration, "filename");
        final String filename = resolveFileName(configuredName);
        final File file = new File(filename);

        final File absolute = file.getAbsoluteFile();
        log.info("Reading data from {}", absolute);

        final Iterator<TypedEObject> rows = new FileBasedEObjectStreamSupplier(file, space)
                .get()
                .iterator();
        setRows("file '" + filename + "'", rows);

        return this;
    }
}
