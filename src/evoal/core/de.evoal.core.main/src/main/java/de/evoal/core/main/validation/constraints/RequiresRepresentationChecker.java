package de.evoal.core.main.validation.constraints;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

/**
 * The checker of {@code @RequiresRepresentation}: every data that the path of {@code features} selects
 *   has one of the {@code representations}, which {@code evoal-lang} checks before the run (see
 *   {@link FeatureRequirementChecker}).
 */
@Dependent
@Named("de.evoal.core.constraints.RequiresRepresentation")
public class RequiresRepresentationChecker extends FeatureRequirementChecker {
}
