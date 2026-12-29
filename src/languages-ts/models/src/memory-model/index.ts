/**
 * The types of the JSON files of the memory model, the folder that the writer `'memory-model'` of an EvoAl
 *   run writes: `ExecutionInformation` of `execution-information.json`, `Iteration` of
 *   `iteration-<number>.json`, `ExecutionFinished` of `execution-finished.json` and a type per object of
 *   their JSON schemas, e.g. `Individual` or `MetricDefinition`. The build generates them from the schemas
 *   in `de.evoal.optimisation.api`, which the module exports as well (`SCHEMAS`, `FORMAT_VERSION`), and the
 *   names of the folders, files and core metrics of the format, which the schemas do not hold.
 *
 * The module is the subpath `@evoal/models/memory-model`. It imports nothing from the language models of
 *   the package, so a reader of the memory model, e.g. a webview, does not load TypeMF. A type is no check:
 *   a reader compares `formatVersion` with {@link FORMAT_VERSION} first, or validates a file against the
 *   schemas.
 */
export * from '../generated/memory-model/index.js';
export * from './format.js';
