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
			new Pattern(RefactoringType.REDUCE_BOOLEAN_EQUALITY_EXPRESSION, ElixirCatalogRefactoringDetector::equalityDisjunctions, ElixirCatalogRefactoringDetector::inLists),
			new Pattern(RefactoringType.INTRODUCE_PATTERN_MATCHING_OVER_PARAMETER, ElixirCatalogRefactoringDetector::caseOverParameter, ElixirCatalogRefactoringDetector::clausesOverParameter),
			new Pattern(RefactoringType.FUNCTION_CLAUSES_TO_CASE_CLAUSES, ElixirCatalogRefactoringDetector::clausesOverParameter, ElixirCatalogRefactoringDetector::caseOverParameter),
			new Pattern(RefactoringType.STRUCT_GUARD_TO_MATCHING, ElixirCatalogRefactoringDetector::structGuards, ElixirCatalogRefactoringDetector::structPatterns),
			new Pattern(RefactoringType.TURN_ANONYMOUS_INTO_LOCAL_FUNCTION, ElixirCatalogRefactoringDetector::anonymousFunctions, ElixirCatalogRefactoringDetector::capturesOfAddedFunctions),
			new Pattern(RefactoringType.TRANSFORM_TO_LIST_COMPREHENSION, (f, found) -> enumChains(f, found, 1, 1), ElixirCatalogRefactoringDetector::comprehensions),
			new Pattern(RefactoringType.NESTED_LIST_FUNCTIONS_TO_COMPREHENSION, (f, found) -> enumChains(f, found, 2, Integer.MAX_VALUE), ElixirCatalogRefactoringDetector::comprehensions),
			new Pattern(RefactoringType.SIMPLIFY_LIST_COMPREHENSION, ElixirCatalogRefactoringDetector::comprehensions, (f, found) -> enumChains(f, found, 1, Integer.MAX_VALUE)),
			new Pattern(RefactoringType.MOVE_WITH_CLAUSES_WITHOUT_PATTERN_MATCHING, ElixirCatalogRefactoringDetector::withsWithBareClauses, ElixirCatalogRefactoringDetector::withsWithMovedClauses),
			new Pattern(RefactoringType.REMOVE_REDUNDANT_LAST_CLAUSE_IN_WITH, ElixirCatalogRefactoringDetector::withsWithRedundantLastClause, ElixirCatalogRefactoringDetector::withsReturningExpression),
			new Pattern(RefactoringType.MOVE_EXPRESSION_OUT_OF_CASE, ElixirCatalogRefactoringDetector::casesEndingWithSameExpression, ElixirCatalogRefactoringDetector::casesFollowedByExpression),
			new Pattern(RefactoringType.ELIMINATE_SINGLE_BRANCH, ElixirCatalogRefactoringDetector::singleBranchCases, ElixirCatalogRefactoringDetector::matchesFollowedByStatements),
			new Pattern(RefactoringType.REPLACE_NESTED_CONDITIONAL_IN_CASE_WITH_GUARDS, ElixirCatalogRefactoringDetector::caseBranchesWithIf, ElixirCatalogRefactoringDetector::caseBranchesWithGuard),
			new Pattern(RefactoringType.TRANSFORM_LIST_APPENDS_AND_SUBTRACTS, ElixirCatalogRefactoringDetector::enumConcatsAndRejects, ElixirCatalogRefactoringDetector::listOperators),
			new Pattern(RefactoringType.IMPROVE_LIST_APPENDING_PERFORMANCE, (f, found) -> listAppends(f, found, false), (f, found) -> listAppends(f, found, true)),
			new Pattern(RefactoringType.REPLACE_PIPELINE_WITH_FUNCTION, ElixirCatalogRefactoringDetector::replaceablePipelines, ElixirCatalogRefactoringDetector::replacingFunctions),
			new Pattern(RefactoringType.REPLACE_META_WITH_NORMAL_FUNCTION_APPLICATION, ElixirCatalogRefactoringDetector::applies, ElixirCatalogRefactoringDetector::remoteCalls),
			new Pattern(RefactoringType.REMOVE_UNNECESSARY_LENGTH, ElixirCatalogRefactoringDetector::lengthGuards, ElixirCatalogRefactoringDetector::listPatterns),
			new Pattern(RefactoringType.EQUALITY_GUARD_TO_PATTERN_MATCHING, ElixirCatalogRefactoringDetector::equalityGuards, ElixirCatalogRefactoringDetector::clauseHeads),
			new Pattern(RefactoringType.SIMPLIFY_GUARD_SEQUENCE, ElixirCatalogRefactoringDetector::redundantGuards, ElixirCatalogRefactoringDetector::clauseHeads),
			new Pattern(RefactoringType.ELIMINATE_STRUCT_FIELD_ACCESS, (f, found) -> structFieldClauses(f, found, false), (f, found) -> structFieldClauses(f, found, true)),
			new Pattern(RefactoringType.SIMPLIFY_NESTED_STRUCT_MATCHING, ElixirCatalogRefactoringDetector::nestedStructPatterns, ElixirCatalogRefactoringDetector::structAccessChains),
			new Pattern(RefactoringType.INTRODUCE_ENUM_MAP, ElixirCatalogRefactoringDetector::listsOfSameCall, ElixirCatalogRefactoringDetector::enumMapsOfLists),
			new Pattern(RefactoringType.MERGE_MATCHES_INTO_LIST_PATTERN, ElixirCatalogRefactoringDetector::consecutiveMatches, ElixirCatalogRefactoringDetector::listMatches),
			new Pattern(RefactoringType.REMOVE_NESTED_CONDITIONAL_IN_FUNCTION_CALL, ElixirCatalogRefactoringDetector::callsWithBooleanCase, ElixirCatalogRefactoringDetector::callsOfFunction),
			new Pattern(RefactoringType.SIMPLIFY_ECTO_SCHEMA_FIELDS, ElixirCatalogRefactoringDetector::listsOfFields, ElixirCatalogRefactoringDetector::schemaFields),
			new Pattern(RefactoringType.REMOVE_DEAD_CODE, ElixirCatalogRefactoringDetector::blocksWithoutDeadMatch, ElixirCatalogRefactoringDetector::blocks),
			new Pattern(RefactoringType.INTRODUCE_DUPLICATE_DEFINITION, ElixirCatalogRefactoringDetector::blocks, ElixirCatalogRefactoringDetector::blocksWithoutDuplicateMatch),
			new Pattern(RefactoringType.REUSE_STATIC_STRUCTURE, (f, found) -> reusedStructures(f, found, false), (f, found) -> reusedStructures(f, found, true)),
			new Pattern(RefactoringType.WIDEN_DEFINITION_SCOPE, ElixirCatalogRefactoringDetector::blocksWithoutAnonymousFunction, ElixirCatalogRefactoringDetector::blocksCallingAddedFunction),
			new Pattern(RefactoringType.CONVERT_CLOSURE, ElixirCatalogRefactoringDetector::closuresWithFreeVariablesAsParameters, ElixirCatalogRefactoringDetector::anonymousFunctionsByParameters),
			new Pattern(RefactoringType.DEFINE_MAP_SUBSET, ElixirCatalogRefactoringDetector::mapsOfKeysOfMap, ElixirCatalogRefactoringDetector::mapTakes),
			new Pattern(RefactoringType.MODIFY_MAP_KEYS, ElixirCatalogRefactoringDetector::keysMovedByPutAndDelete, ElixirCatalogRefactoringDetector::keysRenamedByMapNew),
			new Pattern(RefactoringType.PIPELINE_USING_WITH, ElixirCatalogRefactoringDetector::conditionalCallSequences, ElixirCatalogRefactoringDetector::withCallSequences),
			new Pattern(RefactoringType.GROUP_PARAMETERS_IN_TUPLE, ElixirCatalogRefactoringDetector::clausesByParameters, ElixirCatalogRefactoringDetector::clausesWithTupleParameter),
			new Pattern(RefactoringType.INLINE_MACRO, ElixirCatalogRefactoringDetector::expandedMacroCalls, ElixirCatalogRefactoringDetector::expressions),
			new Pattern(RefactoringType.TUPLE_TO_STRUCT, ElixirCatalogRefactoringDetector::tupleElementUpdates, ElixirCatalogRefactoringDetector::structFieldUpdates),
			new Pattern(RefactoringType.GUARDS_TO_CONDITIONALS, ElixirCatalogRefactoringDetector::guardedClauses, ElixirCatalogRefactoringDetector::condsOverParameters),
			new Pattern(RefactoringType.INTRODUCE_PROCESS, ElixirCatalogRefactoringDetector::blocks, ElixirCatalogRefactoringDetector::blocksWithoutProcess),
			new Pattern(RefactoringType.ADD_TAG_TO_MESSAGES, ElixirCatalogRefactoringDetector::sentMessages, ElixirCatalogRefactoringDetector::sentTaggedMessages),
			new Pattern(RefactoringType.REGISTER_PROCESS, ElixirCatalogRefactoringDetector::blocks, ElixirCatalogRefactoringDetector::blocksWithoutRegistration));

	private static final Set<String> FUNCTION_DEFINITIONS = Set.of("def", "defp", "defmacro", "defmacrop");

	/** A function, i.e., one or more clauses, parsed from its source in the file, with all its nodes and their parents. */
	private static class Function {
		final VariableDeclarationContainer container;
		final String fileContent;
		final String source;
		final int offset;
		final List<ElixirNode> nodes = new ArrayList<>();
		final Map<ElixirNode, ElixirNode> parents = new IdentityHashMap<>();
		final ElixirNode root;
		/** the functions added to the module of the function, by name/arity, each as its body with its parameters as $1, $2, ... */
		Map<String, String> addedFunctions = Map.of();
		/** the macros of the model before, by Module.name/arity and name/arity, i.e., MyMacro.sum_macro/2 */
		Map<String, Macro> macros = Map.of();
		/** the name/arity of the functions added to the module, i.e., my_div/2 */
		Set<String> addedNames = Set.of();

		Function(VariableDeclarationContainer container, String fileContent) {
			this.container = container;
			this.fileContent = fileContent;
			LocationInfo location = container.getLocationInfo();
			this.offset = Math.max(0, Math.min(location.getStartOffset(), fileContent.length()));
			int end = Math.max(offset, Math.min(location.getEndOffset() + 1, fileContent.length()));
			this.source = fileContent.substring(offset, end);
			ElixirNode file = new ElixirParser(source).parseFile();
			this.root = file;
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
			//without comments, i.e., # <= reuse!, which a newline ends
			String text = withoutComments(text(node)).replaceAll("\\s+", " ").strip();
			while (text.startsWith("(") && text.endsWith(")") && balanced(text.substring(1, text.length() - 1))) {
				text = text.substring(1, text.length() - 1).strip();
			}
			return text.replaceAll("\\(\\s*\\)", "").replaceAll("\\s*([(),\\[\\]{}])\\s*", "$1");
		}

		ElixirNode parent(ElixirNode node) {
			return parents.get(node);
		}

		/** the text from the start of a node to the end of another, without layout, i.e., the statements of a block */
		String key(ElixirNode first, ElixirNode last) {
			int start = Math.max(0, Math.min(first.start, source.length()));
			int end = Math.max(start, Math.min(last.end, source.length()));
			return withoutComments(source.substring(start, end)).replaceAll("\\s+", " ").strip().replaceAll("\\s*([(),\\[\\]{}])\\s*", "$1");
		}
	}

	/** the code without its line comments, outside strings */
	private static String withoutComments(String code) {
		if (code.indexOf('#') < 0) return code;
		StringBuilder sb = new StringBuilder();
		char quote = 0;
		for (int i = 0; i < code.length(); i++) {
			char c = code.charAt(i);
			if (quote != 0) {
				sb.append(c);
				if (c == '\\' && i + 1 < code.length()) sb.append(code.charAt(++i));
				else if (c == quote) quote = 0;
			}
			else if (c == '"' || c == '\'') {
				//a char literal such as ?" is not a string
				if (!(i > 0 && code.charAt(i - 1) == '?')) quote = c;
				sb.append(c);
			}
			else if (c == '#' && !(i > 0 && code.charAt(i - 1) == '?')) {
				while (i < code.length() && code.charAt(i) != '\n') i++;
				sb.append('\n');
			}
			else sb.append(c);
		}
		return sb.toString();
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
			Map<String, String> addedFunctions = addedFunctions(classDiff, childModel);
			detectInModule(classDiff, parentModel, childModel, refactorings);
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
				function2.addedFunctions = addedFunctions;
				function2.addedNames = addedNames(classDiff, childModel);
				function1.macros = macros(parentModel);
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
			reported.add(r.getRefactoringType() + " " + r.leftSide().get(0) + " " + r.rightSide().get(0));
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
				String description1 = describe(function1, before), description2 = describe(function2, after);
				if (description1.equals(description2)) {
					//the same first line, i.e., case confirm do: the whole code, shortened
					description1 = describeWhole(function1, before);
					description2 = describeWhole(function2, after);
				}
				ElixirCatalogRefactoring refactoring = new ElixirCatalogRefactoring(pattern.type(), description1, description2,
						location(function1, before), location(function2, after), function1.container, function2.container);
				//the same code may be in two matched functions, i.e., the clauses of a function and a function with the same body
				if (reported.add(refactoring.getRefactoringType() + " " + refactoring.leftSide().get(0) + " " + refactoring.rightSide().get(0))) {
					refactorings.add(refactoring);
				}
			}
		}
	}

	/** the whole code in one line without comments, shortened to 150 characters */
	private static String describeWhole(Function function, ElixirNode node) {
		String text = function.text(node).replaceAll("(?m)\\s#(?!\\{)[^\\n]*$", "").replaceAll("\\s+", " ").strip();
		return text.length() > 150 ? text.substring(0, 147) + "..." : text;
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

	// ---------------------------------------------------------------- the clauses of a function

	/** the definitions of the clauses of the parsed function, i.e., the three def of def f(0), def f(1) and def f(n) */
	private static List<ElixirNode> clauses(Function function) {
		List<ElixirNode> clauses = new ArrayList<>();
		for (ElixirNode node : function.root.children) {
			if (node.kind == Kind.CALL && node.receiver == null && FUNCTION_DEFINITIONS.contains(node.value) && !node.children.isEmpty()) clauses.add(node);
		}
		return clauses;
	}

	/** the head of a clause without its guard, i.e., f(x) for def f(x) when x > 0 */
	private static ElixirNode head(ElixirNode clause) {
		ElixirNode head = clause.child(0);
		return head != null && head.isBinary("when") ? head.child(0) : head;
	}

	private static ElixirNode guard(ElixirNode clause) {
		ElixirNode head = clause.child(0);
		return head != null && head.isBinary("when") ? head.child(1) : null;
	}

	private static List<ElixirNode> parameters(ElixirNode clause) {
		ElixirNode head = head(clause);
		return head != null && head.kind == Kind.CALL ? head.children : List.of();
	}

	/** a pattern that matches anything, i.e., a variable or _ */
	private static boolean isCatchAll(ElixirNode pattern) {
		return pattern != null && pattern.kind == Kind.VAR;
	}

	private static String pattern(Function function, ElixirNode pattern) {
		return isCatchAll(pattern) ? "_" : function.key(pattern);
	}

	// ---------------------------------------------------------------- Introduce pattern matching over a parameter, Function clauses to/from case clauses

	/** a function of one clause whose body is a case over one of its parameters, by its arity, the position of the parameter and the patterns and bodies of the case */
	private static void caseOverParameter(Function function, Map<String, ElixirNode> found) {
		List<ElixirNode> clauses = clauses(function);
		if (clauses.size() != 1) return;
		ElixirNode clause = clauses.get(0);
		List<ElixirNode> parameters = parameters(clause);
		ElixirNode body = single(section(clause, "do"));
		if (body == null || !isLocalCall(body, "case") || body.children.isEmpty() || body.child(0).kind != Kind.VAR) return;
		ElixirNode cases = section(body, "do");
		if (cases == null || !cases.clauses || cases.children.size() < 2) return;
		int position = -1;
		for (int i = 0; i < parameters.size(); i++) {
			if (parameters.get(i).kind == Kind.VAR && parameters.get(i).value.equals(body.child(0).value)) position = i;
		}
		if (position < 0) return;
		List<String> branches = new ArrayList<>();
		for (ElixirNode branch : cases.children) {
			if (branch.children.size() != 1) return;
			branches.add(pattern(function, branch.child(0)) + " -> " + function.key(branch.body));
		}
		found.putIfAbsent(parameters.size() + " | " + position + " | " + branches, body);
	}

	/** a function of several clauses that differ in the pattern of one parameter, by its arity, the position of the parameter and the patterns and bodies of the clauses */
	private static void clausesOverParameter(Function function, Map<String, ElixirNode> found) {
		List<ElixirNode> clauses = clauses(function);
		if (clauses.size() < 2) return;
		int arity = parameters(clauses.get(0)).size();
		int position = -1;
		for (ElixirNode clause : clauses) {
			List<ElixirNode> parameters = parameters(clause);
			if (parameters.size() != arity || section(clause, "do") == null) return;
			for (int i = 0; i < arity; i++) {
				if (!isCatchAll(parameters.get(i))) {
					if (position >= 0 && position != i) return;
					position = i;
				}
			}
		}
		if (position < 0) return;
		List<String> branches = new ArrayList<>();
		for (ElixirNode clause : clauses) {
			branches.add(pattern(function, parameters(clause).get(position)) + " -> " + function.key(section(clause, "do")));
		}
		found.putIfAbsent(arity + " | " + position + " | " + branches, clauses.get(0));
	}

	// ---------------------------------------------------------------- Struct guard to matching

	private static void conjuncts(ElixirNode node, List<ElixirNode> operands) {
		if (node != null && (node.isBinary("and") || node.isBinary("&&"))) {
			conjuncts(node.child(0), operands);
			conjuncts(node.child(1), operands);
		}
		else if (node != null) {
			operands.add(node);
		}
	}

	/** a guard is_struct(x, S) of a clause, by the parameter and the struct, i.e., struct | Order */
	private static void structGuards(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode clause : clauses(function)) {
			List<ElixirNode> conditions = new ArrayList<>();
			conjuncts(guard(clause), conditions);
			for (ElixirNode condition : conditions) {
				if ((isLocalCall(condition, "is_struct") || isRemoteCall(condition, "Kernel", "is_struct")) && condition.children.size() == 2
						&& condition.child(0).kind == Kind.VAR) {
					found.putIfAbsent(condition.child(0).value + " | " + function.key(condition.child(1)), clause);
				}
			}
		}
	}

	/** a parameter matched with a struct, i.e., %Order{} = struct, by the parameter and the struct */
	private static void structPatterns(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode clause : clauses(function)) {
			for (ElixirNode parameter : parameters(clause)) {
				if (!parameter.isBinary("=")) continue;
				ElixirNode left = parameter.child(0), right = parameter.child(1);
				ElixirNode struct = left.kind == Kind.STRUCT ? left : right.kind == Kind.STRUCT ? right : null;
				ElixirNode variable = left.kind == Kind.VAR ? left : right.kind == Kind.VAR ? right : null;
				if (struct != null && variable != null && struct.receiver != null) {
					found.putIfAbsent(variable.value + " | " + function.key(struct.receiver), clause);
				}
			}
		}
	}

	// ---------------------------------------------------------------- Turning anonymous into local functions

	/** the text with the variable replaced, as a whole name, i.e., x in x * 2 but not in max or x: */
	private static String replaceVariable(String text, String variable, String replacement) {
		return text.replaceAll("(?<![A-Za-z0-9_?!@.:])" + java.util.regex.Pattern.quote(variable) + "(?![A-Za-z0-9_?!:])", java.util.regex.Matcher.quoteReplacement(replacement));
	}

	/** an anonymous function of one clause with variables as parameters, or a capture such as &(&1 * 2), by its arity and its body with the parameters as $1, $2, ... */
	private static String lambda(Function function, ElixirNode node) {
		if (node.kind == Kind.FN && node.children.size() == 1) {
			ElixirNode clause = node.children.get(0);
			String body = function.key(clause.body);
			int i = 0;
			for (ElixirNode parameter : clause.children) {
				if (parameter.kind != Kind.VAR || parameter.value.startsWith("_")) return null;
				body = replaceVariable(body, parameter.value, "$" + (++i));
			}
			return clause.children.size() + " | " + body;
		}
		if (node.kind == Kind.UNARY && node.value.equals("&") && node.child(0) != null && !node.child(0).isBinary("/")) {
			String body = function.key(node.child(0));
			int arity = 0;
			for (int i = 1; i <= 9; i++) {
				if (body.matches(".*&" + i + "(?![0-9]).*")) arity = i;
			}
			if (arity == 0) return null;
			for (int i = arity; i >= 1; i--) body = body.replace("&" + i, "$" + i);
			return arity + " | " + body;
		}
		return null;
	}

	/** the anonymous functions, each by its arity and body */
	private static void anonymousFunctions(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			String lambda = lambda(function, node);
			if (lambda != null) found.putIfAbsent(lambda, node);
		}
	}

	/** the captures of the functions added to the module, i.e., &double/1, each by the arity and body of the captured function */
	private static void capturesOfAddedFunctions(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (node.kind != Kind.UNARY || !node.value.equals("&") || node.child(0) == null || !node.child(0).isBinary("/")) continue;
			ElixirNode name = node.child(0).child(0), arity = node.child(0).child(1);
			if (name == null || arity == null || name.kind != Kind.VAR || arity.kind != Kind.NUMBER) continue;
			String body = function.addedFunctions.get(name.value + "/" + arity.value);
			if (body != null) found.putIfAbsent(arity.value + " | " + body, node);
		}
	}

	/** the functions of one clause added to the module of the class diff, by name/arity, each as its body with its parameters as $1, $2, ... */
	private static Map<String, String> addedFunctions(UMLClassBaseDiff classDiff, UMLModel childModel) {
		Map<String, String> functions = new LinkedHashMap<>();
		for (UMLOperation operation : classDiff.getAddedOperations()) {
			String content = childModel.getElixirSourceMap().get(operation.getLocationInfo().getFilePath());
			if (content == null) continue;
			Function function = new Function(operation, content);
			List<ElixirNode> clauses = clauses(function);
			if (clauses.size() != 1) continue;
			List<ElixirNode> parameters = parameters(clauses.get(0));
			ElixirNode head = head(clauses.get(0));
			if (head == null || head.kind != Kind.CALL && head.kind != Kind.VAR) continue;
			String body = function.key(section(clauses.get(0), "do"));
			boolean variables = true;
			int i = 0;
			for (ElixirNode parameter : parameters) {
				if (parameter.kind != Kind.VAR) variables = false;
				else body = replaceVariable(body, parameter.value, "$" + (++i));
			}
			if (variables) functions.put(head.value + "/" + parameters.size(), body);
		}
		return functions;
	}

	// ---------------------------------------------------------------- Transform to list comprehension, Nested list functions to comprehension, List comprehension simplifications

	/** the body of a function given to Enum.map or Enum.filter, with its parameter as $x, i.e., $x * $x for &(&1 * &1) or fn x -> x * x end */
	private static String elementFunction(Function function, ElixirNode node) {
		String lambda = lambda(function, node);
		if (lambda != null) {
			return lambda.startsWith("1 | ") ? lambda.substring(4).replace("$1", "$x") : null;
		}
		if (node.kind == Kind.UNARY && node.value.equals("&") && node.child(0) != null && node.child(0).isBinary("/")) {
			//a captured function, i.e., &double/1
			ElixirNode name = node.child(0).child(0), arity = node.child(0).child(1);
			if (arity != null && "1".equals(arity.value)) return function.key(name) + "($x)";
		}
		return null;
	}

	/** an Enum.map or Enum.filter, with its enumerable when it is an argument of the call */
	private record EnumStep(String operation, ElixirNode enumerable, ElixirNode function) {}

	private static EnumStep enumStep(ElixirNode call, boolean piped) {
		if (call == null || call.kind != Kind.CALL) return null;
		if (!isRemoteCall(call, "Enum", "map") && !isRemoteCall(call, "Enum", "filter")) return null;
		if (piped && call.children.size() == 1) return new EnumStep(call.value, null, call.child(0));
		if (!piped && call.children.size() == 2) return new EnumStep(call.value, call.child(0), call.child(1));
		return null;
	}

	/**
	 * a chain of Enum.filter ending with at most one Enum.map, in a pipeline or nested, by its enumerable, its filters and its map,
	 * i.e., Enum.filter(list, &(rem(&1, 2) == 0)) |> Enum.map(&(&1 * &1)), with min to max steps
	 */
	private static void enumChains(Function function, Map<String, ElixirNode> found, int min, int max) {
		for (ElixirNode node : function.nodes) {
			ElixirNode parent = function.parent(node);
			//only the whole chain, not one of its steps
			if (parent != null && (parent.isBinary("|>") && parent.child(0) == node || enumStep(parent, false) != null && parent.child(0) == node)) continue;
			List<EnumStep> steps = new ArrayList<>();
			ElixirNode enumerable = node;
			while (true) {
				if (enumerable.isBinary("|>") && enumStep(enumerable.child(1), true) != null) {
					steps.add(0, enumStep(enumerable.child(1), true));
					enumerable = enumerable.child(0);
				}
				else if (enumStep(enumerable, false) != null) {
					EnumStep step = enumStep(enumerable, false);
					steps.add(0, step);
					enumerable = step.enumerable();
				}
				else break;
			}
			if (steps.size() < min || steps.size() > max) continue;
			String key = chainKey(function, function.key(enumerable), steps);
			if (key != null) found.putIfAbsent(key, node);
		}
	}

	private static String chainKey(Function function, String enumerable, List<EnumStep> steps) {
		List<String> filters = new ArrayList<>();
		String map = "$x";
		for (int i = 0; i < steps.size(); i++) {
			String body = elementFunction(function, steps.get(i).function());
			if (body == null) return null;
			if (steps.get(i).operation().equals("map")) {
				//a comprehension maps once, at the end
				if (i != steps.size() - 1) return null;
				map = body;
			}
			else {
				filters.add(body);
			}
		}
		return enumerable + " | " + filters + " | " + map;
	}

	/** a comprehension of one generator, by its enumerable, its filters and its body, i.e., for x <- list, rem(x, 2) == 0, do: x * x */
	private static void comprehensions(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (!isLocalCall(node, "for")) continue;
			ElixirNode body = single(section(node, "do"));
			List<ElixirNode> arguments = node.argumentsWithoutDoKeywords();
			if (body == null || arguments.isEmpty() || !arguments.get(0).isBinary("<-") || arguments.get(0).child(0).kind != Kind.VAR) continue;
			String variable = arguments.get(0).child(0).value;
			List<String> filters = new ArrayList<>();
			boolean simple = true;
			for (ElixirNode argument : arguments.subList(1, arguments.size())) {
				//another generator or an option, i.e., into: %{}
				if (argument.isBinary("<-") || argument.kind == Kind.KW_LIST) simple = false;
				else filters.add(replaceVariable(function.key(argument), variable, "$x"));
			}
			if (!simple) continue;
			String map = replaceVariable(function.key(body), variable, "$x");
			found.putIfAbsent(function.key(arguments.get(0).child(1)) + " | " + filters + " | " + map, node);
		}
	}

	// ---------------------------------------------------------------- Alias expansion, in the body of a module

	/** the statements of the body of a module, parsed from its source */
	private record Module(String source, int offset, String fileContent, List<ElixirNode> statements) {
		String text(ElixirNode node) {
			return source.substring(Math.max(0, node.start), Math.min(node.end, source.length()));
		}
	}

	private static Module module(gr.uom.java.xmi.UMLAbstractClass umlClass, String fileContent) {
		LocationInfo location = umlClass.getLocationInfo();
		int offset = Math.max(0, Math.min(location.getStartOffset(), fileContent.length()));
		int end = Math.max(offset, Math.min(location.getEndOffset() + 1, fileContent.length()));
		String source = fileContent.substring(offset, end);
		ElixirNode file = new ElixirParser(source).parseFile();
		for (ElixirNode node : file.children) {
			if (isLocalCall(node, "defmodule")) {
				ElixirNode body = section(node, "do");
				if (body == null) break;
				return new Module(source, offset, fileContent, body.kind == Kind.BLOCK ? body.children : List.of(body));
			}
		}
		return new Module(source, offset, fileContent, List.of());
	}

	/** the aliases of a module: a multi alias by its prefix and names, and the names of the single aliases */
	private static void aliases(Module module, Map<String, ElixirNode> multi, Map<String, ElixirNode> single) {
		for (ElixirNode statement : module.statements()) {
			if (!isLocalCall(statement, "alias") || statement.children.size() != 1) continue;
			ElixirNode target = statement.child(0);
			if (target.kind == Kind.CALL && "{}".equals(target.value) && target.receiver != null) {
				Set<String> names = new TreeSet<>();
				for (ElixirNode name : target.children) names.add(module.text(name).strip());
				multi.putIfAbsent(module.text(target.receiver).strip() + " | " + names, statement);
			}
			else if (target.kind == Kind.ALIAS) {
				single.putIfAbsent(target.value, statement);
			}
		}
	}

	private static void detectInModule(UMLClassBaseDiff classDiff, UMLModel parentModel, UMLModel childModel, List<Refactoring> refactorings) {
		String content1 = parentModel.getElixirSourceMap().get(classDiff.getOriginalClass().getLocationInfo().getFilePath());
		String content2 = childModel.getElixirSourceMap().get(classDiff.getNextClass().getLocationInfo().getFilePath());
		if (content1 == null || content2 == null) return;
		Module module1 = module(classDiff.getOriginalClass(), content1);
		Module module2 = module(classDiff.getNextClass(), content2);
		Map<String, ElixirNode> multi1 = new LinkedHashMap<>(), single1 = new LinkedHashMap<>(), multi2 = new LinkedHashMap<>(), single2 = new LinkedHashMap<>();
		aliases(module1, multi1, single1);
		aliases(module2, multi2, single2);
		detectImportsAndSpecifications(classDiff, module1, module2, parentModel, childModel, refactorings);
		detectOverloading(classDiff, parentModel, childModel, refactorings);
		detectTypeDeclarations(classDiff, module1, module2, refactorings);
		for (Map.Entry<String, ElixirNode> entry : multi1.entrySet()) {
			if (multi2.containsKey(entry.getKey())) continue;
			String prefix = entry.getKey().substring(0, entry.getKey().indexOf(" | "));
			ElixirNode target = entry.getValue().child(0);
			List<ElixirNode> expanded = new ArrayList<>();
			for (ElixirNode name : target.children) {
				String alias = prefix + "." + module1.text(name).strip();
				//the single alias is new
				if (single2.containsKey(alias) && !single1.containsKey(alias)) expanded.add(single2.get(alias));
			}
			if (expanded.isEmpty() || expanded.size() != target.children.size()) continue;
			ElixirNode first = expanded.get(0), last = expanded.get(expanded.size() - 1);
			String after = expanded.stream().map(a -> module2.text(a).strip()).reduce((a, b) -> a + "; " + b).orElse("");
			refactorings.add(new ElixirCatalogModuleRefactoring(RefactoringType.EXPAND_ALIAS, module1.text(entry.getValue()).strip(), after,
					moduleLocation(module1, classDiff.getOriginalClass(), entry.getValue().start, entry.getValue().end),
					moduleLocation(module2, classDiff.getNextClass(), first.start, last.end),
					classDiff.getOriginalClass(), classDiff.getNextClass()));
		}
	}


	// ---------------------------------------------------------------- Remove import attributes, Introduce import, Typing parameters and return values

	private static final Set<String> NOT_IMPORTED = Set.of("def", "defp", "defmacro", "defmacrop", "defmodule", "if", "unless", "case", "cond", "with", "for",
			"try", "receive", "raise", "reraise", "throw", "fn", "quote", "unquote", "import", "alias", "require", "use", "super", "send", "spawn", "apply");

	/** the modules imported by a module, by their name, i.e., Bar for import Bar */
	private static Map<String, ElixirNode> imports(Module module) {
		Map<String, ElixirNode> imports = new LinkedHashMap<>();
		for (ElixirNode statement : module.statements()) {
			if (isLocalCall(statement, "import") && !statement.children.isEmpty() && statement.child(0).kind == Kind.ALIAS) {
				imports.putIfAbsent(statement.child(0).value, statement);
			}
		}
		return imports;
	}

	/** the local calls of a function, i.e., sum(a, b), and the calls of the functions of the modules, i.e., Bar.sum(a, b), by the module and the local call */
	private static void localCalls(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (node.kind == Kind.CALL && node.receiver == null && !node.anonymous && node.parens && !NOT_IMPORTED.contains(node.value)) {
				String call = call(function, node, null);
				if (call != null) found.putIfAbsent(call, node);
			}
		}
	}

	private static void remoteCallsOf(Function function, String module, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (node.kind == Kind.CALL && node.receiver != null && node.receiver.kind == Kind.ALIAS && node.receiver.value.equals(module) && !node.anonymous) {
				String call = call(function, node, null);
				if (call != null) found.putIfAbsent(call.substring(module.length() + 1), node);
			}
		}
	}

	/** the name/arity of the function of a spec, i.e., solve/3 for @spec solve(number, number, number) :: atom */
	private static String specification(ElixirNode spec) {
		ElixirNode head = spec;
		while (head != null && (head.isBinary("::") || head.isBinary("when"))) head = head.child(0);
		if (head == null) return null;
		if (head.kind == Kind.CALL && head.receiver == null) return head.value + "/" + head.children.size();
		if (head.kind == Kind.VAR) return head.value + "/0";
		return null;
	}

	private static Map<String, ElixirNode> specifications(Module module) {
		Map<String, ElixirNode> specifications = new LinkedHashMap<>();
		for (ElixirNode statement : module.statements()) {
			if (statement.kind == Kind.ATTRIBUTE && "spec".equals(statement.value) && statement.child(0) != null) {
				String name = specification(statement.child(0));
				if (name != null) specifications.putIfAbsent(name, statement);
			}
		}
		return specifications;
	}

	/** the arities a function defines, with its default arguments, i.e., 0 and 1 for def cursor_right(columns \\ 1) */
	private static Set<Integer> arities(Function function) {
		Set<Integer> arities = new java.util.HashSet<>();
		for (ElixirNode clause : clauses(function)) {
			List<ElixirNode> parameters = parameters(clause);
			int defaults = (int) parameters.stream().filter(p -> p.isBinary("\\\\")).count();
			for (int arity = parameters.size() - defaults; arity <= parameters.size(); arity++) arities.add(arity);
		}
		return arities;
	}

	/** the name/arity of the clauses of a function, i.e., solve/3 */
	private static String nameAndArity(Function function) {
		List<ElixirNode> clauses = clauses(function);
		if (clauses.isEmpty() || head(clauses.get(0)) == null) return null;
		return head(clauses.get(0)).value + "/" + parameters(clauses.get(0)).size();
	}

	private static void detectImportsAndSpecifications(UMLClassBaseDiff classDiff, Module module1, Module module2, UMLModel parentModel, UMLModel childModel,
			List<Refactoring> refactorings) {
		Map<String, ElixirNode> imports1 = imports(module1), imports2 = imports(module2);
		Map<String, ElixirNode> specifications1 = specifications(module1), specifications2 = specifications(module2);
		List<String> removed = imports1.keySet().stream().filter(m -> !imports2.containsKey(m)).toList();
		List<String> added = imports2.keySet().stream().filter(m -> !imports1.containsKey(m)).toList();
		boolean newSpecifications = specifications2.keySet().stream().anyMatch(s -> !specifications1.containsKey(s));
		if (removed.isEmpty() && added.isEmpty() && !newSpecifications) return;
		Set<String> reportedImports = new java.util.HashSet<>();
		for (UMLOperationBodyMapper mapper : classDiff.getOperationBodyMapperList()) {
			if (!(mapper.getContainer1() instanceof UMLOperation) || !(mapper.getContainer2() instanceof UMLOperation)) continue;
			String content1 = parentModel.getElixirSourceMap().get(mapper.getContainer1().getLocationInfo().getFilePath());
			String content2 = childModel.getElixirSourceMap().get(mapper.getContainer2().getLocationInfo().getFilePath());
			if (content1 == null || content2 == null) continue;
			Function function1 = new Function(mapper.getContainer1(), content1);
			Function function2 = new Function(mapper.getContainer2(), content2);
			//the calls of the imported functions are now qualified, or the reverse
			for (String module : removed) {
				if (reportedImports.contains("-" + module)) continue;
				Map<String, ElixirNode> local1 = new LinkedHashMap<>(), remote2 = new LinkedHashMap<>(), local2 = new LinkedHashMap<>();
				localCalls(function1, local1);
				remoteCallsOf(function2, module, remote2);
				localCalls(function2, local2);
				for (String call : local1.keySet()) {
					if (remote2.containsKey(call) && !local2.containsKey(call)) {
						refactorings.add(new ElixirCatalogModuleRefactoring(RefactoringType.REMOVE_IMPORT, module1.text(imports1.get(module)).strip(),
								describe(function2, remote2.get(call)), moduleLocation(module1, classDiff.getOriginalClass(), imports1.get(module).start, imports1.get(module).end),
								location(function2, remote2.get(call)), classDiff.getOriginalClass(), classDiff.getNextClass()));
						reportedImports.add("-" + module);
						break;
					}
				}
			}
			for (String module : added) {
				if (reportedImports.contains("+" + module)) continue;
				Map<String, ElixirNode> remote1 = new LinkedHashMap<>(), local2 = new LinkedHashMap<>(), local1 = new LinkedHashMap<>();
				remoteCallsOf(function1, module, remote1);
				localCalls(function2, local2);
				localCalls(function1, local1);
				for (String call : remote1.keySet()) {
					if (local2.containsKey(call) && !local1.containsKey(call)) {
						refactorings.add(new ElixirCatalogModuleRefactoring(RefactoringType.INTRODUCE_IMPORT, describe(function1, remote1.get(call)),
								module2.text(imports2.get(module)).strip(), location(function1, remote1.get(call)),
								moduleLocation(module2, classDiff.getNextClass(), imports2.get(module).start, imports2.get(module).end), classDiff.getOriginalClass(), classDiff.getNextClass()));
						reportedImports.add("+" + module);
						break;
					}
				}
			}
			//a spec is added to a function that had none
			String name1 = nameAndArity(function1), name2 = nameAndArity(function2);
			if (name1 != null && name2 != null && specifications2.containsKey(name2) && !specifications1.containsKey(name1)) {
				ElixirNode specification = specifications2.get(name2);
				ElixirNode clause = clauses(function1).get(0);
				refactorings.add(new ElixirCatalogRefactoring(RefactoringType.ADD_FUNCTION_SPECIFICATION, describe(function1, clause),
						module2.text(specification).replaceAll("\\s+", " ").strip(), location(function1, clause),
						moduleLocation(module2, classDiff.getNextClass(), specification.start, specification.end), function1.container, function2.container));
			}
		}
	}

	private static LocationInfo moduleLocation(Module module, gr.uom.java.xmi.UMLAbstractClass umlClass, int start, int end) {
		int from = module.offset() + Math.max(0, start);
		int to = Math.max(from, module.offset() + Math.min(end, module.source().length()));
		return new LocationInfo(umlClass.getLocationInfo().getSourceFolder(), umlClass.getLocationInfo().getFilePath(),
				from, to - from, to, CodeElementType.EXPRESSION_STATEMENT, module.fileContent());
	}

	// ---------------------------------------------------------------- statements of a block

	/** the block and the statement of a node, when the node is a statement or the value of an assignment statement, i.e., result = with ... */
	private record Statement(ElixirNode block, int index, String variable) {}

	private static Statement statement(Function function, ElixirNode node) {
		ElixirNode statement = node;
		String variable = null;
		ElixirNode parent = function.parent(node);
		if (parent != null && parent.isBinary("=") && parent.child(1) == node && parent.child(0).kind == Kind.VAR) {
			variable = parent.child(0).value;
			statement = parent;
			parent = function.parent(parent);
		}
		if (parent == null || parent.kind != Kind.BLOCK || parent.clauses) return null;
		int index = parent.children.indexOf(statement);
		return index < 0 ? null : new Statement(parent, index, variable);
	}

	private static List<ElixirNode> statements(ElixirNode section) {
		if (section == null) return List.of();
		return section.kind == Kind.BLOCK && !section.clauses ? section.children : List.of(section);
	}

	// ---------------------------------------------------------------- Moving "with" clauses without pattern matching

	/** the clauses of a with, without its keywords, i.e., else: */
	private static List<ElixirNode> withClauses(ElixirNode with) {
		List<ElixirNode> clauses = new ArrayList<>();
		for (ElixirNode argument : with.argumentsWithoutDoKeywords()) {
			if (argument.kind != Kind.KW_LIST) clauses.add(argument);
		}
		return clauses;
	}

	private static boolean isWith(ElixirNode node) {
		return isLocalCall(node, "with") && section(node, "do") != null && !withClauses(node).isEmpty();
	}

	/** a with whose first or last clauses match nothing, by its matching clauses and the clauses before and after them */
	private static void withsWithBareClauses(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (!isWith(node)) continue;
			List<ElixirNode> clauses = withClauses(node);
			int first = 0, last = clauses.size() - 1;
			while (first <= last && !clauses.get(first).isBinary("<-")) first++;
			while (last >= first && !clauses.get(last).isBinary("<-")) last--;
			if (first > last || (first == 0 && last == clauses.size() - 1)) continue;
			List<String> matching = new ArrayList<>(), leading = new ArrayList<>(), trailing = new ArrayList<>();
			boolean bareInside = false;
			for (int i = 0; i < clauses.size(); i++) {
				String key = function.key(clauses.get(i));
				if (i < first) leading.add(key);
				else if (i > last) trailing.add(key);
				else if (clauses.get(i).isBinary("<-")) matching.add(key);
				else bareInside = true;
			}
			if (bareInside) continue;
			found.putIfAbsent(matching + " | " + leading + " | " + trailing + " | " + function.key(section(node, "do")), node);
		}
	}

	/** a with of matching clauses only, by its clauses, each count of the statements before it and each count of the first statements of its body */
	private static void withsWithMovedClauses(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (!isWith(node)) continue;
			List<ElixirNode> clauses = withClauses(node);
			if (clauses.stream().anyMatch(c -> !c.isBinary("<-"))) continue;
			List<String> matching = clauses.stream().map(function::key).toList();
			Statement statement = statement(function, node);
			List<ElixirNode> before = statement != null ? statement.block().children.subList(0, statement.index()) : List.of();
			List<ElixirNode> body = statements(section(node, "do"));
			for (int i = 0; i <= before.size(); i++) {
				List<String> leading = before.subList(before.size() - i, before.size()).stream().map(function::key).toList();
				for (int j = 0; j < body.size(); j++) {
					List<String> trailing = body.subList(0, j).stream().map(function::key).toList();
					if (i == 0 && j == 0) continue;
					String rest = function.key(body.get(j), body.get(body.size() - 1));
					found.putIfAbsent(matching + " | " + leading + " | " + trailing + " | " + rest, node);
				}
			}
		}
	}

	// ---------------------------------------------------------------- Remove redundant last clause in "with"

	/** a with whose body returns the pattern of its last clause, by its other clauses and the expression of the last one */
	private static void withsWithRedundantLastClause(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (!isWith(node) || section(node, "else") != null) continue;
			List<ElixirNode> clauses = withClauses(node);
			ElixirNode last = clauses.get(clauses.size() - 1);
			ElixirNode body = single(section(node, "do"));
			if (clauses.size() < 2 || !last.isBinary("<-") || body == null || !function.key(body).equals(function.key(last.child(0)))) continue;
			List<String> others = clauses.subList(0, clauses.size() - 1).stream().map(function::key).toList();
			found.putIfAbsent(others + " | " + function.key(last.child(1)), node);
		}
	}

	/** a with whose body is one expression, by its clauses and that expression */
	private static void withsReturningExpression(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (!isWith(node) || section(node, "else") != null) continue;
			ElixirNode body = single(section(node, "do"));
			if (body != null) found.putIfAbsent(withClauses(node).stream().map(function::key).toList() + " | " + function.key(body), node);
		}
	}

	// ---------------------------------------------------------------- Move expression out of case

	private static boolean isCase(ElixirNode node) {
		if (!isLocalCall(node, "case") || node.children.isEmpty()) return false;
		ElixirNode clauses = section(node, "do");
		return clauses != null && clauses.clauses && !clauses.children.isEmpty();
	}

	private static String branchHead(Function function, ElixirNode branch) {
		String head = branch.children.stream().map(function::key).toList().toString();
		return branch.guard != null ? head + " when " + function.key(branch.guard) : head;
	}

	/** a case whose branches all end with the same expression, by its subject, its branches without that expression, the variable they bind last and the expression */
	private static void casesEndingWithSameExpression(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (!isCase(node)) continue;
			List<ElixirNode> branches = section(node, "do").children;
			if (branches.size() < 2) continue;
			String last = null, variable = null;
			List<String> heads = new ArrayList<>();
			boolean same = true;
			for (ElixirNode branch : branches) {
				List<ElixirNode> body = statements(branch.body);
				if (body.size() < 2) { same = false; break; }
				String end = function.key(body.get(body.size() - 1));
				if (last == null) last = end;
				else if (!last.equals(end)) { same = false; break; }
				//the value bound to the same variable in each branch, i.e., value = Enum.at(list, 0)
				ElixirNode bound = body.get(body.size() - 2);
				String rest;
				if (body.size() == 2 && bound.isBinary("=") && bound.child(0).kind == Kind.VAR) {
					if (variable == null) variable = bound.child(0).value;
					else if (!variable.equals(bound.child(0).value)) { same = false; break; }
					rest = function.key(bound.child(1));
				}
				else {
					rest = function.key(body.get(0), body.get(body.size() - 2));
				}
				heads.add(branchHead(function, branch) + " -> " + rest);
			}
			if (same) found.putIfAbsent(function.key(node.child(0)) + " | " + heads + " | " + variable + " | " + last, node);
		}
	}

	/** a case followed by a statement, with the variable its value is bound to, by its subject, its branches, the variable and the statement */
	private static void casesFollowedByExpression(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (!isCase(node)) continue;
			Statement statement = statement(function, node);
			if (statement == null || statement.index() + 1 >= statement.block().children.size()) continue;
			List<String> heads = new ArrayList<>();
			for (ElixirNode branch : section(node, "do").children) {
				List<ElixirNode> body = statements(branch.body);
				if (body.isEmpty()) continue;
				heads.add(branchHead(function, branch) + " -> " + function.key(body.get(0), body.get(body.size() - 1)));
			}
			String next = function.key(statement.block().children.get(statement.index() + 1));
			found.putIfAbsent(function.key(node.child(0)) + " | " + heads + " | " + statement.variable() + " | " + next, node);
		}
	}

	// ---------------------------------------------------------------- Eliminate single branch

	/** a case of one branch without guard, by its pattern, its subject and its body */
	private static void singleBranchCases(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (!isCase(node)) continue;
			List<ElixirNode> branches = section(node, "do").children;
			if (branches.size() != 1 || branches.get(0).children.size() != 1 || branches.get(0).guard != null) continue;
			List<ElixirNode> body = statements(branches.get(0).body);
			if (body.isEmpty()) continue;
			found.putIfAbsent(function.key(branches.get(0).child(0)) + " | " + function.key(node.child(0)) + " | " + function.key(body.get(0), body.get(body.size() - 1)), node);
		}
	}

	/** a match statement followed by other statements, by its pattern, its value and the statements after it */
	private static void matchesFollowedByStatements(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (!node.isBinary("=") || node.child(0).kind == Kind.VAR) continue;
			ElixirNode block = function.parent(node);
			if (block == null || block.kind != Kind.BLOCK || block.clauses) continue;
			int index = block.children.indexOf(node);
			if (index < 0 || index + 1 >= block.children.size()) continue;
			String rest = function.key(block.children.get(index + 1), block.children.get(block.children.size() - 1));
			found.putIfAbsent(function.key(node.child(0)) + " | " + function.key(node.child(1)) + " | " + rest, node);
		}
	}

	// ---------------------------------------------------------------- Replace a nested conditional in a "case" statement with guards

	/** a branch of a case whose body is an if with an else, by the subject, the pattern and the two bodies */
	private static void caseBranchesWithIf(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (!isCase(node)) continue;
			for (ElixirNode branch : section(node, "do").children) {
				ElixirNode body = single(branch.body);
				if (branch.guard != null || !isIf(body) || section(body, "else") == null) continue;
				found.putIfAbsent(function.key(node.child(0)) + " | " + branch.children.stream().map(function::key).toList() + " | "
						+ function.key(section(body, "do")) + " | " + function.key(section(body, "else")), node);
			}
		}
	}

	/** two branches of a case with the same pattern, the first with a guard, by the subject, the pattern and the two bodies */
	private static void caseBranchesWithGuard(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (!isCase(node)) continue;
			List<ElixirNode> branches = section(node, "do").children;
			for (int i = 0; i + 1 < branches.size(); i++) {
				ElixirNode guarded = branches.get(i), otherwise = branches.get(i + 1);
				String pattern = guarded.children.stream().map(function::key).toList().toString();
				if (guarded.guard == null || otherwise.guard != null || !pattern.equals(otherwise.children.stream().map(function::key).toList().toString())) continue;
				found.putIfAbsent(function.key(node.child(0)) + " | " + pattern + " | " + function.key(guarded.body) + " | " + function.key(otherwise.body), node);
			}
		}
	}

	// ---------------------------------------------------------------- Transforming list appends and subtracts

	/** an Enum.concat of two lists or an Enum.reject of the members of a list, by the operator, i.e., ++ | a | b, or -- | a | b */
	private static void enumConcatsAndRejects(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (isRemoteCall(node, "Enum", "concat") && node.children.size() == 2) {
				found.putIfAbsent("++ | " + function.key(node.child(0)) + " | " + function.key(node.child(1)), node);
			}
			if (isRemoteCall(node, "Enum", "reject") && node.children.size() == 2) {
				String lambda = lambda(function, node.child(1));
				//&Enum.member?(b, &1), fn x -> Enum.member?(b, x) end or fn x -> x in b end
				java.util.regex.Matcher member = java.util.regex.Pattern.compile("1 \\| Enum\\.member\\?\\((.+),\\$1\\)").matcher(lambda != null ? lambda : "");
				java.util.regex.Matcher in = java.util.regex.Pattern.compile("1 \\| \\$1 in (.+)").matcher(lambda != null ? lambda : "");
				String subtracted = member.matches() ? member.group(1) : in.matches() ? in.group(1) : null;
				if (subtracted != null) found.putIfAbsent("-- | " + function.key(node.child(0)) + " | " + subtracted, node);
			}
		}
	}

	private static void listOperators(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (node.isBinary("++") || node.isBinary("--")) {
				found.putIfAbsent(node.value + " | " + function.key(node.child(0)) + " | " + function.key(node.child(1)), node);
			}
		}
	}

	// ---------------------------------------------------------------- Improving list appending performance

	/** a list ++ a list of one element, at its tail, or at its head, by the list and the element */
	private static void listAppends(Function function, Map<String, ElixirNode> found, boolean head) {
		for (ElixirNode node : function.nodes) {
			if (!node.isBinary("++")) continue;
			ElixirNode single = head ? node.child(0) : node.child(1);
			ElixirNode list = head ? node.child(1) : node.child(0);
			if (single.kind == Kind.LIST && single.children.size() == 1 && single.child(0).kind != Kind.KW_LIST && list.kind != Kind.LIST) {
				found.putIfAbsent(function.key(list) + " | " + function.key(single.child(0)), node);
			}
		}
	}

	// ---------------------------------------------------------------- Replace pipeline with a function

	/** the application of a remote function to a value, piped or as its first argument, i.e., Enum.count(list, f) or list |> Enum.count(f) */
	private record Application(String function, ElixirNode input, List<ElixirNode> arguments) {}

	private static Application application(ElixirNode node) {
		if (node == null) return null;
		if (node.isBinary("|>")) {
			ElixirNode call = node.child(1);
			if (call == null || call.kind != Kind.CALL || call.receiver == null || call.receiver.kind != Kind.ALIAS || call.anonymous) return null;
			return new Application(call.receiver.value + "." + call.value, node.child(0), call.children);
		}
		if (node.kind == Kind.CALL && node.receiver != null && node.receiver.kind == Kind.ALIAS && !node.anonymous && !node.children.isEmpty()) {
			return new Application(node.receiver.value + "." + node.value, node.child(0), node.children.subList(1, node.children.size()));
		}
		return null;
	}

	/** a pipeline of two functions that one function does, by that function and its arguments, i.e., Enum.count | list | f for list |> Enum.filter(f) |> Enum.count() */
	private static void replaceablePipelines(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			Application second = application(node);
			if (second == null) continue;
			ElixirNode parent = function.parent(node);
			//only a piped call or a call that is not a step of a pipeline
			if (node.kind == Kind.CALL && parent != null && parent.isBinary("|>")) continue;
			if (second.function().endsWith("DateTime.truncate") && second.arguments().size() == 1) {
				//DateTime.utc_now() |> DateTime.truncate(precision) is DateTime.utc_now(precision)
				ElixirNode now = second.input();
				String module = second.function().substring(0, second.function().lastIndexOf('.'));
				if (now.kind == Kind.CALL && now.receiver != null && now.receiver.kind == Kind.ALIAS && now.receiver.value.equals(module)
						&& now.value.equals("utc_now") && now.children.isEmpty()) {
					found.putIfAbsent(module + ".utc_now | " + function.key(second.arguments().get(0)), node);
				}
				continue;
			}
			Application first = application(second.input());
			if (first == null || first.arguments().size() != 1) continue;
			String input = function.key(first.input());
			String f = function.key(first.arguments().get(0));
			if (first.function().equals("Enum.filter") && second.function().equals("Enum.count") && second.arguments().isEmpty()) {
				found.putIfAbsent("Enum.count | " + input + " | " + f, node);
			}
			else if (first.function().equals("Enum.map") && second.function().equals("Enum.into") && second.arguments().size() == 1) {
				found.putIfAbsent("Enum.into | " + input + " | " + function.key(second.arguments().get(0)) + " | " + f, node);
			}
			else if (first.function().equals("Enum.map") && second.function().equals("Enum.join") && second.arguments().size() <= 1) {
				String joiner = second.arguments().isEmpty() ? "\"\"" : function.key(second.arguments().get(0));
				found.putIfAbsent("Enum.map_join | " + input + " | " + joiner + " | " + f, node);
			}
		}
	}

	/** Enum.count/2, Enum.into/3, Enum.map_join and DateTime.utc_now/1, by the function and its arguments */
	private static void replacingFunctions(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if ((isRemoteCall(node, "DateTime", "utc_now") || isRemoteCall(node, "NaiveDateTime", "utc_now")) && node.children.size() == 1) {
				found.putIfAbsent(node.receiver.value + ".utc_now | " + function.key(node.child(0)), node);
				continue;
			}
			Application application = application(node);
			if (application == null) continue;
			ElixirNode parent = function.parent(node);
			if (node.kind == Kind.CALL && parent != null && parent.isBinary("|>")) continue;
			String input = function.key(application.input());
			List<String> arguments = application.arguments().stream().map(function::key).toList();
			switch (application.function()) {
				case "Enum.count" -> {
					if (arguments.size() == 1) found.putIfAbsent("Enum.count | " + input + " | " + arguments.get(0), node);
				}
				case "Enum.into" -> {
					if (arguments.size() == 2) found.putIfAbsent("Enum.into | " + input + " | " + arguments.get(0) + " | " + arguments.get(1), node);
				}
				case "Enum.map_join" -> {
					if (arguments.size() == 1) found.putIfAbsent("Enum.map_join | " + input + " | \"\" | " + arguments.get(0), node);
					if (arguments.size() == 2) found.putIfAbsent("Enum.map_join | " + input + " | " + arguments.get(0) + " | " + arguments.get(1), node);
				}
				default -> {
				}
			}
		}
	}

	// ---------------------------------------------------------------- From meta to normal function application

	/** an apply of a module, a function name and a list of arguments, by the call it makes, i.e., Enum.sort([4, 3]) for apply(Enum, :sort, [[4, 3]]) */
	private static void applies(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (!(isLocalCall(node, "apply") || isRemoteCall(node, "Kernel", "apply")) || node.children.size() != 3) continue;
			ElixirNode name = node.child(1), arguments = node.child(2);
			if (name.kind != Kind.ATOM || !name.value.matches(":[a-z_][A-Za-z0-9_?!]*") || arguments.kind != Kind.LIST) continue;
			List<String> keys = arguments.children.stream().map(function::key).toList();
			found.putIfAbsent(function.key(node.child(0)) + "." + name.value.substring(1) + "(" + String.join(",", keys) + ")", node);
		}
	}

	private static void remoteCalls(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (node.kind == Kind.CALL && node.receiver != null && !node.anonymous) {
				ElixirNode parent = function.parent(node);
				if (parent != null && parent.isBinary("|>") && parent.child(1) == node) continue;
				String call = call(function, node, null);
				if (call != null) found.putIfAbsent(call, node);
			}
		}
	}

	// ---------------------------------------------------------------- Remove unnecessary calls to length/1

	/** whether a guard checks that the list of a parameter is empty or not with length/1, i.e., length(list) == 0 */
	private static String lengthCheck(ElixirNode guard, String parameter) {
		if (guard == null || guard.kind != Kind.BINARY || guard.children.size() != 2) return null;
		ElixirNode left = guard.child(0), right = guard.child(1);
		boolean lengthLeft = isLocalCall(left, "length") && left.children.size() == 1 && left.child(0).kind == Kind.VAR && left.child(0).value.equals(parameter);
		boolean zeroRight = right.kind == Kind.NUMBER && right.value.equals("0");
		if (!lengthLeft || !zeroRight) return null;
		return switch (guard.value) {
			case "==", "===", "<=" -> "empty";
			case "!=", "!==", ">" -> "non-empty";
			default -> null;
		};
	}

	/** a clause that checks the list of a parameter with length/1 in its guard, by the position of the parameter, the check and the body */
	private static void lengthGuards(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode clause : clauses(function)) {
			List<ElixirNode> parameters = parameters(clause);
			for (int i = 0; i < parameters.size(); i++) {
				if (parameters.get(i).kind != Kind.VAR) continue;
				String check = lengthCheck(guard(clause), parameters.get(i).value);
				if (check != null) found.putIfAbsent(i + " | " + check + " | " + function.key(section(clause, "do")), clause);
			}
		}
	}

	/** a clause that matches an empty list [] or a non-empty list [_ | _] with a parameter, by its position, the check and the body */
	private static void listPatterns(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode clause : clauses(function)) {
			if (guard(clause) != null) continue;
			List<ElixirNode> parameters = parameters(clause);
			for (int i = 0; i < parameters.size(); i++) {
				ElixirNode parameter = parameters.get(i);
				String check = null;
				if (parameter.kind == Kind.LIST && parameter.children.isEmpty()) check = "empty";
				else if (parameter.kind == Kind.LIST && parameter.children.size() == 1 && parameter.child(0).isBinary("|")) check = "non-empty";
				if (check != null) found.putIfAbsent(i + " | " + check + " | " + function.key(section(clause, "do")), clause);
			}
		}
	}

	// ---------------------------------------------------------------- the heads of clauses

	private static String join(Function function, List<ElixirNode> nodes, String separator) {
		return String.join(separator, nodes.stream().map(function::key).toList());
	}

	/** a clause by its parameters, its guard and its body */
	private static String clauseKey(String parameters, List<String> guards, String body) {
		return parameters + (guards.isEmpty() ? "" : " when " + String.join(" and ", guards)) + " -> " + body;
	}

	/** each clause by its parameters, its guard and its body */
	private static void clauseHeads(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode clause : clauses(function)) {
			List<ElixirNode> conditions = new ArrayList<>();
			conjuncts(guard(clause), conditions);
			found.putIfAbsent(clauseKey(join(function, parameters(clause), ","), conditions.stream().map(function::key).toList(), function.key(section(clause, "do"))), clause);
		}
	}

	private static boolean isLiteral(ElixirNode node) {
		return node != null && switch (node.kind) {
			case NUMBER, STRING, ATOM, BOOL, NIL, CHAR, CHARLIST -> node.kind != Kind.STRING || node.interpolations == null || node.interpolations.isEmpty();
			default -> false;
		};
	}

	/** the variables bound by the parameters of a clause */
	private static Set<String> boundVariables(List<ElixirNode> parameters) {
		Set<String> names = new java.util.HashSet<>();
		List<ElixirNode> pending = new ArrayList<>(parameters);
		while (!pending.isEmpty()) {
			ElixirNode node = pending.remove(pending.size() - 1);
			if (node == null) continue;
			if (node.kind == Kind.VAR) names.add(node.value);
			if (node.kind == Kind.UNARY && node.value.equals("^")) continue;
			pending.addAll(node.children);
			if (node.body != null) pending.add(node.body);
		}
		return names;
	}

	// ---------------------------------------------------------------- Equality guard to pattern matching

	/** a clause whose guard compares a variable of its parameters with a literal, as the clause with the literal in place of the variable, i.e., %Order{customer: "Jose"} for c == "Jose" */
	private static void equalityGuards(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode clause : clauses(function)) {
			List<ElixirNode> conditions = new ArrayList<>();
			conjuncts(guard(clause), conditions);
			Set<String> bound = boundVariables(parameters(clause));
			for (ElixirNode condition : conditions) {
				if (!(condition.isBinary("==") || condition.isBinary("==="))) continue;
				ElixirNode variable = condition.child(0).kind == Kind.VAR ? condition.child(0) : condition.child(1);
				ElixirNode literal = variable == condition.child(0) ? condition.child(1) : condition.child(0);
				if (variable.kind != Kind.VAR || !isLiteral(literal) || !bound.contains(variable.value)) continue;
				String body = function.key(section(clause, "do"));
				//the variable is only compared, not used in the body or the rest of the guard
				List<String> others = conditions.stream().filter(c -> c != condition).map(function::key).toList();
				if (!replaceVariable(body, variable.value, "\u0000").equals(body) || others.stream().anyMatch(o -> !replaceVariable(o, variable.value, "\u0000").equals(o))) continue;
				String parameters = replaceVariable(join(function, parameters(clause), ","), variable.value, function.key(literal));
				found.putIfAbsent(clauseKey(parameters, others, body), clause);
			}
		}
	}

	// ---------------------------------------------------------------- Simplifying guard sequences

	private static final Map<String, String> SIZE_CHECKS = Map.of("is_list", "length", "is_tuple", "tuple_size", "is_map", "map_size", "is_binary", "byte_size", "is_bitstring", "bit_size");
	private static final Set<String> TYPE_CHECKS = Set.of("is_integer", "is_float", "is_number", "is_atom", "is_binary", "is_boolean");

	/** a clause whose guard checks a type that another check of it implies, as the clause with the simpler guard, i.e., f === 81.0 for is_float(f) and f == 81.0 */
	private static void redundantGuards(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode clause : clauses(function)) {
			List<ElixirNode> conditions = new ArrayList<>();
			conjuncts(guard(clause), conditions);
			List<String> simplified = new ArrayList<>();
			boolean changed = false;
			for (ElixirNode condition : conditions) {
				//a type check of a value that the other conditions check
				if (condition.kind == Kind.CALL && condition.receiver == null && condition.children.size() == 1 && condition.child(0).kind == Kind.VAR) {
					String value = condition.child(0).value;
					String size = SIZE_CHECKS.get(condition.value);
					boolean impliedBySize = size != null && conditions.stream().anyMatch(c -> c != condition && c.kind == Kind.BINARY
							&& isLocalCall(c.child(0), size) && c.child(0).children.size() == 1 && c.child(0).child(0).kind == Kind.VAR && c.child(0).child(0).value.equals(value));
					boolean impliedByEquality = TYPE_CHECKS.contains(condition.value) && conditions.stream().anyMatch(c -> c != condition && c.isBinary("==")
							&& c.child(0).kind == Kind.VAR && c.child(0).value.equals(value) && isLiteral(c.child(1)));
					if (impliedBySize || impliedByEquality) {
						changed = true;
						continue;
					}
				}
				if (condition.isBinary("==") && condition.child(0).kind == Kind.VAR && isLiteral(condition.child(1))
						&& conditions.stream().anyMatch(c -> c.kind == Kind.CALL && TYPE_CHECKS.contains(c.value) && c.children.size() == 1
								&& c.child(0).kind == Kind.VAR && c.child(0).value.equals(condition.child(0).value))) {
					//the equality strictly checks the type too
					simplified.add(function.key(condition.child(0)) + " === " + function.key(condition.child(1)));
					continue;
				}
				simplified.add(function.key(condition));
			}
			if (changed) found.putIfAbsent(clauseKey(join(function, parameters(clause), ","), simplified, function.key(section(clause, "do"))), clause);
		}
	}

	// ---------------------------------------------------------------- Struct field access elimination

	/** a parameter matched with a struct and bound to a variable, i.e., %Order{total: t} = struct */
	private record StructParameter(ElixirNode struct, ElixirNode variable) {}

	private static StructParameter structParameter(ElixirNode parameter) {
		if (!parameter.isBinary("=")) return null;
		ElixirNode left = parameter.child(0), right = parameter.child(1);
		ElixirNode struct = left.kind == Kind.STRUCT ? left : right.kind == Kind.STRUCT ? right : null;
		ElixirNode variable = left.kind == Kind.VAR ? left : right.kind == Kind.VAR ? right : null;
		return struct != null && variable != null && struct.receiver != null ? new StructParameter(struct, variable) : null;
	}

	/**
	 * a clause with a struct parameter, with its fields read as struct.field (before) or extracted to variables in the pattern (after),
	 * both as the clause whose fields are all $field, i.e., %Order{total: $total} = struct when $total >= 100.0
	 */
	private static void structFieldClauses(Function function, Map<String, ElixirNode> found, boolean extracted) {
		for (ElixirNode clause : clauses(function)) {
			List<ElixirNode> parameters = parameters(clause);
			List<ElixirNode> conditions = new ArrayList<>();
			conjuncts(guard(clause), conditions);
			String guard = conditions.stream().map(function::key).reduce((a, b) -> a + " and " + b).orElse("");
			String body = function.key(section(clause, "do"));
			List<String> rendered = new ArrayList<>();
			boolean changed = false;
			for (ElixirNode parameter : parameters) {
				StructParameter struct = structParameter(parameter);
				if (struct == null) {
					rendered.add(function.key(parameter));
					continue;
				}
				Set<String> fields = new TreeSet<>();
				for (ElixirNode entry : struct.struct().children) {
					if (entry.kind != Kind.KW_PAIR) continue;
					if (entry.body.kind == Kind.VAR) {
						if (extracted) changed = true;
						fields.add(entry.value + ": $" + entry.value);
						guard = replaceVariable(guard, entry.body.value, "$" + entry.value);
						body = replaceVariable(body, entry.body.value, "$" + entry.value);
					}
					else {
						fields.add(entry.value + ": " + function.key(entry.body));
					}
				}
				if (!extracted) {
					//the fields read as struct.field
					java.util.regex.Matcher access = java.util.regex.Pattern.compile("(?<![A-Za-z0-9_?!@.:])" + java.util.regex.Pattern.quote(struct.variable().value) + "\\.([a-z_][A-Za-z0-9_]*)(?![A-Za-z0-9_?!(])")
							.matcher(guard + " ; " + body);
					while (access.find()) {
						changed = true;
						fields.add(access.group(1) + ": $" + access.group(1));
					}
					for (String field : fields) {
						String name = field.substring(0, field.indexOf(':'));
						guard = guard.replace(struct.variable().value + "." + name, "$" + name);
						body = body.replace(struct.variable().value + "." + name, "$" + name);
					}
				}
				rendered.add("%" + function.key(struct.struct().receiver) + "{" + String.join(", ", fields) + "} = " + struct.variable().value);
			}
			if (changed) found.putIfAbsent(String.join(",", rendered) + " when " + guard + " -> " + body, clause);
		}
	}

	// ---------------------------------------------------------------- Simplifying pattern matching with nested structs

	/** the variables bound in a nested struct pattern, with their path of fields, i.e., pet at comment.author.favorite_pet */
	private static void nestedBindings(ElixirNode struct, String path, Map<String, String> bindings, int[] depth, int level) {
		depth[0] = Math.max(depth[0], level);
		for (ElixirNode entry : struct.children) {
			if (entry.kind != Kind.KW_PAIR) continue;
			String fieldPath = path + "." + entry.value;
			if (entry.body.kind == Kind.VAR) bindings.put(entry.body.value, fieldPath);
			else if (entry.body.kind == Kind.STRUCT) nestedBindings(entry.body, fieldPath, bindings, depth, level + 1);
		}
	}

	/** a clause matching nested structs, as the clause matching the outer struct only and reading the fields, i.e., %Post{} = $struct -> $struct.comment.author.favorite_pet */
	private static void nestedStructPatterns(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode clause : clauses(function)) {
			List<String> rendered = new ArrayList<>();
			String body = function.key(section(clause, "do"));
			boolean nested = false;
			for (ElixirNode parameter : parameters(clause)) {
				if (parameter.kind == Kind.STRUCT && parameter.receiver != null) {
					Map<String, String> bindings = new LinkedHashMap<>();
					int[] depth = {0};
					nestedBindings(parameter, "$struct", bindings, depth, 1);
					if (depth[0] >= 2 && !bindings.isEmpty()) {
						nested = true;
						for (Map.Entry<String, String> binding : bindings.entrySet()) body = replaceVariable(body, binding.getKey(), binding.getValue());
						rendered.add("%" + function.key(parameter.receiver) + "{} = $struct");
						continue;
					}
				}
				rendered.add(function.key(parameter));
			}
			if (nested) found.putIfAbsent(String.join(",", rendered) + " -> " + body, clause);
		}
	}

	/** a clause matching an empty struct bound to a variable, i.e., %Post{} = post, with the variable as $struct */
	private static void structAccessChains(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode clause : clauses(function)) {
			List<String> rendered = new ArrayList<>();
			String body = function.key(section(clause, "do"));
			boolean matched = false;
			for (ElixirNode parameter : parameters(clause)) {
				StructParameter struct = structParameter(parameter);
				if (struct != null && struct.struct().children.isEmpty()) {
					matched = true;
					body = replaceVariable(body, struct.variable().value, "$struct");
					rendered.add("%" + function.key(struct.struct().receiver) + "{} = $struct");
					continue;
				}
				rendered.add(function.key(parameter));
			}
			if (matched) found.putIfAbsent(String.join(",", rendered) + " -> " + body, clause);
		}
	}

	// ---------------------------------------------------------------- Introduce Enum.map/2

	/** a list of calls of the same function with one argument, by the function and the arguments, i.e., merge_sort($x) | [list, list_2] */
	private static void listsOfSameCall(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (node.kind != Kind.LIST || node.children.size() < 2) continue;
			String callee = null;
			List<String> arguments = new ArrayList<>();
			for (ElixirNode element : node.children) {
				String call = element.kind == Kind.CALL && !element.anonymous && element.children.size() == 1 ? call(function, element, "\u0000") : null;
				String name = call != null ? call.substring(0, call.indexOf('(')) : null;
				if (name == null || (callee != null && !callee.equals(name))) {
					callee = null;
					break;
				}
				callee = name;
				arguments.add(function.key(element.child(0)));
			}
			if (callee != null) found.putIfAbsent(callee + "($x) | " + arguments, node);
		}
	}

	/** an Enum.map of a list literal, by the function it maps and the elements */
	private static void enumMapsOfLists(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (!isRemoteCall(node, "Enum", "map") || node.children.size() != 2 || node.child(0).kind != Kind.LIST) continue;
			String mapped = elementFunction(function, node.child(1));
			if (mapped != null) found.putIfAbsent(mapped + " | " + node.child(0).children.stream().map(function::key).toList(), node);
		}
	}

	// ---------------------------------------------------------------- Merging match expressions into a list pattern

	/** two or more consecutive matches of variables, by the variables and the values, i.e., [e_1, e_2] = [merge_sort(list), merge_sort(list_2)] */
	private static void consecutiveMatches(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode block : function.nodes) {
			if (block.kind != Kind.BLOCK || block.clauses) continue;
			List<ElixirNode> statements = block.children;
			for (int start = 0; start < statements.size(); start++) {
				List<String> variables = new ArrayList<>(), values = new ArrayList<>();
				for (int i = start; i < statements.size(); i++) {
					ElixirNode statement = statements.get(i);
					if (!statement.isBinary("=") || statement.child(0).kind != Kind.VAR) break;
					variables.add(statement.child(0).value);
					values.add(function.key(statement.child(1)));
					//the statements of the run, from the first match to this one
					if (variables.size() >= 2) found.putIfAbsent(variables + " = " + values, new ElixirNode(Kind.BLOCK, null, statements.get(start).start, statement.end));
				}
			}
		}
	}

	/** a match of a list of variables with a list of values */
	private static void listMatches(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (!node.isBinary("=") || node.child(0).kind != Kind.LIST || node.child(1).kind != Kind.LIST) continue;
			ElixirNode variables = node.child(0), values = node.child(1);
			if (variables.children.size() < 2 || variables.children.size() != values.children.size() || variables.children.stream().anyMatch(v -> v.kind != Kind.VAR)) continue;
			found.putIfAbsent(variables.children.stream().map(v -> v.value).toList() + " = " + values.children.stream().map(function::key).toList(), node);
		}
	}

	// ---------------------------------------------------------------- Remove nested conditional statements in function calls

	/** a case that returns true for one pattern and false for any other, as the comparison it does, i.e., Enum.at(list, index) === value for case .. do ^value -> true; _ -> false end */
	private static List<String> booleanCase(Function function, ElixirNode node) {
		if (!isCase(node)) return List.of();
		List<ElixirNode> branches = section(node, "do").children;
		if (branches.size() != 2 || branches.get(0).children.size() != 1 || branches.get(1).children.size() != 1 || branches.get(0).guard != null) return List.of();
		ElixirNode pattern = branches.get(0).child(0);
		ElixirNode matched = single(branches.get(0).body), otherwise = single(branches.get(1).body);
		if (!isCatchAll(branches.get(1).child(0)) || matched == null || otherwise == null || matched.kind != Kind.BOOL || otherwise.kind != Kind.BOOL
				|| matched.value.equals(otherwise.value)) return List.of();
		String value;
		if (pattern.kind == Kind.UNARY && pattern.value.equals("^")) value = function.key(pattern.child(0));
		else if (isLiteral(pattern)) value = function.key(pattern);
		else return List.of();
		String subject = function.key(node.child(0));
		boolean equal = matched.value.equals("true");
		return equal ? List.of(subject + " === " + value, subject + " == " + value, value + " === " + subject, value + " == " + subject)
				: List.of(subject + " !== " + value, subject + " != " + value, value + " !== " + subject, value + " != " + subject);
	}

	/** a call with a case as an argument, as the calls with the comparison of the case in its place */
	private static void callsWithBooleanCase(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (node.kind != Kind.CALL || node.anonymous || node.children.isEmpty()) continue;
			for (int i = 0; i < node.children.size(); i++) {
				for (String comparison : booleanCase(function, node.child(i))) {
					List<String> arguments = new ArrayList<>(node.children.stream().map(function::key).toList());
					arguments.set(i, comparison);
					String callee = node.receiver != null ? function.key(node.receiver) + "." + node.value : node.value;
					//the layout of a key, as Function.key does it
					found.putIfAbsent((callee + "(" + String.join(",", arguments) + ")").replaceAll("\\s*([(),\\[\\]{}])\\s*", "$1"), node);
				}
			}
		}
	}

	private static void callsOfFunction(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (node.kind != Kind.CALL || node.anonymous || node.children.isEmpty()) continue;
			String call = call(function, node, null);
			if (call != null) found.putIfAbsent(call, node);
		}
	}

	// ---------------------------------------------------------------- Simplifying Ecto schema fields validation

	/** a list of two or more atoms, by the code around it with the list as $fields, i.e., cast(attrs,$fields) */
	private static void listsOfFields(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (node.kind != Kind.LIST || node.children.size() < 2 || node.children.stream().anyMatch(c -> c.kind != Kind.ATOM)) continue;
			ElixirNode parent = function.parent(node);
			if (parent == null || parent.kind == Kind.BLOCK) continue;
			found.putIfAbsent(fieldsKey(function.key(parent).replace(function.key(node), "$fields")), node);
		}
	}

	/** the code around the fields with the same layout before and after, i.e., schema_fields = $fields for schema_fields =[...] */
	private static String fieldsKey(String key) {
		return key.replaceAll("\\s*\\$fields\\s*", " \\$fields ").strip();
	}

	/** a call of __schema__(:fields), by the code around it with the call as $fields */
	private static void schemaFields(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (node.kind != Kind.CALL || !"__schema__".equals(node.value) || node.children.size() != 1 || !":fields".equals(node.child(0).value)) continue;
			if (node.receiver != null && !(node.receiver.kind == Kind.VAR && "__MODULE__".equals(node.receiver.value)) && node.receiver.kind != Kind.ALIAS) continue;
			ElixirNode parent = function.parent(node);
			if (parent == null || parent.kind == Kind.BLOCK) continue;
			found.putIfAbsent(fieldsKey(function.key(parent).replace(function.key(node), "$fields")), node);
		}
	}

	// ---------------------------------------------------------------- Remove dead code, Introduce a temporary duplicate definition

	/** the statements of a block, without one */
	private static String blockWithout(Function function, List<ElixirNode> statements, int skipped) {
		List<String> keys = new ArrayList<>();
		for (int i = 0; i < statements.size(); i++) {
			if (i != skipped) keys.add(function.key(statements.get(i)));
		}
		return String.join(" ; ", keys);
	}

	/** the blocks of two or more statements, by their statements */
	private static void blocks(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode block : function.nodes) {
			if (block.kind != Kind.BLOCK || block.clauses || block.children.size() < 2) continue;
			found.putIfAbsent(blockWithout(function, block.children, -1), block);
		}
	}

	/** a match of a variable that no later statement of the block reads, i.e., dead_code = v2 / 2, as the block without it */
	private static void blocksWithoutDeadMatch(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode block : function.nodes) {
			if (block.kind != Kind.BLOCK || block.clauses || block.children.size() < 3) continue;
			List<ElixirNode> statements = block.children;
			//the last statement is the value of the block
			for (int i = 0; i < statements.size() - 1; i++) {
				ElixirNode statement = statements.get(i);
				if (!statement.isBinary("=") || statement.child(0).kind != Kind.VAR || statement.child(0).value.startsWith("_")) continue;
				String variable = statement.child(0).value;
				boolean read = false;
				for (int j = i + 1; j < statements.size() && !read; j++) {
					String later = function.key(statements.get(j));
					read = !replaceVariable(later, variable, "\u0000").equals(later);
				}
				if (!read) found.putIfAbsent(blockWithout(function, statements, i), statement);
			}
		}
	}

	/** a match of a variable with the same value as another match of the block, i.e., v3_duplication = v1 ** v2, as the block without it */
	private static void blocksWithoutDuplicateMatch(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode block : function.nodes) {
			if (block.kind != Kind.BLOCK || block.clauses || block.children.size() < 3) continue;
			List<ElixirNode> statements = block.children;
			for (int i = 0; i < statements.size(); i++) {
				ElixirNode statement = statements.get(i);
				//a match with _ is for the side effects of its value, i.e., _ = render(lv), not a duplicate of a definition
				if (!statement.isBinary("=") || statement.child(0).kind != Kind.VAR || statement.child(0).value.startsWith("_")) continue;
				String value = function.key(statement.child(1));
				for (int j = 0; j < i; j++) {
					ElixirNode other = statements.get(j);
					if (other.isBinary("=") && other.child(0).kind == Kind.VAR && function.key(other.child(1)).equals(value)) {
						found.putIfAbsent(blockWithout(function, statements, i), statement);
						break;
					}
				}
			}
		}
	}

	// ---------------------------------------------------------------- Static structure reuse

	private static final java.util.regex.Pattern BINDING = java.util.regex.Pattern.compile("([\\]}])\\s*=\\s*[a-z_][A-Za-z0-9_?!]*(?=\\s*[,)\\]}]|$)");

	/** a pattern without its bindings and with its ignored variables named, i.e., {paid,[:car,:house,i]} for {paid,[:car,:house,_i] = list} */
	private static String plainPattern(String pattern) {
		String previous;
		do {
			previous = pattern;
			pattern = BINDING.matcher(pattern).replaceAll("$1");
		} while (!pattern.equals(previous));
		return pattern.replaceAll("(?<![A-Za-z0-9_])_(?=[a-z])", "");
	}

	/**
	 * a clause whose body builds again a structure of its parameters (before) or reads the variable bound to it (after),
	 * both as the parameters without bindings and the body with the structures as $S0, $S1, ...
	 */
	private static void reusedStructures(Function function, Map<String, ElixirNode> found, boolean bound) {
		for (ElixirNode clause : clauses(function)) {
			List<ElixirNode> parameters = parameters(clause);
			if (parameters.isEmpty()) continue;
			String body = function.key(section(clause, "do"));
			//the structures of the parameters, by their plain key, with their variable when bound
			Map<String, String> structures = new java.util.TreeMap<>((a, b) -> a.length() != b.length() ? b.length() - a.length() : a.compareTo(b));
			List<ElixirNode> pending = new ArrayList<>(parameters);
			while (!pending.isEmpty()) {
				ElixirNode node = pending.remove(pending.size() - 1);
				if (node == null) continue;
				ElixirNode structure = node, variable = null;
				if (node.isBinary("=")) {
					structure = node.child(0).kind == Kind.VAR ? node.child(1) : node.child(0);
					variable = structure == node.child(0) ? node.child(1) : node.child(0);
					if (variable.kind != Kind.VAR) variable = null;
				}
				if ((structure.kind == Kind.TUPLE || structure.kind == Kind.LIST) && structure.children.size() >= 2) {
					//the structure is also visited alone, without the variable bound to it
					structures.merge(plainPattern(function.key(structure)), variable != null ? variable.value : "", (a, b) -> a.isEmpty() ? b : a);
				}
				pending.addAll(node.children);
			}
			//each reused structure as a placeholder of its position, so that a smaller structure is not found in the placeholder of a larger one
			List<String> reused = new ArrayList<>();
			for (Map.Entry<String, String> structure : structures.entrySet()) {
				String placeholder = "\u0001" + reused.size() + "\u0002", replaced;
				if (bound) {
					if (structure.getValue().isEmpty()) continue;
					replaced = replaceVariable(body, structure.getValue(), placeholder);
				}
				else {
					replaced = body.replace(structure.getKey(), placeholder);
				}
				if (!replaced.equals(body)) {
					reused.add(structure.getKey());
					body = replaced;
				}
			}
			if (reused.isEmpty()) continue;
			//the structures as $S0, $S1, ... in the order of their keys
			List<String> sorted = reused.stream().sorted().toList();
			for (int i = 0; i < reused.size(); i++) body = body.replace("\u0001" + i + "\u0002", "$S" + sorted.indexOf(reused.get(i)));
			found.putIfAbsent(plainPattern(join(function, parameters, ",")) + " | " + sorted + " -> " + body.replaceAll("\\s*(\\$S\\d+)\\s*", " $1 ").strip(), clause);
		}
	}

	// ---------------------------------------------------------------- Widen or narrow definition scope

	/** a variable bound to an anonymous function, i.e., my_div = fn .. end, as the block without it and with its calls my_div.(a, b) as my_div(a, b) */
	private static void blocksWithoutAnonymousFunction(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode block : function.nodes) {
			if (block.kind != Kind.BLOCK || block.clauses || block.children.size() < 2) continue;
			List<ElixirNode> statements = block.children;
			for (int i = 0; i < statements.size(); i++) {
				ElixirNode statement = statements.get(i);
				if (!statement.isBinary("=") || statement.child(0).kind != Kind.VAR || statement.child(1).kind != Kind.FN) continue;
				String name = statement.child(0).value;
				String rest = blockWithout(function, statements, i);
				String called = rest.replaceAll("(?<![A-Za-z0-9_?!@.:])" + java.util.regex.Pattern.quote(name) + "\\.\\(", java.util.regex.Matcher.quoteReplacement(name) + "(");
				if (!called.equals(rest)) found.putIfAbsent(called, statement);
			}
		}
	}

	/** a block that calls a function added to the module, by its statements */
	private static void blocksCallingAddedFunction(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode block : function.nodes) {
			if (block.kind != Kind.BLOCK || block.clauses || block.children.isEmpty()) continue;
			boolean calls = false;
			for (ElixirNode node : function.nodes) {
				if (node.kind == Kind.CALL && node.receiver == null && !node.anonymous && node.start >= block.start && node.end <= block.end
						&& function.addedNames.contains(node.value + "/" + node.children.size())) calls = true;
			}
			if (calls) found.putIfAbsent(blockWithout(function, block.children, -1), block);
		}
	}

	/** the name/arity of the functions added to a module, of any number of clauses */
	private static Set<String> addedNames(UMLClassBaseDiff classDiff, UMLModel childModel) {
		Set<String> names = new java.util.HashSet<>();
		for (UMLOperation operation : classDiff.getAddedOperations()) {
			names.add(operation.getName() + "/" + operation.getParameters().stream().filter(p -> !"return".equals(p.getKind())).count());
		}
		return names;
	}

	// ---------------------------------------------------------------- Introduce overloading

	/** a function added to a module with the name of a function of it and another arity, i.e., discount/2 next to discount/1 */
	private static void detectOverloading(UMLClassBaseDiff classDiff, UMLModel parentModel, UMLModel childModel, List<Refactoring> refactorings) {
		for (UMLOperation added : classDiff.getAddedOperations()) {
			String content2 = childModel.getElixirSourceMap().get(added.getLocationInfo().getFilePath());
			if (content2 == null) continue;
			Function function2 = new Function(added, content2);
			List<ElixirNode> clauses2 = clauses(function2);
			String name2 = nameAndArity(function2);
			if (clauses2.isEmpty() || name2 == null) continue;
			for (UMLOperationBodyMapper mapper : classDiff.getOperationBodyMapperList()) {
				if (!(mapper.getContainer1() instanceof UMLOperation) || !(mapper.getContainer2() instanceof UMLOperation)) continue;
				if (!mapper.getContainer1().getName().equals(added.getName()) || !mapper.getContainer2().getName().equals(added.getName())) continue;
				String content1 = parentModel.getElixirSourceMap().get(mapper.getContainer1().getLocationInfo().getFilePath());
				if (content1 == null) continue;
				String content3 = childModel.getElixirSourceMap().get(mapper.getContainer2().getLocationInfo().getFilePath());
				if (content3 == null || mapper.getContainer2() == added) continue;
				Function function1 = new Function(mapper.getContainer1(), content1);
				String name1 = nameAndArity(function1);
				//the function is kept with its arity, not given another parameter
				if (name1 == null || name1.equals(name2) || !name1.equals(nameAndArity(new Function(mapper.getContainer2(), content3)))) continue;
				//the arity was already defined by default arguments, i.e., cursor_right/0 for def cursor_right(columns \\ 1)
				if (arities(function1).contains(Integer.parseInt(name2.substring(name2.lastIndexOf('/') + 1)))) continue;
				ElixirNode clause1 = clauses(function1).get(0), clause2 = clauses2.get(0);
				refactorings.add(new ElixirCatalogRefactoring(RefactoringType.INTRODUCE_OVERLOADING, describe(function1, clause1), describe(function2, clause2),
						location(function1, clause1), location(function2, clause2), function1.container, function2.container));
				break;
			}
		}
	}

	// ---------------------------------------------------------------- Closure conversion

	/** the variables of a node, in the order they are read */
	private static List<String> variables(ElixirNode node) {
		List<String> names = new ArrayList<>();
		List<ElixirNode> pending = new ArrayList<>(List.of(node));
		while (!pending.isEmpty()) {
			ElixirNode current = pending.remove(0);
			if (current == null) continue;
			if (current.kind == Kind.VAR && !names.contains(current.value)) names.add(current.value);
			pending.addAll(0, current.children);
			if (current.body != null) pending.add(current.body);
		}
		return names;
	}

	/** an anonymous function that reads parameters of its function, as the anonymous function with them as its first parameters, i.e., fn x,y -> x + y for fn y -> x + y */
	private static void closuresWithFreeVariablesAsParameters(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode clause : clauses(function)) {
			Set<String> parameters = boundVariables(parameters(clause));
			List<String> ordered = variables(head(clause)).stream().filter(parameters::contains).toList();
			for (ElixirNode node : function.nodes) {
				if (node.kind != Kind.FN || node.children.size() != 1 || node.start < clause.start || node.end > clause.end) continue;
				ElixirNode fn = node.children.get(0);
				Set<String> own = boundVariables(fn.children);
				List<String> read = variables(fn.body);
				List<String> free = ordered.stream().filter(v -> read.contains(v) && !own.contains(v)).toList();
				if (free.isEmpty()) continue;
				List<String> all = new ArrayList<>(free);
				all.addAll(fn.children.stream().map(function::key).toList());
				found.putIfAbsent("fn " + String.join(",", all) + " -> " + function.key(fn.body), node);
			}
		}
	}

	private static void anonymousFunctionsByParameters(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (node.kind != Kind.FN || node.children.size() != 1) continue;
			ElixirNode fn = node.children.get(0);
			found.putIfAbsent("fn " + join(function, fn.children, ",") + " -> " + function.key(fn.body), node);
		}
	}

	// ---------------------------------------------------------------- Defining a subset of a Map

	/** the key of an entry of a map, i.e., "latitude" for "latitude" => l or :lat for lat: l */
	private static String entryKey(Function function, ElixirNode entry) {
		if (entry.kind == Kind.KW_PAIR) return ":" + entry.value;
		if (entry.isBinary("=>") && isLiteral(entry.child(0))) return function.key(entry.child(0));
		return null;
	}

	/** the map and key read by an expression, i.e., pickup | "latitude" for pickup["latitude"] or Map.get(pickup, "latitude") */
	private static String readKey(Function function, ElixirNode node) {
		if (node == null) return null;
		if (node.kind == Kind.ACCESS && node.receiver != null && node.children.size() == 1 && isLiteral(node.child(0))) {
			return function.key(node.receiver) + " | " + function.key(node.child(0));
		}
		if (isRemoteCall(node, "Map", "get") && node.children.size() == 2 && isLiteral(node.child(1))) {
			return function.key(node.child(0)) + " | " + function.key(node.child(1));
		}
		return null;
	}

	/** the value matched to a variable before a node in its block, i.e., pickup["longitude"] for longitude */
	private static ElixirNode valueOf(Function function, String variable, ElixirNode before) {
		ElixirNode value = null;
		for (ElixirNode node : function.nodes) {
			//the nodes are in preorder: a node that holds the other one ends after it
			if (node.end > before.start) continue;
			if (node.isBinary("=") && node.child(0).kind == Kind.VAR && node.child(0).value.equals(variable)) value = node.child(1);
		}
		return value;
	}

	/** a map of two or more keys of another map, read directly or through variables, by the other map and the keys */
	private static void mapsOfKeysOfMap(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (node.kind != Kind.MAP || node.receiver != null || node.children.size() < 2) continue;
			String map = null;
			Set<String> keys = new TreeSet<>();
			for (ElixirNode entry : node.children) {
				String key = entryKey(function, entry);
				ElixirNode value = entry.kind == Kind.KW_PAIR ? entry.body : entry.child(1);
				if (value != null && value.kind == Kind.VAR) value = valueOf(function, value.value, node);
				String read = readKey(function, value);
				if (key == null || read == null || !read.endsWith(" | " + key)) {
					map = null;
					break;
				}
				String reader = read.substring(0, read.length() - key.length() - 3);
				if (map != null && !map.equals(reader)) {
					map = null;
					break;
				}
				map = reader;
				keys.add(key);
			}
			if (map != null) found.putIfAbsent(map + " | " + keys, node);
		}
	}

	/** a Map.take of a list of keys, by the map and the keys */
	private static void mapTakes(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (!isRemoteCall(node, "Map", "take") || node.children.size() != 2 || node.child(1).kind != Kind.LIST) continue;
			if (node.child(1).children.stream().anyMatch(k -> !isLiteral(k))) continue;
			Set<String> keys = new TreeSet<>(node.child(1).children.stream().map(function::key).toList());
			found.putIfAbsent(function.key(node.child(0)) + " | " + keys, node);
		}
	}

	// ---------------------------------------------------------------- Modifying keys in a Map

	/** a value of a map put under a new key and its old key deleted, by the map and the keys, i.e., pickup | "latitude" -> "lat" */
	private static void keysMovedByPutAndDelete(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode put : function.nodes) {
			if (!isRemoteCall(put, "Map", "put") || put.children.size() != 3 || !isLiteral(put.child(1))) continue;
			ElixirNode value = put.child(2);
			if (value.kind == Kind.VAR) value = valueOf(function, value.value, put);
			String read = readKey(function, value);
			String map = function.key(put.child(0));
			if (read == null || !read.startsWith(map + " | ")) continue;
			String old = read.substring(map.length() + 3);
			for (ElixirNode delete : function.nodes) {
				if (isRemoteCall(delete, "Map", "delete") && delete.children.size() == 2 && function.key(delete.child(1)).equals(old) && delete.start > put.start) {
					found.putIfAbsent(map + " | " + old + " -> " + function.key(put.child(1)), put);
					break;
				}
			}
		}
	}

	/** a Map.new whose function renames a key, i.e., {"latitude", lat} -> {"lat", lat}, by the map and the keys */
	private static void keysRenamedByMapNew(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (!isRemoteCall(node, "Map", "new") || node.children.size() != 2 || node.child(1).kind != Kind.FN) continue;
			for (ElixirNode clause : node.child(1).children) {
				ElixirNode pattern = clause.child(0), result = single(clause.body);
				if (clause.children.size() != 1 || pattern == null || result == null || pattern.kind != Kind.TUPLE || result.kind != Kind.TUPLE) continue;
				if (pattern.children.size() != 2 || result.children.size() != 2 || !isLiteral(pattern.child(0)) || !isLiteral(result.child(0))) continue;
				if (pattern.child(1).kind != Kind.VAR || !function.key(pattern.child(1)).equals(function.key(result.child(1)))) continue;
				found.putIfAbsent(function.key(node.child(0)) + " | " + function.key(pattern.child(0)) + " -> " + function.key(result.child(0)), node);
			}
		}
	}

	// ---------------------------------------------------------------- Pipeline using "with"

	private static final Set<String> CONTROL = Set.of("if", "unless", "case", "cond", "with", "for", "try", "receive", "raise", "reraise", "throw", "fn", "quote", "unquote");

	/** the calls of a node that are not arguments of other calls, in their order, i.e., valid_move(state,index) */
	private static List<String> outerCalls(Function function, ElixirNode root) {
		List<String> calls = new ArrayList<>();
		for (ElixirNode node : function.nodes) {
			if (node.start < root.start || node.end > root.end || node.kind != Kind.CALL || node.anonymous || CONTROL.contains(node.value) || node.value.equals("{}")) continue;
			if (node.receiver == null && !node.parens && node.children.isEmpty()) continue;
			ElixirNode parent = function.parent(node);
			if (parent != null && (parent.kind == Kind.CALL && !CONTROL.contains(parent.value) || parent.kind == Kind.ACCESS || parent.receiver == node)) continue;
			calls.add(call(function, node, null));
		}
		return calls;
	}

	/** a clause whose body checks the results of calls with if or case, by its calls */
	private static void conditionalCallSequences(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode clause : clauses(function)) {
			ElixirNode body = section(clause, "do");
			if (body == null) continue;
			boolean conditional = false, with = false;
			for (ElixirNode node : function.nodes) {
				if (node.start < body.start || node.end > body.end) continue;
				if (isIf(node) || isCase(node) || isLocalCall(node, "case")) conditional = true;
				if (isWith(node)) with = true;
			}
			List<String> calls = outerCalls(function, body);
			if (conditional && !with && calls.size() >= 2) found.putIfAbsent("with " + calls, clause);
		}
	}

	/** a with, by the calls of its clauses and of its body */
	private static void withCallSequences(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (!isWith(node)) continue;
			List<String> calls = new ArrayList<>();
			for (ElixirNode clause : withClauses(node)) {
				ElixirNode value = clause.isBinary("<-") || clause.isBinary("=") ? clause.child(1) : clause;
				calls.addAll(outerCalls(function, value));
			}
			ElixirNode body = section(node, "do");
			if (body != null) calls.addAll(outerCalls(function, body));
			if (calls.size() >= 2) found.putIfAbsent("with " + calls, node);
		}
	}

	// ---------------------------------------------------------------- Grouping parameters in tuple

	private static String clauseByParameters(Function function, ElixirNode clause, List<String> parameters) {
		List<ElixirNode> conditions = new ArrayList<>();
		conjuncts(guard(clause), conditions);
		return head(clause).value + "(" + String.join(",", parameters) + ")" + clauseKey("", conditions.stream().map(function::key).toList(), function.key(section(clause, "do")));
	}

	/** a clause of two or more parameters, by its parameters and body */
	private static void clausesByParameters(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode clause : clauses(function)) {
			List<ElixirNode> parameters = parameters(clause);
			if (parameters.size() < 2 || head(clause).kind != Kind.CALL) continue;
			found.putIfAbsent(clauseByParameters(function, clause, parameters.stream().map(function::key).toList()), clause);
		}
	}

	/** a clause with a tuple of variables as a parameter, i.e., {first, last} = group, by its parameters with the tuple spread and its body */
	private static void clausesWithTupleParameter(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode clause : clauses(function)) {
			if (head(clause) == null || head(clause).kind != Kind.CALL) continue;
			List<String> parameters = new ArrayList<>();
			boolean tuple = false;
			for (ElixirNode parameter : parameters(clause)) {
				ElixirNode pattern = parameter;
				if (parameter.isBinary("=")) pattern = parameter.child(0).kind == Kind.TUPLE ? parameter.child(0) : parameter.child(1);
				if (pattern.kind == Kind.TUPLE && pattern.children.size() >= 2 && pattern.children.stream().allMatch(c -> c.kind == Kind.VAR)) {
					tuple = true;
					pattern.children.forEach(c -> parameters.add(c.value));
				}
				else parameters.add(function.key(parameter));
			}
			if (tuple) found.putIfAbsent(clauseByParameters(function, clause, parameters), clause);
		}
	}

	// ---------------------------------------------------------------- Inline macro

	/** a macro by its parameters and the code it quotes */
	record Macro(List<String> parameters, String body) {}

	private static final Map<UMLModel, Map<String, Macro>> MACROS = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

	/** a key without any space, for a key built from pieces of others, whose spaces around parentheses differ, i.e., v1+v2 */
	private static String compact(String key) {
		return key.replaceAll("\\s+", "");
	}

	/** the layout of a key, as Function.key does it, of a text */
	private static String layout(String text) {
		return withoutComments(text).replaceAll("\\s+", " ").strip().replaceAll("\\(\\s*\\)", "").replaceAll("\\s*([(),\\[\\]{}])\\s*", "$1");
	}

	/** the macros that quote code, of the files of a model, i.e., MyMacro.sum_macro/2 and sum_macro/2 */
	private static Map<String, Macro> macros(UMLModel model) {
		return MACROS.computeIfAbsent(model, m -> {
			Map<String, Macro> macros = new LinkedHashMap<>();
			for (String content : m.getElixirSourceMap().values()) {
				if (!content.contains("defmacro")) continue;
				ElixirNode file = new ElixirParser(content).parseFile();
				List<ElixirNode> pending = new ArrayList<>(List.of(file));
				Map<ElixirNode, String> modules = new java.util.HashMap<>();
				while (!pending.isEmpty()) {
					ElixirNode node = pending.remove(0);
					if (node == null) continue;
					String module = modules.get(node);
					if (isLocalCall(node, "defmodule") && node.child(0) != null && node.child(0).kind == Kind.ALIAS) module = node.child(0).value;
					if (isLocalCall(node, "defmacro") && node.child(0) != null && node.child(0).kind == Kind.CALL) {
						ElixirNode quote = single(section(node, "do"));
						ElixirNode quoted = quote != null && isLocalCall(quote, "quote") ? section(quote, "do") : null;
						if (quoted != null && node.child(0).children.stream().allMatch(p -> p.kind == Kind.VAR)) {
							String body = layout(content.substring(Math.max(0, quoted.start), Math.min(quoted.end, content.length())));
							Macro macro = new Macro(node.child(0).children.stream().map(p -> p.value).toList(), body);
							String name = node.child(0).value + "/" + node.child(0).children.size();
							macros.putIfAbsent(name, macro);
							if (module != null) macros.putIfAbsent(module.substring(module.lastIndexOf('.') + 1) + "." + name, macro);
						}
					}
					List<ElixirNode> children = new ArrayList<>(node.children);
					if (node.doBlock != null) children.addAll(node.doBlock.values());
					if (node.body != null) children.add(node.body);
					for (ElixirNode child : children) if (child != null && module != null) modules.put(child, module);
					pending.addAll(children);
				}
			}
			return macros;
		});
	}

	/** a call of a macro, as the code it expands to, i.e., v1 + v2 for MyMacro.sum_macro(v1, v2) */
	private static void expandedMacroCalls(Function function, Map<String, ElixirNode> found) {
		if (function.macros.isEmpty()) return;
		for (ElixirNode node : function.nodes) {
			if (node.kind != Kind.CALL || node.anonymous) continue;
			String name = node.value + "/" + node.children.size();
			if (node.receiver != null) {
				if (node.receiver.kind != Kind.ALIAS) continue;
				name = node.receiver.value.substring(node.receiver.value.lastIndexOf('.') + 1) + "." + name;
			}
			Macro macro = function.macros.get(name);
			if (macro == null) continue;
			String body = macro.body();
			for (int i = 0; i < macro.parameters().size(); i++) {
				body = body.replace("unquote(" + macro.parameters().get(i) + ")", "\u0001" + i + "\u0002");
			}
			for (int i = 0; i < macro.parameters().size(); i++) body = body.replace("\u0001" + i + "\u0002", function.key(node.child(i)));
			found.putIfAbsent(compact(body), node);
		}
	}

	/** every expression of a function */
	private static void expressions(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (node.kind != Kind.BLOCK && node.kind != Kind.CLAUSE) found.putIfAbsent(compact(function.key(node)), node);
		}
	}

	// ---------------------------------------------------------------- From tuple to struct

	/** a put_elem of an element computed from itself, as the update, i.e., $v <- $cur * value for put_elem(tuple, 2, elem(tuple, 2) * value) */
	private static void tupleElementUpdates(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (!isLocalCall(node, "put_elem") || node.children.size() != 3 || node.child(0).kind != Kind.VAR || node.child(1).kind != Kind.NUMBER) continue;
			String variable = node.child(0).value;
			String value = function.key(node.child(2));
			String current = value.replace("elem(" + variable + "," + function.key(node.child(1)) + ")", "$cur");
			if (current.equals(value)) continue;
			found.putIfAbsent("$v <- " + compact(replaceVariable(current, variable, "$v")), node);
		}
	}

	/** an update of a field of a struct computed from itself, as the update, i.e., $v <- $cur * value for %Order{order | total: order.total * value} */
	private static void structFieldUpdates(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (node.kind != Kind.STRUCT || node.children.size() != 2 || !node.child(0).isBinary("|") || node.child(0).child(0) == null
					|| node.child(0).child(0).kind != Kind.VAR || node.child(1).kind != Kind.KW_PAIR) continue;
			String variable = node.child(0).child(0).value;
			ElixirNode field = node.child(1);
			String value = function.key(field.body);
			String current = value.replaceAll("(?<![A-Za-z0-9_.])" + java.util.regex.Pattern.quote(variable + "." + field.value) + "(?![A-Za-z0-9_?!(])", "\\$cur");
			if (current.equals(value)) continue;
			found.putIfAbsent("$v <- " + compact(replaceVariable(current, variable, "$v")), node);
		}
	}

	// ---------------------------------------------------------------- Converts guards to conditionals

	/** a text with the variables of parameters as $1, $2, ... */
	private static String withParameters(String text, List<ElixirNode> parameters) {
		for (int i = 0; i < parameters.size(); i++) text = replaceVariable(text, parameters.get(i).value, "$" + (i + 1));
		return text;
	}

	/** the clauses of a function with guards over variables, by their guards and bodies with the parameters as $1, $2, ... */
	private static void guardedClauses(Function function, Map<String, ElixirNode> found) {
		List<ElixirNode> clauses = clauses(function);
		if (clauses.size() < 2) return;
		List<String> branches = new ArrayList<>();
		for (ElixirNode clause : clauses) {
			List<ElixirNode> parameters = parameters(clause);
			if (guard(clause) == null || parameters.stream().anyMatch(p -> p.kind != Kind.VAR)) return;
			branches.add(withParameters(function.key(guard(clause)) + " -> " + function.key(section(clause, "do")), parameters));
		}
		found.putIfAbsent(branches.toString(), clauses.get(0));
	}

	/** a function of one clause whose body is a cond over its parameters, by its conditions and bodies, without a last branch that raises */
	private static void condsOverParameters(Function function, Map<String, ElixirNode> found) {
		List<ElixirNode> clauses = clauses(function);
		if (clauses.size() != 1) return;
		List<ElixirNode> parameters = parameters(clauses.get(0));
		if (parameters.isEmpty() || parameters.stream().anyMatch(p -> p.kind != Kind.VAR)) return;
		for (ElixirNode node : function.nodes) {
			if (!isLocalCall(node, "cond") || section(node, "do") == null) continue;
			List<String> branches = new ArrayList<>();
			List<ElixirNode> conditions = section(node, "do").children;
			for (int i = 0; i < conditions.size(); i++) {
				ElixirNode branch = conditions.get(i);
				ElixirNode result = single(branch.body);
				boolean last = i == conditions.size() - 1;
				if (last && branch.child(0) != null && branch.child(0).kind == Kind.BOOL && result != null && isLocalCall(result, "raise")) continue;
				branches.add(withParameters(function.key(branch.child(0)) + " -> " + function.key(branch.body), parameters));
			}
			if (branches.size() >= 2) found.putIfAbsent(branches.toString(), node);
		}
	}

	// ---------------------------------------------------------------- Introduce processes

	private static boolean isProcessStart(ElixirNode node) {
		return node.kind == Kind.CALL && node.children.size() == 1 && node.child(0).kind == Kind.FN && node.child(0).children.size() == 1
				&& node.child(0).child(0).children.isEmpty()
				&& (isLocalCall(node, "spawn") || node.receiver != null && node.receiver.kind == Kind.ALIAS && node.receiver.value.equals("Task")
						&& Set.of("start", "async", "start_link").contains(node.value));
	}

	/** a block that runs statements in a new process, i.e., Task.start(fn -> .. end), by its statements with those run in their place */
	private static void blocksWithoutProcess(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode block : function.nodes) {
			if (block.kind != Kind.BLOCK || block.clauses || block.children.size() < 2) continue;
			for (int i = 0; i < block.children.size(); i++) {
				ElixirNode statement = block.children.get(i);
				if (!isProcessStart(statement)) continue;
				List<String> keys = new ArrayList<>();
				for (int j = 0; j < block.children.size(); j++) {
					if (j == i) statements(statement.child(0).child(0).body).forEach(s -> keys.add(function.key(s)));
					else keys.add(function.key(block.children.get(j)));
				}
				found.putIfAbsent(String.join(" ; ", keys), statement);
			}
		}
	}

	// ---------------------------------------------------------------- Add a tag to messages

	private static boolean isSend(ElixirNode node) {
		return node.kind == Kind.CALL && node.children.size() == 2 && node.value.equals("send")
				&& (node.receiver == null || node.receiver.kind == Kind.ALIAS && Set.of("Kernel", "Process").contains(node.receiver.value));
	}

	/** a message sent to a process, by the process and the message */
	private static void sentMessages(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (isSend(node)) found.putIfAbsent("send(" + function.key(node.child(0)) + "," + function.key(node.child(1)) + ")", node);
		}
	}

	/** a message sent with a tag, i.e., send(pid, {tag, msg}), by the process and the message without the tag */
	private static void sentTaggedMessages(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode node : function.nodes) {
			if (!isSend(node) || node.child(1).kind != Kind.TUPLE || node.child(1).children.size() != 2) continue;
			found.putIfAbsent("send(" + function.key(node.child(0)) + "," + function.key(node.child(1).child(1)) + ")", node);
		}
	}

	// ---------------------------------------------------------------- Register a process

	/** a block that registers a process under a name, by its statements without the registration and with the process in place of the name */
	private static void blocksWithoutRegistration(Function function, Map<String, ElixirNode> found) {
		for (ElixirNode block : function.nodes) {
			if (block.kind != Kind.BLOCK || block.clauses || block.children.size() < 3) continue;
			for (int i = 0; i < block.children.size(); i++) {
				ElixirNode statement = block.children.get(i);
				if (!isRemoteCall(statement, "Process", "register") || statement.children.size() != 2 || statement.child(0).kind != Kind.VAR
						|| statement.child(1).kind != Kind.ATOM) continue;
				String process = statement.child(0).value, name = statement.child(1).value;
				List<String> keys = new ArrayList<>();
				boolean used = false;
				for (int j = 0; j < block.children.size(); j++) {
					if (j == i) continue;
					String key = function.key(block.children.get(j));
					if (j > i) {
						String replaced = key.replaceAll("(?<![A-Za-z0-9_:])" + java.util.regex.Pattern.quote(name) + "(?![A-Za-z0-9_?!:])", java.util.regex.Matcher.quoteReplacement(process));
						used |= !replaced.equals(key);
						key = replaced;
					}
					keys.add(key);
				}
				if (used) found.putIfAbsent(String.join(" ; ", keys), statement);
			}
		}
	}

	// ---------------------------------------------------------------- Add type declarations and contracts

	/** a type declared in a module that a spec now names in place of the type it declares, i.e., @type color :: {red :: integer, ..} */
	private static void detectTypeDeclarations(UMLClassBaseDiff classDiff, Module module1, Module module2, List<Refactoring> refactorings) {
		Map<String, ElixirNode> types1 = new LinkedHashMap<>(), types2 = new LinkedHashMap<>();
		for (Module module : List.of(module1, module2)) {
			for (ElixirNode statement : module.statements()) {
				if (statement.kind != Kind.ATTRIBUTE || !Set.of("type", "typep", "opaque").contains(statement.value) || statement.child(0) == null
						|| !statement.child(0).isBinary("::")) continue;
				ElixirNode name = statement.child(0).child(0);
				if (name.kind == Kind.VAR || name.kind == Kind.CALL && name.children.isEmpty()) (module == module1 ? types1 : types2).putIfAbsent(name.value, statement);
			}
		}
		Map<String, ElixirNode> specifications1 = specifications(module1), specifications2 = specifications(module2);
		for (Map.Entry<String, ElixirNode> type : types2.entrySet()) {
			if (types1.containsKey(type.getKey())) continue;
			//the declared type, without the names of its elements, i.e., {integer, integer, integer}
			String declared = layout(module2.text(type.getValue().child(0).child(1))).replaceAll("(?<![A-Za-z0-9_])[a-z_][A-Za-z0-9_]* ::\\s*", "");
			for (Map.Entry<String, ElixirNode> specification : specifications2.entrySet()) {
				ElixirNode before = specifications1.get(specification.getKey());
				if (before == null) continue;
				String text1 = layout(module1.text(before)), text2 = layout(module2.text(specification.getValue()));
				String expanded = text2.replaceAll("(?<![A-Za-z0-9_.:@])" + java.util.regex.Pattern.quote(type.getKey()) + "(\\(\\))?(?![A-Za-z0-9_?!(])", java.util.regex.Matcher.quoteReplacement(declared));
				if (!expanded.equals(text2) && expanded.equals(text1)) {
					refactorings.add(new ElixirCatalogModuleRefactoring(RefactoringType.ADD_TYPE_DECLARATION, module1.text(before).replaceAll("\\s+", " ").strip(),
							module2.text(type.getValue()).replaceAll("\\s+", " ").strip(), moduleLocation(module1, classDiff.getOriginalClass(), before.start, before.end),
							moduleLocation(module2, classDiff.getNextClass(), type.getValue().start, type.getValue().end), classDiff.getOriginalClass(), classDiff.getNextClass()));
					break;
				}
			}
		}
	}

	// ---------------------------------------------------------------- Behaviour extraction, Behaviour inlining

	private static gr.uom.java.xmi.UMLClass umlClass(UMLModel model, String name) {
		for (gr.uom.java.xmi.UMLClass umlClass : model.getClassList()) {
			if (umlClass.getName().equals(name)) return umlClass;
		}
		return null;
	}

	/** the module of a class of a model, if it is Elixir code */
	private static Module module(UMLModel model, String name) {
		gr.uom.java.xmi.UMLClass umlClass = umlClass(model, name);
		if (umlClass == null) return null;
		String content = model.getElixirSourceMap().get(umlClass.getLocationInfo().getFilePath());
		return content == null ? null : module(umlClass, content);
	}

	/** an attribute of a module, i.e., @behaviour Foo or @callback math_operation(a :: any(), b :: any()) :: .. for a name/arity */
	private static ElixirNode attribute(Module module, String attribute, String value) {
		for (ElixirNode statement : module.statements()) {
			if (statement.kind != Kind.ATTRIBUTE || !attribute.equals(statement.value) || statement.child(0) == null) continue;
			ElixirNode child = statement.child(0);
			if (attribute.equals("behaviour") && child.kind == Kind.ALIAS && (child.value.equals(value) || value.endsWith("." + child.value))) return statement;
			if (attribute.equals("callback") && value.equals(specification(child))) return statement;
		}
		return null;
	}

	/**
	 * the functions moved from a module to one that implements it as a behaviour, which now declares them as callbacks (extraction),
	 * and the reverse (inlining)
	 */
	public static List<Refactoring> detectBehaviours(List<Refactoring> refactorings, UMLModel parentModel, UMLModel childModel) {
		List<Refactoring> found = new ArrayList<>();
		if (parentModel == null || childModel == null || parentModel.getElixirSourceMap().isEmpty() || childModel.getElixirSourceMap().isEmpty()) return found;
		for (Refactoring refactoring : refactorings) {
			if (!(refactoring instanceof MoveOperationRefactoring move) || move.getRefactoringType() != RefactoringType.MOVE_OPERATION) continue;
			if (!(move.getOriginalOperation() instanceof UMLOperation original) || !(move.getMovedOperation() instanceof UMLOperation moved)) continue;
			String from = original.getClassName(), to = moved.getClassName();
			String content1 = parentModel.getElixirSourceMap().get(original.getLocationInfo().getFilePath());
			String content2 = childModel.getElixirSourceMap().get(moved.getLocationInfo().getFilePath());
			if (content1 == null || content2 == null) continue;
			String name = original.getName() + "/" + original.getParameters().stream().filter(p -> !"return".equals(p.getKind())).count();
			Function function1 = new Function(original, content1), function2 = new Function(moved, content2);
			ElixirNode clause1 = clauses(function1).isEmpty() ? null : clauses(function1).get(0);
			ElixirNode clause2 = clauses(function2).isEmpty() ? null : clauses(function2).get(0);
			if (clause1 == null || clause2 == null) continue;
			//extraction: the module the function left declares it as a callback, and the module it went to implements that behaviour
			Module behaviour2 = module(childModel, from), implementation2 = module(childModel, to);
			if (behaviour2 != null && implementation2 != null && attribute(implementation2, "behaviour", from) != null) {
				ElixirNode callback = attribute(behaviour2, "callback", name);
				if (callback != null) {
					found.add(new ElixirCatalogRefactoring(RefactoringType.EXTRACT_BEHAVIOUR, describe(function1, clause1), behaviour2.text(callback).replaceAll("\\s+", " ").strip(),
							location(function1, clause1), moduleLocation(behaviour2, umlClass(childModel, from), callback.start, callback.end), original, moved));
					continue;
				}
			}
			//inlining: the function leaves a module that implemented the behaviour of the module it goes to, which declared it as a callback
			Module implementation1 = module(parentModel, from), behaviour1 = module(parentModel, to);
			if (implementation1 != null && behaviour1 != null && attribute(implementation1, "behaviour", to) != null) {
				ElixirNode callback = attribute(behaviour1, "callback", name);
				if (callback != null) {
					found.add(new ElixirCatalogRefactoring(RefactoringType.INLINE_BEHAVIOUR, behaviour1.text(callback).replaceAll("\\s+", " ").strip(), describe(function2, clause2),
							moduleLocation(behaviour1, umlClass(parentModel, to), callback.start, callback.end), location(function2, clause2), original, moved));
				}
			}
		}
		return found;
	}
}
