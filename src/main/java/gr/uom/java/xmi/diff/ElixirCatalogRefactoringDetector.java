package gr.uom.java.xmi.diff;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import org.refactoringminer.api.Refactoring;
import org.refactoringminer.api.RefactoringType;

import extension.base.lang.elixir.ElixirNode;
import extension.base.lang.elixir.ElixirNode.Kind;
import extension.base.lang.elixir.ElixirParser;
import gr.uom.java.xmi.LocationInfo;
import gr.uom.java.xmi.LocationInfo.CodeElementType;
import gr.uom.java.xmi.UMLModel;
import gr.uom.java.xmi.UMLOperation;
import gr.uom.java.xmi.VariableDeclarationContainer;
import gr.uom.java.xmi.decomposition.UMLOperationBodyMapper;

/**
 * Detects refactorings of the catalog of Elixir refactorings (https://github.com/lucasvegi/Elixir-Refactorings) inside the functions
 * matched between two versions, on their original Elixir syntax, which the Lang AST does not keep, i.e., a pipe is a call and a cond is a chain of ifs.
 * <p>
 * Each refactoring is a pair of forms of the same code, both reduced to the same key, i.e., the conditions of a chain of ifs and of a cond.
 * It is detected when the form before with a key is in the function before and not after, and the form after with the same key is in the function after and not before.
 */
public class ElixirCatalogRefactoringDetector {

	/** the forms before and after of one refactoring, each found in a syntax tree with its key */
	private interface Form {
		void collect(Function function, Map<String, ElixirNode> found);
	}

	private record Pattern(RefactoringType type, Form before, Form after) {}

	private static final List<Pattern> PATTERNS = List.of(
			new Pattern(RefactoringType.TRANSFORM_NESTED_IF_INTO_COND, ElixirCatalogRefactoringDetector::nestedIfs, ElixirCatalogRefactoringDetector::conds),
			new Pattern(RefactoringType.TRANSFORM_IF_WITH_PATTERN_MATCHING_INTO_CASE, ElixirCatalogRefactoringDetector::ifsWithMatch, ElixirCatalogRefactoringDetector::caseClauses),
			new Pattern(RefactoringType.TRANSFORM_NEGATED_UNLESS_INTO_IF, ElixirCatalogRefactoringDetector::negatedUnlesses, ElixirCatalogRefactoringDetector::ifs),
			new Pattern(RefactoringType.REMOVE_SINGLE_PIPE, ElixirCatalogRefactoringDetector::singlePipes, ElixirCatalogRefactoringDetector::directCalls),
			new Pattern(RefactoringType.REPLACE_FUNCTION_CALL_WITH_RAW_VALUE_IN_PIPELINE_START, ElixirCatalogRefactoringDetector::pipelinesStartingWithCall, ElixirCatalogRefactoringDetector::pipelinesStartingWithRawValue),
			new Pattern(RefactoringType.REPLACE_ENUM_WITH_STREAM, ElixirCatalogRefactoringDetector::enumPipelines, ElixirCatalogRefactoringDetector::streamPipelines),
			new Pattern(RefactoringType.DEFAULT_VALUE_FOR_ABSENT_KEY_IN_MAP, ElixirCatalogRefactoringDetector::hasKeyIfs, ElixirCatalogRefactoringDetector::mapGetsWithDefault),
			new Pattern(RefactoringType.SIMPLIFY_CHECK_BY_USING_TRUTHNESS, ElixirCatalogRefactoringDetector::nilCheckIfs, ElixirCatalogRefactoringDetector::shortCircuitOrs),
			new Pattern(RefactoringType.REDUCE_BOOLEAN_EQUALITY_EXPRESSION, ElixirCatalogRefactoringDetector::equalityDisjunctions, ElixirCatalogRefactoringDetector::inLists));

