# EvoAl core (core.main)

core.main holds the launcher of EvoAl and the API that every plugin builds on. Its folder
`modules/` of a release contains its jar and the libraries it ships. The user documentation is
on [evoal.de](https://evoal.de/docs/user/running-evoal/).

## Launcher

`de.evoal.core.main.Evoal` starts EvoAl:

- `--credits`, `--praise` or `--licenses` list the libraries of the installation without
  starting CDI (`bin/evoal-credits.sh`, with `bibtex` or `release-files <folder>`).
  `release-files` writes `NOTICE`, `sbom.json` and `licenses/` of a release. If the release has the
  language server and `evoal-lang` (`language-server/`), they also cover the npm packages that its
  SBOM lists, and the list names these packages as well. If it has Node.js (`node/`), they cover
  Node.js with the SBOM `node/sbom.json` and the licence file `node/LICENSE` in the same way.
  Without these folders, e.g. in the Maven build, the list has no npm packages and no Node.js. An
  incomplete `language-server/` (no SBOM, a package without its licence file or with a licence
  that is no SPDX id) or `node/` (no SBOM, no licence file, not one component or a licence that is
  no SPDX id) fails both with exit code 1. A failure prints its message and the messages of its
  causes, for `release-files` naming the folder of the release files.
- Without arguments or with `--help`, it prints the applications and their parameters sorted
  by name (`bin/evoal-print-help.sh`).
- Otherwise every argument has the form `-B<key>=<value>`. The key must be declared by a
  `@Commandline` field of an installed plugin or be `core:main`, which names the application.
  A malformed argument, an unknown key, an unknown logging level, a missing or an unknown
  application stop EvoAl with exit code 2 and a message on standard error. A key given twice keeps
  its last value, unless its `@Commandline` is `repeatable`: then the blackboard holds the list of
  all of its values in the order of the command line, and the help prints "(repeatable)" after its
  doc.
- An error of the configuration ends EvoAl with exit code 3, an error of the application with
  exit code 1. After a successful run, EvoAl writes the record of the run.

### Reading the configuration

A run reads its configuration files through `evoal-lang`, the command-line tool of the Langium
packages (`src/languages-ts`), as the editor does, so that a run and the editor accept the same
files and report the same messages:

- `EvoalLang` of core.language (`de.evoal.core.language.main`, see its README) starts the Node.js of
  the installation (`node/bin/node`, `node.exe` on Windows) with `language-server/evoal-lang.cjs` as
  `evoal-lang export <file> --output <temporary folder>`, with the folders of `core:search-path`
  (`--search-path`), then the folders of the module path (`--search-path`, e.g. `target/classes`
  of a launch from an IDE), and the jars of the module path that contain DSL files (`--jar`).
  `EvoalLangOfRun` (`de.evoal.core.main.language`) builds this tool once per process from the
  installation, the folder above core.main's jar. The environment variable `EVOAL_LANG_HOME` names
  another installation that has `node/` and `language-server/`, e.g. for the tests of a plugin
  outside of a release. An empty entry of `core:search-path` (e.g. of a separator at the end) is
  left out, a missing folder with a warning on the standard error, as the messages of the tool,
  once per process. The checks of Node.js run once per process, and DL modules that a run needs
  together are exported in one call.
- Every run needs Node.js. Without `node/` or `evoal-lang`, or if the Node.js of the package does
  not run on the system (e.g. a package of another platform or without `libatomic1`), the run ends
  with exit code 1 and the message of `bin/evoal-lang.sh`, also when the run looks up a DL
  module by name. A failure of the tool itself (e.g. its exit code 2, or a tool that is killed)
  ends the run in the same way, with the standard error of the tool. So does an export that the
  run cannot read (e.g. another version of the format), with a message that names the
  configuration file or the DL modules and the cause. Only a DL module that the tool does not
  find (its exit code 2 with its message for `--module`) is an `IllegalArgumentException` that
  names the module. The record of the run names the version of Node.js (`environment.json`,
  `node.version`).
- The tool prints its messages (errors, warnings, information) as for `evoal-lang check`. An error
  ends the run with exit code 3 before the run starts. These are all checks of the configuration,
  the DL constraint annotations included. Java checks only the values of a run (`RuntimeChecker`).
- The entry point of an application loads its own configuration file with the overrides of
  `core:override` (`Overrides.of(Blackboard)`, `ModuleLoaderBase.load(file, overrides)`), which the
  tool gets in a file of `--override-file`, in their order. The tool applies them to the
  text of the file before its checks, so an overridden value goes through every check, and an
  override that cannot be applied is an error of the configuration (exit code 3) with a message
  that names it, e.g. `search.ol (override 2):1:38: error: ...`. Every other load (the files that
  the configuration imports, DL modules by name, a configuration of an experiment) gets none. A
  load with overrides records them as applied (`core:applied-overrides`). The record of the run
  lists the applied overrides as `overrides` in `environment.json`, missing if none was applied.
  The record holds no absolute path, but a path of the path language starts with `/`, so in an
  override, also in `arguments`, only the content of its string literals is rewritten
  (`RecordedOverrides.of(Blackboard)`, which the memory model of a search uses as well).
- An application without a configuration file, e.g. `extract-data-definition-from-arff`, applies
  no overrides and calls `Overrides.rejectIfGiven(board, name)` at its start: with `core:override`
  it stops with exit code 3 and the error `<name> applies no overrides, but core:override is
  given.`
- `ExportedModels` of core.language (`de.evoal.core.language.api`) reads the exported XMI files
  into one resource set, in the order of the tool (the imports before the files that import them),
  with the line and the text of each object and the imports of each file as adapters
  (`ExportedSources`). `ExpressionText` and the contexts of the messages read them.
- `DefinitionModules` (`api.languages`) finds DL modules by name, e.g. the modules of the generator
  that a pipeline loads. The name stands for a file, e.g. `de/evoal/core/math.dl` for
  `de.evoal.core.math`, in the search order of `evoal-lang`: the working folder, the folders of the
  search path and of the module path, the jars. If the run has loaded this file with a
  configuration, its module is taken, otherwise one more export with `--module` reads it. The name
  that a loaded module declares does not matter. A module whose declared name is only the end of its
  path, e.g. `my/steps.dl` with `module steps`, is therefore found as `my.steps` and not as `steps`.
  This also holds for the names in a model file, which are the declared ones: a model file that
  names a type of `steps` does not find the module in `my/steps.dl`.
- Where an `integer` is expected (a constant, an attribute or a parameter of type `integer`, an element
  of an array of them, the bounds of a loop, the number of samples of `write`), a run cuts the
  fraction of a division of integers as the editor does (`IntDivisions` of
  `de.evoal.languages`): `5 / 2` is 2. The intermediate results are computed as reals and
  only the value of the whole expression is cut: `1 / 2 * 4` is 2.0, which is whole, so it is
  kept, and an `integer` target makes it 2.

General parameters:

| Parameter | Meaning |
| --------- | ------- |
| `core:main` | The application, e.g. `heuristic-search`. |
| `core:logging` | `TRACE`, `DEBUG`, `INFO`, `WARN`, `ERROR` (default) or `OFF`, in any case. |
| `core:seed` | The seed of all random numbers. Without it, EvoAl chooses one and prints it. |
| `core:search-path` | More folders for the imports of DSL files, passed to `evoal-lang`. |
| `core:evaluation-threads` | The threads that evaluate candidates or run other parallel work, such as the Kennard-Stone split, the results do not depend on it. |
| `core:override` | An override of a value of the configuration file of the application, repeatable, applied in the order of the command line (see below). |

Overrides change values of the configuration file of the application for one run, without a copy
of the file, e.g. for a series of runs:

```sh
evoal-search.sh . search.ol output/budget-150 \
    "-Bcore:override=/algorithm/'stopping-criteria'[evaluation-budget]/'maximum-evaluations' := 150"
```

- `<path> := <expression>` sets the value that the path selects, or adds the attribute if the
  instance does not set it. `<path> += <expression>` appends one element to an array, `<path> -=
  <filters>` removes the one element of an array that the filters select, e.g. `-= [2]` or `-=
  [iteration-count]`. `-=` never unsets an attribute.
- The path is one of the path language (`path "..."` of the DSL, with the position `[n]`). It has
  to select exactly one place that the file writes, or one attribute that an instance of the file
  does not set. The places that the file writes count first.
- A step of a pipeline is no value: an override cannot replace, add or remove one, but it can
  change a value inside a step.
- Only the configuration file of the application gets the overrides, not the files that it
  imports. An application without a configuration file rejects them. The output folder of a
  search is named after the file only, so each variant needs an output folder of its own.
- The text is one argument: quote it in the shell, and write a `"` of a string as `\"`.

The start scripts of the plugins (`bin/evoal-*.sh`) source `bin/paths.env`, which builds the
module path and the JVM options of `modules/` and every plugin. They accept EvoAl parameters
after their file arguments and read `EVOAL_SEED`, `EVOAL_LOGGING`, `EVOAL_THREADS`,
`EVOAL_VM` (more JVM options, split into words) and `EVOAL_DEBUG`. The installation folder and
the files may contain spaces.

`bin/evoal-lang.sh` of core.main starts no JVM: it checks a configuration or exports its models
with `evoal-lang` (`language-server/evoal-lang.cjs`) and the Node.js of the installation
(`node/`), with the installation as `--home`, e.g. `evoal-lang.sh check search.ol`. Without them,
e.g. in a release that `ci/create-release.sh` assembled without `--with-language-server`, it ends
with exit code 2 and a message. Such a release can run no configuration either (see "Reading the
configuration").

## The API

| Package | Content |
| ------- | ------- |
| `api.board` | `Blackboard`, the values of a run by key, and `CoreBlackboardEntries`. |
| `api.cdi` | `BeanFactory` (components by the name of their DL type), the run and evaluation scopes (`ScopeControl`), `@Commandline`, `@Application`, `MainClass`. |
| `api.dynamic` | The runtime model: dynamic classes of DL types and spaces, `ValueConverter`, `ConfigurationPath` (the path of a configuration object). |
| `api.ecore` | Spaces, feature boundaries and ranges, readers and writers of data files (`EObjectIOFactory`, `DataFiles`), Ecore models. |
| `api.languages` | Loading configuration files with their imports through `evoal-lang` (`ModuleLoaderBase`, `DataDescriptionModuleLoader`, `DefinitionModules`, with `EvoalLang` and `ExportedModels` of core.language), `AttributeEvaluator`, path expressions. |
| `api.interpreter` | The interpreter of `begin ... end` programs. |
| `api.literature`, `api.provenance` | The literature of a run (`citations.bib`) and its record (`RunRecord`). |
| `api.random` | `RandomService`: one stream per component instance, named by its CDI name and its configuration path, derived from the seed and the run. |
| `api.validation` | The checkers of DL constraint annotations for the values of a run: `RuntimeChecker` checks a value, e.g. a row of the pipeline step `'constraint-validation'`, and `ConstraintCheckers` creates the checker of an annotation. `evoal-lang` checks the configuration before the run. |
| `api.math`, `api.utils` | Platform-independent mathematics (`EvoalMath`), `Requirements`, `AttributeHelper`. |

The implementations are in `de.evoal.core.main.*`: CSV and JSON readers and writers, the
checkers of the constraint annotations, the credits, the writer of the record of a run.

## DL and DDL resources

| Module | Content |
| ------ | ------- |
| `de.evoal.core.base` | The base types of configurations. |
| `de.evoal.core.constraints` | The constraint annotations, e.g. `@LowerBoundary`, `@Requires`, `@Literature`. |
| `de.evoal.core.ecore` | `@EcoreType` and `'ecore-model'` for data that holds Ecore models. |
| `de.evoal.core.math` | `PI` and `'π'`. |
| `de.evoal.core.si` | SI units as data types with scale and bounds, e.g. `real data 'length' of type meter`. |

## Tests

The unit tests cover the API. They read their DSL files through `evoal-lang` with `LanguageHelper`
of core.junit, so they need the environment variable `EVOAL_LANG_HOME`, which
`ci/setup-evoal-lang.sh <folder>` fills (README of core.junit, "Running the tests"). The tests of
the loaders need no Node.js: they read exported folders that are checked in
(`src/test/resources/**/exported/`, made with `ci/export-test-models.sh`, see
`ci/export-test-models.md`), and `ModuleLoaderBaseTest` and `DefinitionModulesTest` start a stub of
`node` (`StubTool`). The tests of `EvoalLang` and `ExportedModels` are in core.language.
`de.evoal.releng.regressions` runs the regressions and examples against a release with `evoal-lang`
and the Node.js of the platform (`ci/create-release.sh --with-node`), `HelpIT` checks the help,
`LauncherIT` the launchers and `MissingNodeIT` an installation without Node.js.
