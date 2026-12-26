package de.evoal.core.main.credits;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import de.evoal.core.api.languages.LiteratureReader;

/**
 * Reads the DL annotations {@code @Literature} from the text of a DL file, for the credits check of a build,
 *   which has no Node.js for {@code evoal-lang}. During a run, {@link LiteratureReader} reads them from the
 *   models.
 * <p>
 * It splits the text into the tokens of {@code BaseLanguage.langium} ({@code src/languages-ts/language}) and
 *   follows the structure of a DL module only as far as it needs to: the name of the module and, at the top
 *   level of the module, the annotations before a type, an enumeration or a function. A file has one module,
 *   and only whitespace and comments may follow its closing brace. A brace too many would end the module early
 *   and hide the annotations after it, so text after the module is a problem. The reader does not check the
 *   file any further, which {@code evoal-lang} does.
 */
final class LiteratureTextReader {
    /**
     * An escape in a string. The group is the code of a character that is written as a Unicode escape.
     */
    private static final Pattern ESCAPE = Pattern.compile("\\\\(?:u([0-9a-fA-F]{4})|.)", Pattern.DOTALL);

    /**
     * The name of the attribute with the keys.
     */
    private static final String KEYS = "keys";

    /**
     * A token, as the terminals of {@code BaseLanguage.langium} define it. Every other character is a symbol,
     *   except a quote or the start of a comment, which are left if a string, a name or a comment is not
     *   closed.
     */
    private static final Pattern TOKEN = Pattern.compile("(?<hidden>[ \\t\\r\\n]+|/\\*.*?\\*/|//[^\\n\\r]*)"
            + "|(?<id>[a-zA-Z_][a-zA-Z_0-9]*)"
            + "|(?<number>[0-9]+(?:\\.[0-9]*)?[eE][+-]?[0-9]+|[0-9]+\\.[0-9]*(?![0-9eE])|[0-9]+(?![0-9eE]))"
            + "|(?<string>\"[^\"\\\\]*+(?:\\\\.[^\"\\\\]*+)*+\")"
            + "|(?<quoted>'[^'\\\\]*+(?:\\\\.[^'\\\\]*+)*+')"
            + "|(?<symbol>:=|(?!/\\*)[^\"'])", Pattern.DOTALL);

    /**
     * The index of the next token.
     */
    private int position = 0;

    private final String text;

    private final List<Token> tokens;

    private LiteratureTextReader(final String text) {
        this.text = text;
        this.tokens = tokensOf(text);
    }

    /**
     * @return The kind of the matched token, {@code null} for whitespace and comments.
     */
    private static Kind kindOf(final Matcher matcher) {
        if(matcher.group("hidden") != null) {
            return null;
        }

        if(matcher.group("id") != null) {
            return Kind.ID;
        }

        if(matcher.group("number") != null) {
            return Kind.NUMBER;
        }

        if(matcher.group("string") != null) {
            return Kind.STRING;
        }

        return matcher.group("quoted") != null ? Kind.QUOTED_ID : Kind.SYMBOL;
    }

    /**
     * @return The line of the offset, from 1 on.
     */
    private static long lineOf(final String text, final int offset) {
        return 1 + text.substring(0, offset)
                       .chars()
                       .filter(character -> character == '\n')
                       .count();
    }

    /**
     * @return The next token, which is read.
     */
    private Token next() {
        final Token token = peek();
        if(token.kind() != Kind.END) {
            position++;
        }

        return token;
    }

    /**
     * @return The next token, which stays the next one.
     */
    private Token peek() {
        return tokens.get(position);
    }

    /**
     * @param text The text of a DL file.
     * @return The types, enumerations and functions of its module that name keys, in the order of the file.
     * @throws IllegalArgumentException If the reader cannot follow the text: a string, a name in quotes, a
     *   comment or a brace is not closed, the module has no name, or there is text other than comments after
     *   its closing brace. The message says what is wrong.
     */
    static List<Citation> read(final String text) {
        final LiteratureTextReader reader = new LiteratureTextReader(text);

        return reader.readModule();
    }

