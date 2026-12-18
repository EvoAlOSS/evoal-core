package de.evoal.core.main.validation.constraints;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

/**
 * The checker of {@code @Requires}: the path of {@code selection} selects at least one object of
 *   the configuration tree, which {@code evoal-lang} checks before the run (see
 *   {@link SelectionChecker}).
 */
@Dependent
@Named("de.evoal.core.constraints.Requires")
public class RequiresChecker extends SelectionChecker {
}
