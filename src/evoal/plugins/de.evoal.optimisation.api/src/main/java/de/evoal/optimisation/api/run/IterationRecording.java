package de.evoal.optimisation.api.run;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.emf.ecore.util.EcoreUtil;

import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.models.v202704.optimisation.memory.Individual;
import de.evoal.models.v202704.optimisation.memory.IndividualRecord;
import de.evoal.models.v202704.optimisation.memory.IndividualStub;
import de.evoal.models.v202704.optimisation.memory.Influence;
import de.evoal.models.v202704.optimisation.memory.IterationStep;
import de.evoal.models.v202704.optimisation.memory.MemoryFactory;
import de.evoal.models.v202704.optimisation.memory.PropertyScope;
import de.evoal.models.v202704.optimisation.memory.Rank;
import de.evoal.models.v202704.optimisation.memory.Recombination;
import de.evoal.models.v202704.optimisation.memory.Relationship;
import de.evoal.models.v202704.optimisation.memory.UnorderedIterationStep;

import de.evoal.optimisation.api.execution.ExecutionRecorder;
import de.evoal.optimisation.api.fitness.Fitness;
import de.evoal.optimisation.api.fitness.FitnessBound;
import de.evoal.optimisation.api.model.IndividualIDGenerator;

/**
 * Turns the candidates of one iteration into the individuals of the memory model, in two
 *   versions with the same ids (the steps are only created if they are read, but their
 *   outputs always get their ids, {@link #numberSteps}):
 * <ul>
 *   <li>the <em>steps</em>: every executed step holds its outputs as individuals, related to
 *     their direct predecessors ({@link Candidate#stepLineage()}), which may be outputs of an
 *     earlier step of the same iteration,</li>
 *   <li>the <em>ranks</em>: the members of the population, related to the individuals of the
 *     previous iteration ({@link Candidate#lineage()}).</li>
 * </ul>
 * Every candidate gets its id when it first occurs in the outputs of the steps, in execution
 *   order, or else in the members. A candidate that occurs several times in one list, e.g., a
 *   member that a selection chose twice, is a further individual per further occurrence. The
 *   n-th occurrence in every list is the same individual. A copy that occurs in no list, e.g.,
 *   an unchanged member carried over into the iteration, gets no id: it stands for its
 *   original ({@link Lineage.Kind#IDENTITY}).
 * <p>
 * An individual of a step and the individual of the same member in the ranks are different
 *   objects with the same id and the same values. An individual that occurs in several steps is
 *   a copy in each further one. An output of a step that is no member, e.g., the best candidate
 *   so far of an iteration that an exhausted evaluation budget interrupted, gets the individual
 *   of the recorded version ({@link #outsideRanks}). The recombinations of two individuals
 *   whose lineages share a pair ({@link Lineage#pair()}) refer to each other as siblings
 *   ({@code other}): in the ranks two members, in the steps two outputs of the same step that
 *   have no sibling yet, e.g. the children of a recombination.
 */
final class IterationRecording {
    /**
     * The execution of the run: influences refer only to stubs recorded in it.
     */
    private final Object execution;

    /**
     * Creates the ids of the individuals.
     */
    private final IndividualIDGenerator idGenerator;

    /**
     * The occurrences of the candidates of the iteration, in the order of their ids.
     */
    private final Map<Candidate, List<Occurrence>> occurrences = new IdentityHashMap<>();

    /**
     * The stubs of the members of the previous iteration.
     */
    private final Map<Candidate, Individual> previous;

    /**
     * The recombinations of the ranks by the pair of their lineage, the first one per candidate.
     */
    private final Map<Object, Map<Candidate, Recombination>> rankPairs = new IdentityHashMap<>();

    /**
     * Checks and defines the properties of the individuals and relationships.
     */
    private final ExecutionRecorder recorder;

    /**
     * Whether the steps are created ({@link #toSteps}), i.e. the steps version is recorded.
     */
    private boolean withSteps;

    /**
     * @param idGenerator Creates the ids of the individuals.
     * @param recorder Checks and defines the properties.
     * @param previous The stubs of the members of the previous iteration.
     */
    IterationRecording(final IndividualIDGenerator idGenerator,
                       final ExecutionRecorder recorder,
                       final Map<Candidate, Individual> previous,
                       final Object execution) {
        this.idGenerator = idGenerator;
        this.recorder = recorder;
        this.previous = previous;
        this.execution = execution;
    }

