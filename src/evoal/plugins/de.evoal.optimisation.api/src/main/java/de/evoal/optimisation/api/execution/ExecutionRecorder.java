package de.evoal.optimisation.api.execution;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.inject.Any;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;

import lombok.Getter;

import de.evoal.core.api.cdi.RunScoped;
import de.evoal.core.api.reproducibility.ReproducibilityProtocol;
import de.evoal.models.v202704.optimisation.memory.Execution;
import de.evoal.models.v202704.optimisation.memory.FitnessComponentDefinition;
import de.evoal.models.v202704.optimisation.memory.Iteration;
import de.evoal.models.v202704.optimisation.memory.MemoryFactory;
import de.evoal.models.v202704.optimisation.memory.MetricDefinition;
import de.evoal.models.v202704.optimisation.memory.MetricScope;
import de.evoal.models.v202704.optimisation.memory.PropertyDefinition;
import de.evoal.models.v202704.optimisation.memory.PropertyScope;
import de.evoal.models.v202704.optimisation.memory.PropertyValueType;
import de.evoal.models.v202704.optimisation.memory.ReproducibilityNote;

import de.evoal.optimisation.api.fitness.FitnessComponent;
import de.evoal.optimisation.api.fitness.FitnessLayout;
import de.evoal.optimisation.api.fitness.Goal;

/**
 * Records the description of the current run: the metrics it records
 *   ({@link Execution#getMetricDefinitions()}), the values of its execution metrics
 *   ({@link Execution#getMetrics()}), the properties of its individuals and relationships
 *   ({@link Execution#getPropertyDefinitions()}) and the components of the fitness of its
 *   individuals ({@link Execution#getFitnessComponents()}).
 * <p>
 * A run passes through three phases, and the recorder rejects calls in the wrong phase:
 * <ol>
 *   <li>Every run has its own recorder, which starts in the <em>definition phase</em>: when
 *     it is created, the {@link MetricContributor}s define their metrics
 *     ({@link #defineContributions()}). The components of the algorithm (e.g., stopping
 *     criteria) define their metrics ({@link #define(MetricDefinition)}) and properties
 *     ({@link #defineProperty(PropertyDefinition)}) while the algorithm is created. The
 *     applications define the components of the fitness
 *     ({@link #defineFitness(FitnessLayout)}).</li>
 *   <li>{@link #beginExecution()} closes the definitions and records the notes of the
 *     {@link ReproducibilityProtocol}. The applications call it after
 *     they created the algorithm and before they run it. From now on, the definitions are
 *     complete and can be written, e.g., to the description of the run. The algorithm
 *     passes every iteration to {@link #recordMetrics(Iteration)}.</li>
 *   <li>{@link #finishRun()} ends the run. The execution metrics are final.</li>
 * </ol>
 * Execution metrics ({@link #recordExecutionMetric(String, Number)}) can be recorded until
 *   the run is finished.
 */
@RunScoped
public class ExecutionRecorder {
    /**
     * All components that record metrics.
     */
    @Inject @Any
    private Instance<MetricContributor> contributors;

    /**
     * The execution of the run.
     */
    @Getter
    private final Execution execution = MemoryFactory.eINSTANCE.createExecution();

    /**
     * The phase of the run.
     */
    private Phase phase = Phase.DEFINITION;

    /**
     * The property definitions of the current run by scope and name, so that
     *   {@link #requireProperty} finds a definition without searching the list of the
     *   execution, since every property of every recorded individual is checked.
     */
    private final Map<PropertyScope, Map<String, PropertyDefinition>> propertyDefinitions =
            new EnumMap<>(PropertyScope.class);

    /**
     * The parts of the process whose results may not be reproducible on other platforms.
     */
    @Inject
    private ReproducibilityProtocol reproducibility;

    /**
     * Closes the definitions of the current run and starts its execution.
     *
     * @throws IllegalStateException if the run is not in the definition phase.
     */
    public void beginExecution() {
        requirePhase(Phase.DEFINITION, "begin the execution");

        recordReproducibilityNotes();
        phase = Phase.EXECUTION;
    }

    /**
     * @return The name of the class of the contributor.
     */
    private static String classNameOf(final MetricContributor contributor) {
        return contributor.getClass()
                          .getName();
    }

    /**
     * Defines a metric of the current run.
     *
     * @param definition The definition of the metric.
     * @throws IllegalStateException if the run is not in the definition phase.
     * @throws IllegalArgumentException if a metric with the same name is already defined.
     */
    public void define(final MetricDefinition definition) {
        final String name = definition.getName();
        requirePhase(Phase.DEFINITION, "define the metric '" + name + "'");

        final boolean alreadyDefined = findDefinition(name).isPresent();
        if(alreadyDefined) {
            throw new IllegalArgumentException("The metric '" + name + "' is already defined.");
        }

        execution.getMetricDefinitions().add(definition);
    }

