package de.evoal.optimisation.api.checks;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import lombok.extern.slf4j.Slf4j;

import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.optimisation.api.fitness.Evaluation;
import de.evoal.optimisation.api.run.Candidate;
import de.evoal.optimisation.api.run.Lineage;
import de.evoal.optimisation.api.steps.Check;
import de.evoal.optimisation.api.steps.SearchState;

/**
 * Applies the checks of one check point to a list of candidates, in the configured order.
 *   A check tests the candidates as the checks before it left them. The description names
 *   every check with its reaction and, after an execution, how many candidates failed.
 */
@Slf4j
abstract class CheckStep implements Check {
    /**
     * The name of the property with the number of attempts to create a resampled candidate,
     *   including the first one, or of the repair of a repaired candidate.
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
     * @param candidates The candidates to test.
     * @param replace Creates the replacement of a failed candidate with the reason.
     * @return The candidates after the reactions, in the same order.
     */
    final List<Candidate> apply(final SearchState state,
                                final List<Candidate> candidates,
                                final Replacer replace) {
        final List<Candidate> result = new ArrayList<>(candidates);
        final List<Integer> counts = new ArrayList<>();

        for(final RunCheck runCheck : checks) {
            final CandidateCheck check = runCheck.check();
            int failed = 0;

            for(int i = 0; i < result.size(); ++i) {
                final Candidate candidate = result.get(i);
                final Optional<String> failure = check.test(candidate);
                if(failure.isEmpty()) {
                    continue;
                }

                failed += 1;
                final String reason = check.name() + ": " + failure.get();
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
                        final Candidate resampled = resample(state, i, check);
                        result.set(i, resampled);
                    }
                    case REPAIR -> {
                        final Candidate repaired = repair(state, i, runCheck, candidate, reason, replace);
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
     * Repairs a failed candidate until it passes the check, at most
     *   {@link CandidateCheck#maximumAttempts()} times. Every attempt changes the result of
     *   the previous one. If the candidate still fails, the fallback of the repair reacts to
     *   the original candidate.
     *
     * @return The repaired candidate: the lineage of the failed candidate with the properties
     *   {@code repair} and {@code attempts} (on itself if it has no predecessor), or the result
     *   of the fallback.
     */
    private Candidate repair(final SearchState state,
                             final int index,
                             final RunCheck runCheck,
                             final Candidate failed,
                             final String reason,
                             final Replacer replace) {
        final CandidateCheck check = runCheck.check();
        final Repair repair = check.repair()
                                   .orElseThrow(() -> missingRepair(check));

        TypedEObject input = failed.input();
        for(int attempt = 1; attempt <= check.maximumAttempts(); ++attempt) {
            input = repair.attempt().apply(input);

            final String strategy = repair.name();
            final Candidate repaired = repaired(failed, input, strategy, attempt);
            if(check.test(repaired).isEmpty()) {
                return repaired;
            }
        }

        final int iteration = state.getIteration();
        final TypedEObject failedInput = failed.input();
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
            case RESAMPLE -> resample(state, index, check);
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
     * Creates the candidate at the index again until it passes the check, at most
     *   {@link CandidateCheck#maximumAttempts()} times. The last candidate is kept.
     *
     * @return The candidate with the number of attempts, including the first one, as property
     *   {@code attempts}.
     */
    private Candidate resample(final SearchState state,
                               final int index,
                               final CandidateCheck check) {
        if(resampler == null) {
            throw new IllegalStateException("The check '" + check.name()
                                            + "' resamples, but the step cannot create a candidate again.");
        }

        for(int attempt = 1; attempt <= check.maximumAttempts(); ++attempt) {
            final Candidate resampled = resampler.resample(state, index);
            final Optional<String> failure = check.test(resampled);
            final boolean passes = failure.isEmpty();

            if(passes || attempt == check.maximumAttempts()) {
                if(!passes) {
                    final String reason = check.name() + ": " + failure.get();
                    final int iteration = state.getIteration();
                    final TypedEObject input = resampled.input();
                    log.warn("Iteration {}: the candidate {} still fails the check {} after {} attempts, keeping it.",
                             iteration, input, reason, attempt + 1);
                }

                return withAttempts(resampled, attempt + 1);
            }
        }

        throw new IllegalStateException("The check '" + check.name() + "' allows no attempts.");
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
     * @return The candidate with the number of attempts as property {@code attempts}: on its
     *   relationship, or on itself if it has no predecessor.
     */
    private static Candidate withAttempts(final Candidate candidate, final int attempts) {
        final Lineage lineage = candidate.lineage();
        if(lineage.kind() == Lineage.Kind.NONE) {
            candidate.setProperty(ATTEMPTS, (long) attempts);

            return candidate;
        }

        final Lineage counted = lineage.withProperty(ATTEMPTS, (long) attempts);
        final TypedEObject input = candidate.input();
        if(candidate.isEvaluated()) {
            final Evaluation evaluation = candidate.evaluation();

            return Candidate.evaluated(input, evaluation, counted);
        }

        return new Candidate(input, counted);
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
