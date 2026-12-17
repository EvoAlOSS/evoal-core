# Node.js of the release packages

Each release package contains the official Node.js of its platform from nodejs.org in `node/`,
which runs the language server and `evoal-lang` (`language-server/`). `SHASUMS256.txt` pins it:
the five lines of the official `SHASUMS256.txt` of one version for the archives of the platforms of
the packages, `linux-x64.tar.gz`, `linux-arm64.tar.gz`, `darwin-arm64.tar.gz`, `darwin-x64.tar.gz`
and `win-x64.zip`. The version follows from the file names. The `.tar.gz` archives are used, as
the Maven image of the release job has no `xz`.

`ci/download-node.sh <folder>` downloads the five archives, fails if one does not match its line,
and keeps only the executable and the licence of each platform, without npm, and the CycloneDX SBOM
of Node.js (licence MIT) for the credits of the release. The job `evoal:release` runs it first, into
`node-downloads/`. `ci/create-release.sh --with-language-server` copies the licence and the SBOM
into the release as `node/LICENSE` and `node/sbom.json`, and `ci/create-and-upload-release.sh`
adds the executable of its platform as `node/bin/`. A local release with the option needs
`ci/download-node.sh node-downloads` first.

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
