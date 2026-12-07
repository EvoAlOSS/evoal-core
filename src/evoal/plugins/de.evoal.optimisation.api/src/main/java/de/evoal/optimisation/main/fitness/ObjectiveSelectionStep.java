package de.evoal.optimisation.main.fitness;

import java.util.List;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.utils.AttributeHelper;

import de.evoal.optimisation.api.fitness.Fitness;
import de.evoal.optimisation.api.fitness.FitnessComponent;
import de.evoal.optimisation.api.fitness.FitnessContext;
import de.evoal.optimisation.api.fitness.FitnessLayout;
import de.evoal.optimisation.api.fitness.FitnessStep;

/**
 * Keeps the fitness component of one objective and drops all others (DL type
 *   {@code 'objective-selection'}). The kept component still refers to its goal.
 */
@Dependent
@Named("de.evoal.optimisation.core.objective-selection")
public class ObjectiveSelectionStep implements FitnessStep {
    @Inject
    private AttributeHelper attributes;

    /**
     * The name of the selected component.
     */
    private String objective;

    /**
     * The selected component resolved for the last layout, {@code null} before the first. All
     *   candidates of a run share the layout, which the pipeline resolves when it is built.
     */
    private Resolution resolution;

    /**
     * Creates the step without configuration. CDI uses it before {@link #init(EObject)}.
     */
    public ObjectiveSelectionStep() {
    }

    /**
     * @param objective The name of the selected component.
     */
    public ObjectiveSelectionStep(final String objective) {
        this.objective = objective;
    }

    @Override
    public Fitness apply(final FitnessContext context, final Fitness current) {
        final FitnessLayout layout = current.layout();
        final Resolution resolved = resolve(layout);
        final int index = resolved.index();
        final double value = current.value(index);
        final FitnessLayout outputLayout = resolved.outputLayout();

        return new Fitness(outputLayout, new double[] {value});
    }

    @Override
    public ObjectiveSelectionStep init(final EObject configuration) {
        final EStructuralFeature selected = attributes.lookup(configuration, "objective");
        this.objective = selected.getName();

        return this;
    }

    /**
     * @throws IllegalArgumentException if the selected component is not part of the layout.
     */
    @Override
    public FitnessLayout layout(final FitnessLayout input) {
        final Resolution resolved = resolve(input);

        return resolved.outputLayout();
    }

    /**
     * @return The position of the selected component in the layout and the layout the step
     *   returns.
     * @throws IllegalArgumentException if the selected component is not part of the layout.
     */
    private Resolution resolve(final FitnessLayout layout) {
        final Resolution last = resolution;
        if(last != null && last.layout() == layout) {
            return last;
        }

        final int index = layout.indexOf(objective);
        final FitnessComponent component = layout.component(index);
        final List<FitnessComponent> components = List.of(component);
        final FitnessLayout outputLayout = new FitnessLayout(components);
        final Resolution resolved = new Resolution(layout, index, outputLayout);
        resolution = resolved;

        return resolved;
    }

    @Override
    public String toString() {
        return "objective-selection " + objective;
    }

    /**
     * The selected component resolved for a layout. The step replaces the whole resolution, so
     *   a thread never combines the position of one layout with another layout.
     *
     * @param layout The layout the component is resolved for.
     * @param index The position of the selected component in the layout.
     * @param outputLayout The layout the step returns: the selected component only.
     */
    private record Resolution(FitnessLayout layout, int index, FitnessLayout outputLayout) {
    }
}
