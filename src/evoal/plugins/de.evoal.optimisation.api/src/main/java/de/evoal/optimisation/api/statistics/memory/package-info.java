/**
 * The format of the memory model (the files of the writer {@code 'memory-model'}) and its reader:
 *   {@link de.evoal.optimisation.api.statistics.memory.MemoryModelReader} delivers the candidates of
 *   finished runs with their models.
 * <p>
 * The metrics of a run are in the {@code metrics} of its files, among them the times of the run in
 *   milliseconds since 1970-01-01T00:00:00Z (UTC): {@code run.start} in both execution files,
 *   {@code iteration.end} in every iteration file and {@code run.end} in {@code execution-finished.json}
 *   ({@link de.evoal.optimisation.api.run.RunTimes}). Durations are their differences.
 */
package de.evoal.optimisation.api.statistics.memory;
