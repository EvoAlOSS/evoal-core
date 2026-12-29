# Regression tests

Runs every regression configuration of the plugins against the assembled
release and compares the output exactly with the stored references.

## Regression configurations

A regression is a folder `src/evoal/plugins/<plugin>/src/test/regressions/<name>`
with

- `search.ol`, the configuration that is run, and the files it imports
  (e.g. `search.ddl`),
- `expected/`, the expected content of the output folder.

Regressions are small (about 10 iterations, 5–10 individuals) and cover
combinations and edge cases. They are not part of the release. User examples
belong in `src/main/examples`.

Every regression runs with `bin/evoal-search.sh`, `EVOAL_SEED=42` and
`EVOAL_THREADS=1` (see `-Devoal.regressions.threads`) in a copy of its folder
(`target/regressions/<plugin>/<name>/run-<n>`, including `run.log`).

A regression whose folder contains `targets.csv` runs as an evaluation with
`bin/evoal-evaluate-search.sh`, one repetition per target point
(`-Boptimisation:target-points-file=targets.csv`). The file has a column for
every feature of the search and the optimisation space; goals
`optimise ... towards target` take their target from it.

## Tolerance

The comparison is exact. A regression or example whose results depend on the platform,
e.g. because it uses native numeric libraries, can set a relative tolerance for numbers in
the optional file `regression.properties` in its folder, with the reason as a comment:

```properties
# The prediction interval multiplies matrices with native BLAS (OpenBLAS), whose
# results differ in the last digit between platforms.
tolerance = 1e-12
```

Two different lines then still match if they differ only in numbers and every pair of
numbers `a`, `b` satisfies `|a - b| <= tolerance * max(|a|, |b|)`. Without the file the
tolerance is 0. The repeated runs of `-Devoal.regressions.repetitions` are always compared
exactly, since they run on the same platform. `ci/create-release.sh` does not copy the file
into the release.

## Examples

The examples in `src/evoal/plugins/<plugin>/src/main/examples/<name>` run as
well if the property `evoal.regressions.examples` is `true`. An example has
numbered scripts (`01-run-*.sh`, `02-*.sh`, ...), which run in this order as
users run them, with `EVOAL_HOME` set to the release, `EVOAL_SEED=42`,
`EVOAL_THREADS` and `EVOAL_LOGGING=WARN`. The scripts write their results into
`output/`. The log of all scripts is `run.log`.

- An example with `expected/` is compared with its references, named
  `<plugin>/examples/<name>`. Like a regression configuration, it fails if its
  `output/` has no file outside `provenance/`, also in update mode, which then
  leaves `expected/` unchanged.
- An example without `expected/` is a smoke test: all scripts must finish with
  exit code 0; the output is not compared and the example runs only once.

To add references to an example, create an empty `expected/` folder and create
the references as described under [References](#references) (with
`-Devoal.regressions.examples=true`). Only deterministic examples get
references. `ci/create-release.sh` does not copy `expected/` into the release.

## Running

The regressions run with the profile `regressions`. Together with the profile
`jacoco`, every run (also the examples) records its coverage in
`target/jacoco-regressions.exec`. The profile assembles the release with
`ci/create-release.sh --with-node` before the tests, which needs the bundle of `evoal-lang`
and the Node.js of the local platform, so prepare both first:

```sh
# in src/languages-ts, e.g. in Docker with node:26-bookworm
npm ci && npm run build && npm run bundle
# in the root of the repository, for the platform of this machine (e.g. macosx-arm64)
ci/download-node.sh node-downloads <platform>

mvn -f src/evoal/pom.xml -Pregressions verify
```

