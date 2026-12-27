# Reading configurations through evoal-lang (core.language)

core.language starts the command-line tool `evoal-lang` of the Langium packages
(`src/languages-ts`) and reads the models that it exports. A run of EvoAl reads its configuration
with it (see "Reading the configuration" in the README of core.main). The module needs only the
metamodels of the languages (`de.evoal.languages`), EMF, Jackson and the logging API of
SLF4J (`slf4j-api`). It does not use CDI, and it needs Lombok only to compile. A release ships its
jar in `modules/` next to core.main.

| Package | Content | Exported to |
| ------- | ------- | ----------- |
| `de.evoal.core.language.api` | `ExportedModels`, `ExportedSources` | every module |
| `de.evoal.core.language.main` | `EvoalLang`, `EvoalLangException` | core.main and core.junit |

core.junit reads the DSL files of the unit tests with both packages (`LanguageHelper`). javac warns
"module not found" for both targets of the export, as core.main and core.junit compile after
core.language.

## The tool: `EvoalLang`

`EvoalLang` starts `language-server/evoal-lang.cjs` with the Node.js of a folder that has `node/`
and `language-server/` (`node/bin/node`, `node.exe` on Windows) as
`evoal-lang export [<file>] [--module <name>]... --output <temporary folder>`, with the folders of the
search path and then the module folders it is given as `--search-path`, the jars it is given as
`--jar`, and with overrides of the file `--override-file <file>`. The caller chooses
the folder, the jars and the module folders: core.main builds the tool of a run once from the
installation or the folder of the environment variable `EVOAL_LANG_HOME`
(`EvoalLang.HOME_VARIABLE`).

- Before the first call, it makes the checks of `bin/evoal-lang.sh` with the same messages, once per
  Node.js and process: Node.js and the tool exist, and `node --version` works.
- An empty entry of the search path is left out, a missing folder with a warning on the standard
  error, once per process (`EvoalLang.entriesOf` splits the value of `core:search-path`).
- `export` returns the exit code, the messages of the tool and the output folder. Closing the
  result deletes the temporary folder. The exit code 0 means that the folder has the models, the
  exit code 1 that the files or the overrides have errors.
- The overrides are written in their order as a JSON array of strings into `overrides.json` of the
  temporary folder, which the tool reads with `--override-file`. No override is an argument of the
  command line, so none needs to be quoted for the command line of a platform, e.g. a `"` on
  Windows or a leading `-`. Overrides need a file.
- A missing or broken Node.js, a temporary folder that cannot be created, any other exit code and an
  interrupt are an `EvoalLangException` with a message that names the folder, the Node.js or the
  exit code and the standard error of the tool. An interrupt also ends the tool.

## The export: `ExportedModels` and `ExportedSources`

`ExportedModels.read(folder)` reads `index.json` (version 1) and the XMI files of an export into one
resource set, in the order of the tool: the imports before the files that import them and the
configuration last. It registers the packages of the languages, resolves the references between the
models and rejects a reference to an object that is in no model. Each resource then gets the URI of
its file: a file keeps its `file:` URI, and an entry of a jar becomes `classpath:/<entry>`. A second
variant reads into a given resource set and reuses the resources of files that are known already,
e.g. from an earlier export.

`ExportedSources` holds what the export says beyond the models, as adapters: the line of each
element and the text of each expression (`lineOf`, `textOf`), and the resources of the files that
the imports of a file name (`importsOf`).

## Tests

The tests need no Node.js. `EvoalLangTest` starts a stub of `node` (`StubTool`), and
`ExportedModelsTest` reads exported folders that are checked in
(`src/test/resources/de/evoal/core/language/exported/`, made with `ci/export-test-models.sh`, see
`ci/export-test-models.md`). `EvoalLangTest` also checks that `bin/evoal-lang.sh` of core.main prints
the same messages as `EvoalLang`.
