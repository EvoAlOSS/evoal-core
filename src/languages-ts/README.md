# EvoAl's languages for Langium

This npm workspace holds the Langium language packages of EvoAl. They serve the editor and the
checks, and a run reads its configuration through their command-line tool `evoal-lang` (see
"Command-line tool").

- `@evoal/language` (folder `language/`): the grammars of DL, DDL, OL, generator and MLL, the
  linking of their names, the evaluation of expressions, the types, the checks, the completion and
  the export of the models as XMI (`@evoal/language/export`). It imports neither Node nor VS Code.
- `@evoal/language-node` (folder `language-node/`): the language server, the command-line tool
  `evoal-lang`, and the files of imported modules from folders and from the jars of an installation.
  It runs in Node.
- `@evoal/models` (folder `models/`): the classes of the language models for TypeMF, generated from
  the `.ecore` files of `de.evoal.languages`, and in the subpath `@evoal/models/memory-model` the
  types of the memory model files, generated from their JSON schemas. It imports neither Node nor VS
  Code, and depends on neither of the other two packages. `@evoal/language` uses it for the export,
  so it is built and published first.

## Grammars

The grammars are in `language/src/grammars`. `BaseLanguage.langium` holds the shared rules and has no
grammar header, since it has no entry rule. The five languages have the ids of the VS Code extension:

| Language id | Extension | Grammar |
|---|---|---|
| `evoal-definition-language` | `.dl` | `DefinitionLanguage.langium` |
| `evoal-data-description-language` | `.ddl` | `DataDescriptionLanguage.langium` |
| `evoal-optimisation-language` | `.ol` | `OptimisationLanguage.langium` |
| `evoal-generator-language` | `.generator` | `GeneratorDSL.langium` |
| `evoal-machine-learning-language` | `.mll` | `MachineLearningLanguage.langium` |

A grammar change adds its cases to `language/test/rejected-syntax.test.ts`: texts that the changed
grammars accept, and texts that they reject.

The build generates, and Git ignores:

- `src/grammars/generated/types.langium`: the declared types, written by
  `scripts/generate-types.ts` from the `.ecore` files of `de.evoal.languages`. Left out are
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

Every name links by these rules:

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
- The annotations `@OneOf` and `@WithinBoundariesOf` of an attribute name an attribute instead of a
  value (`src/data-references.ts`). In them, `'stl-problem'.signals` is the attribute `signals` of
  the type `'stl-problem'`, of the own module or of an imported one, and `self.signal` is an attribute
  of the type that has the annotated attribute. The attribute hides a value of the same name, e.g. the
  literal `signals` of an enum `'stl-problem'`. Everywhere else, the name of an attribute after the
  name of its type links to nothing.
- A name finds the type that the grammar names: `of enum` only enums and `of type` only data types.
  `data '…'` finds every data of a DDL, base or structured, enums included, and `instance '…'` only
  structured data. Neither finds a type of a DL. The grammars say base data for `data '…'`, so the
  scope provider makes the difference.
- An MLL module without validation or preparation steps gets an empty pipeline of that name right
  after parsing, so that `pipeline 'validation'` links. `'learning-task'` is in no scope.

A tool that parses these files has to keep the syntax tree (the CST) of the documents: the scope of
a reference `data '…'` or `instance '…'` is told by the grammar rule of the reference. Without the
syntax tree, `instance '…'` finds every data of a DDL, as `data '…'` does.

### Constants

Every language has constants, e.g. `const real limit := 5.12;`. In a DL file they stand anywhere in the module,
in OL, DDL, generator and MLL files directly after `module … {`. They have every type of the DL, `data` included:
`const data target := data 'y0';`. A DL file has no constant that names data, since it cannot import data.
`BaseLanguage.langium` holds the rules of the constants and their types, which the DL also takes for its attributes,
functions and parameters. The type of whole numbers is written `integer` in all five languages.

A file knows its own constants and those of the modules that it imports itself. A constant of the module
hides an imported one of the same name, and so does a pipeline of the module. The full name, e.g. `search.limit`,
still finds the imported one, unless something in the file has the same full name. A loop variable hides a constant
in the body of its loop. Five mistakes leave a constant without a name and are errors
(`src/checks/constant-name-checks.ts`):

- Two constants of a module have the same name.
- A constant has the name of a pipeline of its module. Every MLL module has the pipelines `validation` and
  `preparation`.
- A constant has the full name of a constant of an imported module, e.g. `limit` in the modules `search` of
  `search.ol` and `search.ddl`.
- An imported constant has the full name of a pipeline of the module, e.g. `level` in the modules `search` of
  `search.ddl` and `search.generator`, or `validation` in those of `search.ddl` and `search.mll`. The error is at the
  import.
- Two imported modules have constants with the same full name. The error is at the second import.

The words `const`, `integer`, `real`, `string`, `boolean`, `void`, `array`, `enum`, `literal` and `expression` are
keywords in all five languages, so such a name needs quotes. `final` is a keyword only in the DL.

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

Plugin folders and jars can be symbolic links, as in a run, e.g. `plugins/coffee` as a link to the
folder of a built plugin. Their paths stay those of the links, so a file of a linked plugin has the
URI `evoal-jar:/…/plugins/coffee/coffee.jar!…` as in a copied plugin. An entry of `plugins/` whose
name starts with `.` is left out, as the launcher's `"${EVOAL_HOME}/plugins"/*` leaves it out, while
jars whose names start with `.` count, as Java reads them. A link that points to nothing, a cyclic
link and a link that cannot be read are left out, and so is a plugin folder that cannot be read. A
link in `plugins/` that is no folder is left out by the launcher (`[ -d … ]`) as well, and Java
skips a jar link that points to nothing. But a cyclic or unreadable jar link, a plugin folder that
`[ -d … ]` accepts but that cannot be read, and a `modules/` that exists but cannot be read, e.g. a
file, a cyclic link or a folder without rights, stop a run (`FindException`). For these, the
language server writes a warning to the client's log when it builds the definition source, unless
it wrote the same warnings last and the settings did not change since, and `evoal-lang` prints one
on the standard error, once per file, without changing its exit code, e.g.:

```
evoal-lang: The jar /opt/evoal/modules/x.jar is a symbolic link that cannot be followed (ELOOP) and is left out. A run stops at it.
evoal-lang: The plugin folder /opt/evoal/plugins/x cannot be read (EACCES) and is left out. A run stops at it.
evoal-lang: The folder /opt/evoal/modules cannot be read (ENOTDIR) and is left out. A run stops at it.
```

Only `modules/`, the jars and the plugin folders are checked: another entry of a module folder that
cannot be read, e.g. a cyclic link `modules/lib`, can stop a run as well, without a warning.

The launcher puts each plugin folder on the module path as an entry of its own, and Java takes the
first module of a name without an error. So if two plugin folders hold a module of the same name,
e.g. an old copy next to a new link, a run takes the one of the first plugin folder in the order of
the shell's glob, and the editor takes the file of the first jar in the order of their paths. The two
orders can differ, e.g. for names that differ only in case, since the shell sorts by the locale.

As at run time, where a run has one search path for every import, a file that an import loaded, e.g.
from a jar or from a relative folder outside the workspace folder, finds its imports with the search
path of the document that started the import chain. So a module in a jar that imports another module
links to a file of that name in the workspace folder, if there is one. A document has one set of
links per URI: a file that documents of two workspace folders import finds its imports with the
search path of the first of them. A document opened on its own outside every workspace folder,
e.g. a file in a jar, has only the absolute folders and the jars, and its own folder with
`mainFileDirectory` if it is a file.

A run finds imported files as the editor does, since it reads its configuration through
`evoal-lang`. An import of a file in a subfolder is not relative to that file: for `problems/p.ol`
with `import "data" from 'search';`, a run takes `<root>/search.ddl` and not `problems/search.ddl`,
and so does the editor unless `mainFileDirectory` is on.

A document is linked again when its imports name other files, e.g. when a file is created that
shadows an imported one, or when an imported file is deleted. The imports are searched again only
when a DSL file or a folder is created or deleted, not when another file changes, e.g. a CSV file or
the output of a run. An open document is checked again when a file changes that it imports, directly
or through other files: `ea.ol` can use the problem of `problem.ol`, whose data is in `search.ddl`.

The table of contents of a jar is read once, to know the paths of its DL, DDL and OL files. Those of
all jars of an installation are read when the first file is searched in them, at most 16 at the same
time, and a file that several jars hold comes from the first one in the order of their paths. A file
in it is read only when its text is needed: each read opens the jar again and finds the entry, so
that no jar stays open. A missing, unreadable or corrupt jar holds no files. If the process has too
many open files to read a jar, the search fails instead.

The language server reads these settings for each workspace folder (see "Language server"). The
VS Code extension has the same three settings and builds the search path of its runs with
`searchPathOf`. It ignores its old array `evoal.search-path`.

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
loads a configuration, with the messages of Java where it has one (the differences are listed at the
end of this section), and some mistakes that stop a run only later. A value that is only known during the run is no error. One mistake gives one message: a
check stays silent about a name that links to nothing and about what another check reports. An
attribute that seems to be missing has no default next to a name that links to nothing, since that
name can be the misspelled one of the attribute.

- The checks that the VS Code extension had with its own grammars:
  - The file of an import exists in the search path: "The module 'de.x.missing' is not found: the
    search path has no file de/x/missing.dl."
  - An instance is not of an abstract type.
  - An instance gives a value to every attribute that is not optional, inherited ones included.
  - A type does not inherit from itself, directly or through other types.
  - A type defines an attribute once, and not again when a supertype defines it.
  - An enum defines a literal once.
  - An optional attribute has no default value (warning: the default is used when no value is
    given).
