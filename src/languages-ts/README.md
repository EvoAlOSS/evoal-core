# EvoAl's languages for Langium

This npm workspace holds the Langium language packages of EvoAl. Xtext stays the parser of the
runtime, the packages serve the editor and the checks.

- `@evoal/language` (folder `language/`): the grammars of DL, DDL, OL, generator and MLL, the
  linking of their names, the evaluation of expressions, the types, the checks and the completion.
  It imports neither Node nor VS Code.
- `@evoal/language-node` (folder `language-node/`): the language server, and the files of imported
  modules from folders and from the jars of an installation. It runs in Node.
- `@evoal/models` (folder `models/`): the classes of the language models for TypeMF, generated from
  the `.ecore` files of `de.evoal.languages.models`. It imports neither Node nor VS Code, and
  depends on neither of the other two packages.

## Grammars

The grammars in `language/src/grammars` are written from the Xtext grammars in `src/languages`, with
the same rule names. `BaseLanguage.langium` holds the shared rules and has no grammar header, since
it has no entry rule. The five languages keep the ids of the VS Code extension:

| Language id | Extension | Grammar |
|---|---|---|
| `evoal-definition-language` | `.dl` | `DefinitionLanguage.langium` |
| `evoal-data-description-language` | `.ddl` | `DataDescriptionLanguage.langium` |
| `evoal-optimisation-language` | `.ol` | `OptimisationLanguage.langium` |
| `evoal-generator-language` | `.generator` | `GeneratorDSL.langium` |
| `evoal-machine-learning-language` | `.mll` | `MachineLearningLanguage.langium` |

A grammar change is made in the Xtext grammar and in the Langium grammar in the same merge request.
It adds its cases to `language/test/rejected-syntax.test.ts`: texts that the changed grammars accept,
and texts that they reject.

The build generates, and Git ignores:

- `src/grammars/generated/types.langium`: the declared types, written by
  `scripts/generate-types.ts` from the `.ecore` files of `de.evoal.languages.models`. Left out are
  the classes that only the runtime creates (`Program`, `Function`, `ModelFunction`,
  `CallModelFunction`), operations, data types and transient features. The MLL sections
  `validation`, `preparation` and `gof` and the SI prefix of a number are optional, and the prefix is
  a string, because the grammar accepts any name there.
- `src/generated/`: the AST, the grammars and the modules from `langium generate`.
- `src/interpreter/generated/ast-switch.ts`: the visitor `AstSwitch`, also from
  `scripts/generate-types.ts` (see "Expressions"). It is not in `src/generated/`, where
  `langium generate` asks before it deletes files that it does not know.
- `syntaxes/`: the TextMate grammars.

Langium 4.5.0 computes the types of `$container` wrongly, and TypeScript rejects the generated
`ast.ts`. As a workaround, `scripts/remove-container-types.ts` removes all `readonly $container:`
declarations of `ast.ts`, so `$container` has Langium's type `AstNode` and typed access to the
container is not available until Langium is fixed. The build fails once there is nothing to remove,
so that the workaround goes. Langium is pinned for this reason.

## Names and imports

Every name links as in Xtext (`de.evoal.languages.utils` and the `*LocalScopeProvider`s):

- A name loses its quotes, so `'a.b'`, `a.b` and `'a'.'b'` are the same name. The SI prefix `μ`
  (Greek mu) becomes the micro sign `µ`.
- A name is found from the inside out: as a loop variable in the body of its loop, as an attribute
  in an annotation on a type, relative to the named elements around it (e.g. its module), relative to
  an imported module, and by its full name. A module's own names hide imported ones.
- An import makes the elements of the imported module known with their full and their short names.
  A short name that two imported modules define links to neither. The modules that an imported
  module imports are loaded, since attributes are inherited from them, but their names are not
  known.
- After `self`, a name is an attribute of the annotated type, after another attribute one of its
  type. In an instance, a name is an attribute of its type. Inherited attributes count.
- A name finds the type that the grammar names: `of enum` only enums and `of type` only data types.
  `data '…'` finds every data of a DDL, base or structured, enums included, and `instance '…'` only
  structured data. Neither finds a type of a DL. The grammars say base data for `data '…'`, so the
  scope provider makes the difference. Xtext keeps its narrower scope.
- An MLL module without validation or preparation steps gets an empty pipeline of that name right
  after parsing, so that `pipeline 'validation'` links. `'learning-task'` is in no scope.

A tool that parses these files has to keep the syntax tree (the CST) of the documents: the scope of
a reference `data '…'` or `instance '…'` is told by the grammar rule of the reference. Without the
syntax tree, `instance '…'` finds every data of a DDL, as `data '…'` does.

### Imports and the search path

