package de.evoal.core.arff;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.core.api.dynamic.EClassProvider;
import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.core.junit.resources.ResourceUtils;
import de.evoal.languages.model.ddl.DataDescriptionModule;
import de.evoal.models.core.ecore.Space;

/**
 * The test data {@code missing/}: a real {@code x:0}, an integer {@code n}, a boolean {@code b}
 *   and a string {@code s}. The ARFF file has a row of missing values and a row with 0 and an
 *   empty string.
 */
public final class MissingValuesData {
    /**
     * The header of {@code missing/input.arff}.
     */
    public static final String HEADER = """
            @relation missing
            @attribute 'x:0' numeric
            @attribute n numeric
            @attribute b {false,true}
            @attribute s string
            @data
            """;

    public final EStructuralFeature b;

    /**
     * The folder with {@code missing/input.arff}.
     */
    public final Path folder;

    public final EStructuralFeature n;
    public final EStructuralFeature s;
    public final Space space;
    public final EStructuralFeature x;

    /**
     * @param folder A temporary folder of the test, which gets {@code missing/input.arff}.
     */
    public MissingValuesData(final Path folder) throws IOException {
        final DataDescriptionModule model = LanguageHelper.loadFromClasspath("missing/specification.ddl");
        final EClass eClass = new EClassProvider().eClassFor(model);
        space = new Space(eClass);
        x = space.find("x:0").orElseThrow();
        n = space.find("n").orElseThrow();
        b = space.find("b").orElseThrow();
        s = space.find("s").orElseThrow();

        this.folder = folder;
        final File target = folder.toFile();
        final ClassLoader classLoader = getClass().getClassLoader();
        ResourceUtils.unpack(classLoader, target, "missing/input.arff");
    }

    /**
     * Writes an ARFF file with the attributes of {@code missing/input.arff} and the given rows.
     */
    public File arff(final String name, final String... rows) throws IOException {
        final String data = String.join("\n", rows);

        return file(name, HEADER + data + "\n");
    }

    /**
     * Writes a file with the given text.
     */
    public File file(final String name, final String text) throws IOException {
        final Path file = folder.resolve(name);
        Files.writeString(file, text);

        return file.toFile();
    }

    /**
     * @return The file {@code missing/input.arff}.
     */
    public File input() {
        final Path input = folder.resolve("missing/input.arff");

        return input.toFile();
    }
}
