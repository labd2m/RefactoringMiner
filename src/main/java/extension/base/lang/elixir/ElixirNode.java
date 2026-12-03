package extension.base.lang.elixir;

import extension.base.lang.elixir.ElixirToken.StringPart;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A node of the Elixir syntax tree, close to the quoted form of Elixir code, with its offsets (end exclusive).
 */
public class ElixirNode {

    public enum Kind {
        VAR,         // value: the name, i.e., x, _, __MODULE__
        ALIAS,       // value: the dotted alias, i.e., MyApp.Accounts
        ATOM,        // value: the source text, i.e., :ok
        NUMBER, CHAR, STRING, CHARLIST, SIGIL, BOOL, NIL,
        CAPTURE_ARG, // &1
        LIST,        // children: the elements, possibly ending with a KW_LIST
        TUPLE,       // children: the elements
        MAP,         // children: KW_PAIR or BINARY => entries; receiver: the updated map of %{map | k: v}
        STRUCT,      // value: the struct name; receiver: the struct name node; children: entries
        BITSTRING,   // children: the segments
        KW_LIST,     // children: KW_PAIR
        KW_PAIR,     // value: the key; body: the value
        CALL,        // value: the function name; receiver: the module or expression of a remote call; children: the arguments
        BINARY,      // value: the operator; children: left and right
        UNARY,       // value: the operator; children: the operand
        ACCESS,      // receiver: the accessed expression; children: the key
        ATTRIBUTE,   // value: the attribute name without @; children: the value, when it is set
        FN,          // children: CLAUSE
        CLAUSE,      // children: the patterns; guard; body: BLOCK
        BLOCK,       // children: the expressions or the CLAUSEs of a do block section
        ERROR
    }

    public final Kind kind;
    public String value;
    public int start;
    public int end;
    public ElixirNode receiver;
    public final List<ElixirNode> children = new ArrayList<>();
    public ElixirNode body;
    public ElixirNode guard;
    /** a call with parentheses, i.e., foo(x) instead of foo x */
    public boolean parens;
    /** a call of an anonymous function, i.e., fun.(x) */
    public boolean anonymous;
    /** a block made of clauses, i.e., the do block of a case */
    public boolean clauses;
    /** the sections of the do block of a call, i.e., do, else, rescue, catch, after */
    public Map<String, ElixirNode> doBlock;
    /** the start of the do keyword of the do block */
    public int doStart = -1;
    /** the literal segments and interpolations of a string */
    public List<StringPart> parts;
    /** the interpolations of a string, parsed */
    public List<ElixirNode> interpolations;

    public ElixirNode(Kind kind, String value, int start, int end) {
        this.kind = kind;
        this.value = value;
        this.start = start;
        this.end = end;
    }

    public ElixirNode add(ElixirNode child) {
        if (child != null) {
            children.add(child);
        }
        return this;
    }

    public void addSection(String name, ElixirNode block) {
        if (doBlock == null) {
            doBlock = new LinkedHashMap<>();
        }
        doBlock.put(name, block);
    }

    public boolean isCall(String name) {
        return kind == Kind.CALL && receiver == null && name.equals(value);
    }

    public boolean isBinary(String op) {
        return kind == Kind.BINARY && op.equals(value);
    }

    public ElixirNode child(int i) {
        return i < children.size() ? children.get(i) : null;
    }

    /** the value of the keyword, when the last argument is a keyword list containing it, i.e., do: x in def f(), do: x */
    public ElixirNode keyword(String key) {
        if (children.isEmpty()) return null;
        ElixirNode last = children.get(children.size() - 1);
        if (last.kind == Kind.KW_LIST || last.kind == Kind.LIST) {
            for (ElixirNode pair : last.children) {
                if (pair.kind == Kind.KW_PAIR && key.equals(pair.value)) {
                    return pair.body;
                }
            }
        }
        return null;
    }

    /** the arguments, without the trailing keyword list holding do:, i.e., x for if x, do: y */
    public List<ElixirNode> argumentsWithoutDoKeywords() {
        if (!children.isEmpty() && keyword("do") != null) {
            return children.subList(0, children.size() - 1);
        }
        return children;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append(kind);
        if (value != null) sb.append(' ').append(value);
        if (receiver != null) sb.append(" recv=").append(receiver);
        if (!children.isEmpty()) sb.append(' ').append(children);
        if (guard != null) sb.append(" when ").append(guard);
        if (body != null) sb.append(" -> ").append(body);
        if (doBlock != null) sb.append(" do").append(doBlock);
        return "(" + sb + ")";
    }
}
