package de.evoal.surrogate.main.pipeline;

import java.util.List;
import java.util.stream.Stream;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import lombok.NonNull;

import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.interpreter.InterpreterState;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.surrogate.api.training.TrainingTaskHelper;

/**
 * Source of the testing use case: streams the files {@code 'testing-files'} with the features
 *   {@code 'input-features'} and {@code 'output-features'}.
 */
@Dependent
@Named("de.evoal.surrogate.pipeline.test-data-loader")
public class TestDataLoaderComponent extends DataLoaderComponent {
    public TestDataLoaderComponent() {
        super("test-data-loader", "testing-files");
    }

    @Override
    protected Stream<@NonNull TypedEObject> load(final TrainingTaskHelper helper, final InterpreterState context,
                                                 final List<String> files, final List<EStructuralFeature> features) {
        return helper.loadTestData(context, files, features);
    }
}