An import names a file by the module and its language: `import "definitions" from 'de.evoal.core.math';`
names `de/evoal/core/math.dl` (`data` is `.ddl`, `optimisation` is `.ol`). The services load the
imported files before linking, also when an import is added in an editor. They find a file through
the `DefinitionSource` of `createEvoalServices`, whose `find(path, importer)` gets the URI of the
importing document. `@evoal/language-node` provides it: `createDefinitionSource` takes the settings
of the editor and searches, for each importing document, these folders in this order:

1. the folder of the importing file, if `mainFileDirectory` (`evoal.search-path.main-file-directory`,
   default off) is on,
2. the workspace folder that contains the importing file, unless `ignoreRoot`
   (`evoal.search-path.ignore-root`, default off) is on,
3. the `folders` (`evoal.search-path.folders`) in their order, relative ones resolved against that
   workspace folder,

then the jars of the installation `home` (`evoal.home`): `modules/*.jar` and `plugins/*/*.jar`.
Other workspace folders are never searched, so two workspace folders with a `search.ddl` each link to
their own. `searchPathOf` returns the folders of an importing document.

As at run time, where a run has one search path for every import, a file that an import loaded, e.g.
from a jar or from a relative folder outside the workspace folder, finds its imports with the search
path of the document that started the import chain. So a module in a jar that imports another module
links to a file of that name in the workspace folder, if there is one. A document has one set of
links per URI: a file that documents of two workspace folders import finds its imports with the
search path of the first of them. A document opened on its own outside every workspace folder,
e.g. a file in a jar, has only the absolute folders and the jars, and its own folder with
`mainFileDirectory` if it is a file.

