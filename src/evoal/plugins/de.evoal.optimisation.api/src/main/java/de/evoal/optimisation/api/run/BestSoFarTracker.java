package de.evoal.optimisation.api.run;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

import de.evoal.models.v202704.optimisation.execution.OptimisationValue;
import de.evoal.models.v202704.optimisation.memory.IndividualRecord;

import de.evoal.optimisation.api.evaluation.BestSoFarRule;
import de.evoal.optimisation.api.fitness.Evaluation;
import de.evoal.optimisation.api.steps.EvaluateCandidates;

/**
 * Chooses the best candidate so far of a run after every iteration by the
 *   {@link BestSoFarRule} of the run. The members of the population compete, by their
 *   {@link BestSoFarRule#rankingValue ranking value}, and on an equal value the earlier
 *   candidate stays the best.
 * <ul>
 *   <li>A rule that does not follow the estimates keeps the member with the best value ever
 *     recorded.</li>
 *   <li>A rule that follows the estimates judges every candidate by its latest evaluation. A
 *     candidate is followed across the iterations by its identity lineage
 *     ({@link Lineage.Kind#IDENTITY}, a survivor or a re-evaluated member). A member of the
 *     previous iteration that no member of the iteration continues has left the population
 *     and keeps its latest estimate: the one of its last re-evaluation in the steps of the
 *     iteration, if any, else its value as a member. Only the best of these retired
 *     candidates is kept, so the tracker holds the members of one iteration. The best
 *     candidate so far is the better of the best retired candidate and the best member. An
 *     estimate that did not change keeps its earlier individual, so the best candidate so
 *     far changes its id only when it changes or gets a new estimate.</li>
 * </ul>
 * <p>
 * In an iteration that an exhausted evaluation budget interrupted ({@link #updateInterrupted}),
 *   the evaluated outputs of the steps that are new candidates compete as well, after the
 *   members and in execution order, so the evaluations that the budget allowed are not lost.
 *   An output that continues a member of the previous iteration by its identity lineage, e.g.,
 *   a re-evaluated copy, is no new candidate: under a rule that follows the estimates it is an
 *   estimate of that member. A discarded candidate (the property
 *   {@value EvaluateCandidates#DISCARDED}), which a block evaluated after the accepted
 *   candidate, never competes, since the acceptance never tested it.
 * <p>
 * The individual of a best candidate so far that is no member has the same id in both
 *   versions of the memory model ({@link IterationRecording#outsideRanks}).
 */
final class BestSoFarTracker {
    /**
     * The best candidate so far, {@code null} until a candidate competes.
     */
    private Ranked best;

    /**
     * The best candidate that has left the population, {@code null} if there is none. Only
     *   for a rule that follows the estimates.
     */
    private Ranked bestRetired;

    /**
     * The members of the previous iteration with their individuals, in member order. Only for
     *   a rule that follows the estimates.
     */
    private List<Recorded> previousMembers = List.of();

    /**
     * Decides how the candidates compete.
     */
    private final BestSoFarRule rule;

    /**
     * @param rule Decides how the candidates compete.
     */
    BestSoFarTracker(final BestSoFarRule rule) {
        this.rule = rule;
    }

    /**
     * @return The individual of the best candidate so far, {@code null} if no candidate
     *   competes yet.
     */
    IndividualRecord best() {
        return best == null ? null : best.individual();
    }

    /**
     * @return The ranking value of the best candidate so far, {@code null} if no candidate
     *   competes yet.
     */
    OptimisationValue bestValue() {
        return best == null ? null : best.value();
    }

    /**
     * @return The better of the current best and a competitor: the competitor only if it
     *   competes and is better.
     */
    private static Ranked better(final Ranked current, final Optional<Ranked> competitor) {
        if(competitor.isEmpty()) {
            return current;
        }

        final Ranked challenger = competitor.get();
        if(current == null) {
            return challenger;
        }

        final OptimisationValue currentValue = current.value();
        final boolean challengerIsBetter = challenger.value()
                                                     .isBetter(currentValue);

        return challengerIsBetter ? challenger : current;
    }

