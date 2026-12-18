# Exported models of the Java tests

A run reads its configuration through the command-line tool `evoal-lang`: the tool checks the files and
exports their models as XMI into a folder, and Java reads that folder (`ExportedModels` of core.language).
The Java tests do not run Node.js, so the exported folders that they read are checked in, next to their
inputs:

```
src/test/resources/<package>/exported/<case>/
    arguments     how the folder was exported
    input/        the DSL files of the case, if the case has its own (optional)
    export/       the folder that evoal-lang wrote: index.json, N.xmi and N.json
```

`arguments` has two lines:

1. the working folder of the tool, relative to `src/test/resources` of the module, e.g.
   `de/evoal/core/exported/ddl-imports/input` or `.`. Cases with the same files share a folder:
   `module-second` exports from the `input/` of `module-first`. core.main and core.language have the
   same cases, `ddl-imports`, `module-first` and `module-second`, each in its own folder
   (`de/evoal/core/exported/` and `de/evoal/core/language/exported/`), as the tests of one module do not
   read the resources of another.
2. the arguments of `evoal-lang export` without `--output` and `--home`, e.g. `main.ddl` or
   `--module de.evoal.test.first`

The exported sources of the files in the working folder start with `file:/work/`, those of the
installation with `jar:file:/evoal/`. The stub of the tool in the tests (`StubTool` of core.language and
core.main) replaces `file:/work/` by a real folder where a test needs one.

## Making them again

Export the folders again whenever an input, the grammars, the metamodels, the export format or a DL file
of a jar that a case uses changes:

```bash
# the tool, built in Docker: the script runs it with the Node.js of the image node:26-bookworm as well
docker run --rm -v "$PWD":/w -w /w/src/languages-ts node:26-bookworm sh -c 'npm ci && npm run build'

# a release in ./evoal whose jars have the DL files of the tests (create-release.sh copies the
# target/ folders of the modules and plugins that mvn package writes)
(cd src/evoal && mvn -o -q package -DskipTests) && ci/create-release.sh

# all cases, or the given case folders
ci/export-test-models.sh
ci/export-test-models.sh src/evoal/core/de.evoal.core.language/src/test/resources/de/evoal/core/language/exported/ddl-imports
```

Then run the Java tests of the module and commit the changed `export/` folders with the change that
caused them.

The Langium test `language-node/test/exported-cases.test.ts` (languages-ts job, no release needed) exports
each case again from its `arguments`, with the folders of main resources of the repository as the search
path instead of the jars of a release, and compares the models, the lines and texts of `N.json` and the
imports of `index.json` with the checked-in `export/` folder, without the sources. It fails when an
input, a DL file that a case uses, the grammars, the metamodels or the translation changed and the
folders were not exported again.

A new case is a new folder with an `arguments` file (and its `input/` files) followed by a run of the
script for that folder.
