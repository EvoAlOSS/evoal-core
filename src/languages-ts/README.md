# EvoAl's languages for Langium

This npm workspace holds the Langium language packages of EvoAl. Xtext stays the parser of the
runtime, the packages serve the editor and the checks.

| Package | Folder | Contents |
|---|---|---|
| `@evoal/language` | `language/` | The grammars of DL, DDL, OL, generator and MLL. It imports neither Node nor VS Code. |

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
They also check texts that Xtext rejects.

`@evoal/language` works in a browser: ESLint forbids imports of Node and VS Code in
`language/src`, and the bundle fails if the package imports them.

CI runs these steps in the job `languages-ts:build` of the branch and merge request pipelines that
change `src/languages-ts`, the `.ecore` files of `de.evoal.languages.models` or `.gitlab-ci.yml`.

Without a local Node, the same steps run in Docker as the current user:

```bash
docker run --rm --user "$(id -u):$(id -g)" -e HOME=/tmp \
  -v "$PWD/../..":/repo -w /repo/src/languages-ts node:24-bookworm \
  sh -c 'npm ci && npm run build && npm run lint && npm test && npm run bundle'
```
