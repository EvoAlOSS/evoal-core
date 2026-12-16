package de.evoal.core.main.credits;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;

public class ReleaseNodeTest {
    /**
     * The folder of the release.
     */
    @TempDir
    private Path releaseFolder;

    /**
     * @return The message of the exception with which reading Node.js fails.
     */
    private String readFailure() {
        final Executable read = () -> ReleaseNode.read(releaseFolder);
        final IllegalStateException exception = Assertions.assertThrows(IllegalStateException.class, read);

        return exception.getMessage();
    }

    @Nested
    @DisplayName("given a release without Node.js")
    public class GivenAReleaseWithoutNode {
        @Test
        public void theReleaseHasNoNode() throws IOException {
            // when
            final Optional<SbomComponent> node = ReleaseNode.read(releaseFolder);

            // then
            Assertions.assertEquals(Optional.empty(), node);
        }

        @Test
        public void aFileNamedNodeIsNoNode() throws IOException {
            // given
            final Path file = releaseFolder.resolve(ReleaseNode.FOLDER);
            Files.writeString(file, "not a folder");

            // when
            final Optional<SbomComponent> node = ReleaseNode.read(releaseFolder);

            // then
            Assertions.assertEquals(Optional.empty(), node);
        }
    }

    @Nested
    @DisplayName("given a release with Node.js")
    public class GivenAReleaseWithNode {
        @BeforeEach
        public void writeNode() throws IOException {
            TestNode.write(releaseFolder, "26.15.0", "MIT");
        }

        @Test
        public void aLicenceByNameIsRejected() throws IOException {
            // given
            final String licenses = "[{\"license\": {\"name\": \"The MIT License\"}}]";
            final String component = TestNode.component("26.15.0", licenses);
            TestNode.writeSbom(releaseFolder, List.of(component));

            // when
            final String message = readFailure();

            // then
            final boolean namesLicence = message.contains("[The MIT License]");
            Assertions.assertTrue(namesLicence, message);
        }

        @Test
        public void aComponentWithoutLicenceIsRejected() throws IOException {
            // given
            final String component = TestNode.component("26.15.0", "[]");
            TestNode.writeSbom(releaseFolder, List.of(component));

            // when
            final String message = readFailure();

            // then
            Assertions.assertEquals("The Node.js 26.15.0 of the release states no licence as an SPDX id, or one by "
                                    + "name or as an expression: [].", message);
        }

        @Test
        public void aMissingLicenceFileIsRejected() throws IOException {
            // given
            final Path licenseFile = releaseFolder.resolve("node/LICENSE");
            Files.delete(licenseFile);

            // when
            final String message = readFailure();

            // then
            Assertions.assertEquals("The Node.js of the release has no licence file " + licenseFile + ".", message);
        }

        @Test
        public void aMissingSbomIsRejected() throws IOException {
            // given
            final Path sbom = releaseFolder.resolve("node/sbom.json");
            Files.delete(sbom);

            // when
            final String message = readFailure();

            // then
            Assertions.assertEquals("The Node.js of the release has no SBOM " + sbom + ".", message);
        }

        @Test
        public void anSbomWithTwoComponentsIsRejected() throws IOException {
            // given
            final String licenses = TestLanguageServer.licensesWithId("MIT");
            final String component = TestNode.component("26.15.0", licenses);
            TestNode.writeSbom(releaseFolder, List.of(component, component));

            // when
            final String message = readFailure();

            // then
            final boolean namesCount = message.endsWith(" of Node.js lists 2 components instead of one.");
            Assertions.assertTrue(namesCount, message);
        }

        @Test
        public void nodeIsTheComponentOfItsSbom() throws IOException {
            // when
            final SbomComponent node = ReleaseNode.read(releaseFolder)
                                                  .orElseThrow();

            // then
            Assertions.assertEquals("Node.js", node.name());
            Assertions.assertEquals("26.15.0", node.version());
            Assertions.assertEquals(List.of("MIT"), node.licenseIds());
            Assertions.assertEquals("https://nodejs.org/", node.website());
            Assertions.assertEquals("node/LICENSE", ReleaseNode.licenseFile());
        }
    }
}
