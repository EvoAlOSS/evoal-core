package de.evoal.core.main.validation.constraints;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import de.evoal.core.api.validation.constraints.ConstraintCheckerComponent;

/**
 * The checker of {@code @FitsRepresentation}: a value fits the representation of its data, which
 *   {@code evoal-lang} checks before the run. A value of a run has no data descriptions, so the
 *   checker checks nothing itself:
 *   {@link de.evoal.core.api.validation.constraints.ConstraintCheckers#forRuntime} finds it and
 *   rejects the annotation at the start of a component that checks values of a run, e.g. the
 *   pipeline step {@code 'constraint-validation'}, instead of leaving it out.
 */
@Dependent
@Named("de.evoal.core.constraints.FitsRepresentation")
public class FitsRepresentationChecker implements ConstraintCheckerComponent {
}
