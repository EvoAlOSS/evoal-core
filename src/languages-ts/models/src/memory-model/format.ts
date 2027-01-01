/**
 * The facts of the memory model format that its schemas do not hold: the names of the folders and files
 *   and of the core metrics. Each has the name of the Java constant or method in `de.evoal.optimisation.api`
 *   that defines it, and `test/memory-model.test.ts` compares them with the Java sources.
 */

/** The name of the folder of the memory model in the output folder (`MemoryModelFormat.FOLDER_NAME`). */
export const FOLDER_NAME = 'memory-model';

/**
 * The file with the description of the run, written before iteration 0, with the type
 *   `ExecutionInformation` (`MemoryModelFormat.EXECUTION_INFORMATION`).
 */
export const EXECUTION_INFORMATION = 'execution-information.json';

/**
 * The file that is written after the last iteration, with the type `ExecutionFinished`. Without it, the run
 *   was aborted or is still running (`MemoryModelFormat.EXECUTION_FINISHED`).
 */
export const EXECUTION_FINISHED = 'execution-finished.json';

/**
 * The subfolder of the folder of a run that holds the files while they are written. Every file is moved out
 *   of it in one step, so a reader never sees a partially written file and ignores the subfolder
 *   (`MemoryModelFolder.INCOMPLETE_FOLDER`).
 */
export const INCOMPLETE_FOLDER = '.incomplete';

/**
 * The names of the folders of the repetitions of an evaluation, `repetition-<n>`, directly in the folder of
 *   the memory model or in the folder of a target point (`RunFolders.REPETITION`).
 */
export const REPETITION = /^repetition-[0-9]+$/;

/**
 * The names of the folders of the target points of an evaluation, `target-<m>`, which hold the folders of
 *   their repetitions (`RunFolders.TARGET`).
 */
export const TARGET = /^target-[0-9]+$/;

/**
 * The name of the execution metric with the number of the last iteration that the run can reach, the plan
 *   of its stopping criteria. Iteration 0 is the initial population, so 0 is a valid value
 *   (`IterationBudgetReporting.METRIC_NAME`).
 */
export const ITERATIONS_BUDGET = 'iterations.budget';

/**
 * The time of the start of the run, an execution metric in the `metrics` of `execution-information.json`
 *   and of `execution-finished.json`: an integer, Unix milliseconds (UTC). Folders of nightly builds of
 *   2027.4.0 from before the times were recorded lack it (`RunTimes.RUN_START`).
 */
export const RUN_START = 'run.start';

/**
 * The time at which the kernel finished an iteration, an iteration metric in the `metrics` of every
 *   `iteration-<number>.json`: an integer, Unix milliseconds (UTC). Folders of nightly builds of
 *   2027.4.0 from before the times were recorded lack it (`RunTimes.ITERATION_END`).
 */
export const ITERATION_END = 'iteration.end';

/**
 * The time of the end of the run, an execution metric in the `metrics` of `execution-finished.json`: an
 *   integer, Unix milliseconds (UTC). Folders of nightly builds of 2027.4.0 from before the times were
 *   recorded lack it (`RunTimes.RUN_END`).
 */
export const RUN_END = 'run.end';

/**
 * Which evaluations a budget counts (the literals of the DL enum `'evaluation-count'`, Java
 *   `EvaluationCount`): those of the real optimisation function, the predictions of a surrogate model, or
 *   both together.
 */
export type EvaluationCount = 'real' | 'surrogate' | 'all';

/**
 * The sources of evaluations that a run counts (Java `EvaluationSource`): the real optimisation function or a
 *   surrogate model.
 */
export type EvaluationSource = 'real' | 'surrogate';

/**
 * The position of a run in the evaluation setup, which repeats the search, optionally for each point of a
 *   target file (Java `EvaluationPosition`). `setup` of `execution-information.json` holds these numbers.
 */
export interface EvaluationPosition {
    /** The index of the repetition for the current target, starting at 0. */
    readonly repetition: number;

    /** The number of repetitions per target. */
    readonly numberOfRepetitions: number;

    /** The index of the target point, starting at 0. Only meaningful if {@link numberOfTargets} is not 0. */
    readonly target: number;

    /** The number of target points, 0 if no target file is used. */
    readonly numberOfTargets: number;
}

/**
 * @param count The evaluations that the budget counts.
 * @returns The name of the execution metric that holds the evaluation budget, e.g. `evaluations.real.budget`
 *   (`EvaluationCount.getBudgetMetricName()`).
 */
export function evaluationBudgetMetric(count: EvaluationCount): string {
    return `evaluations.${count}.budget`;
}

/**
 * @param source The source of the evaluations.
 * @returns The name of the iteration metric that counts the evaluations of the source since the start of the run,
 *   e.g. `evaluations.real` (`EvaluationSource.getMetricName()`). Every iteration has both counters. Core records no
 *   counter of all evaluations: the sum of the two is what the budget `evaluations.all.budget` limits.
 */
export function evaluationCounterMetric(source: EvaluationSource): string {
    return `evaluations.${source}`;
}

/**
 * @param number The number of the iteration, starting at 0.
 * @returns The name of the file of the iteration, e.g. `iteration-3.json`, with the type `Iteration`
 *   (`MemoryModelFormat.iterationFile(int)`).
 */
export function iterationFile(number: number): string {
    return `iteration-${number}.json`;
}

/**
 * @param position The position of a run in the evaluation setup.
 * @returns The folder of the run below the folder of the memory model, e.g. `repetition-07` or
 *   `target-2/repetition-07`. The numbers are padded with zeros to the width of the largest index, so the
 *   folders sort in order (`EvaluationPosition.relativeFolder()`).
 */
export function relativeFolder(position: EvaluationPosition): string {
    const repetitionFolder = `repetition-${padded(position.repetition, position.numberOfRepetitions)}`;
    if(position.numberOfTargets <= 0) {
        return repetitionFolder;
    }

    return `target-${padded(position.target, position.numberOfTargets)}/${repetitionFolder}`;
}

/** @returns The index, padded with zeros to the number of digits of the largest index (`count - 1`). */
function padded(index: number, count: number): string {
    const largestIndex = Math.max(count - 1, 0);
    const width = String(largestIndex).length;

    return String(index).padStart(width, '0');
}
