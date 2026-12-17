# Node.js of the release packages

Each release package contains the official Node.js of its platform from nodejs.org in `node/`,
which runs the language server and `evoal-lang` (`language-server/`). `SHASUMS256.txt` pins it:
the five lines of the official `SHASUMS256.txt` of one version for the archives of the platforms of
the packages, `linux-x64.tar.gz`, `linux-arm64.tar.gz`, `darwin-arm64.tar.gz`, `darwin-x64.tar.gz`
and `win-x64.zip`. The version follows from the file names. The `.tar.gz` archives are used, as
the Maven image of the release job has no `xz`.

`ci/download-node.sh <folder> [<platform>...]` downloads the archives, fails if one does not match
its line, and keeps only the executable and the licence of each platform, without npm, and the
CycloneDX SBOM of Node.js (licence MIT) for the credits of the release. Without platforms it
downloads all five. The optional platforms (`linux-x86_64`, `linux-arm64`, `macosx-arm64`,
`macosx-x86_64`, `windows-x86_64`) limit the download to these, and the checksum file is checked as
a whole all the same. The job `evoal:release` runs it without platforms first, into
`node-downloads/`. The regression jobs `evoal:regressions` and `evoal:release-check` pass
`linux-x86_64`, the platform of their image. `ci/create-release.sh --with-language-server` copies
the licence of any downloaded platform without carriage returns and the SBOM into the release as
`node/LICENSE` and `node/sbom.json`. The release has one licence for all platforms:
`ci/download-node.sh` compares the licences of the platforms that one call downloads, and
`ci/create-release.sh` compares the licence that it copies with every other `<platform>/LICENSE` in
the folder, also of a platform that an earlier call downloaded, and fails if one differs in more
than the line ends. `ci/create-and-upload-release.sh` adds the executable of its platform as
`node/bin/`. `ci/create-release.sh --with-node` adds the executable of the platform it runs on as
well (`linux-arm64` on Linux on aarch64). A local release with the option needs
`ci/download-node.sh node-downloads` first, or with the platform of the machine, e.g.
`ci/download-node.sh node-downloads macosx-arm64`.

## Updating Node.js

Before a release tag, update to the newest release of Node.js 26. Check the signature of the
official file with the keys of the releasers of Node.js, as its README describes
(https://github.com/nodejs/node#verifying-binaries), and take the five lines from it:

```bash
VERSION=26.15.0
curl -fsSLO "https://nodejs.org/dist/v$VERSION/SHASUMS256.txt"
curl -fsSLO "https://nodejs.org/dist/v$VERSION/SHASUMS256.txt.sig"
gpg --verify SHASUMS256.txt.sig SHASUMS256.txt
grep -E " node-v$VERSION-(darwin-arm64|darwin-x64|linux-arm64|linux-x64)\.tar\.gz$| node-v$VERSION-win-x64\.zip$" \
  SHASUMS256.txt > ci/node/SHASUMS256.txt
```

A new major version of Node.js also moves the build of the Langium packages (`node:<major>-bookworm`
of `languages-ts:build` and `languages-ts:publish`, `@types/node`, `engines` and the bundle target in
`src/languages-ts`), so that the build, the tests and the release run the same Node.js. Check then
that its licence is still MIT, which `ci/download-node.sh` writes into the SBOM.
