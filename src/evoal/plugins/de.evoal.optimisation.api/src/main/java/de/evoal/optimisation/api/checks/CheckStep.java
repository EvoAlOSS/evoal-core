package de.evoal.optimisation.api.checks;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import lombok.extern.slf4j.Slf4j;

import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.optimisation.api.run.Candidate;
import de.evoal.optimisation.api.run.Lineage;
import de.evoal.optimisation.api.steps.Check;
import de.evoal.optimisation.api.steps.SearchState;

/**
 * Applies the checks of one check point to a list of candidates, in the configured order.
 *   A check tests the candidates as the checks before it left them. The description names
 *   every check with its reaction and, after an execution, how many candidates failed.
 * <p>
 * A candidate that is created again for {@code resample} has to pass the checks before the failed one
 *   as well, so a later check does not undo an earlier one. The exception is a check with
 *   {@code repair} between them: as in the normal pass, it can change an attempt after an earlier
 *   check passed it. A repaired candidate is only tested again by its own check, and a replacement
 *   only by the checks after it.
 */
@Slf4j
abstract class CheckStep implements Check {
    /**
     * The name of the property with the number of attempts
     *   ({@link CandidateCheckProducer#ATTEMPTS}).
     */
    static final String ATTEMPTS = CandidateCheckProducer.ATTEMPTS;

    /**
     * The name of the property that states why a candidate was replaced.
     */
    static final String REASON = CandidateCheckProducer.REASON;

    /**
     * The name of the property with the repair strategy of a repaired candidate.
     */
    static final String REPAIR = CandidateCheckProducer.REPAIR;

    /**
     * The checks with the sources of the current run.
     */
    private final List<RunCheck> checks;

    /**
     * The number of failed candidates per check in the last execution, empty before.
     */
    private List<Integer> failures = List.of();

    /**
     * Creates a failed candidate again for {@code resample}, {@code null} if the step cannot
     *   resample.
     */
    private final Resampler resampler;

    /**
     * The number of tested candidates in the last execution.
     */
    private int tested;

    /**
     * @param checks The checks with the replacement sources of the current run, in the
     *   configured order.
     * @param resampler Creates a failed candidate again for {@code resample}, {@code null} if
     *   the step cannot resample.
     */
    CheckStep(final List<RunCheck> checks, final Resampler resampler) {
        this.checks = List.copyOf(checks);
        this.resampler = resampler;
    }

    /**
     * Tests the candidates with all checks and applies the reactions.
     *
     * @param state The search state, for the log.
     * @param population The population that new candidates are compared with, empty if the candidates
     *   are the population itself.
     * @param candidates The candidates to test.
     * @param replace Creates the replacement of a failed candidate with the reason.
     * @return The candidates after the reactions, in the same order.
     */
    final List<Candidate> apply(final SearchState state,
                                final List<Candidate> population,
                                final List<Candidate> candidates,
                                final Replacer replace) {
        final List<Candidate> result = new ArrayList<>(candidates);
        final List<Integer> counts = new ArrayList<>();

        for(int position = 0; position < checks.size(); ++position) {
            final RunCheck runCheck = checks.get(position);
            final CandidateCheck check = runCheck.check();
            int failed = 0;

            for(int i = 0; i < result.size(); ++i) {
                final Candidate candidate = result.get(i);
                final List<Candidate> others = OtherCandidates.before(population, result, i);
                final Optional<String> failure = check.test(candidate, others);
                if(failure.isEmpty()) {
                    continue;
                }

                failed += 1;
                final String reason = reasonOf(check, failure.get());
                final List<Candidate> allOthers = OtherCandidates.allExcept(population, result, i);
                final Failure failedTest = new Failure(candidate, reason, i, position, others, allOthers);
                final int iteration = state.getIteration();
                final TypedEObject input = candidate.input();
                switch(check.reaction()) {
                    case WARN -> log.warn("Iteration {}: candidate {} failed the check {}.", iteration, input, reason);
                    case REPLACE -> {
                        log.debug("Iteration {}: candidate {} failed the check {}, replacing it.", iteration, input,
                                  reason);
                        final ReplacementSource source = runCheck.source();
                        final Candidate replacement = replace.replace(candidate, reason, source);
                        result.set(i, replacement);
                    }
                    case RESAMPLE -> {
                        final Candidate resampled = resample(state, failedTest);
                        result.set(i, resampled);
                    }
                    case REPAIR -> {
                        final Candidate repaired = repair(state, failedTest, replace);
                        result.set(i, repaired);
                    }
                }
            }

            counts.add(failed);
        }

        tested = candidates.size();
        failures = List.copyOf(counts);

        return result;
    }

    @Override
    public String description() {
        final List<String> parts = new ArrayList<>();

        for(int i = 0; i < checks.size(); ++i) {
            final RunCheck runCheck = checks.get(i);
            final CandidateCheck check = runCheck.check();
            final String part = check.name() + " (" + check.reaction() + ")";
            final String described = failures.isEmpty()
                    ? part
                    : part + ": " + failures.get(i) + " of " + tested + " candidates failed";

            parts.add(described);
        }

        return String.join(", ", parts);
    }

