package extension.base.lang.elixir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Parses Elixir files with the parser the run chose: the hand-written parser (the default), or the official Elixir parser,
 * through an Elixir process, with -Drm.elixir.parser=official (or RM_ELIXIR_PARSER=official).
 *
 * With the official parser, a file falls back to the hand-written parser, with a warning, when Elixir cannot be run,
 * when the official parser rejects the file (i.e., a broken intermediate commit), or when its tree cannot be converted.
 * The run counts how many files each parser read, and why each fallback happened: the counts are printed at the end of
 * the run, and written as JSON to the file given by -Drm.elixir.parser.stats=<file>.
 */
public final class ElixirParsing {

    public static final String MODE_PROPERTY = "rm.elixir.parser";
    public static final String EXECUTABLE_PROPERTY = "rm.elixir.executable";
    public static final String STATS_PROPERTY = "rm.elixir.parser.stats";

    /** a parsed file: its tree, its syntax errors, its comments, and the parser that read it ("official" or "builtin") */
    public record Result(ElixirNode tree, List<String> errors, List<ElixirLexer.Comment> comments, String parser) {}

    /** how many files each parser read: the files whose model a run built, i.e., a file in each of the two versions of a commit */
    public static final class Stats {
        public final AtomicInteger official = new AtomicInteger();
        public final AtomicInteger builtin = new AtomicInteger();
        public final AtomicInteger fallbackUnavailable = new AtomicInteger();
        public final AtomicInteger fallbackSyntax = new AtomicInteger();
        public final AtomicInteger fallbackUnsupported = new AtomicInteger();
        public final AtomicInteger fallbackTimeout = new AtomicInteger();
        /** the files that fell back, with the reason, up to 1000 */
        public final List<String> fallbacks = new ArrayList<>();

        public int fallbacks() {
            return fallbackUnavailable.get() + fallbackSyntax.get() + fallbackUnsupported.get() + fallbackTimeout.get();
        }

        public String summary() {
            return "Elixir files read by the official parser: " + official.get() + "; by the built-in parser: " + (builtin.get() + fallbacks())
                    + " (" + builtin.get() + " by choice, " + fallbacks() + " as a fallback: " + fallbackSyntax.get() + " rejected by the official parser, "
                    + fallbackUnsupported.get() + " not converted, " + fallbackTimeout.get() + " timed out, " + fallbackUnavailable.get() + " with Elixir unavailable)";
        }

        public String toJson() {
            StringBuilder sb = new StringBuilder("{");
            sb.append("\"official\":").append(official.get()).append(",\"builtin\":").append(builtin.get())
                    .append(",\"fallback\":{\"syntax\":").append(fallbackSyntax.get()).append(",\"unsupported\":").append(fallbackUnsupported.get())
                    .append(",\"timeout\":").append(fallbackTimeout.get()).append(",\"unavailable\":").append(fallbackUnavailable.get()).append("},\"fallbacks\":[");
            synchronized (fallbacks) {
                for (int i = 0; i < fallbacks.size(); i++) {
                    sb.append(i > 0 ? "," : "").append('"').append(fallbacks.get(i).replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ")).append('"');
                }
            }
            return sb.append("]}").toString();
        }
    }

    private static final Stats STATS = new Stats();
    private static volatile String mode;
    private static ElixirOfficialParser official;
    private static boolean unavailableWarned;
    private static boolean reportRegistered;
    /** the official trees as JSON (or the fallback reason) by file content: a file is parsed by several steps of a run */
    private static final Map<String, ElixirOfficialParser.Answer> CACHE = new LinkedHashMap<>(256, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, ElixirOfficialParser.Answer> eldest) {
            return size() > 512;
        }
    };

    private ElixirParsing() {
    }

    public static Stats stats() {
        return STATS;
    }

    /** the parser a run uses: "official" or "builtin" */
    public static String mode() {
        if (mode == null) {
            String chosen = System.getProperty(MODE_PROPERTY, System.getenv("RM_ELIXIR_PARSER"));
            mode = "official".equalsIgnoreCase(chosen) ? "official" : "builtin";
        }
        return mode;
    }

    /** chooses the parser for the rest of the run, i.e., in a test */
    public static synchronized void setMode(String newMode) {
        mode = "official".equalsIgnoreCase(newMode) ? "official" : "builtin";
        CACHE.clear();
    }

