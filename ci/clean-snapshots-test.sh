#!/usr/bin/env bash
#
# Tests ci/clean-snapshots.jq with fixtures and ci/clean-snapshots.sh with a stub curl, as the script deletes
#   files of the package registry. The stub logs its arguments and the URL and the data of each request. It
#   answers a GET from the file that is named after the path and the page of the URL (with / as _), with HTTP
#   404 if there is none, and a POST with STUB_DELETE (without it, as GitLab does after a deletion).
#   STUB_STATUS is the HTTP status of all answers, and STUB_CURL_FAILS ("GET 1", "POST 2") names the request
#   for which curl itself fails. A stub jq logs its arguments and calls jq, but fails for the call that
#   STUB_JQ_FAILS (the arguments) and STUB_JQ_CALL (which of the calls with these arguments) name.
#
# The cases: the selection of the packages (other branches, generic and npm packages, releases, no -SNAPSHOT)
#   and of the files (5 builds with jar, pom and classifiers, ids that run against the timestamps, several
#   builds on one day, files without a timestamp, fewer than 3 builds, exactly 3), several pages of packages and files, 100 files per call, the dry run, an empty registry,
#   nothing to delete, wrong arguments, a missing token, an HTTP error, an answer without JSON, an empty
#   answer, an unexpected list, an error on the second page of the files, and errors of the query and of the
#   mutation, a failed curl for the first request and for the second deletion, whose log shows what is gone,
#   and a failure of each call of jq, which always fails the script. No case prints the token or passes it as an argument.
#
# Needs bash and jq.
#
# Usage: ci/clean-snapshots-test.sh
#
set -euo pipefail

HERE="$(cd "$(dirname "$0")" && pwd)"
WORK=$(mktemp -d)
trap 'rm -rf "$WORK"' EXIT

TOKEN="test-token-4711"
API="https://gitlab.example/api/v4"
GRAPHQL="https://gitlab.example/api/graphql"
VERSION="2027.4.0-rc1-SNAPSHOT"
FAILURES=0

mkdir -p "$WORK/bin"
cat > "$WORK/bin/curl" << 'EOF'
#!/usr/bin/env bash
echo "$*" >> "$STUB_FOLDER/arguments"
[ "$(cat)" = "PRIVATE-TOKEN: $STUB_TOKEN" ] || { echo "no token on the standard input" >&2; exit 2; }
METHOD="" DATA="" URL=""
while [ $# -gt 0 ]; do
    case "$1" in
        --request) METHOD=$2; shift 2 ;;
        --data) DATA=$2; shift 2 ;;
        --header|--write-out|--max-time) shift 2 ;;
        --silent|--show-error) shift ;;
        *) URL=$1; shift ;;
    esac
done
echo "$METHOD" >> "$STUB_FOLDER/methods"
if [ "$METHOD $(grep -c "^$METHOD\$" "$STUB_FOLDER/methods")" = "${STUB_CURL_FAILS:-}" ]; then
    echo "curl: (7) Failed to connect" >&2
    exit 7
fi
STATUS=${STUB_STATUS:-200}
if [ "$METHOD" = "POST" ]; then
    echo "$DATA" >> "$STUB_FOLDER/deletions"
    SUCCESS='{"data":{"destroyPackageFiles":{"errors":[]}}}'
    BODY=${STUB_DELETE:-$SUCCESS}
