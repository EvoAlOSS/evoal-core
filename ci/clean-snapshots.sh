#!/usr/bin/env bash

###############################################################################
# Deletes old snapshot builds from the Maven package registry of the project.
#   Every push to develop or release deploys all modules, and GitLab keeps every
#   build: its cleanup policy keeps one file per name, but the files of a
#   snapshot build have unique names.
#
#   1. Lists the Maven packages of develop and release (the first folder of the
#      name) whose version ends with -SNAPSHOT.
#   2. Keeps the 3 newest builds of each package, by the timestamp in the file
#      names, and every file without a timestamp (maven-metadata.xml).
#   3. Deletes the other files, 100 per call, the oldest builds first.
#   4. Logs the files and builds of each package before it deletes them, the
#      progress of a package with several calls, and the number and the size of
#      the deleted files per branch.
#
#   Releases, release candidates, generic and npm packages and the packages of
#   other branches are never touched. The builds of a version that is no longer
#   built stay until someone deletes them by hand. A build that is deployed
#   during the cleanup is newer than the kept ones and stays as well. An
#   incomplete build, e.g. of an upload that stopped halfway, counts as one of
#   the 3 kept builds.
#
# Every answer of GitLab is checked. The script fails at the first unexpected
#   one. It deletes files of a package only after it has read all of them.
#
# ci/clean-snapshots.jq selects the packages and files, and
#   ci/clean-snapshots-test.sh tests both files.
#
# Requires: bash, curl, jq and PROJECT_ACCESS_TOKEN (scope api, role
#   Maintainer: it deletes packages).
#
# Usage: ci/clean-snapshots.sh [--dry-run]
#   --dry-run  only logs what the script would delete
###############################################################################

set -euo pipefail
shopt -s inherit_errexit

KEEP_BUILDS=3
BRANCHES='["develop", "release"]'
# the most entries of a page and the most files of a call that GitLab allows
PAGE_SIZE=100
CALL_SIZE=100

HERE="$(cd "$(dirname "$0")" && pwd)"

fail() {
  echo "!!! $*" >&2
  exit 1
}