- The checks of numbers and strings, whose rules the grammars do not state:
  - The SI prefix of a number is one of the 24 symbols, from `Q` to `q`, with `µ` or `μ` for micro.
  - An integer is at most 2147483647, the largest `int` of Java.
  - A string has only the escapes `\b`, `\t`, `\n`, `\f`, `\r`, `\"`, `\'`, `\\` and `\u` with four
    hexadecimal digits.
  - A real number, with its SI prefix, is in the range of a `double` of Java.
- A string and a quoted name have no character that XML 1.0 does not allow, since the models are
  exported as XML (`src/checks/character-checks.ts`): most control characters, e.g. `\b`, `\f` or
  `\u0001` in a string, and one half of a surrogate pair. Tabs and line breaks are allowed.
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
  writes data, and the data of its `iteration`, `individual`, `repetition` and `target` is among it.
  A step with `'tree-measures'` reads the data of `model`, which is structured, and writes the data
  of `size` and `depth`. A step with `'sequence-generator'` has exactly one sequence for each
  written data, the `variable` of each sequence is written by the step, and the `'expression'` of a
  sequence names only the data of the sequences of the step, since Java knows only their values
  (`src/checks/types/sequence-generator.ts`). A step with `'noise-data'` reads as many data as it
  writes, all of them real, its distributions give one value per written data and none draws the
  literals of an enum (`src/checks/types/noise-data.ts`). A `'copula-distribution'` with a
  `'gaussian-copula'` takes no `'sobol-sequence'` with `'no-randomisation'`, whose first point, the
  origin, has infinite normal scores (`src/checks/types/copula.ts`). A benchmark of EvoAl reads and
  writes as many data as its formula needs, in a step and in a `'benchmark-configuration'` of a
  `'benchmark-function'`: `ackley`, `rastrigin` and `'weighted-sphere'` read at least one and write
  one, `forrester` reads one and writes one, `rosenbrock` reads at least two and writes one, `zdt1`
  and `zdt2` read at least two and write two (`src/checks/types/benchmarks.ts`, with the message of
  `BenchmarkCounts` of Java). The values per sample of a
  distribution are those of `Distribution.dimension()` of Java
  (`src/checks/types/values-per-sample.ts`, pinned to Java by the table `values-per-sample.txt` of
  the tests of generator.main), unknown for a distribution type of a plugin directly under
  `distribution`. The attributes of a step with written data name different data. The steps
  `reader`, `writer`, `'split-writer'`, `'training-data-loader'` and `'test-data-loader'` use no
  structured data, a `writer` reads data, and `'csv-writer'` and `template` have no `reads` and
  `writes`. The targets of a `'split-writer'` are different files whose known shares add up to 1,
  and `groups`, `strata` and the elements of `features` of a split scheme name different data that
  the rows have, `features` each data once: the data of the steps of the module for a `write`, the
  `reads` of the step for a `'split-writer'` (`src/checks/types/split.ts`). Each `constraint` of the
  DDL modules of the data that a step with `'constraint-validation'` reads compares only read data
  and is no equality, since generated data almost never satisfies one exactly. The `model` of
  `'uses-variable'` and the `function` of `'symbolic-regression-fitness'` are data of instance
  `'expression'` or of a subtype (`src/checks/types/genetic-programming.ts`).
- The rules for the subtypes of one DL type that no annotation can express (`DEFINITION_CHECKERS`,
  also in `src/checks/type-checkers.ts`), reported in the DL file that declares the subtype. A
  constant type of genetic programming, a subtype of
  `de.evoal.optimisation.gp.genetic-programming.constant`, has exactly one attribute, a real
  `'value'`, declared or inherited, and its `'value'` has `@LowerBoundary` and `@UpperBoundary`.
  Each type is reported for the attributes that it declares, and a concrete type without a
  `'value'` for that, so that a subtype is not reported again for an inherited attribute
  (`src/checks/types/genetic-programming.ts`).
- Internal and final types (`src/checks/type-restriction-checks.ts`). Only EvoAl creates the
  instances of a type with `@Internal {}` (`de.evoal.core.constraints`), e.g. `'limit'`, the step
  that `write ... with n samples` adds, and `empty`, the source of every `write`: an instance in a
  file of such a type, or of a type that extends it, is an error, also the problem of `specify` and
  the algorithm of `configure` in an OL file. No type extends a `final type`, e.g. the
  `variable` of genetic programming or a type that Java knows by its name: the direct subtype is
  reported at the `extends` of the subtype, with the reason for `variable` (the inputs are the
  attributes of the type of the problem data). A type that is `abstract final` is an error, since
  it could have no instance.
- The name of a model file has an extension, since it names the format: in `serialise to` of an MLL
  file and in the `'model-file'` of `surrogate`, `'trained-model'` and `'model-learner'`
  (`src/checks/model-file-checks.ts`). A dot in the name of a folder starts no extension. An unknown
  extension is found only by Java, which knows the formats of the installed plugins.
- A call of `'predictive-error'` (`de.evoal.surrogate.adaption.interval.ml`) in an MLL file needs an
  `'epsilon-svr'` as the model that the last `'model-learner'` before it learned, the `'model'` of the step or the
  model of `specify model` if the step leaves it out, as Java takes it. Another model and a `'multi-model'` with an
  SVR part get the message of `PredictiveErrorCalculator` of Java. The check follows the use cases in the order of
  the run and counts only the calls while the training rows are assessed, as Java runs it only then. A call whose
  model only the run knows, e.g. in a loop or after a step whose type links to nothing, is not reported
  (`src/checks/predictive-error-checks.ts`).
- A surrogate adaption in the `'fitness-pipeline'` of an algorithm, an instance of `'surrogate-adaption'`
  (`de.evoal.surrogate.adaption.optimisation`) or of a subtype, finds a `surrogate` as the optimisation function or
  as the function of a `'problem-function'`, the first one depth first in the order of the functions that a function
  wraps, and no `'noisy-function'` or `'mixed-function'` is on the way to it. The type of a function decides with its
  supertypes, so a subtype of `surrogate` or of `'problem-function'` counts as one. `'prediction-interval'` adapts a
  target goal among the outputs of the surrogate, its `'output-space'`, only with the distance `distance`. After an
  `'objective-selection'` only the goal of its objective reaches the step. The messages are those of `AdaptionStep`
  and `PredictionIntervalStep` of Java. A density adaption, `density` or a subtype, that adapts a maximise goal gets a
  warning: far from the training data p is 0, and with a positive exponent the adapted value is then infinite, the
  best fitness of a maximise goal, until #288 revises the formula. Not reported is what only the run knows: a
  function or a distance whose type links to nothing, a function whose type extends none of the functions of core,
  e.g. of a plugin, whose class may wrap the surrogate, a function that the call of a DL function gives, a part of a
  `'mixed-function'` with an attribute that links to nothing, an `'output-space'` that is not known, and the goals of
  a step after a step of another type, e.g. of a plugin, which can change them. A step in a constant is checked where
  the `'fitness-pipeline'` of an algorithm uses the constant, with the message at the reference to the constant
  (`src/checks/types/surrogate-adaption.ts`).
- The rules for one DL type that apply only in an MLL file (also in `src/checks/type-checkers.ts`):
  - A standard step of `de.evoal.surrogate.pipeline`, e.g. `'model-learner'` or a preparation step,
    names only features of the learning task in `reads`, `writes`, `'input-features'`,
    `'output-features'` and `'features'`.
  - A preparation step does not state `inverse`. It states all of its parameters, with one value for
    each feature, or none. The parameters are the optional array attributes of its type.
  - A `'test-data-loader'` has files, from `'testing-files'` or from `testing with`.
  - The feature of `'given-blocks'` is no feature of the learning task, in `assessing with` and in a call of
    `'resample'`.
- The rules between the steps and the use cases of an MLL file (`src/checks/use-case-checks.ts`):
  - Learning and predicting run the same preparation steps in the same order. Only the same step of
    the file counts, in practice through `pipeline 'preparation'`, also if a copy states the same
    parameters: EvoAl finds the fitted parameters by the step. In learning, the steps before
    `'model-learner'` in the same `'execute'` count, and the learning steps of `'resample'`. In
    predicting, all steps count. The error is at the use case that the file writes out.
  - No preparation step runs before `'assessment-data'` in the same `'execute'` of learning or
    testing, and none is an assessment step of `'resample'`, since the prediction prepares the rows.
  - A learning use case with `'gof-calculator'` has an `'assessment-data'` step for the data set
    `"training"`, and a testing use case with `'gof-calculator'` one for another data set.
  - `'resample'` is called only in `specify resampling`, and in no file of another language, since it
    assesses the learning of a training.
  - `assessing with` states each resampling scheme once. The calls of `'resample'` use each scheme
    once, and none is in a loop, since the name of the scheme is the name of its data set.
  - Predicting runs no `writer`, itself or in `pipeline 'preparation'`: the model runs the steps of
    predicting once per prediction (`PredictionPipeline` of Java), and a writer closes its file at
    the end of each run.

  The checks follow the pipelines that a use case names, and `specify gof` where a use case calls
  `'gof-calculator'`. A use case that the file leaves out has the steps that `UseCaseDerivation` of
  Java gives it. `useCasesOf` (`src/checks/use-cases.ts`) knows them, so both change together.
- Every step of an MLL file, also one of another module such as a `'condition-filter'` in
  `specify validation`, names only data of a row of the module in `reads` and `writes`: the features
  of the learning task and the data that `assessing with` and a written-out `specify resampling` name
  outside their steps, e.g. the feature of `'given-blocks'`, as `EClassProvider` of Java gives the
  class of a row (`src/checks/types/learning-task-features.ts`).
