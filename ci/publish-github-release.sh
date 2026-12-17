#!/usr/bin/env bash

###############################################################################
# Publishes a release of EvoAl on GitHub, the public mirror that the push
#   mirror of this project keeps up to date:
#   1. waits until the push mirror has pushed the tag to GitHub,
#   2. creates the release as a draft with the release notes,
#   3. uploads the five platform packages from the generic package registry
#      (evoal-release/<tag>) as release assets. Releases before 2027.4.0 have
#      no package for linux-arm64: for such a tag (by the numeric
#      <year>.<month>.<patch> at its start, so 2027.4.0-rc1 is not one), a
#      missing linux-arm64 package is skipped with a notice. Every other
#      missing package fails the script (for new tags publish:check-packages
#      has checked all five before),
#   4. publishes the release and marks it as the latest one, unless a
#      published release has a higher version.
#   Visitors never see a release without its packages. A second run for the
#   same tag updates the notes, uploads only the missing packages and publishes
#   the draft, so a failed job can be retried.
#
# The release notes come from GitLab's changelog API. Their references do not
#   resolve on GitHub and are rewritten:
#   - <project path>@<sha> becomes a link to the commit on GitHub,
#   - <project path>!<n> becomes a link to the merge request on GitLab,
#   - "by @<user>" (external contributors) becomes a link to the GitLab
#     profile, as GitHub would mention its own user of that name.
#   The issue numbers (#n) stay: they are part of the link texts of the
#   entries, where GitHub does not link them, and a footer says that they
#   refer to GitLab.
#
# Environment:
#   GITHUB_TOKEN          fine-grained token with "Contents: read and write" on
#                         GITHUB_REPOSITORY (protected, masked CI variable)
#   GITHUB_REPOSITORY     owner/name of the mirror (default EvoAlOSS/evoal-core)
#   CI_COMMIT_SHA         if set, the tag on GitHub must point to this commit
#   CI_SERVER_URL, CI_API_V4_URL, CI_PROJECT_ID, CI_PROJECT_PATH,
#   CI_PROJECT_URL, CI_JOB_TOKEN
#                         set by GitLab CI. Outside CI the values of this
#                         project are used and the packages are downloaded
#                         without a token (the package registry is public).
#
# Usage: ci/publish-github-release.sh <tag> <release-notes.md>
#
# Publishing an older release by hand (oldest first, so that the newest one
#   ends up as the latest release on GitHub):
#   curl -s "https://gitlab.informatik.uni-bremen.de/api/v4/projects/30380/releases/<tag>" \
#     | jq -r .description > notes.md
#   GITHUB_TOKEN=... ci/publish-github-release.sh <tag> notes.md
###############################################################################

set -euo pipefail

USAGE="Usage: $0 <tag> <release-notes.md>"
TAG=${1:?$USAGE}
NOTES=${2:?$USAGE}
: "${GITHUB_TOKEN:?GITHUB_TOKEN is not set}"

