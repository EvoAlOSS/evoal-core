#!/usr/bin/env bash

###############################################################################
# Downloads the Node.js of the release packages from nodejs.org and checks the
#   archives against the checksums in ci/node/SHASUMS256.txt, which pin the
#   version (see ci/node/README.md). For each platform of the packages, the
#   folder gets only the executable and the licence of Node.js, without npm:
#     <folder>/<platform>/bin/node   (bin/node.exe for windows-x86_64)
#     <folder>/<platform>/LICENSE
#   and for all platforms the CycloneDX SBOM of Node.js, <folder>/sbom.json, for
#   the credits of the release (ReleaseNode of core.main).
#   ci/create-release.sh --with-language-server copies the licence and the SBOM
#   into the release as node/, and ci/create-and-upload-release.sh adds the
#   executable of its platform as node/bin/.
#
# Fails if the checksum file does not have the five lines of one version, if a
#   download fails or does not match its checksum, or if the licences of the
#   platforms differ in more than their line ends, since the release writes its
#   credits once for all platforms.
#
# The platforms of the packages are also listed in
#   ci/create-and-upload-release.sh, ci/create-release.sh (the order of the
#   licences, the platform of --with-node), ci/publish-github-release.sh,
#   ci/create-pages.py, ci/node/SHASUMS256.txt and .gitlab-ci.yml (the loops of
#   evoal:release and publish:check-packages, the links of publish).
#
# With platforms after the folder, it downloads and unpacks only these, e.g.
#   linux-x86_64 in evoal:regressions and evoal:release-check, whose release
#   needs the executable of the platform of the job and the licence of any
#   downloaded platform (ci/create-release.sh --with-node). The checksum file
#   is checked as a whole all the same. evoal:release passes no platform and
#   gets all five.
#
# Usage: ci/download-node.sh <folder> [<platform>...]
#   (evoal:release: node-downloads, evoal:regressions: node-downloads linux-x86_64)
###############################################################################

set -euo pipefail

USAGE="Usage: $0 <folder> [linux-x86_64|linux-arm64|macosx-arm64|macosx-x86_64|windows-x86_64...]"
FOLDER=${1:?$USAGE}
shift
PLATFORMS="$*"
CHECKSUMS="$(cd -- "$(dirname "$0")" >/dev/null 2>&1 && pwd -P)/node/SHASUMS256.txt"

# a line of the official SHASUMS256.txt for an archive of a platform of the packages
LINE_PATTERN='^[0-9a-f]{64}  node-v([0-9]+\.[0-9]+\.[0-9]+)-(linux-x64\.tar\.gz|linux-arm64\.tar\.gz|darwin-arm64\.tar\.gz|darwin-x64\.tar\.gz|win-x64\.zip)$'

fail() {
  echo "$1" >&2
  exit 1
}

# the platform of the packages for the end of the name of an archive
platformOf() {
  case $1 in
    linux-x64.tar.gz) echo linux-x86_64 ;;
    linux-arm64.tar.gz) echo linux-arm64 ;;
    darwin-arm64.tar.gz) echo macosx-arm64 ;;
    darwin-x64.tar.gz) echo macosx-x86_64 ;;
    win-x64.zip) echo windows-x86_64 ;;
  esac
}

# the end of the name of the archive of a platform of the packages, nothing for another platform
suffixOf() {
  case $1 in
    linux-x86_64) echo linux-x64.tar.gz ;;
    linux-arm64) echo linux-arm64.tar.gz ;;
    macosx-arm64) echo darwin-arm64.tar.gz ;;
    macosx-x86_64) echo darwin-x64.tar.gz ;;
    windows-x86_64) echo win-x64.zip ;;
  esac
}

###############################################################################
### the version and the archives of the checksum file
VERSION=""
SUFFIXES=""
NUMBER_OF_LINES=0
while IFS= read -r LINE || [ -n "$LINE" ]; do
  NUMBER_OF_LINES=$((NUMBER_OF_LINES + 1))
  if [[ ! "$LINE" =~ $LINE_PATTERN ]]; then
    fail "Line $NUMBER_OF_LINES of $CHECKSUMS is no checksum of an archive of Node.js for a platform of the packages: '$LINE'."
  fi

  LINE_VERSION=${BASH_REMATCH[1]}
  SUFFIX=${BASH_REMATCH[2]}
  if [ -z "$VERSION" ]; then
    VERSION=$LINE_VERSION
  elif [ "$LINE_VERSION" != "$VERSION" ]; then
    fail "$CHECKSUMS names the versions $VERSION and $LINE_VERSION of Node.js instead of one."
  fi

  if [[ " $SUFFIXES " == *" $SUFFIX "* ]]; then
    fail "$CHECKSUMS names the archive $SUFFIX twice."
  fi
  SUFFIXES="$SUFFIXES $SUFFIX"
done < "$CHECKSUMS"