- A `write` that splits its rows has at least two different files, shares in (0, 1] that add up to 1
  within 1e-9 where they are known before the run, a scheme that extends `'split-scheme'`, and no
  `groups` with `n samples`, since a limit can end in the middle of a group. A scheme can have any
  number of files. The `features` of `'kennard-stone-split'` are cardinal real or integer data, which
  its annotations `@RequiresScale` and `@RequiresRepresentation` check. An MLL file has no `write`,
  since the training does not run it (`src/checks/write-checks.ts`).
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
- The references to data of the problem (`src/checks/data-reference-checks.ts`):
  - `@OneOf` is on a single attribute of the type `data`, and its `values` names an attribute of the
    type `array data` of a type that extends `'problem-data'`.
  - `@WithinBoundariesOf` is on an attribute of the type `integer` or `real` or on an array of them,
    and its `feature` names an attribute of the type `data`: one of a type that extends `'problem-data'`,
    or one of the same object that has `@OneOf` and is not optional.
  - The data of a problem fits the annotations of all types that its models can contain: the problem
    gives data of the type, the list names at least one data and no name twice, and the data of
    `@WithinBoundariesOf` is a number with both boundaries, which leave a value for the attribute
    together with its own boundaries. The error is at the value in `given`. The types are those that
    the file of the problem knows. The check of the algorithm adds the types that only its file
    imports, with the error at the name of the problem.
  - In the same types, an attribute of the type `data` has an `@OneOf`, and none has the type
    `array data`. Elsewhere both are allowed, e.g. in the type of the data of the problem. The error is
    at the name of the problem. An attribute whose annotations have an error already has no second one.
- A constant does not use itself, directly or through other constants, also of other modules. Each
  constant of the cycle has the error.
- A constant and another constant or pipeline do not have the same name, see "Constants".
- The target of a goal is a finite number, and the number of samples of a `write` is not negative.
- A pipeline `'validation'` or `'preparation'` that an MLL file names has its section (warning).
- A pipeline is not used as a value, e.g. of a constant or an attribute, as an operand or as the bound of a loop
  (`src/checks/pipeline-value-checks.ts`). Only a statement names pipelines: in the arguments of its call whose
  parameters have the type `expression` or `literal`, and in the elements of its loop.
- The function of a problem (`map with`) has a type that extends `'optimisation-function'`, the
  distance of a target goal (`with`) one that extends `'target-distance'`, the data of a problem
  (`given`) one that extends `'problem-data'`, the algorithm (`configure`) one that extends
  `configuration`, and each entry of `document := [...]` of a problem or an algorithm is an instance
  of a type that extends `'statistics-writer'` or a constant with one such instance, not one with a list
  (`src/checks/problem-checks.ts`).
- The comparison of a `constraint` in the section `constraints:` of a DDL module is exactly one
  comparison with `<`, `<=`, `>`, `>=` or `=` of two arithmetic expressions (`+ - * / %`, powers,
  signs, parentheses) over number literals, constants that are numbers and data. The value of such
  a constant can be a calculation, but no call that only the run computes. A constant whose value has
  the wrong type has its error only where it is defined. No `AND`, `OR`, `XOR`, `!`, `!=`, chain of
  comparisons or call. Both sides are numbers by their types (see "Types"): a
  comparison inside a side is a boolean, and data with the representation `boolean` or `string`,
  data of an enum, strings, booleans and enum literals are no numbers. The error is at the side and
  names its type, e.g. "The constraint '(data 'x' < 1) = data 'y'' cannot be used: '(data 'x' < 1)'
  is a boolean, and a constraint compares only numbers." A part inside a side, e.g. the string of
  `data 'x' * "a" < 1`, has the error of the types of its operator. The check applies to every DDL
  module (`src/checks/constraint-checks.ts`).
- The data of each constraint of a problem is searched for or an objective of the problem. The
  constraints of a problem are those of the DDL modules of its data and of the DDL modules that its
  OL file imports, and the error is at the name of the problem. The DDL declares each constraint
  group that the algorithm names in an attribute `group`, of itself or of an instance in its
  attributes, e.g. `'feasibility-comparator' { group := "strict"; }`. The error is at the group. A
  group that is only known during the run is not checked, and neither is the default of `group` or
  a value equal to it, which Java's runtime object calls unset. A `'learned-linkage'` in
  `document := [...]` of the problem or the algorithm needs a building block or a correlation in
  the DDL of the problem, found by the names of the functions as Java finds them.
- The algorithm and every instance in its attributes, also in the DL defaults of attributes that an
  instance does not set, have the number of fitness components that `@RequiresFitnessComponents` of
  their types and supertypes asks for (`src/checks/fitness-component-checks.ts`). The fitness has one
  component per goal of the problem, a scalarisation or an `'objective-selection'` in the
  `'fitness-pipeline'` reduces it to one, and every other step keeps the number. Nothing is checked if
  a step is only known during the run, which Java's check when the run builds its fitness pipeline
  covers. A step that changes the number in another way needs a change here. The check always reports
  an error, as Java's does, so a `severity` on the annotation gets a warning that it has no effect.
- The steps of the `'fitness-pipeline'` of an algorithm, also of one in a constant, are in an order that
  `FitnessPipeline` of Java accepts when the run builds it (`src/checks/fitness-component-checks.ts`): a
  scalarisation, an instance of a subtype of `scalarisation`, is only the last step, and no surrogate adaption, a
  subtype of `'surrogate-adaption'`, which needs the units of the objectives, comes after the first step that changes
  them, `scaling`, `'constraint-penalty'` or a scalarisation. The type of a step decides with its supertypes, as the
  classes that implement `Scalarisation`, `ChangesUnits` and `RequiresObjectiveUnits` in Java. The messages are those
  of Java, with the DL types of the steps where Java names a step by its configuration. As in Java, the order of the
  units is only checked if no scalarisation comes before the last step. A step of a plugin whose type extends none of
  these is left out, since only its class tells the run what it does, and a pipeline with a step that is only known
  during the run or links to nothing is not checked. The error is at the value of `'fitness-pipeline'`.
- A run lists a statistics writer whose type or a supertype has `@OncePerRun` of
  `de.evoal.optimisation.core` only once (`src/checks/statistics-writer-checks.ts`), e.g.
  "'memory-model' may be listed only once per run: the run lists it already in the documentation of
  problem 'sphere' (file problem.ol)." The writers of a run are those of `document := [...]` of the
  problem that its algorithm configures, possibly in another file, then those of the algorithm, the
  order in which the run starts them (`writersOfRun` of `src/checks/problem-checks.ts`). The problem of
  the module does not count if the algorithm configures another one. A writer of a subtype counts as
  one of the annotated type, and with `per` two writers count as the same only if the path selects
  the same values from both, e.g. the `feature` of `'model-xmi'`. A writer that is only known during
  the run or links to nothing is left out, and with `per` one from which the path selects nothing. The
  error, or the warning of a `severity` of `warning`, is at each later entry in the file of the
  algorithm, once also for a writer whose type and a supertype both have the annotation. If all
  writers that count as the same are in the list of a problem in another file, one error at the
  reference `for 'p'` of the algorithm names the problem and how often it lists the writer, e.g.
  "'memory-model' may be listed only once per run, but the documentation of problem 'sphere' (file
  problem.ol) lists it 2 times." A module with only a problem is not checked, since the run is that of
  an algorithm. The run has no such check: two writers of one type would write the same files. An
  `@OncePerRun` that is not on the DL type of a statistics writer, or whose path of `per` has a syntax
  error or starts with a name that is no attribute of the type or of its supertypes, is an error, e.g.
  "The annotation @OncePerRun is invalid: it has to be on the DL type of a statistics writer."
- `'execute'` in an MLL file gets a pipeline or an array of steps, e.g. `'execute'('validation')`
  or `'execute'([pipeline 'validation'])`, and no string, loop variable or other value
  (`src/checks/execute-checks.ts`). A generator file can name a pipeline by a string, which a run
  checks.

Where these checks differ from Java:

- A side of a constraint that is no number, e.g. `(data 'x' < 1) = data 'y'` or boolean data, has
  no check in Java: a run compiles it and stops when it evaluates the constraint, with a cast to
  `Number` (`Constraint.valueOf`). Java compiles the constraints only in an optimisation run and in
  `'constraint-validation'`, Langium checks the constraints of every DDL module, also of one that
  only other steps or a learning task read.
- Langium reports each mistake where Java stops at the first, so a message names one part, data or
  group where Java can name a list, e.g. the constraint groups `[typo]`.
