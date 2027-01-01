# @evoal/models

The classes of EvoAl's language models for [TypeMF](https://www.npmjs.com/package/@typemf/core), the
TypeScript counterpart of the EMF classes that EvoAl's Java code uses: base, definitions,
expressions, types, DL, DDL, OL, execution, generator and MLL. TypeMF generates them from the
`.ecore` files of `de.evoal.languages`. Each model is a namespace of its own, e.g.
`definitions.DefinitionsPackageImpl.eINSTANCE` or `expressions.ExpressionsPackageImpl`. The package
imports neither Node nor VS Code, so it also runs in a browser, and depends on neither
`@evoal/language` nor `@evoal/language-node`. `@evoal/language` uses it to export the models of a
configuration as XMI.

The subpath `@evoal/models/memory-model` holds the types of the memory model, the JSON files that an
EvoAl run writes into the folder `memory-model` of its output, generated from their JSON schemas (see
"The memory model").

## The memory model

`@evoal/models/memory-model` describes the files of the memory model of format 2027.4.0:

- `ExecutionInformation` (`execution-information.json`), `Iteration` (`iteration-<number>.json`) and
  `ExecutionFinished` (`execution-finished.json`), and a type for each object of their JSON schemas,
  e.g. `Individual`, `Relationship`, `MetricDefinition` or `Metrics`, with the descriptions of the
  schemas as TSDoc. A `metrics` map maps a metric name to a number or to one of the strings `'NaN'`,
  `'Infinity'` and `'-Infinity'`: a reader finds a metric by its name and its definition in
  `metricDefinitions`.
- `SCHEMAS`, the four JSON schemas (`common`, `executionInformation`, `iteration` and
  `executionFinished`), for a validator, which needs all four, since they refer to each other.
- `FORMAT_VERSION`, the value of `formatVersion` in every file.
- The names of the folders, files and core metrics of the format with the names of their Java
  constants, e.g. `FOLDER_NAME`, `EXECUTION_INFORMATION`, `iterationFile(n)`, `INCOMPLETE_FOLDER`,
  `relativeFolder(position)` of the runs of an evaluation, `ITERATIONS_BUDGET`,
  `evaluationBudgetMetric(count)`, `evaluationCounterMetric(source)` and the times `RUN_START`,
  `ITERATION_END` and `RUN_END`.

The subpath imports nothing from the language models, so a bundle that imports only the subpath, e.g.
of a webview, contains no TypeMF. The required properties of a schema are required properties of its
type. A property that a rule of the schema requires only in some cases, e.g. `target` and `distance`
of a target goal, is optional, and its TSDoc states the rule.

A type does not check a file: `JSON.parse` with a type is an unchecked cast. A reader checks
`formatVersion` first. Folders of nightly builds of 2027.4.0 can lack properties that a later build
writes with the same format version, e.g. `metrics` of `execution-information.json` or the time
metrics, so a reader tolerates their absence or validates the files against `SCHEMAS`:

```ts
import type { ExecutionInformation } from '@evoal/models/memory-model';
import { FORMAT_VERSION, ITERATIONS_BUDGET } from '@evoal/models/memory-model';

/**
 * @param text The content of `execution-information.json`.
 * @returns The execution information, or `undefined` if the file has another format version.
 */
export function readExecutionInformation(text: string): ExecutionInformation | undefined {
    const json: unknown = JSON.parse(text);
    const isObject = typeof json === 'object' && json !== null;
    const isOfThisFormat = isObject && 'formatVersion' in json && json.formatVersion === FORMAT_VERSION;
    if(!isOfThisFormat) {
        return undefined;
    }

    // unchecked: a validator with SCHEMAS checks the properties as well
    return json as ExecutionInformation;
}

/** @returns The number of the last iteration that the run can reach, `undefined` if it has no maximum. */
export function lastIteration(information: ExecutionInformation): number | undefined {
    // folders of nightly builds can lack metrics
    const budget = information.metrics?.[ITERATIONS_BUDGET];

    return typeof budget === 'number' ? budget : undefined;
}
```

## Installing

The package is published with `@evoal/language` and `@evoal/language-node`, in the same version, to
the npm registry of EvoAl's GitLab project. The registry is public, so installing needs no token. A
project names the registry of the scope `@evoal` in its `.npmrc`:

```ini
@evoal:registry=https://gitlab.informatik.uni-bremen.de/api/v4/projects/30380/packages/npm/
```

Then `npm install @evoal/models` installs the latest release, and `npm install @evoal/models@develop`
the latest build of `develop`. Until the first release, 2027.4.0, install with `@develop`.

## More

- [Documentation](https://github.com/EvoAlOSS/evoal-core/tree/develop/src/languages-ts) of the
  packages: the grammars, the names and imports, the checks, the models and the memory model, the
  language server and the publishing.
- [Issues](https://github.com/EvoAlOSS/evoal-core/issues) for bugs, questions and ideas.

## Licence

Apache License 2.0, see `LICENSE`.
