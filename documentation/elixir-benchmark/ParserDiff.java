import extension.base.lang.elixir.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;

/**
 * Compares the trees of the hand-written Elixir parser and of the official Elixir parser (through Sourceror)
 * on every .ex and .exs file of the folders given, outside deps, and prints the first difference of each file, by kind.
 * Usage, after ./gradlew installDist in the root of RefactoringMiner, with Elixir 1.18 or later on the PATH:
 *   java -cp "build/install/RefactoringMiner/lib/*" documentation/elixir-benchmark/ParserDiff.java /path/to/phoenix /path/to/ecto ...
 */
public class ParserDiff {
	static String src;
	static String where(ElixirNode n) {
		int line = 1; for (int i = 0; i < Math.min(n.start, src.length()); i++) if (src.charAt(i) == '\n') line++;
		return "line " + line;
	}
	static String text(ElixirNode n) {
		if (n.start < 0 || n.end > src.length() || n.end < n.start) return "?";
		String t = src.substring(n.start, n.end).replace("\n", "\\n");
		return t.length() > 60 ? t.substring(0, 60) + "…" : t;
	}
	/** the first difference, as [category, detail] */
	static String[] diff(ElixirNode a, ElixirNode b, String path) {
		if (a == null || b == null) return a == b ? null : new String[]{"missing " + (a == null ? "builtin" : "official") + " at " + path, ""};
		if (a.kind != b.kind) return new String[]{"kind " + a.kind + " vs " + b.kind, path + " " + where(a) + " builtin «" + text(a) + "» official «" + text(b) + "»"};
		if (!Objects.equals(a.value, b.value)) return new String[]{"value " + a.kind, path + " " + where(a) + " " + a.value + " vs " + b.value};
		if (a.start != b.start || a.end != b.end) return new String[]{"span " + a.kind + (a.start != b.start ? " start" : " end"), path + " " + where(a) + " builtin «" + text(a) + "» official «" + text(b) + "»"};
		if (a.parens != b.parens) return new String[]{"parens " + a.kind, path + " " + where(a) + " «" + text(a) + "»"};
		if (a.anonymous != b.anonymous) return new String[]{"anonymous", path + " " + where(a)};
		if (a.clauses != b.clauses) return new String[]{"clauses", path + " " + where(a) + " «" + text(a) + "»"};
		if (a.doStart != b.doStart) return new String[]{"doStart", path + " " + where(a)};
		if (a.children.size() != b.children.size()) return new String[]{"children " + a.kind + " " + a.children.size() + " vs " + b.children.size(), path + " " + where(a) + " «" + text(a) + "»"};
		String[] d;
		if ((d = diff(a.receiver, b.receiver, path + "/r")) != null) return d;
		for (int i = 0; i < a.children.size(); i++) if ((d = diff(a.children.get(i), b.children.get(i), path + "/" + a.kind + i)) != null) return d;
		if ((d = diff(a.guard, b.guard, path + "/g")) != null) return d;
		if ((d = diff(a.body, b.body, path + "/b")) != null) return d;
		Set<String> keys = new LinkedHashSet<>(); if (a.doBlock != null) keys.addAll(a.doBlock.keySet()); if (b.doBlock != null) keys.addAll(b.doBlock.keySet());
		for (String k : keys) if ((d = diff(a.doBlock == null ? null : a.doBlock.get(k), b.doBlock == null ? null : b.doBlock.get(k), path + "/" + k)) != null) return d;
		int ai = a.interpolations == null ? 0 : a.interpolations.size(), bi = b.interpolations == null ? 0 : b.interpolations.size();
		if (ai != bi) return new String[]{"interpolations", path + " " + where(a)};
		for (int i = 0; i < ai; i++) if ((d = diff(a.interpolations.get(i), b.interpolations.get(i), path + "/i" + i)) != null) return d;
		return null;
	}
	public static void main(String[] args) throws Exception {
		ElixirParsing.setMode("official");
		Map<String, Integer> categories = new TreeMap<>();
		Map<String, String> example = new HashMap<>();
		int files = 0, same = 0, builtinErrors = 0, fallback = 0;
		List<Path> paths = new ArrayList<>();
		for (String repo : args) try (Stream<Path> w = Files.walk(Path.of(repo))) { w.filter(p -> p.toString().matches(".*\\.exs?$") && !p.toString().contains("/deps/") && !p.toString().contains("/.git/")).sorted().forEach(paths::add); }
		for (Path p : paths) {
			files++;
			src = Files.readString(p);
			ElixirParser builtinParser = new ElixirParser(src);
			ElixirNode a = builtinParser.parseFile();
			ElixirParsing.Result r = ElixirParsing.parse(src, p.toString());
			if (!r.parser().equals("official")) { fallback++; continue; }
			if (!builtinParser.getErrors().isEmpty()) { builtinErrors++; continue; }
			String[] d = diff(a, r.tree(), "");
			if (d == null) { same++; continue; }
			categories.merge(d[0], 1, Integer::sum);
			example.merge(d[0], p + " " + d[1], (x, y) -> x.split("\n").length < 3 ? x + "\n      " + y : x);
		}
		System.out.println("files=" + files + " same=" + same + " different=" + (files - same - builtinErrors - fallback) + " with errors of the hand-written parser (not compared)=" + builtinErrors + " read by the hand-written parser as a fallback=" + fallback);
		categories.entrySet().stream().sorted((x, y) -> y.getValue() - x.getValue()).forEach(e -> System.out.println(e.getValue() + "  " + e.getKey() + "\n      " + example.get(e.getKey())));
		System.out.println(ElixirParsing.stats().summary());
		System.exit(0);
	}
}
