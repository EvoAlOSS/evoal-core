package de.evoal.optimisation.main.statistics.memory;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import org.eclipse.emf.common.util.EMap;
import org.eclipse.emf.common.util.Enumerator;
import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;

import de.evoal.core.api.dynamic.EAnnotationHelper;
import de.evoal.core.api.ecore.info.FeatureBoundaries;
import de.evoal.core.api.ecore.misc.EClassifierHelper;
import de.evoal.core.api.ecore.models.EcoreModels;
import de.evoal.core.api.utils.TypedEObjects;
import de.evoal.languages.v202704.base.definitions.BaseDataDescription;
import de.evoal.languages.v202704.base.definitions.DataDescription;
import de.evoal.languages.v202704.base.definitions.ScaleType;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.optimisation.memory.Execution;
import de.evoal.models.v202704.optimisation.memory.FitnessComponentDefinition;
import de.evoal.models.v202704.optimisation.memory.Identity;
import de.evoal.models.v202704.optimisation.memory.Individual;
import de.evoal.models.v202704.optimisation.memory.IndividualRecord;
import de.evoal.models.v202704.optimisation.memory.Influence;
import de.evoal.models.v202704.optimisation.memory.Iteration;
import de.evoal.models.v202704.optimisation.memory.IterationStep;
import de.evoal.models.v202704.optimisation.memory.MetricDefinition;
import de.evoal.models.v202704.optimisation.memory.MetricKind;
import de.evoal.models.v202704.optimisation.memory.MetricScope;
import de.evoal.models.v202704.optimisation.memory.MetricValueType;
import de.evoal.models.v202704.optimisation.memory.Mutation;
import de.evoal.models.v202704.optimisation.memory.OrderedIterationStep;
import de.evoal.models.v202704.optimisation.memory.PropertyDefinition;
import de.evoal.models.v202704.optimisation.memory.PropertyScope;
import de.evoal.models.v202704.optimisation.memory.PropertyValueType;
import de.evoal.models.v202704.optimisation.memory.Rank;
import de.evoal.models.v202704.optimisation.memory.Recombination;
import de.evoal.models.v202704.optimisation.memory.Relationship;
import de.evoal.models.v202704.optimisation.memory.Replacement;
import de.evoal.models.v202704.optimisation.memory.ReproducibilityNote;
import de.evoal.models.v202704.optimisation.memory.UnorderedIterationStep;
import de.evoal.models.v202704.optimisation.model.Problem;
import de.evoal.models.v202704.optimisation.model.TargetGoal;

import de.evoal.optimisation.api.execution.EvaluationPosition;
import de.evoal.optimisation.api.fitness.Goal;
import de.evoal.optimisation.api.fitness.Goals;
import de.evoal.optimisation.api.statistics.writer.ModelToText;
import de.evoal.optimisation.api.statistics.writer.ModelToTextException;

/**
 * Converts the memory model of a run into the JSON documents of the memory model format
 *   (schemas in {@code de/evoal/optimisation/schemas/memory-model}, version
 *   {@value #FORMAT_VERSION}). The properties are created in a fixed order, so the same
 *   run always gives the same documents.
 * <p>
 * Numbers that JSON cannot represent ({@code NaN}, infinity) are written as the strings
 *   {@code "NaN"}, {@code "Infinity"} and {@code "-Infinity"}.
 * <p>
 * The models of structured search data that have a model-to-text transformation
 *   ({@link ModelToText}) are also written as readable texts: as {@code texts} of the individual,
 *   keyed by the name of the data, in the order of the search space. Only the input has texts,
 *   wherever an individual is written (members, outputs of steps, the best individual so far),
 *   and an unset optional model has none. The texts of an individual are kept by its id until
 *   the next iteration, so an individual that several iterations write is transformed once. The
 *   same id implies the same input: the run kernel carries a member into the next iteration
 *   under its id with the same input object ({@code OptimisationRun.stubOf}).
 * <p>
 * A transformation that fails on a model, with a {@link ModelToTextException}, any runtime
 *   exception or a stack overflow (e.g. a recursive template on a deep tree), gives no text for
 *   this model. The failure is logged once per data, since a
 *   converter is created for every run, and the run goes on: no exception of a transformation
 *   leaves this class.
 */
@Slf4j
public class MemoryModelJson {
    /**
     * The version of the format, the EvoAl release that defined it.
     */
    public static final String FORMAT_VERSION = "2027.4.0";

    /**
     * Creates the JSON nodes.
     */
    private static final JsonNodeFactory NODES = JsonNodeFactory.instance;

    /**
     * Finds the data descriptions of the features, which declare their scale.
     */
    private final EAnnotationHelper annotationHelper;

    /**
     * Converts the configurations of the algorithm, the optimisation function, the
     *   statistics writers, target distances and fitness steps.
     */
    private final ConfigurationJson configurations;

    /**
     * The names of the data whose transformation failed, each logged once.
     */
    private final Set<String> failedTexts = new HashSet<>();

