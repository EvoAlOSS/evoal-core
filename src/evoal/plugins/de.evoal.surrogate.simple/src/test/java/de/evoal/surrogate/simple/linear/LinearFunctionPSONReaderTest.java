package de.evoal.surrogate.simple.linear;

import java.net.URISyntaxException;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import de.evoal.models.core.ecore.TypedEObject;
import de.evoal.surrogate.api.function.ModelFunction;
import de.evoal.surrogate.simple.FrozenModelFiles;

/**
 * The reader of the linear regression reads the frozen model file of its current format revision (see
 *   {@link FrozenModelFiles}).
 */
public class LinearFunctionPSONReaderTest {
    private final FrozenModelFiles files = new FrozenModelFiles();

    /**
     * The line learned from y = 0.5 + 2x + 0.1x² at x = -2, -1.5, ..., 2.
     */
    @Nested
    @DisplayName("given the frozen linear regression of revision 1")
    class FrozenModelFile {
        @Test
        public void theReaderReadsItsRevision() {
            // when / then: a raised revision needs a new frozen file
            Assertions.assertEquals(1, new LinearFunctionPSONReader().getFormatRevision());
        }

        @ParameterizedTest
        @CsvSource({
            "-3.0, -5.333333333333333",
            "-1.25, -1.8333333333333333",
            "0.0, 0.6666666666666667",
            "0.3, 1.2666666666666666",
            "1.75, 4.166666666666667",
            "4.0, 8.666666666666666"
        })
        public void itPredictsTheStoredValues(final double x0Value, final double expected)
                throws URISyntaxException {
            // given
            final ModelFunction function = files.load(new LinearFunctionPSONReader(), "linear-revision-1.pson",
                                                      files.getOneInput(), files.getOneOutput());

            // when
            final TypedEObject output = files.predict(function, x0Value, 0.0);

            // then
            Assertions.assertEquals(expected, output.eGetAsDouble(files.getY0()));
        }
    }
}
