package de.evoal.optimisation.cma_es.main.distribution;

/**
 * The learning rates of the DL type {@code 'learning-rates'}. A value that is {@code null}
 *   is not configured and keeps its default of table 1 of the tutorial.
 *
 * @param cSigma The learning rate c_sigma of the evolution path of the step size.
 * @param dSigma The damping d_sigma of the step size update.
 * @param cC The learning rate c_c of the evolution path of the rank-one update.
 * @param c1 The learning rate c_1 of the rank-one update.
 * @param cMu The learning rate c_mu of the rank-mu update.
 * @param cM The learning rate c_m of the mean.
 */
public record LearningRates(Double cSigma, Double dSigma, Double cC, Double c1, Double cMu, Double cM) {
    /**
     * No configured learning rate: every rate has its default.
     */
    public static final LearningRates DEFAULTS = new LearningRates(null, null, null, null, null, null);

    /**
     * @return The configured value, or the default if the value is not configured.
     */
    static double orDefault(final Double configured, final double defaultValue) {
        return configured == null ? defaultValue : configured;
    }
}
