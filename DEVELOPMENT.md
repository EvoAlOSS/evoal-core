# Developing EvoAl

EvoAl reads its configurations from text files in its own languages (DSL files, e.g. `search.ol`). The
command-line tool `evoal-lang` checks these files and hands them to the Java code as models. Every run and
many unit tests start it.

| You want to change | Folder | Start with |
|---|---|---|
| the data classes that are generated from Ecore models (`.ecore`) | `src/evoal/models` | [section 1](#1-change-srcevoalmodels) |
| the syntax, a check or the editor support of the languages | `src/languages-ts` | [section 2](#2-change-srclanguages-ts) |
| an algorithm, other Java code or a `.dl` file | `src/evoal/core`, `src/evoal/plugins` | [section 3](#3-change-srcevoalcore-or-srcevoalplugins) |

Most first changes are Java code: go straight to section 3. The parts build on each other in this order. If
you change several, start with the first one and follow the "Next step" at the end of its section.

All commands start in the root of the repository. [Getting
Started](https://evoal.de/docs/developer/documentation/getting-started/) describes the IDE, logging and
debugging.

## Requirements

- JDK 25 (`mvn -version` shows the one that Maven uses), Maven 3.9 or newer, `bash`, `curl` and `unzip`
- Docker, or Node.js 26 with npm, to build `evoal-lang`. Only the export of the test models (end of
  section 2) always needs Docker.
- Git LFS, for the regressions and some examples: run `git lfs install` once before you clone. If you cloned
  before, run `git lfs install` and then `git lfs pull` in the clone.

## 1. Change `src/evoal/models`

The models are in `de.evoal.languages/model` (the languages) and `de.evoal.models/model` (the runtime, e.g.
the optimisation). Edit the `.ecore` or `.genmodel` files there, never the generated code in `src-gen`. Then
generate the Java code again:

```bash
mvn -f src/evoal/pom.xml -pl models/de.evoal.models.codegen -P regenerate process-classes
```

Commit `src-gen` together with the model. The Maven build fails if the two differ.

If an operation in `de.evoal.languages` has a Java body, change its TypeScript body in the same `.ecore`
file as well (see [Models](src/languages-ts/README.md#models)).

**Next step**

- `de.evoal.languages` changed: go on with section 2, since the TypeScript models are generated from the
  same `.ecore` files.
- Only `de.evoal.models` changed: go on with section 3 and build with `mvn clean package`.

## 2. Change `src/languages-ts`

The grammars are in `language/src/grammars`, the checks in `language/src/checks`.

Build the packages either with a local Node.js (2a) or in Docker (2b). Both generate, compile, check, test
and bundle them. Git ignores the generated files, so there is nothing to commit.

Some npm packages contain programs for one operating system. Run `npm ci` again when you switch between
2a and 2b.

### 2a. With a local Node.js

This needs Node.js 26 or newer (`node --version`).

```bash
cd src/languages-ts
npm ci              # once, and after a change of package-lock.json
npm run build
npm run lint
npm test
npm run bundle
cd ../..
```

### 2b. With Docker

```bash
docker run --rm --user "$(id -u):$(id -g)" -e HOME=/tmp \
  -v "$PWD":/repo -w /repo/src/languages-ts node:26-bookworm \
  sh -c 'npm ci && npm run build && npm run lint && npm test && npm run bundle'
```

### If `exported-cases.test.ts` fails

Some Java tests read exported models that are committed. If you changed the grammars, the models, the export
or a DSL file on purpose, export them again, commit them and repeat the build of 2a or 2b:

```bash
(cd src/evoal && mvn clean package -DskipTests) && ci/create-release.sh
ci/export-test-models.sh
```

### Next step (2a and 2b)

Put the new `evoal-lang` into the folder that the Java tests use:

```bash
ci/setup-evoal-lang.sh evoal-lang        # once, downloads Node.js and the evoal-lang of develop
cp -R src/languages-ts/language-node/out/language-server evoal-lang/    # after each build
export EVOAL_LANG_HOME=$PWD/evoal-lang   # in each new shell
```

Then go on with section 3. Use `mvn clean package` there if the models changed as well.

## 3. Change `src/evoal/core` or `src/evoal/plugins`

The unit tests start `evoal-lang`, and a release contains it. If you did not build it in section 2, build it
once in Docker (without Docker, follow section 2a):

```bash
ci/setup-evoal-lang.sh --build evoal-lang    # once, and after a pull that changes src/languages-ts or .ecore files
export EVOAL_LANG_HOME=$PWD/evoal-lang       # in each new shell
```

Build EvoAl and run the unit tests:

```bash
(cd src/evoal && mvn package)

# faster while you work: one module and one test class
(cd src/evoal && mvn package -pl plugins/de.evoal.optimisation.ea -am \
  -Dtest=GenotypeTest -Dsurefire.failIfNoSpecifiedTests=false)
```

The full build takes about 2 to 4 minutes, the build of section 2 about 2 minutes and the regressions with the
examples about 9 minutes (on a laptop with 10 cores). The first run takes longer, since it downloads packages.

- Use `package`, never `install`: installed modules in `~/.m2` break later builds of single modules.
- Build everything with `mvn package` before you create a release. It takes each module as it was built last,
  so after a build of one module it can mix old and new code.
- Use `mvn clean package` after deleting or renaming classes or modules, and after a change of the models.
- After a change of DSL files (`.dl`, `.ddl`, `.ol`, `.generator`, `.mll`), also run the build of
  section 2a or 2b. Its tests check every DSL file of the repository.

**Next step: run EvoAl with your change**

```bash
ci/download-node.sh node-downloads      # once
ci/create-release.sh --with-node        # after each build, deletes ./evoal first
evoal/bin/evoal run search.ol --folder evoal/examples/ea-basic --output output --seed 42 --logging INFO
```

The download is necessary even with a Node.js of your own: a release has its own Node.js in `evoal/node`, and
a run uses only that one. To download only the one for your machine, add its platform, e.g.
`ci/download-node.sh node-downloads macosx-arm64` (or `macosx-x86_64`, `linux-x86_64`, `linux-arm64`,
`windows-x86_64`).

`evoal run` runs the configuration `search.ol` in the folder of `--folder` and writes into the output folder
`output` in it. The run worked if `evoal/examples/ea-basic/output/search/best-candidate-per-iteration.csv`
exists. `evoal/bin/evoal run --help` lists the options, e.g. `--jvm` for an option of the JVM and `--jdwp` to
attach a Java debugger. The older scripts, e.g. `evoal/bin/evoal-search.sh evoal/examples/ea-basic search.ol
output`, still work and read `EVOAL_SEED` and the other variables (README of `de.evoal.core.main`). Keep your own
configurations outside `./evoal`.

**Next step: run the regressions and examples**

Do this if your change alters the behaviour or the outputs. The command creates `./evoal` itself and compares
the outputs with the references in the `expected` folders:

```bash
(cd src/evoal && mvn -P regressions -pl core/de.evoal.releng.regressions -am \
  -Dtest=NoUnitTest -Dsurefire.failIfNoSpecifiedTests=false \
  -Devoal.regressions.examples=true verify)
```

If you changed the outputs on purpose, run it again with `-Devoal.regressions.update=true`, which rewrites the
references. Commit only those that you meant to change and restore the others with `git checkout`: some differ
in the last digits between platforms (e.g. `training.gaussianprocess`) and are rewritten although the
comparison accepts them.

**If something fails**

- `The environment variable EVOAL_LANG_HOME is not set`: set it as above, also in the test settings of your
  IDE.
- `The installation ... has no Node.js (node/bin/) or no evoal-lang`: create the release with `--with-node`.
- `NoSuchMethodError`: some modules are older than others, e.g. after a build of one module. Build all of them
  with `mvn clean package`, then create the release again.
- `ModelCodeGeneratorTest` fails: generate the code of the models again (section 1).

## Hand in the change

Branch from `develop` and open a merge request into `develop`. The [contribution
guide](.github/CONTRIBUTING.md) lists what to check before.

After the merge, the pipeline publishes the Maven packages, the npm packages (tag `develop`) and
`evoal-lang` for the other repositories:

- **Plugins in other repositories** take the Maven packages from the registry. Their tests need
  `EVOAL_LANG_HOME` as well.
- **The VS Code extension** names an exact version of the npm packages, so it needs a merge request of its
  own that raises the version. To try the packages there before, use `npm link` (see
  [the README of the packages](src/languages-ts/README.md#local-work-with-npm-link)).