- A message of the form of a constraint writes the operators `'AND'`, `'OR'` and `'XOR'` as the
  language does (Java: `'and'`, `'or'`, `'xor'`) and leaves out the group, which Java names
  (`(group 'g')`). Data of an enum has the message of a side that is no number ("the data 's' is
  of the enum 'size'") instead of Java's "the data 's' is an enum, and a constraint can only use
  numbers.", and inside a side the error of the types of its operator.
- The messages of data outside the problem and of `'constraint-validation'` name the module of the
  constraint, and the one of data outside the problem leaves out the group. Java's message of an
  equality in `'constraint-validation'` is two sentences here.
- The messages of the types of the function, the distance, the data and the algorithm of a problem
  and of the statistics writers have a wording of their own, where Java has a generic one
  (`'Problem.optimisationFunction' requires a configuration of type …`) or fails with a
  `ClassCastException`.
- Java does not check the rules of the steps and the use cases of an MLL file. A run still stops when
  a component finds no test files, no recorded training rows, a wrong number of parameters, e.g. from
  a model file, or a step of the prediction without parameters.

### Expressions

`src/interpreter/` evaluates expressions without a run, with the results and the messages of Java:

- `AstSwitch<T>` has a method `case<Type>` for each class of the syntax tree, as the switches of
  EMF. A method that is not overridden calls the one of the supertype. The build generates it from
  the `.ecore` files.
- `ConstantEvaluator` evaluates literals, operators and constants. `InstanceEvaluator` evaluates the
  condition of an annotation for an instance, with `self`, paths and `count`, `exists`, `min` and
  `max`. `evaluatePath` evaluates a path such as `path "../features"`.
- The children of a node come in the order of the file: the attributes that an instance sets and the
  features of a construct by their places, then the attributes that the instance does not set in the
  order of its type. `//` walks the tree in this order.
- A position `[n]` keeps the n-th value that the step selected from one object, from 1 on, after the
  filters before it, so `//x[1]` is the first `x` of each object and `(//x)[1]` the first of the whole
  selection. It counts values: an array of arrays its innermost values, a constant with a list its
  elements. A position in a step that selects at most the object itself, e.g. `.[1]`, is an error. A
  path that selects nothing since a position found too few values has a note, which the annotation
  checks add to their warning: `that selects nothing: [3] finds no value, the step finds 2`.
- `evaluateWrittenPath` evaluates a path as `evaluatePath`, but `*` and `//` walk only what the file
  writes, not the copies of constants and defaults. The overrides use it (see "Overrides of values").
- The value of a constant is computed once and kept until a file changes. A constant with an instance or
  a list of instances is evaluated in the place of each use, see "The place of use".
- The result is an `Evaluation`: a value, `notComputable` (only known during the run, or the file is
  not finished) or `invalid` with a message. Nothing throws an error.
- A number keeps its Java kind, `int`, `long` or `real`, so `10 / 2` is the real `5.0`, an `int`
  overflows as in Java and a message names `1.0E-4`.

Where an `integer` is expected, the fraction of a division of integers is cut, so `5 / 2` is 2 there.
The intermediate results are computed as reals and only the value of the whole expression is cut:
`1 / 2 * 4` is 2.0, which is whole, so it is kept, and an `integer` target makes it 2. A run cuts in
the same places (`IntDivisions` of `de.evoal.languages`).

### The place of use

A run creates the instances of a constant again for each use, so `[c, c]` holds two objects, and the
annotations of an instance can ask for what is around the use, e.g. for the chromosome of a mutation with
`path "(..)+[double-chromosome]"`. The checks see the same: `src/interpreter/placed-values.ts` copies the value
of a constant to each reference (`constantInPlace`) and the default of an attribute to each instance that does
not set it (`defaultInPlace`), if they hold instances.

- The container of the copy is that of the reference. So `$container`, and with it `..` and `/` of a path and a
  check that looks for the problem or the module around an instance, leads from the copy to the place of the
  use. A constant in a constant is copied into the copy.
- A reference has the same copy every time, so two paths that reach an instance reach the same node. Two
  references have two copies. A copy is kept until the file of the constant changes.
- In a constant and in the default of an attribute themselves, the place is not known. A path that leaves them
  is not checkable and gives no message. An instance in a default is not checked again in the instances that
  use the default, so what is wrong only there gives no message at all. A path that starts at such an instance
  does reach the default.
- `EvoalDocumentValidator` (`src/document-validator.ts`) reports every message at a node of a copy at the use
  in the checked file: at the reference, with the name of the constant, e.g. "In the constant 'noise':
  'gaussian-mutation' requires path "(..)+[double-chromosome]" to select something, but it selects nothing.",
  or at the type of the instance with the default. A checker reports at the node that is wrong and needs no
  rule for constants.
- `src/checks/constant-use-checks.ts` checks the instances of a constant at each reference: the annotations
  whose paths leave the constant and the rules of `TYPE_CHECKERS`. It finds the instances with such a check once
  for each constant, so many uses stay fast. What is wrong in every place is reported once, in the file of the
  constant.

A checker that needs the value of an attribute asks an evaluator or `Settings` for it. The expression of an
attribute can be a reference to a constant, which `writtenValueOf` follows, e.g. for a `path`.

An override (see "Overrides of values") never targets a copy: its place has to be written in the configuration
file itself, not in a constant, in a DL default or in another file. An override with `:=` at an attribute whose value
is a reference to a constant replaces the reference in this place, the constant stays as it is.

### Types

`src/types/` gives each expression its type (`typeOf`) and compares it with the one that its context
asks for (`expectationOf`): the type of an attribute, a constant, a parameter or an element of an
array, the operand of an operator, the bounds of a loop, the number of samples, the target of a goal
or the condition of a `@MultiVariateConstraint`. A mismatch is reported at the innermost expression,
e.g. "'rate' expects a real, but the value is the string "a"." An `integer` is also a real, and
an instance of a subtype fits its supertype. A call has as many arguments as the function has
parameters. The message of a call with too few names the missing parameters and what they take, e.g.
"'rrse' expects 1 argument, but gets 0. Missing: 'mean' (one of 'reference-mean.assessment',
'reference-mean.training')." Another real that is only known during the run where an `integer` is expected, e.g. a loop
variable over reals as the number of samples, is an information, since a run accepts it if it is
whole. A variable of a loop has the type that all elements of the loop have: plain `data` for
different data and the nearest common supertype for instances. A comparison with `=` or `!=` whose
sides are never equal is a warning. The sides of the comparison of a constraint have the error of
the check of the constraints instead, which asks for numbers (see "Checks").

### Annotations

`AnnotationChecks` (`src/checks/annotation-checks.ts`) checks the value of an attribute in an
instance, the default of an attribute, an argument of a call and, for an annotation on a DL type,
each instance of the type and its subtypes. A violation has the `severity` of the annotation and is
at the value, or at the type of the instance. A wrong entry of a list in an instance is reported at
the entry, at the reference if the entry is part of a constant, or at the type of the instance if it
is part of a default. The instances of a constant are checked at each use (see "The place of use").
An annotation that is wrong itself, e.g. a path with a syntax error, is reported where it is written
and not at its uses. Where the types have an error, in the annotation or in the value, the
annotation is not checked.

`ANNOTATION_CHECKERS` lists the checkers. They are the only checks of the annotations before a run, as
Java checks only the values of a run. Each has a named Java checker, which checks the values of a run
or makes a run reject the annotation where it cannot be checked during the run. An annotation
of a type without a checker gets one hint where it is written, except in a jar: "The language
packages have no check for @X." `ANNOTATIONS_WITHOUT_CHECK` lists the types that have none by design
and get no hint, e.g. `@Literature`, and `@Internal`, which the check of internal types uses.

Annotations that check the data that a path selects:

- `@RequiresScale`, `@RequiresRepresentation`, `@RequiresBoundaries`, `@RequiresProperInterval` and
  `@RequiresOneEntryPerData` select it with `features`. The optional `'applies-to'` limits them, and
  `@FitsRepresentation`, to data with one of the given representations. An empty list is an error.
  Structured data has no representation, so `'applies-to'` always leaves it out.
- `@RequiresProperInterval`: the data has more than one value. Real data with a lower and an upper
  boundary needs a smallest valid value below the largest one, as `lowest()` and `highest()` of
  Java's `FeatureBoundaries.Boundaries` compute them, integer data two whole numbers between its
  boundaries, e.g. "'cma-es' needs data with more than one value, but 'x' has only the value 1.0
  between its boundaries." Enum data needs at least two literals. Data with one boundary or none,
  boolean, string and structured data meet it.
- `@RequiresOneEntryPerData`: the list that `entries` selects has exactly one entry for each of the
  data and no other entry. `data` selects the data of an entry. With `when`, the list is checked only
  if that path selects something. The first wrong entry is reported at the entry, and otherwise all
  missing ones together, e.g. "'moore-neighbourhood' needs an entry in 'step-size' for 'x' and 'y'."
- `@FitsRepresentation`: the `value` of each entry fits its `data`. An integer needs a whole number
  in the range of a Java `int`, a real a number, a boolean `true` or `false`, a string a string and
  an enum one of its literals. Without `entries`, the annotated instance is the entry.
- The last two give no second message: they report nothing if the data or the value of an entry is
  not known, e.g. since its name links to nothing, its type is wrong or the run computes it. The same
  holds if `features` selects nothing, e.g. in the default of a DL type, whose module has no problem.
  Their paths start at an instance, so they are invalid anywhere but on a type.

To add a check for an annotation:

1. Write an `AnnotationChecker` in a file of its own in `src/checks/annotations/`. `annotation` is
   the qualified name of the annotation type. `configure` reads the settings once for each
   annotation, with the defaults of the DL, and returns the check of a value, or
   `invalidAnnotation(message)`. The check returns `satisfied()`, `notCheckable(reason)` or
   `violated(message)`. The message follows the subject and has no full stop, e.g.
   `is 1.3, but must be <= 1.0`. `violated(message, node)` names the place inside the value, e.g. an entry.
2. Add it to `ANNOTATION_CHECKERS` in `src/checks/annotation-checkers.ts`.
3. Add its cases to `test/annotation-checkers.test.ts`: values that satisfy it, values that violate
   it with the message, and values that are only known during the run. The tests read the DL files
   of EvoAl. A test compares the list with the named Java checkers, another one checks that each name
   is a DL type.

A rule for one DL type belongs into the DL if an annotation can express it, e.g. `@Excludes` or a
`@MultiVariateConstraint` with a `message`. Otherwise it is a `TypeChecker` in `src/checks/types/`,
listed in `TYPE_CHECKERS`. A rule for the DL types that extend one DL type, e.g. types that the problem
declares and no configuration instantiates, is a `DefinitionChecker` there, listed in
`DEFINITION_CHECKERS`.

## Export of the models

`@evoal/language/export` translates the syntax trees of a configuration and of the files that it
imports into objects of `@evoal/models` and writes each file as XMI, which plain EMF loads. It is an
entry point of its own and not part of the main one, so that the language server does not contain
TypeMF. A test checks this.