    /**
     * @return The exception for a repairing check without repair strategy.
     */
    private static IllegalStateException missingRepair(final CandidateCheck check) {
        return new IllegalStateException("The check '" + check.name() + "' repairs, but has no repair strategy.");
    }

    /**
     * Applies the checks before the failed one to a candidate that was created again. A check that
     *   repairs changes the candidate, and the checks after it test the repaired one. If the repair
     *   fails, the candidate is rejected, and the fallback of the repair does not apply. A check that
     *   warns is left out, since its failures are accepted.
     *
     * @param resampled The candidate that was created again.
     * @param failure The failure that the candidate was created for.
     * @return The candidate with the repairs of the checks, empty if it fails one of them.
     */
    private Optional<Candidate> passEarlierChecks(final Candidate resampled, final Failure failure) {
        final List<Candidate> others = failure.allOthers();

        Candidate candidate = resampled;
        for(final RunCheck runCheck : checks.subList(0, failure.position())) {
            final CandidateCheck check = runCheck.check();
            if(check.reaction() == CheckReaction.WARN || check.test(candidate, others).isEmpty()) {
                continue;
            }

            if(check.reaction() != CheckReaction.REPAIR) {
                return Optional.empty();
            }

            final Optional<Candidate> repaired = tryRepair(check, candidate, others);
            if(repaired.isEmpty()) {
                return Optional.empty();
            }
            candidate = repaired.get();
        }

        return Optional.of(candidate);
    }

    /**
     * @return The name of the check and why a candidate failed it.
     */
    private static String reasonOf(final CandidateCheck check, final String failure) {
        return check.name() + ": " + failure;
    }

    /**
     * Repairs a failed candidate ({@link #tryRepair}). If the candidate still fails, the fallback of
     *   the repair reacts to the original candidate.
     *
     * @return The repaired candidate, or the result of the fallback.
     */
    private Candidate repair(final SearchState state, final Failure failure, final Replacer replace) {
        final RunCheck runCheck = checks.get(failure.position());
        final CandidateCheck check = runCheck.check();
        final Candidate failed = failure.candidate();
        final Optional<Candidate> repaired = tryRepair(check, failed, failure.othersBefore());
        if(repaired.isPresent()) {
            return repaired.get();
        }

        final Repair repair = repairOf(check);
        final int iteration = state.getIteration();
        final TypedEObject failedInput = failed.input();
        final String reason = failure.reason();
        final int maximumAttempts = check.maximumAttempts();
        final String strategy = repair.name();
        final CheckReaction fallback = repair.fallback();
        log.warn("Iteration {}: the candidate {} still fails the check {} after {} attempts of {}, reacting with '{}'.",
                 iteration, failedInput, reason, maximumAttempts, strategy, fallback);

        return switch(fallback) {
            case WARN -> failed;
            case REPLACE -> {
                final ReplacementSource source = runCheck.source();

                yield replace.replace(failed, reason, source);
            }
            case RESAMPLE -> resample(state, failure);
            case REPAIR -> throw new IllegalStateException("The fallback of the repair '" + repair.name()
                                                           + "' cannot be 'repair'.");
        };
    }

    /**
     * @return A new candidate with the repaired values and the lineage of the failed candidate,
     *   with the properties {@code repair} and {@code attempts}: on its relationship, or on
     *   itself if it has no predecessor.
     */
    private static Candidate repaired(final Candidate failed,
                                      final TypedEObject input,
                                      final String strategy,
                                      final int attempts) {
        final Lineage lineage = failed.lineage();
        if(lineage.kind() == Lineage.Kind.NONE) {
            final Candidate repaired = new Candidate(input, Lineage.NONE);
            failed.properties()
                  .forEach(repaired::setProperty);
            repaired.setProperty(REPAIR, strategy);
            repaired.setProperty(ATTEMPTS, (long) attempts);

            return repaired;
        }

        final Map<String, Object> properties = new LinkedHashMap<>();
        properties.put(REPAIR, strategy);
        properties.put(ATTEMPTS, (long) attempts);
        final Lineage recorded = lineage.withProperties(properties);

        return new Candidate(input, recorded);
    }

    /**
     * @return The repair strategy of the check.
     * @throws IllegalStateException if the check has none.
     */
    private static Repair repairOf(final CandidateCheck check) {
        return check.repair()
                    .orElseThrow(() -> missingRepair(check));
    }

