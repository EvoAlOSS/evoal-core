package de.evoal.core.api.validation.constraints;

import de.evoal.models.core.cdi.EvoalComponent;

/**
 * The checker of one DL constraint annotation, e.g. {@code @LowerBoundary { boundary := 0.0; }}.
 *   The checker of an annotation type is the component named by the fully-qualified name of
 *   the type (e.g. {@code de.evoal.core.constraints.LowerBoundary}). It is configured with the
 *   annotation, converted like any other DL instance.
 *
 * <p>A checker that checks values of a run, e.g. the rows of the pipeline step
 *   {@code 'constraint-validation'}, is a {@link RuntimeChecker}, which {@link ConstraintCheckers}
 *   creates. {@code evoal-lang} checks the configuration before the run. A checker without the
 *   role of a {@link RuntimeChecker} marks an annotation that only {@code evoal-lang} checks, e.g.
 *   {@code @Requires}, so that a component that checks values of a run rejects it at its start.</p>
 */
public interface ConstraintCheckerComponent extends EvoalComponent<ConstraintCheckerComponent> {
}
