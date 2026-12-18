# Test helpers (core.junit)

core.junit holds the helpers for the unit tests of EvoAl and its plugins. It is not part of a
release. A plugin adds it in test scope:

```xml
<dependency>
    <groupId>de.evoal</groupId>
    <artifactId>core.junit</artifactId>
    <version>${project.version}</version>
    <scope>test</scope>
</dependency>
```

The module depends on the languages and on core.language, not on core.main.

## Running the tests: `EVOAL_LANG_HOME`

The helper reads every DSL file through the command-line tool `evoal-lang`, as a run does, and
starts it with the Node.js of the folder that the environment variable `EVOAL_LANG_HOME` names. The
folder needs `node/` (`node/bin/node`, `node.exe` on Windows) and `language-server/` with
`evoal-lang.cjs`, as an installation of EvoAl has them. Without the variable, or with a folder that
lacks one of them, every test that loads a DSL file fails at once with a message that names the
variable and the script below. Give the folder as an absolute path.

The script `ci/setup-evoal-lang.sh <folder>` of evoal-core fills such a folder and prints its
absolute path:

```bash
export EVOAL_LANG_HOME=$(ci/setup-evoal-lang.sh ~/evoal-lang)
```

- `node/` is the Node.js of the machine's platform that evoal-core pins, downloaded from nodejs.org
  and checked against its checksums (`ci/download-node.sh`).
- `language-server/` comes from the package `evoal-develop/develop/evoal-lang.zip` of evoal-core's
  package registry, the `evoal-lang` of the last push to `develop`. Outside CI the download sends
  `GITLAB_TOKEN` if it is set (a personal access token with the scope `read_api`), for a registry
  that needs authentication.
- With `--build` (`ci/setup-evoal-lang.sh --build <folder>`), `language-server/` is built from
  `src/languages-ts` of the repository in Docker (`node:26-bookworm`) instead. Use it after a change of
  the languages, whose tests need the new `evoal-lang`, or without access to the registry. The npm
  packages of the container, some with binaries for Linux, go into Docker volumes that end with it,
  so the `node_modules` of `src/languages-ts` stay as they are.

The script installs nothing on the machine. It logs the commit that `evoal-lang` comes from and the
version of Node.js. Run it again after a change of `src/languages-ts` or of the metamodels. An IDE
that runs the tests needs the variable as well, e.g. in VS Code in the settings of the Java test
runner (`java.test.config`, `env`). The pipelines of evoal-core set it to the bundle of
`languages-ts:build` and the Node.js of the job.

## DSL files: `LanguageHelper`

`de.evoal.core.junit.dsl.LanguageHelper` loads and parses the DSL files of EvoAl. The extension
of the file name selects the language: `ddl`, `dl`, `generator`, `mll` or `ol`. Tests load DSL
files with it instead of a resource set of their own. `evoal-lang` exports each file with the files
that it imports, and `ExportedModels` of core.language reads the models, with the line of each
element and the text of each expression (`ExportedSources`). Every load reads new models, so tests
share no model objects.

| Method | Reads |
| ------ | ----- |
| `loadFromClasspath(name)` | a file of the class path, e.g. `de/evoal/x/search.ol` from `src/test/resources` |
| `loadFromClasspath(name, classLoader)` | a file of the class path of another class loader, e.g. a jar the test builds |
| `loadFromFile(path)` | a file of the file system, e.g. one a test writes into its `@TempDir` |
| `parse(fileName, text)` | a text as a file of that name, e.g. `parse("search.ddl", ddl)` |

Each method returns the module of the file. `evoal-lang` checks the syntax, the references and all
checks of the languages, also of the imported files, and each method fails with an
`IllegalStateException` that lists the errors with their files, lines and texts as `evoal-lang`
prints them. Warnings are logged. An unknown extension or a file that cannot be read is an
`IllegalArgumentException`. Every DSL input of a Java test passes `evoal-lang check`, since a run
never sees another. A rule that rejects an input is tested in `src/languages-ts`.

- A file of the class path in a folder, e.g. `target/test-classes`, is exported as that file. A DL
  file in a jar is exported by the name of its module, as an import finds it, and its resource has
  the URI `classpath:/<name>`, as in a run. Another DSL file in a jar is exported from a copy.
- `parse` writes the text under its file name into a temporary folder, so the module has to match
  the file name (`parse("de/x/types.dl", ...)` for the module `de.x.types`). The messages name the
  file as the test names it, and the resource has the file name as its URI.
- Imported DSL files are looked up in the working folder of the test, then in the folder of the
  class path that the loaded file comes from and in that of the calling test class (Surefire patches
  `target/test-classes` into the module under test, so the module path does not name it), then in
  the folders of the class loader of `loadFromClasspath(name, classLoader)` and in those of the module
  path and the class path of the JVM, and last in the jars with DSL files in the same order, after the
  jar that the loaded file comes from. They are not looked up next to a file of `loadFromFile`. Only
  files that a module names by a relative path, e.g. the models of `@EcoreType`, are read relative to
  its folder.
- `evoal-lang` runs once per input and JVM: a load of the same file, module or text with the same
  search places reads the models anew from a copy of the first export, as long as the files that the
  export read and the jars of the search places are unchanged, so no two loads share model objects. A
  new file that would be found before one that the export read is not noticed. The copies are deleted
  when the JVM ends, the other temporary folders after reading.

## Test resources: `ResourceUtils`

`ResourceUtils.copyFromClasspath(classLoader, folder, names...)` copies resources of the class
path into a folder, e.g. the `@TempDir` of a test, for code that reads files. Each resource keeps
its name below the folder, missing folders are created, and the method returns the paths of the
copies. A missing resource or a name that leaves the folder is an `IllegalArgumentException`.

## Tests

`LanguageHelperTest` loads and parses valid, syntactically broken and unresolvable fixtures of
every language (`src/test/resources/de/evoal/core/junit/dsl/`) and checks the messages of
`evoal-lang`, files of the folders and jars of another class loader, also if a jar of the JVM holds
a file of the same name, files and jars that change between two loads, the lines and texts of the
export, and the messages for a missing or incomplete `EVOAL_LANG_HOME`. `ResourceUtilsTest` copies
the fixtures of `src/test/resources/de/evoal/core/junit/resources/`. The tests of the script
`ci/setup-evoal-lang.sh` are in `ci/setup-evoal-lang-test.sh`, which runs it with stubs.