	/** A function, i.e., one or more clauses, parsed from its source in the file, with all its nodes and their parents. */
	private static class Function {
		final VariableDeclarationContainer container;
		final String fileContent;
		final String source;
		final int offset;
		final List<ElixirNode> nodes = new ArrayList<>();
		final Map<ElixirNode, ElixirNode> parents = new IdentityHashMap<>();

		Function(VariableDeclarationContainer container, String fileContent) {
			this.container = container;
			this.fileContent = fileContent;
			LocationInfo location = container.getLocationInfo();
			this.offset = Math.max(0, Math.min(location.getStartOffset(), fileContent.length()));
			int end = Math.max(offset, Math.min(location.getEndOffset() + 1, fileContent.length()));
			this.source = fileContent.substring(offset, end);
			ElixirNode file = new ElixirParser(source).parseFile();
			walk(file, null);
		}

		private void walk(ElixirNode node, ElixirNode parent) {
			if (node == null || parents.containsKey(node)) return;
			nodes.add(node);
			parents.put(node, parent);
			walk(node.receiver, node);
			for (ElixirNode child : node.children) walk(child, node);
			walk(node.guard, node);
			walk(node.body, node);
			if (node.doBlock != null) {
				for (ElixirNode section : node.doBlock.values()) walk(section, node);
			}
			if (node.interpolations != null) {
				for (ElixirNode interpolation : node.interpolations) walk(interpolation, node);
			}
		}

		String text(ElixirNode node) {
			int start = Math.max(0, Math.min(node.start, source.length()));
			int end = Math.max(start, Math.min(node.end, source.length()));
			return source.substring(start, end);
		}

		/** the text without layout, the parentheses around it and the empty parentheses of a call, i.e., Enum.sort() is Enum.sort */
		String key(ElixirNode node) {
			if (node == null) return "";
			String text = text(node).replaceAll("\\s+", " ").strip();
			while (text.startsWith("(") && text.endsWith(")") && balanced(text.substring(1, text.length() - 1))) {
				text = text.substring(1, text.length() - 1).strip();
			}
			return text.replaceAll("\\(\\s*\\)", "").replaceAll("\\s*([(),\\[\\]{}])\\s*", "$1");
		}

		ElixirNode parent(ElixirNode node) {
			return parents.get(node);
		}
	}

	private static boolean balanced(String text) {
		int depth = 0;
		for (char c : text.toCharArray()) {
			if (c == '(') depth++;
			else if (c == ')' && --depth < 0) return false;
		}
		return depth == 0;
	}

	public static List<Refactoring> detect(UMLModelDiff modelDiff, UMLModel parentModel, UMLModel childModel) {
		List<Refactoring> refactorings = new ArrayList<>();
		if (parentModel == null || childModel == null || parentModel.getElixirSourceMap().isEmpty() || childModel.getElixirSourceMap().isEmpty()) {
			return refactorings;
		}
		List<UMLClassBaseDiff> classDiffs = new ArrayList<>();
		classDiffs.addAll(modelDiff.getCommonClassDiffList());
		classDiffs.addAll(modelDiff.getClassMoveDiffList());
		classDiffs.addAll(modelDiff.getInnerClassMoveDiffList());
		classDiffs.addAll(modelDiff.getClassRenameDiffList());
		for (UMLClassBaseDiff classDiff : classDiffs) {
			for (UMLOperationBodyMapper mapper : classDiff.getOperationBodyMapperList()) {
				VariableDeclarationContainer container1 = mapper.getContainer1();
				VariableDeclarationContainer container2 = mapper.getContainer2();
				//the functions only, not a module attribute whose value holds code, which would report the same refactoring again
				if (!(container1 instanceof UMLOperation) || !(container2 instanceof UMLOperation)) continue;
				String content1 = parentModel.getElixirSourceMap().get(container1.getLocationInfo().getFilePath());
				String content2 = childModel.getElixirSourceMap().get(container2.getLocationInfo().getFilePath());
				if (content1 == null || content2 == null) continue;
				Function function1 = new Function(container1, content1);
				Function function2 = new Function(container2, content2);
				for (Pattern pattern : PATTERNS) {
					detect(pattern, function1, function2, refactorings);
				}
			}
		}
		return refactorings;
	}