    /**
     * @return The member with its individual in the ranks of the iteration.
     */
    private static Recorded inRanks(final IterationRecording recording,
                                    final IterationRecording.Occurrence occurrence) {
        final Candidate candidate = occurrence.candidate();
        final IndividualRecord individual = recording.inRanks(occurrence);

        return new Recorded(candidate, individual);
    }

    /**
     * @return The latest evaluation in the steps of the iteration of every member of the
     *   previous iteration that a step evaluated anew, e.g., re-evaluated, by the member.
     *   A copy with an unchanged evaluation is no new estimate.
     */
    private Map<Candidate, Recorded> latestEstimatesInSteps(final IterationRecording recording,
                                                            final List<ExecutedStep> steps,
                                                            final Map<Candidate, Recorded> previous) {
        final Map<Candidate, Recorded> latest = new IdentityHashMap<>();

        for(final ExecutedStep step : steps) {
            final List<Candidate> outputs = step.outputs();
            for(final IterationRecording.Occurrence occurrence : recording.occurrencesOf(outputs)) {
                final Candidate candidate = occurrence.candidate();
                final Candidate previousMember = previousMemberOf(candidate, previous::containsKey);
                if(previousMember == null || !candidate.isEvaluated()) {
                    continue;
                }

                final Recorded asMember = previous.get(previousMember);
                final Recorded estimate = latest.getOrDefault(previousMember, asMember);
                if(candidate.evaluation() != estimate.candidate().evaluation()) {
                    final IndividualRecord individual = recording.outsideRanks(occurrence);
                    latest.put(previousMember, new Recorded(candidate, individual));
                }
            }
        }

        return latest;
    }

    /**
     * @return The evaluated outputs of the steps that are new candidates, each once, in
     *   execution order: no member of the iteration, no candidate that continues a member of
     *   the previous iteration by its identity lineage and no discarded candidate.
     */
    private static List<Recorded> newCandidatesInSteps(final IterationRecording recording,
                                                       final List<ExecutedStep> steps,
                                                       final List<IterationRecording.Occurrence> members) {
        final Set<Candidate> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        members.stream()
               .map(IterationRecording.Occurrence::candidate)
               .forEach(seen::add);

        final List<Recorded> candidates = new ArrayList<>();
        for(final ExecutedStep step : steps) {
            final List<Candidate> outputs = step.outputs();
            final List<IterationRecording.Occurrence> occurrences = recording.occurrencesOf(outputs);

            for(final IterationRecording.Occurrence occurrence : occurrences) {
                final Candidate candidate = occurrence.candidate();
                final Candidate previousMember = previousMemberOf(candidate, recording::isPreviousMember);
                final Object discarded = candidate.properties()
                                                  .get(EvaluateCandidates.DISCARDED);
                final boolean isDiscarded = Boolean.TRUE.equals(discarded);
                final boolean isNoNewCandidate = !candidate.isEvaluated() || previousMember != null || isDiscarded;
                if(isNoNewCandidate) {
                    continue;
                }

                final boolean isFirstOccurrence = seen.add(candidate);
                if(isFirstOccurrence) {
                    final IndividualRecord individual = recording.outsideRanks(occurrence);
                    candidates.add(new Recorded(candidate, individual));
                }
            }
        }

        return candidates;
    }

    /**
     * @return The member of the previous iteration that the candidate continues by its
     *   identity lineage, {@code null} if it continues none, e.g., a mutated candidate.
     */
    private static Candidate previousMemberOf(final Candidate candidate,
                                              final Predicate<Candidate> isPreviousMember) {
        Candidate current = candidate;

        while(!isPreviousMember.test(current)) {
            if(current.lineage().kind() != Lineage.Kind.IDENTITY) {
                return null;
            }

            current = current.lineage().predecessor();
        }

        return current;
    }

    /**
     * @return The recorded candidate with its ranking value, empty if it does not compete.
     */
    private Optional<Ranked> ranked(final Recorded recorded) {
        final Evaluation evaluation = recorded.candidate().evaluation();
        final IndividualRecord individual = recorded.individual();

        return rule.rankingValue(evaluation)
                   .map(value -> new Ranked(individual, evaluation, value));
    }