else
    FILE=${URL#*/projects/30380/}
    FILE="$STUB_FOLDER/$(tr / _ <<< "${FILE%%\?*}")-${URL##*&page=}"
    if [ -f "$FILE" ]; then BODY=$(cat "$FILE"); else BODY='{"message":"404 Not Found"}' STATUS=404; fi
fi
printf '%s\n%s' "$BODY" "$STATUS"
EOF
cat > "$WORK/bin/jq" << 'EOF'
#!/usr/bin/env bash
CALL=$(tr '\n' ' ' <<< "$*")
echo "$CALL" >> "$STUB_FOLDER/jq"
if [ "$CALL" = "${STUB_JQ_FAILS:-}" ] && [ "$(grep -cxF -- "$CALL" "$STUB_FOLDER/jq")" = "$STUB_JQ_CALL" ]; then
    echo "jq: failed" | tee "$STUB_FOLDER/jq-failed" >&2
    exit 5
fi
exec "$STUB_JQ" "$@"
EOF
chmod +x "$WORK/bin/curl" "$WORK/bin/jq"
JQ=$(command -v jq)

check() {
    local description=$1
    shift
    if "$@"; then
        echo "ok $description"
    else
        echo "FAILED $description" >&2
        FAILURES=$((FAILURES + 1))
    fi
}

# equal <actual> <expected>
equal() {
    [ "$1" = "$2" ] || { printf '    expected: %s\n    actual:   %s\n' "$2" "$1" >&2; return 1; }
}

# select_with <filter> [jq arguments]: applies a filter of clean-snapshots.jq to the standard input
select_with() {
    local filter=$1
    shift
    jq -c -L "$HERE" "$@" "include \"clean-snapshots\"; $filter"
}

# builds <first id> <number of builds> <file ending ...>: the files of builds of core.main, one build per day
#   from 2027-01-01 on, each file with 1000 bytes
builds() {
    local id=$1 number=$2
    shift 2
    jq -nc --argjson id "$id" --argjson number "$number" '
        [range($number) as $build | $ARGS.positional[] as $ending
          | (1798761600 + $build * 86400 | strftime("%Y%m%d.120000")) as $timestamp
          | "core.main-2027.4.0-rc1-\($timestamp)-\($build + 1)\($ending)"]
        | to_entries | map({id: ($id + .key), file_name: .value, size: 1000})' --args -- "$@"
}

##
## Selection of the packages
##
PACKAGES='[
  {"id": 1, "name": "develop/de/evoal/core.main", "version": "2027.4.0-rc1-SNAPSHOT", "package_type": "maven"},
  {"id": 2, "name": "release/de/evoal/core.main", "version": "2026.4.0-SNAPSHOT", "package_type": "maven"},
  {"id": 3, "name": "thesis/de/evoal/core.main", "version": "2027.4.0-rc1-SNAPSHOT", "package_type": "maven"},
  {"id": 4, "name": "develop-old/de/evoal/core.main", "version": "2027.4.0-rc1-SNAPSHOT", "package_type": "maven"},
  {"id": 5, "name": "2026.4.0/de/evoal/core.main", "version": "2026.4.0", "package_type": "maven"},
  {"id": 6, "name": "release/de/evoal/core.main", "version": "2027.4.0-rc1", "package_type": "maven"},
  {"id": 7, "name": "develop/de/evoal/core.main", "version": "2025.10.0.rc1.20250425.022904-3", "package_type": "maven"},
  {"id": 8, "name": "develop/de/evoal/core.main", "version": null, "package_type": "maven"},
  {"id": 9, "name": "evoal-develop", "version": "develop", "package_type": "generic"},
  {"id": 10, "name": "develop/tool", "version": "1.0-SNAPSHOT", "package_type": "generic"},
  {"id": 11, "name": "@evoal/models", "version": "2027.4.0-dev.3642", "package_type": "npm"},
  {"id": 12, "name": "develop/models", "version": "1.0-SNAPSHOT", "package_type": "npm"},
  {"id": 13, "name": "develop", "version": "1.0-SNAPSHOT", "package_type": "maven"}
]'
check "packages: only the Maven snapshots of develop and release" equal \
    "$(select_with 'snapshot_packages(["develop", "release"]) | map([.id, .branch])' <<< "$PACKAGES")" \
    '[[1,"develop"],[2,"release"]]'
check "packages: none in an empty list" equal \
    "$(select_with 'snapshot_packages(["develop", "release"])' <<< '[]')" '[]'

##
## Selection of the files
##
PACKAGE="{\"id\": 1, \"name\": \"develop/de/evoal/core.main\", \"version\": \"$VERSION\"}"

# old_files <list of files>: the ids of the selected files
old_files() {
    # shellcheck disable=SC2016 # $package is a variable of jq
    select_with 'old_files($package; 3) | map(.id)' --argjson package "$PACKAGE" <<< "$1"
}

FIVE=$(builds 1 5 .jar .pom -sources.jar -cyclonedx.json)
METADATA='[{"id": 900, "file_name": "maven-metadata.xml", "size": 1000}]'
check "files: 5 builds of 4 files, the files of the 2 oldest" equal "$(old_files "$FIVE")" '[1,2,3,4,5,6,7,8]'
check "files: in any order of the list, the oldest build first" equal \
    "$(old_files "$(jq -c 'reverse' <<< "$FIVE")" | jq -c '[(.[:4] | sort), (.[4:] | sort)]')" '[[1,2,3,4],[5,6,7,8]]'