    /**
     * Adds an {@link Influence} relationship per influence of the lineage, with the role as the
     *   property {@link Lineage#INFLUENCE_ROLE}. The final version records the influences of
     *   {@link Candidate#lineage()}, the steps version those of the step lineage, which is the
     *   same unless the candidate has a step lineage of its own.
     *
     * @throws IllegalStateException if a property is not defined or does not match its
     *   definition, or a target is not a recorded individual of an earlier iteration.
     */
    private void addInfluences(final IndividualRecord individual, final Lineage lineage) {
        for(final Lineage.Influence influence : lineage.influences()) {
            final Influence relationship = MemoryFactory.eINSTANCE.createInfluence();

            final String role = influence.role();
            recorder.requireProperty(Lineage.INFLUENCE_ROLE, PropertyScope.RELATIONSHIP, role);
            relationship.getProperties().put(Lineage.INFLUENCE_ROLE, role);
            influence.properties()
                     .forEach((name, value) -> putRelationshipProperty(relationship, name, value));

            for(final Candidate target : influence.targets()) {
                final Individual individualOfTarget = earlierIndividualOf(target);
                relationship.getTarget().add(individualOfTarget);
            }

            individual.getRelationships().add(relationship);
        }
    }

    /**
     * @return The individual of a predecessor in the steps version: its own record if it
     *   occurred in a step of this iteration before the individual with the given id, else the
     *   stub of the previous iteration that it stands for.
     * @throws IllegalStateException if the predecessor belongs to neither.
     */
    private Individual directIndividualOf(final Candidate predecessor, final int id) {
        Candidate candidate = predecessor;

        while(true) {
            final List<Occurrence> recorded = occurrences.get(candidate);
            if(recorded != null) {
                final Occurrence first = recorded.getFirst();
                if(first.id < id) {
                    return inSteps(first);
                }
            }

            final Individual earlier = previous.get(candidate);
            if(earlier != null) {
                return earlier;
            }

            if(candidate.lineage().kind() != Lineage.Kind.IDENTITY) {
                throw new IllegalStateException("The predecessor " + predecessor + " is neither an output of an "
                                                + "earlier step nor a member of the previous iteration.");
            }

            candidate = candidate.lineage().predecessor();
        }
    }

    /**
     * @return The stub of the individual of an earlier iteration that an influence target stands
     *   for: the one of the previous iteration, the one its candidate holds from this execution
     *   ({@link Candidate#recordedIn}) or, for an unchanged copy, the one of its original.
     * @throws IllegalStateException if the target is not a recorded individual of an earlier
     *   iteration.
     */
    private Individual earlierIndividualOf(final Candidate target) {
        Candidate candidate = target;

        while(true) {
            final Individual ofPreviousIteration = previous.get(candidate);
            if(ofPreviousIteration != null) {
                return ofPreviousIteration;
            }

            final IndividualStub recorded = candidate.recordedIn(execution);
            if(recorded != null) {
                return recorded;
            }

            if(candidate.lineage().kind() != Lineage.Kind.IDENTITY) {
                throw new IllegalStateException("The influence target " + target + " is not a recorded individual of "
                                                + "an earlier iteration.");
            }

            candidate = candidate.lineage().predecessor();
        }
    }

    /**
     * @return The individual of the occurrence in the ranks, related to the individuals of the
     *   previous iteration, created at the first call.
     */
    IndividualRecord inRanks(final Occurrence occurrence) {
        if(occurrence.inRanks == null) {
            requireNotRecorded(occurrence.candidate);
            occurrence.inRanks = newIndividual(occurrence);

            final Lineage lineage = occurrence.candidate.lineage();
            if(lineage.kind() != Lineage.Kind.NONE) {
                final Relationship relationship = toRelationship(occurrence.candidate, lineage, rankPairs);
                for(final Candidate predecessor : lineage.predecessors()) {
                    final Individual target = previousIndividualOf(predecessor);
                    relationship.getTarget().add(target);
                }
                occurrence.inRanks.getRelationships().add(relationship);
                addInfluences(occurrence.inRanks, lineage);
            }
        }

        return occurrence.inRanks;
    }

