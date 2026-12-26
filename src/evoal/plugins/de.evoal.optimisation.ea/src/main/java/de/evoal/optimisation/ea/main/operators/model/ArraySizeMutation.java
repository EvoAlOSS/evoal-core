package de.evoal.optimisation.ea.main.operators.model;

import java.util.List;
import java.util.random.RandomGenerator;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.languages.AttributeEvaluator;
import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.optimisation.api.builder.BuildSettings;
import de.evoal.optimisation.api.builder.ModelFeatures;
import de.evoal.optimisation.api.builder.ModelTypes;
import de.evoal.optimisation.api.builder.ValueDrawer;
import de.evoal.optimisation.api.models.ModelCandidates;
import de.evoal.optimisation.ea.api.genotype.Chromosome;
import de.evoal.optimisation.ea.api.genotype.ModelChromosome;
import de.evoal.optimisation.ea.api.genotype.ModelGenes;
import de.evoal.optimisation.ea.api.operators.AbstractModelMutation;

/**
 * Array size mutation (DL type {@code 'array-size-mutation'}): an array of every model whose
 *   number of elements can change (its @MinimumNumberOfElements is below its
 *   @MaximumNumberOfElements) is chosen uniformly and gets one element more or less: at the
 *   minimum one more, at the maximum one less, otherwise each with probability 1/2. A new
 *   element is inserted at a uniformly drawn position. It is a value drawn as by the random
 *   population, or a new tree built with the {@code method}, whose limits count from the new tree.
 *   A unique array (only in a class of an Ecore metamodel) gets a value that it does not hold yet
 *   ({@link ValueDrawer#drawAbsent}), and one that holds every value of its type only loses an
 *   element, as an array at its maximum. A uniformly drawn element is removed. A model without such
 *   an array stays unchanged.
 * <p>
 * The {@code 'nesting-limits'} of the method may leave no tree for a new element. Such an array only
 *   loses an element, as an array at its maximum, and it is not chosen at its minimum.
 */
@Dependent
@Named("de.evoal.optimisation.ea.optimisation.array-size-mutation")
public class ArraySizeMutation extends AbstractModelMutation {
    /**
     * Builds the new trees, {@code null} without {@code method}.
     */
    private SubtreeFactory subtrees;

    public ArraySizeMutation() {
    }

    /**
     * @param probability The probability that the mutation is applied to a child.
     * @param settings The method of new trees, {@code null} if the models have no array of
     *   objects whose size can change.
     */
    public ArraySizeMutation(final double probability, final BuildSettings settings) {
        super(probability);
        this.subtrees = settings == null ? null : new SubtreeFactory(settings);
    }

    /**
     * @return Whether the array is above its minimum, so it can lose an element, or can take another
     *   one.
     */
    private boolean canChange(final ModelArray array, final EObject root, final ModelGenes.Context context) {
        final EStructuralFeature feature = array.feature();
        final int minimum = context.types().minimumCount(feature);

        return array.elements().size() > minimum || canTakeElement(array, root, context);
    }

    /**
     * @return Whether there is a new element for the array: a value that a unique array does not hold yet
     *   and every value for another array, and a tree if the nesting limits of the method leave one for the
     *   place.
     */
    private boolean canTakeElement(final ModelArray array, final EObject root, final ModelGenes.Context context) {
        if(array.feature() instanceof EAttribute attribute) {
            final boolean isUnique = attribute.isUnique();
            final EObject object = array.object();
            final List<Object> elements = array.elements();

            return !isUnique || context.values().hasAbsent(object, attribute, elements);
        }

        final EReference containment = (EReference) array.feature();

        final EClass type = containment.getEReferenceType();
        final EObject container = array.object();

        return subtrees.canBuild(context, type, root, container);
    }

    /**
     * Rejects a missing {@code method} if the models have arrays of objects whose size can change.
     */
    @Override
    public void check(final Chromosome chromosome) throws InitializationException {
        super.check(chromosome);
        final ModelGenes.Context context = ((ModelChromosome) chromosome).context();

        final boolean hasResizableContainment = context.types()
                                                       .classes()
                                                       .stream()
                                                       .flatMap(eClass -> ModelFeatures.containmentsOf(eClass).stream())
                                                       .anyMatch(containment -> isResizable(containment, context.types()));
        if(hasResizableContainment && subtrees == null) {
            throw new InitializationException("The models have arrays of objects whose size can change, so the '" + name()
                                              + "' needs a 'method' for their new elements.");
        }
        if(subtrees != null) {
            subtrees.check(context, name());
        }
    }

    @Override
    protected void configureModel(final EObject configuration, final AttributeEvaluator attributes) {
        subtrees = ModelCandidates.optionalValue(configuration, "method")
                                  .map(EObject.class::cast)
                                  .map(SubtreeFactory::new)
                                  .orElse(null);
    }

    /**
     * @return Whether the number of elements of the feature can change.
     */
    private static boolean isResizable(final EStructuralFeature feature, final ModelTypes types) {
        return feature.isMany() && types.minimumCount(feature) < types.maximumCount(feature);
    }

    @Override
    protected void mutateModel(final ModelGenes models, final int model, final RandomGenerator random) {
        final ModelGenes.Context context = models.context();
        final EObject root = models.root(model);
        final List<ModelArray> arrays = ModelArray.of(root)
                                                  .stream()
                                                  .filter(array -> isResizable(array.feature(), context.types()))
                                                  .filter(array -> canChange(array, root, context))
                                                  .toList();
        if(arrays.isEmpty()) {
            return;
        }

        final ModelArray array = arrays.get(random.nextInt(arrays.size()));
        final List<Object> elements = array.elements();
        final int count = elements.size();
        final int minimum = context.types().minimumCount(array.feature());
        final int maximum = context.types().maximumCount(array.feature());

        final boolean adds;
        if(count <= minimum) {
            adds = true;
        } else if(count >= maximum || !canTakeElement(array, root, context)) {
            adds = false;
        } else {
            adds = random.nextBoolean();
        }

        if(!adds) {
            elements.remove(random.nextInt(count));
            return;
        }

        final int position = random.nextInt(count + 1);
        if(array.feature() instanceof EAttribute attribute) {
            final EObject object = array.object();
            final ValueDrawer values = context.values();
            final Object element = newValue(values, object, attribute, elements, random);
            elements.add(position, element);
        } else {
            final EClass type = ((EReference) array.feature()).getEReferenceType();
            final EObject container = array.object();
            final EObject element = subtrees.build(context, type, root, container, random);
            elements.add(position, element);
        }
    }

    @Override
    public String name() {
        return "array-size-mutation";
    }

    /**
     * @return A value drawn as by the random population, for a unique array one that it does not hold yet.
     */
    private static Object newValue(final ValueDrawer values, final EObject object, final EAttribute attribute,
                                   final List<Object> elements, final RandomGenerator random) {
        if(!attribute.isUnique()) {
            return values.draw(object, attribute, random);
        }

        return values.drawAbsent(object, attribute, elements, random)
                     .orElseThrow(() -> new IllegalStateException("The unique array '" + attribute.getName()
                                                                  + "' holds every value of its type."));
    }
}
