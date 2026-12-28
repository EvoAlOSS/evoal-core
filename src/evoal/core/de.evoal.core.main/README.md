# EvoAl core (core.main)

core.main holds the launcher of EvoAl and the API that every plugin builds on. Its folder
`modules/` of a release contains its jar and the libraries it ships. The user documentation is
on [evoal.de](https://evoal.de/docs/user/running-evoal/).

## Launcher

`bin/evoal` starts every run of EvoAl:

```
evoal run <file> [options] [-- <-B arguments>]
evoal convert-arff <input.arff> <specification.ddl> <output> [options] [-- <-B arguments>]
evoal arff-to-ddl <input.arff> <output.ddl> [options] [-- <-B arguments>]
evoal <command> --help | evoal run --describe | evoal --version | evoal --help
evoal -B<key>=<value> ...
```

For example:

```sh
evoal run search.ol --output output --seed 42
evoal run search.ol --output output --runs 10 --target-points targets.json
evoal run training.mll --folder "experiments/surrogate" --logging INFO --jvm -Xmx4g
evoal convert-arff data.arff measurements.ddl output/measurements.csv
```

- `evoal run` selects the application by the extension of the file: `.ol` a search
  (`heuristic-search`), with `--runs <n>` an evaluation (`heuristic-search-evaluation`), `.mll` a
  training (`surrogate-training`) and `.generator` a pipeline (`de.evoal.pipeline.pipeline-runner`).
  `convert-arff` and `arff-to-ddl` start the applications of core.arff (`convert-arff`,
  `extract-data-definition-from-arff`).
- An option is `--name <value>` or `--name=<value>`, before or after the arguments of the command.
  The optional value of `--jdwp` needs `=`. Everything after `--` goes to the application unchanged,
  e.g. `-Bcore:override=...` (see below). A `-B` argument there must not set a key that an option or
  an argument of the command sets already, `core:override` excepted.
- Relative paths of the file, of the options and of the `-B` arguments are relative to the folder of
  the run: the folder of `--folder`, otherwise the current folder.
- `bin/evoal` (bash, also the bash 3.2 of macOS) finds the installation (`EVOAL_HOME`, otherwise the
  folder above `bin/`), sources `bin/paths.env`, which builds the module path and the JVM options of
  `modules/` and every plugin, and handles `--jvm`, `--jdwp` and `--folder` itself. It passes
  everything else to `de.evoal.core.main.Evoal` with `exec`, so a run is one process and ends with the
  exit code of Java. It reads no other environment variable and prints no command. The installation
  folder and the files may contain spaces.

| Option | Valid for | Sets |
| ------ | --------- | ---- |
| `--output <folder>` | search and evaluation, required there | `optimisation:evaluation-output-folder` |
| `--runs <n>` | an OL file, selects the evaluation, a positive integer | `optimisation:evaluation-iterations` |
| `--target-points <file>` | evaluation | `optimisation:target-points-file` |
| `--training-data <file>` | search and evaluation | `surrogate:training-data-file` |
| `--search-path <folder>` | every run, repeatable, searched in the order of the options | `core:search-path` |
| `--seed <n>` | every run, a long value | `core:seed` |
| `--threads <n>` | every run, a positive integer | `core:evaluation-threads` |
| `--logging <level>` | every run, `TRACE`, `DEBUG`, `INFO`, `WARN`, `ERROR` or `OFF` | `core:logging` |
| `--jvm <option>` | every run, repeatable, one option of the JVM, may contain spaces, not empty | JVM option of `bin/evoal` |
| `--jdwp[=<[host:]port>]` | every run, waits for a Java debugger, port 1044 by default, a port from 1 to 65535 | JVM option of `bin/evoal` |
| `--folder <folder>` | every run, the folder of the run | working folder of `bin/evoal` |

`--jdwp` adds `-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=<[host:]port>`: the JVM
waits for a debugger before EvoAl starts, so also before EvoAl checks the other arguments. The value
is `<port>` or `<host>:<port>` with a port from 1 to 65535, an IPv6 host in brackets, e.g.
`--jdwp='[::1]:5005'`. Another value ends `bin/evoal` with exit code 2 before Java starts. Without a
host, only this machine can connect. **The host `*` (or `0.0.0.0`, `[::]` and `::`) opens the port on
all network interfaces, and anyone who reaches it can run code in EvoAl.** `bin/evoal` prints a
warning then. Quote `*` in the shell, e.g. `--jdwp='*:5005'`. A debugger outside a container can only
connect to such a port.

`de.evoal.core.main.Evoal` reads the commands before the CDI container boots (`LauncherArguments`,
`LauncherOptions`) and translates them into the `-B` form, which then goes the way of the plain
form below:

- It checks without CDI what needs no installation: an unknown command or option (with a proposal),
  an option of a command before the command (e.g. `evoal --seed 1 run ...`, the message says that it
  belongs after the command, only `--jvm`, `--jdwp` and `--folder` may come first),
  a missing or wrong value (`--runs`, `--seed`, `--threads`, `--logging`), an option given twice that
  is not repeatable, an option that is not valid for the run (e.g. `--training-data` with an MLL
  file, `--target-points` without `--runs`), a missing `--output`, a file of another extension, a
  file or input that does not exist, and a `-B` argument after `--` that contradicts the command.
- After the boot, it checks that the installation has the application and declares the keys that the
  command sets. The messages name the option and the plugin, e.g. `--training-data` in a release
  without surrogate.api.
- `--version` prints `EvoAl <version>`, the module version of core.main, and `<command> --help`
  the help of the command, both without CDI. `evoal --help` and `evoal` without arguments print the
  help of all commands and then the applications and their parameters sorted by name, with CDI
  (`bin/evoal-print-help.sh`).
- The record of the run (`environment.json`) lists the translated `-B` arguments as `arguments`, so
  the run replays as `evoal <arguments>`, and the arguments of the JVM, `--jvm` and `--jdwp`
  included, as `java.arguments`, both with the absolute paths rewritten. The options of `--jvm` are
  recorded as they are given, as `EVOAL_VM` was before, so a secret (e.g. a password in a `-D`
  option) does not belong in `--jvm`. The address of `--jdwp` keeps only its port, so the record
  holds no host name.

Exit codes: 0 success, 1 failing application, 2 wrong argument (every error of the launcher above,
an empty value of `--jvm` or `--folder`, a wrong value of `--jdwp`, a folder of `--folder` that does
not exist, and the errors of the plain form), 3 invalid configuration. The messages of exit code 2 go
to standard error.

### The description of the options

`evoal run --describe` prints the commands, their applications and the options as JSON, without
CDI, for the tools that start EvoAl (e.g. the Workbench). `contract` is the version of this
description, `major.minor`, now `1.1`.

- A command has `name`, `usage`, `arguments`, `inputs` (the arguments that must name an existing
  file) and `applications`.
- An application has `name`, `plugin`, `extension` (for `evoal run`), `selectingOption` (`--runs`
  for the evaluation), `argumentKeys` (the keys of the arguments of the command, in their order) and
  `requiredOptions`.
- An option has `name`, `value`, `valueRequired`, `kind`, `values`, `minimum`, `repeatable`,
  `handledByScript` (handled by `bin/evoal`), `key` and `plugin` (`null` for the options of
  `bin/evoal`), `applications` and `help`.

The three fields after `valueRequired` describe the value of an option for a form:

- `kind` is `integer` (a whole number of Java's `int`), `long` (a whole number of Java's `long`),
  `file` or `folder` (a path) or `text`. The launcher checks that an `integer` or `long` is such a
  number. `file` and `folder` are hints for a dialog, not checks: `--output` may name a folder that
  does not exist yet, and the launcher checks only the files of the arguments of a command.
- `values` are the values that a tool offers, `null` for any value of the kind. Only `--logging`
  has values, the six logging levels. The launcher also takes them in any case, with spaces around
  them and `WARNING` as another name of `WARN` (`Blackboard.isLoggingLevel`). A blank level of only
  spaces (`--logging ' '`) is the default `ERROR`. An empty level (`--logging=`) ends with exit code
  2 as the empty value of every option, only the `-B` form takes it as the default `ERROR`.
- `minimum` is the smallest number that an `integer` or `long` option takes, `null` for none. The
  launcher checks it, e.g. `--runs 0` ends with exit code 2.

A change that a tool must follow raises the major version: a renamed or removed command, option or
field, another kind of an option, fewer values or a higher minimum. A change that a tool may ignore
raises the minor version: a new option or field, a new kind, more values or a lower minimum. A tool
treats a kind that it does not know as `text`.

`LauncherIT` of `de.evoal.releng.regressions` checks the version with the names of the commands and
options and the kind, the values and the minimum of each option, so that every change of them fails
until the contract changes. `HelpIT` checks that the plugins of the installation declare the
applications and keys of the description and that the help lists them.

### The plain -B form and the start scripts

`bin/evoal` also passes the parameters of an application directly to `de.evoal.core.main.Evoal`,
with the handling of `--jvm`, `--jdwp` and `--folder`, e.g. `evoal --folder run1
-Bcore:main=heuristic-search -Boptimisation:optimisation-configuration-file=search.ol ...`. The
applications of other repositories, e.g. the COCO experiment of the benchmark suites, start this
way. Without a command, `Evoal` reads its arguments as follows:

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
- Otherwise every argument has the form `-B<key>=<value>`. The key must be declared by a
  `@Commandline` field of an installed plugin or be `core:main`, which names the application.
  A malformed argument, an unknown key, an unknown logging level, a missing or an unknown
  application stop EvoAl with exit code 2 and a message on standard error. A key given twice keeps
  its last value, unless its `@Commandline` is `repeatable`: then the blackboard holds the list of
  all of its values in the order of the command line, and the help prints "(repeatable)" after its
  doc.
- An error of the configuration ends EvoAl with exit code 3, an error of the application with
  exit code 1. After a successful run, EvoAl writes the record of the run.

The start scripts of the plugins (`bin/evoal-*.sh`) are wrappers of `bin/evoal`. They keep their
arguments and environment variables, and the examples and regressions use them:

| Script | Runs |
| ------ | ---- |
| `evoal-search.sh <folder> <file.ol> <output> [-B arguments]` | `evoal run <file.ol> --folder <folder> --output <output> -- [-B arguments]` |
| `evoal-evaluate-search.sh <folder> <file.ol> <output> <n> [-B arguments]` | the same with `--runs <n>` |
| `evoal-training.sh <folder> <file.mll> [-B arguments]` | `evoal run <file.mll> --folder <folder> -- [-B arguments]` |
| `evoal-pipeline.sh <folder> <file.generator> [-B arguments]` | `evoal run <file.generator> --folder <folder> -- [-B arguments]` |
| `evoal-convert-arff.sh <folder> <input.arff> <specification.ddl> <output> [-B arguments]` | `evoal convert-arff <input.arff> <specification.ddl> <output> --folder <folder> -- [-B arguments]` |
| `evoal-arff-to-ddl.sh <folder> <input.arff> <output.ddl> [-B arguments]` | `evoal arff-to-ddl <input.arff> <output.ddl> --folder <folder> -- [-B arguments]` |
| `evoal-print-help.sh` | `evoal --help` |

| Variable | Becomes |
| -------- | ------- |
| `EVOAL_SEED` | `--seed`, if it is not empty |
| `EVOAL_LOGGING` | `--logging`, if it is not empty |
| `EVOAL_THREADS` | `--threads`, if it is not empty, in all six scripts |
| `EVOAL_DEBUG` | `--jdwp` (port 1044 of this machine), if it is set, also when it is empty |
| `EVOAL_VM` | one `--jvm` per word, split at spaces and tabs, without wildcard expansion. An option with a space needs `--jvm` of `evoal` |

A wrong number of arguments prints the usage of the script and ends with exit code 1, a folder that
does not exist or an empty execution folder (`""`) with exit code 2. The variables are passed as they
are, so a value with spaces around it, e.g. `EVOAL_SEED=" 42"` or `EVOAL_THREADS="4 "`, ends with
exit code 2 as well: before, the application trimmed it. A `-B` argument that sets the key of a
variable, e.g. `-Bcore:seed=1` with `EVOAL_SEED`, ends with exit code 2: before, the variable won
silently.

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

| Parameter | Option of `evoal` | Meaning |
| --------- | ----------------- | ------- |
| `core:main` | the command and the file | The application, e.g. `heuristic-search`. |
| `core:logging` | `--logging` | `TRACE`, `DEBUG`, `INFO`, `WARN`, `ERROR` (default) or `OFF`, in any case, also `WARNING` for `WARN`. |
| `core:seed` | `--seed` | The seed of all random numbers. Without it, EvoAl chooses one and prints it. |
| `core:search-path` | `--search-path` | More folders for the imports of DSL files, passed to `evoal-lang`. |
| `core:evaluation-threads` | `--threads` | The number of threads that evaluate candidates or run other parallel work, such as the Kennard-Stone split (default: the number of processors), a positive integer. The results do not depend on it. |
| `core:override` | after `--` | An override of a value of the configuration file of the application, repeatable, applied in the order of the command line (see below). |

Overrides change values of the configuration file of the application for one run, without a copy
of the file, e.g. for a series of runs:

```sh
evoal run search.ol --output output/budget-150 -- \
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
and the Node.js of the platform (`ci/create-release.sh --with-node`), `HelpIT` checks the help and
the description of the launcher against the plugins, `LauncherIT` the commands and options of
`bin/evoal` and the start scripts, and `MissingNodeIT` an installation without Node.js.