# the oldest build has the highest ids
check "files: by the timestamp, not by the id" equal \
    "$(old_files "$(jq -c '(map(.id) | reverse) as $ids | to_entries | map(.value + {id: $ids[.key]})' <<< "$FIVE")" | jq -c sort)" \
    '[13,14,15,16,17,18,19,20]'
# the build numbers 7 to 11 on one day, in which 10 is newer than 9
check "files: 5 builds of one day" equal "$(old_files '[
    {"id": 1, "file_name": "core.main-2027.4.0-rc1-20270101.080000-7.jar", "size": 1},
    {"id": 2, "file_name": "core.main-2027.4.0-rc1-20270101.091500-8.jar", "size": 1},
    {"id": 3, "file_name": "core.main-2027.4.0-rc1-20270101.101500-9.jar", "size": 1},
    {"id": 4, "file_name": "core.main-2027.4.0-rc1-20270101.101501-10.jar", "size": 1},
    {"id": 5, "file_name": "core.main-2027.4.0-rc1-20270101.230000-11.jar", "size": 1}]')" '[1,2]'
check "files: without a timestamp never" equal \
    "$(old_files "$(jq -c --argjson five "$FIVE" '. + $five' <<< "$METADATA")")" '[1,2,3,4,5,6,7,8]'
check "files: none of 3 builds" equal "$(old_files "$(builds 1 3 .jar .pom)")" '[]'
check "files: none of 2 builds" equal "$(old_files "$(builds 1 2 .jar .pom)")" '[]'
check "files: none of 1 build" equal "$(old_files "$(builds 1 1 .jar .pom)")" '[]'
check "files: none of a package without files" equal "$(old_files '[]')" '[]'
check "files: names of another form are never selected" equal "$(old_files "$(jq -c '. + [
    {"id": 901, "file_name": "core.main-2027.4.0-rc1.jar", "size": 1},
    {"id": 902, "file_name": "core.main-2026.4.0-20200101.120000-1.jar", "size": 1},
    {"id": 903, "file_name": "other-2027.4.0-rc1-20200101.120000-1.jar", "size": 1},
    {"id": 904, "file_name": "core.main-2027.4.0-rc1-20200101.jar", "size": 1}]' <<< "$FIVE")")" '[1,2,3,4,5,6,7,8]'

##
## The script
##

# prepare <case>: the folder of a case with the answers of a registry with 106 packages on two pages. The
#   script may only touch two of them: id 1 with 64 builds of 4 files on three pages, and id 2 with 5 builds
#   of 1 file, whose ids run against the timestamps. The others have 5 builds as well: branches, a release, a
#   release candidate and an npm package, which GitLab would not list among the Maven packages.
prepare() {
    mkdir -p "$WORK/$1"
    touch "$WORK/$1/arguments" "$WORK/$1/deletions"
    jq -nc --arg version "$VERSION" '[{id: 1, name: "develop/de/evoal/core.main", version: $version, package_type: "maven"}]
        + [range(99) | {id: (100 + .), name: "thesis/de/evoal/m\(.)", version: $version, package_type: "maven"}]' > "$WORK/$1/packages-1"
    jq -nc --arg version "$VERSION" '[
        {id: 2, name: "release/de/evoal/core.main", version: $version, package_type: "maven"},
        {id: 200, name: "main/de/evoal/core.main", version: $version, package_type: "maven"},
        {id: 201, name: "develop-old/de/evoal/core.main", version: $version, package_type: "maven"},
        {id: 202, name: "2026.4.0/de/evoal/core.main", version: "2026.4.0", package_type: "maven"},
        {id: 203, name: "release/de/evoal/core.main", version: "2027.4.0-rc1", package_type: "maven"},
        {id: 204, name: "develop/core.main", version: $version, package_type: "npm"}]' > "$WORK/$1/packages-2"
    local files id
    for id in 200 201 202 203 204; do
        builds "$((id * 100))" 5 .jar > "$WORK/$1/packages_${id}_package_files-1"
    done
    files=$(builds 1000 64 .jar .pom -sources.jar -cyclonedx.json)
    jq -c '.[:100]' <<< "$files" > "$WORK/$1/packages_1_package_files-1"
    jq -c '.[100:200]' <<< "$files" > "$WORK/$1/packages_1_package_files-2"
    jq -c '.[200:]' <<< "$files" > "$WORK/$1/packages_1_package_files-3"
    builds 2000 5 .pom | jq -c 'map(.id = 4004 - .id)' > "$WORK/$1/packages_2_package_files-1"
}

