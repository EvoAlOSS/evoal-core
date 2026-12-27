package de.evoal.optimisation.main.statistics.memory;

import java.util.List;

import de.evoal.optimisation.api.execution.EvaluationPosition;

/**
 * What is needed to repeat a run, written as {@code setup} into
 *   {@code execution-information.json}.
 *
 * @param evoalVersion The version of EvoAl that executed the run.
 * @param seed The seed of the EvoAl execution, the same for all of its runs.
 * @param run The index of the run within the EvoAl execution. The random numbers of the run
 *   are derived from the seed, the run and the name of the requesting component.
 * @param evaluationPosition The position of the run in the evaluation setup, {@code null} for
 *   a single run.
 * @param overrides The overrides of values of the configuration file ({@code -Bcore:override}) that the run applied,
 *   in their order, with the paths of their string literals written as in the run record, empty for none.
 */
public record RunSetup(String evoalVersion, long seed, long run, EvaluationPosition evaluationPosition,
                       List<String> overrides) {
    /**
     * Keeps a copy of the overrides, none for {@code null}.
     */
    public RunSetup {
        overrides = overrides == null ? List.of() : List.copyOf(overrides);
    }

    /**
     * A setup of a run without overrides.
     */
    public RunSetup(final String evoalVersion, final long seed, final long run,
                    final EvaluationPosition evaluationPosition) {
        this(evoalVersion, seed, run, evaluationPosition, List.of());
    }
}