	private static void detect(Pattern pattern, Function function1, Function function2, List<Refactoring> refactorings) {
		Set<String> reported = new java.util.HashSet<>();
		for (Refactoring r : refactorings) {
			ElixirCatalogRefactoring e = (ElixirCatalogRefactoring) r;
			reported.add(e.getRefactoringType() + " " + e.leftSide().get(0) + " " + e.rightSide().get(0));
		}
		Map<String, ElixirNode> before1 = new LinkedHashMap<>();
		pattern.before().collect(function1, before1);
		if (before1.isEmpty()) return;
		Map<String, ElixirNode> after2 = new LinkedHashMap<>();
		pattern.after().collect(function2, after2);
		if (after2.isEmpty()) return;
		Map<String, ElixirNode> before2 = new LinkedHashMap<>();
		pattern.before().collect(function2, before2);
		Map<String, ElixirNode> after1 = new LinkedHashMap<>();
		pattern.after().collect(function1, after1);
		for (Map.Entry<String, ElixirNode> entry : before1.entrySet()) {
			String key = entry.getKey();
			ElixirNode after = after2.get(key);
			//the form before is gone, and the form after is new
			if (after != null && !before2.containsKey(key) && !after1.containsKey(key)) {
				ElixirNode before = entry.getValue();
				ElixirCatalogRefactoring refactoring = new ElixirCatalogRefactoring(pattern.type(), describe(function1, before), describe(function2, after),
						location(function1, before), location(function2, after), function1.container, function2.container);
				//the same code may be in two matched functions, i.e., the clauses of a function and a function with the same body
				if (reported.add(refactoring.getRefactoringType() + " " + refactoring.leftSide().get(0) + " " + refactoring.rightSide().get(0))) {
					refactorings.add(refactoring);
				}
			}
		}
	}

	/** the code in one line without comments: a whole expression, or the first line of a block, i.e., cond do */
	private static String describe(Function function, ElixirNode node) {
		String text = function.text(node).replaceAll("(?m)\\s#(?!\\{)[^\\n]*$", "").strip();
		boolean block = node.doBlock != null;
		int newline = text.indexOf('\n');
		if (block && newline >= 0) text = text.substring(0, newline);
		return text.replaceAll("\\s+", " ").strip();
	}

	private static LocationInfo location(Function function, ElixirNode node) {
		int start = function.offset + Math.max(0, node.start);
		int end = Math.max(start, function.offset + Math.min(node.end, function.source.length()));
		return new LocationInfo(function.container.getLocationInfo().getSourceFolder(), function.container.getLocationInfo().getFilePath(),
				start, end - start, end, CodeElementType.EXPRESSION_STATEMENT, function.fileContent);
	}

	// ---------------------------------------------------------------- helpers on the syntax tree

	private static boolean isLocalCall(ElixirNode node, String name) {
		return node != null && node.kind == Kind.CALL && node.receiver == null && !node.anonymous && name.equals(node.value);
	}

	private static boolean isRemoteCall(ElixirNode node, String module, String name) {
		return node != null && node.kind == Kind.CALL && !node.anonymous && node.receiver != null && node.receiver.kind == Kind.ALIAS
				&& module.equals(node.receiver.value) && name.equals(node.value);
	}

	/** the do, else or other section of a call, as a do block or as a keyword, i.e., if c, do: x, else: y */
	private static ElixirNode section(ElixirNode call, String name) {
		if (call.doBlock != null && call.doBlock.containsKey(name)) return call.doBlock.get(name);
		return call.keyword(name);
	}

	/** the only expression of a section, or null when it has several */
	private static ElixirNode single(ElixirNode section) {
		if (section == null) return null;
		if (section.kind == Kind.BLOCK) {
			return section.children.size() == 1 && !section.clauses ? single(section.children.get(0)) : null;
		}
		return section;
	}

