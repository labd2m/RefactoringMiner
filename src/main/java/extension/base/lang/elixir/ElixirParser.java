package extension.base.lang.elixir;

import extension.base.lang.elixir.ElixirNode.Kind;
import extension.base.lang.elixir.ElixirToken.StringPart;
import extension.base.lang.elixir.ElixirToken.Type;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A hand-written Pratt parser for Elixir, producing a tree close to the quoted form of Elixir code.
 * It recovers from syntax errors by skipping tokens, so that it always produces a tree, and records the errors.
 */
public class ElixirParser {

    private static final Map<String, Integer> BINARY_PRECEDENCE = new HashMap<>();
    private static final Set<String> RIGHT_ASSOCIATIVE = Set.of("when", "::", "|", "=>", "=", "++", "--", "+++", "---", "..", "<>", "//", "**");
    //the binary operators that continue the expression of the previous line, i.e., |> at the start of a line
    private static final Set<String> UNARY_CAPABLE = Set.of("-", "+", "!", "^", "not", "&", "@", "~~~", "%", "<<", "...", "..");
    private static final int UNARY_PRECEDENCE = 19;
    private static final int CAPTURE_PRECEDENCE = 8;
    private static final Set<String> SECTION_KEYWORDS = Set.of("else", "rescue", "catch", "after");

    static {
        put(1, "<-", "\\\\");
        put(2, "when");
        put(3, "::");
        put(4, "|");
        put(5, "=>");
        put(7, "=");
        put(8, "||", "|||", "or");
        put(9, "&&", "&&&", "and");
        put(10, "==", "!=", "=~", "===", "!==");
        put(11, "<", ">", "<=", ">=");
        put(12, "|>", "<<<", ">>>", "<<~", "~>>", "<~", "~>", "<~>", "<|>");
        put(13, "in", "not in");
        put(14, "^^^");
        put(15, "++", "--", "+++", "---", "..", "<>", "//");
        put(16, "+", "-");
        put(17, "*", "/");
        put(18, "**");
    }

    private static void put(int precedence, String... operators) {
        for (String op : operators) {
            BINARY_PRECEDENCE.put(op, precedence);
        }
    }

    private final String src;
    private List<ElixirToken> tokens;
    private int index;
    private final List<String> errors = new ArrayList<>();
    private final List<ElixirLexer.Comment> comments;

    public ElixirParser(String src) {
        this.src = src;
        ElixirLexer lexer = new ElixirLexer(src);
        this.tokens = lexer.tokenize();
        this.comments = lexer.getComments();
    }

    public List<String> getErrors() {
        return errors;
    }

    public List<ElixirLexer.Comment> getComments() {
        return comments;
    }

    public String getSource() {
        return src;
    }

    /** Parses the whole file into a BLOCK of its top-level expressions. */
    public ElixirNode parseFile() {
        index = 0;
        ElixirNode block = parseBlock(Set.of());
        while (peek().type != Type.EOF) {
            error("unexpected " + peek().text);
            next();
            ElixirNode more = parseBlock(Set.of());
            block.children.addAll(more.children);
        }
        block.start = 0;
        block.end = src.length();
        return block;
    }

    // ---------------------------------------------------------------- token helpers

    private ElixirToken peek() {
        return tokens.get(index);
    }

    private ElixirToken peek(int k) {
        int i = Math.min(index + k, tokens.size() - 1);
        return tokens.get(i);
    }

    private ElixirToken next() {
        ElixirToken t = tokens.get(index);
        if (t.type != Type.EOF) index++;
        return t;
    }

    private ElixirToken previous() {
        return tokens.get(Math.max(0, index - 1));
    }

    private void skipNewlines() {
        while (peek().type == Type.NEWLINE) next();
    }

    private void skipSeparators() {
        while (peek().type == Type.NEWLINE || peek().isPunct(";")) next();
    }

    private boolean accept(String punct) {
        if (peek().isPunct(punct)) {
            next();
            return true;
        }
        return false;
    }

    private void expect(String punct) {
        skipNewlines();
        if (!accept(punct)) {
            error("expected " + punct + " but found " + peek().text);
        }
    }

    private void error(String message) {
        int line = 1;
        int offset = peek().start;
        for (int i = 0; i < offset && i < src.length(); i++) {
            if (src.charAt(i) == '\n') line++;
        }
        errors.add("line " + line + ": " + message);
    }

