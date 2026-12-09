# @evoal/language

EvoAl's languages for [Langium](https://langium.org): the grammars of DL, DDL, OL, generator and MLL,
the linking of their names, their checks and the completion, with the TypeScript types of their
syntax trees and the TextMate grammars in `syntaxes/`. The package imports neither Node nor VS Code,
so it also runs in a browser. `createEvoalServices` creates the services for a program,
`createEvoalLspServices` those for a language server. The files of imported modules come from a
`DefinitionSource`: `@evoal/language-node` provides one that searches folders and the jars of an
EvoAl installation in Node.

## Installing

The packages are published to the npm registry of EvoAl's GitLab project. The registry is public,
so installing needs no token. A project names the registry of the scope `@evoal` in its `.npmrc`:

```ini
@evoal:registry=https://gitlab.informatik.uni-bremen.de/api/v4/projects/30380/packages/npm/
```

Then `npm install @evoal/language` installs the latest release, and
`npm install @evoal/language@develop` the latest build of `develop`. Until the first release,
2027.4.0, install with `@develop`.

## More

- [Documentation](https://github.com/EvoAlOSS/evoal-core/tree/develop/src/languages-ts) of the
  packages: the grammars, the names and imports, the checks, the language server and the publishing.
- [Issues](https://github.com/EvoAlOSS/evoal-core/issues) for bugs, questions and ideas.

## Licence

Apache License 2.0, see `LICENSE`.
