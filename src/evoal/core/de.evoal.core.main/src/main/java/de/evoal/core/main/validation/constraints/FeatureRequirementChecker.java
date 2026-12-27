package de.evoal.core.main.validation.constraints;

import de.evoal.core.api.validation.constraints.ConstraintCheckerComponent;

/**
 * Base class of the checkers of the {@code FeatureRequirement}s ({@code @RequiresScale},
 *   {@code @RequiresRepresentation}, {@code @RequiresBoundaries}, {@code @RequiresProperInterval},
 *   {@code @RequiresOneEntryPerData}). Their path of {@code features} selects data descriptions of
 *   the configuration, which {@code evoal-lang} checks before the run. A value of a run has no data
 *   descriptions, so the checkers check nothing themselves:
 *   {@link de.evoal.core.api.validation.constraints.ConstraintCheckers#forRuntime} finds them and
 *   rejects the annotation at the start of a component that checks values of a run, e.g. the
 *   pipeline step {@code 'constraint-validation'}, instead of leaving it out.
 */
abstract class FeatureRequirementChecker implements ConstraintCheckerComponent {
}
