package org.refactoringminer.api;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

import gr.uom.java.xmi.diff.CodeRange;

/**
 * The names of the refactorings of the catalog of Elixir refactorings (https://github.com/lucasvegi/Elixir-Refactorings),
 * for the refactorings detected in Elixir files, i.e., an Extract Attribute of a module attribute is an Extract constant.
 */
public class ElixirCatalog {

	private static final Map<RefactoringType, String> NAMES = new EnumMap<>(RefactoringType.class);

	static {
		//the refactorings of the catalog that are detected with a type of their own
		NAMES.put(RefactoringType.TRANSFORM_NESTED_IF_INTO_COND, "Transform nested \"if\" statements into a \"cond\"");
		NAMES.put(RefactoringType.TRANSFORM_IF_WITH_PATTERN_MATCHING_INTO_CASE, "Transform \"if\" statements using pattern matching into a \"case\"");
		NAMES.put(RefactoringType.TRANSFORM_NEGATED_UNLESS_INTO_IF, "Transform \"unless\" with negated conditions into \"if\"");
		NAMES.put(RefactoringType.REMOVE_SINGLE_PIPE, "Remove single pipe");
		NAMES.put(RefactoringType.REPLACE_FUNCTION_CALL_WITH_RAW_VALUE_IN_PIPELINE_START, "Replace function call with raw value in a pipeline start");
		NAMES.put(RefactoringType.REPLACE_ENUM_WITH_STREAM, "Replace \"Enum\" collections with \"Stream\"");
		NAMES.put(RefactoringType.DEFAULT_VALUE_FOR_ABSENT_KEY_IN_MAP, "Default value for an absent key in a Map");
		NAMES.put(RefactoringType.SIMPLIFY_CHECK_BY_USING_TRUTHNESS, "Simplifying checks by using truthness condition");
		NAMES.put(RefactoringType.REDUCE_BOOLEAN_EQUALITY_EXPRESSION, "Reducing a boolean equality expression");
		NAMES.put(RefactoringType.EXPAND_ALIAS, "Alias expansion");
		NAMES.put(RefactoringType.INTRODUCE_PATTERN_MATCHING_OVER_PARAMETER, "Introduce pattern matching over a parameter");
		NAMES.put(RefactoringType.FUNCTION_CLAUSES_TO_CASE_CLAUSES, "Function clauses to/from case clauses");
		NAMES.put(RefactoringType.STRUCT_GUARD_TO_MATCHING, "Struct guard to matching");
		NAMES.put(RefactoringType.TURN_ANONYMOUS_INTO_LOCAL_FUNCTION, "Turning anonymous into local functions");
		NAMES.put(RefactoringType.TRANSFORM_TO_LIST_COMPREHENSION, "Transform to list comprehension");
		NAMES.put(RefactoringType.NESTED_LIST_FUNCTIONS_TO_COMPREHENSION, "Nested list functions to comprehension");
		NAMES.put(RefactoringType.SIMPLIFY_LIST_COMPREHENSION, "List comprehension simplifications");
		NAMES.put(RefactoringType.MOVE_WITH_CLAUSES_WITHOUT_PATTERN_MATCHING, "Moving \"with\" clauses without pattern matching");
		NAMES.put(RefactoringType.REMOVE_REDUNDANT_LAST_CLAUSE_IN_WITH, "Remove redundant last clause in \"with\"");
		NAMES.put(RefactoringType.MOVE_EXPRESSION_OUT_OF_CASE, "Move expression out of case");
		NAMES.put(RefactoringType.ELIMINATE_SINGLE_BRANCH, "Eliminate single branch");
		NAMES.put(RefactoringType.REPLACE_NESTED_CONDITIONAL_IN_CASE_WITH_GUARDS, "Replace a nested conditional in a \"case\" statement with guards");
		NAMES.put(RefactoringType.TRANSFORM_LIST_APPENDS_AND_SUBTRACTS, "Transforming list appends and subtracts");
		NAMES.put(RefactoringType.IMPROVE_LIST_APPENDING_PERFORMANCE, "Improving list appending performance");
		NAMES.put(RefactoringType.REPLACE_PIPELINE_WITH_FUNCTION, "Replace pipeline with a function");
		NAMES.put(RefactoringType.REPLACE_META_WITH_NORMAL_FUNCTION_APPLICATION, "From meta to normal function application");
		NAMES.put(RefactoringType.REMOVE_UNNECESSARY_LENGTH, "Remove unnecessary calls to length/1");
		NAMES.put(RefactoringType.REMOVE_IMPORT, "Remove import attributes");
		NAMES.put(RefactoringType.INTRODUCE_IMPORT, "Introduce import");
		NAMES.put(RefactoringType.ADD_FUNCTION_SPECIFICATION, "Typing parameters and return values");
		NAMES.put(RefactoringType.EQUALITY_GUARD_TO_PATTERN_MATCHING, "Equality guard to pattern matching");
		NAMES.put(RefactoringType.SIMPLIFY_GUARD_SEQUENCE, "Simplifying guard sequences");
		NAMES.put(RefactoringType.ELIMINATE_STRUCT_FIELD_ACCESS, "Struct field access elimination");
		NAMES.put(RefactoringType.SIMPLIFY_NESTED_STRUCT_MATCHING, "Simplifying pattern matching with nested structs");
		NAMES.put(RefactoringType.INTRODUCE_ENUM_MAP, "Introduce Enum.map/2");
		NAMES.put(RefactoringType.MERGE_MATCHES_INTO_LIST_PATTERN, "Merging match expressions into a list pattern");
		NAMES.put(RefactoringType.REMOVE_NESTED_CONDITIONAL_IN_FUNCTION_CALL, "Remove nested conditional statements in function calls");
		NAMES.put(RefactoringType.SIMPLIFY_ECTO_SCHEMA_FIELDS, "Simplifying Ecto schema fields validation");
		NAMES.put(RefactoringType.REMOVE_DEAD_CODE, "Remove dead code");
		NAMES.put(RefactoringType.INTRODUCE_DUPLICATE_DEFINITION, "Introduce a temporary duplicate definition");
		NAMES.put(RefactoringType.INTRODUCE_OVERLOADING, "Introduce overloading");
		NAMES.put(RefactoringType.REUSE_STATIC_STRUCTURE, "Static structure reuse");
		NAMES.put(RefactoringType.WIDEN_DEFINITION_SCOPE, "Widen or narrow definition scope");
		NAMES.put(RefactoringType.CONVERT_CLOSURE, "Closure conversion");
		NAMES.put(RefactoringType.DEFINE_MAP_SUBSET, "Defining a subset of a Map");
		NAMES.put(RefactoringType.MODIFY_MAP_KEYS, "Modifying keys in a Map");
		NAMES.put(RefactoringType.PIPELINE_USING_WITH, "Pipeline using \"with\"");
		NAMES.put(RefactoringType.GROUP_PARAMETERS_IN_TUPLE, "Grouping parameters in tuple");
		NAMES.put(RefactoringType.INLINE_MACRO, "Inline macro");
		NAMES.put(RefactoringType.TUPLE_TO_STRUCT, "From tuple to struct");
		NAMES.put(RefactoringType.GUARDS_TO_CONDITIONALS, "Converts guards to conditionals");
		NAMES.put(RefactoringType.ADD_TYPE_DECLARATION, "Add type declarations and contracts");
		NAMES.put(RefactoringType.INTRODUCE_PROCESS, "Introduce processes");
		NAMES.put(RefactoringType.ADD_TAG_TO_MESSAGES, "Add a tag to messages");
		NAMES.put(RefactoringType.REGISTER_PROCESS, "Register a process");
		NAMES.put(RefactoringType.EXTRACT_BEHAVIOUR, "Behaviour extraction");
		NAMES.put(RefactoringType.INLINE_BEHAVIOUR, "Behaviour inlining");
		//the refactorings of the catalog that are detected with a type shared with the other languages
		NAMES.put(RefactoringType.RENAME_METHOD, "Rename an identifier");
		NAMES.put(RefactoringType.RENAME_VARIABLE, "Rename an identifier");
		NAMES.put(RefactoringType.RENAME_PARAMETER, "Rename an identifier");
		NAMES.put(RefactoringType.RENAME_ATTRIBUTE, "Rename an identifier");
		NAMES.put(RefactoringType.RENAME_CLASS, "Rename an identifier");
		NAMES.put(RefactoringType.MOVE_RENAME_CLASS, "Rename an identifier");
		NAMES.put(RefactoringType.MOVE_OPERATION, "Moving a definition");
		NAMES.put(RefactoringType.MOVE_AND_RENAME_OPERATION, "Moving a definition");
		NAMES.put(RefactoringType.ADD_PARAMETER, "Add or remove a parameter");
		NAMES.put(RefactoringType.REMOVE_PARAMETER, "Add or remove a parameter");
		NAMES.put(RefactoringType.REORDER_PARAMETER, "Reorder parameter");
		NAMES.put(RefactoringType.EXTRACT_OPERATION, "Extract function");
		NAMES.put(RefactoringType.INLINE_OPERATION, "Inline function");
		NAMES.put(RefactoringType.EXTRACT_ATTRIBUTE, "Extract constant");
		NAMES.put(RefactoringType.INLINE_VARIABLE, "Temporary variable elimination");
		NAMES.put(RefactoringType.EXTRACT_VARIABLE, "Extract expressions");
		NAMES.put(RefactoringType.SPLIT_CLASS, "Splitting a large module");
		NAMES.put(RefactoringType.EXTRACT_CLASS, "Splitting a large module");
		NAMES.put(RefactoringType.MOVE_CLASS, "Move file");
		NAMES.put(RefactoringType.MOVE_SOURCE_FOLDER, "Move file");
		NAMES.put(RefactoringType.MERGE_OPERATION, "Merging multiple definitions");
		NAMES.put(RefactoringType.SPLIT_OPERATION, "Splitting a definition");
	}

	private static boolean isElixirFile(String filePath) {
		return filePath != null && (filePath.endsWith(".ex") || filePath.endsWith(".exs"));
	}

	/** the name in the catalog of a refactoring of Elixir code, or empty for another language or a refactoring that is not in the catalog */
	public static Optional<String> nameOf(Refactoring refactoring) {
		String name = NAMES.get(refactoring.getRefactoringType());
		if (name == null) return Optional.empty();
		try {
			for (CodeRange range : refactoring.leftSide()) {
				if (isElixirFile(range.getFilePath())) return Optional.of(name);
			}
			for (CodeRange range : refactoring.rightSide()) {
				if (isElixirFile(range.getFilePath())) return Optional.of(name);
			}
		}
		catch (RuntimeException e) {
			//a refactoring without code ranges
		}
		return Optional.empty();
	}
}
