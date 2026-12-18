package de.evoal.core.main.validation.constraints;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

/**
 * The checker of {@code @RequiresBoundaries}: every data that the path of {@code features} selects
 *   has the required lower and upper boundaries, which {@code evoal-lang} checks before the run (see
 *   {@link FeatureRequirementChecker}).
 */
@Dependent
@Named("de.evoal.core.constraints.RequiresBoundaries")
public class RequiresBoundariesChecker extends FeatureRequirementChecker {
}