`exportModels` takes a document that is built without errors. The translation
(`src/export/translation.ts`) walks over the features of the metamodel class that has the name of
the syntax tree node, so a new class in an `.ecore` file needs no change. First it creates all
objects of all files with their attributes and contents, then it sets the references, since files
can import each other. A value that the file does not give stays unset and has the default of the
metamodel. A list of attribute values that the metamodel declares unique has each value once, e.g.
the files of `learning from`, while the operators of an expression can repeat. A list of references
can repeat a target. A class, a feature, a literal or a target that does not exist is an error of the
program and stops the export.

`evoal-lang export` writes the models into a folder:

| File | Content |
|---|---|
| `index.json` | the version of the format (`version`) and the files of the configuration (`files`) |
| `0.xmi`, `1.xmi`, … | the model of each file. A reference to another file is an `href`, e.g. `0.xmi#//@types.2` |
| `0.json`, `1.json`, … | the line of each element and the text of each expression in this file |

```json
{
    "version": 1,
    "files": [
        {
            "model": "0.xmi",
            "texts": "0.json",
            "source": "jar:file:/opt/evoal/modules/core.main.jar!/de/evoal/core/math.dl",
            "imports": []
        },
        {
            "model": "1.xmi",
            "texts": "1.json",
            "source": "file:/home/ada/run/search.ol",
            "imports": ["0.xmi"]
        }
    ]
}
```

- Each file comes after the files that it imports, as far as cycles allow, as `ModuleLoaderBase`
  orders them. The configuration is the last one, unless a module of `--module` imports it.
- `source` is an encoded URI that EMF and `java.net.URI` read.
- `imports` has the `model` of each file that the imports name, in their order. A file that two
  imports name is there twice, and a file that imports itself names itself.
- The keys of `0.json` are the URI fragments of EMF, e.g. `"//@types.0/@attributes.1": [12]` for an
  element in line 12 and `"//@constants.0/@value": [3, "(1 + 2) * 3"]` for an expression. The text
  is the one of Java's `ExpressionText`: without comments, with the parentheses, and one space for
  each gap. A section that an MLL file leaves out is an object of its model, but has no key.
- For a configuration that overrides changed, the lines are those of the file
  (`OverrideResult.lineOf`): an element that an override wrote has the line of the place that it
  replaced, and the text of an expression is the one of the override.

### Overrides of values

`@evoal/language` applies overrides of `-Bcore:override` and `evoal-lang --override` to the text of
the configuration file (`src/overrides/`), so that every check sees the result:

- `parseOverride` reads `<path> := <expression>`, `<path> += <expression>` or `<path> -= <filters>`.
  The path is one of the path language with positions.
- `findTarget` finds the one place of the path in the document as it is. The steps before the last
  one walk only what the file writes (`evaluateWrittenPath`). A last name is an attribute or a
  single-valued feature whose value is an expression. The places that the file writes count first,
  an attribute that an instance does not set only if no written place matches, and `:=` then adds
  it. A last type filter selects the instance itself, a last position an element of an array, also
  of the array of `document`. No place or several places are an error at the column of the last
  step, with the reason, e.g. "it is not written in the file", how many values a position of any
  step found, or that the last name is no attribute of the type of the one instance before it. An
  array of steps of a call (`execute([step { … }])`) and its steps are no target: a step of a
  pipeline is no value, but the values inside a step are.
- `applyOverrides` applies the overrides one after the other, each to the result of the ones before
  it. It parses the expression alone with the grammar rule of the place, splices the text
  (`spliceOf`) and puts it into a `TextOverlayFileSystemProvider`, so the file itself stays as it is.
  An override with a problem is skipped, the later ones still apply. It needs a workspace of its
  own, as in `evoal-lang`: it refuses a document that is open in the text documents of the
  workspace, whose text would win over the overlay.
- The caller validates the documents afterwards. `OverrideResult.placeOf` maps a position of the
  changed text back to the file or to the text of an override (`PositionMap`), so a message at an
  overridden value names the override.

## Command-line tool

`evoal-lang` (`language-node/src/cli/`) checks a configuration with every file that it imports, or
exports their models:

```
evoal-lang check [<file>] [<options>]
evoal-lang export [<file>] --output <folder> [<options>]
evoal-lang --help
Options:
  --home <folder>         an installation of EvoAl, whose jars are searched for imported files
  --search-path <folder>  a folder that is searched for imported files, after the current folder
  --jar <file>            a jar that is searched for imported files, after the installation
  --module <name>         a DL module that is checked or exported as well, found as an import finds it
  --override <text>       changes a value of the file before its checks, e.g. "/algorithm/'size-of-population' := 40"
  --override-file <file>  a JSON array of strings, each an override, applied after those of --override
Each option except --home and --override-file can be repeated, the overrides apply in their order.
With --module and without overrides, the file can be left out.
```

- `--override` changes the configuration file only, not the files that it imports, and not the file
  on disk (see "Overrides of values"). `--override-file` reads more overrides from a JSON array of
  strings and applies them after those of `--override` in the order of the file, numbered after
  them. A missing file, invalid JSON and an element that is no string are wrong arguments. A run of
  EvoAl passes its overrides in such a file, so that no override needs quoting for a command line. A message at a place that an override wrote, and every
  problem of an override itself, names the override and its line and column in its text:
  `search.ol (override 1):1:12: error: The path "/algorithm/unknown" selects no place: 'unknown' is
  no attribute of 'particle-swarm-optimisation'.` An override ends without `;`. The messages
  of the file come before those of the overrides. A problem of an override is an error of the
  configuration (exit code 1). `export` writes the overridden models.

- An imported file is searched in the current folder, then in the folders of `--search-path` in
  their order, then in the jars of the installation `--home` (`modules/*.jar` and
  `plugins/*/*.jar`, symbolic links included as in the editor), also if the configuration is outside
  the current folder. The tool reads no environment variable and guesses no installation: without
  `--home`, it searches only the folders. The jars of `--jar` are searched last, in their order,
  e.g. those of a run's module path that are not part of an installation.
- `--module de.evoal.pipeline.base` checks or exports the DL file `de/evoal/pipeline/base.dl` as
  well, found as an import of a file in the current folder finds it: in the current folder, then in
  the folders of `--search-path`, then in the jars of `--home` and `--jar`. A file at its path in the
  current folder or the search path therefore wins over the jar that contains the module, as it does
  for an import of the configuration. The modules come before the configuration in the export. A
  module that is not found is a wrong argument.
- `check` prints the errors and warnings on the standard output, one per line, sorted by file, line
  and column, which count from 1: `search.ol:12:5: error: 'rate' expects a real, but …`. A path in
  the current folder is relative to it. A file in a jar has the path of the jar, `!/` and its path
  in the jar, and only its errors are printed.
- `export` checks first. With an error, it prints the messages and writes nothing. The output folder
  has to be missing or empty, so that no file of an earlier export stays in it.
- The exit code is 0 without errors, 1 with errors in the configuration or an imported file, and 2
  for wrong arguments or a failure of the tool, with a message on the standard error. A file that
  cannot be read, a `--home` without the folder `modules`, a missing folder of `--search-path` and
  an output folder with files in it are wrong arguments, and so is an empty path.
- `--help` prints how the tool is called on the standard output and ends with the exit code 0, whatever
  else the call contains.
- A known limit: a configuration that is given through a symbolic link and is part of an import cycle
  is exported twice, once with the path of the link and once with the path of the file.
- Another known limit: a carriage return (`\r`) in a file name of the lists `learning from` and
  `testing with` of an MLL file becomes a line feed when the exported model is loaded, since TypeMF
  does not escape it in lists. These are the only lists of strings in the metamodels. A carriage
  return in a single value is correct.

In this workspace, `node language-node/out/cli/main.js` starts the tool after `npm run build`.
`npm run bundle` also bundles it with the npm packages it uses into one file,
`language-node/out/language-server/evoal-lang.cjs`, next to the language server. The release
packages of EvoAl contain this file and the Node.js of their platform (`node/`). There
`bin/evoal-lang.sh` starts the tool with this Node.js and the installation as `--home`, e.g.
`evoal-lang.sh check search.ol`. Of two `--home`, the tool uses the last one, so a `--home` of the
arguments wins.

A run of EvoAl calls `evoal-lang export` itself, with the Node.js of the installation, the folders of
`core:search-path` as `--search-path`, the jars of its module path that contain DSL files as `--jar`,
and `--module` for the DL modules that it loads by name. It reads the folder with `ExportedModels` of
core.language, prints the messages of the tool, and stops with exit code 3 if the configuration has
errors (see the READMEs of core.main and core.language).

## Language server

`@evoal/language-node` holds the language server. `npm run bundle` bundles it with the npm packages
it uses into one file, `language-node/out/language-server/main.cjs`, which runs in Node 26 or later:
`node main.cjs --stdio`. Next to it, it bundles `evoal-lang` into `evoal-lang.cjs` (see
"Command-line tool"), and `licenses/` has a file for each npm package of the two files with its
name, version, licence and the texts of its licence and notice files. The CycloneDX SBOM of these
packages is `language-node/out/language-server.cdx.json`. Only `evoal-lang.cjs` contains the export
of the models and with it `@evoal/models`, TypeMF and `@xmldom/xmldom`. The release packages of
EvoAl, and with them the runtime image, contain the two files, their licences and this SBOM
(`sbom.json`) as `language-server/`, and the Node.js of their platform as `node/`, which starts
them. The licence files of the release (`NOTICE`, `sbom.json` and `licenses/`) cover these npm
packages and Node.js as well, and `evoal-credits.sh` lists them.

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
  | `evoal.search-path.folders` | none | The folders of the search path, relative ones resolved against the workspace folder. A leading `~` is the user's home folder as in `evoal.home`, e.g. `~/shared`. White space around a folder is left out. |
  | `evoal.search-path.ignore-root` | off | The workspace folder is not searched. |
  | `evoal.search-path.main-file-directory` | off | The folder of the importing file is searched first. |

  A value of the wrong type counts as not set. A document finds its imports with the settings of the
  workspace folder that contains it, the innermost one if they are nested. A client that cannot
  answer `workspace/configuration` gets the defaults. So does a client that rejects the request or
  does not answer it within 10 seconds (`SETTINGS_TIMEOUT`), and the server writes a warning to the
  client's log.
