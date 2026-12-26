package de.evoal.optimisation.ea.api.selection;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import de.evoal.optimisation.api.run.Candidate;
import de.evoal.optimisation.api.run.Lineage;

/**
 * The crowded-comparison operator of NSGA-II (Deb et al. 2002, section III-B): a candidate in
 *   a lower front is better. In the same front, the one with the larger crowding distance is
 *   better. Front and crowding distance are the candidate properties {@value #FRONT} and
 *   {@value #CROWDING_DISTANCE}, which {@code 'nsga2-selection'} and the sorting of the
 *   population ({@link #assign}) set.
 * <p>
 * A member of the population is a copy of the candidate the replacement selected (an
 *   identity of it). If the member has no front, the properties of its predecessor are used.
 * <p>
 * The fitness that NSGA-II compares has to be numbers: a NaN component stops the run
 *   ({@link #fitnessOf}), since it would be incomparable with every other value and keep an
 *   arbitrary rank. A constraint violation cannot be NaN ({@link #violationsOf}). An infinite value
 *   is allowed.
 */
public final class CrowdedOrder implements CandidateOrder {
    /**
     * The property with the front of a candidate (a {@code Long}), 0 for the first front.
     */
    public static final String FRONT = "front";

    /**
     * The property with the crowding distance of a candidate within its front.
     */
    public static final String CROWDING_DISTANCE = "crowding-distance";

    @Override
    public int compare(final Candidate first, final Candidate second) {
        final Ranked a = ranked(first);
        final Ranked b = ranked(second);

        // a lower front is better
        final int byFront = Integer.compare(b.front(), a.front());
        if(byFront != 0) {
            return byFront;
        }

        // a larger crowding distance is better
        return Double.compare(a.distance(), b.distance());
    }

    /**
     * @return Whether the candidate or its predecessor has a front.
     */
    public static boolean isRanked(final Candidate candidate) {
        return rankedSource(candidate).isPresent();
    }

    /**
     * @param candidate An evaluated candidate.
     * @param group The constraint group of the sorting, {@code null} if there is none.
     * @return Whether the candidate or its predecessor has a front that was sorted on the fitness and
     *   the violation of the group that the candidate has now. A re-evaluation of the candidate can
     *   change them ({@code 're-evaluation'}).
     * @throws IllegalArgumentException if the problem has no constraint in the group.
     */
    public static boolean isRankedOnCurrentValues(final Candidate candidate, final String group) {
        final Optional<Candidate> source = rankedSource(candidate);
        if(source.isEmpty()) {
            return false;
        }

        final Candidate ranked = source.get();
        final double[] current = candidate.fitness()
                                          .values();
        final double[] sorted = ranked.fitness()
                                      .values();
        if(!Arrays.equals(current, sorted)) {
            return false;
        }

        if(group == null) {
            return true;
        }

        final double currentViolation = candidate.evaluation()
                                                 .violations()
                                                 .violation(group);
        final double sortedViolation = ranked.evaluation()
                                             .violations()
                                             .violation(group);

        return Double.compare(currentViolation, sortedViolation) == 0;
    }

    /**
     * Sorts the candidates into non-dominated fronts on their canonical fitness and sets the
     *   properties {@value #FRONT} and {@value #CROWDING_DISTANCE} of every candidate.
     *
     * @param candidates The evaluated candidates.
     * @return The indices of the candidates in every front, the first front first.
     */
    public static List<List<Integer>> assign(final List<Candidate> candidates) {
        return assign(candidates, null);
    }

    /**
     * Sorts the candidates into non-dominated fronts on their canonical fitness and sets the
     *   properties {@value #FRONT} and {@value #CROWDING_DISTANCE} of every candidate. With a
     *   constraint group, the sorting uses constrained domination on the violation of the group
     *   ({@link ParetoFronts#fronts(List, double[])}).
     *
     * @param candidates The evaluated candidates.
     * @param group The constraint group, {@code null} for plain Pareto dominance.
     * @return The indices of the candidates in every front, the first front first.
     * @throws IllegalArgumentException if the problem has no constraint in the group.
     * @throws IllegalStateException if a component of a fitness is NaN.
     */
    public static List<List<Integer>> assign(final List<Candidate> candidates, final String group) {
        final List<double[]> fitness = fitnessOf(candidates);
        final double[] violations = violationsOf(candidates, group);
        final List<List<Integer>> fronts = ParetoFronts.fronts(fitness, violations);

        for(int f = 0; f < fronts.size(); ++f) {
            final List<Integer> front = fronts.get(f);
            final double[] distances = ParetoFronts.crowdingDistances(fitness, front);

            for(int i = 0; i < front.size(); ++i) {
                final Candidate candidate = candidates.get(front.get(i));
                candidate.setProperty(FRONT, (long) f);
                candidate.setProperty(CROWDING_DISTANCE, distances[i]);
            }
        }

        return fronts;
    }

    /**
     * @param candidates The evaluated candidates.
     * @return The canonical fitness of every candidate.
     * @throws IllegalStateException if a component of a fitness is NaN, naming the candidate and the
     *   component.
     */
    public static List<double[]> fitnessOf(final List<Candidate> candidates) {
        final List<double[]> fitness = new ArrayList<>(candidates.size());
        for(final Candidate candidate : candidates) {
            final double[] values = candidate.fitness()
                                             .values();
            for(int component = 0; component < values.length; ++component) {
                if(Double.isNaN(values[component])) {
                    throw new IllegalStateException("NSGA-II needs a fitness of numbers, but component "
                                                    + (component + 1) + " of " + values.length
                                                    + " of the fitness of " + candidate + " is NaN.");
                }
            }

            fitness.add(values);
        }

        return fitness;
    }

    private static Ranked ranked(final Candidate candidate) {
        final Candidate source = rankedSource(candidate)
                .orElseThrow(() -> new IllegalStateException("The candidate " + candidate.input()
                                                             + " has no front; 'crowded-comparator' needs "
                                                             + "'nsga2-selection'."));

        return new Ranked(((Number) source.properties().get(FRONT)).intValue(),
                          ((Number) source.properties().get(CROWDING_DISTANCE)).doubleValue());
    }

    private static Optional<Candidate> rankedSource(final Candidate candidate) {
        if(candidate.properties().containsKey(FRONT)) {
            return Optional.of(candidate);
        }

        final Lineage lineage = candidate.lineage();
        if(lineage.kind() == Lineage.Kind.IDENTITY && lineage.predecessor().properties().containsKey(FRONT)) {
            return Optional.of(lineage.predecessor());
        }

        return Optional.empty();
    }

    /**
     * @param candidates The evaluated candidates.
     * @param group The constraint group, {@code null} if there is none.
     * @return The violation of the group of every candidate, all 0 without a group.
     * @throws IllegalArgumentException if the problem has no constraint in the group.
     */
    public static double[] violationsOf(final List<Candidate> candidates, final String group) {
        if(group == null) {
            return new double[candidates.size()];
        }

        final double[] violations = new double[candidates.size()];
        for(int i = 0; i < violations.length; ++i) {
            final Candidate candidate = candidates.get(i);
            // a ViolationRecord rejects a negative or NaN degree, so the sum of the degrees of the group is no NaN
            violations[i] = candidate.evaluation()
                                     .violations()
                                     .violation(group);
        }

        return violations;
    }

    private record Ranked(int front, double distance) {
    }
}