    /**
     * The model-to-text transformations by the name of their structured search data.
     */
    private final Map<String, ModelToText> texts;

    /**
     * The texts of the individuals of the last written iteration, by their id.
     */
    private Map<Integer, Map<String, String>> textsOfLastIteration = Map.of();

    /**
     * Creates a converter that writes no texts.
     *
     * @param annotationHelper Finds the data descriptions of the features.
     * @param configurations Converts the configurations of the run.
     */
    public MemoryModelJson(final @NonNull EAnnotationHelper annotationHelper,
                           final @NonNull ConfigurationJson configurations) {
        this(annotationHelper, configurations, Map.of());
    }

    /**
     * @param annotationHelper Finds the data descriptions of the features.
     * @param configurations Converts the configurations of the run.
     * @param texts The model-to-text transformations by the name of their structured search
     *   data, whose texts are written as {@code texts} of the individuals.
     */
    public MemoryModelJson(final @NonNull EAnnotationHelper annotationHelper,
                           final @NonNull ConfigurationJson configurations,
                           final @NonNull Map<String, ModelToText> texts) {
        this.annotationHelper = annotationHelper;
        this.configurations = configurations;
        this.texts = Map.copyOf(texts);
    }

    /**
     * Adds the declared bounds of the feature, if there are any.
     */
    private static void addBounds(final ObjectNode featureNode, final EStructuralFeature feature) {
        final Optional<EAnnotation> annotation = FeatureBoundaries.annotationOf(feature);
        if(annotation.isEmpty()) {
            return;
        }

        final EAnnotation boundary = annotation.get();
        toBound(feature, boundary, FeatureBoundaries.LOWER, FeatureBoundaries.LOWER_INCLUSIVE)
                .ifPresent(bound -> featureNode.set("lowerBound", bound));
        toBound(feature, boundary, FeatureBoundaries.UPPER, FeatureBoundaries.UPPER_INCLUSIVE)
                .ifPresent(bound -> featureNode.set("upperBound", bound));
    }

    /**
     * Adds the repetition and, if target points are used, the target index.
     */
    private static void addEvaluationPosition(final ObjectNode setup, final EvaluationPosition position) {
        final int repetition = position.repetition();
        setup.put("repetition", repetition);

        if(position.hasTarget()) {
            final int target = position.target();
            setup.put("target", target);
        }
    }

    /**
     * Adds the properties, keyed by property name in the order they were recorded, as
     *   {@code "properties"}. Nothing is added if there are none.
     */
    private static void addProperties(final ObjectNode node, final EMap<String, Object> properties) {
        if(properties.isEmpty()) {
            return;
        }

        final ObjectNode propertiesNode = node.putObject("properties");
        for(final Map.Entry<String, Object> entry : properties) {
            final String name = entry.getKey();
            final Object value = entry.getValue();
            final JsonNode valueNode = toPropertyValue(value);
            propertiesNode.set(name, valueNode);
        }
    }

    /**
     * Adds the components whose results may not be reproducible on other platforms, if there
     *   are any.
     */
    private static void addReproducibility(final ObjectNode setupNode, final List<ReproducibilityNote> notes) {
        if(notes.isEmpty()) {
            return;
        }

        final ArrayNode reproducibility = setupNode.putArray("reproducibility");
        for(final ReproducibilityNote note : notes) {
            final ObjectNode noteNode = reproducibility.addObject();
            final String component = note.getComponent();
            noteNode.put("component", component);

            final String reason = note.getReason();
            noteNode.put("reason", reason);
        }
    }

    /**
     * Adds the individual to the individuals of the iteration, unless an individual with the
     *   same id is already collected.
     *
     * @throws IllegalStateException if the already collected individual has other values.
     */
    private static void collect(final Map<Integer, IndividualRecord> individuals, final IndividualRecord individual) {
        final int id = individual.getId();
        final IndividualRecord collected = individuals.putIfAbsent(id, individual);
        if(collected == null || collected == individual) {
            return;
        }

        final TypedEObject collectedInput = collected.getInput();
        final TypedEObject input = individual.getInput();
        final boolean sameInput = haveSameValues(collectedInput, input);

        final TypedEObject collectedOutput = collected.getOutput();
        final TypedEObject output = individual.getOutput();
        final boolean sameOutput = haveSameValues(collectedOutput, output);

        final List<Double> collectedFitness = collected.getFitness();
        final List<Double> fitness = individual.getFitness();
        final boolean sameFitness = collectedFitness.equals(fitness);
        if(!sameInput || !sameOutput || !sameFitness) {
            throw new IllegalStateException("The iteration contains two different individuals with the id "
                                            + individual.getId() + ".");
        }
    }

