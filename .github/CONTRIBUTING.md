# Contributing

Thank you for your interest in EvoAl. This repository on GitHub is a public mirror: the development
takes place in the [GitLab project](https://gitlab.informatik.uni-bremen.de/evoal/source/evoal-core)
of EvoAl, which copies its branches `develop` and `release` and its tags here.

## Issues

Report bugs, questions and ideas as GitHub issues. The forms ask for what we need: the EvoAl version,
the platform, the components and, for a bug, what you ran and what happened, with the log if there
is one. A maintainer answers on GitHub and plans the work in a GitLab issue. The GitHub issue links to
it and is closed with a link to the release that contains the change.

The issue and merge request numbers in the commit messages and release notes (e.g. `#7`, `!9`) are
those of the GitLab project, not of GitHub.

## Pull requests

Pull requests are welcome, but they are not merged on GitHub, because the mirror is overwritten by
GitLab. A maintainer applies the changes of a pull request on GitLab, with you as their author, and
closes the pull request with a link to the commit when it reaches this mirror.

- Base the pull request on `develop`.
- Keep it to one change, with a short description of what it changes and why.
- Run the unit tests and, if the change alters the behaviour or the outputs, the regressions and
  examples before (see [Getting Started](https://gitlab.informatik.uni-bremen.de/evoal/source/evoal-core/-/wikis/Developer/Documentation/Getting-Started)
  in the wiki).
- Follow the style of the code around your change.

By contributing, you agree that your contribution is licensed under the Apache License 2.0, the
licence of this repository (see [`LICENSE.md`](../LICENSE.md)).

## Releases

The releases on GitHub hold the release notes and the packages of EvoAl for Linux, macOS (ARM64 and
x86_64) and Windows. They are the same as the releases on GitLab.
