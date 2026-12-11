package de.evoal.optimisation.api.models;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.core.api.ecore.models.EcoreModels;
import de.evoal.models.core.ecore.Space;

import de.evoal.optimisation.api.builder.BuildSettings;
import de.evoal.optimisation.api.builder.ModelTypeSource;
import de.evoal.optimisation.api.builder.ModelTypes;
import de.evoal.optimisation.api.builder.SubtypeWeights;
import de.evoal.optimisation.api.builder.TreeMethod;
import de.evoal.optimisation.api.builder.ValueDrawer;

/**
 * The front-end of the model candidates of the search space: the structured data of the
 *   search space ({@code data 'x' of instance T}, a containment of the space class), the tables
 *   of their classes and the builder settings of a configured {@code 'tree-method'}. A class is
 *   the class of a DL type or, for data with {@code @EcoreType}, a class of an Ecore metamodel
 *   ({@link EcoreModelTypes}), and the tables ask the front-end of each class. The
 *   components that create or change models ({@code 'random-population'}, the operators of a
 *   {@code 'model-chromosome'}, {@code 'maximum-size'} and {@code 'maximum-depth'}) share it.
 *   Its {@link ValueDrawer} draws the string attributes marked with {@code @AttributeName} from
 *   the names of the run ({@link AttributeNames}).
 */
@Dependent
public class ModelCandidates {
    @Inject
    private FeatureBoundaries boundaries;

    /**
     * The names of the marked attributes in the run, {@code null} for the test front-ends
     *   without names.
     */
    @Inject
    private AttributeNames names;

    @Inject
    private DynamicEClassProvider dynamicClasses;

    @Inject
    private EcoreModels ecoreModels;

    @Inject @Named("search-space")
    private Space searchSpace;

    /**
     * The tables of the models, created when first needed.
     */
    private ModelTypes types;

    /**
     * Creates the bean.
     */
    public ModelCandidates() {
    }

    /**
     * Creates the front-end without CDI, e.g., for tests.
     *
     * @param searchSpace The search space.
     * @param boundaries The boundaries of the attributes.
     * @param dynamicClasses The classes of the DL types.
     */
    public ModelCandidates(final Space searchSpace, final FeatureBoundaries boundaries,
                           final DynamicEClassProvider dynamicClasses) {
        this(searchSpace, boundaries, dynamicClasses, new EcoreModels(List.of()));
    }

    /**
     * Creates the front-end without CDI and without names, e.g., for tests: a string attribute
     *   marked with {@code @AttributeName} cannot be drawn.
     *
     * @param searchSpace The search space.
     * @param boundaries The boundaries of the attributes.
     * @param dynamicClasses The classes of the DL types.
     * @param ecoreModels The classes of the Ecore metamodels.
     */
    public ModelCandidates(final Space searchSpace, final FeatureBoundaries boundaries,
                           final DynamicEClassProvider dynamicClasses, final EcoreModels ecoreModels) {
        this(searchSpace, boundaries, dynamicClasses, ecoreModels, null);
    }

    /**
     * Creates the front-end without CDI, e.g., for tests.
     *
     * @param searchSpace The search space.
     * @param boundaries The boundaries of the attributes.
     * @param dynamicClasses The classes of the DL types.
     * @param ecoreModels The classes of the Ecore metamodels.
     * @param names The names of the marked attributes in the run, {@code null} for none.
     */
    public ModelCandidates(final Space searchSpace, final FeatureBoundaries boundaries,
                           final DynamicEClassProvider dynamicClasses, final EcoreModels ecoreModels,
                           final AttributeNames names) {
        this.searchSpace = searchSpace;
        this.boundaries = boundaries;
        this.dynamicClasses = dynamicClasses;
        this.ecoreModels = ecoreModels;
        this.names = names;
    }

    /**
     * @param settings The settings of a builder.
     * @param types The tables of the models without weights.
     * @return The names of the classes that the weights exclude although they end a branch (a
     *   tree of one object): the repairs of {@code 'maximum-depth'} and {@code 'maximum-size'},
     *   which insert the smallest subtrees without weights, can still create them.
     */
    public static List<String> excludedLeavesOf(final BuildSettings settings, final ModelTypes types) {
        final SubtypeWeights weights = settings.weights();
        if(weights.isEmpty()) {
            return List.of();
        }

        return types.classes()
                    .stream()
                    .filter(eClass -> types.minimumSize(eClass) == 1)
                    .filter(weights::excludes)
                    .map(EcoreModels::typeNameOf)
                    .toList();
    }

