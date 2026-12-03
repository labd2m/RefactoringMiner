package extension.base.lang.elixir;

import extension.base.lang.elixir.ElixirToken.StringPart;
import extension.base.lang.elixir.ElixirToken.Type;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * A hand-written tokenizer for Elixir source code.
 * It never throws on malformed input: unknown characters are skipped, and unterminated strings end at the end of the file.
 */
public class ElixirLexer {

    /** A # line comment, with its offsets (end exclusive) and its text including the # */
    public record Comment(int start, int end, String text) {}

    private static final Set<String> KEYWORDS = Set.of("do", "end", "fn", "else", "catch", "rescue", "after");
    private static final Set<String> WORD_OPERATORS = Set.of("when", "and", "or", "not", "in");

    //longest operators first
    private static final String[] OPERATORS = {
            "\\\\", "<<<", ">>>", "<<~", "~>>", "<~>", "<|>", "|||", "&&&", "^^^", "~~~", "===", "!==", "...", "+++", "---",
            "**", "::", "<-", "->", "=>", "|>", "++", "--", "..", "//", "<>", "==", "!=", "<=", ">=", "=~", "&&", "||",
            "<<", ">>", "~>", "<~",
            "+", "-", "*", "/", "=", "<", ">", "!", "^", "&", "|", ".", "@", "%"
    };
    //the operators that can be written as atoms, i.e., :+ in Kernel.apply(Kernel, :+, [1, 2])
    private static final String[] ATOM_OPERATORS = {
            "<<>>", "%{}", "{}", "..//", "...", "~>>", "<<~", "<~>", "<|>", "~~~", "===", "!==", "<<<", ">>>", "|||", "&&&", "^^^", "~~~", "+++", "---", "<>", "++", "--", "**", "==", "!=",
            "<=", ">=", "=~", "&&", "||", "|>", "~>", "<~", "..", "::", "->", "<-", "\\\\", "//",
            "+", "-", "*", "/", "<", ">", "!", "^", "&", "|", "=", ".", "@", "%"
    };

    private final String src;
    private int pos;
    private final List<Comment> comments = new ArrayList<>();

    public ElixirLexer(String src) {
        this.src = src;
    }

    public List<Comment> getComments() {
        return comments;
    }

    public List<ElixirToken> tokenize() {
        pos = 0;
        List<ElixirToken> tokens = lex(false);
        tokens.add(new ElixirToken(Type.EOF, "", src.length(), src.length(), true));
        return tokens;
    }

    private char peek(int k) {
        int i = pos + k;
        return i < src.length() ? src.charAt(i) : '\0';
    }

    private boolean startsWith(String s) {
        return src.startsWith(s, pos);
    }

    private static boolean isIdentStart(char c) {
        return c == '_' || Character.isLetter(c);
    }

    private static boolean isIdentPart(char c) {
        return c == '_' || Character.isLetterOrDigit(c);
    }