# with five lines and no duplicate, the file names each of the five archives once
if [ "$NUMBER_OF_LINES" -ne 5 ]; then
  fail "$CHECKSUMS has $NUMBER_OF_LINES lines instead of the 5 of the platforms of the packages."
fi

# only the archives of the given platforms, all without one
if [ -n "$PLATFORMS" ]; then
  SUFFIXES=""
  for PLATFORM in $PLATFORMS; do
    SUFFIX=$(suffixOf "$PLATFORM")
    if [ -z "$SUFFIX" ]; then
      fail "$PLATFORM is no platform of the packages. $USAGE"
    fi
    if [[ " $SUFFIXES " != *" $SUFFIX "* ]]; then
      SUFFIXES="$SUFFIXES $SUFFIX"
    fi
  done
fi

###############################################################################
### download and check the archives
URL=https://nodejs.org/dist/v$VERSION
ARCHIVES=$FOLDER/archives
rm -rf "$ARCHIVES"
mkdir -p "$ARCHIVES"
for SUFFIX in $SUFFIXES; do
  NAME=node-v$VERSION-$SUFFIX
  echo "Downloading $URL/$NAME ..."
  curl --fail --silent --show-error --location --retry 3 --retry-all-errors --output "$ARCHIVES/$NAME" "$URL/$NAME"
done

# macOS has shasum instead of sha256sum
if command -v sha256sum >/dev/null 2>&1; then
  SHA256SUM="sha256sum"
else
  SHA256SUM="shasum -a 256"
fi
# the checksums of the downloaded archives
: > "$ARCHIVES/SHASUMS256.txt"
for SUFFIX in $SUFFIXES; do
  grep -F "  node-v$VERSION-$SUFFIX" "$CHECKSUMS" >> "$ARCHIVES/SHASUMS256.txt"
done
if ! (cd "$ARCHIVES" && $SHA256SUM -c SHASUMS256.txt); then
  fail "An archive of Node.js $VERSION does not match its checksum in $CHECKSUMS."
fi

###############################################################################
### unpack the executable and the licence of each platform
for SUFFIX in $SUFFIXES; do
  PLATFORM=$(platformOf "$SUFFIX")
  ARCHIVE=$ARCHIVES/node-v$VERSION-$SUFFIX
  # the folder in the archive, e.g. node-v26.15.0-linux-x64
  TOP=node-v$VERSION-${SUFFIX%%.*}
  UNPACKED=$ARCHIVES/unpacked
  rm -rf "$FOLDER/$PLATFORM" "$UNPACKED"
  mkdir -p "$FOLDER/$PLATFORM/bin" "$UNPACKED"

  case $SUFFIX in
    *.zip)
      unzip -q "$ARCHIVE" "$TOP/node.exe" "$TOP/LICENSE" -d "$UNPACKED"
      mv "$UNPACKED/$TOP/node.exe" "$FOLDER/$PLATFORM/bin/node.exe"
      ;;
    *)
      tar -xzf "$ARCHIVE" -C "$UNPACKED" "$TOP/bin/node" "$TOP/LICENSE"
      mv "$UNPACKED/$TOP/bin/node" "$FOLDER/$PLATFORM/bin/node"
      ;;
  esac
  mv "$UNPACKED/$TOP/LICENSE" "$FOLDER/$PLATFORM/LICENSE"
  chmod 755 "$FOLDER/$PLATFORM"/bin/*
  echo "Unpacked Node.js $VERSION for $PLATFORM"
done
rm -rf "$ARCHIVES"

# the licence in the archive for Windows has CRLF line ends. The licences are
#   compared with the one of the first downloaded platform
read -r FIRST_SUFFIX _ <<< "$SUFFIXES"
FIRST_PLATFORM=$(platformOf "$FIRST_SUFFIX")
for SUFFIX in $SUFFIXES; do
  PLATFORM=$(platformOf "$SUFFIX")
  if ! tr -d '\r' < "$FOLDER/$PLATFORM/LICENSE" | cmp -s - <(tr -d '\r' < "$FOLDER/$FIRST_PLATFORM/LICENSE"); then
    fail "The licence of Node.js $VERSION for $PLATFORM differs from the one for $FIRST_PLATFORM,\
 but the release has one for all platforms."
  fi
done

###############################################################################
### the SBOM of Node.js for the credits of the release. Node.js is licensed
###   under MIT, its LICENSE adds the licences of the libraries that it contains.
PURL="pkg:generic/nodejs/node@$VERSION"
cat > "$FOLDER/sbom.json" <<EOF
{
  "bomFormat": "CycloneDX",
  "specVersion": "1.6",
  "version": 1,
  "components": [
    {
      "type": "application",
      "bom-ref": "$PURL",
      "name": "Node.js",
      "version": "$VERSION",
      "purl": "$PURL",
      "licenses": [{ "license": { "id": "MIT" } }],
      "externalReferences": [
        { "type": "website", "url": "https://nodejs.org/" },
        { "type": "distribution", "url": "$URL/" }
      ]
    }
  ]
}
EOF
echo "Node.js $VERSION is in $FOLDER"
