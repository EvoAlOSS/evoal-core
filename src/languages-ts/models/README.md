# @evoal/models

The classes of EvoAl's language models for [TypeMF](https://www.npmjs.com/package/@typemf/core), the
TypeScript counterpart of the EMF classes that EvoAl's Java code uses: base, definitions,
expressions, types, DL, DDL, OL, execution, generator and MLL. TypeMF generates them from the
`.ecore` files of `de.evoal.languages.models`. Each model is a namespace of its own, e.g.
`definitions.DefinitionsPackageImpl.eINSTANCE` or `expressions.ExpressionsPackageImpl`. The package
imports neither Node nor VS Code, so it also runs in a browser, and depends on neither
`@evoal/language` nor `@evoal/language-node`. `@evoal/language` uses it to export the models of a
configuration as XMI.

## Installing

The package is published with `@evoal/language` and `@evoal/language-node`, in the same version, to
the npm registry of EvoAl's GitLab project. The registry is public, so installing needs no token. A
project names the registry of the scope `@evoal` in its `.npmrc`:

```ini
@evoal:registry=https://gitlab.informatik.uni-bremen.de/api/v4/projects/30380/packages/npm/
```

Then `npm install @evoal/models` installs the latest release, and `npm install @evoal/models@develop`
the latest build of `develop`. Until the first release, 2027.4.0, install with `@develop`.

## More

- [Documentation](https://github.com/EvoAlOSS/evoal-core/tree/develop/src/languages-ts) of the
  packages: the grammars, the names and imports, the checks, the models, the language server and
  the publishing.
- [Issues](https://github.com/EvoAlOSS/evoal-core/issues) for bugs, questions and ideas.

## Licence

Apache License 2.0, see `LICENSE`.