One difference from the run is accepted until the command-line tool replaces Xtext in the run: a run
resolves an import of a file in a subfolder relative to that file when the run folder also holds the
file (core issue #314). So for `problems/p.ol` with `import "data" from 'search';`, a run loads
`problems/search.ddl`, while the editor links `<root>/search.ddl`.

A document is linked again when its imports name other files, e.g. when a file is created that
shadows an imported one, or when an imported file is deleted. The imports are searched again only
when a DSL file or a folder is created or deleted, not when another file changes, e.g. a CSV file or
the output of a run. An open document is checked again when a file changes that it imports, directly
or through other files: `ea.ol` can use the problem of `problem.ol`, whose data is in `search.ddl`.

The table of contents of a jar is read once, to know the paths of its DL, DDL and OL files. A file in
it is read only when its text is needed: each read opens the jar again and finds the entry, so that
no jar stays open. A missing, unreadable or corrupt jar holds no files.

The language server reads these settings for each workspace folder (see "Language server"). The
VS Code extension has only the array `evoal.search-path` until its update, which moves its values to
`evoal.search-path.folders`.

### Files in jars

A file in a jar has a URI with the scheme `evoal-jar`. Its path is the path of the jar's file URI
(forward slashes and a leading slash, also on Windows), then `!` and the entry, e.g.
`evoal-jar:/opt/evoal/modules/core.jar!de/evoal/core/math.dl`. `jarEntryUri` builds such a URI,
`jarEntryOf` reads the jar and the entry back. The language server sends the encoded form of the URI,
in which `!` is `%21`, e.g. `evoal-jar:/opt/evoal/modules/core.jar%21de/evoal/core/math.dl`. A client
has to read it with `jarEntryOf` after `URI.parse`, or decode it, before it splits it at the `!`.

## Checks

The services of `createEvoalServices` and `createEvoalLspServices` check the documents when they are
built with validation, as the language server does. The checks report what EvoAl reports when it
loads a configuration, with the same messages where it has one, and some mistakes that stop a run
only later. A value that is only known during the run is no error. One mistake gives one message: a
check stays silent about a name that links to nothing and about what another check reports. An
attribute that seems to be missing has no default next to a name that links to nothing, since that
name can be the misspelled one of the attribute.

- The checks of the VS Code extension:
  - The file of an import exists in the search path: "The module 'de.x.missing' is not found: the
    search path has no file de/x/missing.dl."
  - An instance is not of an abstract type.
  - An instance gives a value to every attribute that is not optional, inherited ones included.
  - A type does not inherit from itself, directly or through other types.
  - A type defines an attribute once, and not again when a supertype defines it.
  - An enum defines a literal once.
  - An optional attribute has no default value (warning: the default is used when no value is
    given).
- The checks that Xtext makes while parsing, with its messages where it has one:
  - The SI prefix of a number is one of the 24 symbols, from `Q` to `q`, with `µ` or `μ` for micro.
  - An integer is at most 2147483647, the largest `int` of Java.
  - A string has only the escapes `\b`, `\t`, `\n`, `\f`, `\r`, `\"`, `\'`, `\\` and `\u` with four
    hexadecimal digits.
  - A real number, with its SI prefix, is in the range of a `double` of Java.
- The name of a module matches the end of the path of its file: the module `de.x.m` is in
  `de/x/m.dl`.
- An instance gives a value to an attribute once.
- The language of an import is known (`definitions`, `data` or `optimisation`) and allowed in the
  importing language: a DL file imports `definitions`, DDL, generator and MLL files also `data`, and
  an OL file also `optimisation`.
- The types of the expressions, see "Types".
- The annotations of attributes, DL types and parameters, see "Annotations".
- The rules for one DL type that no annotation can express (`src/checks/type-checkers.ts`): the
  parts of a `'mixed-function'` write each output of the problem once, and a search without real
  evaluations has a criterion that can stop it (warning). A step with a `'memory-model-reader'`
  writes data, and the data of its `iteration`, `individual`, `repetition` and `target` is among
  it. A step with `'tree-measures'` reads the data of `model`, which is structured, and writes the
  data of `size` and `depth`. The attributes of a step with written data name different data. The
  steps `reader`, `writer`, `'training-data-loader'` and `'test-data-loader'` use no structured data,
  and `'csv-writer'` and `template` have no `reads` and `writes`.
- The data of a module with a `write` is not structured, since a data file cannot hold models, and
  neither are the features of a learning task whose use case for learning or testing is derived
  (`src/checks/data-file-checks.ts`).
- The variables in the file name of `write` and of the steps inside `execute([...])` are variables
  of the loops around the statement, and `${i:2}` has a number of digits from 1 to 99 and a variable
  that can be a number (`src/checks/file-name-checks.ts`, with the attributes of the steps). A
  variable over values that a file name cannot hold, e.g. data, is an error also without digits. A
  step of a named pipeline has no check, since its variables depend on the place that runs it. In
  `specify gof`, an unknown variable is no error for the same reason.
- `@EcoreType` is on data of type `'ecore-model'`, which has exactly one, and its `root` has the
  form `<file>#//<class>` with a file of `files`. The `.ecore` files are not read.
- A constant does not use itself, directly or through other constants, also of other modules. Each
  constant of the cycle has the error.
- The target of a goal is a finite number, and the number of samples of a `write` is not negative.
- A pipeline `'validation'` or `'preparation'` that an MLL file names has its section (warning).

### Expressions

`src/interpreter/` evaluates expressions without a run, with the results and the messages of Java:

- `AstSwitch<T>` has a method `case<Type>` for each class of the syntax tree, as the switches of
  EMF. A method that is not overridden calls the one of the supertype. The build generates it from
  the `.ecore` files.
- `ConstantEvaluator` evaluates literals, operators and constants. `InstanceEvaluator` evaluates the
  condition of an annotation for an instance, with `self`, paths and `count`, `exists`, `min` and
  `max`. `evaluatePath` evaluates a path such as `path "../features"`.
- The value of a constant is computed once and kept until a file changes.
- The result is an `Evaluation`: a value, `notComputable` (only known during the run, or the file is
  not finished) or `invalid` with a message. Nothing throws an error.
- A number keeps its Java kind, `int`, `long` or `real`, so `10 / 2` is the real `5.0`, an `int`
  overflows as in Java and a message names `1.0E-4`.

One difference from Java: where an `int` is expected, the fraction of a division of integers is cut,
so `5 / 2` is 2 there. The intermediate results are computed as reals, only the result is cut. A run
does not cut yet, which the information of the check says: it stops at the fraction, but goes on
with the fraction of a constant, whose declared type it does not read.

### Types

`src/types/` gives each expression its type (`typeOf`) and compares it with the one that its context
asks for (`expectationOf`): the type of an attribute, a constant, a parameter or an element of an
array, the operand of an operator, the bounds of a loop, the number of samples, the target of a goal
or the condition of a `@MultiVariateConstraint`. A mismatch is reported at the innermost expression,
e.g. "'rate' expects a real, but the value is the string "a"." An `int` is also a real, and an
instance of a subtype fits its supertype. A call has as many arguments as the function has
parameters. Another real that is only known during the run where an `int` is expected, e.g. a loop
variable over reals as the number of samples, is an information, since a run accepts it if it is
whole. A variable of a loop has the type that all elements of the loop have: plain `data` for
different data and the nearest common supertype for instances. A comparison with `=` or `!=` whose
sides are never equal is a warning.

### Annotations

`AnnotationChecks` (`src/checks/annotation-checks.ts`) checks the value of an attribute in an
instance, the default of an attribute, an argument of a call and, for an annotation on a DL type,
each instance of the type and its subtypes. A violation has the `severity` of the annotation and is
at the value, or at the type of the instance. An annotation that is wrong itself, e.g. a path with a
syntax error, is reported where it is written and not at its uses. Where the types have an error,
in the annotation or in the value, the annotation is not checked.

`ANNOTATION_CHECKERS` lists the checkers, one for each `ConfigurationChecker` of Java. An annotation
of a type without a checker gets one hint where it is written, except in a jar: "The language
packages have no check for @X." `ANNOTATIONS_WITHOUT_CHECK` lists the types that have none by design
and get no hint, e.g. `@Literature`.

To add a check for an annotation:

1. Write an `AnnotationChecker` in a file of its own in `src/checks/annotations/`. `annotation` is
   the qualified name of the annotation type. `configure` reads the settings once for each
   annotation, with the defaults of the DL, and returns the check of a value, or
   `invalidAnnotation(message)`. The check returns `satisfied()`, `notCheckable(reason)` or
   `violated(message)`. The message follows the subject and has no full stop, e.g.
   `is 1.3, but must be <= 1.0`.
2. Add it to `ANNOTATION_CHECKERS` in `src/checks/annotation-checkers.ts`.
3. Add its cases to `test/annotation-checkers.test.ts`: values that satisfy it, values that violate
   it with the message, and values that are only known during the run. The tests read the DL files
   of EvoAl. A test compares the list with the Java checkers, another one checks that each name is a
   DL type.

A rule for one DL type belongs into the DL if an annotation can express it, e.g. `@Excludes` or a
`@MultiVariateConstraint` with a `message`. Otherwise it is a `TypeChecker` in `src/checks/types/`,
listed in `TYPE_CHECKERS`.

## Language server

`@evoal/language-node` holds the language server. `npm run bundle` bundles it with the npm packages
it uses into one file, `language-node/out/language-server/main.cjs`, which runs in Node 22 or later:
`node main.cjs --stdio`. Next to it, `licenses/` has a file for each bundled npm package with its
name, version, licence and the texts of its licence and notice files. The CycloneDX SBOM of these
packages is `language-node/out/language-server.cdx.json`. The release packages of EvoAl, and with
them the runtime image, contain the server, its licences and this SBOM (`sbom.json`) as
`language-server/`. The licence files of the release (`NOTICE`, `sbom.json` and `licenses/`) cover
these npm packages as well, and `evoal-credits.sh` lists them.

Each bundled npm package needs one plain SPDX licence id in its `package.json` for which core.main
has a licence text (`src/main/resources/META-INF/evoal/licenses/` of `de.evoal.core.main`). The
bundle fails for a package without a licence, with a licence that is not one string (e.g. an object
with `type` and `url`), with a licence expression (`MIT OR Apache-2.0`), with a name instead of an
SPDX id, or with an id that has no text there (`language-node/scripts/licences.ts`).
EvoAl then has to choose the licence of the package explicitly, as it does for the Java libraries.

In a program, `startEvoalLanguageServer` starts the server, and `createEvoalLanguageServices` creates
its services for a connection.

- It reports its version as `serverInfo` in its answer to `initialize`, and writes it to the
  client's log. The build takes it from the environment variable `EVOAL_SERVER_VERSION`, which CI
  sets to EvoAl's Maven version (`2027.4.0-rc1-SNAPSHOT` on `develop` and `release`, `2027.4.0` on
  tags). Without it, e.g. in a local build, it is the version of the package.