    /**
     * Reads an annotation after its {@code @}.
     *
     * @param keys Gets its keys if it is a {@code @Literature}.
     */
    private void readAnnotation(final Set<String> keys) {
        final String type = readQualifiedName();
        final String typeName = type.substring(type.lastIndexOf('.') + 1);
        final boolean isLiterature = LiteratureReader.ANNOTATION.equals(typeName);
        final boolean hasAttributes = peek().isSymbol("{");
        if(!hasAttributes) {
            return;
        }

        if(!isLiterature) {
            skipGroup();
            return;
        }

        final Token opening = next();
        while(!peek().isSymbol("}")) {
            final Token attribute = next();
            requireOpen(attribute, opening);
            final boolean hasValue = attribute.isName() && peek().isSymbol(":=");
            if(hasValue) {
                final List<String> strings = readValue();
                if(KEYS.equals(attribute.name())) {
                    keys.addAll(strings);
                }
            }
        }

        next();
    }

    /**
     * Reads a type, an enumeration, a function or a constant after its annotations, or a single token if
     *   there is none of them.
     *
     * @return The name of the type, the enumeration or the function, {@code null} for anything else.
     */
    private String readDefinition() {
        final Token first = next();
        if(first.isKeyword("type")) {
            final String name = next().name();
            skipTo("{");
            if(peek().isSymbol("{")) {
                skipGroup();
            }

            return name;
        }

        if(first.isKeyword("enum")) {
            final String name = next().name();
            skipTo(";");

            return name;
        }

        if(first.isKeyword("def")) {
            final Token name = skipTo("(");
            skipTo(";");

            return name.name();
        }

        if(first.isKeyword("const")) {
            skipTo(";");
        }

        return null;
    }

    /**
     * @return The types, enumerations and functions of the module that name keys.
     */
    private List<Citation> readModule() {
        while(!peek().isKeyword("module") && peek().kind() != Kind.END) {
            next();
        }

        next();
        final String module = readQualifiedName();
        final Token opening = next();
        if(module.isEmpty() || !opening.isSymbol("{")) {
            throw new IllegalArgumentException("it has no 'module <name> {'");
        }

        final List<Citation> citations = new ArrayList<>();
        final Set<String> keys = new LinkedHashSet<>();
        while(!peek().isSymbol("}")) {
            requireOpen(peek(), opening);
            if(peek().isSymbol("@")) {
                next();
                readAnnotation(keys);
                continue;
            }

            // the words before the keyword of a definition belong to it
            final boolean isModifier = peek().isKeyword("abstract") || peek().isKeyword("final")
                                       || peek().isKeyword("nominal") || peek().isKeyword("ordinal");
            if(isModifier) {
                next();
                continue;
            }

            final String name = readDefinition();
            if(name != null && !keys.isEmpty()) {
                final String definition = module + "." + name;
                citations.add(new Citation(definition, List.copyOf(keys)));
            }

            keys.clear();
        }

        next();
        requireEnd(peek());

        return citations;
    }

    /**
     * @return The next name with its parts after a dot, without quotes, e.g. {@code a.b} for {@code 'a'.b} and
     *   for {@code 'a.b'}, empty if the next token is no name.
     */
    private String readQualifiedName() {
        final StringBuilder name = new StringBuilder();
        while(peek().isName()) {
            final String part = next().name();
            name.append(part);
            if(!peek().isSymbol(".")) {
                break;
            }

            next();
            name.append('.');
        }

        return name.toString().replace("'", "");
    }

    /**
     * Reads the value of an attribute up to its {@code ;}, which stays the next token.
     *
     * @return The strings in the value, also those in an array.
     */
    private List<String> readValue() {
        final int start = position;
        skipTo(";");

        return tokens.subList(start, position)
                     .stream()
                     .filter(token -> token.kind() == Kind.STRING)
                     .map(token -> textOfString(token.text()))
                     .toList();
    }

    /**
     * @param token The token after the closing brace of the module.
     * @throws IllegalArgumentException If the text does not end there.
     */
    private void requireEnd(final Token token) {
        if(token.kind() != Kind.END) {
            throw new IllegalArgumentException("there is text after the end of the module in line "
                                               + lineOf(text, token.offset()));
        }
    }

    /**
     * @param token A token inside the braces.
     * @param opening The brace that opened them.
     * @throws IllegalArgumentException If the text ends before the braces are closed.
     */
    private void requireOpen(final Token token, final Token opening) {
        if(token.kind() == Kind.END) {
            throw new IllegalArgumentException("the '" + opening.text() + "' in line "
                                               + lineOf(text, opening.offset()) + " is not closed");
        }
    }

