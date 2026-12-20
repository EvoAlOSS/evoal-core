package de.evoal.pipeline.impl.components.optimisation;

import java.nio.file.Path;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import lombok.NonNull;

import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.board.Blackboard;
import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.dynamic.EClassProvider;
import de.evoal.core.api.ecore.models.EcoreModels;
import de.evoal.core.api.utils.AttributeHelper;
import de.evoal.core.api.utils.EvoalIOException;
import de.evoal.languages.interpreter.numeric.NumericConversions;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.core.exceptions.InitializationException;
import de.evoal.optimisation.api.builder.ModelTypeSource;
import de.evoal.optimisation.api.models.ClassModelTypes;
import de.evoal.optimisation.api.models.ModelCandidates;
import de.evoal.optimisation.api.statistics.memory.CandidateSelection;
import de.evoal.optimisation.api.statistics.memory.MemoryModelCandidate;
import de.evoal.optimisation.api.statistics.memory.MemoryModelReader;
import de.evoal.optimisation.api.statistics.memory.ReferencedData;

import de.evoal.pipeline.api.board.PipelineBlackboardEntries;
import de.evoal.pipeline.api.model.PipelineComponentImpl;
import de.evoal.pipeline.api.model.RowSource;

/**
 * Reads the candidates of finished runs from their memory models (DL type
 *   {@code 'memory-model-reader'}, see {@link MemoryModelReader}), one row per candidate. The step
 *   writes search data and objectives of the runs by their names, and the numbers of the iteration,
 *   the individual, the repetition and the target into the data that its configuration names. Models that
 *   refer to data of the problem find it among the DDL modules that the configuration file imports
 *   ({@link ReferencedData}).
 */
@Dependent
@Named("de.evoal.pipeline.optimisation.memory-model-reader")
public class MemoryModelSource extends RowSource {
    private static final String INDIVIDUAL = "individual";

    private static final String ITERATION = "iteration";

    private static final String REPETITION = "repetition";

    private static final String TARGET = "target";

    @Inject
    private AttributeHelper attributes;

    /**
     * Holds the DDL modules that the configuration file imports.
     */
    @Inject
    private Blackboard board;

    /**
     * Creates the features of data that no step reads or writes.
     */
    @Inject
    private EClassProvider dataClasses;

    /**
     * Creates the classes of the models of DL types.
     */
    @Inject
    private DynamicEClassProvider dynamicClasses;

    /**
     * Loads the classes of the models of Ecore metamodels.
     */
    @Inject
    private EcoreModels ecoreModels;

    /**
     * The written data that get the numbers of a candidate, by the attributes that name them.
     */
    private final Map<String, EStructuralFeature> positions = new LinkedHashMap<>();

    /**
     * Creates a step that is configured by {@link #init(EObject)}.
     */
    public MemoryModelSource() {
    }

    /**
     * Creates a step without injection, e.g., for tests.
     */
    MemoryModelSource(final @NonNull AttributeHelper attributes, final @NonNull DynamicEClassProvider dynamicClasses,
                      final @NonNull EcoreModels ecoreModels, final @NonNull Blackboard board,
                      final @NonNull EClassProvider dataClasses) {
        this.attributes = attributes;
        this.board = board;
        this.dataClasses = dataClasses;
        this.dynamicClasses = dynamicClasses;
        this.ecoreModels = ecoreModels;
    }

    /**
     * @throws InitializationException if the step writes nothing, its data does not fit its attributes or
     *   the runs, or the folder holds no finished run and no complete evaluation.
     */
    @Override
    public PipelineComponentImpl init(final EObject configuration) throws InitializationException {
        super.init(configuration);

        final Space writes = getWrites();
        if(writes == null || writes.isEmpty()) {
            throw new InitializationException("'memory-model-reader' writes the data that it reads from the memory "
                                              + "model. Add writes [...] to the step.");
        }
        for(final String attribute : List.of(ITERATION, INDIVIDUAL, REPETITION, TARGET)) {
            readPosition(configuration, attribute);
        }

        final String configuredFolder = attributes.lookup(configuration, "folder");
        final String folder = resolveFileName(configuredFolder);
        final EEnumLiteral candidates = attributes.lookup(configuration, "candidates");
        final CandidateSelection selection = CandidateSelection.of(candidates);

        final Iterator<TypedEObject> rows = rowsOf(folder, selection);
        setRows("memory model folder '" + folder + "'", rows);

        return this;
    }