    private boolean isTerminator(ElixirToken t, Set<String> terminators) {
        if (t.type == Type.EOF) return true;
        if (t.type == Type.KEYWORD && (t.text.equals("end") || SECTION_KEYWORDS.contains(t.text))) return true;
        if (t.type == Type.PUNCT && (t.text.equals(")") || t.text.equals("]") || t.text.equals("}"))) return true;
        if (t.isOp(">>")) return true;
        return terminators.contains(t.text);
    }

    // ---------------------------------------------------------------- blocks and clauses

    /**
     * Parses expressions separated by newlines or semicolons, until a terminator,
     * as statements, or as clauses when the first expression is followed by ->.
     */
    private ElixirNode parseBlock(Set<String> terminators) {
        skipSeparators();
        ElixirNode block = new ElixirNode(Kind.BLOCK, null, peek().start, peek().start);
        ElixirNode clause = null;
        while (!isTerminator(peek(), terminators)) {
            int before = index;
            List<ElixirNode> head = new ArrayList<>();
            if (peek().isOp("->")) {
                //an empty head, i.e., fn -> ... end
            }
            else if (peek().isPunct("(") && peek(1).isPunct(")") && peek(2).isOp("->")) {
                //an empty head, i.e., fn () -> ... end
                next();
                next();
            }
            else {
                head.add(parseExpression(0, false));
                while (peek().isPunct(",")) {
                    next();
                    skipNewlines();
                    if (peek().type == Type.KW_IDENT) {
                        head.add(parseKeywordList(false));
                    }
                    else {
                        head.add(parseExpression(0, false));
                    }
                }
            }
            if (peek().isOp("->")) {
                ElixirToken arrow = next();
                clause = new ElixirNode(Kind.CLAUSE, null, head.isEmpty() ? arrow.start : head.get(0).start, arrow.end);
                //the guard of the clause, i.e., x when x > 0 -> ...
                if (!head.isEmpty()) {
                    ElixirNode last = head.get(head.size() - 1);
                    if (last.isBinary("when")) {
                        head.set(head.size() - 1, last.children.get(0));
                        clause.guard = last.children.get(1);
                    }
                }
                clause.children.addAll(head);
                clause.body = new ElixirNode(Kind.BLOCK, null, arrow.end, arrow.end);
                block.clauses = true;
                block.add(clause);
            }
            else {
                if (clause != null) {
                    clause.body.children.addAll(head);
                    clause.body.end = head.get(head.size() - 1).end;
                    clause.end = clause.body.end;
                    if (clause.body.children.size() == head.size()) {
                        clause.body.start = head.get(0).start;
                    }
                }
                else {
                    block.children.addAll(head);
                }
            }
            if (index == before) {
                error("unexpected " + peek().text);
                next();
            }
            skipSeparators();
        }
        if (!block.children.isEmpty()) {
            block.start = block.children.get(0).start;
            block.end = block.children.get(block.children.size() - 1).end;
        }
        return block;
    }

    /** Parses the sections of a do block, after the do keyword, until its end keyword. */
    private void parseDoBlock(ElixirNode call) {
        ElixirToken doToken = next();
        call.doStart = doToken.start;
        String section = "do";
        while (true) {
            ElixirNode block = parseBlock(Set.of());
            if (block.children.isEmpty()) {
                block.start = previous().end;
                block.end = peek().start;
            }
            call.addSection(section, block);
            ElixirToken t = peek();
            if (t.type == Type.KEYWORD && SECTION_KEYWORDS.contains(t.text)) {
                section = t.text;
                next();
                continue;
            }
            if (t.isKeyword("end")) {
                next();
            }
            else {
                error("expected end of do block starting at offset " + doToken.start + " but found " + t.text);
            }
            break;
        }
        call.end = previous().end;
    }

    // ---------------------------------------------------------------- expressions

    private Integer binaryPrecedence(ElixirToken t) {
        if (t.type != Type.OP) return null;
        if (t.text.equals("not") && peek(1).isOp("in")) return BINARY_PRECEDENCE.get("not in");
        return BINARY_PRECEDENCE.get(t.text);
    }

