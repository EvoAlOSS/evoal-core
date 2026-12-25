package de.evoal.optimisation.ea.main.operators.model;

import java.util.List;
import java.util.random.RandomGenerator;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;

import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.optimisation.api.builder.BuildSettings;
import de.evoal.optimisation.api.builder.ModelTrees;
import de.evoal.optimisation.ea.api.genotype.Chromosome;
import de.evoal.optimisation.ea.api.genotype.ModelChromosome;
import de.evoal.optimisation.ea.api.genotype.ModelGenes;
import de.evoal.optimisation.ea.api.operators.AbstractModelMutation;
import de.evoal.optimisation.ea.api.operators.NodeSelection;

/**
 * Subtree mutation (DL type {@code 'subtree-mutation'}): a node of every model, the root
 *   included, is replaced by a new random tree of the type of its place, built with the
 *   {@code method} (Poli, Langdon and McPhee 2008, sec. 2.4, typed as in Montana 1995, sec. 2.1).
 *   The limits of the method count from the new tree (Koza 1990, sec. 7.1, p. 99). The node is
 *   chosen by the {@link NodeSelection}, with {@code 'nesting-limits'} of the method only among the
 *   nodes whose place can take a tree within them.
 */
@Dependent
@Named("de.evoal.optimisation.ea.optimisation.subtree-mutation")
public class SubtreeMutation extends AbstractModelMutation {
    @Inject
    private AttributeHelper helper;

    /**
     * Chooses the node.
     */
    private NodeSelection selection = NodeSelection.UNIFORM;

    /**
     * Builds the new subtrees.
     */
    private SubtreeFactory subtrees;

    public SubtreeMutation() {
    }

    /**
     * @param probability The probability that the mutation is applied to a child.
     * @param selection Chooses the node.
     * @param settings The method of the new subtrees.
     */
    public SubtreeMutation(final double probability, final NodeSelection selection, final BuildSettings settings) {
        super(probability);
        this.selection = selection;
        this.subtrees = new SubtreeFactory(settings);
    }

    /**
     * @return Whether the method can build a tree for the place of the node.
     */
    private boolean canReplace(final ModelGenes.Context context, final EClass rootType, final EObject root,
                               final EObject node) {
        final EClass place = typeOfPlace(rootType, root, node);
        final EObject container = containerOf(root, node);

        return subtrees.canBuild(context, place, root, container);
    }

    @Override
    public void check(final Chromosome chromosome) throws InitializationException {
        super.check(chromosome);
        subtrees.check(((ModelChromosome) chromosome).context(), name());
    }

    @Override
    protected void configureModel(final EObject configuration, final AttributeEvaluator attributes) {
        selection = new NodeSelection(optionalReal(configuration, "internal-node-probability", attributes));
        subtrees = new SubtreeFactory(helper.<EObject>lookup(configuration, "method"));
    }

    /**
     * @return The object of the model that contains the node, {@code null} for the root.
     */
    private static EObject containerOf(final EObject root, final EObject node) {
        return node == root ? null : node.eContainer();
    }

    @Override
    protected void mutateModel(final ModelGenes models, final int model, final RandomGenerator random) {
        final ModelGenes.Context context = models.context();
        final EObject root = models.root(model);
        final EClass rootType = context.rootTypes().get(model);
        final List<EObject> candidates = ModelTrees.objects(root)
                                                   .stream()
                                                   .filter(node -> canReplace(context, rootType, root, node))
                                                   .toList();
        if(candidates.isEmpty()) {
            return;
        }

        final EObject node = selection.choose(candidates, random);
        final EClass place = typeOfPlace(rootType, root, node);
        final EObject container = containerOf(root, node);
        final EObject subtree = subtrees.build(context, place, root, container, random);

        if(node == root) {
            models.setRoot(model, subtree);
        } else {
            ModelTrees.replace(node, subtree);
        }
    }

    @Override
    public String name() {
        return "subtree-mutation";
    }

    @Override
    public String toString() {
        return name() + "(probability " + probability() + ", " + selection + ")";
    }

    private static EClass typeOfPlace(final EClass rootType, final EObject root, final EObject node) {
        return node == root ? rootType : ModelTrees.typeOfPlace(node);
    }
}
