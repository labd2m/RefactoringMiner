package org.refactoringminer.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.refactoringminer.api.ElixirCatalog;
import org.refactoringminer.api.Refactoring;
import org.refactoringminer.api.RefactoringType;

import gr.uom.java.xmi.UMLModel;
import gr.uom.java.xmi.UMLModelASTReader;

/**
 * Refactorings of the catalog of Elixir refactorings (https://github.com/lucasvegi/Elixir-Refactorings),
 * each detected on the example before and after of the catalog, and not detected where the code did not change that way.
 */
public class TestElixirCatalogRefactorings {

	private static final Set<RefactoringType> CATALOG_TYPES = Set.of(
			RefactoringType.TRANSFORM_NESTED_IF_INTO_COND, RefactoringType.TRANSFORM_IF_WITH_PATTERN_MATCHING_INTO_CASE,
			RefactoringType.TRANSFORM_NEGATED_UNLESS_INTO_IF, RefactoringType.REMOVE_SINGLE_PIPE,
			RefactoringType.REPLACE_FUNCTION_CALL_WITH_RAW_VALUE_IN_PIPELINE_START, RefactoringType.REPLACE_ENUM_WITH_STREAM,
			RefactoringType.DEFAULT_VALUE_FOR_ABSENT_KEY_IN_MAP, RefactoringType.SIMPLIFY_CHECK_BY_USING_TRUTHNESS,
			RefactoringType.REDUCE_BOOLEAN_EQUALITY_EXPRESSION, RefactoringType.EXPAND_ALIAS,
			RefactoringType.INTRODUCE_PATTERN_MATCHING_OVER_PARAMETER, RefactoringType.FUNCTION_CLAUSES_TO_CASE_CLAUSES,
			RefactoringType.STRUCT_GUARD_TO_MATCHING, RefactoringType.TURN_ANONYMOUS_INTO_LOCAL_FUNCTION,
			RefactoringType.TRANSFORM_TO_LIST_COMPREHENSION, RefactoringType.NESTED_LIST_FUNCTIONS_TO_COMPREHENSION,
			RefactoringType.SIMPLIFY_LIST_COMPREHENSION, RefactoringType.MOVE_WITH_CLAUSES_WITHOUT_PATTERN_MATCHING,
			RefactoringType.REMOVE_REDUNDANT_LAST_CLAUSE_IN_WITH, RefactoringType.MOVE_EXPRESSION_OUT_OF_CASE, RefactoringType.ELIMINATE_SINGLE_BRANCH,
			RefactoringType.REPLACE_NESTED_CONDITIONAL_IN_CASE_WITH_GUARDS, RefactoringType.TRANSFORM_LIST_APPENDS_AND_SUBTRACTS,
			RefactoringType.IMPROVE_LIST_APPENDING_PERFORMANCE, RefactoringType.REPLACE_PIPELINE_WITH_FUNCTION,
			RefactoringType.REPLACE_META_WITH_NORMAL_FUNCTION_APPLICATION, RefactoringType.REMOVE_UNNECESSARY_LENGTH,
			RefactoringType.REMOVE_IMPORT, RefactoringType.INTRODUCE_IMPORT, RefactoringType.ADD_FUNCTION_SPECIFICATION,
			RefactoringType.EQUALITY_GUARD_TO_PATTERN_MATCHING, RefactoringType.SIMPLIFY_GUARD_SEQUENCE, RefactoringType.ELIMINATE_STRUCT_FIELD_ACCESS,
			RefactoringType.SIMPLIFY_NESTED_STRUCT_MATCHING, RefactoringType.INTRODUCE_ENUM_MAP, RefactoringType.MERGE_MATCHES_INTO_LIST_PATTERN,
			RefactoringType.REMOVE_NESTED_CONDITIONAL_IN_FUNCTION_CALL,
			RefactoringType.SIMPLIFY_ECTO_SCHEMA_FIELDS, RefactoringType.REMOVE_DEAD_CODE, RefactoringType.INTRODUCE_DUPLICATE_DEFINITION, RefactoringType.INTRODUCE_OVERLOADING, RefactoringType.REUSE_STATIC_STRUCTURE, RefactoringType.WIDEN_DEFINITION_SCOPE, RefactoringType.CONVERT_CLOSURE,
			RefactoringType.DEFINE_MAP_SUBSET, RefactoringType.MODIFY_MAP_KEYS, RefactoringType.PIPELINE_USING_WITH, RefactoringType.GROUP_PARAMETERS_IN_TUPLE, RefactoringType.INLINE_MACRO, RefactoringType.TUPLE_TO_STRUCT, RefactoringType.GUARDS_TO_CONDITIONALS, RefactoringType.ADD_TYPE_DECLARATION, RefactoringType.INTRODUCE_PROCESS, RefactoringType.ADD_TAG_TO_MESSAGES, RefactoringType.REGISTER_PROCESS, RefactoringType.EXTRACT_BEHAVIOUR, RefactoringType.INLINE_BEHAVIOUR);

	private static List<Refactoring> detect(String before, String after) throws Exception {
		UMLModel model1 = new UMLModelASTReader(Map.of("lib/example.ex", before), Set.of(""), false).getUmlModel();
		UMLModel model2 = new UMLModelASTReader(Map.of("lib/example.ex", after), Set.of(""), false).getUmlModel();
		return model1.diff(model2).getRefactorings();
	}

	/** the refactoring of the type is detected once, with the fragments in its description, and no other refactoring of the catalog is */
	/** the names of the catalog, as written in it */
	private static final Map<RefactoringType, String> CATALOG_NAMES = Map.ofEntries(
			Map.entry(RefactoringType.TRANSFORM_NESTED_IF_INTO_COND, "Transform nested \"if\" statements into a \"cond\""),
			Map.entry(RefactoringType.TRANSFORM_IF_WITH_PATTERN_MATCHING_INTO_CASE, "Transform \"if\" statements using pattern matching into a \"case\""),
			Map.entry(RefactoringType.TRANSFORM_NEGATED_UNLESS_INTO_IF, "Transform \"unless\" with negated conditions into \"if\""),
			Map.entry(RefactoringType.REMOVE_SINGLE_PIPE, "Remove single pipe"),
			Map.entry(RefactoringType.REPLACE_FUNCTION_CALL_WITH_RAW_VALUE_IN_PIPELINE_START, "Replace function call with raw value in a pipeline start"),
			Map.entry(RefactoringType.REPLACE_ENUM_WITH_STREAM, "Replace \"Enum\" collections with \"Stream\""),
			Map.entry(RefactoringType.DEFAULT_VALUE_FOR_ABSENT_KEY_IN_MAP, "Default value for an absent key in a Map"),
			Map.entry(RefactoringType.SIMPLIFY_CHECK_BY_USING_TRUTHNESS, "Simplifying checks by using truthness condition"),
			Map.entry(RefactoringType.REDUCE_BOOLEAN_EQUALITY_EXPRESSION, "Reducing a boolean equality expression"),
			Map.entry(RefactoringType.EXPAND_ALIAS, "Alias expansion"),
			Map.entry(RefactoringType.INTRODUCE_PATTERN_MATCHING_OVER_PARAMETER, "Introduce pattern matching over a parameter"),
			Map.entry(RefactoringType.FUNCTION_CLAUSES_TO_CASE_CLAUSES, "Function clauses to/from case clauses"),
			Map.entry(RefactoringType.STRUCT_GUARD_TO_MATCHING, "Struct guard to matching"),
			Map.entry(RefactoringType.TURN_ANONYMOUS_INTO_LOCAL_FUNCTION, "Turning anonymous into local functions"),
			Map.entry(RefactoringType.TRANSFORM_TO_LIST_COMPREHENSION, "Transform to list comprehension"),
			Map.entry(RefactoringType.NESTED_LIST_FUNCTIONS_TO_COMPREHENSION, "Nested list functions to comprehension"),
			Map.entry(RefactoringType.SIMPLIFY_LIST_COMPREHENSION, "List comprehension simplifications"),
			Map.entry(RefactoringType.MOVE_WITH_CLAUSES_WITHOUT_PATTERN_MATCHING, "Moving \"with\" clauses without pattern matching"),
			Map.entry(RefactoringType.REMOVE_REDUNDANT_LAST_CLAUSE_IN_WITH, "Remove redundant last clause in \"with\""),
			Map.entry(RefactoringType.MOVE_EXPRESSION_OUT_OF_CASE, "Move expression out of case"),
			Map.entry(RefactoringType.ELIMINATE_SINGLE_BRANCH, "Eliminate single branch"),
			Map.entry(RefactoringType.REPLACE_NESTED_CONDITIONAL_IN_CASE_WITH_GUARDS, "Replace a nested conditional in a \"case\" statement with guards"),
			Map.entry(RefactoringType.TRANSFORM_LIST_APPENDS_AND_SUBTRACTS, "Transforming list appends and subtracts"),
			Map.entry(RefactoringType.IMPROVE_LIST_APPENDING_PERFORMANCE, "Improving list appending performance"),
			Map.entry(RefactoringType.REPLACE_PIPELINE_WITH_FUNCTION, "Replace pipeline with a function"),
			Map.entry(RefactoringType.REPLACE_META_WITH_NORMAL_FUNCTION_APPLICATION, "From meta to normal function application"),
			Map.entry(RefactoringType.REMOVE_UNNECESSARY_LENGTH, "Remove unnecessary calls to length/1"),
			Map.entry(RefactoringType.REMOVE_IMPORT, "Remove import attributes"),
			Map.entry(RefactoringType.INTRODUCE_IMPORT, "Introduce import"),
			Map.entry(RefactoringType.ADD_FUNCTION_SPECIFICATION, "Typing parameters and return values"),
			Map.entry(RefactoringType.EQUALITY_GUARD_TO_PATTERN_MATCHING, "Equality guard to pattern matching"),
			Map.entry(RefactoringType.SIMPLIFY_GUARD_SEQUENCE, "Simplifying guard sequences"),
			Map.entry(RefactoringType.ELIMINATE_STRUCT_FIELD_ACCESS, "Struct field access elimination"),
			Map.entry(RefactoringType.SIMPLIFY_NESTED_STRUCT_MATCHING, "Simplifying pattern matching with nested structs"),
			Map.entry(RefactoringType.INTRODUCE_ENUM_MAP, "Introduce Enum.map/2"),
			Map.entry(RefactoringType.MERGE_MATCHES_INTO_LIST_PATTERN, "Merging match expressions into a list pattern"),
			Map.entry(RefactoringType.REMOVE_NESTED_CONDITIONAL_IN_FUNCTION_CALL, "Remove nested conditional statements in function calls"),
			Map.entry(RefactoringType.SIMPLIFY_ECTO_SCHEMA_FIELDS, "Simplifying Ecto schema fields validation"),
			Map.entry(RefactoringType.REMOVE_DEAD_CODE, "Remove dead code"),
			Map.entry(RefactoringType.INTRODUCE_DUPLICATE_DEFINITION, "Introduce a temporary duplicate definition"),
			Map.entry(RefactoringType.INTRODUCE_OVERLOADING, "Introduce overloading"),
			Map.entry(RefactoringType.REUSE_STATIC_STRUCTURE, "Static structure reuse"),
			Map.entry(RefactoringType.WIDEN_DEFINITION_SCOPE, "Widen or narrow definition scope"),
			Map.entry(RefactoringType.CONVERT_CLOSURE, "Closure conversion"),
			Map.entry(RefactoringType.DEFINE_MAP_SUBSET, "Defining a subset of a Map"),
			Map.entry(RefactoringType.MODIFY_MAP_KEYS, "Modifying keys in a Map"),
			Map.entry(RefactoringType.PIPELINE_USING_WITH, "Pipeline using \"with\""),
			Map.entry(RefactoringType.GROUP_PARAMETERS_IN_TUPLE, "Grouping parameters in tuple"),
			Map.entry(RefactoringType.INLINE_MACRO, "Inline macro"),
			Map.entry(RefactoringType.TUPLE_TO_STRUCT, "From tuple to struct"),
			Map.entry(RefactoringType.GUARDS_TO_CONDITIONALS, "Converts guards to conditionals"),
			Map.entry(RefactoringType.ADD_TYPE_DECLARATION, "Add type declarations and contracts"),
			Map.entry(RefactoringType.INTRODUCE_PROCESS, "Introduce processes"),
			Map.entry(RefactoringType.ADD_TAG_TO_MESSAGES, "Add a tag to messages"),
			Map.entry(RefactoringType.REGISTER_PROCESS, "Register a process"),
			Map.entry(RefactoringType.EXTRACT_BEHAVIOUR, "Behaviour extraction"),
			Map.entry(RefactoringType.INLINE_BEHAVIOUR, "Behaviour inlining"));

