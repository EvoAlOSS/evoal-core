package de.evoal.optimisation.cma_es.main.distribution;

/**
 * The configured values of the DL type {@code 'strategy-parameters'}. A value that is
 *   {@code null} is not configured and keeps its default of table 1 of the tutorial. The
 *   resolved values of a run are the {@link StrategyParameters}.
 *
 * @param cSigma The decay rate c_sigma of the conjugate evolution path p_sigma for the step-size
 *   control.
 * @param dSigma The damping parameter d_sigma of the step size update.
 * @param cC The decay rate c_c of the evolution path p_c for the rank-one update of the
 *   covariance matrix.
 * @param c1 The learning rate c_1 of the rank-one update.
 * @param cMu The learning rate c_mu of the rank-mu update.
 * @param cM The learning rate c_m of the mean.
 */
public record ConfiguredStrategyParameters(Double cSigma, Double dSigma, Double cC, Double c1, Double cMu, Double cM) {
    /**
     * No configured strategy parameter: every parameter has its default.
     */
    public static final ConfiguredStrategyParameters DEFAULTS
            = new ConfiguredStrategyParameters(null, null, null, null, null, null);

    /**
     * @return The configured value, or the default if the value is not configured.
     */
    static double orDefault(final Double configured, final double defaultValue) {
        return configured == null ? defaultValue : configured;
    }
}
