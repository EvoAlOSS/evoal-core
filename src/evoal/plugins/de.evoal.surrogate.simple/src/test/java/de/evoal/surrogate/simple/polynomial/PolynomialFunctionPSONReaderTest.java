package de.evoal.surrogate.simple.polynomial;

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
 * The reader of the polynomial regression reads the frozen model file of its current format revision (see
 *   {@link FrozenModelFiles}).
 */
public class PolynomialFunctionPSONReaderTest {
    private final FrozenModelFiles files = new FrozenModelFiles();

    /**
     * The cubic polynomial learned from y = sin(x) + 0.25x² at x = -2, -1.5, ..., 2.
     */
    @Nested
    @DisplayName("given the frozen polynomial regression of revision 1")
    class FrozenModelFile {
        @Test
        public void theReaderReadsItsRevision() {
            // when / then: a raised revision needs a new frozen file
            Assertions.assertEquals(1, new PolynomialFunctionPSONReader().getFormatRevision());
        }

        @ParameterizedTest
        @CsvSource({
            "-3.0, 2.815342440193076",
            "-1.25, -0.5640978217340586",
            "0.0, 1.4802973661668753E-16",
            "0.3, 0.3081908848826276",
            "1.75, 1.7661572783859387",
            "4.0, -0.33863975536936525"
        })
        public void itPredictsTheStoredValues(final double x0Value, final double expected)
                throws URISyntaxException {
            // given
            final ModelFunction function = files.load(new PolynomialFunctionPSONReader(),
                                                      "polynomial-revision-1.pson", files.getOneInput(),
                                                      files.getOneOutput());

            // when
            final TypedEObject output = files.predict(function, x0Value, 0.0);

            // then
            Assertions.assertEquals(expected, output.eGetAsDouble(files.getY0()));
        }
    }
}
