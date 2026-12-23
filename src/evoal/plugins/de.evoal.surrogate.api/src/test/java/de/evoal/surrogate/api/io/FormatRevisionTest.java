package de.evoal.surrogate.api.io;

import java.util.List;
import java.util.Optional;
import java.util.SortedSet;
import java.util.TreeSet;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * The model type and the format revision that the model information of a model file names, read without its state.
 */
public class FormatRevisionTest {
    private static final String MODEL = "de.evoal.test.ml.constant";

    private static JsonNode information(final String json) {
        return JsonMapper.builder()
                         .build()
                         .readTree(json);
    }

    @Nested
    @DisplayName("given model information")
    class ModelInformation {
        @Test
        public void theRevisionAndTheModelTypeAreRead() {
            // given
            final JsonNode information = information("{\"formatRevision\":3,\"name\":\"" + MODEL + "\"}");

            // when
            final FormatRevision revision = FormatRevision.of(information);

            // then
            Assertions.assertEquals(new FormatRevision(MODEL, 3), revision);
        }

        @ParameterizedTest
        @ValueSource(strings = {"{\"name\":\"" + MODEL + "\"}", "{\"formatRevision\":null,\"name\":\"" + MODEL + "\"}"})
        public void withoutRevisionItIsTheFirst(final String json) {
            // when
            final FormatRevision revision = FormatRevision.of(information(json));

            // then
            Assertions.assertEquals(new FormatRevision(MODEL, 1), revision);
        }

        @Test
        public void aRevisionThatIsNoIntegerIsAnError() {
            // given
            final JsonNode information = information("{\"formatRevision\":\"2\",\"name\":\"" + MODEL + "\"}");

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                    () -> FormatRevision.of(information));

            // then
            Assertions.assertEquals("The 'formatRevision' of the model information is no integer: \"2\".",
                                    e.getMessage());
        }

        @Test
        public void informationWithoutNameIsAnError() {
            // given
            final JsonNode information = information("{\"formatRevision\":1}");

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                    () -> FormatRevision.of(information));

            // then
            Assertions.assertEquals("The model information has no 'name'.", e.getMessage());
        }
    }

    @Nested
    @DisplayName("given the revisions that a reader reads")
    class ReadableRevisions {
        @Test
        public void aReadableRevisionPasses() {
            // given
            final SortedSet<Integer> readable = new TreeSet<>(List.of(1, 2));
            final FormatRevision revision = new FormatRevision(MODEL, 2);

            // when / then
            Assertions.assertDoesNotThrow(() -> revision.requireReadable("model in memory", readable));
        }

        @Test
        public void anotherRevisionNamesTheModelTheTypeAndTheRevisions() {
            // given
            final SortedSet<Integer> readable = new TreeSet<>(List.of(2));

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                    () -> new FormatRevision(MODEL, 1).requireReadable("model in memory", readable));

            // then
            Assertions.assertEquals("The model in memory stores the model type '" + MODEL + "' in the format "
                                    + "revision 1, but EvoAl reads it in the revision 2. Train the model again.",
                                    e.getMessage());
        }

        @Test
        public void theAdviceOfTheReaderIsAppended() {
            // given
            final SortedSet<Integer> readable = new TreeSet<>(List.of(2));
            final FormatRevision revision = new FormatRevision(MODEL, 1);

            // when
            final IllegalStateException e = Assertions.assertThrows(IllegalStateException.class,
                    () -> revision.requireReadable("model in memory", readable,
                                                   stored -> Optional.of("Revision " + stored + " needs a step.")));

            // then
            Assertions.assertEquals("The model in memory stores the model type '" + MODEL + "' in the format "
                                    + "revision 1, but EvoAl reads it in the revision 2. Train the model again. "
                                    + "Revision 1 needs a step.", e.getMessage());
        }
    }
}