- It registers the section `evoal` for `workspace/didChangeConfiguration`. When the client reports a
  change of it, or a change without settings, the server asks for the settings again. It builds the
  definition source again only if they differ from the current ones. The server compares them before
  it takes the write lock, so a notification with unchanged settings leaves a running build alone.
  The change that a client sends when the server registers the section, or a change of another
  setting such as `evoal.logging`, builds nothing again. The settings are asked for and compared
  again when the new definition source is built, after the changes before it, so the last settings
  win: a change that is reverted before its turn builds nothing. If the client rejects one of these
  requests or does not answer it within the timeout, the server keeps the current settings and
  writes a warning to the client's log.
- It builds the definition source again when an installation of the settings changes:
  - A jar is added, replaced or deleted in `modules/` or `plugins/<plugin>/`.
  - A plugin folder is added or deleted as a whole, e.g. a link to a built plugin or to one that is
    not built yet, also in the real folder of `plugins/` if `plugins/` is a link. An entry of
    `plugins/` counts if it is a folder or a link, or if it was a plugin folder of the current
    definition source. Other entries, e.g. `plugins/README`, and names that start with `.` build
    nothing again.
  - `modules/`, `plugins/` or `evoal.home` itself is created or deleted, or as a link pointed
    elsewhere, e.g. by `ln -sfn` to a new version.
  - A jar behind a link is rebuilt, e.g. by `mvn package` in the project of a linked plugin: a jar
    at the real path of a jar, `modules/` or a plugin folder, such a folder that is created or
    deleted, or a deleted folder that holds one, e.g. `target/` by `mvn clean`, since the client
    reports only the topmost folder of a deleted tree.
  - A missing target is created: of a link in `plugins/`, in `modules/` or in a plugin folder that
    points to nothing, and of `modules/` and `plugins/` if they do not exist, also if `evoal.home`
    is a link to nothing. A created folder that holds such a target counts, and so does a file below
    one. So a plugin that is built again with `mvn clean package` in a workspace folder is read
    again without a reload of the window, once or a few times during the build, and so is
    `core/evoal/modules` of a link `modules`, with `core` in a workspace folder, while a script
    deletes and builds `core/evoal/` again.
