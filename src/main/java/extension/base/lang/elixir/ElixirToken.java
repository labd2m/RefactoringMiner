package extension.base.lang.elixir;

import java.util.List;

/**
 * A token of Elixir source code, with its offsets in the UTF-16 source string (end exclusive).
 */
public class ElixirToken {

    public enum Type {
        IDENT,        // lower case or underscore identifier, i.e., foo, valid?, save!, __MODULE__
        ALIAS,        // capitalized identifier, i.e., Foo
        KW_IDENT,     // keyword key, i.e., do: or name: or "quoted key":
        KEYWORD,      // do end fn else catch rescue after
        ATOM,         // :ok, :"quoted", :+
        NUMBER,       // 1, 1_000, 0x1F, 1.5e3
        CHAR,         // ?a
        STRING,       // "...", """..."""
        CHARLIST,     // '...', '''...'''
        SIGIL,        // ~r/.../i
        BOOL,         // true false
        NIL,          // nil
        CAPTURE_ARG,  // &1
        OP,           // operators, including the word operators when, and, or, not, in
        PUNCT,        // ( ) [ ] { } , ;
        NEWLINE,
        EOF
    }

    /** A literal segment or an interpolation #{...} of a string. */
    public static class StringPart {
        public final boolean interpolation;
        public final String text;
        public final List<ElixirToken> tokens;
        public final int start;
        public final int end;

        public StringPart(boolean interpolation, String text, List<ElixirToken> tokens, int start, int end) {
            this.interpolation = interpolation;
            this.text = text;
            this.tokens = tokens;
            this.start = start;
            this.end = end;
        }
    }

    public final Type type;
    public final String text;
    public final int start;
    public final int end;
    public final boolean spaceBefore;
    /** the literal segments and interpolations of a string token, null for other tokens */
    public List<StringPart> parts;

    public ElixirToken(Type type, String text, int start, int end, boolean spaceBefore) {
        this.type = type;
        this.text = text;
        this.start = start;
        this.end = end;
        this.spaceBefore = spaceBefore;
    }

    public boolean is(Type type, String text) {
        return this.type == type && this.text.equals(text);
    }

    public boolean isOp(String op) {
        return type == Type.OP && text.equals(op);
    }

    public boolean isPunct(String p) {
        return type == Type.PUNCT && text.equals(p);
    }

    public boolean isKeyword(String k) {
        return type == Type.KEYWORD && text.equals(k);
    }

    @Override
    public String toString() {
        return type + "(" + text + ")@" + start;
    }
}
