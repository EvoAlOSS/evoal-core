package de.evoal.core.main.credits;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * The npm packages that the language server and evoal-lang of a release bundle ({@value #FOLDER}{@code /},
 *   with the files {@code main.cjs} and {@code evoal-lang.cjs}, copied by
 *   {@code ci/create-release.sh --with-language-server}). The CycloneDX SBOM of the folder
 *   ({@value #FOLDER}{@code /}{@value #SBOM_FILE}) lists them with their licences. For each package,
 *   {@value #FOLDER}{@code /}{@value #LICENSES_FOLDER}{@code /<name>.txt} starts with its name and
 *   version and holds the texts of its licence and notice files.
 */
public final class LanguageServerPackages {
    /**
     * The folder of the language server and evoal-lang in a release.
     */
    public static final String FOLDER = "language-server";

    /**
     * The folder of the licence and notice files of the packages, in {@value #FOLDER}.
     */
    public static final String LICENSES_FOLDER = "licenses";

    /**
     * The SBOM of the packages, in {@value #FOLDER}.
     */
    public static final String SBOM_FILE = "sbom.json";

    private LanguageServerPackages() {
    }

    /**
     * Checks that the licence file of the package exists and starts with its name and version.
     */
    private static void checkLicenseFile(final Path releaseFolder, final SbomComponent component) throws IOException {
        final String licenseFile = licenseFileOf(component);
        final Path file = releaseFolder.resolve(licenseFile);
        final String header = "Package: " + component.name() + "\nVersion: " + component.version() + "\n";
        final boolean isOfPackage = Files.isRegularFile(file)
                                    && Files.readString(file, StandardCharsets.UTF_8).startsWith(header);
        if(!isOfPackage) {
            throw new IllegalStateException("The language server has no licence file " + file + " of the package "
                                            + component.name() + " " + component.version() + ".");
        }
    }

    /**
     * Checks that the package states its licences as SPDX ids only.
     */
    private static void checkLicenses(final SbomComponent component) {
        if(component.licenseIds().isEmpty() || !component.licenseNames().isEmpty()) {
            throw new IllegalStateException("The package " + component.name() + " " + component.version()
                                            + " of the language server states no licence as an SPDX id, or one by "
                                            + "name or as an expression: " + component.licenseNames() + ".");
        }
    }

    /**
     * @return The file of the licence and notice files of the package, relative to the release, e.g.
     *   {@code language-server/licenses/langium.txt}.
     */
    public static String licenseFileOf(final SbomComponent component) {
        return FOLDER + "/" + LICENSES_FOLDER + "/" + component.name() + ".txt";
    }

    /**
     * Reads the npm packages of the language server and evoal-lang of a release.
     *
     * @param releaseFolder The folder of the release.
     * @return The packages in the order of the SBOM, none if the release has no folder
     *   {@value #FOLDER}.
     * @throws IOException if a file cannot be read.
     * @throws IllegalStateException if the release has a language server without an SBOM, a package
     *   has no licence file, or a package states its licence by name or as an expression instead of
     *   SPDX ids, so that the release cannot tell which licence texts it needs.
     */
    public static List<SbomComponent> read(final Path releaseFolder) throws IOException {
        final Path folder = releaseFolder.resolve(FOLDER);
        if(!Files.isDirectory(folder)) {
            return List.of();
        }

        final Path sbom = folder.resolve(SBOM_FILE);
        if(!Files.isRegularFile(sbom)) {
            throw new IllegalStateException("The language server of the release has no SBOM " + sbom + ".");
        }

        final String json = Files.readString(sbom);
        final List<SbomComponent> components = CreditsFiles.readSbom(json);
        for(final SbomComponent component : components) {
            checkLicenses(component);
            checkLicenseFile(releaseFolder, component);
        }

        return components;
    }
}
