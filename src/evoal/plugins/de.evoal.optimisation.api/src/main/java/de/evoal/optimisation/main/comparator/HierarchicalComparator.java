package de.evoal.optimisation.main.comparator;

import java.util.ArrayList;
import java.util.List;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.optimisation.api.fitness.Fitness;
import de.evoal.optimisation.api.fitness.FitnessLayout;
import de.evoal.optimisation.api.model.OptimisationValueComparator;

/**
 * Compares the objectives in the configured order (DL type {@code 'hierarchical-comparator'}):
 *   first the first objective; only if it is equal, the next one, and so on. It compares the
 *   canonical fitness components of the objectives.
 */
@Dependent
@Named("de.evoal.optimisation.core.hierarchical-comparator")
public class HierarchicalComparator implements OptimisationValueComparator {
    @Inject
    private AttributeHelper attributes;

    /**
     * The objectives in the order of comparison.
     */
    private List<EStructuralFeature> dimensionOrder;

    /**
     * The positions of the objectives' fitness components in {@link #resolvedLayout}, in the
     *   order of comparison.
     */
    private int[] fitnessOrder;

    @Inject @Named("optimisation-space")
    private Space optimisationSpace;

    /**
     * The layout {@link #fitnessOrder} was resolved for; all candidates of a run share it.
     */
    private FitnessLayout resolvedLayout;

    /**
     * Reads the order and finds each of its data by name in the optimisation space.
     *
     * @throws InitializationException if a data of the order is not optimisation data.
     */
    @Override
    public HierarchicalComparator init(final EObject config) throws InitializationException {
        final List<EStructuralFeature> order = attributes.lookup(config, "order");
        final List<EStructuralFeature> objectives = new ArrayList<>(order.size());

        for(final EStructuralFeature data : order) {
            objectives.add(optimisationSpace.find(data.getName())
                                            .orElseThrow(() -> new InitializationException("The data '" + data.getName()
                                                                                            + "' in the order of 'hierarchical-comparator' is not optimisation data.")));
        }

        dimensionOrder = List.copyOf(objectives);
        return this;
    }

    /**
     * Resolves the objectives of the order to the positions of their fitness components.
     *
     * @throws IllegalArgumentException if an objective has no fitness component.
     */
    private int[] toFitnessOrder(final FitnessLayout layout) {
        if(layout != resolvedLayout) {
            fitnessOrder = dimensionOrder.stream()
                                         .map(EStructuralFeature::getName)
                                         .mapToInt(layout::indexOf)
                                         .toArray();
            resolvedLayout = layout;
        }

        return fitnessOrder;
    }

    @Override
    public FitnessValue toValue(final TypedEObject objectives, final Fitness fitness) {
        final int[] order = toFitnessOrder(fitness.layout());

        return FitnessValue.of(objectives, fitness, order, dimensionOrder);
    }
}