    /**
     * @return The individual of the occurrence in the steps, related to its direct
     *   predecessors, created at the first call, also if the iteration has no steps
     *   ({@link #numberSteps}), e.g., for the best candidate so far.
     */
    IndividualRecord inSteps(final Occurrence occurrence) {
        if(occurrence.inSteps == null) {
            requireNotRecorded(occurrence.candidate);
            occurrence.inSteps = newIndividual(occurrence);

            final Lineage lineage = occurrence.candidate.stepLineage();
            if(lineage.kind() != Lineage.Kind.NONE) {
                final Relationship relationship = toRelationship(occurrence.candidate, lineage, null);
                for(final Candidate predecessor : lineage.predecessors()) {
                    final Individual target = directIndividualOf(predecessor, occurrence.id);
                    relationship.getTarget().add(target);
                }
                occurrence.inSteps.getRelationships().add(relationship);
                addInfluences(occurrence.inSteps, lineage);
            }
        }

        return occurrence.inSteps;
    }

    /**
     * @param candidate A candidate of the iteration.
     * @return Whether the candidate is a member of the previous iteration.
     */
    boolean isPreviousMember(final Candidate candidate) {
        return previous.containsKey(candidate);
    }

    /**
     * Links two recombinations as siblings of each other.
     *
     * @param recombinations The two recombinations.
     */
    private static void linkPair(final List<Recombination> recombinations) {
        final Recombination first = recombinations.get(0);
        final Recombination second = recombinations.get(1);
        first.setOther(second);
        second.setOther(first);
    }

    /**
     * Links the recombinations of the siblings: a candidate that occurs several times is linked
     *   with its first individual. A recombination whose sibling is not recorded keeps no
     *   sibling.
     *
     * @throws IllegalStateException if more than two candidates share a pair.
     */
    private static void linkSiblings(final Map<Object, Map<Candidate, Recombination>> pairs) {
        for(final Map<Candidate, Recombination> siblings : pairs.values()) {
            final int numberOfSiblings = siblings.size();
            if(numberOfSiblings > 2) {
                throw new IllegalStateException(numberOfSiblings + " candidates share the pair of a recombination.");
            }
            if(numberOfSiblings == 2) {
                final Collection<Recombination> pair = siblings.values();
                final List<Recombination> recombinations = List.copyOf(pair);
                linkPair(recombinations);
            }
        }
    }

    /**
     * Links the recombinations of two outputs of a step whose step lineages share a pair, if
     *   neither has a sibling yet. With more than two such outputs, none of them is linked.
     */
    private static void linkSiblingsOfStep(final List<Occurrence> outputs) {
        final Map<Object, List<Recombination>> byPair = new IdentityHashMap<>();
        for(final Occurrence occurrence : outputs) {
            // a lineage with a pair is a recombination
            final Object pair = occurrence.candidate.stepLineage().pair();
            if(pair == null) {
                continue;
            }

            final Recombination recombination = (Recombination) occurrence.inSteps.getRelationships().getFirst();
            final List<Recombination> siblings = byPair.computeIfAbsent(pair, ignored -> new ArrayList<>());
            if(recombination.getOther() == null && !siblings.contains(recombination)) {
                siblings.add(recombination);
            }
        }

        for(final List<Recombination> siblings : byPair.values()) {
            if(siblings.size() == 2) {
                linkPair(siblings);
            }
        }
    }

    /**
     * @return The record of the occurrence with its id, values, fitness, properties, samples
     *   ({@link de.evoal.optimisation.api.fitness.ObjectiveSamples#toProperties()}), confidence
     *   bound ({@link FitnessBound#toProperties()}) and degrees of constraint violation,
     *   without relationships. A candidate that was not
     *   evaluated, e.g., because the evaluation budget ran out, has no output.
     * @throws IllegalStateException if a property is not defined or does not match its
     *   definition.
     */
    private IndividualRecord newIndividual(final Occurrence occurrence) {
        final Candidate candidate = occurrence.candidate;

        final IndividualRecord individual = MemoryFactory.eINSTANCE.createIndividualRecord();
        final TypedEObject input = candidate.input();
        final TypedEObject output = candidate.output();
        individual.setId(occurrence.id);
        individual.setInput(input);
        individual.setOutput(output);

        final Fitness fitness = candidate.fitness();
        if(fitness != null) {
            final double[] values = fitness.values();
            final List<Double> fitnessOfIndividual = individual.getFitness();
            Arrays.stream(values)
                  .forEach(fitnessOfIndividual::add);
        }

        candidate.properties()
                 .forEach((name, value) -> putIndividualProperty(individual, name, value));

        final Map<String, Object> samples = candidate.isEvaluated()
                ? candidate.evaluation().samples().toProperties()
                : Map.of();
        samples.forEach((name, value) -> putIndividualProperty(individual, name, value));

        final FitnessBound bound = candidate.isEvaluated() ? candidate.evaluation().bound() : null;
        final Map<String, Object> boundProperties = bound == null ? Map.of() : bound.toProperties();
        boundProperties.forEach((name, value) -> putIndividualProperty(individual, name, value));

        final Map<String, Double> violations = candidate.isEvaluated()
                ? candidate.evaluation().violations().toProperties()
                : Map.of();
        violations.forEach((name, degree) -> putIndividualProperty(individual, name, degree));

        return individual;
    }