DRY_RUN=false
if [ $# -eq 1 ] && [ "$1" = "--dry-run" ]; then
  DRY_RUN=true
elif [ $# -gt 0 ]; then
  fail "Usage: $0 [--dry-run]"
fi

for NAME in PROJECT_ACCESS_TOKEN CI_API_V4_URL CI_API_GRAPHQL_URL CI_PROJECT_ID CI_PROJECT_PATH; do
  [ -n "${!NAME:-}" ] || fail "$NAME is not set."
done

API="$CI_API_V4_URL/projects/$CI_PROJECT_ID"

# request <method> <url> [json]: prints the response, fails unless it is JSON with HTTP status 200
request() {
  local method=$1 url=$2 data=${3:-}
  local response status body
  local arguments=(--silent --show-error --max-time 120 --request "$method"
                   --header @-
                   --header "Content-Type: application/json"
                   --write-out '\n%{http_code}')
  if [ -n "$data" ]; then
    arguments+=(--data "$data")
  fi

  # the token goes to curl through standard input, so that it does not show on
  #   the command line of the process
  response=$(printf 'PRIVATE-TOKEN: %s\n' "$PROJECT_ACCESS_TOKEN" | curl "${arguments[@]}" "$url") \
    || fail "$method $url failed."
  status=${response##*$'\n'}
  body=${response%$'\n'*}

  [ "$status" = "200" ] || fail "$method $url failed with HTTP $status: ${body:0:500}"
  # exactly one JSON value: jq accepts an empty answer
  jq -es 'length == 1' <<< "$body" > /dev/null 2>&1 || fail "$method $url did not answer with JSON: ${body:0:500}"

  printf '%s' "$body"
}

# list <path with query> <jq condition>: prints the entries of all pages as one list, fails unless every
#   page is a list whose entries fulfil the condition
list() {
  local path=$1 condition=$2
  local page=1 entries url count
  while true; do
    url="$API$path&per_page=$PAGE_SIZE&page=$page"
    entries=$(request GET "$url")
    jq -e "type == \"array\" and all(.[]; $condition)" <<< "$entries" > /dev/null 2>&1 \
      || fail "GET $url did not answer with the expected list: ${entries:0:500}"
    printf '%s\n' "$entries"
    # on its own line, as a failure inside of the test would end the list here
    count=$(jq length <<< "$entries")
    [ "$count" -eq "$PAGE_SIZE" ] || break
    page=$((page + 1))
  done | jq -cs 'add'
}

# delete <list of files>: deletes at most CALL_SIZE files
delete() {
  local body answer
  body=$(jq -c --arg project "$CI_PROJECT_PATH" '{
      query: "mutation($project: ID!, $ids: [PackagesPackageFileID!]!) { destroyPackageFiles(input: {projectPath: $project, ids: $ids}) { errors } }",
      variables: {project: $project, ids: map("gid://gitlab/Packages::PackageFile/\(.id)")}
    }' <<< "$1")
  answer=$(request POST "$CI_API_GRAPHQL_URL" "$body")
  # errors: of the query, e.g. missing rights. data.destroyPackageFiles.errors: of the mutation
  jq -e '(has("errors") | not) and .data.destroyPackageFiles.errors == []' <<< "$answer" > /dev/null 2>&1 \
    || fail "GitLab did not delete the files: ${answer:0:500}"
}

# summary <list of files>: prints their number and size
summary() {
  jq -r '"\(length) files, \((map(.size) | add // 0) / 1e4 | round / 100) MB"' <<< "$1"
}

if [ "$DRY_RUN" = "true" ]; then
  echo "Dry run: nothing is deleted."
  DELETING="would delete"
  DELETED="would delete"
else
  DELETING="deleting"
  DELETED="deleted"
fi

PACKAGES=$(list "/packages?package_type=maven&order_by=created_at&sort=asc" \
                '(.id | type) == "number" and (.name | type) == "string" and (.package_type | type) == "string"')
PACKAGES=$(jq -c -L "$HERE" --argjson branches "$BRANCHES" \
              'include "clean-snapshots"; snapshot_packages($branches)' <<< "$PACKAGES")
# the results of jq are assigned before their use, as a failure inside of echo, for or <<< is lost
COUNT=$(jq length <<< "$PACKAGES")
NAMES=$(jq -r 'join(" and ")' <<< "$BRANCHES")
echo "Found $COUNT snapshot packages of $NAMES."
LINES_OF_PACKAGES=$(jq -c '.[]' <<< "$PACKAGES")

# the deleted files as {branch, size}, one per line
LOG=$(mktemp)
trap 'rm -f "$LOG"' EXIT

while read -r PACKAGE; do
  # an empty list of packages is one empty line
  [ -n "$PACKAGE" ] || continue
  ID=$(jq .id <<< "$PACKAGE")
  FILES=$(list "/packages/$ID/package_files?order_by=id&sort=asc" \
               '(.id | type) == "number" and (.file_name | type) == "string" and (.size | type) == "number"')
  OLD=$(jq -c -L "$HERE" --argjson package "$PACKAGE" --argjson keep "$KEEP_BUILDS" \
           'include "clean-snapshots"; old_files($package; $keep)' <<< "$FILES")
  COUNT=$(jq length <<< "$OLD")
  [ "$COUNT" -gt 0 ] || continue

  # before the first call, so that the log of a failed run shows which files may be gone
  NAME=$(jq -r '"\(.name) \(.version)"' <<< "$PACKAGE")
  SUMMARY=$(summary "$OLD")
  BUILDS=$(jq -r 'map(.build) | unique | "\(length) (\(first) to \(last))"' <<< "$OLD")
  echo "  $NAME: $DELETING $SUMMARY, old builds: $BUILDS"

  if [ "$DRY_RUN" = "false" ]; then
    for (( START = 0; START < COUNT; START += CALL_SIZE )); do
      CALL=$(jq -c ".[$START:$((START + CALL_SIZE))]" <<< "$OLD")
      delete "$CALL"
      if [ "$COUNT" -gt "$CALL_SIZE" ]; then
        END=$((START + CALL_SIZE))
        echo "    deleted $((END < COUNT ? END : COUNT)) of $COUNT files"
      fi
    done
  fi
  jq -c --argjson package "$PACKAGE" '.[] | {branch: $package.branch, size}' <<< "$OLD" >> "$LOG"
done <<< "$LINES_OF_PACKAGES"

NAMES=$(jq -r '.[]' <<< "$BRANCHES")
for BRANCH in $NAMES; do
  FILES=$(jq -cs --arg branch "$BRANCH" 'map(select(.branch == $branch))' < "$LOG")
  SUMMARY=$(summary "$FILES")
  echo "$BRANCH: $DELETED $SUMMARY"
done
