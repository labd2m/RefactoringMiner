package org.refactoringminer.test;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.refactoringminer.api.Refactoring;
import org.refactoringminer.api.RefactoringType;

import gr.uom.java.xmi.UMLModel;
import gr.uom.java.xmi.UMLModelASTReader;

/**
 * Refactorings detected between two versions of Elixir files.
 */
public class TestElixirRefactorings {

	private static List<Refactoring> detect(Map<String, String> before, Map<String, String> after) throws Exception {
		UMLModel model1 = new UMLModelASTReader(before, Set.of(""), false).getUmlModel();
		UMLModel model2 = new UMLModelASTReader(after, Set.of(""), false).getUmlModel();
		List<Refactoring> refactorings = model1.diff(model2).getRefactorings();
		refactorings.forEach(r -> System.out.println(r));
		return refactorings;
	}

	private static void assertDetected(List<Refactoring> refactorings, RefactoringType type, String... fragments) {
		boolean found = refactorings.stream().anyMatch(r -> r.getRefactoringType() == type &&
				List.of(fragments).stream().allMatch(f -> r.toString().contains(f)));
		assertTrue(found, type + " " + List.of(fragments) + " not found in " + refactorings);
	}

	@Test
	public void testRenameFunction() throws Exception {
		String before = """
				defmodule MyApp.Accounts do
				  alias MyApp.{Repo, User}

				  def list_active_users do
				    User
				    |> Repo.all()
				    |> Enum.filter(&active?/1)
				  end

				  defp active?(user), do: user.active and not user.banned
				end
				""";
		String after = """
				defmodule MyApp.Accounts do
				  alias MyApp.{Repo, User}

				  def list_active_users do
				    User
				    |> Repo.all()
				    |> Enum.filter(&enabled?/1)
				  end

				  defp enabled?(user), do: user.active and not user.banned
				end
				""";
		List<Refactoring> refactorings = detect(Map.of("lib/my_app/accounts.ex", before), Map.of("lib/my_app/accounts.ex", after));
		assertDetected(refactorings, RefactoringType.RENAME_METHOD, "active?", "enabled?");
	}

	@Test
	public void testExtractFunction() throws Exception {
		String before = """
				defmodule MyApp.Orders do
				  def total(order) do
				    subtotal = Enum.reduce(order.items, 0, fn item, acc -> acc + item.price * item.quantity end)
				    discount = if order.coupon, do: subtotal * order.coupon.rate, else: 0
				    taxes = (subtotal - discount) * 0.2
				    subtotal - discount + taxes
				  end
				end
				""";
		String after = """
				defmodule MyApp.Orders do
				  def total(order) do
				    subtotal = subtotal(order)
				    discount = if order.coupon, do: subtotal * order.coupon.rate, else: 0
				    taxes = (subtotal - discount) * 0.2
				    subtotal - discount + taxes
				  end

				  defp subtotal(order) do
				    Enum.reduce(order.items, 0, fn item, acc -> acc + item.price * item.quantity end)
				  end
				end
				""";
		List<Refactoring> refactorings = detect(Map.of("lib/my_app/orders.ex", before), Map.of("lib/my_app/orders.ex", after));
		assertDetected(refactorings, RefactoringType.EXTRACT_OPERATION, "subtotal", "total");
	}

	@Test
	public void testMoveFunctionToAnotherModule() throws Exception {
		String accounts = """
				defmodule MyApp.Accounts do
				  def create_user(attrs) do
				    attrs
				    |> normalize_email()
				    |> MyApp.Repo.insert()
				  end

				  def normalize_email(%{email: email} = attrs) do
				    email = email |> String.trim() |> String.downcase()
				    Map.put(attrs, :email, email)
				  end
				end
				""";
		String helpers = """
				defmodule MyApp.Helpers do
				  def blank?(value), do: value in [nil, ""]
				end
				""";
		String accountsAfter = """
				defmodule MyApp.Accounts do
				  alias MyApp.Helpers

				  def create_user(attrs) do
				    attrs
				    |> Helpers.normalize_email()
				    |> MyApp.Repo.insert()
				  end
				end
				""";
		String helpersAfter = """
				defmodule MyApp.Helpers do
				  def blank?(value), do: value in [nil, ""]

				  def normalize_email(%{email: email} = attrs) do
				    email = email |> String.trim() |> String.downcase()
				    Map.put(attrs, :email, email)
				  end
				end
				""";
		List<Refactoring> refactorings = detect(
				Map.of("lib/my_app/accounts.ex", accounts, "lib/my_app/helpers.ex", helpers),
				Map.of("lib/my_app/accounts.ex", accountsAfter, "lib/my_app/helpers.ex", helpersAfter));
		assertDetected(refactorings, RefactoringType.MOVE_OPERATION, "normalize_email", "MyApp.Accounts", "MyApp.Helpers");
	}

	@Test
	public void testRenameModule() throws Exception {
		String before = """
				defmodule MyApp.UserService do
				  def find(id), do: MyApp.Repo.get(MyApp.User, id)
				  def all, do: MyApp.Repo.all(MyApp.User)
				end
				""";
		String after = """
				defmodule MyApp.Users do
				  def find(id), do: MyApp.Repo.get(MyApp.User, id)
				  def all, do: MyApp.Repo.all(MyApp.User)
				end
				""";
		List<Refactoring> refactorings = detect(Map.of("lib/my_app/user_service.ex", before), Map.of("lib/my_app/users.ex", after));
		assertDetected(refactorings, RefactoringType.RENAME_CLASS, "MyApp.UserService", "MyApp.Users");
	}

