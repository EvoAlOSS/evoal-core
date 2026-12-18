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

The module depends only on the languages, not on core.main.

## DSL files: `LanguageHelper`

`de.evoal.core.junit.dsl.LanguageHelper` loads and parses the DSL files of EvoAl. The extension
of the file name selects the language: `ddl`, `dl`, `generator`, `mll` or `ol`. Tests load DSL
files with it instead of a resource set of their own: the helper sets up every language once per
JVM and fails on errors with the file, the line and the text of each error.

| Method | Reads |
| ------ | ----- |
| `loadFromClasspath(name)` | a file of the class path, e.g. `de/evoal/x/search.ol` from `src/test/resources` |
| `loadFromClasspath(name, classLoader)` | a file of the class path of another class loader, e.g. a jar the test builds |
| `loadFromFile(path)` | a file of the file system, e.g. one a test writes into its `@TempDir` |
| `parse(fileName, text)` | a text as a file of that name, e.g. `parse("search.ddl", ddl)` |

Each method returns the module of the file and resolves all references, also those of the files
it imports. Imported DSL files are looked up on the search path of the scope provider and on the
class path, also for `loadFromFile`, not next to the file. Only files that the module names by a
relative path, e.g. the models of `@EcoreType`, are read relative to its folder. Each method
fails with an `IllegalStateException` on a syntax or linking error, and with an
`IllegalArgumentException` for an unknown extension or a file that cannot be read.

The helper does not check the model: the annotation checks, constraints and scale rules are those
of `evoal-lang check`, and every DSL input of a Java test passes them. A rule that rejects an input
is tested in `src/languages-ts`. The DSL files of the tests are checked automatically there
(`language-node/test/core-files.test.ts`). The texts that the tests pass to `parse` are checked
automatically only from the third merge request of #428 on, which makes the helper read through
`evoal-lang`. Until then they are checked by a one-time capture: the texts of all tests of a build
were collected and checked with `evoal-lang check`. The injectors of the languages are shared by
all tests of a JVM, so a test that changes one of their singletons, e.g.
`ClasspathGlobalScopeProvider.addSearchPath`, affects the tests after it.

## Test resources: `ResourceUtils`

`ResourceUtils.copyFromClasspath(classLoader, folder, names...)` copies resources of the class
path into a folder, e.g. the `@TempDir` of a test, for code that reads files. Each resource keeps
its name below the folder, missing folders are created, and the method returns the paths of the
copies. A missing resource or a name that leaves the folder is an `IllegalArgumentException`.

## Tests

`LanguageHelperTest` loads and parses valid, syntactically broken and unresolvable fixtures of
every language (`src/test/resources/de/evoal/core/junit/dsl/`), `ResourceUtilsTest` copies the
fixtures of `src/test/resources/de/evoal/core/junit/resources/`.
