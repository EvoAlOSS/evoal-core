package de.evoal.optimisation.cma_es.main.distribution;

import java.util.Optional;

/**
 * The termination criteria of a CMA-ES run, as recommended in appendix B.3 of N. Hansen: The
 *   CMA evolution strategy: a tutorial, arXiv:1604.00772v2, 2023. A run that meets one of
 *   them ends, and a restart strategy then starts the next run. With L = 10 + ceil(30 n / lambda):
 * <ul>
 *   <li>{@code no-effect-axis}: adding 0.1 standard deviations along the principal axis
 *     (g mod n) + 1 of C does not change m (footnote 31 of the tutorial, with the generation
 *     g, the axes of the full model in ascending order of their eigenvalues and the
 *     coordinate axes of the diagonal model), one axis per iteration,</li>
 *   <li>{@code no-effect-coord}: adding 0.2 standard deviations in a single coordinate does
 *     not change m,</li>
 *   <li>{@code condition-cov}: the condition number of C exceeds the limit,</li>
 *   <li>{@code equal-fun-values}: the best values of the last L iterations are equal,</li>
 *   <li>{@code stagnation}: in the histories of the best and of the median values over the
 *     last 20 % of all iterations of the run, but at least 120 + 30 n / lambda and at most
 *     20 000, the median of the most recent 30 % is not better than the median of the first
 *     30 %,</li>
 *   <li>{@code tol-x-up}: sigma max(diag(D)) increased by more than the factor,</li>
 *   <li>{@code tol-fun}: the range of the best values of the last L iterations and of all
 *     values of the last iteration is below the tolerance,</li>
 *   <li>{@code tol-x}: sigma sqrt(C_ii) and sigma |p_c,i| are below the tolerance times the
 *     initial step size in every coordinate.</li>
 * </ul>
 *
 * @param tolFun The tolerance of 'tol-fun', 0 turns the criterion off.
 * @param tolX The tolerance of 'tol-x' relative to the initial step size, 0 turns it off.
 * @param tolXUp The factor of 'tol-x-up', above 1.
 * @param conditionCov The limit of 'condition-cov', above 1 and below 1e20: the condition
 *   number of both covariance models is at most 1e20, so a higher limit would never hold. The
 *   full model raises small eigenvalues of its decomposition and leaves C unchanged, the
 *   diagonal model raises small variances of C.
 * @param conditionCovCheck Whether 'condition-cov' is checked.
 * @param noEffectAxis Whether 'no-effect-axis' is checked.
 * @param noEffectCoord Whether 'no-effect-coord' is checked.
 * @param equalFunValues Whether 'equal-fun-values' is checked.
 * @param stagnation Whether 'stagnation' is checked.
 */