    /**
     * Tokenizes from the current position, until the end of the source,
     * or until the closing brace of an interpolation, when stopAtBrace is true.
     */
    private List<ElixirToken> lex(boolean stopAtBrace) {
        List<ElixirToken> tokens = new ArrayList<>();
        int braceDepth = 0;
        boolean space = true;
        while (pos < src.length()) {
            char c = src.charAt(pos);
            if (c == ' ' || c == '\t' || c == '\r' || c == '\f' || c == ' ' || c == '﻿') {
                pos++;
                space = true;
                continue;
            }
            if (c == '\\' && (peek(1) == '\n' || (peek(1) == '\r' && peek(2) == '\n'))) {
                pos += peek(1) == '\n' ? 2 : 3;
                space = true;
                continue;
            }
            if (c == '\n') {
                if (!tokens.isEmpty() && tokens.get(tokens.size() - 1).type != Type.NEWLINE) {
                    tokens.add(new ElixirToken(Type.NEWLINE, "\n", pos, pos + 1, space));
                }
                pos++;
                space = true;
                continue;
            }
            if (c == '#') {
                int start = pos;
                while (pos < src.length() && src.charAt(pos) != '\n') pos++;
                int end = pos;
                if (end > start && src.charAt(end - 1) == '\r') end--;
                comments.add(new Comment(start, end, src.substring(start, end)));
                space = true;
                continue;
            }
            int start = pos;
            ElixirToken token;
            if (Character.isDigit(c)) {
                token = lexNumber(space);
            }
            else if (c == '?' && pos + 1 < src.length() && !Character.isWhitespace(peek(1))) {
                pos++;
                if (peek(0) == '\\') {
                    pos += 2;
                }
                else {
                    pos += Character.charCount(src.codePointAt(pos));
                }
                token = new ElixirToken(Type.CHAR, src.substring(start, pos), start, pos, space);
            }
            else if (isIdentStart(c)) {
                token = lexIdentifier(space);
            }
            else if (c == '"' || c == '\'') {
                boolean heredoc = startsWith("\"\"\"") || startsWith("'''");
                ElixirToken string = lexString(c, heredoc, true, c == '"' ? Type.STRING : Type.CHARLIST, space);
                //a quoted keyword key, i.e., "content-type": "json"
                if (!heredoc && peek(0) == ':' && peek(1) != ':' && (Character.isWhitespace(peek(1)) || peek(1) == '\0')) {
                    pos++;
                    token = new ElixirToken(Type.KW_IDENT, unquote(string.text), start, pos, space);
                }
                else {
                    token = string;
                }
            }
            else if (c == ':' && peek(1) != ':' && (peek(1) == '"' || peek(1) == '\'')) {
                pos++;
                ElixirToken string = lexString(src.charAt(pos), false, true, Type.STRING, space);
                token = new ElixirToken(Type.ATOM, ":" + string.text, start, pos, space);
            }
            else if (c == ':' && isIdentStart(peek(1))) {
                pos++;
                while (pos < src.length() && (isIdentPart(src.charAt(pos)) || src.charAt(pos) == '@')) pos++;
                if (peek(0) == '?' || peek(0) == '!') pos++;
                //an atom of a module, i.e., :"Elixir.Foo" is written :Elixir.Foo
                while (peek(0) == '.' && Character.isUpperCase(peek(1))) {
                    pos++;
                    while (pos < src.length() && isIdentPart(src.charAt(pos))) pos++;
                }
                token = new ElixirToken(Type.ATOM, src.substring(start, pos), start, pos, space);
            }
            else if (c == ':' && peek(1) != ':' && atomOperator() != null) {
                String op = atomOperator();
                pos += 1 + op.length();
                token = new ElixirToken(Type.ATOM, src.substring(start, pos), start, pos, space);
            }
            else if (c == '~' && (Character.isLetter(peek(1)))) {
                token = lexSigil(space);
            }
            else if (c == '&' && Character.isDigit(peek(1))) {
                pos++;
                while (pos < src.length() && Character.isDigit(src.charAt(pos))) pos++;
                token = new ElixirToken(Type.CAPTURE_ARG, src.substring(start, pos), start, pos, space);
            }
            else if (c == '(' || c == ')' || c == '[' || c == ']' || c == '{' || c == '}' || c == ',' || c == ';') {
                if (c == '{') {
                    braceDepth++;
                }
                else if (c == '}') {
                    if (stopAtBrace && braceDepth == 0) {
                        pos++;
                        return tokens;
                    }
                    braceDepth--;
                }
                pos++;
                token = new ElixirToken(Type.PUNCT, String.valueOf(c), start, pos, space);
            }
            else {
                String op = null;
                for (String candidate : OPERATORS) {
                    if (startsWith(candidate)) {
                        op = candidate;
                        break;
                    }
                }
                if (op == null) {
                    //an unknown character
                    pos += Character.charCount(src.codePointAt(pos));
                    space = true;
                    continue;
                }
                pos += op.length();
                //an operator as a keyword key, i.e., [>: 2] in import Kernel, except: [>: 2]
                if (peek(0) == ':' && peek(1) != ':' && (Character.isWhitespace(peek(1)) || peek(1) == '\0') && !op.equals(".")) {
                    pos++;
                    token = new ElixirToken(Type.KW_IDENT, op, start, pos, space);
                }
                else {
                    token = new ElixirToken(Type.OP, op, start, pos, space);
                }
            }
            tokens.add(token);
            space = false;
        }
        return tokens;
    }

