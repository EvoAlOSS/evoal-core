package de.evoal.core.main.credits;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

public class BibTeXParserTest {
    /**
     * @return The message of the exception that parsing the text throws.
     */
    private static String errorOf(final String text) {
        final IllegalArgumentException exception = Assertions.assertThrows(IllegalArgumentException.class,
                                                                           () -> BibTeXParser.parse(text));

        return exception.getMessage();
    }

    @Nested
    @DisplayName("given well-formed BibTeX text")
    public class GivenWellFormedText {
        @Test
        public void theEntriesHaveTheirFieldsInOrder() {
            // given
            final String text = """
                    % comment before the entries
                    @Article{hall2009,
                        author  = {Mark Hall and Eibe Frank},
                        title   = "The {WEKA} Data Mining Software:
                                   An Update",
                        year    = 2009,
                    }

                    @misc{other, title = {Nested {braces} stay}}
                    """;

            // when
            final List<BibTeXEntry> entries = BibTeXParser.parse(text);

            // then
            Assertions.assertEquals(2, entries.size());

            final BibTeXEntry first = entries.get(0);
            Assertions.assertEquals("article", first.type());
            Assertions.assertEquals("hall2009", first.key());
            Assertions.assertEquals(Map.of("author", "Mark Hall and Eibe Frank",
                                           "title", "The {WEKA} Data Mining Software: An Update",
                                           "year", "2009"),
                                    first.fields());
            final Set<String> fieldNames = first.fields().keySet();
            final List<String> orderedFieldNames = List.copyOf(fieldNames);
            Assertions.assertEquals(List.of("author", "title", "year"), orderedFieldNames);

            final BibTeXEntry second = entries.get(1);
            Assertions.assertEquals("Nested {braces} stay", second.fields().get("title"));
        }

        @Test
        public void aTextOfOnlyACommentHasNoEntries() {
            // when
            final List<BibTeXEntry> entries = BibTeXParser.parse("  % only a comment\n");

            // then
            Assertions.assertEquals(List.of(), entries);
        }
    }

    @Nested
    @DisplayName("given malformed BibTeX text")
    public class GivenMalformedText {
        @Test
        public void anUnclosedBraceIsRejected() {
            // when
            final String message = errorOf("@misc{key, title = {A {B}");

            // then
            Assertions.assertTrue(message.contains("not closed"), message);
        }

        @Test
        public void aFieldSetTwiceIsRejected() {
            // when
            final String message = errorOf("@misc{key, title = {A}, Title = {B}}");

            // then
            Assertions.assertTrue(message.contains("'title' is set twice"), message);
        }

        @Test
        public void aKeyUsedTwiceIsRejectedWithItsLine() {
            // when
            final String message = errorOf("@misc{key, title = {A}}\n@misc{key, title = {B}}");

            // then
            Assertions.assertEquals("Line 2: The key 'key' is used twice.", message);
        }

        @Test
        public void anUnclosedEntryIsRejected() {
            // when
            final String message = errorOf("@misc{key, title = {A}");

            // then
            Assertions.assertTrue(message.contains("Expected '}', but found the end of the text"), message);
        }

        @Test
        public void aConcatenationIsRejected() {
            // when
            final String message = errorOf("@misc{key, title = {A} # {B}}");

            // then
            Assertions.assertTrue(message.contains("'#'"), message);
        }

        @Test
        public void aStringDefinitionIsRejected() {
            // when
            final String message = errorOf("@string{weka = {Weka}}");

            // then
            Assertions.assertTrue(message.contains("'@string' is not supported"), message);
        }

        @Test
        public void textOutsideOfEntriesIsRejected() {
            // when
            final String message = errorOf("@misc{key, title = {A}}\nstray text");

            // then
            Assertions.assertTrue(message.startsWith("Line 2: Unexpected text"), message);
        }
    }
}
