package de.evoal.core.api.languages.paths;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Parsing the text of path expressions into {@link Path}s, and the positions of syntax errors.
 */
public class PathParserTest {
    private static void assertError(final String text, final int offset, final String problem) {
        final PathException e = Assertions.assertThrows(PathException.class, () -> PathParser.parse(text));

        Assertions.assertEquals(offset, e.getOffset(), e.getMessage());
        Assertions.assertTrue(e.getMessage().contains(problem), e.getMessage());
    }

    @Nested
    @DisplayName("given a well-formed path expression")
    public class GivenAWellFormedExpression {
        @Test
        public void aDescendantsStepIsAStepBetweenTheOthers() {
            // given
            final Path expected = new Path.Sequence(List.of(new Path.Root(), new Path.Descendants(),
                                                            new Path.TypeFilter("count-criterion", false, 3)));

            // when
            final Path path = PathParser.parse("//[count-criterion]");

            // then
            Assertions.assertEquals(expected, path);
        }

        @Test
        public void aGroupAfterAStepIsRepeated() {
            // given
            final Path expected = new Path.Sequence(List.of(
                    new Path.Root(),
                    new Path.Child("algorithm"),
                    new Path.Sequence(List.of(
                            new Path.Child("stopping-criteria"),
                            new Path.Repetition(new Path.Sequence(List.of(new Path.TypeFilter("any-of", false, 30),
                                                                          new Path.Child("criteria"))), false),
                            new Path.TypeFilter("iteration-count", false, 49)))));

            // when
            final Path path = PathParser.parse("/algorithm/stopping-criteria([any-of]/criteria)*[iteration-count]");

            // then
            Assertions.assertEquals(expected, path);
        }

        @Test
        public void aRepetitionAtLeastOnceIsARepetition() {
            // given
            final Path expected = new Path.Repetition(new Path.Child("criteria"), true);

            // when
            final Path path = PathParser.parse("(criteria)+");

            // then
            Assertions.assertEquals(expected, path);
        }

        @Test
        public void aKeywordInQuotesIsATypeName() {
            // given
            final Path expected = new Path.TypeFilter("exactly", false, 1);

            // when
            final Path path = PathParser.parse("['exactly']");

            // then
            Assertions.assertEquals(expected, path);
        }

        @Test
        public void anExactFilterKeepsOnlyTheTypeName() {
            // given
            final Path expected = new Path.Sequence(List.of(new Path.Parent(),
                                                            new Path.TypeFilter("basic-mover", true, 12)));

            // when
            final Path path = PathParser.parse("..[exactly  basic-mover]");

            // then
            Assertions.assertEquals(expected, path);
        }

        @Test
        public void quotedNamesMeanTheSameAsUnquotedOnes() {
            // when
            final Path unquoted = PathParser.parse("../maximum-iterations");
            final Path quoted = PathParser.parse("../'maximum-iterations'");

            // then
            Assertions.assertEquals(unquoted, quoted);
        }

        @Test
        public void theRootAloneIsAPath() {
            // when
            final Path path = PathParser.parse("/");

            // then
            Assertions.assertEquals(new Path.Root(), path);
        }

        @Test
        public void whitespaceBetweenTokensIsIgnored() {
            // when
            final Path compact = PathParser.parse("../mover");
            final Path spaced = PathParser.parse(" .. / mover ");

            // then
            Assertions.assertEquals(compact, spaced);
        }

        @Test
        public void unionsSeparateTheirAlternatives() {
            // given
            final Path expected = new Path.Union(List.of(
                    new Path.Sequence(List.of(new Path.Parent(), new Path.TypeFilter("bit-chromosome", false, 3))),
                    new Path.Sequence(List.of(new Path.Parent(), new Path.TypeFilter("gray-chromosome", false, 24)))));

            // when
            final Path path = PathParser.parse("..[bit-chromosome] | ..[gray-chromosome]");

            // then
            Assertions.assertEquals(expected, path);
        }
    }

    @Nested
    @DisplayName("given a malformed path expression")
    public class GivenAMalformedExpression {
        @Test
        public void anUnexpectedCharacterIsRejected() {
            assertError("mover)", 5, "unexpected ')'");
        }

        @Test
        public void anUnclosedFilterIsRejected() {
            assertError("..[mover", 8, "expected ']'");
        }

        @Test
        public void anUnclosedQuoteIsRejected() {
            assertError("'maximum", 0, "the quoted name is not closed");
        }

        @Test
        public void aTrailingSeparatorIsRejected() {
            assertError("../mover/", 9, "expected a step");
        }
    }
}