    /**
     * Gives the outputs of the steps their ids without creating the steps, so that the members
     *   get the same ids as with {@link #toSteps}. Call it instead of {@link #toSteps} and before
     *   {@link #toRanks}.
     *
     * @param steps The executed steps with their outputs, in execution order.
     */
    void numberSteps(final List<ExecutedStep> steps) {
        for(final ExecutedStep step : steps) {
            final List<Candidate> outputs = step.outputs();
            occurrencesOf(outputs);
        }
    }

    /**
     * @return The occurrences of the candidates of the list: the n-th occurrence of a candidate
     *   in the list is its n-th occurrence in the iteration, which gets the next id when it is
     *   new.
     */
    List<Occurrence> occurrencesOf(final List<Candidate> candidates) {
        final Map<Candidate, Integer> counts = new IdentityHashMap<>();
        final int numberOfCandidates = candidates.size();
        final List<Occurrence> result = new ArrayList<>(numberOfCandidates);

        for(final Candidate candidate : candidates) {
            final int index = counts.merge(candidate, 1, Integer::sum) - 1;
            final List<Occurrence> recorded = occurrences.computeIfAbsent(candidate, ignored -> new ArrayList<>());
            if(index == recorded.size()) {
                final int id = idGenerator.nextId();
                recorded.add(new Occurrence(candidate, id));
            }

            final Occurrence occurrence = recorded.get(index);
            result.add(occurrence);
        }

        return result;
    }

    /**
     * @return The individual of an occurrence that may be no member, e.g., the best candidate so
     *   far among the outputs of the steps, with the same id in both versions: its individual in
     *   the steps if the steps are created ({@link #inSteps}), else an individual related to the
     *   individuals of the previous iteration like a member ({@link #inRanks}). So every
     *   relationship of the individual refers to an individual that the written version
     *   contains. Call it after {@link #toRanks}.
     */
    IndividualRecord outsideRanks(final Occurrence occurrence) {
        return withSteps ? inSteps(occurrence) : inRanks(occurrence);
    }

    /**
     * @return The stub of the previous iteration that a predecessor stands for: its own or,
     *   for an unchanged copy, the one of its original.
     * @throws IllegalStateException if the predecessor does not belong to the previous iteration.
     */
    private Individual previousIndividualOf(final Candidate predecessor) {
        Candidate candidate = predecessor;

        while(!previous.containsKey(candidate)) {
            if(candidate.lineage().kind() != Lineage.Kind.IDENTITY) {
                throw new IllegalStateException("The predecessor " + predecessor + " is not a member of the "
                                                + "previous iteration.");
            }

            candidate = candidate.lineage().predecessor();
        }

        return previous.get(candidate);
    }

    /**
     * Checks a property of an individual and sets it.
     *
     * @throws IllegalStateException if the property is not defined or does not match its
     *   definition.
     */
    private void putIndividualProperty(final IndividualRecord individual, final String name, final Object value) {
        recorder.requireProperty(name, PropertyScope.INDIVIDUAL, value);
        individual.getProperties().put(name, value);
    }

    /**
     * Checks a property of a relationship and sets it.
     *
     * @throws IllegalStateException if the property is not defined or does not match its
     *   definition.
     */
    private void putRelationshipProperty(final Relationship relationship, final String name, final Object value) {
        recorder.requireProperty(name, PropertyScope.RELATIONSHIP, value);
        relationship.getProperties().put(name, value);
    }

    /**
     * @throws IllegalStateException if the candidate belongs to an iteration that is already
     *   recorded. A candidate is carried over into the next iteration with
     *   {@link Candidate#survivor()} or {@link Candidate#copy()}.
     */
    private static void requireNotRecorded(final Candidate candidate) {
        if(candidate.lineage().kind() == Lineage.Kind.RECORDED) {
            throw new IllegalStateException("The candidate " + candidate + " was already recorded in an earlier "
                                            + "iteration. Carry it over with Candidate.survivor().");
        }
    }

