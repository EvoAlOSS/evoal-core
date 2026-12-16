package de.evoal.core.main.credits;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/**
 * The Node.js of a release ({@value #FOLDER}{@code /}), which runs the language server and evoal-lang
 *   ({@value LanguageServerPackages#FOLDER}{@code /}). {@code ci/create-release.sh --with-language-server} copies
 *   its licence ({@value #FOLDER}{@code /}{@value #LICENSE_FILE}) and its CycloneDX SBOM
 *   ({@value #FOLDER}{@code /}{@value #SBOM_FILE}) from the downloads of {@code ci/download-node.sh}, and
 *   {@code ci/create-and-upload-release.sh} adds the executable of each platform. The SBOM lists Node.js as its
 *   only component with its licence. The licence file holds the licence of Node.js and the licences and notices
 *   of the libraries that it contains.
 */
public final class ReleaseNode {
    /**
     * The folder of Node.js in a release.
     */
    public static final String FOLDER = "node";

    /**
     * The licence file of Node.js, in {@value #FOLDER}.
     */
    public static final String LICENSE_FILE = "LICENSE";

    /**
     * The SBOM of Node.js, in {@value #FOLDER}.
     */
    public static final String SBOM_FILE = "sbom.json";

    private ReleaseNode() {
    }

    /**
     * @return The licence file of Node.js, relative to the release: {@code node/LICENSE}.
     */
    public static String licenseFile() {
        return FOLDER + "/" + LICENSE_FILE;
    }

    /**
     * Reads the Node.js of a release.
     *
     * @param releaseFolder The folder of the release.
     * @return Node.js as the component of its SBOM, none if the release has no Node.js.
     * @throws IOException if a file cannot be read.
     * @throws IllegalStateException if the release has a folder {@value #FOLDER} without the licence file or
     *   the SBOM, if the SBOM does not list exactly one component, or if the component states no licence as
     *   an SPDX id, or one by name or as an expression, so that the release cannot tell which licence text it
     *   needs.
     */
    public static Optional<SbomComponent> read(final Path releaseFolder) throws IOException {
        final Path folder = releaseFolder.resolve(FOLDER);
        if(!Files.isDirectory(folder)) {
            return Optional.empty();
        }

        final Path licenseFile = folder.resolve(LICENSE_FILE);
        if(!Files.isRegularFile(licenseFile)) {
            throw new IllegalStateException("The Node.js of the release has no licence file " + licenseFile + ".");
        }

        final Path sbom = folder.resolve(SBOM_FILE);
        if(!Files.isRegularFile(sbom)) {
            throw new IllegalStateException("The Node.js of the release has no SBOM " + sbom + ".");
        }

        final String json = Files.readString(sbom);
        final List<SbomComponent> components = CreditsFiles.readSbom(json);
        if(components.size() != 1) {
            throw new IllegalStateException("The SBOM " + sbom + " of Node.js lists " + components.size()
                                            + " components instead of one.");
        }

        final SbomComponent node = components.getFirst();
        if(node.licenseIds().isEmpty() || !node.licenseNames().isEmpty()) {
            throw new IllegalStateException("The Node.js " + node.version() + " of the release states no licence "
                                            + "as an SPDX id, or one by name or as an expression: "
                                            + node.licenseNames() + ".");
        }

        return Optional.of(node);
    }
}
