package extension.base.lang.elixir;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import extension.base.lang.elixir.ElixirNode.Kind;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.BreakIterator;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.TreeMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Parses Elixir code with the official Elixir parser, through Sourceror, in an Elixir process that runs
 * src/main/resources/elixir/refactoringminer_ast.exs, and converts its trees into ElixirNode trees.
 * One process serves the whole run; it is started at the first file and started again if it stops.
 */
public class ElixirOfficialParser {

    /** why the official parser gave no tree for a file */
    public enum Failure { UNAVAILABLE, SYNTAX, UNSUPPORTED, TIMEOUT }

    /** the tree of a file, as JSON, or why there is none */
    public record Answer(String json, Failure failure, String message) {}

    private static final int TIMEOUT_SECONDS = 60;

    private final String executable;
    private Process process;
    private OutputStream input;
    private BufferedReader output;
    private Path stderr;
    /** the reason the process could not be started, after which it is not started again */
    private String unavailable;
    private final ExecutorService reader = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "elixir-parser-reader");
        t.setDaemon(true);
        return t;
    });

    public ElixirOfficialParser(String executable) {
        this.executable = executable;
    }

    public synchronized String unavailableReason() {
        return unavailable;
    }

    /** the tree of a file as JSON, from the Elixir process */
    public synchronized Answer parse(String source) {
        if (unavailable != null) return new Answer(null, Failure.UNAVAILABLE, unavailable);
        for (int attempt = 0; attempt < 2; attempt++) {
            if (process == null || !process.isAlive()) {
                String problem = start();
                if (problem != null) {
                    unavailable = problem;
                    return new Answer(null, Failure.UNAVAILABLE, problem);
                }
            }
            try {
                byte[] bytes = source.getBytes(StandardCharsets.UTF_8);
                input.write((bytes.length + "\n").getBytes(StandardCharsets.UTF_8));
                input.write(bytes);
                input.flush();
                Future<String> line = reader.submit(output::readLine);
                String response;
                try {
                    response = line.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
                }
                catch (TimeoutException e) {
                    line.cancel(true);
                    stop();
                    return new Answer(null, Failure.TIMEOUT, "no answer in " + TIMEOUT_SECONDS + " s");
                }
                if (response == null) {
                    //the process stopped: start it again once
                    stop();
                    continue;
                }
                JsonObject answer = JsonParser.parseString(response).getAsJsonObject();
                if (answer.get("ok").getAsBoolean()) {
                    return new Answer(answer.get("ast").toString(), null, null);
                }
                String message = answer.get("error").getAsString();
                return new Answer(null, message.startsWith("unsupported") || message.startsWith("conversion") ? Failure.UNSUPPORTED : Failure.SYNTAX, message);
            }
            catch (Exception e) {
                stop();
                if (attempt == 1) return new Answer(null, Failure.UNSUPPORTED, "the Elixir process failed: " + e);
            }
        }
        return new Answer(null, Failure.UNSUPPORTED, "the Elixir process stopped");
    }

    /** starts the Elixir process, or says why it could not */
    private String start() {
        try {
            Path folder = extractResources();
            stderr = Files.createTempFile("refactoringminer-elixir", ".log");
            ProcessBuilder builder = new ProcessBuilder(executable, folder.resolve("refactoringminer_ast.exs").toString(), folder.resolve("sourceror").toString());
            builder.environment().putIfAbsent("ELIXIR_ERL_OPTIONS", "+fnu");
            builder.redirectError(stderr.toFile());
            process = builder.start();
            input = process.getOutputStream();
            output = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8));
            Future<String> ready = reader.submit(output::readLine);
            String line = ready.get(120, TimeUnit.SECONDS);
            if (line != null && line.startsWith("ERROR ")) {
                stop();
                return line.substring("ERROR ".length());
            }
            if (!"READY".equals(line)) {
                String log = Files.exists(stderr) ? Files.readString(stderr).strip() : "";
                stop();
                return "the Elixir process did not start" + (log.isEmpty() ? "" : ": " + log.lines().limit(3).reduce((a, b) -> a + " " + b).orElse(""));
            }
            return null;
        }
        catch (IOException e) {
            stop();
            return "could not run " + executable + " (" + e.getMessage() + ")";
        }
        catch (Exception e) {
            stop();
            return "the Elixir process did not start: " + e;
        }
    }

    private void stop() {
        if (process != null) {
            process.destroyForcibly();
            process = null;
        }
    }

    public synchronized void close() {
        stop();
        reader.shutdownNow();
    }

    private static Path extracted;

    /** the script and Sourceror, copied from the classpath to a temporary folder once */
    private static synchronized Path extractResources() throws IOException {
        if (extracted != null) return extracted;
        Path folder = Files.createTempDirectory("refactoringminer-elixir");
        folder.toFile().deleteOnExit();
        List<String> files;
        try (InputStream list = ElixirOfficialParser.class.getResourceAsStream("/elixir/files.txt")) {
            if (list == null) throw new IOException("the Elixir resources are missing");
            files = new String(list.readAllBytes(), StandardCharsets.UTF_8).lines().filter(l -> !l.isBlank()).toList();
        }
        for (String file : files) {
            Path target = folder.resolve(file);
            Files.createDirectories(target.getParent());
            try (InputStream in = ElixirOfficialParser.class.getResourceAsStream("/elixir/" + file)) {
                if (in == null) throw new IOException("missing resource elixir/" + file);
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
            target.toFile().deleteOnExit();
        }
        extracted = folder;
        return folder;
    }

    // ---------------------------------------------------------------- the tree

    /** the ElixirNode tree of a file from its tree as JSON; the leaves take their text and string parts from the tokens of the lexer */
    public static ElixirNode toTree(String json, String source, List<ElixirToken> tokens) {
        Converter converter = new Converter(source, tokens);
        ElixirNode root = converter.node(JsonParser.parseString(json).getAsJsonObject());
        root.start = 0;
        root.end = source.length();
        //a file of comments only has no statements, not an empty block
        root.children.removeIf(child -> child.kind == Kind.BLOCK && child.children.isEmpty() && child.start == child.end);
        return root;
    }

    /** a tree that does not fit the hand-written parser's form, i.e., a string whose interpolations differ from its tokens */
    public static class ConversionException extends RuntimeException {
        public ConversionException(String message) {
            super(message);
        }
    }

    private static class Converter {
        private final String source;
        private final int[] lineStarts;
        private final TreeMap<Integer, ElixirToken> tokensByStart = new TreeMap<>();
        /** the end of the delimiter that closes the delimiter starting at an offset: ( [ { << do fn */
        private final Map<Integer, Integer> closingEnd = new HashMap<>();

        Converter(String source, List<ElixirToken> tokens) {
            this.source = source;
            List<Integer> starts = new ArrayList<>();
            starts.add(0);
            for (int i = 0; i < source.length(); i++) {
                if (source.charAt(i) == '\n') starts.add(i + 1);
            }
            lineStarts = starts.stream().mapToInt(Integer::intValue).toArray();
            index(tokens);
        }

        /** indexes the tokens by their start, and pairs the delimiters, also inside interpolations */
        private void index(List<ElixirToken> tokens) {
            Deque<ElixirToken> open = new ArrayDeque<>();
            for (ElixirToken token : tokens) {
                tokensByStart.putIfAbsent(token.start, token);
                if (opens(token)) open.push(token);
                else if (closes(token) && !open.isEmpty()) closingEnd.put(open.pop().start, token.end);
                if (token.parts != null) {
                    for (ElixirToken.StringPart part : token.parts) {
                        if (part.tokens != null) index(part.tokens);
                    }
                }
            }
        }

        private static boolean opens(ElixirToken token) {
            return switch (token.type) {
                case PUNCT -> token.text.equals("(") || token.text.equals("[") || token.text.equals("{");
                case OP -> token.text.equals("<<");
                case KEYWORD -> token.text.equals("do") || token.text.equals("fn");
                default -> false;
            };
        }

        private static boolean closes(ElixirToken token) {
            return switch (token.type) {
                case PUNCT -> token.text.equals(")") || token.text.equals("]") || token.text.equals("}");
                case OP -> token.text.equals(">>");
                case KEYWORD -> token.text.equals("end");
                default -> false;
            };
        }

        /** the first token at or after an offset */
        private ElixirToken tokenFrom(int offset) {
            Map.Entry<Integer, ElixirToken> entry = tokensByStart.ceilingEntry(Math.max(0, offset));
            return entry == null ? null : entry.getValue();
        }

        /** the end of the delimiters a node closes at an opening delimiter, or -1 */
        private int closedAt(ElixirToken token, String text) {
            if (token == null || !token.text.equals(text)) return -1;
            return closingEnd.getOrDefault(token.start, -1);
        }

        /**
         * the end of a node as the hand-written parser sees it: the end of its last part, or of the delimiter that closes it.
         * Sourceror estimates some ends from the values of strings and sigils, which drop escapes and count graphemes.
         */
        private void structuralEnd(ElixirNode node) {
            switch (node.kind) {
                case ATOM, NUMBER, CHAR, SIGIL, CAPTURE_ARG, STRING, CHARLIST, BOOL, NIL, ALIAS -> {
                    return;
                }
                case VAR -> {
                    //a variable without an end, i.e., .., ends with its token
                    ElixirToken token = tokensByStart.get(node.start);
                    if (token != null && node.end <= node.start) node.end = token.text.equals("(") ? closingEnd.getOrDefault(token.start, node.end) : token.end;
                    return;
                }
                default -> {
                }
            }
            int end = -1;
            List<ElixirNode> parts = new ArrayList<>(node.children);
            if (node.receiver != null) parts.add(node.receiver);
            if (node.body != null) parts.add(node.body);
            if (node.guard != null) parts.add(node.guard);
            if (node.doBlock != null) parts.addAll(node.doBlock.values());
            for (ElixirNode part : parts) end = Math.max(end, part.end);
            ElixirToken first = tokensByStart.get(node.start);
            //an empty literal read as one token, i.e., <<>> or %{}
            if (parts.isEmpty() && first != null && (first.text.equals("<<>>") || first.text.equals("%{}") || first.text.equals("{}"))) end = first.end;
            //a delimited node: a list, a tuple, a bitstring, a block in parentheses
            if (first != null && opens(first) && closingEnd.containsKey(first.start)
                    && (node.kind != Kind.CALL || first.text.equals("("))) end = Math.max(end, closingEnd.get(first.start));
            switch (node.kind) {
                case MAP, STRUCT -> {
                    int from = node.receiver != null && node.kind == Kind.STRUCT ? node.receiver.end : node.start;
                    ElixirToken brace = tokenFrom(from);
                    if (brace != null && brace.text.equals("%")) brace = tokenFrom(brace.end);
                    end = Math.max(end, closedAt(brace, "{"));
                }
                case ACCESS -> end = Math.max(end, closedAt(tokenFrom(node.receiver != null ? node.receiver.end : node.start), "["));
                case FN -> end = Math.max(end, closedAt(first, "fn"));
                case ATTRIBUTE -> {
                    //an attribute with parentheses, i.e., @callback(spec)
                    ElixirToken name = first != null ? tokenFrom(first.end) : null;
                    if (name != null) end = Math.max(end, closedAt(tokenFrom(name.end), "("));
                }
                case CALL -> {
                    if (node.doBlock != null && node.doStart >= 0) end = Math.max(end, closedAt(tokensByStart.get(node.doStart), "do"));
                    int nameEnd = node.receiver != null ? node.receiver.end : first != null ? first.end : node.start;
                    ElixirToken after = tokenFrom(nameEnd);
                    //the name of a remote call, i.e., the foo of Mod.foo(), comes before its arguments
                    if (node.receiver != null && !node.anonymous && after != null && after.text.equals(".")) {
                        ElixirToken name = tokenFrom(after.end);
                        if (name != null) {
                            end = Math.max(end, name.end);
                            //a quoted name keeps its quotes, as in the hand-written parser
                            if (name.type == ElixirToken.Type.STRING) node.value = name.text;
                            after = tokenFrom(name.end);
                            if ("{}".equals(node.value) && name.text.equals("{")) after = name;
                        }
                    }
                    else if (node.anonymous && after != null && after.text.equals(".")) after = tokenFrom(after.end);
                    if (after != null && (node.parens || node.anonymous || "{}".equals(node.value)))
                        end = Math.max(end, Math.max(closedAt(after, "("), closedAt(after, "{")));
                }
                default -> {
                }
            }
            //a node without parts or delimiters keeps the end of Sourceror
            node.end = Math.max(end < 0 ? node.end : end, node.start);
        }

        /** the offset of a [line, column] position, the column counted in graphemes */
        private int offset(JsonElement position) {
            if (position == null || position.isJsonNull()) return -1;
            JsonArray pair = position.getAsJsonArray();
            if (pair.get(0).isJsonNull() || pair.get(1).isJsonNull()) return -1;
            int line = pair.get(0).getAsInt(), column = pair.get(1).getAsInt();
            if (line < 1 || line > lineStarts.length) return line < 1 ? 0 : source.length();
            int start = lineStarts[line - 1];
            int lineEnd = line < lineStarts.length ? lineStarts[line] : source.length();
            //Elixir counts the columns after a string in graphemes, i.e., e and a combining accent are one column
            int offset = start;
            BreakIterator graphemes = null;
            for (int i = 1; i < column && offset < lineEnd; i++) {
                char c = source.charAt(offset);
                if (c < 0x80 && (offset + 1 >= lineEnd || source.charAt(offset + 1) < 0x300)) offset++;
                else {
                    if (graphemes == null) {
                        graphemes = BreakIterator.getCharacterInstance();
                        graphemes.setText(source.substring(start, lineEnd));
                    }
                    int next = graphemes.following(offset - start);
                    offset = next == BreakIterator.DONE ? lineEnd : start + next;
                }
            }
            return Math.min(offset, lineEnd);
        }

        ElixirNode node(JsonObject json) {
            Kind kind = Kind.valueOf(json.get("k").getAsString());
            int start = offset(json.get("s")), end = offset(json.get("e"));
            String value = json.has("v") && !json.get("v").isJsonNull() ? json.get("v").getAsString() : null;
            ElixirNode node = new ElixirNode(kind, value, start, end);
            switch (kind) {
                case ATOM, NUMBER, CHAR, SIGIL, CAPTURE_ARG, STRING, CHARLIST -> leaf(node);
                case KW_PAIR -> {
                    //the key as the lexer reads it, i.e., the text of a quoted key
                    ElixirToken key = start >= 0 ? tokensByStart.get(start) : null;
                    if (key != null && key.type == ElixirToken.Type.KW_IDENT) node.value = key.text;
                    if (node.value == null) throw new ConversionException("a keyword at offset " + start + " has no key");
                }
                default -> {
                }
            }
            if (json.has("r")) node.receiver = node(json.getAsJsonObject("r"));
            if (json.has("c")) {
                for (JsonElement child : json.getAsJsonArray("c")) node.add(node(child.getAsJsonObject()));
            }
            if (json.has("b")) node.body = node(json.getAsJsonObject("b"));
            if (json.has("g")) node.guard = node(json.getAsJsonObject("g"));
            node.parens = json.has("p") && json.get("p").getAsBoolean();
            node.anonymous = json.has("a") && json.get("a").getAsBoolean();
            node.clauses = json.has("cl") && json.get("cl").getAsBoolean();
            if (json.has("d")) {
                for (JsonElement section : json.getAsJsonArray("d")) {
                    JsonArray pair = section.getAsJsonArray();
                    ElixirNode section_ = node(pair.get(1).getAsJsonObject());
                    //an empty section sits at the next token, as in the hand-written parser
                    if (section_.children.isEmpty() && section_.start == section_.end) {
                        int i = section_.start;
                        while (i < source.length() && (source.charAt(i) == ' ' || source.charAt(i) == '\t' || source.charAt(i) == '\r')) i++;
                        section_.start = i < source.length() && source.charAt(i) == '\n' ? i + 1 : i;
                        section_.end = Math.max(section_.start, skipBlank(section_.start));
                    }
                    node.addSection(pair.get(0).getAsString(), section_);
                }
                node.doStart = offset(json.get("ds"));
            }
            if (kind == Kind.STRING || kind == Kind.CHARLIST) {
                node.interpolations = new ArrayList<>();
                if (json.has("i")) {
                    for (JsonElement interpolation : json.getAsJsonArray("i")) node.interpolations.add(node(interpolation.getAsJsonObject()));
                }
                long expected = node.parts == null ? 0 : node.parts.stream().filter(p -> p.interpolation).count();
                if (expected != node.interpolations.size()) {
                    throw new ConversionException("a string at offset " + start + " has " + node.interpolations.size() + " interpolations, its token " + expected);
                }
            }
            //a keyword list in brackets, i.e., the [level: l] of a | [level: l], is a list
            if (kind != Kind.LIST) node.children.replaceAll(this::bracketed);
            fillPositions(node);
            if (json.has("pw")) {
                //clauses in parentheses span them
                int before = node.start - 1, after = node.end;
                while (before >= 0 && Character.isWhitespace(source.charAt(before))) before--;
                while (after < source.length() && Character.isWhitespace(source.charAt(after))) after++;
                if (before >= 0 && source.charAt(before) == '(' && after < source.length() && source.charAt(after) == ')') {
                    node.start = before;
                    node.end = after + 1;
                }
            }
            structuralEnd(node);
            if (kind == Kind.STRUCT && node.value == null && node.receiver != null) node.value = node.receiver.value;
            if (kind == Kind.FN || (kind == Kind.BLOCK && node.clauses)) node.children.forEach(this::clauseArguments);
            groupingParentheses(node);
            if (kind == Kind.BLOCK) {
                //a block of a single statement in a block is the statement, as in the hand-written parser
                node.children.replaceAll(child -> child.kind == Kind.BLOCK && !child.clauses && child.children.size() == 1
                        && child.start == child.children.get(0).start && child.end == child.children.get(0).end ? child.children.get(0) : child);
            }
            return node;
        }

        private ElixirNode bracketed(ElixirNode node) {
            if (node.kind != Kind.KW_LIST) return node;
            Map.Entry<Integer, ElixirToken> before = tokensByStart.lowerEntry(node.start);
            if (before == null || !before.getValue().text.equals("[") || !closingEnd.containsKey(before.getKey())) return node;
            int close = closingEnd.get(before.getKey());
            ElixirToken after = tokenFrom(node.end);
            if (after == null || !after.text.equals("]") || after.end != close) return node;
            ElixirNode list = new ElixirNode(Kind.LIST, null, before.getKey(), close);
            list.add(node);
            return list;
        }

        /** a parenthesized expression spans its parentheses, as in the hand-written parser, i.e., not(k in valid) or (not is_nil(x)) */
        private void groupingParentheses(ElixirNode node) {
            //the parentheses around clauses, i.e., (-> boolean), belong to their block
            if (node.kind == Kind.CLAUSE) return;
            while (true) {
                Map.Entry<Integer, ElixirToken> before = tokensByStart.lowerEntry(node.start);
                if (before == null || !before.getValue().text.equals("(") || !closingEnd.containsKey(before.getKey())) return;
                ElixirToken open = before.getValue();
                ElixirToken after = tokenFrom(node.end);
                if (after == null || !after.text.equals(")") || after.end != closingEnd.get(open.start)) return;
                //the parentheses of a call, i.e., f(x), or of the arguments of fn, belong to the call
                Map.Entry<Integer, ElixirToken> previous = tokensByStart.lowerEntry(open.start);
                if (previous != null) {
                    ElixirToken token = previous.getValue();
                    boolean adjacent = token.end == open.start;
                    if (token.text.equals("fn")) return;
                    //an operator called as a function, i.e., Kernel.+(days)
                    Map.Entry<Integer, ElixirToken> dot = tokensByStart.lowerEntry(token.start);
                    if (adjacent && dot != null && dot.getValue().text.equals(".") && dot.getValue().end == token.start) return;
                    if (adjacent && (token.type == ElixirToken.Type.IDENT || token.type == ElixirToken.Type.ALIAS || token.text.equals(")")
                            || token.text.equals("]") || token.text.equals("}") || token.text.equals("."))) return;
                }
                node.start = open.start;
                node.end = after.end;
            }
        }

        /** the arguments of a clause of fn in parentheses, i.e., fn(a, b) -> or fn () when, are a block, as in the hand-written parser */
        private void clauseArguments(ElixirNode clause) {
            if (clause.kind != Kind.CLAUSE) return;
            Map.Entry<Integer, ElixirToken> before = tokensByStart.lowerEntry(clause.start);
            ElixirToken open = before == null ? null : before.getValue();
            if (open == null || !open.text.equals("(") || !closingEnd.containsKey(open.start)) {
                open = tokensByStart.get(clause.start);
                if (open == null || !open.text.equals("(") || !closingEnd.containsKey(open.start)) return;
            }
            int close = closingEnd.get(open.start);
            ElixirToken after = tokenFrom(close);
            if (after == null || !(after.text.equals("->") || after.text.equals("when"))) return;
            //the parentheses around the clause itself, i.e., (term -> term), are not its arguments
            if (clause.body != null && close > clause.body.start) return;
            for (ElixirNode argument : clause.children) {
                if (argument.start < open.start || argument.end > close) return;
            }
            clause.start = open.start;
            if (clause.children.size() == 1) {
                //a single argument spans the parentheses
                clause.children.get(0).start = open.start;
                clause.children.get(0).end = close;
                return;
            }
            ElixirNode arguments = new ElixirNode(Kind.BLOCK, null, open.start, close);
            for (ElixirNode argument : clause.children) arguments.add(argument);
            clause.children.clear();
            clause.add(arguments);
            clause.start = open.start;
        }

        /** the offset of the next token from an offset: after whitespace and comments */
        private int skipBlank(int i) {
            while (i < source.length()) {
                char c = source.charAt(i);
                if (Character.isWhitespace(c)) i++;
                else if (c == '#') { while (i < source.length() && source.charAt(i) != '\n') i++; }
                else break;
            }
            return i;
        }

        /** a literal takes its text, and a string its parts, from the token of the lexer at its start */
        private void leaf(ElixirNode node) {
            ElixirToken token = node.start >= 0 ? tokensByStart.get(node.start) : null;
            //a parenthesized literal, i.e., &("a#{&1}"), spans its parentheses and takes its text from the token inside
            int closing = -1;
            while (token != null && token.text.equals("(") && closingEnd.containsKey(token.start)) {
                closing = Math.max(closing, closingEnd.get(token.start));
                token = tokenFrom(token.end);
            }
            if (token != null && token.type != ElixirToken.Type.NEWLINE) {
                node.value = token.text;
                node.parts = token.parts;
                node.end = Math.max(token.end, closing);
            }
            else if (node.start >= 0 && node.end >= node.start) {
                node.value = source.substring(node.start, node.end);
            }
        }

        /**
         * a node spans its parts: a node without a position takes their span, as an empty block of the hand-written parser,
         * and a node ends no sooner than its parts, whose leaves end where their tokens end (Sourceror ends some strings early)
         */
        private void fillPositions(ElixirNode node) {
            int start = Integer.MAX_VALUE, end = -1;
            List<ElixirNode> parts = new ArrayList<>(node.children);
            if (node.receiver != null) parts.add(node.receiver);
            if (node.body != null) parts.add(node.body);
            if (node.guard != null) parts.add(node.guard);
            for (ElixirNode part : parts) {
                if (part.start >= 0) start = Math.min(start, part.start);
                end = Math.max(end, part.end);
            }
            if (node.start < 0) node.start = start == Integer.MAX_VALUE ? Math.max(0, end) : start;
            else if (start != Integer.MAX_VALUE) node.start = Math.min(node.start, start);
            if (node.end < 0) node.end = end;
            node.end = Math.max(node.end, node.start);
        }
    }
}
