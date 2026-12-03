package org.refactoringminer.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import extension.ast.builder.elixir.ElixirASTBuilder;
import extension.ast.node.declaration.LangMethodDeclaration;
import extension.ast.node.declaration.LangTypeDeclaration;
import extension.ast.node.expression.LangAssignment;
import extension.ast.node.metadata.LangAnnotation;
import extension.ast.node.statement.LangImportStatement;
import extension.ast.node.statement.LangReturnStatement;
import extension.ast.node.statement.LangSwitchStatement;
import extension.ast.node.unit.LangCompilationUnit;
import extension.base.LangSupportedEnum;
import extension.base.lang.elixir.ElixirParser;
import gr.uom.java.xmi.Visibility;

public class TestElixirLangAST {

	private static final String ACCOUNTS = """
			defmodule MyApp.Accounts do
			  @moduledoc "Accounts context"
			  alias MyApp.{Repo, User}
			  @timeout 5_000

			  @doc "Gets a user"
			  @spec get_user(integer()) :: User.t()
			  def get_user(id) when is_integer(id) do
			    user = Repo.get(User, id)
			    user
			    |> Repo.preload(:posts)
			    |> format(timeout: @timeout)
			  end

			  defp format(nil, _opts), do: {:error, :not_found}
			  defp format(%User{name: name} = user, opts) do
			    case Keyword.get(opts, :timeout) do
			      nil -> {:ok, user}
			      t when t > 0 ->
			        IO.puts "name: #{name}"
			        {:ok, %{user | name: String.upcase(name)}}
			    end
			  end

			  defmodule Cache do
			    defstruct [:entries, size: 0]
			  end
			end
			""";

	@Test
	public void testParserHasNoErrors() {
		ElixirParser parser = new ElixirParser(ACCOUNTS);
		parser.parseFile();
		assertEquals(List.of(), parser.getErrors());
	}

	@Test
	public void testModulesFunctionsAndAttributes() {
		LangCompilationUnit cu = ElixirASTBuilder.parse(ACCOUNTS);
		assertEquals(LangSupportedEnum.ELIXIR, cu.getLanguage());
		assertEquals(2, cu.getTypes().size());
		LangTypeDeclaration accounts = cu.getTypes().get(0);
		assertEquals("MyApp.Accounts", accounts.getName());
		//the nested module is a module of its own
		assertEquals("MyApp.Accounts.Cache", cu.getTypes().get(1).getName());
		assertEquals(List.of("entries", "size"), cu.getTypes().get(1).getClassLevelAssignments().stream()
				.map(a -> ((extension.ast.node.expression.LangSimpleName) a.getLeftSide()).getIdentifier()).toList());

		//the module attribute is an attribute
		LangAssignment timeout = accounts.getClassLevelAssignments().get(0);
		assertEquals("timeout", ((extension.ast.node.expression.LangSimpleName) timeout.getLeftSide()).getIdentifier());

		//the two clauses of format/2 are one function
		assertEquals(2, accounts.getMethods().size());
		LangMethodDeclaration getUser = accounts.getMethods().get(0);
		assertEquals("get_user", getUser.getName());
		assertEquals(Visibility.PUBLIC, getUser.getVisibility());
		assertEquals("User.t", getUser.getReturnTypeAnnotation());
		assertEquals(1, getUser.getComments().size());
		assertTrue(getUser.getComments().get(0).isDocComment());
		//the last expression is the returned value, and the pipe is a call with the piped value as first argument
		assertInstanceOf(LangReturnStatement.class, getUser.getBody().getStatements().get(1));

		LangMethodDeclaration format = accounts.getMethods().get(1);
		assertEquals("format", format.getName());
		assertEquals(Visibility.PRIVATE, format.getVisibility());
		assertEquals(List.of("user", "opts"), format.getParameters().stream().map(p -> p.getLangSimpleName().getIdentifier()).toList());
		LangSwitchStatement clauses = assertInstanceOf(LangSwitchStatement.class, format.getBody().getStatements().get(0));
		assertEquals(2, clauses.getCases().size());
		assertNotNull(clauses.getCases().get(1).getClauseBody());
	}

