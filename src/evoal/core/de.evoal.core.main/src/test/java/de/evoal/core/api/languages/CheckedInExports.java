package de.evoal.core.api.languages;

import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Path;

/**
 * The exports of {@code evoal-lang} that are checked in with the tests ({@code ci/export-test-models.md}).
 */
final class CheckedInExports {
    private CheckedInExports() {
    }

    /**
     * @param name The name of the case, e.g. {@code ddl-imports}.
     * @return The folder of the checked-in export {@code de/evoal/core/exported/<name>/export}.
     */
    static Path folderOf(final String name) {
        try {
            final String resource = "de/evoal/core/exported/" + name + "/export/index.json";
            final URL index = CheckedInExports.class.getClassLoader()
                                                    .getResource(resource);

            return Path.of(index.toURI()).getParent();
        } catch(final URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }
}