	private static void assertOnly(List<Refactoring> refactorings, RefactoringType type, String... fragments) {
		List<Refactoring> catalog = refactorings.stream().filter(r -> CATALOG_TYPES.contains(r.getRefactoringType())).toList();
		assertEquals(1, catalog.size(), "expected one " + type + " in " + refactorings);
		Refactoring refactoring = catalog.get(0);
		assertEquals(type, refactoring.getRefactoringType(), refactorings.toString());
		for (String fragment : fragments) {
			assertTrue(refactoring.toString().contains(fragment), fragment + " not in " + refactoring);
		}
		//the refactoring is shown with its name in the catalog
		assertEquals(Optional.of(CATALOG_NAMES.get(type)), ElixirCatalog.nameOf(refactoring));
		assertTrue(refactoring.toJSON().contains("\"catalogName\": \"" + CATALOG_NAMES.get(type).replace("\"", "\\\"") + "\""), refactoring.toJSON());
	}

	/** the refactorings of the catalog are all of the type, count of them, with the fragments in their descriptions */
	private static void assertAll(List<Refactoring> refactorings, RefactoringType type, int count, String... fragments) {
		List<Refactoring> catalog = refactorings.stream().filter(r -> CATALOG_TYPES.contains(r.getRefactoringType())).toList();
		assertEquals(count, catalog.size(), "expected " + count + " " + type + " in " + refactorings);
		for (Refactoring refactoring : catalog) {
			assertEquals(type, refactoring.getRefactoringType(), refactorings.toString());
			for (String fragment : fragments) {
				assertTrue(refactoring.toString().contains(fragment), fragment + " not in " + refactoring);
			}
			assertEquals(Optional.of(CATALOG_NAMES.get(type)), ElixirCatalog.nameOf(refactoring));
		}
	}

	private static void assertNoCatalogRefactoring(List<Refactoring> refactorings) {
		assertTrue(refactorings.stream().noneMatch(r -> CATALOG_TYPES.contains(r.getRefactoringType())), "unexpected refactoring in " + refactorings);
	}