    /** runs the official parser with another Elixir executable, i.e., in a test; null goes back to the configured one */
    public static synchronized void setExecutable(String executable) {
        if (official != null) official.close();
        official = executable == null ? null : new ElixirOfficialParser(executable);
        unavailableWarned = false;
        CACHE.clear();
    }

    public static ElixirNode parseTree(String source) {
        return parse(source, null).tree();
    }

    public static Result parse(String source) {
        return parse(source, null);
    }

    /** parses a file, with the path used in warnings */
    public static Result parse(String source, String filePath) {
        if (!"official".equals(mode())) {
            //a file of the run is counted when its model is built, though the detectors parse parts of it again
            if (filePath != null) STATS.builtin.incrementAndGet();
            return builtin(source);
        }
        ElixirOfficialParser.Answer answer;
        synchronized (ElixirParsing.class) {
            registerReport();
            answer = CACHE.get(source);
            if (answer == null) {
                if (official == null) {
                    official = new ElixirOfficialParser(System.getProperty(EXECUTABLE_PROPERTY, "elixir"));
                }
                answer = official.parse(source);
                CACHE.put(source, answer);
            }
        }
        ElixirLexer lexer = new ElixirLexer(source);
        List<ElixirToken> tokens = lexer.tokenize();
        if (answer.json() != null) {
            try {
                ElixirNode tree = ElixirOfficialParser.toTree(answer.json(), source, tokens);
                if (filePath != null) STATS.official.incrementAndGet();
                return new Result(tree, List.of(), lexer.getComments(), "official");
            }
            catch (RuntimeException e) {
                answer = new ElixirOfficialParser.Answer(null, ElixirOfficialParser.Failure.UNSUPPORTED, e.toString());
                synchronized (ElixirParsing.class) {
                    CACHE.put(source, answer);
                }
            }
        }
        //a file of the run is counted, and warned about, each time its model is built; the detectors parse parts of it without a path
        if (filePath != null) fallback(answer, filePath);
        Result result = builtin(source);
        return new Result(result.tree(), result.errors(), result.comments(), "builtin");
    }

    private static Result builtin(String source) {
        ElixirParser parser = new ElixirParser(source);
        ElixirNode tree = parser.parseFile();
        return new Result(tree, parser.getErrors(), parser.getComments(), "builtin");
    }

    private static void fallback(ElixirOfficialParser.Answer answer, String filePath) {
        String file = filePath != null ? filePath : "a file";
        //the first line of Elixir's message, without its hints
        String message = answer.message() == null ? "" : answer.message().lines().findFirst().orElse("").strip();
        switch (answer.failure()) {
            case UNAVAILABLE -> {
                STATS.fallbackUnavailable.incrementAndGet();
                synchronized (ElixirParsing.class) {
                    if (!unavailableWarned) {
                        unavailableWarned = true;
                        System.err.println("Warning: the official Elixir parser is unavailable (" + message + "); the built-in parser reads the Elixir files");
                    }
                }
                return;
            }
            case SYNTAX -> STATS.fallbackSyntax.incrementAndGet();
            case TIMEOUT -> STATS.fallbackTimeout.incrementAndGet();
            default -> STATS.fallbackUnsupported.incrementAndGet();
        }
        System.err.println("Warning: the official Elixir parser could not read " + file + " (" + message + "); the built-in parser reads it");
        synchronized (STATS.fallbacks) {
            if (STATS.fallbacks.size() < 1000) STATS.fallbacks.add(answer.failure() + " " + file + ": " + message);
        }
    }

    /** prints the counts at the end of the run, and writes them to the stats file if one was given */
    private static void registerReport() {
        if (reportRegistered) return;
        reportRegistered = true;
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.err.println(STATS.summary());
            String file = System.getProperty(STATS_PROPERTY);
            if (file != null) {
                try {
                    Files.writeString(Path.of(file), STATS.toJson(), StandardCharsets.UTF_8);
                }
                catch (IOException e) {
                    System.err.println("Warning: could not write the Elixir parser counts to " + file + ": " + e.getMessage());
                }
            }
            synchronized (ElixirParsing.class) {
                if (official != null) official.close();
            }
        }));
    }
}