public record TerminationCriteria(double tolFun,
                                  double tolX,
                                  double tolXUp,
                                  double conditionCov,
                                  boolean conditionCovCheck,
                                  boolean noEffectAxis,
                                  boolean noEffectCoord,
                                  boolean equalFunValues,
                                  boolean stagnation) {
    /**
     * The criteria with the values of the tutorial: 'tol-fun' 1e-12, 'tol-x' 1e-12,
     *   'tol-x-up' 1e4, 'condition-cov' 1e14 and all other criteria.
     */
    public static final TerminationCriteria DEFAULTS = new TerminationCriteria(1.0e-12, 1.0e-12, 1.0e4, 1.0e14,
                                                                               true, true, true, true, true);

    /**
     * @param distribution The distribution of the run after its update.
     * @param history The values of the iterations of the run.
     * @param initialStepSize The step size at the start of the run.
     * @return The name of the first criterion that the run meets, in the order of the list
     *   above, or empty.
     */
    public Optional<String> check(final Distribution distribution,
                                  final RunHistory history,
                                  final double initialStepSize) {
        final int dimension = distribution.parameters().dimension();
        final int populationSize = distribution.parameters().populationSize();
        final int historyLength = 10 + (int) Math.ceil(30.0 * dimension / populationSize);

        if(noEffectAxis && hasNoEffectAxis(distribution)) {
            return Optional.of("no-effect-axis");
        }
        if(noEffectCoord && hasNoEffectCoordinate(distribution)) {
            return Optional.of("no-effect-coord");
        }
        if(conditionCovCheck && distribution.covariance().conditionNumber() > conditionCov) {
            return Optional.of("condition-cov");
        }
        if(equalFunValues && hasEqualBestValues(history, historyLength)) {
            return Optional.of("equal-fun-values");
        }
        if(stagnation && isStagnating(history, dimension, populationSize)) {
            return Optional.of("stagnation");
        }

        final double spread = distribution.stepSize() * distribution.covariance().largestAxis();
        if(spread > tolXUp * initialStepSize) {
            return Optional.of("tol-x-up");
        }
        if(hasSmallFunctionRange(history, historyLength)) {
            return Optional.of("tol-fun");
        }
        if(isWithinTolX(distribution, initialStepSize)) {
            return Optional.of("tol-x");
        }

        return Optional.empty();
    }

    private static boolean hasEqualBestValues(final RunHistory history, final int historyLength) {
        if(history.size() < historyLength) {
            return false;
        }

        final double smallest = history.smallestBest(historyLength);
        final double largest = history.largestBest(historyLength);

        return largest - smallest == 0.0;
    }

    /**
     * @return Whether m does not change by 0.1 sigma times the principal axis (g mod n) + 1,
     *   counted from 1, with the generation g of the distribution. The full model orders its
     *   axes by ascending eigenvalue, the axes of the diagonal model are the coordinate axes.
     *   One axis per iteration is the definition of footnote 31 of the tutorial and costs O(n).
     */
    private static boolean hasNoEffectAxis(final Distribution distribution) {
        final double[] mean = distribution.mean();
        final double factor = 0.1 * distribution.stepSize();
        final int axis = distribution.updates() % mean.length;
        final double[] principal = distribution.covariance().principalAxis(axis);

        for(int i = 0; i < mean.length; ++i) {
            if(mean[i] + factor * principal[i] != mean[i]) {
                return false;
            }
        }

        return true;
    }

    /**
     * @return Whether m_i does not change by 0.2 sigma sqrt(C_ii), for some coordinate i.
     */
    private static boolean hasNoEffectCoordinate(final Distribution distribution) {
        final double[] mean = distribution.mean();
        final double factor = 0.2 * distribution.stepSize();

        for(int i = 0; i < mean.length; ++i) {
            final double deviation = Math.sqrt(distribution.covariance().variance(i));
            if(mean[i] + factor * deviation == mean[i]) {
                return true;
            }
        }

        return false;
    }

    private boolean hasSmallFunctionRange(final RunHistory history, final int historyLength) {
        if(history.size() < historyLength) {
            return false;
        }

        final double[] last = history.lastValues();
        final double smallestBest = history.smallestBest(historyLength);
        final double largestBest = history.largestBest(historyLength);
        final double smallest = Math.min(last[0], smallestBest);
        final double largest = Math.max(last[last.length - 1], largestBest);

        return largest - smallest < tolFun;
    }

    /**
     * @return Whether the median of the most recent part of the window is not better than
     *   the median of its first part, for the best and for the median values.
     */
    private static boolean isNotBetter(final RunHistory history, final int windowLength, final int part) {
        final double firstBest = history.medianOfBestValues(windowLength, part);
        final double latestBest = history.medianOfBestValues(part, part);
        if(latestBest < firstBest) {
            return false;
        }

        final double firstMedian = history.medianOfMedianValues(windowLength, part);
        final double latestMedian = history.medianOfMedianValues(part, part);

        return latestMedian >= firstMedian;
    }

    /**
     * @return Whether the run stagnates. The window is 20 % of all iterations of the run, also
     *   of those the history no longer keeps, but at least 120 + 30 n / lambda and at most
     *   {@link RunHistory#MAXIMUM_LENGTH}, as appendix B.3 of the tutorial sets it.
     */
    private static boolean isStagnating(final RunHistory history, final int dimension, final int populationSize) {
        final int iterations = history.iterations();
        final int minimum = (int) Math.ceil(120.0 + 30.0 * dimension / populationSize);
        if(iterations < minimum) {
            return false;
        }

        final int fifth = (int) Math.ceil(0.2 * iterations);
        final int windowLength = Math.min(RunHistory.MAXIMUM_LENGTH, Math.max(minimum, fifth));
        final int part = (int) Math.ceil(0.3 * windowLength);

        return isNotBetter(history, windowLength, part);
    }

    private boolean isWithinTolX(final Distribution distribution, final double initialStepSize) {
        final double tolerance = tolX * initialStepSize;
        final double stepSize = distribution.stepSize();
        final double[] path = distribution.rankOnePath();

        for(int i = 0; i < path.length; ++i) {
            final double deviation = stepSize * Math.sqrt(distribution.covariance().variance(i));
            final double pathLength = stepSize * Math.abs(path[i]);
            if(deviation >= tolerance || pathLength >= tolerance) {
                return false;
            }
        }

        return true;
    }
}