GITHUB_REPOSITORY=${GITHUB_REPOSITORY:-EvoAlOSS/evoal-core}
CI_SERVER_URL=${CI_SERVER_URL:-https://gitlab.informatik.uni-bremen.de}
CI_API_V4_URL=${CI_API_V4_URL:-$CI_SERVER_URL/api/v4}
CI_PROJECT_ID=${CI_PROJECT_ID:-30380}
CI_PROJECT_PATH=${CI_PROJECT_PATH:-evoal/source/evoal-core}
CI_PROJECT_URL=${CI_PROJECT_URL:-$CI_SERVER_URL/$CI_PROJECT_PATH}
EXPECTED_SHA=${CI_COMMIT_SHA:-}

# also listed in ci/create-and-upload-release.sh (see there)
PLATFORMS="linux-x86_64 linux-arm64 macosx-arm64 macosx-x86_64 windows-x86_64"
# the platforms whose package releases before 2027.4.0 do not have: only for such a
#   tag a missing package of them is skipped
OPTIONAL_PLATFORMS=""
if [[ $TAG =~ ^([0-9]+)\.([0-9]+)\.[0-9]+ ]]; then
  YEAR=$((10#${BASH_REMATCH[1]}))
  MONTH=$((10#${BASH_REMATCH[2]}))
  if [ "$YEAR" -lt 2027 ] || { [ "$YEAR" -eq 2027 ] && [ "$MONTH" -lt 4 ]; }; then
    OPTIONAL_PLATFORMS="linux-arm64"
  fi
fi
API=https://api.github.com/repos/$GITHUB_REPOSITORY
UPLOADS=https://uploads.github.com/repos/$GITHUB_REPOSITORY

# waiting for the push mirror: 40 attempts, 15 seconds apart
WAIT_ATTEMPTS=40
WAIT_SECONDS=15

WORK=$(mktemp -d)
trap 'rm -rf "$WORK"' EXIT

# github <method> <url> [curl options...]: calls the GitHub REST API
github() {
  local METHOD=$1 URL=$2
  shift 2
  curl --fail-with-body --silent --show-error -X "$METHOD" \
    -H "Accept: application/vnd.github+json" \
    -H "Authorization: Bearer $GITHUB_TOKEN" \
    -H "X-GitHub-Api-Version: 2022-11-28" \
    "$@" "$URL"
}

label() {
  case $1 in
    linux-x86_64)   echo "EvoAl - $TAG - Linux x86_64" ;;
    linux-arm64)    echo "EvoAl - $TAG - Linux ARM64" ;;
    macosx-arm64)   echo "EvoAl - $TAG - MacOS X ARM64" ;;
    macosx-x86_64)  echo "EvoAl - $TAG - MacOS X x86_64" ;;
    windows-x86_64) echo "EvoAl - $TAG - Windows x86_64" ;;
  esac
}

uri() {
  jq -rn --arg value "$1" '$value | @uri'
}

###############################################################################
# 1. Wait for the tag
###############################################################################
echo "Waiting for the tag $TAG on github.com/$GITHUB_REPOSITORY"
SHA=""
for ATTEMPT in $(seq 1 "$WAIT_ATTEMPTS"); do
  # 404 and 422 mean that the tag is not there yet, network errors (000) and
  #   server errors are retried, every other answer (e.g. 401 for a wrong
  #   token) stops at once
  STATUS=$(curl --silent --show-error --output "$WORK/commit.json" --write-out '%{http_code}' \
      -H "Accept: application/vnd.github+json" \
      -H "Authorization: Bearer $GITHUB_TOKEN" \
      -H "X-GitHub-Api-Version: 2022-11-28" \
      "$API/commits/$(uri "$TAG")") || STATUS=000
  case $STATUS in
    200)
      SHA=$(jq -r .sha "$WORK/commit.json")
      break ;;
    404|422|000|5??)
      echo "  attempt $ATTEMPT of $WAIT_ATTEMPTS: not there yet ($STATUS)" ;;
    *)
      echo "GitHub answered $STATUS:" >&2
      cat "$WORK/commit.json" >&2
      exit 1 ;;
  esac
  sleep "$WAIT_SECONDS"
done

if [ -z "$SHA" ]; then
  echo "The tag $TAG is not on GitHub. Check the push mirror of the project and GITHUB_TOKEN." >&2
  exit 1
fi
if [ -n "$EXPECTED_SHA" ] && [ "$SHA" != "$EXPECTED_SHA" ]; then
  echo "The tag $TAG points to $SHA on GitHub but to $EXPECTED_SHA on GitLab." >&2
  exit 1
fi
echo "Found $TAG at $SHA"

