package de.evoal.core.main.validation.constraints;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

/**
 * The checker of {@code @Excludes}: the path of {@code selection} selects nothing in the
 *   configuration tree, which {@code evoal-lang} checks before the run (see
 *   {@link SelectionChecker}).
 */
@Dependent
@Named("de.evoal.core.constraints.Excludes")
public class ExcludesChecker extends SelectionChecker {
}