- For these reloads:
  - A change that comes while a reload waits for its turn joins it, and the log names each reason
    once, so that a build that writes many jars does not build the definition source again for each
    of them. The log names a change of the settings if the settings that the reload fetches differ
    from those of the current definition source, also for a reload for a jar that runs first. The
    joining ends when the server asks the client for the settings for the waiting reload. For a
    reload for the settings alone, this is the request that compares them, so a change during that
    request gets a reload of its own and does not wait for the client's answer. Any other reload
    asks for the settings when its turn comes, so a change during that request waits for the
    answer, or its timeout, before its own reload.
  - A change, instead of a creation or a deletion, counts only for a link, since some clients report
    a change of a folder when a file inside it changes.
  - A path counts as the client reports it and as a real path, so a workspace that is reached
    through a link, e.g. `/tmp` on macOS, counts as well, also for a file that the client reports at
    its real path. For a deleted entry, the real path of its folder counts.
  - Link targets are resolved as the system does: name by name, each link on the way is followed, a
    relative one from the real folder of the link, and from the first name that does not exist the
    rest of the path is kept.
  - The client reports these changes if they are in a workspace folder (Langium's watcher `**/*`),
    or if it can watch files outside the workspace (`relativePatternSupport`): then the server
    registers a watcher for `{modules,modules/*.jar,plugins,plugins/*,plugins/*/*.jar}` of each
    installation and one for its name, with glob characters in brackets, in the folder that holds
    it, e.g. `evoal` in `/opt` for `/opt/evoal/.`. A rejected registration is tried again with the
    next definition source. The watchers are registered again, and the old ones removed, at the
    next build of the definition source when the real path of an installation changes, it appears
    or it disappears, for clients that resolve the folder of a watcher once. Clients such as VS Code
    do not watch behind links.
  - Limits: a jar that is rebuilt behind a link outside the workspace, and a link target outside the
    workspace that is deleted and built again, e.g. `core/evoal/modules` with `core` in no workspace
    folder, are read with the next definition source, e.g. after a change of the settings, of
    another jar or a restart of the server. Until then the editor shows the modules of the old jars,
    while a run reads the new ones.
- A new definition source replaces the old one in the same services: the list of the jars and their
  tables of contents are read again, the documents that imports created are read again unless they
  are open, and every document whose imports name other files is linked and checked again.
- At the start, it reads the DSL files of each workspace folder and its subfolders, as Langium does,
  without files and folders whose names start with `.` and without the folders `node_modules` and
  `out`. For symbolic links:
  - A link to a DSL file or a folder is followed only if its target, by its real path, lies outside
    every workspace folder, and its files keep the paths of the link. A link into a workspace folder
    is not followed, since the files there are read under their own paths, so a target in
    `node_modules` is not read at all.
  - A link whose target is a folder on the path to the link or above one, e.g. `sub/up -> ..`, or
    holds a workspace folder, is not followed, so the walk ends.
  - Each link reads its target again: two links to the same folder outside the workspace, or a chain
    of links, read its files once for each path.
  - A link out of the workspace is read like a folder, so a link to an installation or to a large
    tree does not belong in a workspace folder: e.g. the DL files of an installation would be read
    as documents next to the modules of its jars. The installation is set with `evoal.home`.
  - The same rules apply to a folder or a link that is created while the server runs. A file or a
    folder that the client reports below a link that the walk does not follow, or outside every
    workspace folder, e.g. in `plugins/` of an installation, is not read.
  - A link that points to nothing, a cyclic link and a link that cannot be read are left out.
  - A change behind a link is seen only if the client reports it, which VS Code's watcher does not.
    Otherwise the server reads the file again when it is opened or when the window is reloaded.
- Langium reads a document that is not open through the file system provider, also a file in a jar
  (`evoal-jar`), e.g. when it has to be read again. A file in a jar can only be read asynchronously.
- Completion proposes only names that link where they are written: no short name that two imports
  share or that a name of the module hides, and after `instance` only structured data. It writes a
  name with the quotes it needs: a part of a qualified name that is a keyword or no identifier is
  quoted (e.g. `test.'data'.s`), and after an opening quote the whole name goes into the quotes.
- A code action adds the `'memory-model'` writer to the run of an OL module (`EvoalCodeActionProvider` of
  `language/src/code-actions.ts`), since EvoAl Workbench shows a run only if the run writes its memory
  model. Its kind is `refactor.rewrite.evoal.memory-model` (`ADD_MEMORY_MODEL_KIND`), so a client can ask
  for it alone, and its title "Add the 'memory-model' writer". The server announces the kind in its
  capabilities, `codeActionProvider: { codeActionKinds: ['refactor.rewrite.evoal.memory-model'] }`
  (`CODE_ACTION_KINDS`, `EvoalLspLanguageServer`), so that a client tells a server without the action
  from a run that has the writer already. There are no quick fixes. It is offered only in a module with an
  algorithm, if no list of the run has the writer, also not as a constant or a subtype, and if every
  entry of both lists is known (`writersOfRun`, see "Checks"). The short name `'memory-model'` has to
  link to the type of `de.evoal.optimisation.core` in the module, since the action adds no import. A
  request that the editor sends by itself (the light bulb) gets it on the lines of a list of the run in
  the file, or, if the file has none, on the first lines of the algorithm and of its problem in the
  file. A request of the user (Ctrl+.) gets it anywhere in both. The action appends the writer to the
  list under the range, or else to the list of the problem in the file, or else to that of the
  algorithm: `, 'memory-model' {}` on a list on one line, the entry on a new line with the indentation
  of the last entry on a list over several lines. The new line follows the comments on the line of the
  last entry, also a block comment that ends on a later line, so that the entry is never inside a
  comment. An empty list over several lines gets the entry on a line of its own, one level deeper than
  the `]`. Without a
  list, it adds `document := ['memory-model' {}];` on a new line before the closing brace of the
  problem in the file, or else of the algorithm. It shares the splices with `+=` of an override
  (`language/src/overrides/splice.ts`), so a run never gets a second list or a second writer. Files in
  jars, files with syntax errors and requests whose `only` excludes the kind get no action.
- Rename is off, since it does not handle qualified names yet.

The server does not handle changes of the workspace folders (`workspace/didChangeWorkspaceFolders`),
as Langium 4.5.0 does not. The watcher of the installations reports each changed jar, so that copying
an installation builds the definition source again several times.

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
`src/evoal/models/de.evoal.languages/model/`, writes `src/generated/<model>/` with the template
set `typescript`, and names the folders of the other nine models by their nsURI in
`package-imports`. TypeMF writes no file that exports a model, so the script writes
`src/generated/<model>/index.ts`, which exports every generated file of the model. It stops at the
first model that TypeMF does not generate, after TypeMF's message, with its exit code.

The Java code of the models is generated from the same `.ecore` files, but it is committed
(`src/evoal/models/de.evoal.languages/src-gen/`). After a change of an `.ecore` file, generate
it again and commit it with the change, as the Maven build fails if the two differ. From the root of
the repository:

```sh
mvn -f src/evoal/pom.xml -pl models/de.evoal.models.codegen -P regenerate process-classes
```

`@typemf/core` and `@typemf/generator` have the exact version 0.13.0 from npmjs.org, which generates
all ten models on each build: `.ecore` files that refer to each other (definitions and expressions),
supertypes from another package, and a data type as a narrower return type
(`RealLiteral.getValue(): EDoubleObject` overrides `NumberLiteral.getValue(): Number`, both return a
`number`).
`@evoal/language` uses `@typemf/core` and `@typemf/xmi` in the same version for the export. An
update of TypeMF changes all of them together. The package is published with the other two (see
"Publishing").

`models/test/models.test.ts` checks that every model starts (`eINSTANCE`), that a reference has the
class of another model as its type (`Instance.definition` of expressions is `ClassDefinition` of
definitions, `ConstantDefinition.value` of definitions is `Expression` of expressions), and that an
object contained by an object of another model has it as its container.

The 14 operations with a Java body in the `.ecore` files (the GenModel's `body`) have a TypeScript
body next to it, in an annotation with the source `https://typemf.dev/generator` and the key
`body`, and the data type `Number` of expressions has the TypeScript type `number` (key `type`). A
change of a Java body needs the same change of the TypeScript body. The bodies use the generated
API (`EList.find`, the enums).

`IntegerLiteral.getValue` and `RealLiteral.getValue` scale exactly, as Java's `BigDecimal`: the SI
prefix shifts the exponent of the decimal text of the literal, and `Number()` rounds once, so
`100.0µ` is `1.0E-4` and not `9.999999999999999E-5`. In TypeScript, both return a `number`, and both
throw an error that names the literal if its SI prefix is unknown or its value is not finite. The
Java body of `RealLiteral.getValue` returns an infinite value instead if only the scaling leaves the
range of `double`, e.g. for `1.0E300Q`. Only a model built in code can have such a literal, since
`evoal-lang` rejects it in a file.

TypeMF falls back to the Java body, which does not compile, and writes the Java class of a data
type without a `type`. `models/test/typemf-annotations.test.ts` fails when an operation has a
Java body but no TypeScript body, or a data type has a Java class that TypeMF does not map but no
TypeScript type. It reads the `.ecore` files with fast-xml-parser and does not import the generated
code, so it also runs without a build: `npx vitest run --dir models/test typemf-annotations`.
`models/test/operations.test.ts` tests each of the 14 operations with the values of its Java body,
except where only the TypeScript body throws an error (see above).

The `.ecore` files use a feature of TypeMF that its README does not describe yet: the detail
`dispatch` of an overloaded operation, the condition on the parameters under which its body runs
(`Instance.findAttribute` by a name or by an `AttributeDefinition`).
`typemf-annotations.test.ts` fails when one of the overloads has no TypeScript body, and
`operations.test.ts` calls both of them through the generated code.

### The memory model

The subpath `@evoal/models/memory-model` (`models/src/memory-model/index.ts`, the entry `./memory-model`
of `exports` in `models/package.json`) holds the types of the memory model files, the schemas and the
names of the format. It imports nothing from TypeMF or the language models, so a bundle that imports
only the subpath contains neither: the root entry point would register all models with TypeMF, whose
package declares side effects. The `exports` map also keeps a consumer from importing other files of
the package, e.g. `@evoal/models/out/...`.

`npm run generate` writes `models/src/generated/memory-model/` after the language models
(`models/scripts/memory-model.ts`), from the four JSON schemas in
`src/evoal/plugins/de.evoal.optimisation.api/src/main/resources/de/evoal/optimisation/schemas/memory-model/`,
the only source of the format. Git ignores the folder, as the other generated code, so the types follow
the schemas of the same commit:

- `types.ts`: the interfaces `ExecutionInformation`, `Iteration` and `ExecutionFinished` and a named
  type per `$defs` entry and per object schema, with the descriptions as TSDoc. A type is named after
  the `title` of its schema in UpperCamelCase, e.g. `Fitness component definition` gives
  `FitnessComponentDefinition`, or after the name of its `$defs` entry if the schema has no title. Every
  object schema has a title. A type name that is not an identifier, that `format.ts` exports or that
  two types have stops the generation. Required properties are required, the others optional. The
  rules of `if`, `then`, `else` and `dependentRequired`, e.g. the target goal that needs `target` and
  `distance`, give no types: their properties are optional and their TSDoc states the rule. A rule
  that names only properties that its object does not declare stops the generation. The properties are
  not `readonly`.
- `schemas.ts`: `SCHEMAS`, the four schemas as `const` objects, and `FORMAT_VERSION`, the constant of
  `$defs/formatVersion` of the common schema.
- `index.ts`, which exports both.

The generator resolves a `$ref` only to the four schemas, by their `$id`, never over the network:
evoal.de does not serve the schemas at their `$id`. It leaves out keywords that only validate or
annotate, e.g. `pattern`, `minimum`, `propertyNames` or an unknown keyword. A keyword that it cannot
type, e.g. `patternProperties`, a `$ref` to another schema or `allOf` with other schemas than rules,
stops `npm run build` with the keyword and the place, e.g.
`common.schema.json#/$defs/values`. Such a failure also stops the build of `evoal-lang`, and with it
the Java tests. `json-schema-to-typescript` was tried instead of an own generator and failed on these
schemas: it overflows the stack on the recursion of `value` and `modelObject`, declares the common
types once per `$ref` with a description (`Configuration1` to `Configuration4`), and names no `$defs`
entry without a title.

The names of the format that the schemas do not hold are hand-written in
`models/src/memory-model/format.ts`, with the names of their Java constants: `FOLDER_NAME`,
`EXECUTION_INFORMATION`, `EXECUTION_FINISHED` and `iterationFile` of `MemoryModelFormat`,
`INCOMPLETE_FOLDER` of `MemoryModelFolder`, `REPETITION` and `TARGET` of `RunFolders`,
`relativeFolder` of `EvaluationPosition`, `ITERATIONS_BUDGET` (`IterationBudgetReporting.METRIC_NAME`),
`evaluationBudgetMetric` of `EvaluationCount`, `evaluationCounterMetric` of `EvaluationSource`, and
`RUN_START`, `ITERATION_END` and `RUN_END` of `RunTimes`.

`models/test/memory-model.test.ts` checks that `FORMAT_VERSION` and `SCHEMAS` equal the schema files,
that every object schema has a title, that every `$defs` entry has a type and every object schema an
interface with its properties, optional unless required (with the TypeScript compiler API, without
importing the generated code), that the generator leaves out unknown keywords, resolves schemas of an
unreachable host, escapes control characters in literals, writes a TSDoc line per line of a description
and stops on a keyword it cannot type, on a `$ref` to another schema, on a rule of undeclared
properties, on a type name that is not an identifier, that `format.ts` exports or that two types have,
that the names of `format.ts` equal the strings of the Java sources, that a bundle of
a file that imports only the subpath contains no TypeMF, and that the example of `models/README.md`
equals `models/test/fixtures/memory-model/reading-example.ts`. The fixtures in that folder are files
of the regression references written with `satisfies`, which `npm run lint` compiles: both versions
(final and with steps), model objects and texts, influence relationships, the time and plan metrics
(the references store every time as 0), the evaluation setup and an interrupted iteration. Each
fixture names the reference file that it copies, and the test compares the two, so a changed
reference fails it. `MemoryModelSchemasTest` of `de.evoal.optimisation.api` checks on the Java side
that the schema version is `MemoryModelFormat.VERSION`.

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

The build needs Node 26. From this folder:

```bash
npm ci            # install the packages of package-lock.json
npm run build     # generate and compile
npm run lint      # type check and ESLint
npm test          # Vitest
npm run bundle    # browser bundles of @evoal/language and @evoal/models, the language server and evoal-lang
npm run check-packages  # pack the packages, install them into an empty project and use them there
```

The tests parse every DSL file of the repository (`git ls-files`) and expect no syntax error, except
in the five files of `de.evoal.core.junit` with syntax errors on purpose (`dsl/syntax/syntax.*`).
They also check texts that the languages reject, the structure and the values of expressions as the
Java tests do, and each rule of the names with names that link and names that do not.

The tests of the export (`language/test/export.test.ts`) load the XMI again with TypeMF and compare
the objects with the expected ones and with those before the export, for each kind of expression,
the scales, the SI prefixes, references to other files, the order of the files, and the lines and
texts. `language-node/test/core-files.test.ts` does the same comparison for every DSL file of the
repository that parses and links, also for files with errors of the checks. It also checks that each
feature of each loaded model has as many values as the bounds of the metamodels allow, e.g. that a
required feature is set. No Langium check does this, since the grammars give each required feature a
value, and a `boolean`, a number or an enum that a file leaves out has its default, as in Java. Only
`search.ol` of the example `correlation-estimation` is not exported, since it imports a file that the
example generates. `language-node/test/evoal-lang.test.ts` starts the built tool (`out/cli/main.js`) in a
process of its own, so it needs `npm run build` after a change. It also bundles the tool into a
temporary folder, as the release has it, and checks a configuration with and one without errors.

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
(`language-node/test/errors-on-purpose.ts`, with their messages). Every other test configuration
is complete and declares the module of its file, since the Java tests read only files that
`evoal-lang` accepts. Other tests cover the search path, the jars and their URIs, each check
with a wrong file, the completion, the code action that adds the `'memory-model'` writer (its places,
its edits, whose results build without diagnostics, and the files and runs without it), and the
replacement of the definition source. The test of the language server bundles it into a temporary
folder and starts it for each test, with a workspace folder and an installation of its own, so that
the tests do not depend on each other's order. It checks with the files that esbuild bundles that
only `evoal-lang.cjs` contains the export of the models. As a client, it checks the version, the
kinds of the code actions, the settings, the registrations, the diagnostics, a change of the
settings, a change that leaves them as they are, a change that is reverted before its turn, changes
that join a waiting reload, a change that does not wait for the comparison of the settings for
another one, a change of the settings that a reload for a jar fetches first and names in its log, a
relative `evoal.home`, a replaced jar, a rejected registration of the jar watcher, watchers that are
registered again for an installation that is pointed elsewhere or appears and not for another
reload, the problems of an installation that are logged once, and a plugin link that is deleted from
the real folder of a linked `plugins/`. They also check that a notification of unchanged settings
during the first build leaves the workspace built, that a reverted change finishes the build that
its reload cancelled, and that a rejected request for the settings after the start keeps the current
ones. Only the test of a client that does not answer the request for the settings at the start runs
the server in the process of the test, with a short timeout. The tests of reloads that wait for an
answer of the client hold that answer and release it, so that they do not depend on a timeout. The
tests of the document builder check that a build that is cancelled after a document found other
files links the document again in the next build. The tests of the licence check cover an accepted
id, an expression, a missing licence, a licence object, a name and an id without a text.

The tests in `test/` of this folder cover the publishing (`scripts/packages.ts`): the version and
the dist-tag of a pipeline, the copies of the packages with their versions and the licence, the
order of the packages, the check of the packed copies (complete copies, a copy without `syntaxes/`,
`out/index.d.ts` or `out/`, one with the bundled language server or with the browser bundle of
`@evoal/models`), a retry that publishes only what the registry does not hold, a version found in
another registry, the wait for the dist-tag `ci` of the published packages, and the dist-tag
`develop`, which never moves back to an older pipeline, with the output of `npm dist-tag ls`,
failures of npm and a `develop` that names a release. `npm run check-packages` copies the three
packages into a temporary folder with the version `<version>-check.0`, as `scripts/publish.ts` does,
packs the copies and fails if a package contains a browser bundle or the bundled language server, or
if it lacks its `README.md`, the licence, `main`, `types`, a target of `exports` or `bin`, or a path
that `files` of its `package.json` names, as `scripts/publish.ts` checks before publishing. It
installs the archives into an empty project, checks that each `package.json` names the folder of its
package in the GitHub mirror as its repository, that the packages depend on each other in this exact
version and that every source map contains its sources, imports the packages there and exports a
module with the installed `evoal-lang`. It checks that `@evoal/models` exports the namespaces of the
ten models, that `@evoal/models/memory-model` exports `FORMAT_VERSION`, the four schemas and every name
of `models/src/memory-model/format.ts` with its value, and that an object of definitions contains an object of expressions, as the test of
`@evoal/models` does. It needs `npm run bundle` before, so that the left-out files exist. Neither
script changes the files of the workspace.

`@evoal/language` and `@evoal/models` work in a browser: ESLint forbids imports of Node and VS
Code in `language/src` and `models/src`, and the bundle fails if a package imports them. ESLint
leaves out the generated code, so for it only the bundle checks this. Of `@evoal/language-node`,
only the language server and `evoal-lang` are bundled.

CI runs these steps in the job `languages-ts:build` of the branch and merge request pipelines that
change `src/languages-ts`, the `.ecore` files of `de.evoal.languages`, the JSON schemas of the memory
model in `de.evoal.optimisation.api`, from which `@evoal/models` generates its types, the eight Java
sources whose names `models/src/memory-model/format.ts` repeats (`MemoryModelFormat`,
`MemoryModelFolder`, `RunFolders`, `EvaluationPosition`, `EvaluationCount`, `EvaluationSource`,
`IterationBudgetReporting` and `RunTimes`), the DSL files of
`src/evoal` (`src/evoal/**/*.{dl,ddl,ol,generator,mll}`), the exported models of its tests
(`src/evoal/**/exported/`) or the script that writes them (`ci/export-test-models.sh`), the licence
texts of core.main, against which the bundle checks the licences of the npm packages, or
`.gitlab-ci.yml`. There it also runs `npm run check-packages`. In every other branch and merge request
pipeline, the job builds and bundles without lint and tests (`LANGUAGES_TS_TESTS=false`), since the
unit tests of `src/evoal` read their DSL files through the bundled `evoal-lang` and the regressions
run on a release with it. On `develop`, `release` and tags, it also leaves out lint and tests, since
the merge request tested the same tree. The job sets
`EVOAL_SERVER_VERSION` to the Maven version of the pipeline. Its artifacts are the built packages
(`language/out`, `language/syntaxes`, `language-node/out` and `models/out`), with the language
server and its SBOM:

- `languages-ts:publish` publishes the packages (see "Publishing").

- `evoal:unit`, `evoal:regressions` and `evoal:release-check` run the unit tests of `src/evoal` with
  `evoal-lang` and the Node.js of `ci/download-node.sh` (`EVOAL_LANG_HOME`, `.evoal-lang-home` in
  `.gitlab-ci.yml`), and the last two also run the regressions on a release that contains both.

- `evoal:release` downloads the Node.js of the packages (`ci/download-node.sh`, see
  `ci/node/README.md`) and runs `ci/create-release.sh --with-language-server`, which copies the
  server, `evoal-lang` and their SBOM into the release as `language-server/` and the licence and the
  SBOM of Node.js as `node/`, and fails without them. `ReleaseFiles` of core.main
  (`evoal-credits.sh release-files`) then adds the npm packages and Node.js to the licence files of
  the release. `ci/create-and-upload-release.sh` adds the executable of Node.js of each platform
  and checks an example with `evoal-lang.sh` of the package of the machine's own platform
  (`linux-x86_64` in the job). The Maven build of the
  regressions runs the script with `--with-node`, so its release contains the server, `evoal-lang` and
  the Node.js of the job. On `develop`, right after the Maven deploy, `ci/upload-evoal-lang.sh` zips
  `language-server/` with its SBOM, the licence of EvoAl and `evoal-develop.txt` (commit, Maven
  version and pipeline) and uploads the zip to the generic package registry of core as
  `evoal-develop/develop/evoal-lang.zip`, where the integration tests of `evoal-benchmark-suites`
  take `evoal-lang` for the snapshot of `develop`. A rename of `language-node/out/language-server`
  or of `evoal-lang.cjs` breaks them.
- `evoal:package-smoke-test` checks that the language server of the package `linux-x86_64`
  answers an `initialize` request, and checks a configuration and a copy with a mistake and exports
  the models with `evoal-lang.sh`.
- `evoal:package-smoke-test:arm64` checks the package `linux-arm64` on the amd64 runner: its
  Node.js runs with the user-mode emulation of QEMU (`qemu-aarch64` with the arm64 libraries of
  Ubuntu), the language server answers an `initialize` request, and `evoal-lang.cjs` checks a
  configuration and a copy with a mistake.
- `evoal:dependency-scanning` turns the SBOM into `src/languages-ts/gl-sbom-evoal.cdx.json`
  (`ci/create-sbom-reports.sh`), with `package-lock.json` as input file. The job fails without
  the SBOM, in a merge request as on `develop`.

Without a local Node, the same steps run in Docker as the current user:

```bash
docker run --rm --user "$(id -u):$(id -g)" -e HOME=/tmp \
  -v "$PWD/../..":/repo -w /repo/src/languages-ts node:26-bookworm \
  sh -c 'npm ci && npm run build && npm run lint && npm test && npm run bundle && npm run check-packages'
```

## Publishing

The CI job `languages-ts:publish` publishes `@evoal/models`, `@evoal/language` and
`@evoal/language-node` to the npm registry of core
(`https://gitlab.informatik.uni-bremen.de/api/v4/projects/30380/packages/npm/`):

| Pipeline | Version | Dist-tag |
|---|---|---|
| Push to `develop` that changes `src/languages-ts`, the `.ecore` files of `de.evoal.languages`, the JSON schemas of the memory model (`de/evoal/optimisation/schemas/memory-model` of `de.evoal.optimisation.api`) or the eight Java sources whose names `models/src/memory-model/format.ts` repeats | `2027.4.0-dev.<n>`: the release version of the Maven version (`2027.4.0` of `2027.4.0-rc1-SNAPSHOT`) and the number of the pipeline in the project (`CI_PIPELINE_IID`) | `ci`, then `develop` moves to it unless it names a newer pipeline |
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
and the dependencies of the packages on each other to the same exact version, so that they always
come from the same pipeline: `@evoal/language` depends on `@evoal/models`, and
`@evoal/language-node` on `@evoal/language`. Before it publishes anything, also in a dry run, it
packs the copies with `npm pack --dry-run` and fails if a copy lacks its `README.md`, the licence,
`main`, `types`, a target of `exports` or `bin`, or a path that `files` of its `package.json` names
(a folder such as `syntaxes/` has to contribute a file), or if it contains a browser bundle or the
bundled language server: a published version is permanent, so a build whose artifacts went missing
must not publish it. The files of the workspace stay unchanged: the committed version stays that of
the next release, and the package lock is not changed. It publishes `@evoal/models`,
`@evoal/language` and `@evoal/language-node` in this order and skips a package whose version the
registry holds already (`npm view`), so that a retry of the job publishes only what is missing. A
version counts as held only if its archive lies in the registry of core: GitLab forwards requests
for packages that it does not know to npmjs.org, where EvoAl holds the scope `@evoal` (the npm
organisation `evoal`). A version found in another registry, e.g. one published there by hand, still
fails the job.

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
language server and `evoal-lang` (`out/language-server/`) and their SBOM, which bundle other npm
packages: the release packages of EvoAl ship them with the licences of these packages. The language server in
`@evoal/language-node` reports the Maven version of the pipeline that built it, e.g.
`2027.4.0-rc1-SNAPSHOT` for `2027.4.0-dev.<n>`.

### Installing

The registry is public, so installing needs no token. A project names the registry of the scope
`@evoal` in its `.npmrc`:

```ini
@evoal:registry=https://gitlab.informatik.uni-bremen.de/api/v4/projects/30380/packages/npm/
```

Then `npm install @evoal/language-node` installs the latest release with the other two packages of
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
