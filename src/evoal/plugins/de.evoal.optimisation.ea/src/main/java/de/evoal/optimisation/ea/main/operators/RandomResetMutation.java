package de.evoal.optimisation.ea.main.operators;

import java.util.Optional;
import java.util.function.Predicate;
import java.util.random.RandomGenerator;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.optimisation.api.builder.AttributeSlots.Slot;
import de.evoal.optimisation.api.builder.ValueDrawer;

import de.evoal.optimisation.ea.api.genotype.Genes;
import de.evoal.optimisation.ea.api.genotype.IntegerGenes;
import de.evoal.optimisation.ea.api.genotype.ModelGenes;
import de.evoal.optimisation.ea.api.genotype.RealGenes;
import de.evoal.optimisation.ea.api.operators.AbstractMutation;

/**
 * Random reset mutation (DL type {@code 'random-reset-mutation'}): a mutated gene gets a
 *   value drawn uniformly from the boundaries of its feature, or with
 *   {@code 'allow-same-value' := false} from its other values. On a model it changes every
 *   boolean, integer, real and enum attribute, every string attribute marked with
 *   {@code @AttributeName} and every reference to data of the problem ({@code @OneOf}): a value is drawn as
 *   by the random population (uniformly within the boundaries, a boolean, an enum literal, a name of the
 *   run or a data uniformly). A marked attribute is a gene also when the run has one name or one data,
 *   so the mutation draws a random number for it as for every gene. {@link DependentValues}
 *   treats the numbers whose boundaries follow a changed reference.
 */
@Dependent
@Named("de.evoal.optimisation.ea.optimisation.random-reset-mutation")
public class RandomResetMutation extends AbstractMutation {
    /**
     * Reads the literals of the configuration.
     */
    @Inject
    private AttributeHelper helper;

    /**
     * Whether a mutated gene may get the value it already has.
     */
    private boolean allowSameValue = true;

    /**
     * What happens to the numbers whose boundaries follow a changed reference.
     */
    private DependentValues dependentValues = DependentValues.REDRAW;

    public RandomResetMutation() {
    }

    /**
     * @param probability The probability that the mutation is applied to a child.
     * @param geneProbability The probability that a gene is changed, {@code NaN} for 1 / n.
     */
    public RandomResetMutation(final double probability, final double geneProbability) {
        super(probability, geneProbability);
    }

    /**
     * @param probability The probability that the mutation is applied to a child.
     * @param geneProbability The probability that a gene is changed, {@code NaN} for 1 / n.
     * @param allowSameValue Whether a mutated gene may get the value it already has.
     */
    public RandomResetMutation(final double probability, final double geneProbability, final boolean allowSameValue) {
        super(probability, geneProbability);
        this.allowSameValue = allowSameValue;
    }

    /**
     * @param probability The probability that the mutation is applied to a child.
     * @param geneProbability The probability that a gene is changed, {@code NaN} for 1 / n.
     * @param allowSameValue Whether a mutated gene may get the value it already has.
     * @param dependentValues What happens to the numbers whose boundaries follow a changed reference.
     */
    public RandomResetMutation(final double probability, final double geneProbability, final boolean allowSameValue,
                               final DependentValues dependentValues) {
        this(probability, geneProbability, allowSameValue);
        this.dependentValues = dependentValues;
    }

    @Override
    protected void configure(final EObject configuration, final AttributeEvaluator attributes) {
        allowSameValue = attributes.attributeToBoolean(configuration, "allow-same-value");

        final EEnumLiteral literal = helper.lookup(configuration, "dependent-values");
        final String name = literal.getName();
        dependentValues = DependentValues.of(name);
    }

    @Override
    protected Optional<Predicate<EStructuralFeature>> modelAttributes(final ModelGenes.Context context) {
        return Optional.of(attribute -> context.values().problemOf(attribute).isEmpty());
    }

    @Override
    public void mutate(final Genes genes, final double geneProbability, final RandomGenerator random) {
        if(genes instanceof ModelGenes models) {
            mutateModel(models, geneProbability, random, this::reset);
            return;
        }

        for(int gene = 0; gene < genes.size(); ++gene) {
            if(random.nextDouble() >= geneProbability) {
                continue;
            }

            switch(genes) {
                case RealGenes real -> {
                    final double ratio = random.nextDouble();
                    real.set(gene, ratio * real.upper(gene) + (1.0 - ratio) * real.lower(gene));
                }
                case IntegerGenes integer -> reset(integer, gene, random);
                default -> {
                    final String type = genes.getClass()
                                             .getSimpleName();

                    throw new IllegalArgumentException("Random reset mutation does not apply to " + type + ".");
                }
            }
        }
    }

    @Override
    public String name() {
        return "random-reset-mutation";
    }

    private void reset(final IntegerGenes genes, final int gene, final RandomGenerator random) {
        final long lower = genes.lower(gene);
        final long upper = genes.upper(gene);
        final long value = allowSameValue ? random.nextLong(lower, upper + 1)
                                          : ValueDrawer.drawOther(lower, upper, genes.get(gene), random);

        genes.set(gene, value);
    }

    private void reset(final Slot slot, final ModelGenes.Context context, final RandomGenerator random) {
        final ValueDrawer values = context.values();
        final EObject object = slot.object();
        final EStructuralFeature attribute = slot.attribute();
        final Object current = slot.get();
        final Object value = allowSameValue ? values.draw(object, attribute, random)
                                            : values.drawOther(object, attribute, current, random);

        if(value instanceof EStructuralFeature data) {
            dependentValues.setReference(slot, data, context, random);
        } else {
            slot.set(value);
        }
    }
}