    /**
     * Parses an expression whose binary operators bind at least as tightly as minPrecedence.
     * noDo prevents the calls without parentheses from taking a do block, which belongs to the outer call, i.e., if foo bar do.
     */
    private ElixirNode parseExpression(int minPrecedence, boolean noDo) {
        ElixirNode left = parseUnary(noDo);
        while (true) {
            ElixirToken t = peek();
            if (t.type == Type.NEWLINE) {
                //a binary operator at the start of the next line continues the expression, i.e., |> foo()
                int k = 0;
                while (peek(k).type == Type.NEWLINE) k++;
                ElixirToken following = peek(k);
                if (following.type == Type.OP && BINARY_PRECEDENCE.containsKey(following.text) && !UNARY_CAPABLE.contains(following.text)
                        && BINARY_PRECEDENCE.get(following.text) >= minPrecedence) {
                    skipNewlines();
                    t = peek();
                }
                else {
                    break;
                }
            }
            Integer precedence = binaryPrecedence(t);
            if (precedence == null || precedence < minPrecedence) break;
            String op = t.text;
            next();
            if (op.equals("not")) {
                next();
                op = "not in";
            }
            skipNewlines();
            int nextMin = RIGHT_ASSOCIATIVE.contains(op) ? precedence : precedence + 1;
            ElixirNode right;
            if (op.equals("|") && peek().type == Type.KW_IDENT) {
                right = parseKeywordList(noDo);
            }
            else {
                right = parseExpression(nextMin, noDo);
            }
            ElixirNode binary = new ElixirNode(Kind.BINARY, op, left.start, right.end);
            binary.add(left).add(right);
            left = binary;
        }
        return left;
    }

    private ElixirNode parseUnary(boolean noDo) {
        ElixirToken t = peek();
        if (t.type == Type.OP) {
            switch (t.text) {
                case "-", "+", "!", "^", "not", "~~~" -> {
                    next();
                    ElixirNode operand = parseExpression(UNARY_PRECEDENCE, noDo);
                    ElixirNode unary = new ElixirNode(Kind.UNARY, t.text, t.start, operand.end);
                    return unary.add(operand);
                }
                case "&" -> {
                    next();
                    //the capture of an operator, i.e., &</2 or &&&/2
                    if (peek().type == Type.OP && peek(1).isOp("/") && peek(2).type == Type.NUMBER) {
                        ElixirToken op = next();
                        ElixirNode name = new ElixirNode(Kind.VAR, op.text, op.start, op.end);
                        ElixirToken slash = next();
                        ElixirToken arity = next();
                        ElixirNode capture = new ElixirNode(Kind.BINARY, "/", op.start, arity.end);
                        capture.add(name).add(new ElixirNode(Kind.NUMBER, arity.text, arity.start, arity.end));
                        return new ElixirNode(Kind.UNARY, "&", t.start, arity.end).add(capture);
                    }
                    ElixirNode operand = parseExpression(CAPTURE_PRECEDENCE, noDo);
                    ElixirNode unary = new ElixirNode(Kind.UNARY, "&", t.start, operand.end);
                    return unary.add(operand);
                }
                case "@" -> {
                    return parsePostfix(parseAttribute(noDo), noDo);
                }
                default -> {
                }
            }
        }
        return parsePostfix(parsePrimary(noDo), noDo);
    }

    private ElixirNode parseAttribute(boolean noDo) {
        ElixirToken at = next();
        ElixirToken name = peek();
        if (name.type != Type.IDENT && name.type != Type.ALIAS && name.type != Type.KEYWORD) {
            error("expected an attribute name after @");
            return new ElixirNode(Kind.ERROR, "@", at.start, at.end);
        }
        next();
        ElixirNode attribute = new ElixirNode(Kind.ATTRIBUTE, name.text, at.start, name.end);
        if (startsNoParensArgument(peek())) {
            ElixirNode value = parseExpression(0, noDo);
            attribute.add(value);
            attribute.end = value.end;
        }
        else if (peek().isPunct("(") && !peek().spaceBefore) {
            //@attr(value)
            next();
            skipNewlines();
            if (!peek().isPunct(")")) {
                ElixirNode value = parseExpression(0, false);
                attribute.add(value);
            }
            expect(")");
            attribute.end = previous().end;
        }
        return attribute;
    }