	@Test
	public void testTransformNestedIfIntoCond() throws Exception {
		String before = """
				defmodule Health do
				  def classify_bmi(weight, height) do
				    {status, bmi} = calculate_bmi(weight, height)

				    if status == :ok do
				      if bmi < 18.5 do
				        "Underweight"
				      else
				        if bmi < 25.0 do
				          "Normal weight"
				        else
				          if bmi < 30.0 do
				            "Overweight"
				          else
				            "Obesity"
				          end
				        end
				      end
				    else
				      "Error in BMI calculation: #{bmi}"
				    end
				  end
				end
				""";
		String after = """
				defmodule Health do
				  def classify_bmi(weight, height) do
				    {status, bmi} = calculate_bmi(weight, height)

				    if status == :ok do
				      cond do
				        bmi < 18.5 -> "Underweight"
				        bmi < 25.0 -> "Normal weight"
				        bmi < 30.0 -> "Overweight"
				        true -> "Obesity"
				      end
				    else
				      "Error in BMI calculation: #{bmi}"
				    end
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.TRANSFORM_NESTED_IF_INTO_COND, "if bmi < 18.5 do", "cond do", "classify_bmi");
	}

	@Test
	public void testTransformIfWithPatternMatchingIntoCase() throws Exception {
		String before = """
				defmodule Reader do
				  def read do
				    if {:ok, contents} = File.read("foo.txt") do
				      do_something(contents)
				    end
				  end
				end
				""";
		String after = """
				defmodule Reader do
				  def read do
				    case File.read("foo.txt") do
				      {:ok, contents} -> do_something(contents)
				      _ -> do_something_else()
				    end
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.TRANSFORM_IF_WITH_PATTERN_MATCHING_INTO_CASE, "case File.read(\"foo.txt\") do");
	}

	@Test
	public void testTransformNegatedUnlessIntoIf() throws Exception {
		String before = """
				defmodule Plan do
				  def run(allowed?) do
				    unless !allowed? do
				      proceed_as_planned()
				    end
				  end
				end
				""";
		String after = """
				defmodule Plan do
				  def run(allowed?) do
				    if allowed? do
				      proceed_as_planned()
				    end
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.TRANSFORM_NEGATED_UNLESS_INTO_IF, "unless !allowed? do", "if allowed? do");
	}

	@Test
	public void testRemoveSinglePipe() throws Exception {
		String before = """
				defmodule Lists do
				  def reversed(list) do
				    list |> Enum.reverse()
				  end
				end
				""";
		String after = """
				defmodule Lists do
				  def reversed(list) do
				    Enum.reverse(list)
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.REMOVE_SINGLE_PIPE, "list |> Enum.reverse()", "Enum.reverse(list)");
	}

	@Test
	public void testReplaceFunctionCallWithRawValueInPipelineStart() throws Exception {
		String before = """
				defmodule Foo do
				  def bar(list) do
				    Enum.map(list, &(&1 * 2))
				    |> Enum.sort
				    |> Enum.at(0)
				  end
				end
				""";
		String after = """
				defmodule Foo do
				  def bar(list) do
				    list
				    |> Enum.map(&(&1 * 2))
				    |> Enum.sort
				    |> Enum.at(0)
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.REPLACE_FUNCTION_CALL_WITH_RAW_VALUE_IN_PIPELINE_START,
				"Enum.map(list, &(&1 * 2)) |> Enum.sort |> Enum.at(0)", "list |> Enum.map(&(&1 * 2))");
	}

	@Test
	public void testReplaceEnumWithStream() throws Exception {
		String before = """
				defmodule Foo do
				  def sum_odd_numbers(list, odd?) do
				    list
				    |> Enum.map(&(&1 * 3))
				    |> Enum.filter(odd?)
				    |> Enum.sum()
				  end
				end
				""";
		String after = """
				defmodule Foo do
				  def sum_odd_numbers(list, odd?) do
				    list
				    |> Stream.map(&(&1 * 3))
				    |> Stream.filter(odd?)
				    |> Enum.sum()
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.REPLACE_ENUM_WITH_STREAM, "|> Enum.map(&(&1 * 3))", "|> Stream.map(&(&1 * 3))");
	}

	@Test
	public void testDefaultValueForAbsentKeyInMap() throws Exception {
		String before = """
				defmodule Prices do
				  def currency(price) do
				    currency =
				      if Map.has_key?(price, "currency") do
				        price["currency"]
				      else
				        "USD"
				      end
				    String.upcase(currency)
				  end
				end
				""";
		String after = """
				defmodule Prices do
				  def currency(price) do
				    currency = Map.get(price, "currency", "USD")
				    String.upcase(currency)
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.DEFAULT_VALUE_FOR_ABSENT_KEY_IN_MAP, "Map.has_key?(price, \"currency\")", "Map.get(price, \"currency\", \"USD\")");
	}

	@Test
	public void testSimplifyCheckByUsingTruthness() throws Exception {
		String before = """
				defmodule Prices do
				  def default(price) do
				    if is_nil(price) do
				      "$100"
				    else
				      price
				    end
				  end
				end
				""";
		String after = """
				defmodule Prices do
				  def default(price) do
				    price || "$100"
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.SIMPLIFY_CHECK_BY_USING_TRUTHNESS, "if is_nil(price) do", "price || \"$100\"");
	}

	@Test
	public void testReduceBooleanEqualityExpression() throws Exception {
		String before = """
				defmodule Roles do
				  def check(user) do
				    if user == "admin" or user == "super_admin" or user == "agent" do
				      do_something()
				    else
				      do_something_else()
				    end
				  end
				end
				""";
		String after = """
				defmodule Roles do
				  def check(user) do
				    if user in ["admin", "super_admin", "agent"] do
				      do_something()
				    else
				      do_something_else()
				    end
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.REDUCE_BOOLEAN_EQUALITY_EXPRESSION, "user == \"admin\" or", "user in [\"admin\", \"super_admin\", \"agent\"]");
	}

	@Test
	public void testExtractConstantAsModuleAttribute() throws Exception {
		String before = """
				defmodule Circle do
				  def area(r) do
				    3.14 * r ** 2
				  end

				  def circumference(r) do
				    2 * 3.14 * r
				  end
				end
				""";
		String after = """
				defmodule Circle do
				  @pi 3.14

				  def area(r) do
				    @pi * r ** 2
				  end

				  def circumference(r) do
				    2 * @pi * r
				  end
				end
				""";
		List<Refactoring> refactorings = detect(before, after);
		Refactoring extract = refactorings.stream().filter(r -> r.getRefactoringType() == RefactoringType.EXTRACT_ATTRIBUTE && r.toString().contains("pi"))
				.findFirst().orElseThrow(() -> new AssertionError("Extract Attribute pi not found in " + refactorings));
		assertEquals(Optional.of("Extract constant"), ElixirCatalog.nameOf(extract));
		assertTrue(extract.toJSON().contains("(Elixir catalog: Extract constant)"), extract.toJSON());
	}

	@Test
	public void testCatalogNamesOfSharedTypes() throws Exception {
		//a type shared with the other languages has the name of the catalog in Elixir code only
		String before = """
				defmodule Example do
				  def foo(value_1, value_2), do: value_1 + value_2
				  def run(a, b), do: foo(a, b) * 2
				end
				""";
		String after = before.replace("foo", "sum");
		Refactoring rename = detect(before, after).stream().filter(r -> r.getRefactoringType() == RefactoringType.RENAME_METHOD).findFirst().orElseThrow();
		assertEquals(Optional.of("Rename an identifier"), ElixirCatalog.nameOf(rename));

		String python = """
				def foo(value_1, value_2):
				    return value_1 + value_2

				def run(a, b):
				    return foo(a, b) * 2
				""";
		UMLModel model1 = new UMLModelASTReader(Map.of("example.py", python), Set.of(""), false).getUmlModel();
		UMLModel model2 = new UMLModelASTReader(Map.of("example.py", python.replace("foo", "sum")), Set.of(""), false).getUmlModel();
		Refactoring pythonRename = model1.diff(model2).getRefactorings().stream().filter(r -> r.getRefactoringType() == RefactoringType.RENAME_METHOD).findFirst().orElseThrow();
		assertEquals(Optional.empty(), ElixirCatalog.nameOf(pythonRename));
		assertTrue(!pythonRename.toJSON().contains("catalogName"), pythonRename.toJSON());
	}

	// ---------------------------------------------------------------- the code did not change that way

	@Test
	public void testUnchangedFormsAreNotRefactorings() throws Exception {
		//both forms are in both versions, only another line changed
		String code = """
				defmodule Mixed do
				  def run(list, user, price) do
				    a = list |> Enum.reverse()
				    b = Enum.reverse(list)
				    c = if is_nil(price), do: "$100", else: price
				    d = price || "$100"
				    e = user == "admin" or user == "agent"
				    f = user in ["admin", "agent"]
				    g = list |> Stream.map(&(&1 * 3)) |> Enum.sum()
				    {a, b, c, d, e, f, g, %VALUE%}
				  end
				end
				""";
		assertNoCatalogRefactoring(detect(code.replace("%VALUE%", "1"), code.replace("%VALUE%", "2")));
	}

	@Test
	public void testChangedCodeIsNotARefactoring() throws Exception {
		//the pipe is gone, but the call has other arguments; the nil check is gone, but the default value changed; Stream without Enum at the end
		String before = """
				defmodule Changed do
				  def run(list, price) do
				    a = list |> Enum.take(3)
				    b = if is_nil(price), do: "$100", else: price
				    c = list |> Enum.map(&(&1 * 3)) |> Enum.to_list()
				    {a, b, c}
				  end
				end
				""";
		String after = """
				defmodule Changed do
				  def run(list, price) do
				    a = Enum.take(list, 5)
				    b = price || "$200"
				    c = list |> Stream.map(&(&1 * 3)) |> Stream.run()
				    {a, b, c}
				  end
				end
				""";
		assertNoCatalogRefactoring(detect(before, after));
	}

	// ---------------------------------------------------------------- batch 2: modules, function clauses, anonymous functions, comprehensions

	@Test
	public void testAliasExpansion() throws Exception {
		String before = """
				defmodule Example do
				  alias Foo.Bar.{Baz, Boom}

				  def run, do: {Baz.new(), Boom.new()}
				end
				""";
		String after = """
				defmodule Example do
				  alias Foo.Bar.Baz
				  alias Foo.Bar.Boom

				  def run, do: {Baz.new(), Boom.new()}
				end
				""";
		assertOnly(detect(before, after), RefactoringType.EXPAND_ALIAS, "alias Foo.Bar.{Baz, Boom}", "alias Foo.Bar.Baz; alias Foo.Bar.Boom", "in class Example");
	}

	@Test
	public void testIntroducePatternMatchingOverParameter() throws Exception {
		String before = """
				defmodule Foo do
				  def fibonacci(n) when is_integer(n) do
				    case n do
				      0 -> 0
				      1 -> 1
				      _ -> fibonacci(n-1) + fibonacci(n-2)
				    end
				  end
				end
				""";
		String after = """
				defmodule Foo do
				  def fibonacci(0), do: 0
				  def fibonacci(1), do: 1
				  def fibonacci(n) when is_integer(n) do
				    fibonacci(n-1) + fibonacci(n-2)
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.INTRODUCE_PATTERN_MATCHING_OVER_PARAMETER, "case n do", "def fibonacci(0), do: 0", "fibonacci");
	}

	@Test
	public void testFunctionClausesToCaseClauses() throws Exception {
		String before = """
				defmodule Foo do
				  def merge_sort([]), do: []
				  def merge_sort([h]), do: [h]

				  def merge_sort(list) do
				    half = length(list) |> div(2)
				    right = merge_sort(Enum.take(list, half))
				    left = merge_sort(Enum.drop(list, half))
				    merge(right, left)
				  end
				end
				""";
		String after = """
				defmodule Foo do
				  def merge_sort(list) do
				    case list do
				      []  -> []
				      [h] -> [h]
				      _   ->  half = length(list) |> div(2)
				              right = merge_sort(Enum.take(list, half))
				              left = merge_sort(Enum.drop(list, half))
				              merge(right, left)
				    end
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.FUNCTION_CLAUSES_TO_CASE_CLAUSES, "def merge_sort([]), do: []", "case list do");
	}

	@Test
	public void testStructGuardToMatching() throws Exception {
		String before = """
				defmodule Order do
				  def discount(struct, value) when is_struct(struct, Order) do
				    %Order{struct | total: struct.total * value}
				  end
				end
				""";
		String after = """
				defmodule Order do
				  def discount(%Order{} = struct, value) do
				    %Order{struct | total: struct.total * value}
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.STRUCT_GUARD_TO_MATCHING, "when is_struct(struct, Order)", "def discount(%Order{} = struct, value)");
	}

	@Test
	public void testTurnAnonymousIntoLocalFunction() throws Exception {
		String before = """
				defmodule Lambda do
				  def foo(list) do
				    Enum.map(list, fn x -> x * 2 end)
				  end

				  def bar(list) do
				    Enum.map_every(list, 3, fn x -> x * 2 end)
				  end
				end
				""";
		String after = """
				defmodule Lambda do
				  def double(y) do
				    y * 2
				  end

				  def foo(list) do
				    Enum.map(list, &double/1)
				  end

				  def bar(list) do
				    Enum.map_every(list, 3, &double/1)
				  end
				end
				""";
		//the lambda is lifted in foo and in bar, and the new function names its parameter differently
		assertAll(detect(before, after), RefactoringType.TURN_ANONYMOUS_INTO_LOCAL_FUNCTION, 2, "fn x -> x * 2 end", "&double/1");
	}

	@Test
	public void testTransformToListComprehension() throws Exception {
		String before = """
				defmodule Numbers do
				  def squares(list), do: Enum.map(list, &(&1 * &1))
				  def evens(list), do: Enum.filter(list, fn n -> rem(n, 2) == 0 end)
				end
				""";
		String after = """
				defmodule Numbers do
				  def squares(list), do: for x <- list, do: x * x
				  def evens(list), do: for x <- list, rem(x, 2) == 0, do: x
				end
				""";
		assertAll(detect(before, after), RefactoringType.TRANSFORM_TO_LIST_COMPREHENSION, 2, "for x <- list");
	}

	@Test
	public void testNestedListFunctionsToComprehension() throws Exception {
		String before = """
				defmodule Numbers do
				  def even_squares(list) do
				    Enum.filter(list, &(rem(&1, 2) == 0)) |> Enum.map(&(&1 * &1))
				  end
				end
				""";
		String after = """
				defmodule Numbers do
				  def even_squares(list) do
				    for x <- list, rem(x, 2) == 0, do: x * x
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.NESTED_LIST_FUNCTIONS_TO_COMPREHENSION,
				"Enum.filter(list, &(rem(&1, 2) == 0)) |> Enum.map(&(&1 * &1))", "for x <- list, rem(x, 2) == 0, do: x * x");
	}

	@Test
	public void testListComprehensionSimplification() throws Exception {
		String before = """
				defmodule Numbers do
				  def squares(list), do: for x <- list, do: x * x
				end
				""";
		String after = """
				defmodule Numbers do
				  def squares(list), do: Enum.map(list, fn y -> y * y end)
				end
				""";
		assertOnly(detect(before, after), RefactoringType.SIMPLIFY_LIST_COMPREHENSION, "for x <- list, do: x * x", "Enum.map(list, fn y -> y * y end)");
	}

	@Test
	public void testBatch2ChangedCodeIsNotARefactoring() throws Exception {
		//one name of the multi alias is not aliased any more; the case and the clauses have other bodies; the guard is gone without a pattern;
		//the lambda is replaced by a capture of a function that was there before; the comprehension computes another value
		String before = """
				defmodule Changed do
				  alias Foo.Bar.{Baz, Boom}

				  def kind(n) do
				    case n do
				      0 -> :zero
				      _ -> :other
				    end
				  end

				  def total(order) when is_struct(order, Order), do: order.total

				  def triple(y), do: y * 3

				  def doubled(list), do: Enum.map(list, fn x -> x * 2 end)

				  def squares(list), do: Enum.map(list, &(&1 * &1))
				end
				""";
		String after = """
				defmodule Changed do
				  alias Foo.Bar.Baz

				  def kind(0), do: :none
				  def kind(_), do: :other

				  def total(order), do: order.total

				  def triple(y), do: y * 3

				  def doubled(list), do: Enum.map(list, &triple/1)

				  def squares(list), do: for x <- list, do: x * x * x
				end
				""";
		assertNoCatalogRefactoring(detect(before, after));
	}

	// ---------------------------------------------------------------- batch 3: with, case, list operators, pipelines, apply, length/1

	@Test
	public void testMoveWithClausesWithoutPatternMatching() throws Exception {
		String before = """
				defmodule Users do
				  def create do
				    with ref = make_ref(),
				         {:ok, user} <- User.create(ref),
				         :ok <- send_email(user),
				         Logger.debug("Created user: #{inspect(user)}") do
				      user
				    end
				  end
				end
				""";
		String after = """
				defmodule Users do
				  def create do
				    ref = make_ref()
				    with {:ok, user} <- User.create(ref),
				         :ok <- send_email(user) do
				      Logger.debug("Created user: #{inspect(user)}")
				      user
				    end
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.MOVE_WITH_CLAUSES_WITHOUT_PATTERN_MATCHING, "with ref = make_ref(),", "with {:ok, user} <- User.create(ref),");
	}

	@Test
	public void testRemoveRedundantLastClauseInWith() throws Exception {
		String before = """
				defmodule Channel do
				  def fetch_upload_config(socket, name) do
				    with {:ok, uploads} <- Map.fetch(socket.assigns, :uploads),
				         {:ok, conf} <- Map.fetch(uploads, name) do
				      {:ok, conf}
				    end
				  end
				end
				""";
		String after = """
				defmodule Channel do
				  def fetch_upload_config(socket, name) do
				    with {:ok, uploads} <- Map.fetch(socket.assigns, :uploads) do
				      Map.fetch(uploads, name)
				    end
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.REMOVE_REDUNDANT_LAST_CLAUSE_IN_WITH, "fetch_upload_config");
	}

	@Test
	public void testMoveExpressionOutOfCase() throws Exception {
		String before = """
				defmodule Foo do
				  def bar(confirm, list) do
				    case confirm do
				      true  ->  value = Enum.at(list, 0)
				                Integer.is_odd(value)
				      false ->  value = Enum.at(list, length(list)-1)
				                Integer.is_odd(value)
				    end
				  end
				end
				""";
		String after = """
				defmodule Foo do
				  def bar(confirm, list) do
				    value = case confirm do
				              true  ->  Enum.at(list, 0)
				              false ->  Enum.at(list, length(list)-1)
				            end
				    Integer.is_odd(value)
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.MOVE_EXPRESSION_OUT_OF_CASE, "Integer.is_odd(value) end", "false -> Enum.at(list, length(list)-1) end");
	}

	@Test
	public void testEliminateSingleBranch() throws Exception {
		String before = """
				defmodule Foo do
				  def qux(value) do
				    case value do
				      {:ok, v1, v2} -> (v1 + v1) * v2
				    end
				  end
				end
				""";
		String after = """
				defmodule Foo do
				  def qux(value) do
				    {:ok, v1, v2} = value
				    (v1 + v1) * v2
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.ELIMINATE_SINGLE_BRANCH, "case value do", "{:ok, v1, v2} = value");
	}

	@Test
	public void testReplaceNestedConditionalInCaseWithGuards() throws Exception {
		String before = """
				defmodule Files do
				  def open(path, modes) do
				    case :file.open(path, modes) do
				      {:ok, device} -> if :strip_bom in modes, do: strip_bom(device), else: device
				      {:error, reason} -> raise(File.Error, reason)
				    end
				  end
				end
				""";
		String after = """
				defmodule Files do
				  def open(path, modes) do
				    strip_bom? = :strip_bom in modes
				    case :file.open(path, modes) do
				      {:ok, device} when strip_bom? -> strip_bom(device)
				      {:ok, device} -> device
				      {:error, reason} -> raise(File.Error, reason)
				    end
				  end
				end
				""";
		List<Refactoring> refactorings = detect(before, after);
		//the condition is also extracted to a variable, as in the example of the catalog
		assertOnly(refactorings, RefactoringType.REPLACE_NESTED_CONDITIONAL_IN_CASE_WITH_GUARDS, "if :strip_bom in modes", "{:ok, device} when strip_bom? -> strip_bom(device)");
	}

	@Test
	public void testTransformListAppendsAndSubtracts() throws Exception {
		String before = """
				defmodule Lists do
				  def joined(a, b), do: Enum.concat(a, b)
				  def without(a, b), do: Enum.reject(a, &(Enum.member?(b, &1)))
				end
				""";
		String after = """
				defmodule Lists do
				  def joined(a, b), do: a ++ b
				  def without(a, b), do: a -- b
				end
				""";
		assertAll(detect(before, after), RefactoringType.TRANSFORM_LIST_APPENDS_AND_SUBTRACTS, 2, "Enum.");
	}

	@Test
	public void testImproveListAppendingPerformance() throws Exception {
		String before = """
				defmodule Lists do
				  def add(list, new_element) do
				    new_list = list ++ [new_element]
				    Enum.count(new_list)
				  end
				end
				""";
		String after = """
				defmodule Lists do
				  def add(list, new_element) do
				    new_list = [new_element] ++ list
				    Enum.count(new_list)
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.IMPROVE_LIST_APPENDING_PERFORMANCE, "list ++ [new_element]", "[new_element] ++ list");
	}

	@Test
	public void testReplacePipelineWithFunction() throws Exception {
		String before = """
				defmodule Numbers do
				  def multiples_of_three(list) do
				    list
				    |> Enum.filter(&(rem(&1, 3) == 0))
				    |> Enum.count()
				  end

				  def names(users), do: users |> Enum.map(& &1.name) |> Enum.join(", ")
				  def stamp, do: DateTime.utc_now() |> DateTime.truncate(:second)
				end
				""";
		String after = """
				defmodule Numbers do
				  def multiples_of_three(list) do
				    Enum.count(list, &(rem(&1, 3) == 0))
				  end

				  def names(users), do: Enum.map_join(users, ", ", & &1.name)
				  def stamp, do: DateTime.utc_now(:second)
				end
				""";
		assertAll(detect(before, after), RefactoringType.REPLACE_PIPELINE_WITH_FUNCTION, 3);
	}

	@Test
	public void testReplaceMetaWithNormalFunctionApplication() throws Exception {
		String before = """
				defmodule Sorter do
				  def sorted, do: apply(Enum, :sort, [[4, 3, 2, 1]])
				end
				""";
		String after = """
				defmodule Sorter do
				  def sorted, do: Enum.sort([4, 3, 2, 1])
				end
				""";
		assertOnly(detect(before, after), RefactoringType.REPLACE_META_WITH_NORMAL_FUNCTION_APPLICATION, "apply(Enum, :sort, [[4, 3, 2, 1]])", "Enum.sort([4, 3, 2, 1])");
	}

	@Test
	public void testRemoveUnnecessaryLength() throws Exception {
		String before = """
				defmodule Bar do
				  def foo(list) when length(list) == 0 do
				    :empty_list
				  end

				  def foo(list) when length(list) != 0 do
				    :non_empty_list
				  end
				end
				""";
		String after = """
				defmodule Bar do
				  def foo([]) do
				    :empty_list
				  end

				  def foo([_|_]) do
				    :non_empty_list
				  end
				end
				""";
		List<Refactoring> refactorings = detect(before, after);
		assertAll(refactorings, RefactoringType.REMOVE_UNNECESSARY_LENGTH, 2, "length(list)");
		//the parameter that no clause names any more is not a renamed parameter
		assertTrue(refactorings.stream().noneMatch(r -> r.getRefactoringType() == RefactoringType.RENAME_PARAMETER), refactorings.toString());
	}

	@Test
	public void testParameterThatNoClauseNamesIsNotRenamed() throws Exception {
		String before = """
				defmodule Kinds do
				  def kind(n) do
				    case n do
				      0 -> :zero
				      _ -> :other
				    end
				  end
				end
				""";
		String after = """
				defmodule Kinds do
				  def kind(0), do: :zero
				  def kind(_), do: :other
				end
				""";
		List<Refactoring> refactorings = detect(before, after);
		assertOnly(refactorings, RefactoringType.INTRODUCE_PATTERN_MATCHING_OVER_PARAMETER);
		assertTrue(refactorings.stream().noneMatch(r -> r.getRefactoringType() == RefactoringType.RENAME_PARAMETER), refactorings.toString());
	}

	@Test
	public void testBatch3ChangedCodeIsNotARefactoring() throws Exception {
		//each form is gone, but the code after does something else
		String before = """
				defmodule Changed do
				  def create do
				    with ref = make_ref(), {:ok, user} <- User.create(ref) do
				      user
				    end
				  end

				  def config(socket, name) do
				    with {:ok, uploads} <- Map.fetch(socket, :uploads),
				         {:ok, conf} <- Map.fetch(uploads, name) do
				      {:ok, conf}
				    end
				  end

				  def odd(confirm, list) do
				    case confirm do
				      true -> value = Enum.at(list, 0)
				              Integer.is_odd(value)
				      false -> value = Enum.at(list, -1)
				               Integer.is_odd(value)
				    end
				  end

				  def qux(value) do
				    case value do
				      {:ok, v1, v2} -> v1 * v2
				    end
				  end

				  def open(result, modes) do
				    case result do
				      {:ok, device} -> if :bom in modes, do: strip(device), else: device
				      {:error, reason} -> raise(File.Error, reason)
				    end
				  end

				  def joined(a, b), do: Enum.concat(a, b)
				  def add(list, x), do: list ++ [x]
				  def count(list), do: list |> Enum.filter(&(&1 > 0)) |> Enum.count()
				  def sorted, do: apply(Enum, :sort, [[2, 1]])
				  def foo(list) when length(list) == 0, do: :empty
				  def foo(list), do: :other
				end
				""";
		String after = """
				defmodule Changed do
				  def create do
				    with {:ok, user} <- User.create(nil) do
				      user
				    end
				  end

				  def config(socket, name) do
				    with {:ok, uploads} <- Map.fetch(socket, :uploads) do
				      Map.fetch(uploads, :default)
				    end
				  end

				  def odd(confirm, list) do
				    value = case confirm do
				              true -> Enum.at(list, 0)
				              false -> Enum.at(list, -1)
				            end
				    Integer.is_even(value)
				  end

				  def qux(value) do
				    {:ok, v1, v2} = value
				    v1 + v2
				  end

				  def open(result, modes) do
				    case result do
				      {:ok, device} when :bom in modes -> device
				      {:ok, device} -> strip(device)
				      {:error, reason} -> raise(File.Error, reason)
				    end
				  end

				  def joined(a, b), do: b ++ a
				  def add(list, x), do: [x, x] ++ list
				  def count(list), do: Enum.count(list, &(&1 < 0))
				  def sorted, do: Enum.reverse([2, 1])
				  def foo([]), do: :none
				  def foo(list), do: :other
				end
				""";
		assertNoCatalogRefactoring(detect(before, after));
	}

	// ---------------------------------------------------------------- batch 4

	private static final String BAR = """
			defmodule Bar do
			  def sum(v1, v2) do
			    v1 + v2
			  end
			end

			""";

	@Test
	public void testRemoveImportAttributes() throws Exception {
		String before = BAR + """
				defmodule Foo do
				  import Bar

				  def qux(value_1, value_2) do
				    sum(value_1, value_2)
				  end
				end
				""";
		String after = BAR + """
				defmodule Foo do
				  def qux(value_1, value_2) do
				    Bar.sum(value_1, value_2)
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.REMOVE_IMPORT, "import Bar", "Bar.sum(value_1, value_2)", "in class Foo");
	}

	@Test
	public void testIntroduceImport() throws Exception {
		String before = BAR + """
				defmodule Foo do
				  def qux(value_1, value_2) do
				    Bar.sum(value_1, value_2)
				  end
				end
				""";
		String after = BAR + """
				defmodule Foo do
				  import Bar

				  def qux(value_1, value_2) do
				    sum(value_1, value_2)
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.INTRODUCE_IMPORT, "Bar.sum(value_1, value_2)", "import Bar", "in class Foo");
	}

	@Test
	public void testTypingParametersAndReturnValues() throws Exception {
		String body = """
				  def solve(a, b, c) do
				    delta = (b*b - 4*a*c)

				    if delta < 0 do
				      {:error, "No real roots"}
				    else
				      x1 = (-b + delta ** 0.5) / (2*a)
				      x2 = (-b - delta ** 0.5) / (2*a)
				      {:ok, {x1, x2}}
				    end
				  end
				end
				""";
		String before = "defmodule Bhaskara do\n" + body;
		String after = "defmodule Bhaskara do\n  @spec solve(number, number, number) :: {atom, String.t() | {number, number}}\n" + body;
		assertOnly(detect(before, after), RefactoringType.ADD_FUNCTION_SPECIFICATION, "def solve(a, b, c) do",
				"@spec solve(number, number, number) :: {atom, String.t() | {number, number}}");
	}

	@Test
	public void testEqualityGuardToPatternMatching() throws Exception {
		String before = """
				defmodule Order do
				  def discount(%Order{total: t, customer: c} = s, value) when t >= 100.0 and c == "Jose" do
				    %Order{s | total: t * value}
				  end
				end
				""";
		String after = """
				defmodule Order do
				  def discount(%Order{total: t, customer: "Jose"} = s, value) when t >= 100.0 do
				    %Order{s | total: t * value}
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.EQUALITY_GUARD_TO_PATTERN_MATCHING, "c == \"Jose\"", "customer: \"Jose\"");
	}

	@Test
	public void testSimplifyingGuardSequences() throws Exception {
		String before = """
				defmodule Foo do
				  def bar(f) when is_float(f) and f == 81.0 do
				    {:float, f}
				  end

				  def bar(l) when is_list(l) and length(l) > 2 do
				    {:list, l}
				  end
				end
				""";
		String after = """
				defmodule Foo do
				  def bar(f) when f === 81.0 do
				    {:float, f}
				  end

				  def bar(l) when length(l) > 2 do
				    {:list, l}
				  end
				end
				""";
		List<Refactoring> refactorings = detect(before, after);
		assertAll(refactorings, RefactoringType.SIMPLIFY_GUARD_SEQUENCE, 2, "def bar(");
		assertTrue(refactorings.stream().anyMatch(r -> r.toString().contains("is_float(f) and f == 81.0") && r.toString().contains("when f === 81.0")), refactorings.toString());
		assertTrue(refactorings.stream().anyMatch(r -> r.toString().contains("is_list(l) and length(l) > 2") && r.toString().contains("when length(l) > 2 do")), refactorings.toString());
	}

	@Test
	public void testStructFieldAccessElimination() throws Exception {
		String before = """
				defmodule Order do
				  def discount(%Order{} = struct, value) when struct.total >= 100.0 do
				    %Order{struct | total: struct.total * value}
				  end
				end
				""";
		String after = """
				defmodule Order do
				  def discount(%Order{total: t} = struct, value) when t >= 100.0 do
				    %Order{struct | total: t * value}
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.ELIMINATE_STRUCT_FIELD_ACCESS, "struct.total >= 100.0", "%Order{total: t} = struct");
	}

	@Test
	public void testSimplifyingPatternMatchingWithNestedStructs() throws Exception {
		String before = """
				defmodule Example do
				  def find_favorite_pet(%Post{comment: %Comment{author: %Author{favorite_pet: pet}}}) do
				    pet
				  end
				end
				""";
		String after = """
				defmodule Example do
				  def find_favorite_pet(%Post{} = post) do
				    post.comment.author.favorite_pet
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.SIMPLIFY_NESTED_STRUCT_MATCHING, "%Author{favorite_pet: pet}", "%Post{} = post");
	}

	@Test
	public void testIntroduceEnumMap() throws Exception {
		String before = """
				defmodule Foo do
				  def bar(list, list_2) do
				    [merge_sort(list), merge_sort(list_2)]
				  end
				end
				""";
		String after = """
				defmodule Foo do
				  def bar(list, list_2) do
				    Enum.map([list, list_2], &merge_sort/1)
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.INTRODUCE_ENUM_MAP, "[merge_sort(list), merge_sort(list_2)]", "Enum.map([list, list_2], &merge_sort/1)");
	}

	@Test
	public void testMergingMatchExpressionsIntoAListPattern() throws Exception {
		String before = """
				defmodule Foo do
				  def bar(list, list_2) do
				    e_1 = merge_sort(list)
				    e_2 = merge_sort(list_2)
				    e_1 ++ e_2
				  end
				end
				""";
		String after = """
				defmodule Foo do
				  def bar(list, list_2) do
				    [e_1, e_2] = [merge_sort(list), merge_sort(list_2)]
				    e_1 ++ e_2
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.MERGE_MATCHES_INTO_LIST_PATTERN, "e_1 = merge_sort(list) e_2 = merge_sort(list_2)",
				"[e_1, e_2] = [merge_sort(list), merge_sort(list_2)]");
	}

	@Test
	public void testRemoveNestedConditionalInFunctionCall() throws Exception {
		String before = """
				defmodule Foo do
				  def qux(list, value, index) do
				    case convert(list, case Enum.at(list, index) do
				                          ^value -> true
				                          _      -> false
				                        end) do
				      {:tuple, _} -> "Something..."
				      {:list, _}  -> "Something else..."
				    end
				  end
				end
				""";
		String after = """
				defmodule Foo do
				  def qux(list, value, index) do
				    case convert(list, Enum.at(list, index) === value) do
				      {:tuple, _} -> "Something..."
				      {:list, _}  -> "Something else..."
				    end
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.REMOVE_NESTED_CONDITIONAL_IN_FUNCTION_CALL, "case Enum.at(list, index) do",
				"convert(list, Enum.at(list, index) === value)");
	}

	static final String BATCH4_BEFORE = """
			defmodule Bar do
			  def sum(v1, v2), do: v1 + v2
			end

			defmodule Baz do
			  def sum(v1, v2), do: v1 - v2
			end

			defmodule Changed do
			  import Bar

			  @spec solve(number) :: number
			  def solve(a), do: a * 2

			  def qux(a, b), do: sum(a, b)
			  def qux2(a, b), do: Baz.sum(a, b)

			  def discount(%Order{total: t, customer: c} = s) when t >= 100.0 and c == "Jose", do: t
			  def bar(f) when is_float(f) and f == 81.0, do: f
			  def total(%Order{} = struct) when struct.total >= 100.0, do: struct.total
			  def pet(%Post{comment: %Comment{author: %Author{favorite_pet: pet}}}), do: pet
			  def sort(list, list_2), do: [merge_sort(list), merge_sort(list_2)]

			  def pair(list, list_2) do
			    e_1 = merge_sort(list)
			    e_2 = merge_sort(list_2)
			    e_1 ++ e_2
			  end

			  def at(list, value, index) do
			    convert(list, case Enum.at(list, index) do
			                    ^value -> true
			                    _ -> false
			                  end)
			  end
			end
			""";

	/** each form is gone, but the code after does something else */
	static final String BATCH4_CHANGED = """
			defmodule Bar do
			  def sum(v1, v2), do: v1 + v2
			end

			defmodule Baz do
			  def sum(v1, v2), do: v1 - v2
			end

			defmodule Changed do
			  import Baz

			  @spec solve(integer) :: integer
			  def solve(a), do: a * 2

			  def qux(a, b), do: Baz.sum(a, b)
			  def qux2(a, b), do: Bar.add(a, b)

			  def discount(%Order{total: t, customer: "Maria"} = s) when t >= 100.0, do: t
			  def bar(f) when f === 82.0, do: f
			  def total(%Order{total: t} = struct) when t > 50.0, do: t
			  def pet(%Post{} = post), do: post.comment.author.name
			  def sort(list, list_2), do: Enum.map([list, list_2], &quick_sort/1)

			  def pair(list, list_2) do
			    [e_1, e_2] = [merge_sort(list_2), merge_sort(list)]
			    e_1 ++ e_2
			  end

			  def at(list, value, index) do
			    convert(list, Enum.at(list, index) !== value)
			  end
			end
			""";

	@Test
	public void testBatch4ChangedCodeIsNotARefactoring() throws Exception {
		assertNoCatalogRefactoring(detect(BATCH4_BEFORE, BATCH4_CHANGED));
	}

	// ---------------------------------------------------------------- batch 5

	@Test
	public void testSimplifyingEctoSchemaFieldsValidation() throws Exception {
		String before = """
				defmodule Example do
				  def changeset(attrs) do
				    # Manual listing of schema fields
				    schema_fields = [:carrier_time, :carrier_date, :carrier_name, :carrier_number, :carrier_terminal, :carrier_type]

				    %__MODULE__{}
				    |> cast(attrs, schema_fields)
				    |> validate_required(schema_fields, message: "Missing Field")
				  end
				end
				""";
		String after = """
				defmodule Example do
				  def changeset(attrs) do
				    schema_fields = __schema__(:fields)

				    %__MODULE__{}
				    |> cast(attrs, schema_fields)
				    |> validate_required(schema_fields, message: "Missing Field")
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.SIMPLIFY_ECTO_SCHEMA_FIELDS, "[:carrier_time, :carrier_date", "__schema__(:fields)");
	}

	@Test
	public void testRemoveDeadCode() throws Exception {
		String before = """
				defmodule Foo do
				  def bar(v1, v2) do
				    v1 = v1 ** 2
				    v2 = v2 + 5
				    dead_code = v2 / 2
				    {:ok, v1 ** v2}
				  end
				end
				""";
		String after = """
				defmodule Foo do
				  def bar(v1, v2) do
				    v1 = v1 ** 2
				    v2 = v2 + 5
				    {:ok, v1 ** v2}
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.REMOVE_DEAD_CODE, "dead_code = v2 / 2");
	}

	@Test
	public void testIntroduceATemporaryDuplicateDefinition() throws Exception {
		String before = """
				defmodule Foo do
				  def bar(v1, v2) do
				    v3 = v1 ** v2
				    {:ok, v3}
				  end
				end
				""";
		String after = """
				defmodule Foo do
				  def bar(v1, v2) do
				    v3 = v1 ** v2
				    v3_duplication = v1 ** v2
				    {:ok, v3}
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.INTRODUCE_DUPLICATE_DEFINITION, "v3_duplication = v1 ** v2");
	}

	@Test
	public void testIntroduceOverloading() throws Exception {
		String before = """
				defmodule Order do
				  defstruct [date: nil, total: nil]

				  def discount(%Order{total: t} = s) when t >= 100.0 do
				    %Order{s | total: t * 0.7}
				  end
				end
				""";
		String after = """
				defmodule Order do
				  defstruct [date: nil, total: nil]

				  def discount(%Order{date: d, total: t} = s) when d.day == 25 and d.month == 12 do
				    %Order{s | total: t * 0.1}
				  end

				  def discount(%Order{total: t} = s) when t >= 100.0 do
				    %Order{s | total: t * 0.7}
				  end

				  def discount(%Order{total: t} = s, value) do
				    %Order{s| total: t * value}
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.INTRODUCE_OVERLOADING, "def discount(%Order{total: t} = s) when t >= 100.0",
				"def discount(%Order{total: t} = s, value)");
	}

	@Test
	public void testStaticStructureReuse() throws Exception {
		String before = """
				defmodule Order do
				  def check({paid, [:car, :house, i]}) do
				    case paid do
				      true -> [:car, :house, i]
				      false -> {paid, [:car, :house, i]}
				    end
				  end
				end
				""";
		String after = """
				defmodule Order do
				  def check({paid, [:car, :house, _i] = list} = tuple) do
				    case paid do
				      true -> list    # <= reuse!
				      false -> tuple  # <= reuse!
				    end
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.REUSE_STATIC_STRUCTURE, "def check({paid, [:car, :house, i]})", "= list} = tuple");
	}

	@Test
	public void testWidenDefinitionScope() throws Exception {
		String before = """
				defmodule Foo do
				  def bar(v1, v2, v3) do
				    my_div = fn
				      (_, 0) -> {:error, "invalid!"}
				      (x, y) -> {:ok, x/y}
				    end

				    case my_div.(v1, v2) do
				      {:error, msg} -> msg
				      {:ok, value} -> value * v3
				    end
				  end
				end
				""";
		String after = """
				defmodule Foo do
				  def bar(v1, v2, v3) do
				    case my_div(v1, v2) do
				      {:error, msg} -> msg
				      {:ok, value} -> value * v3
				    end
				  end

				  def my_div(_, 0), do: {:error, "invalid!"}
				  def my_div(x, y), do: {:ok, x/y}
				end
				""";
		assertOnly(detect(before, after), RefactoringType.WIDEN_DEFINITION_SCOPE, "my_div = fn", "case my_div(v1, v2) do");
	}

	@Test
	public void testClosureConversion() throws Exception {
		String before = """
				defmodule Foo do
				  def generate_sum(x) do
				    fn y -> x + y end
				  end
				end
				""";
		String after = """
				defmodule Foo do
				  def generate_sum(_x) do
				    fn x, y -> x + y end
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.CONVERT_CLOSURE, "fn y -> x + y end", "fn x, y -> x + y end");
	}

	static final String BATCH5_BEFORE = """
			defmodule Changed do
			  def changeset(attrs) do
			    schema_fields = [:name, :email]
			    cast(attrs, schema_fields)
			  end

			  def dead(v1, v2) do
			    v2 = v2 + 5
			    dead_code = v2 / 2
			    {:ok, v1 ** v2}
			  end

			  def duplicate(v1, v2) do
			    v3 = v1 ** v2
			    {:ok, v3}
			  end

			  def discount(t), do: t * 0.7

			  def check({paid, [:car, :house, i]}) do
			    if paid, do: [:car, :house, i], else: paid
			  end

			  def divide(v1, v2) do
			    my_div = fn x, y -> x / y end
			    my_div.(v1, v2) * 2
			  end

			  def generate_sum(x) do
			    fn y -> x + y end
			  end
			end
			""";

	/** each form is gone, but the code after does something else */
	static final String BATCH5_CHANGED = """
			defmodule Changed do
			  def changeset(attrs) do
			    schema_fields = __schema__(:fields) -- [:id]
			    cast(attrs, schema_fields)
			  end

			  def dead(v1, v2) do
			    v2 = v2 + 6
			    {:ok, v1 ** v2}
			  end

			  def duplicate(v1, v2) do
			    v3 = v1 ** v2
			    v3_duplication = v1 * v2
			    {:ok, v3}
			  end

			  def discount(t), do: t * 0.7
			  def discount_all(t, value), do: t * value

			  def check({paid, [:car, :house, _i] = list} = tuple) do
			    if paid, do: [:car, :house, :boat], else: paid
			  end

			  def divide(v1, v2) do
			    Calc.my_div(v1, v2) * 2
			  end

			  def generate_sum(_x) do
			    fn x, y -> x * y end
			  end
			end
			""";

	@Test
	public void testBatch5ChangedCodeIsNotARefactoring() throws Exception {
		assertNoCatalogRefactoring(detect(BATCH5_BEFORE, BATCH5_CHANGED));
	}

	// ---------------------------------------------------------------- batch 6

	@Test
	public void testDefiningASubsetOfAMap() throws Exception {
		String before = """
				defmodule Example do
				  def location(pickup) do
				    longitude = pickup["longitude"]
				    latitude = pickup["latitude"]
				    %{
				      "longitude" => longitude,
				      "latitude" => latitude
				    }
				  end
				end
				""";
		String after = """
				defmodule Example do
				  def location(pickup) do
				    Map.take(pickup, ["latitude", "longitude"])
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.DEFINE_MAP_SUBSET, "\"longitude\" => longitude", "Map.take(pickup, [\"latitude\", \"longitude\"])");
	}

	@Test
	public void testModifyingKeysInAMap() throws Exception {
		String before = """
				defmodule Example do
				  def rename(pickup) do
				    latitude = Map.get(pickup, "latitude")
				    pickup = Map.put(pickup, "lat", latitude)
				    Map.delete(pickup, "latitude")
				  end
				end
				""";
		String after = """
				defmodule Example do
				  def rename(pickup) do
				    Map.new(pickup, fn
				      {"latitude", lat} -> {"lat", lat}
				      {key, value} -> {key, value}
				    end)
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.MODIFY_MAP_KEYS, "Map.put(pickup, \"lat\", latitude)", "{\"latitude\", lat} -> {\"lat\", lat}");
	}

	@Test
	public void testPipelineUsingWith() throws Exception {
		String before = """
				defmodule Example do
				  defp update_game_state(%{status: :started} = state, index, user_id) do
				    {move, _} = valid_move(state, index)
				    if move == :ok do
				      players_turn(state, user_id)
				      |> case do
				        {:ok, marker} -> play_turn(state, index, marker)
				        other         -> other
				      end
				    else
				      {:error, :invalid_move}
				    end
				  end
				end
				""";
		String after = """
				defmodule Example do
				  defp update_game_state(%{status: :started} = state, index, user_id) do
				    with {:ok, _}         <- valid_move(state, index),
				         {:ok, marker}    <- players_turn(state, user_id),
				         {:ok, new_state} <- play_turn(state, index, marker) do
				      {:ok, new_state}
				    else
				      (other -> other)
				    end
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.PIPELINE_USING_WITH, "defp update_game_state(", "with {:ok, _}");
	}

	@Test
	public void testGroupingParametersInTuple() throws Exception {
		String before = """
				defmodule Foo do
				  def rand(first, last) do
				    Enum.random(first..last)
				  end
				end
				""";
		String after = """
				defmodule Foo do
				  def rand({first, last} = group) do
				    Enum.random(first..last)
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.GROUP_PARAMETERS_IN_TUPLE, "def rand(first, last)", "def rand({first, last} = group)");
	}

	private static final String MY_MACRO = """
			defmodule MyMacro do
			  defmacro sum_macro(v1, v2) do
			    quote do
			      unquote(v1) + unquote(v2)
			    end
			  end
			end

			""";

	@Test
	public void testInlineMacro() throws Exception {
		String before = MY_MACRO + """
				defmodule Foo do
				  def bar(v1, v2) do
				    require MyMacro
				    MyMacro.sum_macro(v1, v2)
				  end
				end
				""";
		String after = """
				defmodule Foo do
				  def bar(v1, v2) do
				    v1 + v2
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.INLINE_MACRO, "MyMacro.sum_macro(v1, v2)", "v1 + v2");
	}

	@Test
	public void testFromTupleToStruct() throws Exception {
		String before = """
				defmodule Order do
				  def discount(tuple, value) do
				    put_elem(tuple, 2, elem(tuple, 2) * value)
				  end
				end
				""";
		String after = """
				defmodule Order do
				  defstruct [id: nil, customer: nil, date: nil, total: nil]

				  def discount(order, value) do
				    %Order{order | total: order.total * value}
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.TUPLE_TO_STRUCT, "put_elem(tuple, 2, elem(tuple, 2) * value)", "%Order{order | total: order.total * value}");
	}

	@Test
	public void testConvertsGuardsToConditionals() throws Exception {
		String before = """
				defmodule Foo do
				  def bar(f) when f === 81.0 do
				    {:float, f}
				  end

				  def bar(l) when length(l) > 2 do
				    {:list, l}
				  end
				end
				""";
		String after = """
				defmodule Foo do
				  def bar(v) do
				    try do
				      cond do
				        v === 81.0 -> {:float, v}
				        length(v) > 2 -> {:list, v}
				        true -> raise FunctionClauseError
				      end
				    rescue
				      _e in ArgumentError -> raise FunctionClauseError
				    end
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.GUARDS_TO_CONDITIONALS, "def bar(f) when f === 81.0", "cond do");
	}

	@Test
	public void testAddTypeDeclarationsAndContracts() throws Exception {
		String before = """
				defmodule Foo do
				  @spec set_background({integer, integer, integer}) :: atom
				  def set_background(rgb) do
				    :ok
				  end
				end
				""";
		String after = """
				defmodule Foo do
				  @typedoc \"""
				    A tuple with three integer elements between 0..255
				  \"""
				  @type color :: {red :: integer, green :: integer, blue :: integer}
				  @spec set_background(color) :: atom
				  def set_background(rgb) do
				    :ok
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.ADD_TYPE_DECLARATION, "@spec set_background({integer, integer, integer}) :: atom",
				"@type color :: {red :: integer, green :: integer, blue :: integer}", "in class Foo");
	}

	@Test
	public void testIntroduceProcesses() throws Exception {
		String before = """
				defmodule Todo.Database do
				  use GenServer

				  def handle_cast({:store, key, data}, state) do
				    key
				    |> file_name()
				    |> File.write!(:erlang.term_to_binary(data))

				    {:noreply, state}
				  end
				end
				""";
		String after = """
				defmodule Todo.Database do
				  use GenServer

				  def handle_cast({:store, key, data}, state) do
				    Task.start(fn ->
				      key
				      |> file_name()
				      |> File.write!(:erlang.term_to_binary(data))
				    end)

				    {:noreply, state}
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.INTRODUCE_PROCESS, "File.write!(:erlang.term_to_binary(data))", "Task.start(fn ->");
	}

	@Test
	public void testAddATagToMessages() throws Exception {
		String before = """
				defmodule Sender do
				  def send_msg(pid_receiver, msg) do
				    send(pid_receiver, msg)
				  end
				end
				""";
		String after = """
				defmodule Sender do
				  def send_msg(pid_receiver, msg, tag \\\\ :msg) do
				    send(pid_receiver, {tag, msg})
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.ADD_TAG_TO_MESSAGES, "send(pid_receiver, msg)", "send(pid_receiver, {tag, msg})");
	}

	@Test
	public void testRegisterAProcess() throws Exception {
		String before = """
				defmodule Example do
				  def example do
				    pid = Receiver.create()
				    Sender.send_msg(pid, "Hello World!")
				  end
				end
				""";
		String after = """
				defmodule Example do
				  def example do
				    pid = Receiver.create()
				    Process.register(pid, :receiver)
				    Sender.send_msg(:receiver, "Hello World!")
				  end
				end
				""";
		assertOnly(detect(before, after), RefactoringType.REGISTER_PROCESS, "Process.register(pid, :receiver)");
	}

	private static final String FOO_IMPLEMENTED = """
			defmodule Foo do
			  def math_operation(a, b) when is_number(a) and is_number(b) do
			    {:ok, a + b}
			  end
			  def math_operation(_, _), do: {:error, "args not numeric"}

			  def print_result(a, b) do
			    {_, r} = math_operation(a, b)
			    IO.puts("Operation result: #{r}")
			  end
			end
			""";

	private static final String FOO_BEHAVIOUR = """
			defmodule Foo do
			  @callback math_operation(a :: any(), b :: any()) :: {atom(), any()}

			  def print_result(a, b) do
			    {_, r} = Sum.math_operation(a, b)
			    IO.puts("Operation result: #{r}")
			  end
			end

			defmodule Sum do
			  @behaviour Foo

			  @impl Foo
			  def math_operation(a, b) when is_number(a) and is_number(b) do
			    {:ok, a + b}
			  end
			  def math_operation(_, _), do: {:error, "args not numeric"}
			end
			""";

	@Test
	public void testBehaviourExtraction() throws Exception {
		assertOnly(detect(FOO_IMPLEMENTED, FOO_BEHAVIOUR), RefactoringType.EXTRACT_BEHAVIOUR, "def math_operation(a, b) when is_number(a) and is_number(b)",
				"@callback math_operation(a :: any(), b :: any()) :: {atom(), any()}", "from class Sum");
	}

	@Test
	public void testBehaviourInlining() throws Exception {
		assertOnly(detect(FOO_BEHAVIOUR, FOO_IMPLEMENTED), RefactoringType.INLINE_BEHAVIOUR, "@callback math_operation(a :: any(), b :: any()) :: {atom(), any()}",
				//an inlining is described in the function before, like Inline Method
				"def math_operation(a, b) when is_number(a) and is_number(b)", "from class Sum");
	}

	static final String BATCH6_BEFORE = MY_MACRO + """
			defmodule Changed do
			  def location(pickup, other) do
			    %{"longitude" => pickup["longitude"], "latitude" => other["latitude"]}
			  end

			  def rename(pickup) do
			    latitude = Map.get(pickup, "latitude")
			    pickup = Map.put(pickup, "lat", latitude)
			    Map.delete(pickup, "latitude")
			  end

			  def update(state, index) do
			    {move, _} = valid_move(state, index)
			    if move == :ok do
			      play_turn(state, index)
			    else
			      {:error, :invalid_move}
			    end
			  end

			  def rand(first, last), do: Enum.random(first..last)

			  def bar(v1, v2) do
			    require MyMacro
			    MyMacro.sum_macro(v1, v2)
			  end

			  def discount(tuple, value), do: put_elem(tuple, 2, elem(tuple, 2) * value)

			  def kind(f) when f === 81.0, do: {:float, f}
			  def kind(l) when length(l) > 2, do: {:list, l}

			  @spec set_background({integer, integer, integer}) :: atom
			  def set_background(rgb), do: :ok

			  def handle_cast({:store, key, data}, state) do
			    File.write!(key, data)
			    {:noreply, state}
			  end

			  def send_msg(pid_receiver, msg), do: send(pid_receiver, msg)

			  def example do
			    pid = Receiver.create()
			    Sender.send_msg(pid, "Hello World!")
			  end
			end

			defmodule Operations do
			  def math_operation(a, b), do: a + b
			end
			""";

	/** each form is gone, but the code after does something else */
	static final String BATCH6_CHANGED = MY_MACRO + """
			defmodule Changed do
			  def location(pickup, other) do
			    Map.take(pickup, ["latitude", "longitude"])
			  end

			  def rename(pickup) do
			    Map.new(pickup, fn
			      {"latitude", lat} -> {"lng", lat}
			      {key, value} -> {key, value}
			    end)
			  end

			  def update(state, index) do
			    with {:ok, _} <- valid_move(state, index),
			         {:ok, new_state} <- play_again(state, index) do
			      {:ok, new_state}
			    end
			  end

			  def rand({first, last} = group), do: Enum.random(last..first)

			  def bar(v1, v2) do
			    v1 - v2
			  end

			  defstruct [id: nil, total: nil]
			  def discount(order, value), do: %Changed{order | total: order.total + value}

			  def kind(v) do
			    cond do
			      v === 81.0 -> {:float, v}
			      length(v) > 3 -> {:list, v}
			      true -> raise FunctionClauseError
			    end
			  end

			  @type color :: {red :: integer, green :: integer, blue :: integer}
			  @spec set_background({integer, integer}) :: atom
			  def set_background(rgb), do: :ok

			  def handle_cast({:store, key, data}, state) do
			    Task.start(fn -> File.write!(key, :erlang.term_to_binary(data)) end)
			    {:noreply, state}
			  end

			  def send_msg(pid_receiver, msg, tag \\\\ :msg), do: send(pid_receiver, {tag, [msg]})

			  def example do
			    pid = Receiver.create()
			    Process.register(pid, :receiver)
			    Sender.send_msg(:other, "Hello World!")
			  end
			end

			defmodule Operations do
			end

			defmodule Sum do
			  @behaviour Operations

			  def math_operation(a, b), do: a + b
			end
			""";

	@Test
	public void testBatch6ChangedCodeIsNotARefactoring() throws Exception {
		assertNoCatalogRefactoring(detect(BATCH6_BEFORE, BATCH6_CHANGED));
	}

	// ---------------------------------------------------------------- false positives found on real repositories

	/** from elixir-lang/elixir a934f2c: the arity of the new clause was already defined by the default argument */
	@Test
	public void testClauseForADefaultArgumentIsNotAnOverloading() throws Exception {
		String before = """
				defmodule IO.ANSI do
				  def cursor_right(columns \\\\ 1) when is_integer(columns) and columns >= 1, do: "\\e[#{columns}C"
				end
				""";
		String after = """
				defmodule IO.ANSI do
				  def cursor_right(), do: "\\e[1C"
				  def cursor_right(columns) when is_integer(columns) and columns >= 1, do: "\\e[#{columns}C"
				end
				""";
		assertNoCatalogRefactoring(detect(before, after));
	}

	/** from plausible/analytics a0ca451: a match with _ is for the side effects of its value */
	@Test
	public void testMatchWithUnderscoreIsNotADuplicateDefinition() throws Exception {
		String before = """
				defmodule FormTest do
				  def check(lv) do
				    html = render(lv)
				    assert html =~ "Custom properties"
				    submit(lv)
				  end
				end
				""";
		String after = """
				defmodule FormTest do
				  def check(lv) do
				    html = render(lv)
				    assert html =~ "Custom properties"
				    _ = render(lv)
				    submit(lv)
				  end
				end
				""";
		assertNoCatalogRefactoring(detect(before, after));
	}
}