- Before it reads the files of the workspace, it asks the client (`workspace/configuration`) for
  these settings of each workspace folder, and once without a folder for documents outside every
  workspace folder:

  | Setting | Default | Meaning |
  |---|---|---|
  | `evoal.home` | none | The installation of EvoAl, whose jars hold the modules. A leading `~` is the user's home folder, e.g. `~/bin/evoal`. A relative path counts as not set, and the server reports it in the client's log. |
  | `evoal.search-path.folders` | none | The folders of the search path, relative ones resolved against the workspace folder. |
  | `evoal.search-path.ignore-root` | off | The workspace folder is not searched. |
  | `evoal.search-path.main-file-directory` | off | The folder of the importing file is searched first. |

  A value of the wrong type counts as not set. A document finds its imports with the settings of the
  workspace folder that contains it, the innermost one if they are nested. A client that cannot
  answer `workspace/configuration` gets the defaults. So does a client that rejects the request or
  does not answer it within 10 seconds (`SETTINGS_TIMEOUT`), and the server writes a warning to the
  client's log.
- It registers the section `evoal` for `workspace/didChangeConfiguration`. When the client reports a
  change of it, or a change without settings, the server asks for the settings again. It builds the
  definition source again only if they differ from the current ones. The server compares them
  before it takes the write lock, so a notification with unchanged settings leaves a running build
  alone. The change that a client sends when the server registers the section, or a change of
  another setting such as `evoal.logging`, builds nothing again. The settings are asked for and
  compared again when the new definition source is built, after the changes before it, so the last
  settings win: a change that is reverted before its turn builds nothing. If the client rejects one
  of these requests or does not answer it within the timeout, the server keeps the current settings
  and writes a warning to the client's log. When a jar is added, replaced or deleted in `modules/` or
  `plugins/<plugin>/` of an installation, it builds the definition source again as well. The client
  reports such a change if the installation is in a workspace folder, or if it can watch files
  outside the workspace (`relativePatternSupport`): then the server registers a watcher for the jars
  of each installation of the settings. If the client rejects the registration, the next definition
  source registers it again.
