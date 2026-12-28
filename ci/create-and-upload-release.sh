#!/usr/bin/env bash

###############################################################################
# Creates the package of EvoAl for one platform from the assembled release
#   (folder evoal, see create-release.sh): copies the release, removes the
#   native libraries of the other platforms, adds the executable of Node.js of
#   the platform as node/bin/ from node-downloads (ci/download-node.sh) if the
#   release has node/, and zips the copy as evoal-<version>-<platform>.zip. The
#   package of the machine's own platform (linux-x86_64 on Linux x86_64, such as
#   the release job, linux-arm64 on Linux aarch64) checks the configuration of
#   the example random-search with its evoal-lang.sh and Node.js before it is
#   zipped, so that a fault shows on develop. The packages of other platforms
#   are not checked, as their Node.js does not run on the machine.
#   zip stores the file modes, so the copy gets fixed ones first (folders and
#   executables 755, other files 644, whatever the umask of the job), and the
#   archive is checked: every script in bin/, the launcher bin/evoal and Node.js
#   are executable for everyone and no entry is writable for others. The package
#   is uploaded to the generic package registry
#   - for a tag as evoal-release/<tag>/evoal-<tag>-<platform>.zip, which the
#     release links,
#   - for the branch release (updated by the nightly auto merge) as
#     evoal-nightly/nightly/evoal-nightly-<platform>.zip; every night replaces
#     it (the cleanup policy of the registry keeps one file per name).
#   Other refs only create the package.
#
# Usage: ci/create-and-upload-release.sh <platform>
###############################################################################

set -euo pipefail

# also listed in ci/download-node.sh, ci/node/SHASUMS256.txt,
#   ci/publish-github-release.sh and .gitlab-ci.yml (the loops of evoal:release
#   and publish:check-packages, the links of publish)
PLATFORMS="linux-x86_64 linux-arm64 macosx-arm64 macosx-x86_64 windows-x86_64"
PLATFORM=${1:?Usage: $0 <platform>}
NODE_DOWNLOADS=node-downloads
NODE_EXECUTABLE=node/bin/node
if [ "$PLATFORM" = "windows-x86_64" ]; then
  NODE_EXECUTABLE=node/bin/node.exe
fi

if [[ " $PLATFORMS " != *" $PLATFORM "* ]]; then
  echo "Unknown platform '$PLATFORM', expected one of: $PLATFORMS" >&2
  exit 1
fi

PACKAGE=""
if [ -n "${CI_COMMIT_TAG:-}" ]; then
  VERSION=$CI_COMMIT_TAG
  PACKAGE=evoal-release
elif [ "${CI_COMMIT_BRANCH:-}" = "release" ]; then
  VERSION=nightly
  PACKAGE=evoal-nightly
else
  VERSION=${CI_COMMIT_REF_SLUG:-local}
fi

FOLDER=evoal-$PLATFORM
ARCHIVE=evoal-$VERSION-$PLATFORM.zip

rm -rf "$FOLDER" "$ARCHIVE"
cp -r evoal "$FOLDER"

for OTHER in $PLATFORMS; do
  if [ "$OTHER" != "$PLATFORM" ]; then
    find "$FOLDER" -name "*${OTHER}*.jar" -delete
  fi
done

# the release has node/ with the language server and evoal-lang (create-release.sh --with-language-server)
HAS_NODE=false
if [ -d "$FOLDER/node" ]; then
  HAS_NODE=true
  if [ ! -f "$NODE_DOWNLOADS/$PLATFORM/bin/${NODE_EXECUTABLE##*/}" ]; then
    echo "Node.js for $PLATFORM is missing in $NODE_DOWNLOADS: run ci/download-node.sh $NODE_DOWNLOADS first." >&2
    exit 1
  fi
  cp -r "$NODE_DOWNLOADS/$PLATFORM/bin" "$FOLDER/node/bin"
fi

