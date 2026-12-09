# EvoAl's languages for Langium

This npm workspace holds the Langium language packages of EvoAl. Xtext stays the parser of the
runtime, the packages serve the editor and the checks.

- `@evoal/language` (folder `language/`): the grammars of DL, DDL, OL, generator and MLL, and the
  linking of their names. It imports neither Node nor VS Code.
- `@evoal/language-node` (folder `language-node/`): the files of imported modules from folders and
  from the jars of an installation. It runs in Node.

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
  structured data. Neither finds a type of a DL. The grammars say base data for `data '…'` until
  #408 changes them in Xtext and Langium, so the scope provider makes the difference.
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
the output of a run.

The table of contents of a jar is read once, to know the paths of its DL, DDL and OL files. A file in
it is read only when its text is needed: each read opens the jar again and finds the entry, so that
no jar stays open. A missing, unreadable or corrupt jar holds no files.

The settings `evoal.search-path.folders`, `evoal.search-path.ignore-root` and
`evoal.search-path.main-file-directory` are decided in #392. The language server reads them from the
third merge request of #392 on. Until then, the VS Code extension has only the array
`evoal.search-path`.

### Files in jars

A file in a jar has a URI with the scheme `evoal-jar`. Its path is the path of the jar's file URI
(forward slashes and a leading slash, also on Windows), then `!` and the entry, e.g.
`evoal-jar:/opt/evoal/modules/core.jar!de/evoal/core/math.dl`. `jarEntryUri` builds such a URI,
`jarEntryOf` reads the jar and the entry back. The language server sends the encoded form of the URI,
in which `!` is `%21`, e.g. `evoal-jar:/opt/evoal/modules/core.jar%21de/evoal/core/math.dl`. A client
has to read it with `jarEntryOf` after `URI.parse`, or decode it, before it splits it at the `!`.

## Build and test

The build needs Node 24. From this folder:

```bash
npm ci            # install the packages of package-lock.json
npm run build     # generate and compile
npm run lint      # type check and ESLint
npm test          # Vitest
npm run bundle    # bundle @evoal/language for the browser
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
Other tests cover the search path, the jars and their URIs.

`@evoal/language` works in a browser: ESLint forbids imports of Node and VS Code in
`language/src`, and the bundle fails if the package imports them. `@evoal/language-node` is not
bundled.

CI runs these steps in the job `languages-ts:build` of the branch and merge request pipelines that
change `src/languages-ts`, the `.ecore` files of `de.evoal.languages.models`, the DSL files of
`src/evoal` (`src/evoal/**/*.{dl,ddl,ol,generator,mll}`) or `.gitlab-ci.yml`.

Without a local Node, the same steps run in Docker as the current user:

```bash
docker run --rm --user "$(id -u):$(id -g)" -e HOME=/tmp \
  -v "$PWD/../..":/repo -w /repo/src/languages-ts node:24-bookworm \
  sh -c 'npm ci && npm run build && npm run lint && npm test && npm run bundle'
```