    /**
     * Creates the ranks from the occurrences of the members. Call it after {@link #toSteps} or
     *   {@link #numberSteps}, so that the ids of the step outputs come first.
     *
     * @param members The occurrences of the members, indexed as the members.
     * @param ranks The member indices of every rank, the best rank first.
     * @return The ranks of the iteration.
     */
    List<Rank> toRanks(final List<Occurrence> members, final List<List<Integer>> ranks) {
        members.forEach(this::inRanks);
        linkSiblings(rankPairs);

        final List<Rank> result = new ArrayList<>();
        for(final List<Integer> indices : ranks) {
            final Rank rank = MemoryFactory.eINSTANCE.createRank();
            final int number = result.size();
            rank.setNumber(number);
            for(final int index : indices) {
                final Occurrence member = members.get(index);
                final IndividualRecord individual = inRanks(member);
                rank.getMembers().add(individual);
            }

            result.add(rank);
        }

        return result;
    }

    /**
     * @param pairs The recombinations by the pair of their lineage, to which a recombination with
     *   a pair is added for its sibling, {@code null} if siblings are linked otherwise.
     * @return The relationship of the lineage with its properties, without targets.
     * @throws IllegalStateException if a property is not defined or does not match its
     *   definition.
     */
    private Relationship toRelationship(final Candidate candidate,
                                        final Lineage lineage,
                                        final Map<Object, Map<Candidate, Recombination>> pairs) {
        final Relationship relationship = switch(lineage.kind()) {
            case IDENTITY -> MemoryFactory.eINSTANCE.createIdentity();
            case MUTATION -> MemoryFactory.eINSTANCE.createMutation();
            case RECOMBINATION -> MemoryFactory.eINSTANCE.createRecombination();
            case REPLACEMENT -> MemoryFactory.eINSTANCE.createReplacement();
            case NONE, RECORDED -> throw new IllegalArgumentException("A lineage without predecessors has no "
                                                                      + "relationship.");
        };

        lineage.properties()
               .forEach((name, value) -> putRelationshipProperty(relationship, name, value));

        final Object pair = lineage.pair();
        if(pairs != null && pair != null) {
            pairs.computeIfAbsent(pair, ignored -> new IdentityHashMap<>())
                 .putIfAbsent(candidate, (Recombination) relationship);
        }

        return relationship;
    }

    /**
     * Creates the steps of the memory model with their outputs. Call it before {@link #toRanks}.
     *
     * @param steps The executed steps with their outputs, in execution order.
     * @return The steps, described as "kind: description".
     */
    List<IterationStep> toSteps(final List<ExecutedStep> steps) {
        withSteps = true;

        final List<List<Occurrence>> outputs = steps.stream()
                                                    .map(ExecutedStep::outputs)
                                                    .map(this::occurrencesOf)
                                                    .toList();
        outputs.stream()
               .flatMap(List::stream)
               .forEach(this::inSteps);
        outputs.forEach(IterationRecording::linkSiblingsOfStep);

        final int numberOfSteps = steps.size();
        final List<IterationStep> result = new ArrayList<>(numberOfSteps);
        for(int i = 0; i < steps.size(); ++i) {
            final ExecutedStep step = steps.get(i);
            final UnorderedIterationStep executed = MemoryFactory.eINSTANCE.createUnorderedIterationStep();
            final String kind = step.kind();
            final String description = step.description();
            executed.setDescription(kind + ": " + description);

            for(final Occurrence occurrence : outputs.get(i)) {
                final IndividualRecord individual = inSteps(occurrence);
                final boolean contained = individual.eContainer() != null;
                final IndividualRecord output = contained ? EcoreUtil.copy(individual) : individual;
                executed.getIndividuals().add(output);
            }

            result.add(executed);
        }

        return result;
    }

    /**
     * One occurrence of a candidate in the iteration: an individual with its id.
     */
    static final class Occurrence {
        /**
         * The candidate.
         */
        private final Candidate candidate;

        /**
         * The id of the individual.
         */
        private final int id;

        /**
         * The individual in the ranks, {@code null} until it is created.
         */
        private IndividualRecord inRanks;

        /**
         * The individual in the steps, {@code null} until it is created.
         */
        private IndividualRecord inSteps;

        Occurrence(final Candidate candidate, final int id) {
            this.candidate = candidate;
            this.id = id;
        }

        /**
         * @return The candidate.
         */
        Candidate candidate() {
            return candidate;
        }
    }
}