    /**
     * @return The features of the search space that hold models, in the order of the space.
     */
    public List<EReference> modelFeatures() {
        final List<EReference> models = new ArrayList<>();
        for(final EStructuralFeature feature : searchSpace) {
            if(feature instanceof EReference model) {
                models.add(model);
            }
        }

        return models;
    }

    /**
     * @return The value of the attribute of the configuration, empty if the attribute is optional
     *   and not set.
     */
    public static Optional<Object> optionalValue(final EObject configuration, final String name) {
        final Object value = valueIfSet(configuration, name);

        return Optional.ofNullable(value);
    }

    /**
     * @return The problems of the settings for the models whose roots have the given types: a
     *   missing optional probability, a depth or size limit below what a root needs, and the
     *   problems of the weights (names that are no class of the models, classes the weights leave
     *   without a concrete subtype or that cannot end any more).
     */
    public static List<String> problemsOfSettings(final BuildSettings settings, final ModelTypes unweighted,
                                                  final List<EClass> roots) {
        final SubtypeWeights weights = settings.weights();
        final List<String> problemsOfWeights = weights.problems(unweighted);
        final List<String> problems = new ArrayList<>(problemsOfWeights);
        if(!problems.isEmpty()) {
            return problems;
        }

        final ModelTypes types = unweighted.withWeights(weights);
        final List<String> unweightedProblems = unweighted.problems();
        types.problems()
             .stream()
             .filter(problem -> !unweightedProblems.contains(problem))
             .map(problem -> "with its 'subtype-weights', " + problem)
             .forEach(problems::add);

        if(settings.optionalProbability() == null && types.hasOptionalFeatures()) {
            problems.add("the models have optional attributes, so the 'method' needs an 'optional-probability'");
        }

        final TreeMethod method = settings.method();
        final int smallestDepthLimit = method.smallestDepthLimit();
        final long maximumSize = settings.maximumSize();
        for(final EClass root : roots) {
            final int depth = types.minimumDepthOfType(root);
            final long size = types.minimumSizeOfType(root);
            final String rootName = root.getName();

            final boolean isTooShallow = depth != ModelTypes.UNBOUNDED && depth > smallestDepthLimit;
            if(isTooShallow) {
                problems.add("a model of " + rootName + " needs a depth of at least " + depth
                             + ", but the 'method' allows " + smallestDepthLimit);
            }

            final boolean isTooSmall = depth != ModelTypes.UNBOUNDED && size > maximumSize;
            if(isTooSmall) {
                problems.add("a model of " + rootName + " needs at least " + size
                             + " objects, but 'maximum-size' is " + maximumSize);
            }
        }

        return problems;
    }

    private static int requiredInteger(final EObject configuration, final String name) {
        final EClass configurationClass = configuration.eClass();
        final EStructuralFeature feature = configurationClass.getEStructuralFeature(name);

        return (Integer) configuration.eGet(feature);
    }

    /**
     * @return The search space.
     */
    public Space searchSpace() {
        return searchSpace;
    }

    /**
     * @param method The configuration of a {@code 'tree-method'}.
     * @return The settings of the builder: the method, {@code 'maximum-size'},
     *   {@code 'optional-probability'} and {@code 'subtype-weights'}.
     */
    public static BuildSettings settingsOf(final EObject method) {
        final Integer maximumSize = (Integer) valueIfSet(method, "maximum-size");
        final Double optionalProbability = (Double) valueIfSet(method, "optional-probability");
        final long sizeLimit = maximumSize == null ? BuildSettings.NO_SIZE_LIMIT : maximumSize;

        final TreeMethod treeMethod = treeMethodOf(method);
        final SubtypeWeights weights = weightsOf(method);

        return new BuildSettings(treeMethod, sizeLimit, optionalProbability, weights);
    }