	@Test
	public void testRenameVariableAndParameter() throws Exception {
		String before = """
				defmodule MyApp.Prices do
				  def apply_discount(p, pct) do
				    d = p * pct / 100
				    p - d
				  end
				end
				""";
		String after = """
				defmodule MyApp.Prices do
				  def apply_discount(price, pct) do
				    discount = price * pct / 100
				    price - discount
				  end
				end
				""";
		List<Refactoring> refactorings = detect(Map.of("lib/my_app/prices.ex", before), Map.of("lib/my_app/prices.ex", after));
		assertDetected(refactorings, RefactoringType.RENAME_PARAMETER, "p", "price");
		assertDetected(refactorings, RefactoringType.RENAME_VARIABLE, "d", "discount");
	}

	@Test
	public void testExtractVariable() throws Exception {
		String before = """
				defmodule MyApp.Shipping do
				  def cost(order) do
				    if Enum.sum(Enum.map(order.items, & &1.weight)) > 10 do
				      Enum.sum(Enum.map(order.items, & &1.weight)) * 2
				    else
				      5
				    end
				  end
				end
				""";
		String after = """
				defmodule MyApp.Shipping do
				  def cost(order) do
				    weight = Enum.sum(Enum.map(order.items, & &1.weight))
				    if weight > 10 do
				      weight * 2
				    else
				      5
				    end
				  end
				end
				""";
		List<Refactoring> refactorings = detect(Map.of("lib/my_app/shipping.ex", before), Map.of("lib/my_app/shipping.ex", after));
		assertDetected(refactorings, RefactoringType.EXTRACT_VARIABLE, "weight");
	}

	@Test
	public void testAddParameter() throws Exception {
		String before = """
				defmodule MyApp.Greeter do
				  def greet(name) do
				    message = "Hello, " <> name
				    IO.puts(message)
				    message
				  end
				end
				""";
		String after = """
				defmodule MyApp.Greeter do
				  def greet(name, greeting) do
				    message = greeting <> ", " <> name
				    IO.puts(message)
				    message
				  end
				end
				""";
		List<Refactoring> refactorings = detect(Map.of("lib/my_app/greeter.ex", before), Map.of("lib/my_app/greeter.ex", after));
		assertDetected(refactorings, RefactoringType.ADD_PARAMETER, "greeting");
	}

	@Test
	public void testMoveTaggedTestsToAnotherModule() throws Exception {
		String before = """
				defmodule MyApp.IntegrationTest do
				  use ExUnit.Case

				  @tag database: :postgres
				  test "boots with postgres" do
				    {:ok, app} = MyApp.boot(:postgres)
				    assert app.repo == MyApp.Repo
				    assert app.adapter == Ecto.Adapters.Postgres
				  end

				  @tag database: :mssql
				  test "boots with mssql" do
				    {:ok, app} = MyApp.boot(:mssql)
				    assert app.repo == MyApp.Repo
				    assert app.adapter == Ecto.Adapters.Tds
				  end
				end
				""";
		//the module is split into one module per database, like Phoenix f8e4226
		String postgres = """
				defmodule MyApp.PostgresIntegrationTest do
				  use ExUnit.Case

				  @tag database: :postgres
				  test "boots with postgres" do
				    {:ok, app} = MyApp.boot(:postgres)
				    assert app.repo == MyApp.Repo
				    assert app.adapter == Ecto.Adapters.Postgres
				  end
				end
				""";
		String mssql = """
				defmodule MyApp.MSSQLIntegrationTest do
				  use ExUnit.Case

				  @tag database: :mssql
				  test "boots with mssql" do
				    {:ok, app} = MyApp.boot(:mssql)
				    assert app.repo == MyApp.Repo
				    assert app.adapter == Ecto.Adapters.Tds
				  end
				end
				""";
		List<Refactoring> refactorings = detect(
				Map.of("test/integration_test.exs", before),
				Map.of("test/postgres_integration_test.exs", postgres, "test/mssql_integration_test.exs", mssql));
		assertDetected(refactorings, RefactoringType.MOVE_OPERATION, "test_boots_with_mssql", "MyApp.IntegrationTest", "MyApp.MSSQLIntegrationTest");
		//the @tag moves with its test, it is not an attribute of the module
		assertTrue(refactorings.stream().noneMatch(r -> r.getRefactoringType() == RefactoringType.MOVE_ATTRIBUTE), "unexpected Move Attribute in " + refactorings);
	}

	@Test
	public void testRenameModuleAttribute() throws Exception {
		String before = """
				defmodule MyApp.Client do
				  @timeout 5_000

				  def get(url), do: HTTPoison.get(url, [], recv_timeout: @timeout)
				end
				""";
		String after = """
				defmodule MyApp.Client do
				  @request_timeout 5_000

				  def get(url), do: HTTPoison.get(url, [], recv_timeout: @request_timeout)
				end
				""";
		List<Refactoring> refactorings = detect(Map.of("lib/my_app/client.ex", before), Map.of("lib/my_app/client.ex", after));
		assertDetected(refactorings, RefactoringType.RENAME_ATTRIBUTE, "timeout", "request_timeout");
	}
}