	/** the condition of an if or an unless, i.e., c in if c do or if(c) do */
	private static ElixirNode condition(ElixirNode call) {
		List<ElixirNode> arguments = call.argumentsWithoutDoKeywords();
		return arguments.size() == 1 ? arguments.get(0) : null;
	}

	private static boolean isIf(ElixirNode node) {
		return isLocalCall(node, "if") && condition(node) != null && section(node, "do") != null;
	}

	/** the calls of a pipeline, from its start, i.e., [x, f(), g(1)] for x |> f() |> g(1) */
	private static List<ElixirNode> pipeline(ElixirNode pipe) {
		List<ElixirNode> steps = new ArrayList<>();
		ElixirNode node = pipe;
		while (node.isBinary("|>")) {
			steps.add(node.child(1));
			node = node.child(0);
		}
		steps.add(node);
		Collections.reverse(steps);
		return steps;
	}

	/** the pipes that are not the left side of another pipe, i.e., the whole pipelines */
	private static List<ElixirNode> pipelines(Function function) {
		List<ElixirNode> pipelines = new ArrayList<>();
		for (ElixirNode node : function.nodes) {
			if (node.isBinary("|>")) {
				ElixirNode parent = function.parent(node);
				if (parent == null || !parent.isBinary("|>") || parent.child(0) != node) pipelines.add(node);
			}
		}
		return pipelines;
	}

	/** a call written as callee(arguments), with the piped value as first argument when there is one */
	private static String call(Function function, ElixirNode call, String pipedValue) {
		if (call == null || call.kind != Kind.CALL || call.anonymous || "{}".equals(call.value)) return null;
		StringBuilder sb = new StringBuilder();
		if (call.receiver != null) sb.append(function.key(call.receiver)).append('.');
		sb.append(call.value).append('(');
		List<String> arguments = new ArrayList<>();
		if (pipedValue != null) arguments.add(pipedValue);
		for (ElixirNode argument : call.children) arguments.add(function.key(argument));
		sb.append(String.join(",", arguments)).append(')');
		return sb.toString();
	}

	private static ElixirNode asCall(ElixirNode step) {
		if (step != null && step.kind == Kind.VAR) {
			//a pipe into a local function without parentheses, i.e., x |> trim
			return new ElixirNode(Kind.CALL, step.value, step.start, step.end);
		}
		return step;
	}

	// ---------------------------------------------------------------- Transform nested "if" statements into a "cond"