    /**
     * Lets all contributors define their metrics, ordered by the name of their class. The
     *   container calls it when it creates the recorder of a run.
     *
     * @throws IllegalStateException if the run is not in the definition phase.
     */
    @PostConstruct
    public void defineContributions() {
        requirePhase(Phase.DEFINITION, "define the metrics of the contributors");

        orderedContributors().forEach(contributor -> contributor.contributeDefinitions(this));
    }

    /**
     * Defines the components of the fitness of the current run, in the order of the fitness
     *   values of its individuals. Replaces earlier definitions of the run.
     *
     * @param layout The components of the fitness the algorithm computes.
     * @throws IllegalStateException if the run is not in the definition phase.
     */
    public void defineFitness(final FitnessLayout layout) {
        requirePhase(Phase.DEFINITION, "define the fitness components");

        final List<FitnessComponentDefinition> definitions = execution.getFitnessComponents();
        definitions.clear();
        layout.components()
              .stream()
              .map(ExecutionRecorder::toDefinition)
              .forEach(definitions::add);
    }

    /**
     * Defines a property of the individuals or relationships of the current run.
     *
     * @param definition The definition of the property.
     * @throws IllegalStateException if the run is not in the definition phase.
     * @throws IllegalArgumentException if a property with the same name and scope is already
     *   defined.
     */
    public void defineProperty(final PropertyDefinition definition) {
        final String name = definition.getName();
        requirePhase(Phase.DEFINITION, "define the property '" + name + "'");

        final PropertyScope scope = definition.getScope();
        final boolean alreadyDefined = findPropertyDefinition(name, scope).isPresent();
        if(alreadyDefined) {
            throw new IllegalArgumentException("The property '" + name + "' is already defined with the scope "
                                               + scope + ".");
        }

        execution.getPropertyDefinitions()
                 .add(definition);
        propertyDefinitions.computeIfAbsent(scope, ignored -> new HashMap<>())
                           .put(name, definition);
    }

    /**
     * Defines a property of the current run, see {@link #defineProperty(PropertyDefinition)}.
     *
     * @param name The name of the property.
     * @param scope Where the property is recorded.
     * @param valueType The type of the values, or of their elements for a list.
     * @param list Whether a value is a list.
     * @param description What the property describes.
     */
    public void defineProperty(final String name,
                               final PropertyScope scope,
                               final PropertyValueType valueType,
                               final boolean list,
                               final String description) {
        final PropertyDefinition definition = MemoryFactory.eINSTANCE.createPropertyDefinition();
        definition.setName(name);
        definition.setScope(scope);
        definition.setValueType(valueType);
        definition.setList(list);
        definition.setDescription(description);

        defineProperty(definition);
    }

    /**
     * @param name The name of the metric.
     * @return The definition of the metric in the current run, if there is one.
     */
    public Optional<MetricDefinition> findDefinition(final String name) {
        return execution.getMetricDefinitions()
                        .stream()
                        .filter(definition -> definition.getName().equals(name))
                        .findFirst();
    }

    /**
     * @param name The name of the property.
     * @param scope Where the property is recorded.
     * @return The definition of the property in the current run, if there is one.
     */
    public Optional<PropertyDefinition> findPropertyDefinition(final String name, final PropertyScope scope) {
        final Map<String, PropertyDefinition> definitionsOfScope = propertyDefinitions.get(scope);
        if(definitionsOfScope == null) {
            return Optional.empty();
        }

        final PropertyDefinition definition = definitionsOfScope.get(name);

        return Optional.ofNullable(definition);
    }

    /**
     * Ends the current run. The execution metrics are final.
     *
     * @throws IllegalStateException if the run is not in the execution phase.
     */
    public void finishRun() {
        requirePhase(Phase.EXECUTION, "finish the run");

        phase = Phase.FINISHED;
    }

    /**
     * @return Whether the value is stored as the value type requires.
     */
    private static boolean hasType(final Object value, final PropertyValueType valueType) {
        return switch(valueType) {
            case INTEGER -> value instanceof Long;
            case REAL -> value instanceof Double;
            case TEXT -> value instanceof String;
            case BOOLEAN -> value instanceof Boolean;
        };
    }

    /**
     * @return Whether the current run is in its definition phase, in which its metrics and properties
     *   are defined.
     */
    public boolean isDefining() {
        return phase == Phase.DEFINITION;
    }

    /**
     * @return Whether the value is a list whose elements are stored as the value type
     *   requires.
     */
    private static boolean isListOf(final Object value, final PropertyValueType valueType) {
        return value instanceof List<?> values && values.stream()
                                                        .allMatch(element -> hasType(element, valueType));
    }

    /**
     * @return The contributors, ordered by the name of their class. CDI does not define the
     *   order of the beans, so the order of the metric definitions and values in the memory
     *   model would otherwise change from run to run.
     */
    private List<MetricContributor> orderedContributors() {
        final Comparator<MetricContributor> byClassName = Comparator.comparing(ExecutionRecorder::classNameOf);

        return contributors.stream()
                           .sorted(byClassName)
                           .toList();
    }

