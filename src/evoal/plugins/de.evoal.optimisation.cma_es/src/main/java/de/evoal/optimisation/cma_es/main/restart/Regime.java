package de.evoal.optimisation.cma_es.main.restart;

/**
 * The regime of a CMA-ES run of a restart strategy. The log shows its name.
 */
public enum Regime {
    /**
     * A run without restart strategy, or the setting of {@link RunSetting#of(int)}.
     */
    DEFAULT("default"),

    /**
     * A run with a population size that grows by the factor per restart (IPOP, large
     *   restarts of BIPOP).
     */
    LARGE("large"),

    /**
     * A run of the small regime of BIPOP, including its first run.
     */
    SMALL("small");

    /**
     * The name of the regime in the log.
     */
    private final String name;

    Regime(final String name) {
        this.name = name;
    }

    @Override
    public String toString() {
        return name;
    }
}
