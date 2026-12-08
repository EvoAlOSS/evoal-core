package de.evoal.optimisation.ea.api.genotype;

import java.util.List;

import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.models.core.ecore.TypedEObject;

/**
 * Enum features, one {@link IntegerGenes integer gene} each: the position of the literal in its
 *   enum.
 */
public final class CategoricalChromosome extends Chromosome {
    /**
     * The position of the first literal of every feature.
     */
    private final long[] first;

    /**
     * The position of the last literal of every feature.
     */
    private final long[] last;

    /**
     * @param features The enum features.
     */
    public CategoricalChromosome(final List<EStructuralFeature> features) {
        super(features);

        first = new long[features.size()];
        last = features.stream()
                       .mapToLong(feature -> literalsOf(feature).size() - 1L)
                       .toArray();
    }

    @Override
    public void decode(final Genes genes, final TypedEObject target) {
        final IntegerGenes positions = (IntegerGenes) genes;

        for(int i = 0; i < positions.size(); ++i) {
            final EStructuralFeature feature = features().get(i);
            final int position = Math.toIntExact(positions.get(i));
            final EEnumLiteral literal = literalsOf(feature).get(position);
            target.eSet(feature, literal);
        }
    }

    @Override
    public IntegerGenes encode(final TypedEObject candidate) {
        final long[] positions = new long[features().size()];

        for(int i = 0; i < positions.length; ++i) {
            final EStructuralFeature feature = features().get(i);
            final EEnumLiteral literal = (EEnumLiteral) candidate.eGet(feature);
            positions[i] = literal.getValue();
        }

        return new IntegerGenes(positions, first, last);
    }

    @Override
    public int featureOfGene(final int gene) {
        return gene;
    }

    @Override
    public void handleBoundaries(final Genes genes, final BoundaryHandling handling) {
        final IntegerGenes positions = (IntegerGenes) genes;

        for(int i = 0; i < positions.size(); ++i) {
            final long position = handling.apply(positions.get(i), first[i], last[i]);
            positions.set(i, position);
        }
    }

    private static List<EEnumLiteral> literalsOf(final EStructuralFeature feature) {
        final EEnum type = (EEnum) feature.getEType();

        return type.getELiterals();
    }

    @Override
    public Representation representation() {
        return Representation.CATEGORICAL;
    }
}