    /**
     * @param withSteps Whether the individuals of the steps belong to the iteration (the steps
     *   version) or only the members of its ranks (the final version).
     * @param additional An individual that is written after them, {@code null} for none.
     * @return The individuals of the iteration, each once, in the order of their first
     *   occurrence: in the steps version first the ones of the steps, which refer to their
     *   direct predecessors, then the ones of the ranks, and the additional individual last.
     */
    private static Collection<IndividualRecord> collectIndividuals(final Iteration iteration, final boolean withSteps,
                                                                   final IndividualRecord additional) {
        final Map<Integer, IndividualRecord> individuals = new LinkedHashMap<>();

        final Stream<IndividualRecord> fromSteps = withSteps
                ? iteration.getSteps()
                           .stream()
                           .flatMap(MemoryModelJson::individualsOf)
                : Stream.empty();
        final Stream<IndividualRecord> fromRanks = iteration.getRanks()
                                                            .stream()
                                                            .map(Rank::getMembers)
                                                            .flatMap(List::stream);
        final Stream<IndividualRecord> fromStepsAndRanks = Stream.concat(fromSteps, fromRanks);
        final Stream<IndividualRecord> fromAdditional = Stream.ofNullable(additional);

        Stream.concat(fromStepsAndRanks, fromAdditional)
              .forEach(individual -> collect(individuals, individual));

        return individuals.values();
    }

    /**
     * @return The configuration of the distance of the target goal.
     * @throws IllegalStateException if the problem has no target goal for the objective.
     */
    private static EObject distanceOf(final Problem problem, final Goal.Target target) {
        return problem.getGoals()
                      .stream()
                      .filter(goal -> goal.getData() == target.objective())
                      .filter(TargetGoal.class::isInstance)
                      .map(TargetGoal.class::cast)
                      .map(TargetGoal::getDistance)
                      .findFirst()
                      .orElseThrow(() -> new IllegalStateException("The problem has no target goal for '"
                                                                   + target.name() + "'."));
    }

    /**
     * @return Whether both values are missing or have the same values.
     */
    private static boolean haveSameValues(final TypedEObject first, final TypedEObject second) {
        final boolean bothMissing = first == null && second == null;
        if(bothMissing) {
            return true;
        }

        final boolean oneMissing = first == null || second == null;
        if(oneMissing) {
            return false;
        }

        return TypedEObjects.haveSameValues(first, second);
    }

    /**
     * @return The individuals the step refers to.
     */
    private static Stream<IndividualRecord> individualsOf(final IterationStep step) {
        return switch(step) {
            case OrderedIterationStep ordered -> ordered.getRanks()
                                                        .stream()
                                                        .map(Rank::getMembers)
                                                        .flatMap(List::stream);
            case UnorderedIterationStep unordered -> unordered.getIndividuals()
                                                              .stream();
            default -> throw new IllegalStateException("Unsupported iteration step " + step.eClass().getName() + ".");
        };
    }

    /**
     * @return The name of the enum literal in lower case, e.g. {@code counter} for
     *   {@code Counter}.
     */
    private static String lowerCaseNameOf(final Enumerator literal) {
        return literal.getName().toLowerCase(Locale.ROOT);
    }

    /**
     * @return A new document that starts with the format version.
     */
    private static ObjectNode newDocument() {
        final ObjectNode document = NODES.objectNode();
        document.put("formatVersion", FORMAT_VERSION);

        return document;
    }

    /**
     * @return The id of the individual that holds the other relationship of the recombination.
     *
     * @throws IllegalStateException if the recombination has no partner.
     */
    private static int partnerOf(final Recombination recombination) {
        final Recombination other = recombination.getOther();
        final EObject partner = other == null ? null : other.eContainer();

        if(partner instanceof Individual individual) {
            return individual.getId();
        }

        throw new IllegalStateException("A recombination has no partner individual.");
    }

    /**
     * Adds the description of the step, empty if it has none.
     */
    private static void putDescription(final ObjectNode stepNode, final IterationStep step) {
        final String declaredDescription = step.getDescription();
        final String description = Objects.requireNonNullElse(declaredDescription, "");
        stepNode.put("description", description);
    }

    /**
     * Logs the failure of the transformation of the data, once per data.
     */
    private void reportFailedText(final String data, final int id, final Throwable failure) {
        final boolean firstFailure = failedTexts.add(data);
        if(!firstFailure) {
            return;
        }

        log.error("The memory model writes no text of the model of '{}' of individual {}, since its model-to-text "
                  + "transformation failed. Further failures of '{}' in this run are not logged.",
                  data, id, data, failure);
    }

    /**
     * @return The scale of the feature's data description, if it declares one.
     */
    private Optional<String> scaleOf(final EStructuralFeature feature) {
        final Optional<DataDescription> description = annotationHelper.dataDescriptionOf(feature);

        return description.filter(BaseDataDescription.class::isInstance)
                          .map(BaseDataDescription.class::cast)
                          .map(BaseDataDescription::getScale)
                          .filter(scale -> scale != ScaleType.UNKNOWN)
                          .map(ScaleType::getLiteral);
    }