    /** a token after an identifier and a space, that starts the first argument of a call without parentheses, i.e., bar in foo bar */
    private boolean startsNoParensArgument(ElixirToken t) {
        if (!t.spaceBefore) return false;
        switch (t.type) {
            case IDENT, ALIAS, ATOM, NUMBER, CHAR, STRING, CHARLIST, SIGIL, BOOL, NIL, KW_IDENT, CAPTURE_ARG:
                return true;
            case KEYWORD:
                return t.text.equals("fn");
            case PUNCT:
                return t.text.equals("[") || t.text.equals("{") || t.text.equals("(");
            case OP: {
                ElixirToken following = peek(1);
                switch (t.text) {
                    case "%", "@", "&", "^", "!", "<<", "~~~":
                        return !following.spaceBefore;
                    case "not":
                        return !following.isOp("in");
                    case "-", "+":
                        //foo -1 is a call, foo - 1 is a subtraction
                        return !following.spaceBefore && following.type != Type.NEWLINE;
                    default:
                        return false;
                }
            }
            default:
                return false;
        }
    }

    private ElixirNode parsePrimary(boolean noDo) {
        ElixirToken t = peek();
        switch (t.type) {
            case IDENT: {
                next();
                return parseCallOrVariable(t, null, noDo);
            }
            case ALIAS: {
                next();
                return new ElixirNode(Kind.ALIAS, t.text, t.start, t.end);
            }
            case ATOM:
                next();
                return new ElixirNode(Kind.ATOM, t.text, t.start, t.end);
            case NUMBER:
                next();
                return new ElixirNode(Kind.NUMBER, t.text, t.start, t.end);
            case CHAR:
                next();
                return new ElixirNode(Kind.CHAR, t.text, t.start, t.end);
            case BOOL:
                next();
                return new ElixirNode(Kind.BOOL, t.text, t.start, t.end);
            case NIL:
                next();
                return new ElixirNode(Kind.NIL, t.text, t.start, t.end);
            case CAPTURE_ARG:
                next();
                return new ElixirNode(Kind.CAPTURE_ARG, t.text, t.start, t.end);
            case SIGIL:
                next();
                return new ElixirNode(Kind.SIGIL, t.text, t.start, t.end);
            case STRING:
            case CHARLIST: {
                next();
                ElixirNode string = new ElixirNode(t.type == Type.STRING ? Kind.STRING : Kind.CHARLIST, t.text, t.start, t.end);
                string.parts = t.parts;
                string.interpolations = new ArrayList<>();
                if (t.parts != null) {
                    for (StringPart part : t.parts) {
                        if (part.interpolation) {
                            string.interpolations.add(parseInterpolation(part));
                        }
                    }
                }
                return string;
            }
            case KW_IDENT:
                return parseKeywordList(noDo);
            case KEYWORD:
                if (t.text.equals("fn")) {
                    return parseFn();
                }
                break;
            case PUNCT:
                switch (t.text) {
                    case "(":
                        return parseParenthesized();
                    case "[": {
                        next();
                        ElixirNode list = new ElixirNode(Kind.LIST, null, t.start, t.end);
                        parseItems(list, "]");
                        list.end = previous().end;
                        return list;
                    }
                    case "{": {
                        next();
                        ElixirNode tuple = new ElixirNode(Kind.TUPLE, null, t.start, t.end);
                        parseItems(tuple, "}");
                        tuple.end = previous().end;
                        return tuple;
                    }
                    default:
                        break;
                }
                break;
            case OP:
                switch (t.text) {
                    case "%":
                        return parseMapOrStruct();
                    case "<<": {
                        next();
                        ElixirNode bitstring = new ElixirNode(Kind.BITSTRING, null, t.start, t.end);
                        skipNewlines();
                        while (!peek().isOp(">>") && peek().type != Type.EOF) {
                            int before = index;
                            bitstring.add(parseExpression(0, false));
                            skipNewlines();
                            if (!accept(",")) break;
                            skipNewlines();
                            if (index == before) next();
                        }
                        skipNewlines();
                        if (peek().isOp(">>")) next();
                        else error("expected >>");
                        bitstring.end = previous().end;
                        return bitstring;
                    }
                    case "...", "..": {
                        next();
                        return new ElixirNode(Kind.VAR, t.text, t.start, t.end);
                    }
                    default:
                        break;
                }
                break;
            default:
                break;
        }
        error("unexpected " + (t.type == Type.EOF ? "end of file" : t.text));
        if (t.type != Type.EOF && t.type != Type.NEWLINE && !isTerminator(t, Set.of()) && !t.isPunct(",")) {
            next();
        }
        return new ElixirNode(Kind.ERROR, t.text, t.start, Math.max(t.end, t.start));
    }

