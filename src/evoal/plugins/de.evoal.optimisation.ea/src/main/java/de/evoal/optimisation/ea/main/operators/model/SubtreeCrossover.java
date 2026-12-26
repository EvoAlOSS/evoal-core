package de.evoal.optimisation.ea.main.operators.model;

import java.util.List;
import java.util.OptionalDouble;
import java.util.random.RandomGenerator;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;

import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.optimisation.api.builder.ModelTrees;
import de.evoal.optimisation.ea.api.genotype.Chromosome;
import de.evoal.optimisation.ea.api.genotype.Genes;
import de.evoal.optimisation.ea.api.genotype.ModelChromosome;
import de.evoal.optimisation.ea.api.genotype.ModelGenes;
import de.evoal.optimisation.ea.api.operators.AbstractRecombination;
import de.evoal.optimisation.ea.api.operators.NodeSelection;

/**
 * Subtree crossover (DL type {@code 'subtree-crossover'}): the two children exchange a subtree
 *   of every model (Poli, Langdon and McPhee 2008, sec. 2.4, in the variant with two offspring),
 *   restricted to fitting types as in strongly typed genetic programming (Montana 1995, sec.
 *   2.1, where the second subtree returns the same type as the first). Models have subtypes, so
 *   the rule here is symmetric: a node a of the first child is drawn among the nodes that have a
 *   partner in the second child (Montana draws it among all nodes and returns the parents
 *   without partner), then its partner b among those. b fits the place of a and a the place of
 *   b: the class is a subtype of the type of the containment, or of the root type of the model for
 *   a root. Every node may be exchanged, the roots included (Koza 1990, sec. 3.5.2, p. 13), and the
 *   exchange of the two roots gives copies of the parents. The subtrees take the positions of each
 *   other, so every element count stays. If no pair fits, the model stays unchanged. Both nodes are
 *   chosen by the {@link NodeSelection}, which counts a root with children as an inner node and a
 *   single-node root as a leaf.
 */
@Dependent
@Named("de.evoal.optimisation.ea.optimisation.subtree-crossover")
public class SubtreeCrossover extends AbstractRecombination {
    /**
     * Chooses the nodes.
     */
    private NodeSelection selection = NodeSelection.UNIFORM;

    public SubtreeCrossover() {
    }

    /**
     * @param probability The probability that the recombination is applied to a pair.
     * @param selection Chooses the nodes.
     */
    public SubtreeCrossover(final double probability, final NodeSelection selection) {
        super(probability);
        this.selection = selection;
    }

    @Override
    public void check(final Chromosome chromosome) throws InitializationException {
        if(!(chromosome instanceof ModelChromosome)) {
            throw new InitializationException("The '" + name() + "' exchanges subtrees of models, but " + chromosome
                                              + " has none.");
        }
    }

    /**
     * @return The node chosen by the {@link NodeSelection} among the candidates, not empty.
     */
    private Node choose(final List<Node> candidates, final RandomGenerator random) {
        final List<EObject> objects = objectsOf(candidates);
        final EObject chosen = selection.choose(objects, random);
        final int index = objects.indexOf(chosen);

        return candidates.get(index);
    }

    @Override
    protected void configure(final EObject configuration, final AttributeEvaluator attributes) {
        final EStructuralFeature feature = configuration.eClass().getEStructuralFeature("internal-node-probability");
        if(feature != null && configuration.eIsSet(feature)) {
            final double probability = attributes.attributeToDouble(configuration, "internal-node-probability");
            selection = new NodeSelection(OptionalDouble.of(probability));
        }
    }

    /**
     * @return Whether each node fits the place of the other.
     */
    private static boolean fit(final Node a, final Node b) {
        final EClass classOfA = a.object().eClass();
        final EClass classOfB = b.object().eClass();
        final boolean bFitsPlaceOfA = a.place().isSuperTypeOf(classOfB);
        final boolean aFitsPlaceOfB = b.place().isSuperTypeOf(classOfA);

        return bFitsPlaceOfA && aFitsPlaceOfB;
    }

    /**
     * @return Whether a node of the other model fits the node.
     */
    private static boolean hasPartner(final Node node, final List<Node> others) {
        return others.stream()
                     .anyMatch(other -> fit(node, other));
    }

    @Override
    public String name() {
        return "subtree-crossover";
    }

    /**
     * @return The nodes of the model with their places, the root first, then in pre-order.
     */
    private static List<Node> nodesOf(final EObject root, final EClass rootType) {
        return ModelTrees.objects(root)
                         .stream()
                         .map(object -> Node.of(object, root, rootType))
                         .toList();
    }

    /**
     * @return The objects of the nodes, in their order.
     */
    private static List<EObject> objectsOf(final List<Node> nodes) {
        return nodes.stream()
                    .map(Node::object)
                    .toList();
    }

    @Override
    public void recombine(final Genes first, final Genes second, final RandomGenerator random) {
        final ModelGenes a = (ModelGenes) first;
        final ModelGenes b = (ModelGenes) second;
        first.requireCompatible(second);

        final List<EClass> rootTypes = a.context().rootTypes();
        for(int model = 0; model < a.size(); ++model) {
            final EClass rootType = rootTypes.get(model);
            final EObject rootOfA = a.root(model);
            final EObject rootOfB = b.root(model);
            final List<Node> nodesOfA = nodesOf(rootOfA, rootType);
            final List<Node> nodesOfB = nodesOf(rootOfB, rootType);
            final List<Node> candidates = nodesOfA.stream()
                                                  .filter(node -> hasPartner(node, nodesOfB))
                                                  .toList();
            if(candidates.isEmpty()) {
                continue;
            }

            final Node nodeOfA = choose(candidates, random);
            final List<Node> partners = nodesOfB.stream()
                                                .filter(other -> fit(nodeOfA, other))
                                                .toList();
            final Node nodeOfB = choose(partners, random);

            final EObject objectOfA = nodeOfA.object();
            final EObject objectOfB = nodeOfB.object();
            final EObject copyOfA = EcoreUtil.copy(objectOfA);
            final EObject copyOfB = EcoreUtil.copy(objectOfB);
            replace(a, model, nodeOfA, copyOfB);
            replace(b, model, nodeOfB, copyOfA);
        }
    }

    /**
     * Puts the replacement into the place of the node, as the new root of the model for a root.
     */
    private static void replace(final ModelGenes models, final int model, final Node node, final EObject replacement) {
        if(node.isRoot()) {
            models.setRoot(model, replacement);
        } else {
            final EObject object = node.object();
            ModelTrees.replace(object, replacement);
        }
    }

    @Override
    public String toString() {
        return name() + "(probability " + probability() + ", " + selection + ")";
    }

    /**
     * A node of a model and the type of its place.
     *
     * @param object The object of the node.
     * @param place The type of the containment that holds it, the root type of the model for the root.
     * @param isRoot Whether the node is the root of its model.
     */
    private record Node(EObject object, EClass place, boolean isRoot) {
        private static Node of(final EObject object, final EObject root, final EClass rootType) {
            final boolean isRoot = object == root;
            final EClass place = isRoot ? rootType : ModelTrees.typeOfPlace(object);

            return new Node(object, place, isRoot);
        }
    }
}
