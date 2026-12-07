package de.evoal.optimisation.main.comparator;

import java.util.ArrayList;
import java.util.List;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.NonNull;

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
 * <p>
 * The {@link de.evoal.optimisation.api.fitness.Evaluator} binds the comparator to the layout of
 *   its fitness pipeline when it is created ({@link #bind}), before the first value.
 */
@Dependent
@Named("de.evoal.optimisation.core.hierarchical-comparator")
public class HierarchicalComparator implements OptimisationValueComparator {
    @Inject
    private AttributeHelper attributes;

    /**
     * The layout the comparator is bound to, {@code null} before {@link #bind}.
     */
    private FitnessLayout boundLayout;

    /**
     * The objectives in the order of comparison.
     */
    private List<EStructuralFeature> dimensionOrder;

    /**
     * The positions of the objectives' fitness components in {@link #boundLayout}, in the
     *   order of comparison.
     */
    private int[] fitnessOrder;

    @Inject @Named("optimisation-space")
    private Space optimisationSpace;

    /**
     * Resolves the objectives of the order to the positions of their fitness components in the
     *   layout.
     *
     * @throws IllegalArgumentException if an objective of the order has no fitness component in
     *   the layout, e.g. because a step of the pipeline removes or combines it.
     */
    @Override
    public void bind(final @NonNull FitnessLayout layout) {
        fitnessOrder = dimensionOrder.stream()
                                     .map(EStructuralFeature::getName)
                                     .mapToInt(name -> indexOf(layout, name))
                                     .toArray();
        boundLayout = layout;
    }

    /**
     * @return The position of the fitness component of the objective in the layout.
     * @throws IllegalArgumentException if the layout has no component of the objective.
     */
    private static int indexOf(final FitnessLayout layout, final String objective) {
        try {
            return layout.indexOf(objective);
        } catch(final IllegalArgumentException e) {
            throw new IllegalArgumentException("The objective '" + objective
                                               + "' in the order of 'hierarchical-comparator' has no component in the"
                                               + " fitness " + layout + ".", e);
        }
    }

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
            final String name = data.getName();
            final EStructuralFeature objective = optimisationSpace.find(name)
                                                                  .orElseThrow(() -> notOptimisationData(name));
            objectives.add(objective);
        }

        dimensionOrder = List.copyOf(objectives);

        return this;
    }

    /**
     * @return The exception for a data of the order that is not optimisation data.
     */
    private static InitializationException notOptimisationData(final String name) {
        return new InitializationException("The data '" + name
                                           + "' in the order of 'hierarchical-comparator' is not optimisation data.");
    }

    /**
     * @throws IllegalStateException if the comparator is not bound to a layout.
     * @throws IllegalArgumentException if the fitness has another layout than the bound one.
     */
    private void requireBoundTo(final FitnessLayout layout) {
        if(boundLayout == null) {
            throw new IllegalStateException("The 'hierarchical-comparator' is not bound to the layout of a fitness"
                                            + " pipeline.");
        }

        final boolean sameLayout = layout == boundLayout || layout.equals(boundLayout);
        if(!sameLayout) {
            throw new IllegalArgumentException("The fitness has the components " + layout
                                               + ", but the 'hierarchical-comparator' is bound to " + boundLayout
                                               + ".");
        }
    }

    /**
     * @throws IllegalStateException if the comparator is not bound to a layout ({@link #bind}).
     * @throws IllegalArgumentException if the fitness has another layout than the bound one.
     */
    @Override
    public FitnessValue toValue(final TypedEObject objectives, final Fitness fitness) {
        final FitnessLayout layout = fitness.layout();
        requireBoundTo(layout);

        return FitnessValue.of(objectives, fitness, fitnessOrder, dimensionOrder);
    }
}
