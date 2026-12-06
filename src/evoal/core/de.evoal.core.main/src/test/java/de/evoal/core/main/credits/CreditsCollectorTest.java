package de.evoal.core.main.credits;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

public class CreditsCollectorTest {
    /**
     * The credits of {@link TestInstallation#example(Path)}.
     */
    private InstalledCredits credits;

    @TempDir
    private Path temporaryFolder;

    @BeforeEach
    public void collectCredits() throws IOException {
        final TestInstallation installation = TestInstallation.example(temporaryFolder);
        final Path coreFolder = installation.folder("modules");

        credits = CreditsCollector.collect(installation.jars(), coreFolder);
    }

    @Nested
    @DisplayName("given the credits of an example installation")
    public class GivenTheCreditsOfAnInstallation {
        @Test
        public void aLibraryInsideAJarAppearsWithItsContainer() {
            // when
            final InstalledLibrary shared = credits.libraries().get(2);

            // then
            final List<String> contained = shared.contained()
                                                 .stream()
                                                 .map(component -> component.coordinates() + " "
                                                                   + component.licenseIds())
                                                 .toList();

            Assertions.assertEquals(List.of("org.example:inner-lib [BSD-3-Clause]"), contained);
        }

        @Test
        public void aLibraryUsedBySeveralModulesAppearsOnce() {
            // when
            final InstalledLibrary shared = credits.libraries().get(2);

            // then
            Assertions.assertEquals(List.of(new LibraryUse("core", "Shares things."),
                                            new LibraryUse("other", "Shares more.")),
                                    shared.uses());
            Assertions.assertEquals(List.of("Apache-2.0"), shared.licenses());
            Assertions.assertEquals("https://example.org/shared-lib", shared.website());
        }

        @Test
        public void theLicenceAndCitationsChosenByAPluginAreUsed() {
            // when
            final InstalledLibrary pluginLibrary = credits.libraries().get(1);

            // then
            Assertions.assertEquals(List.of("EPL-2.0"), pluginLibrary.licenses());
            Assertions.assertEquals(List.of(new LibraryUse("arff", "Reads files.")), pluginLibrary.uses());
            Assertions.assertEquals("paper", pluginLibrary.citations().get(0).key());
            Assertions.assertEquals("native", pluginLibrary.bundled().get(0).name());
        }

        @Test
        public void bundledCodeAppearsWithItsModule() {
            // when
            final InstalledModule suite = credits.modules().get(3);

            // then
            Assertions.assertEquals(List.of(new BundledCredits("ported benchmark",
                                                               List.of("BSD-2-Clause"),
                                                               "https://example.org/benchmark",
                                                               "Copyright 2013, Jane Doe"),
                                            new BundledCredits("solver",
                                                               List.of("GPL-3.0-or-later"),
                                                               null,
                                                               "Copyright 2001, John Doe")),
                                    suite.bundled());
            Assertions.assertEquals(List.of(), credits.modules().get(0).bundled());
        }

        @Test
        public void aLicenceNamedInTheCreditsReplacesTheOneOfTheSbom() {
            // when
            final InstalledLibrary gplLibrary = credits.libraries().get(0);

            // then
            Assertions.assertEquals(List.of("GPL-3.0-or-later"), gplLibrary.licenses());
        }

        @Test
        public void evoalComponentsAreNoThirdPartyLibraries() {
            // when
            final List<String> names = credits.evoalComponents()
                                              .stream()
                                              .map(SbomComponent::name)
                                              .toList();

            // then
            Assertions.assertEquals(List.of("language", "binding"), names);
        }

        @Test
        public void theLibrariesAreSortedByName() {
            // when
            final List<String> names = credits.libraries()
                                              .stream()
                                              .map(library -> library.component().name())
                                              .toList();

            // then
            Assertions.assertEquals(List.of("gpl-lib", "plugin-lib", "shared-lib"), names);
        }

        @Test
        public void theModulesStartWithCore() {
            // when
            final List<String> names = credits.modules()
                                              .stream()
                                              .map(InstalledModule::name)
                                              .toList();

            // then
            Assertions.assertEquals(List.of("core", "arff", "other", "suite"), names);
            Assertions.assertEquals("evoal", credits.modules().get(0).citations().get(0).key());
            Assertions.assertEquals("2.0", credits.modules().get(0).component().version());
        }
    }
}