| Property | Meaning |
|---|---|
| `-Devoal.regressions.update=true` | rewrites the references instead of comparing |
| `-Devoal.regressions.examples=true` | also runs the examples (see [Examples](#examples)) |
| `-Devoal.regressions.repetitions=2` | runs every regression twice; both outputs must be identical |
| `-Devoal.regressions.parallelism=2` | number of regressions that run at the same time (default 1) |
| `-Devoal.regressions.shell=zsh` | shell for the launcher of a regression and the scripts of an example (default `bash`). The examples start the launchers by their shebang (bash) |
| `-Devoal.regressions.threads=4` | number of threads that evaluate the candidates (`EVOAL_THREADS`, default 1) |
| `-Devoal.regressions.vm-options=-XX:ActiveProcessorCount=2` | further JVM options of every run (`EVOAL_VM`, after the coverage agent) |
| `-Devoal.regressions.aot-cache=true` | creates an AOT cache of the JDK first and starts every run from it (see [AOT cache](#aot-cache)) |
| `-DskipITs` | leaves out the regressions and the release they run against. `-DskipTests` and `-Dmaven.test.skip` do not leave out the release |

The runner prints the duration of every run (`Regression <name> (run-<n>) took <s> s.`).

The profile also runs `HelpIT`: it starts `bin/evoal --help` of the release and checks
that every application lists the parameters it reads, and that no `@Commandline` names an
application that is not installed. It also reads `bin/evoal run --describe` and checks in the class
files of the jars that the plugin that the description names declares each application
(`@Application`) and each key (`@Commandline`) for the same applications, and that the help lists
these keys. `LauncherIT` starts `bin/evoal` and the start scripts of a copy of the release in a
folder with a space, without `EVOAL_HOME` and with a `PATH` of only `/usr/bin`, `/bin` and the
folder of `java`: each command with one example of the release, `--folder`, `--jvm` with a space,
the plain `-B` form, the exit code 2 of a wrong option or value (also an empty `--jvm` and a wrong
`--jdwp`, which `bin/evoal` rejects before Java starts), `--version`, the contract version
of `run --describe` with the names of the commands and options and the kind, the values and the
minimum of each option, and a run with `--jdwp` that the test attaches to with JDI and resumes.
`EnumRequirementsIT` starts the release with configurations that use enums where they are not
supported, and checks that loading them fails with the message of the DL annotation.

### AOT cache

With `-Devoal.regressions.aot-cache=true` the runner first runs one regression
(`AOT_TRAINING` in `RegressionIT`) with `-XX:AOTCacheOutput`. The JDK writes the classes of this
run, loaded and linked, and its method profiles to `target/aot-cache/evoal.aot` (JEP 483, 514 and
515), and all runs start from this cache with `-XX:AOTCache`. Only the start of the JVM gets
faster, the output stays the same. The release and its launchers do not contain or use the cache.

- The cache fits only the JDK, the module path (paths, sizes and modification times of the jars)
  and the JVM options it was created with, so the runner creates it anew in every build.
- The runs use `-XX:AOTMode=on`: a JVM that cannot use the cache ends with an error, and the
  regression fails. With the default of the JDK it would run without the cache, only slower.
  If the cache cannot be created, the build fails with the path of the log
  (`target/aot-cache/training/run.log`) before the first regression runs.
- The gate runs without the cache. Together with the coverage agent (profile `jacoco`) the classes
  of EvoAl do not come from the cache, since the agent changes them when they are loaded.
- The path of the checkout must not contain a space, since the launchers split `EVOAL_VM` at spaces.

### Pipeline

In the pipeline (see `REGRESSION_OPTS` in `.gitlab-ci.yml`), 2 runs start at the same
time with 4 evaluation threads each, and every JVM is limited to 4 CPUs
(`-XX:ActiveProcessorCount=4`): the jobs have a quota of 8 CPUs, and a JVM that sees more
CPUs starts more garbage collection and compiler threads than the quota allows.

| Pipeline | Runs |
|---|---|
| merge request into `develop` (the gate) | regressions and examples, with coverage |
| `develop` after a merge | none (the project merges fast-forward only, so the gate tested the same tree) |
| merge request `develop` → `release` | regressions and examples, 2 repetitions, with the AOT cache |

## References

References are compared exactly. The output is the same on every platform,
because the plugins use `de.evoal.core.api.math.EvoalMath` instead of the
platform-dependent `java.lang.Math` functions (`exp`, `log`, `pow`, `cos`, ...);
the build fails if such a function is called (`forbiddenapis` in
`src/evoal/pom.xml`).
Therefore the references can be created and checked locally, with the preconditions under
[Running](#running):

```sh
mvn -f src/evoal/pom.xml -Pregressions -Devoal.regressions.update=true verify
mvn -f src/evoal/pom.xml -Pregressions -Devoal.regressions.update=true -Devoal.regressions.examples=true verify
```

The libraries the plugins call (e.g. Smile, ONNX Runtime, native BLAS/LAPACK)
do not use `EvoalMath`, so their results can differ between platforms. Examples
that train or evaluate such models either compare with a tolerance (e.g.
`training.gaussianprocess`, see [Tolerance](#tolerance)) or are smoke tests without
`expected/` if their results differ by more (e.g. `surrogate.adaption-training`, whose SVR
keeps a different number of support vectors on another platform, and `training.svr`, whose SVR
weights differ between platforms).

`ci/regressions-in-docker.sh [--update] [--examples] [--reuse-evoal-lang]` does the same in the
EvoAl CI image, e.g., to reproduce a pipeline failure. It builds the bundle itself and needs the
Node.js of the image's platform: `ci/download-node.sh node-downloads linux-x86_64`. With
`--reuse-evoal-lang` it takes the bundle of an earlier call, e.g. offline.

The references do not depend on the number of threads either (see "Parallel evaluation"
in the README of `de.evoal.optimisation.api`). They are created with one thread; the pipeline checks them
with 4 threads (`-Devoal.regressions.threads=4`).

Two kinds of values are not compared:

- the EvoAl version in the memory model (`"evoalVersion"`): it is stored as `${evoal.version}` and
  masked in the output, so a new project version does not change the references.
- the times of a run (`run.start`, `iteration.end` and `run.end`, see "Run events" in the README of
  `de.evoal.optimisation.api`), which differ in every run. They are found by their metric names, as
  keys in JSON files and as columns of CSV files, stored as `0` and masked in the output. `0` is the
  mask, not a time of the run. Only an integer is masked, so a missing time or one that is not an
  integer still shows as a difference. With the times stored as `0`, the references stay valid
  memory models.
  The mask replaces every integer under the key `run.start`, `iteration.end` or `run.end` anywhere
  in a JSON file and every CSV column of that name, so the data of a configuration must not use
  these names.

A reference changes only on purpose, in the same merge request as the code
change that justifies it.