    private ElixirNode parseInterpolation(StringPart part) {
        //parse the tokens of the interpolation with a nested parser state
        List<ElixirToken> saved = tokens;
        int savedIndex = index;
        List<ElixirToken> inner = new ArrayList<>(part.tokens);
        inner.add(new ElixirToken(Type.EOF, "", part.end - 1, part.end - 1, true));
        tokens = inner;
        index = 0;
        ElixirNode block = parseBlock(Set.of());
        tokens = saved;
        index = savedIndex;
        if (block.children.size() == 1) {
            return block.children.get(0);
        }
        block.start = part.start + 2;
        block.end = Math.max(block.start, part.end - 1);
        return block;
    }

    private ElixirNode parseCallOrVariable(ElixirToken name, ElixirNode receiver, boolean noDo) {
        int start = receiver != null ? receiver.start : name.start;
        ElixirToken t = peek();
        ElixirNode call = new ElixirNode(Kind.CALL, name.text, start, name.end);
        call.receiver = receiver;
        if (t.isPunct("(") && !t.spaceBefore) {
            next();
            call.parens = true;
            parseArguments(call, ")");
            call.end = previous().end;
            //a call of the result of a call, i.e., unquote(name)(args)
            if (peek().isKeyword("do") && !noDo) {
                parseDoBlock(call);
            }
            return call;
        }
        if (t.isKeyword("do") && !noDo) {
            parseDoBlock(call);
            return call;
        }
        if (startsNoParensArgument(t)) {
            parseNoParensArguments(call);
            if (peek().isKeyword("do") && !noDo) {
                parseDoBlock(call);
            }
            return call;
        }
        if (receiver != null) {
            //a remote call without arguments or a field access, i.e., Mix.env or user.name
            return call;
        }
        return new ElixirNode(Kind.VAR, name.text, name.start, name.end);
    }

    private void parseArguments(ElixirNode call, String close) {
        skipNewlines();
        while (!peek().isPunct(close) && peek().type != Type.EOF) {
            int before = index;
            if (peek().type == Type.KW_IDENT) {
                call.add(parseKeywordList(false));
            }
            else {
                call.add(parseExpression(0, false));
            }
            skipNewlines();
            if (!accept(",")) break;
            skipNewlines();
            if (index == before) next();
        }
        expect(close);
    }

    private void parseNoParensArguments(ElixirNode call) {
        while (true) {
            if (peek().type == Type.KW_IDENT) {
                ElixirNode keywords = parseKeywordList(true);
                call.add(keywords);
                call.end = keywords.end;
                break;
            }
            ElixirNode argument = parseExpression(0, true);
            call.add(argument);
            call.end = argument.end;
            if (peek().isPunct(",")) {
                next();
                skipNewlines();
                continue;
            }
            break;
        }
    }

    private ElixirNode parseKeywordList(boolean noDo) {
        ElixirNode list = new ElixirNode(Kind.KW_LIST, null, peek().start, peek().end);
        while (peek().type == Type.KW_IDENT) {
            ElixirToken key = next();
            skipNewlines();
            ElixirNode value = parseExpression(0, noDo);
            ElixirNode pair = new ElixirNode(Kind.KW_PAIR, key.text, key.start, value.end);
            pair.body = value;
            list.add(pair);
            list.end = pair.end;
            //another pair follows the comma, otherwise the comma belongs to the enclosing list
            int k = 1;
            while (peek(k).type == Type.NEWLINE) k++;
            if (peek().isPunct(",") && peek(k).type == Type.KW_IDENT) {
                next();
                skipNewlines();
            }
            else {
                break;
            }
        }
        return list;
    }

    /** the elements of a list or tuple, i.e., [1, 2 | tail] or {a, b: 1} */
    private void parseItems(ElixirNode node, String close) {
        skipNewlines();
        while (!peek().isPunct(close) && peek().type != Type.EOF) {
            int before = index;
            if (peek().type == Type.KW_IDENT) {
                node.add(parseKeywordList(false));
            }
            else {
                node.add(parseExpression(0, false));
            }
            skipNewlines();
            if (!accept(",")) break;
            skipNewlines();
            if (index == before) next();
        }
        expect(close);
    }