###############################################################################
# 2. Create or update the draft release
###############################################################################
PROJECT_PATH_RE=${CI_PROJECT_PATH//./\\.}
{
  sed -E \
    -e "s~$PROJECT_PATH_RE@([0-9a-f]{7,40})~https://github.com/$GITHUB_REPOSITORY/commit/\\1~g" \
    -e "s~$PROJECT_PATH_RE!([0-9]+)~$CI_PROJECT_URL/-/merge_requests/\\1~g" \
    -e "s~ by @([[:alnum:]_.-]+)~ by [\\1]($CI_SERVER_URL/\\1)~g" \
    "$NOTES"
  echo
  echo "Issue numbers (#n) refer to the [GitLab issues]($CI_PROJECT_URL/-/issues) of EvoAl."
} > "$WORK/notes.md"

echo "Release notes for GitHub:"
cat "$WORK/notes.md"

# drafts are not found by GET /releases/tags/<tag>, so search the list
RELEASES=$(github GET "$API/releases?per_page=100")
RELEASE=$(jq -c --arg tag "$TAG" 'first(.[] | select(.tag_name == $tag)) // empty' <<< "$RELEASES")

# the release becomes the latest one unless a published release has a higher
#   version (a patch of an older line, or a re-run for an older tag)
MAKE_LATEST=$(jq -r --arg tag "$TAG" '
    def version: split(".") | map(tonumber? // 0);
    ([.[] | select(.draft | not) | .tag_name | version] | max // []) as $highest
    | if ($tag | version) >= $highest then "true" else "false" end' <<< "$RELEASES")

if [ -z "$RELEASE" ]; then
  echo "Creating the draft release $TAG"
  RELEASE=$(jq -n --arg tag "$TAG" --rawfile body "$WORK/notes.md" \
      '{tag_name: $tag, name: ("EvoAl Release " + $tag), body: $body, draft: true}' \
    | github POST "$API/releases" --data @-)
else
  echo "Updating the existing release $TAG"
  RELEASE=$(jq -n --arg tag "$TAG" --rawfile body "$WORK/notes.md" \
      '{name: ("EvoAl Release " + $tag), body: $body}' \
    | github PATCH "$API/releases/$(jq -r .id <<< "$RELEASE")" --data @-)
fi
RELEASE_ID=$(jq -r .id <<< "$RELEASE")

###############################################################################
# 3. Upload the packages
###############################################################################
JOB_TOKEN_HEADER=()
if [ -n "${CI_JOB_TOKEN:-}" ]; then
  JOB_TOKEN_HEADER=(--header "JOB-TOKEN: $CI_JOB_TOKEN")
fi

ASSETS=$(github GET "$API/releases/$RELEASE_ID/assets?per_page=100")

for PLATFORM in $PLATFORMS; do
  FILE=evoal-$TAG-$PLATFORM.zip
  STATE=$(jq -r --arg name "$FILE" 'first(.[] | select(.name == $name) | .state) // empty' <<< "$ASSETS")

  if [ "$STATE" = "uploaded" ]; then
    echo "$FILE is already uploaded"
    continue
  fi
  if [ -n "$STATE" ]; then
    # an upload that broke off leaves an asset in the state "starter"
    echo "Removing the incomplete upload of $FILE"
    ASSET_ID=$(jq -r --arg name "$FILE" 'first(.[] | select(.name == $name) | .id)' <<< "$ASSETS")
    github DELETE "$API/releases/assets/$ASSET_ID"
  fi

  echo "Downloading $FILE from the package registry"
  STATUS=$(curl --silent --show-error --location \
      ${JOB_TOKEN_HEADER[@]+"${JOB_TOKEN_HEADER[@]}"} \
      --output "$WORK/$FILE" --write-out '%{http_code}' \
      "$CI_API_V4_URL/projects/$CI_PROJECT_ID/packages/generic/evoal-release/$TAG/$FILE") || STATUS=000
  if [ "$STATUS" = "404" ] && [[ " $OPTIONAL_PLATFORMS " == *" $PLATFORM "* ]]; then
    echo "Notice: the package registry has no $FILE. Releases before 2027.4.0 have no package for" \
      "$PLATFORM, so the release goes without it."
    rm -f "$WORK/$FILE"
    continue
  fi
  if [ "$STATUS" != "200" ]; then
    echo "Downloading $FILE from the package registry failed ($STATUS)." >&2
    exit 1
  fi

  echo "Uploading $FILE to GitHub"
  if ! github POST "$UPLOADS/releases/$RELEASE_ID/assets?name=$(uri "$FILE")&label=$(uri "$(label "$PLATFORM")")" \
      -H "Content-Type: application/zip" \
      --upload-file "$WORK/$FILE" \
      --output "$WORK/upload.json"; then
    cat "$WORK/upload.json" >&2
    exit 1
  fi
  rm -f "$WORK/$FILE"
done

###############################################################################
# 4. Publish
###############################################################################
jq -n --arg latest "$MAKE_LATEST" '{draft: false, make_latest: $latest}' \
  | github PATCH "$API/releases/$RELEASE_ID" --data @- \
  | jq -r '"Published " + .html_url + (if .draft then " (still a draft)" else "" end)'
