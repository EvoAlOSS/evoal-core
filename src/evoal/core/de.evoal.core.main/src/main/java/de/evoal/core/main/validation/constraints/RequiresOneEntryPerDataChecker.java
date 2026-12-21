package de.evoal.core.main.validation.constraints;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

/**
 * The checker of {@code @RequiresOneEntryPerData}: a list has exactly one entry for each data that
 *   the path of {@code features} selects and no other entry, which {@code evoal-lang} checks before
 *   the run (see {@link FeatureRequirementChecker}).
 */
@Dependent
@Named("de.evoal.core.constraints.RequiresOneEntryPerData")
public class RequiresOneEntryPerDataChecker extends FeatureRequirementChecker {
}