# the platform of the packages that runs on this machine, if there is one
case "$(uname -s)-$(uname -m)" in
  Linux-x86_64) OWN_PLATFORM=linux-x86_64 ;;
  Linux-aarch64) OWN_PLATFORM=linux-arm64 ;;
  *) OWN_PLATFORM="" ;;
esac

if [ "$PLATFORM" = "$OWN_PLATFORM" ] && [ "$HAS_NODE" = "true" ]; then
  echo "Checking examples/random-search/search.ol with evoal-lang.sh of $FOLDER ..."
  PACKAGE_HOME="$(pwd -P)/$FOLDER"
  if ! (cd "$PACKAGE_HOME/examples/random-search" && EVOAL_HOME="$PACKAGE_HOME" "$PACKAGE_HOME/bin/evoal-lang.sh" check search.ol); then
    echo "evoal-lang.sh of $FOLDER fails to check examples/random-search/search.ol." >&2
    exit 1
  fi
fi

chmod -R u=rwX,go=rX "$FOLDER"
zip -q -r "$ARCHIVE" "$FOLDER"
rm -rf "$FOLDER"

# zipinfo lists every entry with its mode in the first column and its name last
MODES=$(zipinfo "$ARCHIVE" | grep -E '^[-d][-rwx]{9} ')
NOT_EXECUTABLE=$(echo "$MODES" | awk -v bin="$FOLDER/bin/" 'index($NF, bin) == 1 && $NF ~ /\.sh$/ && $1 != "-rwxr-xr-x" { print $NF }')
WRITABLE=$(echo "$MODES" | awk 'substr($1, 6, 1) == "w" || substr($1, 9, 1) == "w" { print $NF }')
LAUNCHER_NOT_EXECUTABLE=""
if [ "$(echo "$MODES" | awk -v launcher="$FOLDER/bin/evoal" '$NF == launcher { print $1 }')" != "-rwxr-xr-x" ]; then
  LAUNCHER_NOT_EXECUTABLE="$FOLDER/bin/evoal"
fi
NODE_NOT_EXECUTABLE=""
if [ "$HAS_NODE" = "true" ] && [ "$(echo "$MODES" | awk -v node="$FOLDER/$NODE_EXECUTABLE" '$NF == node { print $1 }')" != "-rwxr-xr-x" ]; then
  NODE_NOT_EXECUTABLE="$FOLDER/$NODE_EXECUTABLE"
fi
if [ -n "$NOT_EXECUTABLE" ] || [ -n "$LAUNCHER_NOT_EXECUTABLE" ] || [ -n "$WRITABLE" ] || [ -n "$NODE_NOT_EXECUTABLE" ]; then
  echo "$ARCHIVE has wrong file modes:" >&2
  [ -n "$NOT_EXECUTABLE" ] && echo "  scripts that are not -rwxr-xr-x: $NOT_EXECUTABLE" >&2
  [ -n "$LAUNCHER_NOT_EXECUTABLE" ] && echo "  the launcher is missing or not -rwxr-xr-x: $LAUNCHER_NOT_EXECUTABLE" >&2
  [ -n "$WRITABLE" ] && echo "  entries writable for group or others: $WRITABLE" >&2
  [ -n "$NODE_NOT_EXECUTABLE" ] && echo "  Node.js is missing or not -rwxr-xr-x: $NODE_NOT_EXECUTABLE" >&2
  exit 1
fi
echo "Created $ARCHIVE"

if [ -n "$PACKAGE" ]; then
  curl --fail --silent --show-error --location \
       --header "JOB-TOKEN: ${CI_JOB_TOKEN}" \
       --upload-file "$ARCHIVE" \
       "${CI_API_V4_URL}/projects/${CI_PROJECT_ID}/packages/generic/$PACKAGE/$VERSION/$ARCHIVE"
  echo "Uploaded $ARCHIVE to $PACKAGE/$VERSION"
  rm "$ARCHIVE"
fi