    private ElixirNode parseParenthesized() {
        ElixirToken open = next();
        ElixirNode block = parseBlock(Set.of());
        skipNewlines();
        expect(")");
        if (block.children.size() == 1 && !block.clauses) {
            ElixirNode inner = block.children.get(0);
            //the parentheses are part of the expression, i.e., (a + b) * c
            inner.start = Math.min(inner.start, open.start);
            inner.end = previous().end;
            return inner;
        }
        block.start = open.start;
        block.end = previous().end;
        return block;
    }

    private ElixirNode parseFn() {
        ElixirToken fn = next();
        ElixirNode node = new ElixirNode(Kind.FN, null, fn.start, fn.end);
        ElixirNode block = parseBlock(Set.of());
        node.children.addAll(block.children);
        if (peek().isKeyword("end")) {
            next();
        }
        else {
            error("expected end of fn");
        }
        node.end = previous().end;
        return node;
    }

    private ElixirNode parseMapOrStruct() {
        ElixirToken percent = next();
        ElixirNode node;
        if (peek().isPunct("{")) {
            node = new ElixirNode(Kind.MAP, null, percent.start, percent.end);
        }
        else {
            //the struct name, i.e., User, MyApp.User, __MODULE__ or a variable
            ElixirToken first = peek();
            ElixirNode name;
            if (first.type == Type.IDENT && peek(1).isPunct("(") && !peek(1).spaceBefore) {
                //a struct name computed by a call, i.e., %unquote(name){}
                next();
                name = parseCallOrVariable(first, null, true);
            }
            else if (first.type == Type.ALIAS || first.type == Type.IDENT) {
                next();
                StringBuilder sb = new StringBuilder(first.text);
                int end = first.end;
                while (peek().isOp(".") && peek(1).type == Type.ALIAS) {
                    next();
                    ElixirToken part = next();
                    sb.append('.').append(part.text);
                    end = part.end;
                }
                name = new ElixirNode(first.type == Type.IDENT && sb.indexOf(".") < 0 && !first.text.startsWith("__") ? Kind.VAR : Kind.ALIAS,
                        sb.toString(), first.start, end);
            }
            else if (first.isOp("@")) {
                name = parseAttribute(true);
            }
            else if (first.isOp("^") && peek(1).type == Type.IDENT) {
                //a struct name matched against a variable, i.e., %^type{} in a pattern
                next();
                ElixirToken variable = next();
                name = new ElixirNode(Kind.UNARY, "^", first.start, variable.end);
                name.children.add(new ElixirNode(Kind.VAR, variable.text, variable.start, variable.end));
            }
            else if (first.type == Type.ATOM) {
                //a struct name written as an atom, i.e., %:"Elixir.User"{}
                next();
                name = new ElixirNode(Kind.ATOM, first.text, first.start, first.end);
            }
            else {
                error("expected a struct name after %");
                name = new ElixirNode(Kind.ERROR, "%", percent.start, percent.end);
            }
            node = new ElixirNode(Kind.STRUCT, name.value, percent.start, name.end);
            node.receiver = name;
        }
        if (!peek().isPunct("{")) {
            error("expected { after %");
            return node;
        }
        next();
        skipNewlines();
        if (!peek().isPunct("}") && peek().type != Type.KW_IDENT) {
            ElixirNode first = parseExpression(6, false);
            skipNewlines();
            if (peek().isOp("|")) {
                //an update of a map or struct, i.e., %{map | key: value}
                next();
                skipNewlines();
                node.receiver = node.kind == Kind.MAP ? first : node.receiver;
                if (node.kind == Kind.STRUCT) {
                    node.add(new ElixirNode(Kind.BINARY, "|", first.start, first.end).add(first));
                }
                else {
                    node.receiver = first;
                }
            }
            else if (peek().isOp("=>")) {
                next();
                skipNewlines();
                ElixirNode value = parseExpression(0, false);
                node.add(new ElixirNode(Kind.BINARY, "=>", first.start, value.end).add(first).add(value));
                skipNewlines();
                if (!accept(",")) {
                    expect("}");
                    node.end = previous().end;
                    return node;
                }
            }
            else {
                node.add(first);
                skipNewlines();
                if (!accept(",")) {
                    expect("}");
                    node.end = previous().end;
                    return node;
                }
            }
        }
        skipNewlines();
        while (!peek().isPunct("}") && peek().type != Type.EOF) {
            int before = index;
            if (peek().type == Type.KW_IDENT) {
                node.children.addAll(parseKeywordList(false).children);
            }
            else {
                node.add(parseExpression(0, false));
            }
            skipNewlines();
            if (!accept(",")) break;
            skipNewlines();
            if (index == before) next();
        }
        expect("}");
        node.end = previous().end;
        return node;
    }

