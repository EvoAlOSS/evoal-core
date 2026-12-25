package de.evoal.optimisation.local_search.main.neighbour;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.core.api.ecore.info.FeatureBoundaries.Boundaries;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.core.api.utils.Requirements;
import de.evoal.languages.interpreter.numeric.NumericConversions;

/**
 * One step up and one step down for a number (DL type {@code 'fixed-steps'}). A step that leaves the
 *   boundaries or that is too small to change the value gives no neighbour.
 */
@Dependent
@Named("de.evoal.optimisation.local_search.optimisation.fixed-steps")
public class FixedSteps implements NumberNeighbours {
    private static final int DOWN = -1;

    private static final int UP = 1;

    @Inject
    private FeatureBoundaries boundaries;

    @Inject
    private AttributeHelper helper;

    /**
     * The step of every number, in the type of its feature.
     */
    private final Map<EStructuralFeature, Object> steps = new HashMap<>();

    public FixedSteps() {
    }

    /**
     * @param boundaries The boundaries of the features.
     * @param steps The step of every number.
     */
    FixedSteps(final FeatureBoundaries boundaries, final Map<EStructuralFeature, Double> steps) {
        this.boundaries = boundaries;
        steps.forEach(this::addStep);
    }

    /**
     * @throws IllegalArgumentException if the step is not above 0 or does not fit the type of the feature.
     */
    private void addStep(final EStructuralFeature feature, final double size) {
        Requirements.requireTrue(size > 0.0, () -> "The step of '" + feature.getName() + "' has to be above 0, but is "
                                                   + size + ".");

        final EClassifier type = feature.getEType();
        final Object step = NumericConversions.toType(size, type);
        steps.put(feature, step);
    }

    @Override
    public FixedSteps init(final EObject configuration) {
        final List<EObject> entries = helper.lookup(configuration, "step-size");
        for(final EObject entry : entries) {
            final EStructuralFeature feature = helper.lookup(entry, "var");
            final Object size = helper.lookup(entry, "size");
            final double stepSize = NumericConversions.toDouble(size);
            addStep(feature, stepSize);
        }

        return this;
    }

    @Override
    public List<Object> valuesAround(final EStructuralFeature feature, final Object current) {
        final Object step = steps.get(feature);
        if(step == null) {
            throw new IllegalArgumentException("'fixed-steps' has no step for '" + feature.getName() + "'.");
        }

        final Boundaries bounds = boundaries.get(feature);
        final Optional<Object> next = NumberSteps.move(feature, bounds, current, UP, step);
        final Optional<Object> previous = NumberSteps.move(feature, bounds, current, DOWN, step);

        return Stream.of(next, previous)
                     .flatMap(Optional::stream)
                     .filter(value -> !value.equals(current))
                     .toList();
    }
}
