package de.evoal.core.api.validation.constraints;

import de.evoal.models.core.cdi.EvoalComponent;

/**
 * The checker of one DL constraint annotation, e.g. {@code @LowerBoundary { boundary := 0.0; }}.
 *   The checker of an annotation type is the component named by the fully-qualified name of
 *   the type (e.g. {@code de.evoal.core.constraints.LowerBoundary}). It is configured with the
 *   annotation, converted like any other DL instance.
 *
 * <p>A checker has one or both roles, and {@link ConstraintCheckers} creates it for one of them:</p>
 * <ul>
 *   <li>{@link ConfigurationChecker}: checks the parsed configuration when it is loaded, before
 *     the run starts.</li>
 *   <li>{@link RuntimeChecker}: checks values that exist only during a run, e.g. the rows of
 *     the pipeline step {@code 'constraint-validation'}.</li>
 * </ul>
 * The common interface lets a class implement both roles, which {@link EvoalComponent} with two
 *   different type arguments would not allow.
 */
public interface ConstraintCheckerComponent extends EvoalComponent<ConstraintCheckerComponent> {
}