    /**
     * @param textsOfIteration The texts of the individuals of the iteration, by their id.
     * @return The texts of the models of the individual by data name, empty if there are none:
     *   those of the last iteration if it held the individual, otherwise the transformed models.
     *   They are added to the texts of the iteration.
     */
    private Map<String, String> textsOf(final IndividualRecord individual,
                                        final Map<Integer, Map<String, String>> textsOfIteration) {
        if(texts.isEmpty()) {
            return Map.of();
        }

        final int id = individual.getId();
        final Map<String, String> known = textsOfLastIteration.get(id);
        final Map<String, String> textsOfIndividual = known != null ? known : toTexts(individual);
        textsOfIteration.put(id, textsOfIndividual);

        return textsOfIndividual;
    }

    /**
     * @return The bound, or empty if the feature declares no bound on this side.
     *
     * @param boundary The annotation with the declared bounds of the feature.
     * @param valueKey The key of the bound's value.
     * @param inclusiveKey The key that tells whether the bound is included.
     */
    private static Optional<ObjectNode> toBound(final EStructuralFeature feature,
                                                final EAnnotation boundary,
                                                final String valueKey,
                                                final String inclusiveKey) {
        final String literal = boundary.getDetails()
                                       .get(valueKey);
        if(literal == null) {
            return Optional.empty();
        }

        final EDataType type = (EDataType) feature.getEType();
        final Object value = EcoreUtil.createFromString(type, literal);
        final String inclusiveLiteral = boundary.getDetails()
                                                .get(inclusiveKey);
        final boolean inclusive = Boolean.parseBoolean(inclusiveLiteral);
        final JsonNode valueNode = ModelTrees.toNumber((Number) value);

        final ObjectNode bound = NODES.objectNode();
        bound.set("value", valueNode);
        bound.put("inclusive", inclusive);

        return Optional.of(bound);
    }

    /**
     * @return The document {@code execution-finished.json}.
     *
     * @param numberOfIterations The number of written iteration files.
     * @param best The ids of the best individuals of the last iteration.
     * @param execution The execution with the final execution metrics.
     */
    public ObjectNode toExecutionFinished(final int numberOfIterations,
                                          final List<Integer> best,
                                          final Execution execution) {
        final ObjectNode document = newDocument();
        document.put("numberOfIterations", numberOfIterations);

        final ArrayNode bestIds = document.putArray("best");
        best.forEach(bestIds::add);

        final EMap<String, Number> metricValues = execution.getMetrics();
        final ObjectNode metrics = toMetrics(metricValues);
        document.set("metrics", metrics);

        return document;
    }

    /**
     * @return The document {@code execution-information.json}.
     *
     * @param problem The optimisation problem with its optimisation function.
     * @param goals The goals of the problem, with the targets of the run resolved.
     * @param algorithm The configuration of the algorithm.
     * @param documentation The configurations of the statistics writers, in the order they
     *   are used (those of the problem first).
     * @param fitnessSteps The configurations of the steps in {@code 'fitness-pipeline'}, in
     *   their order.
     * @param execution The execution with the complete metric definitions and the fitness
     *   components.
     * @param setup What is needed to repeat the run.
     * @param citations The BibTeX keys of the literature of the configuration, as in
     *   {@code citations.bib}.
     */
    public ObjectNode toExecutionInformation(final Problem problem,
                                             final Goals goals,
                                             final EObject algorithm,
                                             final List<? extends EObject> documentation,
                                             final List<? extends EObject> fitnessSteps,
                                             final Execution execution,
                                             final RunSetup setup,
                                             final List<String> citations) {
        final ObjectNode document = newDocument();

        final ObjectNode problemNode = toProblem(problem, goals);
        document.set("problem", problemNode);

        final ObjectNode algorithmNode = configurations.toConfiguration(algorithm);
        document.set("algorithm", algorithmNode);

        final ArrayNode documentationNodes = document.putArray("documentation");
        documentation.stream()
                     .map(configurations::toConfiguration)
                     .forEach(documentationNodes::add);

        final ArrayNode citationNodes = document.putArray("citations");
        citations.forEach(citationNodes::add);

        final EClass searchClass = problem.getSearchSpace();
        final ArrayNode searchSpace = toFeatures(searchClass);
        document.set("searchSpace", searchSpace);

        final EClass optimisationClass = problem.getOptimisationSpace();
        final ArrayNode optimisationSpace = toFeatures(optimisationClass);
        document.set("optimisationSpace", optimisationSpace);

        final List<FitnessComponentDefinition> components = execution.getFitnessComponents();
        final ObjectNode fitness = toFitness(components, fitnessSteps);
        document.set("fitness", fitness);

        final ArrayNode metricDefinitions = document.putArray("metricDefinitions");
        execution.getMetricDefinitions()
                 .stream()
                 .map(MemoryModelJson::toMetricDefinition)
                 .forEach(metricDefinitions::add);

        if(!execution.getPropertyDefinitions().isEmpty()) {
            final ArrayNode propertyDefinitions = document.putArray("propertyDefinitions");
            execution.getPropertyDefinitions()
                     .stream()
                     .map(MemoryModelJson::toPropertyDefinition)
                     .forEach(propertyDefinitions::add);
        }

        final ObjectNode setupNode = toSetup(setup);
        final List<ReproducibilityNote> notes = execution.getReproducibilityNotes();
        addReproducibility(setupNode, notes);
        document.set("setup", setupNode);

        return document;
    }