- A new definition source replaces the old one in the same services: the list of the jars and their
  tables of contents are read again, the documents that imports created are read again unless they
  are open, and every document whose imports name other files is linked and checked again.
- Langium reads a document that is not open through the file system provider, also a file in a jar
  (`evoal-jar`), e.g. when it has to be read again. A file in a jar can only be read asynchronously.
- Completion proposes only names that link where they are written: no short name that two imports
  share or that a name of the module hides, and after `instance` only structured data. It writes a
  name with the quotes it needs: a part of a qualified name that is a keyword or no identifier is
  quoted (e.g. `test.'data'.s`), and after an opening quote the whole name goes into the quotes.
- Rename is off, since it does not handle qualified names yet.

The server does not handle changes of the workspace folders (`workspace/didChangeWorkspaceFolders`),
as Langium 4.5.0 does not. The jar watcher reports each changed jar, so that copying an installation
builds the definition source again several times.

## Models

`@evoal/models` holds the classes of the ten language models (base, definitions, expressions, types,
dl, ddl, ol, execution, generator and mll) for [TypeMF](https://github.com/typemf/typemf), the
TypeScript counterpart of EMF. `src/index.ts` exports each model as a namespace of its own, e.g.
`definitions.DefinitionsPackageImpl`, since the generated code of each model has names that the
others have too, e.g. `Ids`.

The code is generated from the `.ecore` files on each build and is not committed: Git ignores
`models/src/generated/`. `npm run generate` (`models/scripts/generate.ts`) removes
`src/generated/`, then runs `typemf-generate --no-discover` with the config
`models/typemf/<model>.typemf-generator.json` of each model. A config reads the `.ecore` file from
`src/languages/de.evoal.languages.models/model/`, writes `src/generated/<model>/` with the template
set `typescript`, and names the folders of the other nine models by their nsURI in
`package-imports`. TypeMF writes no file that exports a model, so the script writes
`src/generated/<model>/index.ts`, which exports every generated file of the model. It stops at the
first model that TypeMF does not generate, after TypeMF's message, with its exit code.

`@typemf/core` and `@typemf/generator` have the exact version 0.13.0 from npmjs.org, which generates
all ten models on each build: `.ecore` files that refer to each other (definitions and expressions),
supertypes from another package, and a data type as a narrower return type
(`RealLiteral.getValue(): EDoubleObject` overrides `NumberLiteral.getValue(): Number`, both return a
`number`). An update of TypeMF changes both versions together. The package is published with the
other two (see "Publishing").

`models/test/models.test.ts` checks that every model starts (`eINSTANCE`), that a reference has the
class of another model as its type (`Instance.definition` of expressions is `ClassDefinition` of
definitions, `ConstantDefinition.value` of definitions is `Expression` of expressions), and that an
object contained by an object of another model has it as its container.

The 15 operations with a Java body in the `.ecore` files (the GenModel's `body`) have a TypeScript
body next to it, in an annotation with the source `https://typemf.dev/generator` and the key
`body`, and the data type `Number` of expressions has the TypeScript type `number` (key `type`). A
change of a Java body needs the same change of the TypeScript body. The bodies use the generated
API (`EList.find`, the enums, the type guards), and `ValueDefinitionReference.isEnumLiteralReference`
imports `isLiteralDefinition` from `../definitions/util/DefinitionsTypeGuards.js` (annotation
`https://typemf.dev/generator/import`), the folder of definitions in `package-imports`.
`IntegerLiteral.getValue` and `RealLiteral.getValue` scale exactly, as Java's `BigDecimal`: the SI
prefix shifts the exponent of the decimal text of the literal, and `Number()` rounds once, so
`100.0µ` is `1.0E-4` and not `9.999999999999999E-5`. In TypeScript, both return a `number`.

TypeMF falls back to the Java body, which does not compile, and writes the Java class of a data
type without a `type`. `models/test/typemf-annotations.test.ts` fails when an operation has a
Java body but no TypeScript body, or a data type has a Java class that TypeMF does not map but no
TypeScript type. It reads the `.ecore` files with fast-xml-parser and does not import the generated
code, so it also runs without a build: `npx vitest run --dir models/test typemf-annotations`.
`models/test/operations.test.ts` tests each of the 15 operations with the values of its Java body.

The `.ecore` files use two features of TypeMF that its README does not describe yet: the detail
`dispatch` of an overloaded operation, the condition on the parameters under which its body runs
(`Instance.findAttribute` by a name or by an `AttributeDefinition`), and the annotation
`https://typemf.dev/generator/import` on an operation, which imports a name for its body
(`isLiteralDefinition` in `ValueDefinitionReference.isEnumLiteralReference`).
`typemf-annotations.test.ts` fails when one of these operations has no TypeScript body, and
`operations.test.ts` calls both overloads of `Instance.findAttribute` and
`isEnumLiteralReference` through the generated code.

### A local build of TypeMF

To try a change of TypeMF that is not released, pack the packages of its checkout with pnpm, which
replaces their `workspace:` dependencies by versions, and install the archives into this workspace
without saving them:

```bash
# in the TypeMF checkout
pnpm install
pnpm exec turbo run build --filter=@typemf/generator...
for p in core node xmi generator; do (cd packages/$p && pnpm pack --pack-destination /tmp/typemf-packs); done
# in src/languages-ts of the core checkout
npm install --no-save /tmp/typemf-packs/typemf-*.tgz
npm run generate -w @evoal/models
```

`npm ci` installs the released version again. The archives replace the packages of
`package-lock.json` only in `node_modules`, so `package.json` and the lock stay unchanged.

## Build and test

The build needs Node 24. From this folder:

```bash
npm ci            # install the packages of package-lock.json
npm run build     # generate and compile
npm run lint      # type check and ESLint
npm test          # Vitest
npm run bundle    # browser bundles of @evoal/language and @evoal/models, the language server
npm run check-packages  # pack the packages, install them into an empty project and import them
```

The tests parse every DSL file of the repository (`git ls-files`) and expect no syntax error, except
in the five files of `de.evoal.core.junit` with syntax errors on purpose (`dsl/syntax/syntax.*`).
They also check texts that Xtext rejects, and each rule of the names with names that link and names
that do not.

The tests of `@evoal/language-node` link every name of the DSL files of the repository (`.dl`,
`.ddl`, `.ol`, `.generator` and `.mll`). An example or a regression is opened with its folder as the
workspace folder, every other file with its folder of resources (e.g. `src/test/resources`). A DSL
file in none of these folders fails the test with its path, so that no file is left out. The files
of each workspace folder are linked with services and a definition source of their own, with this
folder as the only workspace folder. So a file finds the files of its own workspace folder, whatever
the other cases linked before, and a single case gives the same result as the whole test. The search
path consists of the folders `src/main/resources` of the modules and plugins, whose DL files the jars
of a release contain. The only import that is not found
is `estimated-correlations` of the example `correlation-estimation`, a file that the example
generates. The files that fail on purpose are listed in `language-node/test/core-files.test.ts`
with the reason: the five files with syntax errors of `de.evoal.core.junit` (`dsl/syntax`) are left
out, and the files whose names link to nothing on purpose (`dsl/linking` of `de.evoal.core.junit`
and `unresolved.ol` of `de.evoal.optimisation.api`) have to leave exactly these names unlinked.
The same files have no error of the checks, except the import of `estimated-correlations`, the
errors that test configurations contain on purpose, e.g. a value beyond its boundary
(`language-node/test/errors-on-purpose.ts`, with their messages), the module names of test
configurations that do not match their file (`MISMATCHED_MODULE_NAMES` in `core-files.test.ts`) and the
missing values of required attributes in four folders of test configurations, which the Java tests
read only in part (`INCOMPLETE_CONFIGURATIONS` in `core-files.test.ts`, with the reasons):
`test/imported` of `de.evoal.optimisation.api`, `test/wrappers` of `de.evoal.optimisation.ea`,
`test/linear` of `de.evoal.optimisation.local_search` and `test/bounds` of
`de.evoal.optimisation.pso`. A test checks that each of these folders still leaves out values, so that
the list does not keep a folder that no longer needs it. Other tests cover the search path, the jars and their URIs, each check
with a wrong file, the completion, and the replacement of the definition source. The test of the
language server bundles it into a temporary folder and starts it for each test, with a workspace
folder and an installation of its own, so that the tests do not depend on each other's order. As a
client, it checks the version, the settings, the registrations, the diagnostics, a change of the
settings, a change that leaves them as they are, a change that is reverted before its turn, a
relative `evoal.home`, a replaced jar and a rejected registration of the jar watcher. They also check
that a notification of unchanged settings during the first build leaves the workspace built, that
a reverted change finishes the build that its reload cancelled, and that a rejected request for the
settings after the start keeps the current ones. The test of a client that does not answer the
request for the settings at the start runs the server in the process of the test with a short
timeout. The tests of the document builder check that a build that is cancelled after a document
found other files links the document again in the next build. The tests of the licence check cover
an accepted id, an expression, a missing licence, a licence object, a name and an id without a text.

The tests in `test/` of this folder cover the publishing (`scripts/packages.ts`): the version and
the dist-tag of a pipeline, the copies of the packages with their versions and the licence, the
check of the packed copies (complete copies, a copy without `syntaxes/`, `out/index.d.ts` or `out/`,
one with the bundled language server or with the browser bundle of `@evoal/models`), a retry that
publishes only what the registry does not hold, a version found in another registry, the wait for
the dist-tag `ci` of the published packages, and the dist-tag `develop`, which never moves back to
an older pipeline, with the output of `npm dist-tag ls`, failures of npm and a `develop` that names
a release. `npm run check-packages` copies the three packages into a temporary folder with the
version `<version>-check.0`, as `scripts/publish.ts` does, packs the copies and fails if a package
contains a browser bundle or the bundled language server, or if it lacks its `README.md`, the
licence, `main`, `types` or a path that `files` of its `package.json` names, as `scripts/publish.ts`
checks before publishing. It installs the archives into an empty project, checks that each
`package.json` names the folder of its package in the GitHub mirror as its repository, that
`@evoal/language-node` depends on `@evoal/language` of this exact version and that every source map
contains its sources, and imports the packages there. It checks that `@evoal/models` exports the
namespaces of the ten models and that an object of definitions contains an object of expressions, as
the test of `@evoal/models` does. It needs `npm run bundle` before, so that the left-out files
exist. Neither script changes the files of the workspace.

`@evoal/language` and `@evoal/models` work in a browser: ESLint forbids imports of Node and VS
Code in `language/src` and `models/src`, and the bundle fails if a package imports them. ESLint
leaves out the generated code, so for it only the bundle checks this. Of `@evoal/language-node`,
only the language server is bundled.

CI runs these steps in the job `languages-ts:build` of the branch and merge request pipelines that
change `src/languages-ts`, the `.ecore` files of `de.evoal.languages.models`, the DSL files of
`src/evoal` (`src/evoal/**/*.{dl,ddl,ol,generator,mll}`), the licence texts of core.main, against
which the bundle checks the licences of the npm packages, or `.gitlab-ci.yml`. There it also runs
`npm run check-packages`. On `develop`, `release` and tags, the job builds and bundles without lint
and tests (`LANGUAGES_TS_TESTS=false`), since the merge request tested the same tree. The job sets
`EVOAL_SERVER_VERSION` to the Maven version of the pipeline. Its artifacts are the built packages
(`language/out`, `language/syntaxes`, `language-node/out` and `models/out`), with the language
server and its SBOM:

- `languages-ts:publish` publishes the packages (see "Publishing").

- `evoal:release` runs `ci/create-release.sh --with-language-server`, which copies the server and its
  SBOM into the release as `language-server/` and fails without them. `ReleaseFiles` of core.main
  (`evoal-credits.sh release-files`) then adds the npm packages to the licence files of the release.
  The Maven build of the regressions runs the script without the option and leaves the server out.
- `evoal:package-smoke-test` checks that the Linux package has `language-server/main.cjs`. It has no
  Node to start it.
- `evoal:dependency-scanning` turns the SBOM into `src/languages-ts/gl-sbom-evoal.cdx.json`
  (`ci/create-sbom-reports.sh`), with `package-lock.json` as input file. On `develop` it is required,
  in a merge request only there if `languages-ts:build` ran.

Without a local Node, the same steps run in Docker as the current user:

```bash
docker run --rm --user "$(id -u):$(id -g)" -e HOME=/tmp \
  -v "$PWD/../..":/repo -w /repo/src/languages-ts node:24-bookworm \
  sh -c 'npm ci && npm run build && npm run lint && npm test && npm run bundle && npm run check-packages'
```

## Publishing

The CI job `languages-ts:publish` publishes `@evoal/language`, `@evoal/language-node` and
`@evoal/models` to the npm registry of core
(`https://gitlab.informatik.uni-bremen.de/api/v4/projects/30380/packages/npm/`):

| Pipeline | Version | Dist-tag |
|---|---|---|
| Push to `develop` that changes `src/languages-ts` or the `.ecore` files of `de.evoal.languages.models` | `2027.4.0-dev.<n>`: the release version of the Maven version (`2027.4.0` of `2027.4.0-rc1-SNAPSHOT`) and the number of the pipeline in the project (`CI_PIPELINE_IID`) | `ci`, then `develop` moves to it unless it names a newer pipeline |
| Tag, e.g. `2027.4.0` | the tag | `latest` |

The branch `release`, other branches and merge requests publish nothing. A tag that is not a plain
release version `N.N.N` (e.g. `2027.4.0-test.1`), or that differs from `MAVEN_VERSION` of
`.gitlab-ci.yml`, fails the job on purpose and publishes nothing: the packages would otherwise carry
a version that differs from the one their language server reports.

On a tag, the job publishes only after the GitLab release, the job `publish`, which runs after
`evoal:release` and `publish:check-packages`. An npm version is permanent: a tag that is set again
on a fixed commit would otherwise leave npm with the packages of the old commit. If `publish` fails,
retry it, then `languages-ts:publish`.

The job takes the packages that `languages-ts:build` built in the same pipeline.
`scripts/publish.ts` copies the three packages into a temporary folder and sets there the version,
and the dependency of `@evoal/language-node` on `@evoal/language` to the same exact version, so that
the two always come from the same pipeline. `@evoal/models` depends on neither of them. Before it
publishes anything, also in a dry run, it packs the copies with `npm pack --dry-run` and fails if a
copy lacks its `README.md`, the licence, `main`, `types` or a path that `files` of its
`package.json` names (a folder such as `syntaxes/` has to contribute a file), or if it contains a
browser bundle or the bundled language server: a published version is permanent, so a build whose
artifacts went missing must not publish it. The files of the workspace stay unchanged: the committed
version stays that of the next release, and the package lock is not changed. It publishes
`@evoal/language`, `@evoal/language-node` and `@evoal/models` in this order and skips a package
whose version the registry holds already (`npm view`), so that a retry of the job publishes only
what is missing. A version counts as held only if its archive lies in the registry of core: GitLab
forwards requests for packages that it does not know to npmjs.org, where EvoAl holds the scope
`@evoal` (the npm organisation `evoal`). A version found in another registry, e.g. one published
there by hand, still fails the job.

`develop` publishes with the dist-tag `ci` and then moves the dist-tag `develop`
(`npm dist-tag add`) only if it names an older pipeline, by the pipeline number. Before it reads
`develop`, the job waits until `npm dist-tag ls` shows that `ci` names the version of each package
that it published, every 3 seconds and at most 60 seconds: GitLab processes an npm upload
asynchronously and answers E404 for a new package for a few seconds, and if the wait runs out, the
job fails and a retry moves `develop`. It reads `develop` with `npm dist-tag ls`, not with
`npm view`: GitLab may serve the package metadata of `npm view` from a cache that it rebuilds
asynchronously after a publish or a change of a dist-tag, so a job that starts shortly after another
could read an outdated `develop` and move it back. A package that the registry does not know yet, or
that has no `develop`, counts as naming nothing. The job runs in the resource group
`languages-ts-publish`, one job at a time, but GitLab may start the jobs of two pipelines in any
order: a pipeline that finishes late does not move `develop` back. `ci` names the version that a
pipeline of `develop` published last and is not meant for installing. A retry moves `develop` as
well. If `npm dist-tag add` fails, the job fails after the publishing with a message that names the
version and that the token of the job may lack the right to change dist-tags.

The packages contain `out/` (the JavaScript with its types and source maps that contain the
TypeScript sources), `@evoal/language` the TextMate grammars in `syntaxes/`, and each its short
`README.md` (in its folder here) and core's licence as `LICENSE`, which `scripts/publish.ts` copies
from `LICENSE.md` of the repository into the copies. Their `package.json` names the GitHub mirror
`EvoAlOSS/evoal-core` with the folder of the package as `repository`, its issues as `bugs` and this
folder on `develop` as `homepage`. They leave out the browser bundles (`out/browser/`), the bundled
language server (`out/language-server/`) and its SBOM, which bundle other npm packages: the release
packages of EvoAl ship the server with the licences of these packages. The language server in
`@evoal/language-node` reports the Maven version of the pipeline that built it, e.g.
`2027.4.0-rc1-SNAPSHOT` for `2027.4.0-dev.<n>`.

### Installing

The registry is public, so installing needs no token. A project names the registry of the scope
`@evoal` in its `.npmrc`:

```ini
@evoal:registry=https://gitlab.informatik.uni-bremen.de/api/v4/projects/30380/packages/npm/
```

Then `npm install @evoal/language-node` installs the latest release with the `@evoal/language` of
the same version, and `npm install @evoal/language-node@develop` the latest build of `develop`.
`npm install @evoal/models` installs the models on their own, in the same way. Until the first
release, 2027.4.0, install with `@develop`.

### Local work with `npm link`

A project, e.g. the VS Code extension, uses the packages of a core checkout through `npm link`.
Build them first (`npm ci` and `npm run build` in this folder), then:

```bash
# in src/languages-ts/language and in src/languages-ts/language-node of the core checkout
npm link
# in the project that uses the packages
npm link @evoal/language @evoal/language-node
```

The project then uses the `out/` folders of the checkout, so a change needs `npm run build` again.
The linked packages take their npm packages, e.g. Langium, from the checkout. An `npm install` in
the project replaces the links with the packages from the registry.