# run <case> [variable=value ...] -- [arguments]: runs the script with the stub first on the PATH. Leaves the
#   exit code in the file code and the output (stdout and stderr) in the file output of the case.
run() {
    local name=$1 code=0
    shift
    local settings=()
    while [ "$1" != "--" ]; do
        settings+=("$1")
        shift
    done
    shift
    env PATH="$WORK/bin:$PATH" STUB_FOLDER="$WORK/$name" STUB_TOKEN="$TOKEN" STUB_JQ="$JQ" PROJECT_ACCESS_TOKEN="$TOKEN" \
        CI_API_V4_URL="$API" CI_API_GRAPHQL_URL="$GRAPHQL" CI_PROJECT_ID=30380 CI_PROJECT_PATH=evoal/source/evoal-core \
        ${settings[@]+"${settings[@]}"} bash "$HERE/clean-snapshots.sh" "$@" > "$WORK/$name/output" 2>&1 || code=$?
    echo "$code" > "$WORK/$name/code"
    check "$name: does not show the token" eval "! grep -q -- '$TOKEN' '$WORK/$name/output' '$WORK/$name/arguments'"
}

says() { grep -qF -- "$2" "$WORK/$1/output" || { sed 's/^/    /' "$WORK/$1/output" >&2; return 1; }; }
succeeds() { check "$1: succeeds" equal "$(cat "$WORK/$1/code")" 0; }

# deletions <case>: the ids of each deletion, in the order of the calls
deletions() { jq -cs 'map(.variables.ids | map(split("/") | last | tonumber))' "$WORK/$1/deletions"; }

# fails <case> <message>: the script fails with the message and deletes nothing
fails() {
    check "$1: fails" equal "$(cat "$WORK/$1/code")" 1
    check "$1: names the problem" says "$1" "$2"
    check "$1: deletes nothing" equal "$(deletions "$1")" '[]'
}

prepare delete
run delete --
succeeds delete
check "delete: every file of the old builds, 100 per call" equal "$(deletions delete)" \
    "$(jq -nc '[[range(1000; 1100)], [range(1100; 1200)], [range(1200; 1244)], [2004, 2003]]')"
check "delete: the ids of GitLab" equal "$(jq -s '.[0].variables.ids[0]' "$WORK/delete/deletions")" '"gid://gitlab/Packages::PackageFile/1000"'
check "delete: the project" equal "$(jq -s '.[0].variables.project' "$WORK/delete/deletions")" '"evoal/source/evoal-core"'
check "delete: reads no other package" eval "! grep -q '/packages/[0-9][0-9][0-9]*/' '$WORK/delete/arguments'"
check "delete: logs a package before its deletion" says delete \
    "develop/de/evoal/core.main $VERSION: deleting 244 files, 0.24 MB, old builds: 61 (20270101.120000 to 20270302.120000)"
check "delete: logs the progress of several calls" equal "$(grep '^    ' "$WORK/delete/output")" \
    "$(printf '    deleted %s of 244 files\n' 100 200 244)"
check "delete: logs develop" says delete "develop: deleted 244 files, 0.24 MB"
check "delete: logs release" says delete "release: deleted 2 files, 0 MB"

prepare dry-run
run dry-run -- --dry-run
succeeds dry-run
check "dry-run: deletes nothing" equal "$(deletions dry-run)" '[]'
check "dry-run: logs develop" says dry-run "develop: would delete 244 files, 0.24 MB"

prepare empty-registry
echo '[]' > "$WORK/empty-registry/packages-1"
run empty-registry --
succeeds empty-registry
check "empty-registry: deletes nothing" equal "$(deletions empty-registry)" '[]'
check "empty-registry: logs develop" says empty-registry "develop: deleted 0 files, 0 MB"