	/** the chain of conditions of an if whose else is another if, i.e., [a, b] for if a do .. else if b do .. else .. end end */
	private static void nestedIfs(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (!isIf(node)) continue;
			ElixirNode parent = function.parent(node);
			ElixirNode grandParent = parent != null ? function.parent(parent) : null;
			boolean elseOfAnotherIf = (parent != null && isIf(parent) && section(parent, "else") == node)
					|| (grandParent != null && isIf(grandParent) && section(grandParent, "else") == parent);
			if (elseOfAnotherIf) continue;
			List<String> conditions = new ArrayList<>();
			ElixirNode current = node;
			while (isIf(current)) {
				conditions.add(function.key(condition(current)));
				current = single(section(current, "else"));
			}
			if (conditions.size() >= 2) found.putIfAbsent(String.join(" ; ", conditions), node);
		}
	}

	/** the conditions of a cond, without its last true clause */
	private static void conds(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (!isLocalCall(node, "cond")) continue;
			ElixirNode clauses = section(node, "do");
			if (clauses == null || !clauses.clauses) continue;
			List<String> conditions = new ArrayList<>();
			for (ElixirNode clause : clauses.children) {
				ElixirNode condition = clause.child(0);
				if (condition == null) continue;
				boolean catchAll = condition.kind == Kind.BOOL && condition.value.equals("true") || condition.kind == Kind.ATOM;
				if (!catchAll) conditions.add(function.key(condition));
			}
			if (conditions.size() >= 2) found.putIfAbsent(String.join(" ; ", conditions), node);
		}
	}

	// ---------------------------------------------------------------- Transform "if" statements using pattern matching into a "case"

	/** an if whose condition is a match, by its matched expression, pattern and body, i.e., File.read(f) | {:ok, c} | f(c) */
	private static void ifsWithMatch(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (!isIf(node) || !condition(node).isBinary("=")) continue;
			ElixirNode match = condition(node);
			found.putIfAbsent(function.key(match.child(1)) + " | " + function.key(match.child(0)) + " | " + function.key(section(node, "do")), node);
		}
	}

	/** each clause of a case, by the expression of the case, its pattern and its body */
	private static void caseClauses(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (!isLocalCall(node, "case") || node.children.isEmpty()) continue;
			ElixirNode clauses = section(node, "do");
			if (clauses == null || !clauses.clauses) continue;
			String subject = function.key(node.child(0));
			for (ElixirNode clause : clauses.children) {
				if (clause.children.size() != 1 || clause.guard != null) continue;
				found.putIfAbsent(subject + " | " + function.key(clause.child(0)) + " | " + function.key(clause.body), node);
			}
		}
	}

	// ---------------------------------------------------------------- Transform "unless" with negated conditions into "if"

	/** an unless with a negated condition, by the condition without its negation and the body, i.e., allowed? | proceed() for unless !allowed? */
	private static void negatedUnlesses(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (!isLocalCall(node, "unless") || condition(node) == null || section(node, "do") == null) continue;
			ElixirNode condition = condition(node);
			if (condition.kind == Kind.UNARY && (condition.value.equals("!") || condition.value.equals("not"))) {
				found.putIfAbsent(function.key(condition.child(0)) + " | " + function.key(section(node, "do")) + " | " + function.key(section(node, "else")), node);
			}
		}
	}

	private static void ifs(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (isIf(node)) {
				found.putIfAbsent(function.key(condition(node)) + " | " + function.key(section(node, "do")) + " | " + function.key(section(node, "else")), node);
			}
		}
	}

	// ---------------------------------------------------------------- Remove single pipe

	/** a pipeline of one call, as the call with the piped value as first argument, i.e., Enum.reverse(list) for list |> Enum.reverse() */
	private static void singlePipes(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode pipe : pipelines(function)) {
			List<ElixirNode> steps = pipeline(pipe);
			if (steps.size() != 2) continue;
			String call = call(function, asCall(steps.get(1)), function.key(steps.get(0)));
			if (call != null) found.putIfAbsent(call, pipe);
		}
	}

	/** a call with arguments that is not a step of a pipeline */
	private static void directCalls(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (node.kind != Kind.CALL || node.children.isEmpty() || node.anonymous) continue;
			ElixirNode parent = function.parent(node);
			if (parent != null && parent.isBinary("|>")) continue;
			String call = call(function, node, null);
			if (call != null) found.putIfAbsent(call, node);
		}
	}

	// ---------------------------------------------------------------- Replace function call with raw value in a pipeline start

	/** the steps of a pipeline as calls, the first of which has the raw value as first argument */
	private static String steps(Function function, String raw, List<ElixirNode> calls) {
		List<String> steps = new ArrayList<>();
		for (ElixirNode step : calls) {
			String call = call(function, asCall(step), null);
			if (call == null) return null;
			steps.add(call);
		}
		return raw + " |> " + String.join(" |> ", steps);
	}

	/** a pipeline that starts with a call with arguments, i.e., Enum.map(list, f) |> Enum.sort(), as list |> Enum.map(f) |> Enum.sort() */
	private static void pipelinesStartingWithCall(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode pipe : pipelines(function)) {
			List<ElixirNode> steps = pipeline(pipe);
			ElixirNode start = steps.get(0);
			if (start.kind != Kind.CALL || start.children.isEmpty() || start.anonymous || "{}".equals(start.value)) continue;
			//the call without its first argument
			ElixirNode rest = new ElixirNode(Kind.CALL, start.value, start.start, start.end);
			rest.receiver = start.receiver;
			rest.children.addAll(start.children.subList(1, start.children.size()));
			List<ElixirNode> calls = new ArrayList<>();
			calls.add(rest);
			calls.addAll(steps.subList(1, steps.size()));
			String key = steps(function, function.key(start.child(0)), calls);
			if (key != null) found.putIfAbsent(key, pipe);
		}
	}

	/** a pipeline that starts with a value that is not a call with arguments */
	private static void pipelinesStartingWithRawValue(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode pipe : pipelines(function)) {
			List<ElixirNode> steps = pipeline(pipe);
			ElixirNode start = steps.get(0);
			if (start.kind == Kind.CALL && !start.children.isEmpty()) continue;
			String key = steps(function, function.key(start), steps.subList(1, steps.size()));
			if (key != null) found.putIfAbsent(key, pipe);
		}
	}

	// ---------------------------------------------------------------- Replace "Enum" collections with "Stream"

	private static String enumKey(Function function, ElixirNode pipe, boolean streams) {
		List<ElixirNode> steps = pipeline(pipe);
		List<String> keys = new ArrayList<>();
		keys.add(function.key(steps.get(0)));
		boolean hasEnum = false, hasStream = false;
		for (int i = 1; i < steps.size(); i++) {
			ElixirNode step = asCall(steps.get(i));
			String call = call(function, step, null);
			if (call == null) return null;
			if (isRemoteCall(step, "Enum", step.value)) hasEnum = true;
			if (isRemoteCall(step, "Stream", step.value)) {
				hasStream = true;
				call = "Enum" + call.substring("Stream".length());
			}
			keys.add(call);
		}
		ElixirNode last = steps.get(steps.size() - 1);
		//the lazy operations of a Stream are run by a function of Enum at the end of the pipeline
		boolean endsWithEnum = isRemoteCall(asCall(last), "Enum", asCall(last).value);
		if (streams ? !(hasStream && endsWithEnum) : !(hasEnum && !hasStream)) return null;
		return String.join(" |> ", keys);
	}

	/** a pipeline of functions of Enum, by its steps */
	private static void enumPipelines(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode pipe : pipelines(function)) {
			String key = enumKey(function, pipe, false);
			if (key != null) found.putIfAbsent(key, pipe);
		}
	}

	/** a pipeline of functions of Stream that ends with a function of Enum, by its steps with Enum in place of Stream */
	private static void streamPipelines(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode pipe : pipelines(function)) {
			String key = enumKey(function, pipe, true);
			if (key != null) found.putIfAbsent(key, pipe);
		}
	}

	// ---------------------------------------------------------------- Default value for an absent key in a Map

	/** an if that returns the value of a key when Map.has_key? is true, else a default value, by the map, the key and the default value */
	private static void hasKeyIfs(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (!isIf(node) || !isRemoteCall(condition(node), "Map", "has_key?") || condition(node).children.size() != 2) continue;
			ElixirNode hasKey = condition(node);
			String map = function.key(hasKey.child(0));
			String key = function.key(hasKey.child(1));
			ElixirNode then = single(section(node, "do"));
			ElixirNode otherwise = single(section(node, "else"));
			if (then == null || otherwise == null) continue;
			boolean readsTheKey = (then.kind == Kind.ACCESS && function.key(then.receiver).equals(map) && function.key(then.child(0)).equals(key))
					|| ((isRemoteCall(then, "Map", "get") || isRemoteCall(then, "Map", "fetch!")) && then.children.size() == 2
							&& function.key(then.child(0)).equals(map) && function.key(then.child(1)).equals(key));
			if (readsTheKey) found.putIfAbsent(map + " | " + key + " | " + function.key(otherwise), node);
		}
	}

	private static void mapGetsWithDefault(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (isRemoteCall(node, "Map", "get") && node.children.size() == 3) {
				found.putIfAbsent(function.key(node.child(0)) + " | " + function.key(node.child(1)) + " | " + function.key(node.child(2)), node);
			}
			//a pipe into Map.get, i.e., price |> Map.get("currency", "USD")
			if (node.isBinary("|>") && isRemoteCall(node.child(1), "Map", "get") && node.child(1).children.size() == 2) {
				ElixirNode get = node.child(1);
				found.putIfAbsent(function.key(node.child(0)) + " | " + function.key(get.child(0)) + " | " + function.key(get.child(1)), node);
			}
		}
	}

	// ---------------------------------------------------------------- Simplifying checks by using truthness condition

	/** the value checked for nil by a condition, i.e., x for is_nil(x), x == nil or nil === x */
	private static ElixirNode nilChecked(ElixirNode condition) {
		if (condition == null) return null;
		if ((isLocalCall(condition, "is_nil") || isRemoteCall(condition, "Kernel", "is_nil")) && condition.children.size() == 1) return condition.child(0);
		if (condition.isBinary("==") || condition.isBinary("===")) {
			if (condition.child(1) != null && condition.child(1).kind == Kind.NIL) return condition.child(0);
			if (condition.child(0) != null && condition.child(0).kind == Kind.NIL) return condition.child(1);
		}
		return null;
	}

	/** an if that returns a default value when a value is nil, else the value, by the value and the default value, i.e., price | "$100" */
	private static void nilCheckIfs(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			boolean isIf = isIf(node);
			boolean isUnless = isLocalCall(node, "unless") && condition(node) != null && section(node, "do") != null;
			if (!isIf && !isUnless) continue;
			ElixirNode checked = nilChecked(condition(node));
			ElixirNode then = single(section(node, "do"));
			ElixirNode otherwise = single(section(node, "else"));
			if (checked == null || then == null || otherwise == null) continue;
			String value = function.key(checked);
			//if is_nil(x), do: default, else: x, or unless is_nil(x), do: x, else: default
			ElixirNode returned = isIf ? otherwise : then;
			ElixirNode fallback = isIf ? then : otherwise;
			if (function.key(returned).equals(value)) found.putIfAbsent(value + " | " + function.key(fallback), node);
		}
	}

	private static void shortCircuitOrs(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (node.isBinary("||")) found.putIfAbsent(function.key(node.child(0)) + " | " + function.key(node.child(1)), node);
		}
	}

	// ---------------------------------------------------------------- Reducing a boolean equality expression

	private static boolean isDisjunction(ElixirNode node) {
		return node != null && (node.isBinary("or") || node.isBinary("||"));
	}

	private static void disjuncts(ElixirNode node, List<ElixirNode> operands) {
		if (isDisjunction(node)) {
			disjuncts(node.child(0), operands);
			disjuncts(node.child(1), operands);
		}
		else {
			operands.add(node);
		}
	}

	/** a disjunction of equalities of the same value, by the value and the set of the values it is compared to, i.e., user | ["admin", "agent"] */
	private static void equalityDisjunctions(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (!isDisjunction(node) || isDisjunction(function.parent(node))) continue;
			List<ElixirNode> operands = new ArrayList<>();
			disjuncts(node, operands);
			String value = null;
			Set<String> values = new TreeSet<>();
			for (ElixirNode operand : operands) {
				if (!(operand.isBinary("==") || operand.isBinary("===")) || operand.children.size() != 2) {
					value = null;
					break;
				}
				String left = function.key(operand.child(0));
				if (value == null) value = left;
				else if (!value.equals(left)) {
					value = null;
					break;
				}
				values.add(function.key(operand.child(1)));
			}
			if (value != null && values.size() >= 2) found.putIfAbsent(value + " | " + values, node);
		}
	}

	private static void inLists(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (!node.isBinary("in") || node.child(1) == null || node.child(1).kind != Kind.LIST) continue;
			Set<String> values = new TreeSet<>();
			for (ElixirNode element : node.child(1).children) values.add(function.key(element));
			if (values.size() >= 2) found.putIfAbsent(function.key(node.child(0)) + " | " + values, node);
		}
	}
}
