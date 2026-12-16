package de.evoal.core.main.credits;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Writes the files of Node.js into a release for the tests, as {@code ci/create-release.sh
 *   --with-language-server} copies them from the downloads of {@code ci/download-node.sh}: its
 *   licence file ({@value ReleaseNode#LICENSE_FILE}) and its SBOM ({@value ReleaseNode#SBOM_FILE}).
 */
final class TestNode {
    private TestNode() {
    }

    /**
     * @param version The version of Node.js.
     * @param licenses The licences of Node.js as a CycloneDX JSON array, e.g.
     *   {@code [{"license": {"id": "MIT"}}]}.
     * @return The component of Node.js in the SBOM, as JSON, as {@code ci/download-node.sh} writes it.
     */
    static String component(final String version, final String licenses) {
        final String purl = "pkg:generic/nodejs/node@" + version;

        return "{\"type\": \"application\", \"bom-ref\": \"" + purl + "\", \"name\": \"Node.js\", \"version\": \""
               + version + "\", \"purl\": \"" + purl + "\", \"licenses\": " + licenses
               + ", \"externalReferences\": [{\"type\": \"website\", \"url\": \"https://nodejs.org/\"}]}";
    }

    /**
     * Writes the files of Node.js into the release.
     *
     * @param releaseFolder The folder of the release.
     * @param version The version of Node.js.
     * @param licenseId The SPDX id of its licence, e.g. {@code MIT}.
     */
    static void write(final Path releaseFolder, final String version, final String licenseId) throws IOException {
        final String licenses = TestLanguageServer.licensesWithId(licenseId);
        final String component = component(version, licenses);
        writeSbom(releaseFolder, List.of(component));

        final Path licenseFile = releaseFolder.resolve(ReleaseNode.FOLDER)
                                              .resolve(ReleaseNode.LICENSE_FILE);
        Files.writeString(licenseFile, "Node.js is licensed for use as follows:\n\nCopyright Node.js contributors.\n");
    }

    /**
     * Writes the SBOM of Node.js.
     *
     * @param releaseFolder The folder of the release.
     * @param components The components of the SBOM, as JSON.
     */
    static void writeSbom(final Path releaseFolder, final List<String> components) throws IOException {
        final Path folder = releaseFolder.resolve(ReleaseNode.FOLDER);
        Files.createDirectories(folder);

        final String componentList = String.join(", ", components);
        final Path sbom = folder.resolve(ReleaseNode.SBOM_FILE);
        Files.writeString(sbom, "{\"bomFormat\": \"CycloneDX\", \"components\": [" + componentList + "]}");
    }
}