    /**
     * @return The feature with its name, type, scale (if declared) and bounds (if declared). An
     *   enum feature also with the literals of its enum in their order, a model feature
     *   (structured data) with the type name of its root ({@link EcoreModels#typeNameOf}).
     */
    private ObjectNode toFeature(final EStructuralFeature feature) {
        final ObjectNode featureNode = NODES.objectNode();
        final String name = feature.getName();
        featureNode.put("name", name);

        final String type = toFeatureType(feature);
        featureNode.put("type", type);

        if(feature instanceof EReference reference) {
            final EClass root = reference.getEReferenceType();
            final String modelType = EcoreModels.typeNameOf(root);
            featureNode.put("modelType", modelType);
        }

        if(feature.getEType() instanceof EEnum eEnum) {
            final ArrayNode literals = featureNode.putArray("literals");
            eEnum.getELiterals()
                 .stream()
                 .map(EEnumLiteral::getName)
                 .forEach(literals::add);
        }

        scaleOf(feature).ifPresent(scale -> featureNode.put("scale", scale));
        addBounds(featureNode, feature);

        return featureNode;
    }

    /**
     * @return The features of the space in declaration order.
     */
    private ArrayNode toFeatures(final EClass space) {
        final ArrayNode features = NODES.arrayNode();
        space.getEAllStructuralFeatures()
             .stream()
             .map(this::toFeature)
             .forEach(features::add);

        return features;
    }

    /**
     * @return The type of the feature in the format: boolean, integer, real, string, enum, or model
     *   for structured data.
     */
    private static String toFeatureType(final EStructuralFeature feature) {
        final EClassifier type = feature.getEType();

        if(feature instanceof EReference) {
            return "model";
        } else if(EClassifierHelper.isBoolean(type)) {
            return "boolean";
        } else if(EClassifierHelper.isLongOrShorter(type)) {
            return "integer";
        } else if(EClassifierHelper.isReal(type)) {
            return "real";
        } else if(EClassifierHelper.isString(type)) {
            return "string";
        } else if(type instanceof EEnum) {
            return "enum";
        }

        throw new IllegalStateException("The data '" + feature.getName() + "' has the unsupported type "
                                        + type.getName() + ".");
    }

    /**
     * @return The fitness description: the components in the order of the fitness values
     *   and the configured steps. The direction step always runs first and follows from the
     *   goals, so it is not listed.
     */
    private ObjectNode toFitness(final List<FitnessComponentDefinition> components,
                                 final List<? extends EObject> steps) {
        final ObjectNode fitnessNode = NODES.objectNode();

        final ArrayNode componentNodes = fitnessNode.putArray("components");
        components.stream()
                  .map(MemoryModelJson::toFitnessComponent)
                  .forEach(componentNodes::add);

        final ArrayNode stepNodes = fitnessNode.putArray("steps");
        steps.stream()
             .map(configurations::toConfiguration)
             .forEach(stepNodes::add);

        return fitnessNode;
    }

    /**
     * @return The component with its name and, if it was derived from a goal, the goal's
     *   objective.
     */
    private static ObjectNode toFitnessComponent(final FitnessComponentDefinition component) {
        final ObjectNode componentNode = NODES.objectNode();
        final String name = component.getName();
        componentNode.put("name", name);

        final EStructuralFeature objective = component.getObjective();
        if(objective != null) {
            final String goal = objective.getName();
            componentNode.put("goal", goal);
        }

        return componentNode;
    }

    /**
     * @return The goal: its feature, direction and, for a target goal, the target value of
     *   the run and the configuration of its distance.
     */
    private ObjectNode toGoal(final Goal goal, final Problem problem) {
        final ObjectNode goalNode = NODES.objectNode();
        final String feature = goal.name();
        goalNode.put("feature", feature);

        switch(goal) {
            case Goal.Maximise maximise -> goalNode.put("direction", "maximise");
            case Goal.Minimise minimise -> goalNode.put("direction", "minimise");
            case Goal.Target target -> {
                goalNode.put("direction", "target");
                final double targetValue = target.target();
                final JsonNode targetNode = ModelTrees.toValue(targetValue);
                goalNode.set("target", targetNode);

                final EObject distance = distanceOf(problem, target);
                final ObjectNode distanceNode = configurations.toConfiguration(distance);
                goalNode.set("distance", distanceNode);
            }
        }

        return goalNode;
    }

