package de.evoal.optimisation.main.stopping;

import java.io.File;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.core.api.reproducibility.ReproducibilityProtocol;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.models.v202704.optimisation.execution.TerminationCriterion;
import de.evoal.models.v202704.optimisation.execution.impl.TerminationCriterionImpl;
import de.evoal.models.v202704.optimisation.memory.Iteration;

/**
 * Stops the run as soon as the file {@code 'file'} exists (DL type {@code 'file-check'}),
 *   e.g., to end a long search by hand. Since the result then depends on something outside
 *   the run, the criterion reports a note to the {@link ReproducibilityProtocol}.
 */
@Dependent
@Named("de.evoal.optimisation.core.file-check")
public class CheckFileForExistenceCriterion extends TerminationCriterionImpl {
    @Inject
    private AttributeEvaluator evaluator;

    private File file;

    @Inject
    private ReproducibilityProtocol reproducibility;

    @Override
    public TerminationCriterion init(final EObject configuration) throws InitializationException {
        final String filename = evaluator.attributeToString(configuration, "file");
        file = new File(filename);

        reproducibility.report("file-check", "checks whether the file '" + filename
                                             + "' exists, so the result depends on something outside the run");

        return this;
    }

    @Override
    public boolean shouldTerminate(final Iteration iteration) {
        return file.exists();
    }
}
