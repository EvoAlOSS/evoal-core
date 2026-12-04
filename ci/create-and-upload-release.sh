#!/usr/bin/env bash

###############################################################################
# Creates the package of EvoAl for one platform from the assembled release
#   (folder evoal, see create-release.sh): copies the release, removes the
#   native libraries of the other platforms and zips the copy as
#   evoal-<version>-<platform>.zip. zip stores the file modes, so the copy gets
#   fixed ones first (folders and executables 755, other files 644, whatever the
#   umask of the job), and the archive is checked: every script in bin/ is
#   executable for everyone and no entry is writable for others. The package is
#   uploaded to the generic package registry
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

PLATFORMS="linux-x86_64 macosx-arm64 macosx-x86_64 windows-x86_64"
PLATFORM=${1:?Usage: $0 <platform>}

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

chmod -R u=rwX,go=rX "$FOLDER"
zip -q -r "$ARCHIVE" "$FOLDER"
rm -rf "$FOLDER"

# zipinfo lists every entry with its mode in the first column and its name last
MODES=$(zipinfo "$ARCHIVE" | grep -E '^[-d][-rwx]{9} ')
NOT_EXECUTABLE=$(echo "$MODES" | awk -v bin="$FOLDER/bin/" 'index($NF, bin) == 1 && $NF ~ /\.sh$/ && $1 != "-rwxr-xr-x" { print $NF }')
WRITABLE=$(echo "$MODES" | awk 'substr($1, 6, 1) == "w" || substr($1, 9, 1) == "w" { print $NF }')
if [ -n "$NOT_EXECUTABLE" ] || [ -n "$WRITABLE" ]; then
  echo "$ARCHIVE has wrong file modes:" >&2
  [ -n "$NOT_EXECUTABLE" ] && echo "  scripts that are not -rwxr-xr-x: $NOT_EXECUTABLE" >&2
  [ -n "$WRITABLE" ] && echo "  entries writable for group or others: $WRITABLE" >&2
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
