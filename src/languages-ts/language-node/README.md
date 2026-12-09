# @evoal/language-node

EvoAl's languages for [Langium](https://langium.org) in Node, on top of `@evoal/language`: the search
path of imported modules in folders and in the jars of an EvoAl installation
(`createDefinitionSource`, `createWorkspaceDefinitionSource`, `FolderSource` and `JarSource`), the
URIs of files in jars (`evoal-jar`) and a file system provider that reads them, the editor settings
of the search path, and the language server as a library (`startEvoalLanguageServer` and
`createEvoalLanguageServices`). The bundled language server is not part of the package: the release
packages of EvoAl contain it.

## Installing

The packages are published to the npm registry of EvoAl's GitLab project. The registry is public,
so installing needs no token. A project names the registry of the scope `@evoal` in its `.npmrc`:

```ini
@evoal:registry=https://gitlab.informatik.uni-bremen.de/api/v4/projects/30380/packages/npm/
```

Then `npm install @evoal/language-node` installs the latest release with the `@evoal/language` of
the same version, and `npm install @evoal/language-node@develop` the latest build of `develop`.
Until the first release, 2027.4.0, install with `@develop`.

## More

- [Documentation](https://github.com/EvoAlOSS/evoal-core/tree/develop/src/languages-ts) of the
  packages: the grammars, the names and imports, the search path, the checks, the language server
  and the publishing.
- [Issues](https://github.com/EvoAlOSS/evoal-core/issues) for bugs, questions and ideas.

## Licence

Apache License 2.0, see `LICENSE`.