prepare nothing-old
echo '[]' > "$WORK/nothing-old/packages_1_package_files-1"
builds 2000 3 .pom > "$WORK/nothing-old/packages_2_package_files-1"
run nothing-old --
succeeds nothing-old
check "nothing-old: deletes nothing" equal "$(deletions nothing-old)" '[]'

prepare wrong-argument
run wrong-argument -- --dryrun
fails wrong-argument "Usage:"
check "wrong-argument: sends no request" [ ! -s "$WORK/wrong-argument/arguments" ]

prepare no-token
run no-token PROJECT_ACCESS_TOKEN= --
fails no-token "PROJECT_ACCESS_TOKEN is not set."

prepare http-error
run http-error STUB_STATUS=502 --
fails http-error "failed with HTTP 502"

prepare no-json
echo '<html>' > "$WORK/no-json/packages-1"
run no-json --
fails no-json "did not answer with JSON: <html>"

prepare empty-answer
: > "$WORK/empty-answer/packages_1_package_files-1"
run empty-answer --
fails empty-answer "did not answer with JSON"

prepare unexpected-list
echo '[{"id": 1000, "size": 1}]' > "$WORK/unexpected-list/packages_1_package_files-1"
run unexpected-list --
fails unexpected-list "did not answer with the expected list"

prepare second-page
rm "$WORK/second-page/packages_1_package_files-2"
run second-page --
fails second-page "failed with HTTP 404"

prepare curl-fails
run curl-fails STUB_CURL_FAILS="GET 1" --
fails curl-fails "page=1 failed."

prepare second-deletion
run second-deletion STUB_CURL_FAILS="POST 2" --
check "second-deletion: fails" equal "$(cat "$WORK/second-deletion/code")" 1
check "second-deletion: deletes only the files of the first call" equal "$(deletions second-deletion)" "$(jq -nc '[[range(1000; 1100)]]')"
check "second-deletion: logs what is gone" equal "$(grep '^  ' "$WORK/second-deletion/output")" \
    "  develop/de/evoal/core.main $VERSION: deleting 244 files, 0.24 MB, old builds: 61 (20270101.120000 to 20270302.120000)
    deleted 100 of 244 files"

# every call of jq fails once, in a registry with one package with 5 builds
prepare_small() {
    rm -rf "$WORK/jq-fails"
    prepare jq-fails
    jq -c '.[:1]' "$WORK/jq-fails/packages-2" > "$WORK/jq-fails/packages-1"
}
prepare_small
run jq-fails --
succeeds jq-fails
sort "$WORK/jq-fails/jq" | uniq -c > "$WORK/jq-calls"
check "jq-fails: knows the calls for the pages and the packages" eval "grep -q ' length \$' '$WORK/jq-calls' && grep -qF ' -c .[] ' '$WORK/jq-calls'"
while read -r NUMBER CALL; do
    for (( INDEX = 1; INDEX <= NUMBER; INDEX++ )); do
        prepare_small
        run jq-fails STUB_JQ_FAILS="$CALL " STUB_JQ_CALL="$INDEX" -- > "$WORK/jq-check"
        check "jq-fails: call $INDEX of jq ${CALL:0:60}" eval \
            "[ -f '$WORK/jq-fails/jq-failed' ] && [ '$(cat "$WORK/jq-fails/code")' != 0 ]"
    done
done < "$WORK/jq-calls"

# an error of a deletion stops the script after the first call
for ANSWER in '{"errors":[{"message":"no rights"}]}' \
        '{"errors":[{"message":"no rights"}],"data":{"destroyPackageFiles":{"errors":[]}}}' \
        '{"data":{"destroyPackageFiles":{"errors":["no rights"]}}}' '{"data":{"destroyPackageFiles":null}, "note":"no rights"}'; do
    rm -rf "$WORK/delete-error"
    prepare delete-error
    run delete-error STUB_DELETE="$ANSWER" --
    check "delete-error: fails for $ANSWER" equal "$(cat "$WORK/delete-error/code")" 1
    check "delete-error: names the error" says delete-error "no rights"
    check "delete-error: stops after the first call" equal "$(deletions delete-error)" "$(jq -nc '[[range(1000; 1100)]]')"
done

if [ "$FAILURES" -gt 0 ]; then
    echo "$FAILURES checks of clean-snapshots.sh failed" >&2
    exit 1
fi
echo "All checks of clean-snapshots.sh work"
