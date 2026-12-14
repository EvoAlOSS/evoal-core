package de.evoal.optimisation.api.statistics.memory;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

import tools.jackson.databind.JsonNode;

import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.utils.EvoalIOException;

/**
 * The selected candidates of runs, in the order of the runs, then of the iterations, the ranks and
 *   the members of a rank. The files are read one after the other, only the individuals of one
 *   iteration are in memory. {@link #hasNext()} reads ahead up to the iteration with the next
 *   candidate.
 */
final class MemoryModelCandidates implements Iterator<MemoryModelCandidate> {
    /**
     * The property of an individual with its search data.
     */
    private static final String INPUT = "input";

    /**
     * The property of an individual with its objectives.
     */
    private static final String OUTPUT = "output";

    /**
     * The requested data.
     */
    private final Collection<EStructuralFeature> data;

    /**
     * For {@link CandidateSelection#BEST_SO_FAR} the iteration of a file that holds the individual,
     *   by the id of the individual. Empty for the other selections.
     */
    private final Map<Integer, Integer> iterationOfIndividual = new HashMap<>();

    /**
     * The id of the last best candidate so far of the run, {@code null} before the first one.
     */
    private Integer lastBest;

    /**
     * Creates the models.
     */
    private final ModelTreeReader models;

    /**
     * The iteration of the run that is read next.
     */
    private int nextIteration;

    /**
     * The run that is read, {@code null} before the first one.
     */
    private MemoryModelRun run;

    /**
     * The runs that are read next.
     */
    private final Iterator<MemoryModelRun> runs;

    /**
     * The selected individuals of the last read iteration that were not delivered yet.
     */
    private Iterator<SelectedIndividual> selected = Collections.emptyIterator();

    /**
     * Which candidates are delivered.
     */
    private final CandidateSelection selection;

    /**
     * @param runs The runs in their order.
     * @param selection Which candidates are delivered.
     * @param data The requested data, which every run has.
     * @param models Creates the models.
     */
    MemoryModelCandidates(final Collection<MemoryModelRun> runs, final CandidateSelection selection,
                          final Collection<? extends EStructuralFeature> data, final ModelTreeReader models) {
        this.runs = runs.iterator();
        this.selection = selection;
        this.data = List.copyOf(data);
        this.models = models;
    }

    /**
     * @throws IllegalStateException if a file cannot be read.
     */
    @Override
    public boolean hasNext() {
        while(!selected.hasNext()) {
            final boolean hasIteration = run != null && nextIteration < run.numberOfIterations();
            if(hasIteration) {
                readNextIteration();
            } else if(runs.hasNext()) {
                startRun();
            } else {
                return false;
            }
        }

        return true;
    }

    /**
     * @return The individuals of the iteration by their ids.
     */
    private Map<Integer, JsonNode> individualsOf(final MemoryModelDocument iteration) throws EvoalIOException {
        final Map<Integer, JsonNode> individuals = new HashMap<>();
        for(final MemoryModelDocument individual : iteration.objects("individuals")) {
            final int id = individual.integer("id");
            final JsonNode content = individual.content();
            individuals.put(id, content);
        }

        return individuals;
    }

    /**
     * @return The ids of the members of the first ranks, in the order of the ranks and of their
     *   members.
     */
    private static List<Integer> membersOf(final MemoryModelDocument iteration, final int numberOfRanks)
            throws EvoalIOException {
        final List<Integer> members = new ArrayList<>();
        int rankIndex = 0;
        for(final MemoryModelDocument rank : iteration.objects("ranks")) {
            if(rankIndex >= numberOfRanks) {
                break;
            }

            final List<Integer> membersOfRank = rank.integers("members");
            members.addAll(membersOfRank);
            rankIndex++;
        }

        return members;
    }

    /**
     * @throws IllegalStateException if a value of the candidate cannot be read. The message names the
     *   file, the individual and the path of the value.
     */
    @Override
    public MemoryModelCandidate next() {
        if(!hasNext()) {
            throw new NoSuchElementException("The memory model has no more candidates.");
        }

        final SelectedIndividual individual = selected.next();
        final Map<EStructuralFeature, Object> values = valuesOf(individual);

        return new MemoryModelCandidate(run.target(), run.repetition(), individual.iteration(), individual.id(),
                                        values);
    }

    /**
     * @return The individual of the best candidate so far if its id changed, none otherwise. An
     *   individual that an earlier file holds is read from there.
     */
    private List<SelectedIndividual> newBestSoFar(final MemoryModelDocument iteration, final int number,
                                                  final Map<Integer, JsonNode> individuals) throws EvoalIOException {
        individuals.keySet()
                   .forEach(id -> iterationOfIndividual.put(id, number));
        if(!iteration.has("bestSoFar")) {
            return List.of();
        }

        final int best = iteration.integer("bestSoFar");
        final boolean isUnchanged = lastBest != null && lastBest == best;
        if(isUnchanged) {
            return List.of();
        }

        lastBest = best;
        final Integer iterationOfBest = iterationOfIndividual.get(best);
        if(iterationOfBest == null) {
            throw iteration.problem("names the best individual so far " + best + ", but no file up to this iteration "
                                    + "holds it");
        }
        if(iterationOfBest == number) {
            final SelectedIndividual individual = selectedIndividual(iteration, number, individuals, best);

            return List.of(individual);
        }

        final MemoryModelDocument earlierIteration = readIteration(iterationOfBest);
        final Map<Integer, JsonNode> earlierIndividuals = individualsOf(earlierIteration);
        final SelectedIndividual individual = selectedIndividual(earlierIteration, number, earlierIndividuals, best);

        return List.of(individual);
    }

