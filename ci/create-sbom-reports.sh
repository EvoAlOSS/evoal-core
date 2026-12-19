#!/bin/bash
###############################################################################
# Turns the SBOMs of the shipped modules into reports for GitLab's dependency
#   scanning (#298).
#
# Every shipped module (core.main and the plugins) writes the CycloneDX SBOM of
#   its runtime libraries to target/classes/META-INF/evoal/sbom.cdx.json (#312).
#   For each of them, this script writes <module>/gl-sbom-evoal.cdx.json, a copy
#   with the properties GitLab needs to scan it (GitLab CycloneDX property
#   taxonomy): the schema version and the module's pom.xml as input file, so
#   that findings point to the module that ships the library. A plugin's SBOM
#   lists only the libraries it adds, those of core.main are provided; together
#   the SBOMs cover the release without duplicates. SBOMs of POM modules (e.g.
#   the parent core.plugin) are skipped, as nothing of them is shipped.
#
# The build marks the libraries that a module does not ship (e.g. transitive
#   dependencies of a plugin) with the scope 'excluded' (credits check, #298).
#   The copy leaves them out, and their entries in the dependency graph too, so
#   that GitLab only reports libraries of the release.
#
# The language server (src/languages-ts) bundles npm packages. Its SBOM
#   (language-node/out/language-server.cdx.json, written by `npm run bundle`)
#   becomes src/languages-ts/gl-sbom-evoal.cdx.json, with package-lock.json as
#   input file. In CI, languages-ts:build writes it in every pipeline that runs
#   evoal:dependency-scanning. Without it, e.g. in a local run before
#   `npm run bundle`, the script skips this report. With
#   LANGUAGES_TS_SBOM=required (develop), it fails instead.
#
# Usage: ci/create-sbom-reports.sh [<source folder>]   (default: src/evoal)
#   Paths are relative to the current folder, which is the repository root in
#   CI. Fails if no SBOM of a module is found, so a broken build path does not
#   go unnoticed.
###############################################################################

set -euo pipefail

SOURCE_FOLDER="${1:-src/evoal}"
SBOM_SUFFIX="/target/classes/META-INF/evoal/sbom.cdx.json"
REPORT_NAME="gl-sbom-evoal.cdx.json"
LANGUAGES_TS_FOLDER="src/languages-ts"
LANGUAGES_TS_SBOM_FILE="$LANGUAGES_TS_FOLDER/language-node/out/language-server.cdx.json"

# Writes the copy of an SBOM with the properties GitLab needs.
#   $1 SBOM, $2 report, $3 input file, $4 package manager
write_report() {
    jq --arg input "$3" --arg manager "$4" '
        .metadata.properties = [(.metadata.properties // [])[] | select(.name | startswith("gitlab:") | not)]
          + [ {name: "gitlab:meta:schema_version", value: "1"},
              {name: "gitlab:dependency_scanning:input_file:path", value: $input},
              {name: "gitlab:dependency_scanning:package_manager:name", value: $manager} ]
        | .components = [(.components // [])[] | select(.scope != "excluded")]
        | ([.components[]."bom-ref"] + [.metadata.component."bom-ref"]) as $kept
        | if has("dependencies") then
            .dependencies = [ .dependencies[]
                              | select(.ref | IN($kept[]))
                              | .dependsOn = [(.dependsOn // [])[] | select(IN($kept[]))] ]
          else . end
    ' "$1" > "$2"
}

COUNT=0
while IFS= read -r SBOM; do
    MODULE="${SBOM%"$SBOM_SUFFIX"}"
    if jq -e '.metadata.component.purl | test("[?&]type=pom")' "$SBOM" > /dev/null; then
        echo "$MODULE: skipped (POM module)"
        continue
    fi
    write_report "$SBOM" "$MODULE/$REPORT_NAME" "$MODULE/pom.xml" maven
    SHIPPED=$(jq '.components | length' "$MODULE/$REPORT_NAME")
    EXCLUDED=$(jq '[(.components // [])[] | select(.scope == "excluded")] | length' "$SBOM")
    echo "$MODULE/$REPORT_NAME: $SHIPPED shipped components, $EXCLUDED excluded"
    COUNT=$((COUNT + 1))
done < <(find "$SOURCE_FOLDER" -path "*$SBOM_SUFFIX" | sort)

if [ "$COUNT" -eq 0 ]; then
    echo "No SBOM found below $SOURCE_FOLDER (*$SBOM_SUFFIX)."
    exit 1
fi
echo "$COUNT SBOM reports written."

if [ -f "$LANGUAGES_TS_SBOM_FILE" ]; then
    write_report "$LANGUAGES_TS_SBOM_FILE" "$LANGUAGES_TS_FOLDER/$REPORT_NAME" \
                 "$LANGUAGES_TS_FOLDER/package-lock.json" npm
    echo "$LANGUAGES_TS_FOLDER/$REPORT_NAME: $(jq '.components | length' "$LANGUAGES_TS_FOLDER/$REPORT_NAME") bundled npm packages"
elif [ "${LANGUAGES_TS_SBOM:-optional}" = "required" ]; then
    echo "No SBOM of the language server found ($LANGUAGES_TS_SBOM_FILE)."
    exit 1
else
    echo "No SBOM of the language server found ($LANGUAGES_TS_SBOM_FILE), skipped."
fi