    private static TreeMethod treeMethodOf(final EObject method) {
        final String type = DynamicEClassProvider.dlTypeOf(method);
        final int maximumDepth = requiredInteger(method, "maximum-depth");

        return switch(type) {
            case "de.evoal.optimisation.core.grow" -> new TreeMethod.Grow(maximumDepth);
            case "de.evoal.optimisation.core.full" -> new TreeMethod.Full(maximumDepth);
            case "de.evoal.optimisation.core.ramped-half-and-half" -> {
                final int minimumDepth = requiredInteger(method, "minimum-depth");
                yield new TreeMethod.RampedHalfAndHalf(minimumDepth, maximumDepth);
            }
            default -> throw new IllegalArgumentException("Unknown tree method '" + type + "'.");
        };
    }

    /**
     * @return The tables of the classes of all models of the search space.
     */
    public ModelTypes types() {
        if(types == null) {
            final List<EClass> roots = modelFeatures().stream()
                                                      .map(EReference::getEReferenceType)
                                                      .toList();
            final ModelTypeSource dlTypes = new DlModelTypes(dynamicClasses);
            final ModelTypeSource ecoreTypes = new EcoreModelTypes(ecoreModels);
            final ModelTypeSource source = new ClassModelTypes(dlTypes, ecoreTypes);
            final ValueDrawer values = values();
            types = new ModelTypes(source, values, roots);
        }

        return types;
    }

    private static Object valueIfSet(final EObject configuration, final String name) {
        final EClass configurationClass = configuration.eClass();
        final EStructuralFeature feature = configurationClass.getEStructuralFeature(name);
        if(feature == null || !configuration.eIsSet(feature)) {
            return null;
        }

        return configuration.eGet(feature);
    }

    /**
     * @return Draws the values of the attributes within their boundaries, and the values of the
     *   marked string attributes from the names of the run.
     */
    public ValueDrawer values() {
        if(names == null) {
            return new ValueDrawer(boundaries);
        }

        return new ValueDrawer(boundaries, names);
    }

    /**
     * @return The {@code 'subtype-weights'} of a {@code 'tree-method'}, none if the attribute is
     *   not set.
     */
    private static SubtypeWeights weightsOf(final EObject method) {
        final Object configured = valueIfSet(method, "subtype-weights");
        if(!(configured instanceof List<?> entries) || entries.isEmpty()) {
            return SubtypeWeights.NONE;
        }

        final List<String> names = new ArrayList<>();
        final List<Double> weights = new ArrayList<>();
        for(final Object entry : entries) {
            // both attributes are required: eIsSet is false for a weight of 0.0, the EMF default
            final EObject weight = (EObject) entry;
            final EClass weightClass = weight.eClass();
            final EStructuralFeature subtypeFeature = weightClass.getEStructuralFeature("subtype");
            final EStructuralFeature weightFeature = weightClass.getEStructuralFeature("weight");
            final String subtype = (String) weight.eGet(subtypeFeature);
            final Number value = (Number) weight.eGet(weightFeature);
            final double weightValue = value.doubleValue();

            names.add(subtype);
            weights.add(weightValue);
        }

        return SubtypeWeights.of(names, weights);
    }

    /**
     * Asks the front-end of each class: the DL front-end for a class of a DL type, the Ecore
     *   front-end for every other class.
     *
     * @param dl The front-end of the DL types.
     * @param ecore The front-end of the Ecore metamodels.
     */
    private record ClassModelTypes(ModelTypeSource dl, ModelTypeSource ecore) implements ModelTypeSource {
        @Override
        public List<EClass> concreteSubtypesOf(final EClass type) {
            return sourceOf(type).concreteSubtypesOf(type);
        }

        @Override
        public boolean isOptional(final EStructuralFeature feature) {
            final EClass containingClass = feature.getEContainingClass();

            return sourceOf(containingClass).isOptional(feature);
        }

        private ModelTypeSource sourceOf(final EClass eClass) {
            final boolean isDlClass = DynamicEClassProvider.toClassDefinition(eClass)
                                                           .isPresent();

            return isDlClass ? dl : ecore;
        }
    }

    /**
     * The DL types answer which subtypes a type has and which attributes are optional.
     *
     * @param provider The provider of the classes of the DL types.
     */
    private record DlModelTypes(DynamicEClassProvider provider) implements ModelTypeSource {
        @Override
        public List<EClass> concreteSubtypesOf(final EClass type) {
            return provider.concreteSubclassesOf(type);
        }

        @Override
        public boolean isOptional(final EStructuralFeature feature) {
            return DynamicEClassProvider.isOptional(feature);
        }
    }
}