    /**
     * Skips the next token, an opening brace, bracket or parenthesis, with everything up to the closing one.
     */
    private void skipGroup() {
        final Token opening = next();
        int depth = 1;
        while(depth > 0) {
            final Token token = next();
            requireOpen(token, opening);
            if(token.isOpening()) {
                depth++;
            } else if(token.isClosing()) {
                depth--;
            }
        }
    }

    /**
     * Skips the tokens before the symbol, which stays the next token. A symbol inside braces, brackets or
     *   parentheses does not count. It stops at the end of the braces around the next token if the symbol is
     *   missing, e.g. in an unfinished definition.
     *
     * @return The last skipped token, or the symbol if no token was skipped.
     */
    private Token skipTo(final String symbol) {
        Token last = peek();
        while(!peek().isSymbol(symbol) && !peek().isSymbol("}") && peek().kind() != Kind.END) {
            last = peek();
            if(last.isOpening()) {
                skipGroup();
            } else {
                next();
            }
        }

        return last;
    }

    /**
     * @return The text of the string without its quotes and with the characters of its escapes.
     */
    private static String textOfString(final String string) {
        final String content = string.substring(1, string.length() - 1);
        final Matcher escapes = ESCAPE.matcher(content);

        return escapes.replaceAll(escape -> {
            final String code = escape.group(1);
            final char escaped = escape.group().charAt(1);
            final String character = code == null ? toCharacter(escaped)
                                                  : Character.toString(Integer.parseInt(code, 16));

            return Matcher.quoteReplacement(character);
        });
    }

    /**
     * @param escaped The character after the backslash.
     * @return The character of the escape.
     */
    private static String toCharacter(final char escaped) {
        return switch(escaped) {
            case 'b' -> "\b";
            case 'f' -> "\f";
            case 'n' -> "\n";
            case 'r' -> "\r";
            case 't' -> "\t";
            default -> Character.toString(escaped);
        };
    }

    /**
     * @return The tokens of the text without whitespace and comments, with {@link Kind#END} as the last one.
     * @throws IllegalArgumentException If a string, a name in quotes or a comment is not closed.
     */
    private static List<Token> tokensOf(final String text) {
        final List<Token> tokens = new ArrayList<>();
        final Matcher matcher = TOKEN.matcher(text);
        int offset = 0;
        while(offset < text.length()) {
            matcher.region(offset, text.length());
            if(!matcher.lookingAt()) {
                final String unclosed = switch(text.charAt(offset)) {
                    case '"' -> "string";
                    case '\'' -> "name in quotes";
                    default -> "comment";
                };
                throw new IllegalArgumentException("the " + unclosed + " that starts in line " + lineOf(text, offset)
                                                   + " is not closed");
            }

            final Kind kind = kindOf(matcher);
            if(kind != null) {
                tokens.add(new Token(kind, matcher.group(), offset));
            }

            offset = matcher.end();
        }

        tokens.add(new Token(Kind.END, "", offset));

        return tokens;
    }

    /**
     * @param definition The qualified name of a type, an enumeration or a function.
     * @param keys The keys of its annotations, in their order, each once and at least one.
     */
    record Citation(String definition, List<String> keys) {
    }

    private enum Kind {
        /** A name without quotes or a keyword. */
        ID,
        NUMBER,
        /** A name in single quotes, which is no keyword. */
        QUOTED_ID,
        STRING,
        SYMBOL,
        /** The end of the text, after the last token. */
        END
    }

    /**
     * @param offset The index of its first character in the text.
     */
    private record Token(Kind kind, String text, int offset) {
        boolean isClosing() {
            return isSymbol("}") || isSymbol(")") || isSymbol("]");
        }

        boolean isKeyword(final String keyword) {
            return kind == Kind.ID && keyword.equals(text);
        }

        boolean isName() {
            return kind == Kind.ID || kind == Kind.QUOTED_ID;
        }

        boolean isOpening() {
            return isSymbol("{") || isSymbol("(") || isSymbol("[");
        }

        boolean isSymbol(final String symbol) {
            return kind == Kind.SYMBOL && symbol.equals(text);
        }

        /**
         * @return The name without the quotes around it. Escapes stay as they are.
         */
        String name() {
            return kind == Kind.QUOTED_ID ? text.substring(1, text.length() - 1) : text;
        }
    }
}