    /**
     * Reads an attribute that names the data of a number of the candidate.
     */
    private void readPosition(final EObject configuration, final String attribute) throws InitializationException {
        final Optional<Object> value = ModelCandidates.optionalValue(configuration, attribute);
        if(value.isEmpty()) {
            return;
        }

        final EStructuralFeature data = (EStructuralFeature) value.get();
        final String name = data.getName();
        final Optional<EStructuralFeature> written = getWrites().find(name);
        if(written.isEmpty()) {
            throw new InitializationException("The data '" + name + "' of '" + attribute + "' is not written by the "
                                              + "step 'memory-model-reader'. Add it to its writes.");
        }

        final EStructuralFeature feature = written.get();
        for(final Map.Entry<String, EStructuralFeature> other : positions.entrySet()) {
            if(feature.equals(other.getValue())) {
                throw new InitializationException("'" + other.getKey() + "' and '" + attribute + "' of "
                                                  + "'memory-model-reader' name the same data '" + name + "'.");
            }
        }
        positions.put(attribute, feature);
    }

    /**
     * @return The data that the models can refer to.
     */
    private ReferencedData referencedData() {
        final List<DataDescriptionModule> bound = board.getOrNull(PipelineBlackboardEntries.IMPORTED_DATA_MODULES);
        final List<DataDescriptionModule> modules = bound == null ? List.of() : bound;

        return new ReferencedData(modules, dataClasses);
    }

    /**
     * Checks that the rows of several runs can be told apart, and that the runs have the numbers that the
     *   step writes.
     */
    private void requirePositions(final String folder, final MemoryModelReader reader) throws InitializationException {
        if(positions.containsKey(REPETITION) && !reader.hasRepetitions()) {
            throw new InitializationException("The run in the folder '" + folder + "' is no part of an evaluation, "
                                              + "so it has no 'repetition'.");
        }
        if(positions.containsKey(TARGET) && !reader.hasTargets()) {
            throw new InitializationException("The folder '" + folder + "' holds no evaluation with target points, so "
                                              + "its runs have no 'target'.");
        }
        if(!positions.containsKey(REPETITION) && reader.numberOfRepetitions() > 1) {
            throw new InitializationException("The folder '" + folder + "' holds " + reader.numberOfRepetitions()
                                              + " repetitions. Set 'repetition' to integer data that the step writes, "
                                              + "so that their rows can be told apart.");
        }
        if(!positions.containsKey(TARGET) && reader.numberOfTargets() > 1) {
            throw new InitializationException("The folder '" + folder + "' holds the runs of "
                                              + reader.numberOfTargets() + " targets. Set 'target' to integer data "
                                              + "that the step writes, so that their rows can be told apart.");
        }

        final Collection<String> dataOfRuns = reader.dataNames();
        for(final Map.Entry<String, EStructuralFeature> position : positions.entrySet()) {
            final String name = position.getValue()
                                        .getName();
            if(dataOfRuns.contains(name)) {
                throw new InitializationException("The data '" + name + "' of '" + position.getKey() + "' is also data "
                                                  + "of the run in the folder '" + folder + "'. Use other data for the "
                                                  + "number.");
            }
        }
    }

    private Iterator<TypedEObject> rowsOf(final String folder, final CandidateSelection selection)
            throws InitializationException {
        final Space writes = getWrites();
        final List<EStructuralFeature> data = writes.stream()
                                                    .filter(feature -> !positions.containsValue(feature))
                                                    .toList();
        final ModelTypeSource types = ClassModelTypes.of(dynamicClasses, ecoreModels);
        final ReferencedData referenced = referencedData();

        try {
            final Path path = Path.of(folder);
            final MemoryModelReader reader = MemoryModelReader.open(path);
            requirePositions(folder, reader);
            final Iterator<MemoryModelCandidate> candidates = reader.candidates(selection, data, types,
                                                                                   referenced);

            return new Iterator<>() {
                @Override
                public boolean hasNext() {
                    return candidates.hasNext();
                }

                @Override
                public TypedEObject next() {
                    final MemoryModelCandidate candidate = candidates.next();

                    return toRow(candidate);
                }
            };
        } catch(final EvoalIOException | IllegalArgumentException e) {
            throw new InitializationException(e.getMessage(), e);
        }
    }

    private static void set(final TypedEObject row, final EStructuralFeature feature, final Integer number) {
        if(feature == null) {
            return;
        }

        final EClassifier type = feature.getEType();
        final Object value = NumericConversions.toType(number, type);
        row.eSet(feature, value);
    }

    private TypedEObject toRow(final MemoryModelCandidate candidate) {
        final TypedEObject row = getPipelineSpace().newEObject();
        candidate.values()
                 .forEach(row::eSet);

        set(row, positions.get(INDIVIDUAL), candidate.individual());
        set(row, positions.get(ITERATION), candidate.iteration());
        set(row, positions.get(REPETITION), candidate.repetition());
        set(row, positions.get(TARGET), candidate.target());

        return row;
    }
}
