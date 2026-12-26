package de.evoal.core.main.credits;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

public class LiteratureTextReaderTest {
    private static void assertProblem(final String expected, final String text) {
        final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                   () -> LiteratureTextReader.read(text));
        Assertions.assertEquals(expected, e.getMessage());
    }

    private static LiteratureTextReader.Citation citation(final String definition, final String... keys) {
        return new LiteratureTextReader.Citation(definition, List.of(keys));
    }

    @Nested
    @DisplayName("given annotations before the definitions of a module")
    public class GivenAnnotationsOfDefinitions {
        @Test
        public void allOfThemCountForTypesEnumerationsAndFunctionsButNotForConstants() {
            // given
            final String text = """
                    import "definitions" from 'de.evoal.core.constraints';

                    module de.example {
                        @Literature { keys := ["a"]; }
                        abstract type base {}

                        @Literature { keys := ["b"]; }
                        type derived extends de.example.base { 'value' : integer := 2 * (3 + 4); }

                        @Literature { keys := ["e"]; }
                        final type leaf extends de.example.derived {}

                        const instance base 'constant' := base { 'value' := [1, 2.5 k]; };

                        @Literature { keys := ["c"]; }
                        ordinal enum size ( small, 'large' );

                        @Literature { keys := ["d"]; }
                        def instance de.example.base 'create'(array data features, real factor);

                        type plain {}
                    }
                    """;

            // when
            final List<LiteratureTextReader.Citation> citations = LiteratureTextReader.read(text);

            // then
            final List<LiteratureTextReader.Citation> expected = List.of(citation("de.example.base", "a"),
                                                                         citation("de.example.derived", "b"),
                                                                         citation("de.example.leaf", "e"),
                                                                         citation("de.example.size", "c"),
                                                                         citation("de.example.create", "d"));
            Assertions.assertEquals(expected, citations);
        }

        @Test
        public void annotationsOfAttributesAndParametersDoNotCount() {
            // given
            final String text = """
                    module de.example {
                        type outer {
                            @Literature { keys := ["attribute"]; }
                            'value' : integer;
                        }

                        def void call(@Literature { keys := ["parameter"]; } integer value);
                    }
                    """;

            // when
            final List<LiteratureTextReader.Citation> citations = LiteratureTextReader.read(text);

            // then
            Assertions.assertEquals(List.of(), citations);
        }

        @Test
        public void onlyTheStringsOfTheKeysOfALiteratureAnnotationCount() {
            // given
            final String text = """
                    module de.example {
                        @Requires { keys := ["of-requires"]; }
                        @Literature { 'note' := "no key"; keys := ["a", "b", "a"]; }
                        @Literature { 'keys' := ["c"]; }
                        @Excludes { 'nested' := Literature { keys := ["nested"]; }; }
                        type several {}

                        @Literature { keys := []; }
                        type none {}
                    }
                    """;

            // when
            final List<LiteratureTextReader.Citation> citations = LiteratureTextReader.read(text);

            // then
            Assertions.assertEquals(List.of(citation("de.example.several", "a", "b", "c")), citations);
        }
    }

    @Nested
    @DisplayName("given names with quotes and dots")
    public class GivenNames {
        @Test
        public void aQuotedKeywordIsAName() {
            // given
            final String text = """
                    module de.'module'.x {
                        @Literature { keys := ["a"]; }
                        type 'type' { 'type' : integer; 'def' : integer; }
                    }
                    """;

            // when
            final List<LiteratureTextReader.Citation> citations = LiteratureTextReader.read(text);

            // then
            Assertions.assertEquals(List.of(citation("de.module.x.type", "a")), citations);
        }

        @Test
        public void theLastSegmentOfTheTypeOfAnAnnotationDecides() {
            // given
            final String text = """
                    module 'de.example' {
                        @de.evoal.core.constraints.Literature { keys := ["a"]; }
                        @'de.evoal.core.constraints'.'Literature' { keys := ["b"]; }
                        @'de.evoal.core.constraints.Literature' { keys := ["c"]; }
                        @Literature.other { keys := ["d"]; }
                        @'MyLiterature' { keys := ["e"]; }
                        type 'qualified-annotations' {}
                    }
                    """;

            // when
            final List<LiteratureTextReader.Citation> citations = LiteratureTextReader.read(text);

            // then
            Assertions.assertEquals(List.of(citation("de.example.qualified-annotations", "a", "b", "c")), citations);
        }
    }

    @Nested
    @DisplayName("given comments and strings")
    public class GivenCommentsAndStrings {
        @Test
        public void bracesQuotesAndAnnotationsInThemDoNotCount() {
            // given
            final String text = """
                    /* module de.other { " ' */
                    // module de.other { " '
                    module de.example { /** @Literature { keys := ["comment"]; } ' " **/
                        // @Literature { keys := ["line"]; }
                        @Literature { keys := [ /* "b", */ "a" ]; } // } "
                        type first { 'text' : string := "} // /* ' @"; }

                        @Literature { keys := ["c"]; }
                        type 'a } { " name' {}
                    }
                    """;

            // when
            final List<LiteratureTextReader.Citation> citations = LiteratureTextReader.read(text);

            // then
            final List<LiteratureTextReader.Citation> expected
                    = List.of(citation("de.example.first", "a"), citation("de.example.a } { \" name", "c"));
            Assertions.assertEquals(expected, citations);
        }

        @Test
        public void commentsAndWhitespaceMayFollowTheModule() {
            // given
            final String text = """
                    module de.example {
                        @Literature { keys := ["a"]; }
                        type first {}
                    }

                    /* module de.other { } */
                    // type last {}
                    """;

            // when
            final List<LiteratureTextReader.Citation> citations = LiteratureTextReader.read(text);

            // then
            Assertions.assertEquals(List.of(citation("de.example.first", "a")), citations);
        }

        @Test
        public void theEscapesOfAStringBecomeTheirCharacters() {
            // given: the text block holds a backslash for each pair of them
            final String text = """
                    module de.example {
                        @Literature { keys := ["a\\"b", "c\\\\", "\\u0041$1", "d\\te"]; }
                        type escapes {}
                    }
                    """;

            // when
            final List<LiteratureTextReader.Citation> citations = LiteratureTextReader.read(text);

            // then
            Assertions.assertEquals(List.of(citation("de.example.escapes", "a\"b", "c\\", "A$1", "d\te")), citations);
        }
    }

    @Nested
    @DisplayName("given a text that the reader cannot follow")
    public class GivenAnUnfinishedText {
        @Test
        public void aMissingModuleNameIsNamed() {
            assertProblem("it has no 'module <name> {'", "");
            assertProblem("it has no 'module <name> {'", "import \"definitions\" from 'a.b';");
            assertProblem("it has no 'module <name> {'", "module { type a {} }");
            assertProblem("it has no 'module <name> {'", "module de.example type a {}");
        }

        @Test
        public void anUnclosedBraceIsNamed() {
            assertProblem("the '{' in line 1 is not closed", "module a {\n type b {}\n");
            assertProblem("the '{' in line 2 is not closed", "module a {\n type b {\n");
            assertProblem("the '{' in line 2 is not closed", "module a {\n @Literature { keys := [\"b\"];\n");
            assertProblem("the '(' in line 2 is not closed", "module a {\n def void b(integer c;\n");
        }

        @Test
        public void anUnclosedCommentIsNamed() {
            assertProblem("the comment that starts in line 2 is not closed", "module a {\n /* type b {} }");
        }

        @Test
        public void anUnclosedStringOrNameIsNamed() {
            assertProblem("the string that starts in line 2 is not closed",
                          "module a {\n @Literature { keys := [\"b]; }\n type c {} }");
            assertProblem("the name in quotes that starts in line 2 is not closed", "module a {\n type 'b {} }");
        }

        @Test
        public void textAfterTheModuleIsNamed() {
            assertProblem("there is text after the end of the module in line 3",
                          "module a {\n type b {} }\n @Literature { keys := [\"c\"]; }\n type d {}\n}\n");
            assertProblem("there is text after the end of the module in line 2", "module a {}\nmodule b {}");
            assertProblem("there is text after the end of the module in line 3", "module a {}\n/* b */\n'c'");
            assertProblem("there is text after the end of the module in line 1", "module a {}}");
            assertProblem("there is text after the end of the module in line 1", "module a {};");
        }
    }
}
