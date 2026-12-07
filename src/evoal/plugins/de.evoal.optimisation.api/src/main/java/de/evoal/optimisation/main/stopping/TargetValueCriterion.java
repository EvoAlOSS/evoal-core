package de.evoal.optimisation.main.stopping;

import java.util.Map;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.extern.slf4j.Slf4j;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.models.v202704.optimisation.execution.TerminationCriterion;
import de.evoal.models.v202704.optimisation.execution.impl.TerminationCriterionImpl;
import de.evoal.models.v202704.optimisation.memory.IndividualRecord;
import de.evoal.models.v202704.optimisation.memory.Iteration;

import de.evoal.optimisation.api.constraints.ViolationRecord;
import de.evoal.optimisation.api.fitness.DirectionStep;
import de.evoal.optimisation.api.fitness.Goal;
import de.evoal.optimisation.api.fitness.Goals;
import de.evoal.optimisation.api.model.IndividualStoppingCriterion;

/**
 * Judges whether an individual reaches a target value of an objective, and stops as soon as
 *   the best individual so far ({@link Iteration#getBestSoFar()}) reaches it. The objective
 *   value of the individual and the target are both converted into the canonical direction
 *   with the goal of the objective ({@link DirectionStep#toCanonical}), so the criterion needs
 *   no direction logic of its own and the target stays in the units of the objective,
 *   whatever steps the fitness pipeline has.
 * <p>
 * An individual reaches the target if it is feasible (no degree of violation above 0) and its
 *   canonical value is strictly below the canonical target, as in the COCO benchmarks, where
 *   the runtime ends when the best feasible value "drops below the target". The run stops if
 *   the best individual so far reaches the target ({@link #shouldTerminate(Iteration)}), the
 *   statistics writer {@code 'stopping-criteria-per-individual'} applies the same check to
 *   every member of an iteration ({@link #isSatisfied(Iteration, IndividualRecord)}).
 */
@Dependent
@Named("de.evoal.optimisation.core.target-value")
@Slf4j
public class TargetValueCriterion extends TerminationCriterionImpl implements IndividualStoppingCriterion {
    /**
     * The target in the canonical direction.
     */
    private double canonicalTarget;

    @Inject
    private AttributeEvaluator evaluator;

    /**
     * The goal of the objective.
     */
    private Goal goal;

    /**
     * The goals of the current problem, with the current target point of an evaluation.
     */
    @Inject
    private Goals goals;

    @Inject
    private AttributeHelper helper;

    /**
     * The target in the units of the objective, for the log.
     */
    private double target;

    /**
     * @return The goal of the objective.
     * @throws InitializationException if the problem has no goal for the objective.
     */
    private Goal goalOf(final String objective) throws InitializationException {
        final String message = "The stopping criterion 'target-value' refers to '" + objective
                               + "', but the problem has no goal for it.";

        return goals.goals()
                    .stream()
                    .filter(candidate -> candidate.name().equals(objective))
                    .findFirst()
                    .orElseThrow(() -> new InitializationException(message));
    }

    /**
     * @throws InitializationException if the problem has no goal for the objective.
     */
    @Override
    public TerminationCriterion init(final EObject configuration) throws InitializationException {
        final EStructuralFeature objective = helper.lookup(configuration, "objective");
        final String objectiveName = objective.getName();

        target = evaluator.attributeToDouble(configuration, "target");
        goal = goalOf(objectiveName);
        canonicalTarget = DirectionStep.toCanonical(goal, target);

        return this;
    }

    /**
     * @return Whether no degree of violation of the individual is above 0.
     */
    private static boolean isFeasible(final IndividualRecord individual) {
        for(final Map.Entry<String, Object> property : individual.getProperties()) {
            final String name = property.getKey();
            final boolean isViolation = name.startsWith(ViolationRecord.PROPERTY_PREFIX);

            if(isViolation && ((Number) property.getValue()).doubleValue() > 0.0) {
                return false;
            }
        }

        return true;
    }

    /**
     * @return Whether the individual reaches the target, see {@link #reachesTarget}.
     */
    @Override
    public boolean isSatisfied(final Iteration iteration, final IndividualRecord individual) {
        return reachesTarget(individual);
    }

    /**
     * @return Whether the individual is feasible and its canonical value is strictly below the
     *   canonical target.
     */
    private boolean reachesTarget(final IndividualRecord individual) {
        if(!isFeasible(individual)) {
            return false;
        }

        final double value = valueOf(individual);
        final double canonicalValue = DirectionStep.toCanonical(goal, value);

        return canonicalValue < canonicalTarget;
    }

    /**
     * @return Whether the best individual so far reaches the target, {@code false} if the
     *   iteration has no best individual so far.
     */
    @Override
    public boolean shouldTerminate(final Iteration iteration) {
        final IndividualRecord best = iteration.getBestSoFar();
        if(best == null) {
            return false;
        }

        final int bestId = best.getId();
        if(!isFeasible(best)) {
            log.debug("Check termination: the best individual {} is infeasible.", bestId);
        } else {
            final double value = valueOf(best);
            final String objectiveName = goal.name();

            log.debug("Check termination: {} of the best individual {} is {}, target {}.",
                      objectiveName, bestId, value, target);
        }

        return reachesTarget(best);
    }

    /**
     * @return The value of the objective of the individual.
     */
    private double valueOf(final IndividualRecord individual) {
        final TypedEObject output = individual.getOutput();
        final EStructuralFeature objective = goal.objective();

        return output.eGetAsDouble(objective);
    }
}
