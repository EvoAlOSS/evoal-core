package de.evoal.optimisation.main.fitness;

import java.util.Map;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.languages.AttributeEvaluator;

/**
 * Reduces the fitness to one component {@code augmented-tchebycheff}:
 *   {@code max_i w_i (f_i - z_i) + rho * sum_i (f_i - z_i)} (DL type
 *   {@code 'augmented-tchebycheff'}, Steuer and Choo 1983).
 * <p>
 * The sum of the differences is not weighted. So every component counts in it, also one
 *   with weight 0, and the value grows strictly with every component. A candidate with the
 *   smallest value is therefore Pareto-optimal, not only weakly Pareto-optimal as with
 *   {@link TchebycheffStep}.
 */
@Dependent
@Named("de.evoal.optimisation.core.augmented-tchebycheff")
public class AugmentedTchebycheffStep extends TchebycheffStep {
    /**
     * The name of the component the step returns.
     */
    public static final String COMPONENT_NAME = "augmented-tchebycheff";

    /**
     * Creates the step without configuration. CDI uses it before {@link #init(EObject)}.
     */
    public AugmentedTchebycheffStep() {
        super(COMPONENT_NAME);
    }

    /**
     * @param weights The weight of each component, by the name of the component.
     * @param referencePoint The reference value of each component, by the name of the
     *   component.
     * @param augmentation The factor {@code rho} of the sum of the differences.
     * @throws IllegalArgumentException if there are no weights, a weight is negative, no
     *   weight is greater than 0, a reference value is not finite, or the augmentation is not
     *   greater than 0 or not finite.
     */
    public AugmentedTchebycheffStep(final Map<String, Double> weights,
                                    final Map<String, Double> referencePoint,
                                    final double augmentation) {
        super(COMPONENT_NAME, weights, referencePoint, augmentation);
    }

    @Override
    public AugmentedTchebycheffStep init(final EObject configuration) {
        super.init(configuration);

        final AttributeEvaluator evaluator = evaluator();
        final double augmentation = evaluator.attributeToDouble(configuration, "augmentation");
        setAugmentation(augmentation);

        return this;
    }
}
