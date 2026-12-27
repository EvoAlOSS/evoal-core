# @evoal/language-node

EvoAl's languages for [Langium](https://langium.org) in Node, on top of `@evoal/language`: the
search path of imported modules in folders and in the jars of an EvoAl installation
(`createDefinitionSource`, `createWorkspaceDefinitionSource`, `FolderSource` and `JarSource`), the
URIs of files in jars (`evoal-jar`) and a file system provider that reads them, the editor settings
of the search path, the command-line tool `evoal-lang`, and the language server as a library
(`startEvoalLanguageServer` and `createEvoalLanguageServices`). The bundled language server is not
part of the package: the release packages of EvoAl contain it.

## Installing

The packages are published to the npm registry of EvoAl's GitLab project. The registry is public,
so installing needs no token. A project names the registry of the scope `@evoal` in its `.npmrc`:

```ini
@evoal:registry=https://gitlab.informatik.uni-bremen.de/api/v4/projects/30380/packages/npm/
```

Then `npm install @evoal/language-node` installs the latest release with the packages of EvoAl that
it needs in the same version, and `npm install @evoal/language-node@develop` the latest build of
`develop`. Until the first release, 2027.4.0, install with `@develop`.

## Checking a configuration

`evoal-lang` checks a configuration with every file that it imports. In a project with the `.npmrc`
above, start it in the folder of the configuration:

```bash
npx @evoal/language-node@develop check search.ol --home ~/evoal
```

`--home` names an installation of EvoAl, whose jars hold the modules such as `de.evoal.core.math`.
`--search-path` names one more folder with imported files and can be given several times. The
current folder is always searched first. The tool prints one line for each error and warning:

```
search.ol:12:5: error: 'rate' expects a real, but the value is the string "a".
```

The exit code is 0 without errors, 1 with errors and 2 for wrong arguments or a failure of the tool
itself. `evoal-lang --help` prints all options.

`--override` checks the configuration with a changed value, as `-Bcore:override` of a run does, and
leaves the file as it is. It can be given several times:

```bash
npx @evoal/language-node@develop check search.ol --home ~/evoal \
    --override "/algorithm/'size-of-population' := 40"
```

`--override-file <file>` reads more overrides from a JSON array of strings, e.g.
`["/algorithm/'size-of-population' := 40"]`, and applies them after those of `--override` in the
order of the file. A program that starts the tool, as EvoAl does for a run, passes its overrides so
and needs no quoting for the command line of its platform.

`evoal-lang export search.ol --output models --home ~/evoal` also writes the models of the
configuration as XMI into the folder `models`, which must be missing or empty. The documentation
below describes the files of this folder.

## More

- [Documentation](https://github.com/EvoAlOSS/evoal-core/tree/develop/src/languages-ts) of the
  packages: the grammars, the names and imports, the search path, the checks, the export, the
  command-line tool, the language server and the publishing.
- [Issues](https://github.com/EvoAlOSS/evoal-core/issues) for bugs, questions and ideas.

## Licence

Apache License 2.0, see `LICENSE`.
