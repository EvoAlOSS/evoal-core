package de.evoal.core.main.validation.constraints;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

/**
 * The checker of {@code @RequiresScale}: every data that the path of {@code features} selects
 *   has at least the {@code minimum} scale, which {@code evoal-lang} checks before the run (see
 *   {@link FeatureRequirementChecker}).
 */
@Dependent
@Named("de.evoal.core.constraints.RequiresScale")
public class RequiresScaleChecker extends FeatureRequirementChecker {
}