    /**
     * Chooses the best candidate so far after an iteration that ran to its end. Call it after
     *   the ranks of the iteration are created, before the members forget their predecessors.
     *
     * @param recording The recording of the iteration.
     * @param steps The executed steps of the iteration, in execution order.
     * @param members The occurrences of the members of the iteration.
     */
    void update(final IterationRecording recording,
                final List<ExecutedStep> steps,
                final List<IterationRecording.Occurrence> members) {
        final List<Recorded> recordedMembers = members.stream()
                                                      .map(occurrence -> inRanks(recording, occurrence))
                                                      .toList();

        if(rule.followsEstimates()) {
            updateByEstimates(recording, steps, recordedMembers);
        } else {
            recordedMembers.stream()
                           .map(this::ranked)
                           .forEach(competitor -> best = better(best, competitor));
        }
    }

    /**
     * Retires the members of the previous iteration that left the population and chooses the
     *   best candidate so far from the best retired candidate and the members.
     */
    private void updateByEstimates(final IterationRecording recording,
                                   final List<ExecutedStep> steps,
                                   final List<Recorded> members) {
        final Map<Candidate, Recorded> previous = new IdentityHashMap<>();
        for(final Recorded member : previousMembers) {
            final Candidate candidate = member.candidate();
            previous.put(candidate, member);
        }

        final Map<Candidate, Recorded> latest = latestEstimatesInSteps(recording, steps, previous);
        final Set<Candidate> continued = Collections.newSetFromMap(new IdentityHashMap<>());
        for(final Recorded member : members) {
            final Candidate candidate = member.candidate();
            final Candidate previousMember = previousMemberOf(candidate, previous::containsKey);
            if(previousMember != null) {
                continued.add(previousMember);
            }
        }

        for(final Recorded member : previousMembers) {
            final Candidate candidate = member.candidate();
            if(!continued.contains(candidate)) {
                final Recorded estimate = latest.getOrDefault(candidate, member);
                final Optional<Ranked> retired = ranked(estimate);
                bestRetired = better(bestRetired, retired);
            }
        }

        Ranked bestOfIteration = bestRetired;
        for(final Recorded member : members) {
            final Optional<Ranked> competitor = ranked(member);
            bestOfIteration = better(bestOfIteration, competitor);
        }

        final boolean estimateIsUnchanged = best != null
                                            && bestOfIteration != null
                                            && bestOfIteration.evaluation() == best.evaluation();
        if(!estimateIsUnchanged) {
            best = bestOfIteration;
        }

        previousMembers = members;
    }

    /**
     * Chooses the best candidate so far after an iteration that an exhausted evaluation budget
     *   interrupted: the members compete as after every iteration ({@link #update}), then the
     *   evaluated outputs of the steps that are new candidates, in execution order. An output
     *   that continues a member of the previous iteration by its identity lineage, e.g., a
     *   re-evaluated copy, is no new candidate, and a discarded output does not compete. Call
     *   it after the ranks of the iteration are created, before the members forget their
     *   predecessors.
     *
     * @param recording The recording of the iteration.
     * @param steps The executed steps of the iteration, in execution order.
     * @param members The occurrences of the members of the iteration.
     */
    void updateInterrupted(final IterationRecording recording,
                           final List<ExecutedStep> steps,
                           final List<IterationRecording.Occurrence> members) {
        update(recording, steps, members);

        final List<Recorded> newCandidates = newCandidatesInSteps(recording, steps, members);
        newCandidates.stream()
                     .map(this::ranked)
                     .forEach(competitor -> best = better(best, competitor));
    }

    /**
     * A candidate with its ranking value.
     *
     * @param individual The individual of the candidate.
     * @param evaluation The evaluation the value belongs to.
     * @param value The ranking value.
     */
    private record Ranked(IndividualRecord individual, Evaluation evaluation, OptimisationValue value) {
    }

    /**
     * A candidate with its individual.
     *
     * @param candidate The candidate.
     * @param individual The individual of the candidate in its iteration.
     */
    private record Recorded(Candidate candidate, IndividualRecord individual) {
    }
}