	@Test
	public void testImports() {
		LangCompilationUnit cu = ElixirASTBuilder.parse(ACCOUNTS);
		List<String> imports = cu.getImports().stream()
				.flatMap(i -> i.getImports().stream())
				.map(LangImportStatement.LangImportItem::getName)
				.toList();
		assertEquals(List.of("MyApp.Repo", "MyApp.User"), imports);
	}

	@Test
	public void testExUnitTestsAreMethods() {
		String source = """
				defmodule MyApp.AccountsTest do
				  use ExUnit.Case, async: true

				  describe "get_user/1" do
				    test "returns the user", %{user: user} do
				      assert Accounts.get_user(user.id) == user
				    end
				  end
				end
				""";
		LangCompilationUnit cu = ElixirASTBuilder.parse(source);
		LangTypeDeclaration test = cu.getTypes().get(0);
		assertEquals(1, test.getMethods().size());
		assertEquals("test_get_user_1_returns_the_user", test.getMethods().get(0).getName());
	}

	@Test
	public void testExUnitTagsAreAnnotationsOfTheirTests() {
		String source = """
				defmodule MyApp.RepoTest do
				  use ExUnit.Case
				  @moduletag :integration
				  @timeout 1_000

				  describe "insert" do
				    @describetag database: :postgres

				    @tag database: :mssql
				    test "inserts a row" do
				      assert :ok == :ok
				    end

				    test "rejects a duplicate" do
				      assert :error == :error
				    end
				  end
				end
				""";
		LangCompilationUnit cu = ElixirASTBuilder.parse(source);
		LangTypeDeclaration test = cu.getTypes().get(0);
		//@moduletag, @describetag and @tag are not attributes of the module, unlike @timeout
		assertEquals(List.of("timeout"), test.getClassLevelAssignments().stream()
				.map(a -> ((extension.ast.node.expression.LangSimpleName) a.getLeftSide()).getIdentifier()).toList());
		//@tag is an annotation of the test that follows it only
		assertEquals(2, test.getMethods().size());
		assertEquals(1, annotations(test.getMethods().get(0)).size());
		assertEquals("tag", annotations(test.getMethods().get(0)).get(0).getName().getIdentifier());
		assertEquals(0, annotations(test.getMethods().get(1)).size());
	}

	private static List<LangAnnotation> annotations(LangMethodDeclaration method) {
		return method.getChildren().stream().filter(LangAnnotation.class::isInstance).map(LangAnnotation.class::cast).toList();
	}

	/** syntax that failed to parse in the benchmark of the 10 most popular Elixir repositories */
	@Test
	public void testSyntaxFromPopularRepositories() {
		String code = """
				defmodule Syntax do
				  def pinned_struct(type, age), do: match?(%^type{age: ^age}, %User{age: age})
				  def atom_struct, do: %:"Elixir.User"{age: 0}
				  def operator_atoms, do: [:--, :---, :+++, :%]
				  def reserved_field(parameter), do: Enum.filter(parameter, &(&1.in == :query))
				  def node_names(peer), do: %{a@host: peer}

				  def script do
				    ~S\"""
				    -args_file ""!REL_VSN_DIR!\\vm.args\\\"""
				    if %ERRORLEVEL% EQU 0 (
				    \"""
				  end
				end
				""";
		ElixirParser parser = new ElixirParser(code);
		parser.parseFile();
		assertTrue(parser.getErrors().isEmpty(), parser.getErrors().toString());
		LangCompilationUnit unit = ElixirASTBuilder.parse(code);
		LangTypeDeclaration module = unit.getTypes().get(0);
		assertEquals(List.of("pinned_struct", "atom_struct", "operator_atoms", "reserved_field", "node_names", "script"),
				module.getMethods().stream().map(LangMethodDeclaration::getName).toList());
	}
}
