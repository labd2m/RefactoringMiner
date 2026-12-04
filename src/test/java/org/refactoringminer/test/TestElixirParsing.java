package org.refactoringminer.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Isolated;

import extension.base.lang.elixir.ElixirNode;
import extension.base.lang.elixir.ElixirParser;
import extension.base.lang.elixir.ElixirParsing;

/**
 * the choice between the hand-written parser and the official Elixir parser, and the fallback between them;
 * isolated from the other tests, which run concurrently, because the choice is global to a run
 */
@Isolated
public class TestElixirParsing {

	private static final String ACCOUNT = """
			defmodule MyApp.Account do
			  @moduledoc \"""
			  Accounts of #{@app}
			  \"""
			  alias MyApp.{Repo, User}

			  @spec find(term) :: {:ok, User.t()} | {:error, :not_found}
			  def find(id) when is_integer(id) do
			    case Repo.get(User, id) do
			      nil -> {:error, :not_found}
			      %User{active: true} = user -> {:ok, %{user | name: "Ana " <> user.name}}
			    end
			  end

			  defp names(users), do: Enum.map(users, &(&1.name)) |> Enum.filter(&(not is_nil(&1)))
			  defp range, do: 1..10//2
			  defp words, do: ~w(a b
			    c)a
			end
			""";

	/** a broken intermediate commit: a do block without its end */
	private static final String BROKEN = """
			defmodule MyApp.Broken do
			  def f(x) do
			    x + 1
			end
			""";

	@AfterEach
	public void restore() {
		ElixirParsing.setExecutable(null);
		ElixirParsing.setMode(System.getProperty(ElixirParsing.MODE_PROPERTY, System.getenv("RM_ELIXIR_PARSER")));
	}

	@Test
	public void testBuiltinIsTheDefault() {
		ElixirParsing.setMode(null);
		assertEquals("builtin", ElixirParsing.mode());
		int before = ElixirParsing.stats().builtin.get();
		ElixirParsing.Result result = ElixirParsing.parse(ACCOUNT, "lib/account.ex");
		assertEquals("builtin", result.parser());
		assertEquals(before + 1, ElixirParsing.stats().builtin.get());
		assertEquals(dump(new ElixirParser(ACCOUNT).parseFile()), dump(result.tree()));
	}

	@Test
	public void testFallbackWhenElixirIsMissing() {
		ElixirParsing.setMode("official");
		ElixirParsing.setExecutable("/nonexistent/bin/elixir");
		int unavailable = ElixirParsing.stats().fallbackUnavailable.get();
		ElixirParsing.Result result = ElixirParsing.parse(ACCOUNT, "lib/account.ex");
		assertEquals("builtin", result.parser());
		assertEquals(dump(new ElixirParser(ACCOUNT).parseFile()), dump(result.tree()));
		//the analysis goes on: each file still gets a tree, and is counted
		ElixirParsing.Result next = ElixirParsing.parse(BROKEN, "lib/broken.ex");
		assertEquals("builtin", next.parser());
		assertEquals(unavailable + 2, ElixirParsing.stats().fallbackUnavailable.get());
		assertTrue(ElixirParsing.stats().toJson().contains("\"unavailable\":"));
	}

	@Test
	public void testOfficialParserGivesTheSameTree() {
		assumeTrue(elixirInstalled(), "Elixir is not installed");
		ElixirParsing.setMode("official");
		int official = ElixirParsing.stats().official.get();
		ElixirParsing.Result result = ElixirParsing.parse(ACCOUNT, "lib/account.ex");
		assertEquals("official", result.parser());
		assertEquals(dump(new ElixirParser(ACCOUNT).parseFile()), dump(result.tree()));
		assertEquals(official + 1, ElixirParsing.stats().official.get());
		//a part of a file, parsed again by a detector, is not a file of the run
		ElixirParsing.parse(ACCOUNT.substring(ACCOUNT.indexOf("  def find"), ACCOUNT.indexOf("  defp names")));
		assertEquals(official + 1, ElixirParsing.stats().official.get());
	}

	@Test
	public void testFallbackWhenTheOfficialParserRejectsTheFile() {
		assumeTrue(elixirInstalled(), "Elixir is not installed");
		ElixirParsing.setMode("official");
		int syntax = ElixirParsing.stats().fallbackSyntax.get();
		ElixirParsing.Result result = ElixirParsing.parse(BROKEN, "lib/broken.ex");
		assertEquals("builtin", result.parser());
		assertFalse(result.errors().isEmpty());
		assertEquals(syntax + 1, ElixirParsing.stats().fallbackSyntax.get());
		assertTrue(ElixirParsing.stats().fallbacks.stream().anyMatch(f -> f.startsWith("SYNTAX lib/broken.ex")));
	}

	private static boolean elixirInstalled() {
		String executable = System.getProperty(ElixirParsing.EXECUTABLE_PROPERTY, "elixir");
		try {
			Process process = new ProcessBuilder(executable, "--version").redirectErrorStream(true).start();
			process.getInputStream().readAllBytes();
			return process.waitFor(60, TimeUnit.SECONDS) && process.exitValue() == 0;
		}
		catch (Exception e) {
			return false;
		}
	}

	private static String dump(ElixirNode node) {
		StringBuilder sb = new StringBuilder();
		dump(node, "", sb);
		return sb.toString();
	}

	private static void dump(ElixirNode node, String label, StringBuilder sb) {
		if (node == null) return;
		sb.append(label).append(node.kind).append(' ').append(node.value).append(' ').append(node.start).append('-').append(node.end)
				.append(node.parens ? " P" : "").append(node.clauses ? " CL" : "").append(node.anonymous ? " A" : "").append('(');
		dump(node.receiver, "r:", sb);
		for (ElixirNode child : node.children) dump(child, "", sb);
		dump(node.guard, "g:", sb);
		dump(node.body, "b:", sb);
		if (node.doBlock != null) node.doBlock.forEach((name, block) -> dump(block, name + ":", sb));
		if (node.interpolations != null) for (ElixirNode i : node.interpolations) dump(i, "i:", sb);
		sb.append(')');
	}
}