    private String atomOperator() {
        for (String op : ATOM_OPERATORS) {
            if (src.startsWith(op, pos + 1)) {
                return op;
            }
        }
        return null;
    }

    private ElixirToken lexNumber(boolean space) {
        int start = pos;
        if (peek(0) == '0' && (peek(1) == 'x' || peek(1) == 'b' || peek(1) == 'o')) {
            pos += 2;
            while (pos < src.length() && (Character.isLetterOrDigit(src.charAt(pos)) || src.charAt(pos) == '_')) pos++;
            return new ElixirToken(Type.NUMBER, src.substring(start, pos), start, pos, space);
        }
        while (pos < src.length() && (Character.isDigit(src.charAt(pos)) || src.charAt(pos) == '_')) pos++;
        if (peek(0) == '.' && Character.isDigit(peek(1))) {
            pos++;
            while (pos < src.length() && (Character.isDigit(src.charAt(pos)) || src.charAt(pos) == '_')) pos++;
            if ((peek(0) == 'e' || peek(0) == 'E') && (Character.isDigit(peek(1)) || ((peek(1) == '-' || peek(1) == '+') && Character.isDigit(peek(2))))) {
                pos += 2;
                while (pos < src.length() && Character.isDigit(src.charAt(pos))) pos++;
            }
        }
        return new ElixirToken(Type.NUMBER, src.substring(start, pos), start, pos, space);
    }

    private ElixirToken lexIdentifier(boolean space) {
        int start = pos;
        while (pos < src.length() && isIdentPart(src.charAt(pos))) pos++;
        boolean alias = Character.isUpperCase(src.charAt(start));
        if (!alias && (peek(0) == '?' || peek(0) == '!') && peek(1) != '=') {
            pos++;
        }
        else if (!alias && (peek(0) == '?' || peek(0) == '!') && peek(1) == '=' && peek(2) == '=') {
            //valid?== is valid? == (the != operator would be valid !=)
            pos++;
        }
        //a keyword key of a node name, i.e., a@host: peer
        if (!alias && peek(0) == '@') {
            int end = pos;
            while (end < src.length() && (isIdentPart(src.charAt(end)) || src.charAt(end) == '@')) end++;
            if (end < src.length() - 1 && src.charAt(end) == ':' && Character.isWhitespace(src.charAt(end + 1))) {
                pos = end + 1;
                return new ElixirToken(Type.KW_IDENT, src.substring(start, end), start, pos, space);
            }
        }
        String text = src.substring(start, pos);
        //a keyword key, i.e., do: or name:, but not the type operator ::
        if (peek(0) == ':' && peek(1) != ':' && (Character.isWhitespace(peek(1)) || peek(1) == '\0')) {
            pos++;
            return new ElixirToken(Type.KW_IDENT, text, start, pos, space);
        }
        //a field or function named as a reserved word, i.e., parameter.in, but not the range 1..in
        boolean afterDot = start > 0 && src.charAt(start - 1) == '.' && (start < 2 || src.charAt(start - 2) != '.');
        if (!alias && !afterDot) {
            if (KEYWORDS.contains(text)) {
                return new ElixirToken(Type.KEYWORD, text, start, pos, space);
            }
            if (WORD_OPERATORS.contains(text)) {
                return new ElixirToken(Type.OP, text, start, pos, space);
            }
            if (text.equals("true") || text.equals("false")) {
                return new ElixirToken(Type.BOOL, text, start, pos, space);
            }
            if (text.equals("nil")) {
                return new ElixirToken(Type.NIL, text, start, pos, space);
            }
        }
        return new ElixirToken(alias ? Type.ALIAS : Type.IDENT, text, start, pos, space);
    }

