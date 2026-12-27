package de.evoal.core.main.validation.constraints;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

/**
 * The checker of {@code @RequiresProperInterval}: every data that the path of {@code features}
 *   selects has more than one value, which {@code evoal-lang} checks before the run (see
 *   {@link FeatureRequirementChecker}).
 */
@Dependent
@Named("de.evoal.core.constraints.RequiresProperInterval")
public class RequiresProperIntervalChecker extends FeatureRequirementChecker {
}