    private MemoryModelDocument readIteration(final int number) throws EvoalIOException {
        final Path file = run.iterationFile(number);
        final MemoryModelDocument iteration = MemoryModelDocument.read(file);
        if(iteration.integer("number") != number) {
            throw iteration.problem("holds the iteration " + iteration.integer("number"));
        }

        return iteration;
    }

    private void readNextIteration() {
        final int number = nextIteration;
        nextIteration++;

        try {
            final MemoryModelDocument iteration = readIteration(number);
            final List<SelectedIndividual> individuals = select(iteration, number);
            selected = individuals.iterator();
        } catch(final EvoalIOException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
    }

    /**
     * @return The selected individuals of the iteration.
     */
    private List<SelectedIndividual> select(final MemoryModelDocument iteration, final int number)
            throws EvoalIOException {
        final Map<Integer, JsonNode> individuals = individualsOf(iteration);
        if(selection == CandidateSelection.BEST_SO_FAR) {
            return newBestSoFar(iteration, number, individuals);
        }

        final int numberOfRanks = selection == CandidateSelection.ALL ? Integer.MAX_VALUE : 1;
        final List<SelectedIndividual> members = new ArrayList<>();
        for(final int id : membersOf(iteration, numberOfRanks)) {
            final SelectedIndividual member = selectedIndividual(iteration, number, individuals, id);
            members.add(member);
        }

        return members;
    }

    private static SelectedIndividual selectedIndividual(final MemoryModelDocument file, final int iteration,
                                                         final Map<Integer, JsonNode> individuals, final int id)
            throws EvoalIOException {
        final JsonNode individual = individuals.get(id);
        if(individual == null) {
            throw file.problem("names the individual " + id + ", but does not hold it");
        }

        return new SelectedIndividual(file.file(), iteration, id, individual);
    }

    /**
     * Starts the next run. The ids of individuals are only unique within a run.
     */
    private void startRun() {
        run = runs.next();
        lastBest = null;
        iterationOfIndividual.clear();

        final int lastIteration = Math.max(run.numberOfIterations() - 1, 0);
        nextIteration = selection == CandidateSelection.BEST_OF_LAST_ITERATION ? lastIteration : 0;
    }

    /**
     * @param cause The reason, {@code null} if there is no other exception.
     * @return The exception for an individual that cannot be read.
     */
    private static IllegalStateException unreadable(final SelectedIndividual individual, final String problem,
                                                    final Exception cause) {
        return new IllegalStateException("Cannot read a candidate of the memory model: " + individual.file()
                                         + ", individual " + individual.id() + ", " + problem, cause);
    }

    private Object valueOf(final SelectedIndividual individual, final EStructuralFeature feature,
                           final JsonNode value) {
        final String name = feature.getName();
        try {
            if(feature instanceof EReference reference) {
                return models.read(value, reference.getEReferenceType(), name);
            }

            final EClassifier type = feature.getEType();

            return ModelTreeReader.readPlainValue(type, value, name);
        } catch(final IllegalArgumentException e) {
            final String problem = e.getMessage();
            throw unreadable(individual, problem, e);
        }
    }

    /**
     * @return The object of the property with values of the individual. A candidate that was not
     *   evaluated can have no output, then the node is missing or null.
     * @throws IllegalStateException if the property is no object.
     */
    private static JsonNode valuesIn(final SelectedIndividual individual, final String property) {
        final JsonNode values = individual.content()
                                          .path(property);
        final boolean isNotEvaluated = OUTPUT.equals(property) && values.isNull();
        if(!values.isMissingNode() && !isNotEvaluated && !values.isObject()) {
            throw unreadable(individual, "'" + property + "' is no object.", null);
        }

        return values;
    }

    /**
     * @return The values of the data that have one.
     * @throws IllegalStateException if a value cannot be read.
     */
    private Map<EStructuralFeature, Object> valuesOf(final SelectedIndividual individual) {
        final JsonNode inputs = valuesIn(individual, INPUT);
        final JsonNode outputs = valuesIn(individual, OUTPUT);

        final Map<EStructuralFeature, Object> values = new LinkedHashMap<>();
        for(final EStructuralFeature feature : data) {
            final String name = feature.getName();
            final JsonNode input = inputs.path(name);
            final JsonNode value = input.isMissingNode() ? outputs.path(name) : input;
            if(value.isMissingNode() || value.isNull()) {
                continue;
            }

            final Object converted = valueOf(individual, feature, value);
            values.put(feature, converted);
        }

        return values;
    }

    /**
     * An individual that is delivered.
     *
     * @param file The file that holds it.
     * @param iteration The iteration that selects it.
     * @param id Its id.
     * @param content Its JSON object.
     */
    private record SelectedIndividual(Path file, int iteration, int id, JsonNode content) {
    }
}
