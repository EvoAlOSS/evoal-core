/**
 * The step model of the optimisation algorithms.
 * <p>
 * An algorithm is a {@link de.evoal.optimisation.api.steps.Template}: the steps of the
 *   initialisation and the steps of one iteration. The steps work on a
 *   {@link de.evoal.optimisation.api.steps.SearchState}. The kinds of steps are
 *   {@link de.evoal.optimisation.api.steps.Initialization},
 *   {@link de.evoal.optimisation.api.steps.Selection},
 *   {@link de.evoal.optimisation.api.steps.Adaption},
 *   {@link de.evoal.optimisation.api.steps.FitnessCalculation},
 *   {@link de.evoal.optimisation.api.steps.Acceptance},
 *   {@link de.evoal.optimisation.api.steps.ParameterAdjustment} and
 *   {@link de.evoal.optimisation.api.steps.Check}. The loop over the iterations
 *   with its termination criterion and the increment of the iteration number are not steps:
 *   the run kernel ({@link de.evoal.optimisation.api.run.OptimisationRun}) executes them.
 * <p>
 * The templates are written in Java for now. They are designed to map one-to-one to DL
 *   types later, when the step structure becomes configurable in OL.
 */
package de.evoal.optimisation.api.steps;