    /**
     * @return The ids of the individuals.
     */
    private static ArrayNode toIds(final List<? extends Individual> individuals) {
        final ArrayNode ids = NODES.arrayNode();
        individuals.stream()
                   .map(Individual::getId)
                   .forEach(ids::add);

        return ids;
    }

    /**
     * @param textsOfIteration The texts of the individuals of the iteration, by their id, to
     *   which the texts of the individual are added.
     * @return The individual with its id, values, the texts of its models (if any), fitness and
     *   relationships. The output is empty if it was not evaluated, e.g., because the evaluation
     *   budget ran out.
     */
    private ObjectNode toIndividual(final IndividualRecord individual,
                                    final Map<Integer, Map<String, String>> textsOfIteration) {
        final ObjectNode individualNode = NODES.objectNode();
        final int id = individual.getId();
        individualNode.put("id", id);

        final TypedEObject inputValues = individual.getInput();
        final ObjectNode input = toValues(inputValues);
        individualNode.set("input", input);

        final TypedEObject outputValues = individual.getOutput();
        final ObjectNode output = toValues(outputValues);
        individualNode.set("output", output);

        final Map<String, String> textsOfIndividual = textsOf(individual, textsOfIteration);
        if(!textsOfIndividual.isEmpty()) {
            final ObjectNode textsNode = individualNode.putObject("texts");
            textsOfIndividual.forEach(textsNode::put);
        }

        final ArrayNode fitness = individualNode.putArray("fitness");
        individual.getFitness()
                  .stream()
                  .map(ModelTrees::toNumber)
                  .forEach(fitness::add);

        final ArrayNode relationships = individualNode.putArray("relationships");
        individual.getRelationships()
                  .stream()
                  .map(MemoryModelJson::toRelationship)
                  .forEach(relationships::add);

        final EMap<String, Object> properties = individual.getProperties();
        addProperties(individualNode, properties);

        return individualNode;
    }

    /**
     * @return The document {@code iteration-<number>.json}.
     */
    public ObjectNode toIteration(final Iteration iteration) {
        return toIteration(iteration, true);
    }

    /**
     * @param iteration The iteration.
     * @param withSteps Whether the steps version is written: the executed steps with their
     *   outputs, and all individuals of the iteration with their relationships to their direct
     *   predecessors. Otherwise, the final version: the steps are empty, and the individuals are
     *   the members, related to the individuals of the previous iteration.
     * @return The iteration file.
     */
    public ObjectNode toIteration(final Iteration iteration, final boolean withSteps) {
        return toIteration(iteration, withSteps, null);
    }

    /**
     * @param iteration The iteration.
     * @param withSteps Whether the steps version is written (see
     *   {@link #toIteration(Iteration, boolean)}).
     * @param additional An individual that is written after the individuals of the iteration
     *   although it is neither a member nor an output of a step of the written version, e.g.,
     *   in the final version the best individual so far that no earlier file contains,
     *   {@code null} for none.
     * @return The iteration file.
     */
    public ObjectNode toIteration(final Iteration iteration,
                                  final boolean withSteps,
                                  final IndividualRecord additional) {
        final ObjectNode document = newDocument();
        final int number = iteration.getNumber();
        document.put("number", number);

        final ArrayNode individuals = document.putArray("individuals");
        final Collection<IndividualRecord> collected = collectIndividuals(iteration, withSteps, additional);
        final Map<Integer, Map<String, String>> textsOfIteration = new HashMap<>();
        collected.stream()
                 .map(individual -> toIndividual(individual, textsOfIteration))
                 .forEach(individuals::add);
        textsOfLastIteration = textsOfIteration;

        final ArrayNode steps = document.putArray("steps");
        if(withSteps) {
            iteration.getSteps()
                     .stream()
                     .map(MemoryModelJson::toStep)
                     .forEach(steps::add);
        }

        final List<Rank> rankList = iteration.getRanks();
        final ArrayNode ranks = toRanks(rankList);
        document.set("ranks", ranks);

        // the best individual can belong to an earlier iteration, so it is written as id only
        // (the memory model writer adds it to the individuals if no file contains it yet)
        final Individual bestSoFar = iteration.getBestSoFar();
        if(bestSoFar != null) {
            final int bestSoFarId = bestSoFar.getId();
            document.put("bestSoFar", bestSoFarId);
        }

        final EMap<String, Number> metricValues = iteration.getMetrics();
        final ObjectNode metrics = toMetrics(metricValues);
        document.set("metrics", metrics);

        return document;
    }

    /**
     * @return The definition of a metric.
     */
    private static ObjectNode toMetricDefinition(final MetricDefinition definition) {
        final ObjectNode definitionNode = NODES.objectNode();
        final String name = definition.getName();
        definitionNode.put("name", name);

        final MetricKind kindLiteral = definition.getKind();
        final String kind = lowerCaseNameOf(kindLiteral);
        definitionNode.put("kind", kind);

        final MetricValueType valueTypeLiteral = definition.getValueType();
        final String valueType = lowerCaseNameOf(valueTypeLiteral);
        definitionNode.put("valueType", valueType);

        final MetricScope scopeLiteral = definition.getScope();
        final String scope = lowerCaseNameOf(scopeLiteral);
        definitionNode.put("scope", scope);

        final String declaredDescription = definition.getDescription();
        final String description = Objects.requireNonNullElse(declaredDescription, "");
        definitionNode.put("description", description);

        return definitionNode;
    }