    private static String unquote(String quoted) {
        if (quoted.length() >= 2) {
            return quoted.substring(1, quoted.length() - 1);
        }
        return quoted;
    }

    /**
     * Lexes a string starting at pos with the quote character, with its interpolations when interpolate is true.
     */
    private ElixirToken lexString(char quote, boolean heredoc, boolean interpolate, Type type, boolean space) {
        int start = pos;
        String terminator = heredoc ? String.valueOf(quote).repeat(3) : String.valueOf(quote);
        pos += terminator.length();
        List<StringPart> parts = new ArrayList<>();
        StringBuilder segment = new StringBuilder();
        int segmentStart = pos;
        while (pos < src.length()) {
            char c = src.charAt(pos);
            if (c == '\\') {
                segment.append(c);
                if (pos + 1 < src.length()) segment.append(src.charAt(pos + 1));
                pos += 2;
                continue;
            }
            if (src.startsWith(terminator, pos) && (!heredoc || atLineStart(pos))) {
                break;
            }
            if (interpolate && c == '#' && peek(1) == '{') {
                if (segment.length() > 0) {
                    parts.add(new StringPart(false, segment.toString(), null, segmentStart, pos));
                    segment.setLength(0);
                }
                int interpolationStart = pos;
                pos += 2;
                List<ElixirToken> inner = lex(true);
                parts.add(new StringPart(true, src.substring(interpolationStart, Math.min(pos, src.length())), inner, interpolationStart, pos));
                segmentStart = pos;
                continue;
            }
            segment.append(c);
            pos++;
        }
        if (segment.length() > 0) {
            parts.add(new StringPart(false, segment.toString(), null, segmentStart, pos));
        }
        pos = Math.min(src.length(), pos + terminator.length());
        ElixirToken token = new ElixirToken(type, src.substring(start, pos), start, pos, space);
        token.parts = parts;
        return token;
    }

    /** whether only spaces come before a position on its line, as before the """ that ends a heredoc */
    private boolean atLineStart(int position) {
        for (int i = position - 1; i >= 0 && src.charAt(i) != '\n'; i--) {
            if (src.charAt(i) != ' ' && src.charAt(i) != '\t') return false;
        }
        return true;
    }

    /** the position of the """ (or ''') that ends a heredoc: at the start of a line, not inside one, i.e., not the \""" of ~S"""..\"""..""" */
    private int heredocEnd(String terminator, int from) {
        int end = src.indexOf(terminator, from);
        while (end >= 0 && !atLineStart(end)) end = src.indexOf(terminator, end + 1);
        return end;
    }

    private ElixirToken lexSigil(boolean space) {
        int start = pos;
        pos++; // ~
        boolean upper = Character.isUpperCase(peek(0));
        if (upper) {
            while (pos < src.length() && (Character.isUpperCase(src.charAt(pos)) || Character.isDigit(src.charAt(pos)))) pos++;
        }
        else {
            pos++;
        }
        if (startsWith("\"\"\"") || startsWith("'''")) {
            String terminator = src.substring(pos, pos + 3);
            pos += 3;
            int end = heredocEnd(terminator, pos);
            pos = end < 0 ? src.length() : end + 3;
        }
        else if (pos < src.length()) {
            char open = src.charAt(pos);
            char close = switch (open) {
                case '(' -> ')';
                case '[' -> ']';
                case '{' -> '}';
                case '<' -> '>';
                default -> open;
            };
            pos++;
            while (pos < src.length()) {
                char c = src.charAt(pos);
                if (c == '\\') {
                    pos += 2;
                    continue;
                }
                if (!upper && c == '#' && peek(1) == '{') {
                    pos += 2;
                    lex(true);
                    continue;
                }
                if (c == close) {
                    pos++;
                    break;
                }
                pos++;
            }
        }
        while (pos < src.length() && Character.isLetterOrDigit(src.charAt(pos))) pos++;
        pos = Math.min(pos, src.length());
        return new ElixirToken(Type.SIGIL, src.substring(start, pos), start, pos, space);
    }
}
