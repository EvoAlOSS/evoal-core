# Contributing

Thank you for your interest in EvoAl. This repository on GitHub is a public mirror: the development
takes place in EvoAl's GitLab project at the University of Bremen, which copies its branches
`develop` and `release` and its tags here.

## Issues

Report bugs, questions and ideas as GitHub issues. The forms ask for what we need: the EvoAl version,
the platform, the components and, for a bug, what you ran and what happened, with the log if there
is one. A maintainer answers here. An issue that leads to a change is closed with a link to the
release that contains it.

The issue and merge request numbers in the commit messages and release notes (e.g. `#7`, `!9`) are
those of the GitLab project, not of GitHub.

## Pull requests

Pull requests are welcome, but they are not merged on GitHub, because the mirror is overwritten by
GitLab. A maintainer applies the changes of a pull request on GitLab, with you as their author, and
closes the pull request with a link to the commit when it reaches this mirror.

- Base the pull request on `develop`.
- Keep it to one change, with a short description of what it changes and why.
- Run the unit tests and, if the change alters the behaviour or the outputs, the regressions and
  examples before (see [Getting Started](https://evoal.de/docs/developer/documentation/getting-started/)
  in the developer documentation). The unit tests need the environment variable `EVOAL_LANG_HOME`,
  which `ci/setup-evoal-lang.sh --build <folder>` fills (see the
  [README of core.junit](../src/evoal/core/de.evoal.core.junit/README.md)).
- Follow the style of the code around your change.

By contributing, you agree that your contribution is licensed under the Apache License 2.0, the
licence of this repository (see [`LICENSE.md`](../LICENSE.md)).

## Releases

The releases on GitHub hold the release notes and the packages of EvoAl for Linux (ARM64 and
x86_64), macOS (ARM64 and x86_64) and Windows.
