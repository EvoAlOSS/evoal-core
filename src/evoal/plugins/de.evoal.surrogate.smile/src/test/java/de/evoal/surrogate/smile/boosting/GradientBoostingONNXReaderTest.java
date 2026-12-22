package de.evoal.surrogate.smile.boosting;

import java.net.URISyntaxException;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import de.evoal.surrogate.api.function.PredictionInterval.Interval;
import de.evoal.surrogate.api.io.onnx.IntervalONNXFunction;
import de.evoal.surrogate.smile.FrozenModelFiles;

/**
 * The reader of a {@code 'gradient-boosting'} model reads the frozen ONNX model file of its current format revision
 *   (see {@link FrozenModelFiles}).
 */
public class GradientBoostingONNXReaderTest {
    /**
     * The frozen model of 10 trees (median, shrinkage 0.3, depth 3, 4 nodes, node size 3, coverage 0.8, seed 42)
     *   learned from y = sin(3x) + 0.1 cos(17x) at x = 0, 0.05, ..., 1.
     */
    @Nested
    @DisplayName("given the frozen gradient boosting model of revision 1")
    class FrozenModelFile {
        private final FrozenModelFiles files = new FrozenModelFiles();

        @Test
        public void theReaderReadsItsRevision() {
            // when / then: a raised revision needs a new frozen file
            Assertions.assertEquals(1, new GradientBoostingONNXReader().getFormatRevision());
        }

        @ParameterizedTest
        @CsvSource({
            "-0.5, 0.22882954500987346, 0.10274254614967739, 0.6561682244290914",
            "0.0, 0.22882954500987346, 0.10274254614967739, 0.6561682244290914",
            "0.2, 0.4692045841292799, 0.4451784839552197, 0.6561682244290914",
            "0.45, 0.7959759860909779, 0.6101609511391797, 0.9966360086758298",
            "0.7, 0.7453885081406698, 0.6101609511391797, 0.9407828963168454",
            "1.0, 0.22692971017190317, 0.10279014315607828, 0.9407828963168454",
            "1.5, 0.22692971017190317, 0.10279014315607828, 0.9407828963168454"
        })
        public void itPredictsTheStoredValuesAndIntervals(final double xValue, final double expected,
                                                          final double lower, final double upper)
                throws URISyntaxException {
            // given
            final IntervalONNXFunction function =
                    (IntervalONNXFunction) files.loadOnnx(new GradientBoostingONNXReader(),
                                                          "gradient-boosting-revision-1.onnx");

            // when
            final double prediction = files.predict(function, xValue);
            final Interval interval = function.interval(files.at(xValue), files.getY());

            // then
            FrozenModelFiles.assertClose(expected, prediction);
            FrozenModelFiles.assertClose(lower, interval.lower());
            FrozenModelFiles.assertClose(upper, interval.upper());
            Assertions.assertEquals(0.8, function.coverage(files.getY()));
        }
    }
}