    /**
     * @return The values of the metrics, keyed by metric name, in the order they were recorded.
     */
    private static ObjectNode toMetrics(final EMap<String, Number> metrics) {
        final ObjectNode metricsNode = NODES.objectNode();
        for(final Map.Entry<String, Number> entry : metrics) {
            final String name = entry.getKey();
            final Number value = entry.getValue();
            final JsonNode valueNode = ModelTrees.toNumber(value);
            metricsNode.set(name, valueNode);
        }

        return metricsNode;
    }

    /**
     * @return The problem with its name, goals, the configuration of its optimisation
     *   function and, if the problem gives any, its data ({@code given} in OL).
     * @throws IllegalStateException if the problem has no optimisation function.
     */
    private ObjectNode toProblem(final Problem problem, final Goals goals) {
        final ObjectNode problemNode = NODES.objectNode();
        final String name = problem.getName();
        problemNode.put("name", name);

        final ArrayNode goalNodes = problemNode.putArray("goals");
        goals.goals()
             .stream()
             .map(goal -> toGoal(goal, problem))
             .forEach(goalNodes::add);

        final EObject function = problem.getOptimisationFunction();
        if(function == null) {
            throw new IllegalStateException("The problem '" + name + "' has no optimisation function.");
        }

        final ObjectNode functionNode = configurations.toConfiguration(function);
        problemNode.set("function", functionNode);

        final EObject problemData = problem.getProblemData();
        if(problemData != null) {
            final ObjectNode problemDataNode = configurations.toConfiguration(problemData);
            problemNode.set("problemData", problemDataNode);
        }

        return problemNode;
    }

    /**
     * @return The definition of a property.
     */
    private static ObjectNode toPropertyDefinition(final PropertyDefinition definition) {
        final ObjectNode definitionNode = NODES.objectNode();
        final String name = definition.getName();
        definitionNode.put("name", name);

        final PropertyScope scopeLiteral = definition.getScope();
        final String scope = lowerCaseNameOf(scopeLiteral);
        definitionNode.put("scope", scope);

        final PropertyValueType valueTypeLiteral = definition.getValueType();
        final String valueType = lowerCaseNameOf(valueTypeLiteral);
        definitionNode.put("valueType", valueType);

        final boolean list = definition.isList();
        definitionNode.put("list", list);

        final String declaredDescription = definition.getDescription();
        final String description = Objects.requireNonNullElse(declaredDescription, "");
        definitionNode.put("description", description);

        return definitionNode;
    }

    /**
     * @return The property value as a JSON value, a list as an array.
     */
    private static JsonNode toPropertyValue(final Object value) {
        return switch(value) {
            case Number number -> ModelTrees.toNumber(number);
            case String text -> NODES.stringNode(text);
            case Boolean truth -> NODES.booleanNode(truth);
            case List<?> values -> {
                final ArrayNode array = NODES.arrayNode();
                values.stream()
                      .map(MemoryModelJson::toPropertyValue)
                      .forEach(array::add);
                yield array;
            }
            default -> throw new IllegalStateException("Unsupported property value type "
                                                       + value.getClass().getName() + ".");
        };
    }

    /**
     * @return The rank with its number and the ids of its members.
     */
    private static ObjectNode toRank(final Rank rank) {
        final ObjectNode rankNode = NODES.objectNode();
        final int number = rank.getNumber();
        rankNode.put("number", number);

        final List<IndividualRecord> members = rank.getMembers();
        final ArrayNode memberIds = toIds(members);
        rankNode.set("members", memberIds);

        return rankNode;
    }

    /**
     * @return The ranks with their numbers and the ids of their members.
     */
    private static ArrayNode toRanks(final List<Rank> ranks) {
        final ArrayNode ranksNode = NODES.arrayNode();
        ranks.stream()
             .map(MemoryModelJson::toRank)
             .forEach(ranksNode::add);

        return ranksNode;
    }

