package de.evoal.core.main.validation.constraints;

import de.evoal.core.api.validation.constraints.ConstraintCheckerComponent;

/**
 * Base class of the checkers of {@code @Requires} and {@code @Excludes}. Their path of
 *   {@code selection} selects objects of the configuration tree, which {@code evoal-lang} checks
 *   before the run. A value of a run has no such tree, so the checkers check nothing themselves:
 *   {@link de.evoal.core.api.validation.constraints.ConstraintCheckers#forRuntime} finds them and
 *   rejects the annotation at the start of a component that checks values of a run, e.g. the
 *   pipeline step {@code 'constraint-validation'}, instead of leaving it out.
 */
abstract class SelectionChecker implements ConstraintCheckerComponent {
}
