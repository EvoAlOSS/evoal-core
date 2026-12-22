package de.evoal.surrogate.simple.identity;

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
 * The reader of the identity reads the frozen model file of its current format revision (see
 *   {@link FrozenModelFiles}).
 */
public class IdentityFunctionPSONReaderTest {
    private final FrozenModelFiles files = new FrozenModelFiles();

    @Nested
    @DisplayName("given the frozen identity of revision 1 from (x:0, x:1) to (y:0, y:1)")
    class FrozenModelFile {
        @Test
        public void theReaderReadsItsRevision() {
            // when / then: a raised revision needs a new frozen file
            Assertions.assertEquals(1, new IdentityFunctionPSONReader().getFormatRevision());
        }

        @ParameterizedTest
        @CsvSource({"1.5, -2.0", "0.0, 0.0", "-0.25, 1e6"})
        public void itPredictsTheInputs(final double x0Value, final double x1Value) throws URISyntaxException {
            // given
            final ModelFunction function = files.load(new IdentityFunctionPSONReader(), "identity-revision-1.pson",
                                                      files.getTwoInputs(), files.getTwoOutputs());

            // when
            final TypedEObject output = files.predict(function, x0Value, x1Value);

            // then
            Assertions.assertEquals(x0Value, output.eGetAsDouble(files.getY0()));
            Assertions.assertEquals(x1Value, output.eGetAsDouble(files.getY1()));
        }
    }
}