    /**
     * @return The relationship with its kind, the ids of its targets and, for a recombination
     *   with a recorded sibling, the id of its partner.
     */
    private static ObjectNode toRelationship(final Relationship relationship) {
        final ObjectNode relationshipNode = NODES.objectNode();

        switch(relationship) {
            case Identity identity -> relationshipNode.put("kind", "identity");
            case Mutation mutation -> relationshipNode.put("kind", "mutation");
            case Recombination recombination -> relationshipNode.put("kind", "recombination");
            case Replacement replacement -> relationshipNode.put("kind", "replacement");
            case Influence influence -> relationshipNode.put("kind", "influence");
            default -> throw new IllegalStateException("Unsupported relationship "
                                                       + relationship.eClass().getName() + ".");
        }

        final List<Individual> targets = relationship.getTarget();
        final ArrayNode targetIds = toIds(targets);
        relationshipNode.set("targets", targetIds);

        if(relationship instanceof Recombination recombination && recombination.getOther() != null) {
            final int partner = partnerOf(recombination);
            relationshipNode.put("partner", partner);
        }

        final EMap<String, Object> properties = relationship.getProperties();
        addProperties(relationshipNode, properties);

        return relationshipNode;
    }

    /**
     * @return The setup of the run: EvoAl version, seed (as a string, since it may exceed the
     *   integers that every JSON reader represents exactly), run and, in the evaluation setup,
     *   repetition and target.
     */
    private static ObjectNode toSetup(final RunSetup setup) {
        final ObjectNode setupNode = NODES.objectNode();
        final String evoalVersion = setup.evoalVersion();
        setupNode.put("evoalVersion", evoalVersion);

        final long seedValue = setup.seed();
        final String seed = Long.toString(seedValue);
        setupNode.put("seed", seed);

        final long run = setup.run();
        setupNode.put("run", run);

        final EvaluationPosition position = setup.evaluationPosition();
        if(position != null) {
            addEvaluationPosition(setupNode, position);
        }

        return setupNode;
    }

    /**
     * @return The step with its kind, description and its ranks or individuals.
     */
    private static ObjectNode toStep(final IterationStep step) {
        final ObjectNode stepNode = NODES.objectNode();

        switch(step) {
            case OrderedIterationStep ordered -> {
                stepNode.put("kind", "ordered");
                putDescription(stepNode, step);

                final List<Rank> rankList = ordered.getRanks();
                final ArrayNode ranks = toRanks(rankList);
                stepNode.set("ranks", ranks);
            }
            case UnorderedIterationStep unordered -> {
                stepNode.put("kind", "unordered");
                putDescription(stepNode, step);

                final List<IndividualRecord> individualList = unordered.getIndividuals();
                final ArrayNode individuals = toIds(individualList);
                stepNode.set("individuals", individuals);
            }
            default -> throw new IllegalStateException("Unsupported iteration step " + step.eClass().getName()
                                                       + ".");
        }

        return stepNode;
    }

    /**
     * @return The text of the model, empty if the transformation failed (see
     *   {@link #reportFailedText}), also with a stack overflow, e.g. of a recursive template on a
     *   deep tree, after which the stack is unwound.
     */
    private Optional<String> toText(final String data,
                                    final ModelToText transformation,
                                    final EObject model,
                                    final int id) {
        try {
            final String text = transformation.transform(model);

            return Optional.ofNullable(text);
        } catch(final ModelToTextException | RuntimeException | StackOverflowError e) {
            reportFailedText(data, id, e);

            return Optional.empty();
        }
    }

    /**
     * @return The texts of the models of the input of the individual that have a
     *   transformation, by data name in the order of the search space. An unset model has no
     *   text.
     */
    private Map<String, String> toTexts(final IndividualRecord individual) {
        final Map<String, String> textsOfIndividual = new LinkedHashMap<>();
        final TypedEObject input = individual.getInput();
        if(input == null) {
            return textsOfIndividual;
        }

        final int id = individual.getId();
        for(final EStructuralFeature feature : input.eClass().getEAllStructuralFeatures()) {
            final String data = feature.getName();
            final ModelToText transformation = texts.get(data);
            final Object value = input.eGet(feature);
            if(transformation == null || !(value instanceof EObject model)) {
                continue;
            }

            toText(data, transformation, model, id).ifPresent(text -> textsOfIndividual.put(data, text));
        }

        return textsOfIndividual;
    }

    /**
     * @return The values of all features of the object's space, keyed by feature name, empty if
     *   there is no object (e.g., an individual that is not evaluated).
     */
    private static ObjectNode toValues(final TypedEObject values) {
        final ObjectNode valuesNode = NODES.objectNode();
        if(values == null) {
            return valuesNode;
        }

        for(final EStructuralFeature feature : values.eClass().getEAllStructuralFeatures()) {
            final String name = feature.getName();
            final JsonNode valueNode = valueOf(values, feature);
            valuesNode.set(name, valueNode);
        }

        return valuesNode;
    }

    /**
     * @return The value of the feature, {@code null} if it has no value. {@code eIsSet} is only
     *   used for enums, since it can be {@code false} for values equal to the default (e.g.
     *   {@code 0.0}), and the value of an unset enum is its first literal.
     */
    private static JsonNode valueOf(final TypedEObject values, final EStructuralFeature feature) {
        final boolean missing = feature.getEType() instanceof EEnum && !values.eIsSet(feature);
        final Object value = missing ? null : values.eGet(feature);

        return ModelTrees.toValue(value);
    }
}
