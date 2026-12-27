package de.evoal.optimisation.cma_es.main.restart;

import java.util.Optional;
import java.util.random.RandomGenerator;

/**
 * The sequence of runs of a restart strategy within one optimisation run. A new schedule is
 *   created for every optimisation run.
 */
public interface RestartSchedule {
    /**
     * @return The setting of the first run.
     */
    RunSetting first();

    /**
     * @param candidates The number of candidates of the populations of the run that just ended,
     *   lambda per iteration. With the evaluation strategy 'resampling', this is the number of
     *   evaluations divided by the samples per candidate.
     * @param random The random numbers of the strategy.
     * @return The setting of the next run, or empty if the strategy does not restart.
     */
    Optional<RunSetting> next(long candidates, RandomGenerator random);
}