    /**
     * Records the value of an execution metric, e.g., a limit.
     *
     * @param name The name of the metric.
     * @param value The value of the metric.
     * @throws IllegalStateException if the run is not started or already finished, or if the
     *   metric is not defined with the scope {@link MetricScope#EXECUTION}.
     */
    public void recordExecutionMetric(final String name, final Number value) {
        final boolean isRunning = phase == Phase.DEFINITION || phase == Phase.EXECUTION;
        if(!isRunning) {
            throw new IllegalStateException("Cannot record the metric '" + name + "' in phase " + phase + ".");
        }

        requireDefinition(name, MetricScope.EXECUTION);

        execution.getMetrics()
                 .put(name, value);
    }

    /**
     * Writes the current values of all iteration metrics into the iteration.
     *
     * @param iteration The iteration to write the values into.
     * @throws IllegalStateException if the run is not in the execution phase, or if a
     *   contributor wrote a metric that is not defined with the scope
     *   {@link MetricScope#ITERATION}.
     */
    public void recordMetrics(final Iteration iteration) {
        final int number = iteration.getNumber();
        requirePhase(Phase.EXECUTION, "record the metrics of iteration " + number);

        orderedContributors().forEach(contributor -> contributor.contributeTo(iteration));

        iteration.getMetrics()
                 .keySet()
                 .forEach(name -> requireDefinition(name, MetricScope.ITERATION));
    }

    /**
     * Copies the notes of the {@link ReproducibilityProtocol} into the execution. The
     *   components report them while they are set up, i.e. before the execution begins.
     */
    private void recordReproducibilityNotes() {
        final List<ReproducibilityNote> notes = execution.getReproducibilityNotes();
        notes.clear();
        reproducibility.notes()
                       .stream()
                       .map(ExecutionRecorder::toNote)
                       .forEach(notes::add);
    }

    /**
     * @throws IllegalStateException if the metric is not defined with the given scope.
     */
    private void requireDefinition(final String name, final MetricScope scope) {
        final boolean isDefined = findDefinition(name).filter(definition -> definition.getScope() == scope)
                                                      .isPresent();

        if(!isDefined) {
            throw new IllegalStateException("The metric '" + name + "' is not defined with the scope " + scope + ".");
        }
    }

    /**
     * @param action What the caller tries to do, for the error message.
     * @throws IllegalStateException if the current run is not in the expected phase.
     */
    private void requirePhase(final Phase expected, final String action) {
        if(phase != expected) {
            throw new IllegalStateException("Cannot " + action + " in phase " + phase + ", only in phase "
                                            + expected + ".");
        }
    }

    /**
     * Checks a property value before it is recorded.
     *
     * @param name The name of the property.
     * @param scope Where the property is recorded.
     * @param value The value of the property.
     * @throws IllegalStateException if the property is not defined with the scope, or if the
     *   value does not match its definition.
     */
    public void requireProperty(final String name, final PropertyScope scope, final Object value) {
        final Optional<PropertyDefinition> found = findPropertyDefinition(name, scope);
        final PropertyDefinition definition = found.orElseThrow(() -> undefinedProperty(name, scope));
        final PropertyValueType valueType = definition.getValueType();

        final boolean matches = definition.isList()
                ? isListOf(value, valueType)
                : hasType(value, valueType);

        if(!matches) {
            final String expected = definition.isList() ? "a list of " : "a ";
            throw new IllegalStateException("The value " + value + " of the property '" + name + "' is not "
                                            + expected + valueType + ".");
        }
    }

    /**
     * @return The definition of the fitness component for the memory model.
     */
    private static FitnessComponentDefinition toDefinition(final FitnessComponent component) {
        final FitnessComponentDefinition definition = MemoryFactory.eINSTANCE.createFitnessComponentDefinition();
        final String name = component.name();
        definition.setName(name);
        component.goal()
                 .map(Goal::objective)
                 .ifPresent(definition::setObjective);

        return definition;
    }

    /**
     * @return The reproducibility note for the memory model.
     */
    private static ReproducibilityNote toNote(final de.evoal.core.api.reproducibility.ReproducibilityNote note) {
        final ReproducibilityNote recorded = MemoryFactory.eINSTANCE.createReproducibilityNote();
        final String component = note.component();
        final String reason = note.reason();
        recorded.setComponent(component);
        recorded.setReason(reason);

        return recorded;
    }

    /**
     * @return The exception for a property that is not defined with the scope.
     */
    private static IllegalStateException undefinedProperty(final String name, final PropertyScope scope) {
        return new IllegalStateException("The property '" + name + "' is not defined with the scope " + scope + ".");
    }

    /**
     * The phases of a run.
     */
    private enum Phase {
        /**
         * The metrics are being defined.
         */
        DEFINITION,

        /**
         * The algorithm runs and records its iterations.
         */
        EXECUTION,

        /**
         * The run is finished.
         */
        FINISHED
    }
}
