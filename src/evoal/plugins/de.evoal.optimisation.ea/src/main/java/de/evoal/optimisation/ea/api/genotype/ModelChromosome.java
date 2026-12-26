package de.evoal.optimisation.ea.api.genotype;

import java.util.List;

import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;

import de.evoal.core.api.ecore.misc.EClassifierHelper;
import de.evoal.core.api.utils.Requirements;
import de.evoal.languages.interpreter.numeric.NumericConversions;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.optimisation.api.builder.AttributeSlots.Slot;

/**
 * Structured features (models), one {@link ModelGenes model gene} each: the gene is a copy of the
 *   tree of the feature. Decoding and encoding copy the trees, so the genes and the candidates
 *   never share objects.
 */
public final class ModelChromosome extends Chromosome {
    /**
     * The shared context of the genes.
     */
    private final ModelGenes.Context context;

    /**
     * @param features The structured features.
     * @param context The tables, boundaries and boundary handling of the models.
     */
    public ModelChromosome(final List<EStructuralFeature> features, final ModelGenes.Context context) {
        super(features);
        this.context = context;
    }

    /**
     * @return The shared context of the genes.
     */
    public ModelGenes.Context context() {
        return context;
    }

    @Override
    public void decode(final Genes genes, final TypedEObject target) {
        final ModelGenes models = (ModelGenes) genes;

        for(int i = 0; i < models.size(); ++i) {
            target.eSet(features().get(i), EcoreUtil.copy(models.root(i)));
        }
    }

    @Override
    public ModelGenes encode(final TypedEObject candidate) {
        final EObject[] roots = new EObject[features().size()];

        for(int i = 0; i < roots.length; ++i) {
            roots[i] = EcoreUtil.copy((EObject) candidate.eGet(features().get(i)));
        }

        return new ModelGenes(roots, context);
    }

    @Override
    public int featureOfGene(final int gene) {
        return gene;
    }

    /**
     * @param slot An element of a unique array.
     * @param handled The value that the boundary handling gave the element, held by another element.
     * @param bounds The smallest and the largest real within the boundaries of the element.
     * @param inwards 1 if the element was below its boundaries, -1 if it was above them.
     * @return The nearest {@code double} that no other element holds: the next one inwards from the
     *   handled value, else the next one in the other direction.
     * @throws IllegalStateException if the other elements hold every real within the boundaries.
     */
    private static double freeReal(final Slot slot, final double handled, final double[] bounds, final int inwards) {
        final EClassifier type = slot.attribute().getEType();
        for(final int direction : new int[] {inwards, -inwards}) {
            double candidate = handled;
            while(bounds[0] <= candidate && candidate <= bounds[1]) {
                final Object value = NumericConversions.toType(candidate, type);
                if(!slot.isHeldByAnother(value)) {
                    return candidate;
                }

                candidate = direction > 0 ? Math.nextUp(candidate) : Math.nextDown(candidate);
            }
        }

        throw new IllegalStateException("The unique array '" + slot.attribute().getName()
                                        + "' holds every value within its boundaries.");
    }

    /**
     * @param slot An element of a unique array.
     * @param handled The value that the boundary handling gave the element, held by another element.
     * @param bounds The smallest and the largest whole number within the boundaries of the element.
     * @param inwards 1 if the element was below its boundaries, -1 if it was above them.
     * @return The nearest whole number that no other element holds: the next one inwards from the handled
     *   value, else the next one in the other direction.
     * @throws IllegalStateException if the other elements hold every whole number within the boundaries.
     */
    private static long freeWholeNumber(final Slot slot, final long handled, final long[] bounds, final int inwards) {
        final EClassifier type = slot.attribute().getEType();
        for(final int direction : new int[] {inwards, -inwards}) {
            for(long candidate = handled; bounds[0] <= candidate && candidate <= bounds[1]; candidate += direction) {
                final Object value = NumericConversions.toType(candidate, type);
                if(!slot.isHeldByAnother(value)) {
                    return candidate;
                }
            }
        }

        throw new IllegalStateException("The unique array '" + slot.attribute().getName()
                                        + "' holds every value within its boundaries.");
    }

    /**
     * Brings every integer and real attribute value of the models back into the boundaries that it has in
     *   its object. In a unique array (only in a class of an Ecore metamodel), a value that another element
     *   holds already moves to the nearest free value inside the boundaries: the next whole number or the
     *   next {@code double} inwards, so the value always ends inside the boundaries.
     *
     * @throws IllegalArgumentException if a real value is NaN, naming its attribute.
     */
    @Override
    public void handleBoundaries(final Genes genes, final BoundaryHandling handling) {
        final ModelGenes models = (ModelGenes) genes;

        for(final Slot slot : models.slots(ModelChromosome::isNumeric)) {
            final EClassifier type = slot.attribute().getEType();

            if(EClassifierHelper.isInteger(type)) {
                handleWholeNumber(slot, handling);
            } else {
                handleReal(slot, handling);
            }
        }
    }

    /**
     * Brings the real value of the slot back into its boundaries.
     */
    private void handleReal(final Slot slot, final BoundaryHandling handling) {
        final EClassifier type = slot.attribute().getEType();
        final double[] bounds = context.realBounds(slot);
        final double current = ((Number) slot.get()).doubleValue();
        final boolean isNaN = Double.isNaN(current);
        Requirements.requireFalse(isNaN,
                                  () -> "The value of '" + slot.attribute().getEContainingClass().getName() + "."
                                        + slot.attribute().getName()
                                        + "' is NaN, so it cannot be brought into the boundaries of the attribute.");

        final double handled = handling.apply(current, bounds[0], bounds[1]);
        if(Double.compare(handled, current) == 0) {
            return;
        }

        final Object handledValue = NumericConversions.toType(handled, type);
        final int inwards = current < bounds[0] ? 1 : -1;
        final double free = slot.isHeldByAnother(handledValue) ? freeReal(slot, handled, bounds, inwards) : handled;
        final Object freeValue = NumericConversions.toType(free, type);
        slot.set(freeValue);
    }

    /**
     * Brings the integer value of the slot back into its boundaries.
     */
    private void handleWholeNumber(final Slot slot, final BoundaryHandling handling) {
        final EClassifier type = slot.attribute().getEType();
        final long[] bounds = context.integerBounds(slot);
        final long current = ((Number) slot.get()).longValue();
        final long handled = handling.apply(current, bounds[0], bounds[1]);
        if(handled == current) {
            return;
        }

        final Object handledValue = NumericConversions.toType(handled, type);
        final int inwards = current < bounds[0] ? 1 : -1;
        final long free = slot.isHeldByAnother(handledValue) ? freeWholeNumber(slot, handled, bounds, inwards)
                                                             : handled;
        final Object freeValue = NumericConversions.toType(free, type);
        slot.set(freeValue);
    }

    /**
     * @return Whether the slot holds an integer or a real value.
     */
    public static boolean isNumeric(final Slot slot) {
        final EClassifier type = slot.attribute().getEType();

        return EClassifierHelper.isInteger(type) || EClassifierHelper.isDouble(type);
    }

    @Override
    public Representation representation() {
        return Representation.MODEL;
    }
}
