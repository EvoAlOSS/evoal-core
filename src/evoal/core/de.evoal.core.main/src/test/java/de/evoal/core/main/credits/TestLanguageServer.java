package de.evoal.core.main.credits;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Writes the files of a language server into a release for the tests, as
 *   {@code ci/create-release.sh --with-language-server} copies them: its SBOM
 *   ({@value LanguageServerPackages#SBOM_FILE}) and a licence file for each package.
 */
final class TestLanguageServer {
    private TestLanguageServer() {
    }

    /**
     * @param name The name of the package.
     * @param version The version of the package.
     * @param licenses The licences of the package as a CycloneDX JSON array, e.g.
     *   {@code [{"license": {"id": "MIT"}}]}.
     * @return The component of the package in the SBOM, as JSON.
     */
    static String component(final String name, final String version, final String licenses) {
        final String purlName = name.replace("@", "%40");

        return "{\"type\": \"library\", \"name\": \"" + name + "\", \"version\": \"" + version
               + "\", \"purl\": \"pkg:npm/" + purlName + "@" + version + "\", \"licenses\": " + licenses + "}";
    }

    /**
     * @return The licences of a package with one SPDX id as a CycloneDX JSON array.
     */
    static String licensesWithId(final String licenseId) {
        return "[{\"license\": {\"id\": \"" + licenseId + "\"}}]";
    }

    /**
     * Writes the files of a language server into the release: its SBOM with the packages and a
     *   licence file for each package.
     *
     * @param releaseFolder The folder of the release.
     * @param packages The packages, each as name, version and SPDX id, e.g. {@code langium 4.5.0 MIT}.
     */
    static void write(final Path releaseFolder, final String... packages) throws IOException {
        final List<String> components = new ArrayList<>();
        for(final String serverPackage : packages) {
            final String[] parts = serverPackage.split(" ");
            final String name = parts[0];
            final String version = parts[1];
            final String licenses = licensesWithId(parts[2]);
            final String component = component(name, version, licenses);
            components.add(component);

            writeLicenseFile(releaseFolder, name, version);
        }

        writeSbom(releaseFolder, components);
    }

    /**
     * Writes the licence file of a package, which starts with its name and version.
     *
     * @param releaseFolder The folder of the release.
     * @param name The name of the package.
     * @param version The version in the licence file.
     */
    static void writeLicenseFile(final Path releaseFolder, final String name, final String version)
            throws IOException {
        final Path licensesFolder = releaseFolder.resolve(LanguageServerPackages.FOLDER)
                                                 .resolve(LanguageServerPackages.LICENSES_FOLDER);
        final Path licenseFile = licensesFolder.resolve(name + ".txt");
        final Path packageFolder = licenseFile.getParent();
        Files.createDirectories(packageFolder);
        Files.writeString(licenseFile, "Package: " + name + "\nVersion: " + version + "\n\nCopyright " + name + "\n");
    }

    /**
     * Writes the SBOM of the language server.
     *
     * @param releaseFolder The folder of the release.
     * @param components The components of the packages, as JSON.
     */
    static void writeSbom(final Path releaseFolder, final List<String> components) throws IOException {
        final Path folder = releaseFolder.resolve(LanguageServerPackages.FOLDER);
        Files.createDirectories(folder);

        final String componentList = String.join(", ", components);
        final Path sbom = folder.resolve(LanguageServerPackages.SBOM_FILE);
        Files.writeString(sbom, "{\"bomFormat\": \"CycloneDX\", \"components\": [" + componentList + "]}");
    }
}
