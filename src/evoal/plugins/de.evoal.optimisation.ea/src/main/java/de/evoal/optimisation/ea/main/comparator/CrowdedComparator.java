package de.evoal.optimisation.ea.main.comparator;

import java.util.List;
import java.util.Optional;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.optimisation.api.board.OptimisationBlackboardEntries;
import de.evoal.optimisation.api.constraints.ViolationRecord;
import de.evoal.optimisation.api.fitness.Fitness;
import de.evoal.optimisation.api.fitness.FitnessComponent;
import de.evoal.optimisation.api.fitness.Goal;
import de.evoal.optimisation.api.model.OptimisationValueComparator;
import de.evoal.optimisation.ea.main.selection.Nsga2Selection;

/**
 * The comparator of NSGA-II (DL type {@code 'crowded-comparator'}). The value of a candidate
 *   is its canonical fitness, compared by Pareto dominance ({@link ParetoValue}). The
 *   selections of the evolutionary algorithm compare by the crowded-comparison operator
 *   instead ({@link de.evoal.optimisation.ea.api.selection.CrowdedOrder}), with the front and
 *   crowding distance that {@code 'nsga2-selection'} computes.
 * <p>
 * Only the evolutionary algorithm can use it, with {@code 'nsga2-selection'} as the selection
 *   of its replacement, which the DL requires ({@code @Requires}). If the selection has a constraint
 *   {@code group}, the values compare by constrained domination on the violation of the group,
 *   as the selection does.
 */
@Dependent
@Named(CrowdedComparator.TYPE)
public class CrowdedComparator implements OptimisationValueComparator {
    /**
     * The fully qualified DL type.
     */
    public static final String TYPE = "de.evoal.optimisation.ea.optimisation.crowded-comparator";

    /**
     * Holds the optimisation configuration.
     */
    @Inject
    private Blackboard board;

    /**
     * The constraint group of {@code 'nsga2-selection'}, {@code null} if there is none.
     */
    private String group;

    @Inject
    private AttributeHelper helper;

    /**
     * Takes the constraint group of the {@code 'nsga2-selection'} of the replacement. The DL
     *   requires the comparator to be the one of an evolutionary algorithm with this selection.
     */
    @Override
    public CrowdedComparator init(final EObject configuration) {
        final EObject optimisation = board.get(OptimisationBlackboardEntries.OPTIMISATION_CONFIGURATION);
        final EObject selection = helper.lookup(optimisation, "algorithm.replacement.selection");

        group = Nsga2Selection.groupOf(selection, helper);

        return this;
    }

    @Override
    public ParetoValue toValue(final TypedEObject objectives, final Fitness fitness) {
        final List<EStructuralFeature> statisticsFeatures = fitness.layout()
                                                                   .components()
                                                                   .stream()
                                                                   .map(FitnessComponent::goal)
                                                                   .flatMap(Optional::stream)
                                                                   .map(Goal::objective)
                                                                   .toList();

        return new ParetoValue(objectives, fitness, statisticsFeatures);
    }

    /**
     * @throws IllegalArgumentException if the problem has no constraint in the group of the
     *   selection.
     */
    @Override
    public ParetoValue toValue(final TypedEObject objectives, final Fitness fitness, final ViolationRecord violations) {
        final ParetoValue value = toValue(objectives, fitness);
        if(group == null) {
            return value;
        }

        final double violation = violations.violation(group);

        return new ParetoValue(objectives, fitness, value.statisticsFeatures(), violation);
    }
}
