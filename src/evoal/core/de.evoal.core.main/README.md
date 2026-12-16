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
  application stop EvoAl with exit code 2 and a message on standard error.
- An error of the configuration ends EvoAl with exit code 3, an error of the application with
  exit code 1. After a successful run, EvoAl writes the record of the run.

General parameters:

| Parameter | Meaning |
| --------- | ------- |
| `core:main` | The application, e.g. `heuristic-search`. |
| `core:logging` | `TRACE`, `DEBUG`, `INFO`, `WARN`, `ERROR` (default) or `OFF`, in any case. |
| `core:seed` | The seed of all random numbers. Without it, EvoAl chooses one and prints it. |
| `core:search-path` | More folders for the imports of DSL files. |
| `core:evaluation-threads` | The threads that evaluate candidates, the results do not depend on it. |

The start scripts of the plugins (`bin/evoal-*.sh`) source `bin/paths.env`, which builds the
module path and the JVM options of `modules/` and every plugin. They accept EvoAl parameters
after their file arguments and read `EVOAL_SEED`, `EVOAL_LOGGING`, `EVOAL_THREADS`,
`EVOAL_VM` (more JVM options, split into words) and `EVOAL_DEBUG`. The installation folder and
the files may contain spaces.

`bin/evoal-lang.sh` of core.main starts no JVM: it checks a configuration or exports its models
with `evoal-lang` (`language-server/evoal-lang.cjs`) and the Node.js of the installation
(`node/`), with the installation as `--home`, e.g. `evoal-lang.sh check search.ol`. Without them,
e.g. in a release that `ci/create-release.sh` assembled without `--with-language-server`, it ends
with exit code 2 and a message.

## The API

| Package | Content |
| ------- | ------- |
| `api.board` | `Blackboard`, the values of a run by key, and `CoreBlackboardEntries`. |
| `api.cdi` | `BeanFactory` (components by the name of their DL type), the run and evaluation scopes (`ScopeControl`), `@Commandline`, `@Application`, `MainClass`. |
| `api.dynamic` | The runtime model: dynamic classes of DL types and spaces, `ValueConverter`, `ConfigurationPath` (the path of a configuration object). |
| `api.ecore` | Spaces, feature boundaries and ranges, readers and writers of data files (`EObjectIOFactory`, `DataFiles`), Ecore models. |
| `api.languages` | Loading and validating configuration files with their imports (`ModuleLoaderBase`, `DataDescriptionModuleLoader`), `AttributeEvaluator`, path expressions. |
| `api.interpreter` | The interpreter of `begin ... end` programs. |
| `api.literature`, `api.provenance` | The literature of a run (`citations.bib`) and its record (`RunRecord`). |
| `api.random` | `RandomService`: one stream per component instance, named by its CDI name and its configuration path, derived from the seed and the run. |
| `api.validation` | The validators of configurations and the checkers of DL constraint annotations: `ConfigurationChecker` checks a configuration when it is loaded, `RuntimeChecker` checks values of a run, and `ConstraintCheckers` creates a checker for one of the two roles. |
| `api.math`, `api.utils` | Platform-independent mathematics (`EvoalMath`), `Requirements`, `AttributeHelper`. |

The implementations are in `de.evoal.core.main.*`: CSV and JSON readers and writers, the
validators, the credits, the writer of the record of a run.

## DL and DDL resources

| Module | Content |
| ------ | ------- |
| `de.evoal.core.base` | The base types of configurations. |
| `de.evoal.core.constraints` | The constraint annotations, e.g. `@LowerBoundary`, `@Requires`, `@Literature`. |
| `de.evoal.core.ecore` | `@EcoreType` and `'ecore-model'` for data that holds Ecore models. |
| `de.evoal.core.math` | `PI` and `'π'`. |
| `de.evoal.core.si` | SI units as data types with scale and bounds, e.g. `real data 'length' of type meter`. |

## Tests

The unit tests cover the API. `de.evoal.releng.regressions` runs the regressions and examples
against a release, `HelpIT` checks the help and `LauncherIT` the launchers.
