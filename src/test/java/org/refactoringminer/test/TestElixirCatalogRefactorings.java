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
			RefactoringType.REDUCE_BOOLEAN_EQUALITY_EXPRESSION);

	private static List<Refactoring> detect(String before, String after) throws Exception {
		UMLModel model1 = new UMLModelASTReader(Map.of("lib/example.ex", before), Set.of(""), false).getUmlModel();
		UMLModel model2 = new UMLModelASTReader(Map.of("lib/example.ex", after), Set.of(""), false).getUmlModel();
		return model1.diff(model2).getRefactorings();
	}

	/** the refactoring of the type is detected once, with the fragments in its description, and no other refactoring of the catalog is */
	/** the names of the catalog, as written in it */
	private static final Map<RefactoringType, String> CATALOG_NAMES = Map.of(
			RefactoringType.TRANSFORM_NESTED_IF_INTO_COND, "Transform nested \"if\" statements into a \"cond\"",
			RefactoringType.TRANSFORM_IF_WITH_PATTERN_MATCHING_INTO_CASE, "Transform \"if\" statements using pattern matching into a \"case\"",
			RefactoringType.TRANSFORM_NEGATED_UNLESS_INTO_IF, "Transform \"unless\" with negated conditions into \"if\"",
			RefactoringType.REMOVE_SINGLE_PIPE, "Remove single pipe",
			RefactoringType.REPLACE_FUNCTION_CALL_WITH_RAW_VALUE_IN_PIPELINE_START, "Replace function call with raw value in a pipeline start",
			RefactoringType.REPLACE_ENUM_WITH_STREAM, "Replace \"Enum\" collections with \"Stream\"",
			RefactoringType.DEFAULT_VALUE_FOR_ABSENT_KEY_IN_MAP, "Default value for an absent key in a Map",
			RefactoringType.SIMPLIFY_CHECK_BY_USING_TRUTHNESS, "Simplifying checks by using truthness condition",
			RefactoringType.REDUCE_BOOLEAN_EQUALITY_EXPRESSION, "Reducing a boolean equality expression");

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
}
