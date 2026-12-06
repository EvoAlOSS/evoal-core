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

`loadFromClasspathAllowingErrors(name)` and `parseAllowingErrors(fileName, text)` return the
module even if it has errors, which stay in `module.eResource().getErrors()`. They are only for
fixtures that are broken on purpose or whose unresolved references do not matter for the test.

The helper does not validate the model: annotation checks, constraints and scale rules of a run
are not applied. Tests that need them call the validators themselves. The injectors of the
languages are shared by all tests of a JVM, so a test that changes one of their singletons, e.g.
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