    /**
     * Creates the failed candidate again until it passes the check that failed and the checks before
     *   it ({@link #passEarlierChecks}), at most {@link CandidateCheck#maximumAttempts()} times. If
     *   no attempt passes, the last one that passed the checks before is kept, or the failed candidate
     *   itself if there is none.
     *
     * @return The candidate with the number of attempts of this check, counting the failed candidate
     *   as the first one, as property {@code attempts}. It overwrites the number of an earlier check or
     *   of a repair.
     */
    private Candidate resample(final SearchState state, final Failure failure) {
        final CandidateCheck check = checks.get(failure.position()).check();
        if(resampler == null) {
            throw new IllegalStateException("The check '" + check.name()
                                            + "' resamples, but the step cannot create a candidate again.");
        }

        final int maximumAttempts = check.maximumAttempts();
        if(maximumAttempts < 1) {
            throw new IllegalStateException("The check '" + check.name() + "' allows no attempts.");
        }

        Candidate kept = failure.candidate();
        String reason = failure.reason();
        for(int attempt = 1; attempt <= maximumAttempts; ++attempt) {
            final Candidate resampled = resampler.resample(state, failure.index());
            final Optional<Candidate> accepted = passEarlierChecks(resampled, failure);
            if(accepted.isEmpty()) {
                continue;
            }

            final Candidate candidate = accepted.get();
            final Optional<String> failureOfAttempt = check.test(candidate, failure.othersBefore());
            if(failureOfAttempt.isEmpty()) {
                return withAttempts(candidate, attempt + 1);
            }

            kept = candidate;
            reason = reasonOf(check, failureOfAttempt.get());
        }

        final int iteration = state.getIteration();
        final TypedEObject input = kept.input();
        final int numberOfAttempts = maximumAttempts + 1;
        log.warn("Iteration {}: the candidate {} still fails the check {} after {} attempts, keeping it.",
                 iteration, input, reason, numberOfAttempts);

        return withAttempts(kept, numberOfAttempts);
    }

    /**
     * @return The checks with the replacement sources of the current run.
     */
    final List<RunCheck> runChecks() {
        return checks;
    }

    /**
     * @param checks The checks of a check point, in the configured order.
     * @return The checks with new replacement sources for the current run.
     */
    static List<RunCheck> runChecksOf(final List<ConfiguredCheck> checks) {
        return checks.stream()
                     .map(RunCheck::of)
                     .toList();
    }

    /**
     * Repairs a failed candidate until it passes the check, at most
     *   {@link CandidateCheck#maximumAttempts()} times. Every attempt changes the result of
     *   the previous one.
     *
     * @param check The check with the repair.
     * @param failed The candidate that failed the check.
     * @param others The candidates that the check compares the repaired candidate with.
     * @return The repaired candidate: the lineage of the failed candidate with the properties
     *   {@code repair} and {@code attempts} (on itself if it has no predecessor), empty if the
     *   candidate still fails.
     */
    private static Optional<Candidate> tryRepair(final CandidateCheck check,
                                                 final Candidate failed,
                                                 final List<Candidate> others) {
        final Repair repair = repairOf(check);
        final String strategy = repair.name();

        TypedEObject input = failed.input();
        for(int attempt = 1; attempt <= check.maximumAttempts(); ++attempt) {
            input = repair.attempt().apply(input);

            final Candidate repaired = repaired(failed, input, strategy, attempt);
            if(check.test(repaired, others).isEmpty()) {
                return Optional.of(repaired);
            }
        }

        return Optional.empty();
    }

    /**
     * @return The candidate with the number of attempts as property {@code attempts}, which overwrites
     *   an earlier number: on its relationships, or on itself if it has no predecessor.
     */
    private static Candidate withAttempts(final Candidate candidate, final int attempts) {
        return candidate.withProperty(ATTEMPTS, (long) attempts);
    }

    /**
     * A candidate that failed a check in the pass of the check over the list.
     *
     * @param candidate The failed candidate.
     * @param reason Why it failed, with the name of the check.
     * @param index The index of the candidate in the list.
     * @param position The position of the check among the checks of the step.
     * @param othersBefore The candidates that the failed check compares the candidate with: the
     *   population and the candidates before it.
     * @param allOthers The candidates that the checks before the failed one compare the candidate
     *   with, which have already tested the whole list: the population and all other candidates.
     */
    private record Failure(Candidate candidate,
                           String reason,
                           int index,
                           int position,
                           List<Candidate> othersBefore,
                           List<Candidate> allOthers) {
    }

    /**
     * Creates the replacement of a failed candidate.
     */
    @FunctionalInterface
    interface Replacer {
        /**
         * @param failed The candidate that failed.
         * @param reason Why it failed, with the name of the check.
         * @param source The source of the replacement.
         * @return The replacement.
         */
        Candidate replace(Candidate failed, String reason, ReplacementSource source);
    }

    /**
     * A check with the replacement source of the current run.
     *
     * @param check The check.
     * @param source The replacement source, {@code null} if the check does not replace.
     */
    record RunCheck(CandidateCheck check, ReplacementSource source) {
        /**
         * @param configured A configured check.
         * @return The check with a new replacement source for the current run, without source
         *   if the check does not replace.
         */
        static RunCheck of(final ConfiguredCheck configured) {
            final CandidateCheck check = configured.check();
            final Supplier<ReplacementSource> sources = configured.sources();
            final ReplacementSource source = sources == null ? null : sources.get();

            return new RunCheck(check, source);
        }
    }
}
