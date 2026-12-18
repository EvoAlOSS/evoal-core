package de.evoal.surrogate.main.pipeline;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import de.evoal.core.api.validation.constraints.ConstraintCheckerComponent;

/**
 * The checker of {@code @InvertibleOnOutputs} (on {@code 'preparation-step'}): a preparation step
 *   that is not an {@code 'invertible-preparation-step'} must not name an output feature of the
 *   learning task of its MLL module, because its effect on the output cannot be undone after
 *   the prediction. {@code evoal-lang} checks this before the run. The checker checks nothing
 *   itself, so that a component that checks values of a run rejects the annotation at its start
 *   (see {@link de.evoal.core.api.validation.constraints.ConstraintCheckers#forRuntime}).
 */
@Dependent
@Named("de.evoal.surrogate.pipeline.InvertibleOnOutputs")
public class InvertibleOnOutputsChecker implements ConstraintCheckerComponent {
}