    private ElixirNode parsePostfix(ElixirNode node, boolean noDo) {
        while (true) {
            ElixirToken t = peek();
            if (t.isOp(".")) {
                ElixirToken following = peek(1);
                if (following.type == Type.ALIAS && (node.kind == Kind.ALIAS || (node.kind == Kind.VAR && node.value.startsWith("__")))) {
                    next();
                    next();
                    node = new ElixirNode(Kind.ALIAS, node.value + "." + following.text, node.start, following.end);
                    continue;
                }
                if (following.type == Type.IDENT || following.type == Type.KEYWORD || following.type == Type.BOOL || following.type == Type.NIL
                        || following.type == Type.ALIAS) {
                    next();
                    next();
                    node = parseCallOrVariable(following, node, noDo);
                    continue;
                }
                if (following.type == Type.OP && !following.text.equals(".") && peek(2).isPunct("(") && !peek(2).spaceBefore) {
                    //a remote call of an operator, i.e., Kernel.||(a, b)
                    next();
                    next();
                    node = parseCallOrVariable(new ElixirToken(Type.IDENT, following.text, following.start, following.end, false), node, noDo);
                    continue;
                }
                if (following.type == Type.OP && peek(2).isOp("/") && node.kind == Kind.ALIAS) {
                    //the capture of a remote operator, i.e., &Kernel.||/2
                    next();
                    next();
                    node = parseCallOrVariable(new ElixirToken(Type.IDENT, following.text, following.start, following.end, false), node, noDo);
                    continue;
                }
                if (following.type == Type.KW_IDENT) {
                    //a keyword after a dot is a field name and a colon, i.e., map.key: value is not valid, stop here
                    break;
                }
                if (following.type == Type.STRING) {
                    next();
                    next();
                    node = parseCallOrVariable(new ElixirToken(Type.IDENT, following.text, following.start, following.end, false), node, noDo);
                    continue;
                }
                if (following.isPunct("(")) {
                    next();
                    next();
                    ElixirNode call = new ElixirNode(Kind.CALL, null, node.start, following.end);
                    call.anonymous = true;
                    call.parens = true;
                    call.receiver = node;
                    call.value = node.kind == Kind.VAR ? node.value : "fun";
                    parseArguments(call, ")");
                    call.end = previous().end;
                    node = call;
                    continue;
                }
                if (following.isPunct("{")) {
                    //a multi alias, i.e., alias MyApp.{Accounts, Repo}
                    next();
                    next();
                    ElixirNode multi = new ElixirNode(Kind.CALL, "{}", node.start, following.end);
                    multi.receiver = node;
                    parseItems(multi, "}");
                    multi.end = previous().end;
                    node = multi;
                    continue;
                }
                break;
            }
            if (t.isPunct("[") && !t.spaceBefore) {
                next();
                skipNewlines();
                ElixirNode access = new ElixirNode(Kind.ACCESS, null, node.start, t.end);
                access.receiver = node;
                access.add(parseExpression(0, false));
                expect("]");
                access.end = previous().end;
                node = access;
                continue;
            }
            if (t.isPunct("(") && !t.spaceBefore && node.kind == Kind.CALL && node.parens) {
                //a call of a call, i.e., unquote(fun)(args)
                next();
                ElixirNode call = new ElixirNode(Kind.CALL, node.value, node.start, t.end);
                call.anonymous = true;
                call.parens = true;
                call.receiver = node;
                parseArguments(call, ")");
                call.end = previous().end;
                if (peek().isKeyword("do") && !noDo) {
                    parseDoBlock(call);
                }
                node = call;
                continue;
            }
            break;
        }
        return node;
    }
}
