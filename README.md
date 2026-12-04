![Alt](https://repobeats.axiom.co/api/embed/aaedbff1e1adfcefc54fff9dbdac2f5384cbcf87.svg "Repobeats analytics image")

[![Maven Central Version](https://img.shields.io/maven-central/v/com.github.tsantalis/refactoring-miner)](https://mvnrepository.com/artifact/com.github.tsantalis/refactoring-miner)
[![Docker Pulls](https://img.shields.io/docker/pulls/tsantalis/refactoringminer)](https://hub.docker.com/r/tsantalis/refactoringminer)
[![Chrome Web Store Version](https://img.shields.io/chrome-web-store/v/lnloiaibmonmmpnfibfjjlfcddoppmgd)](https://chrome.google.com/webstore/detail/refactoring-aware-commit/lnloiaibmonmmpnfibfjjlfcddoppmgd)
[![Chrome Web Store Users](https://img.shields.io/chrome-web-store/users/lnloiaibmonmmpnfibfjjlfcddoppmgd)](https://chrome.google.com/webstore/detail/refactoring-aware-commit/lnloiaibmonmmpnfibfjjlfcddoppmgd)
[![Tests](https://github.com/tsantalis/RefactoringMiner/actions/workflows/gradle.yml/badge.svg?branch=master)](https://github.com/tsantalis/RefactoringMiner/actions/workflows/gradle.yml)
[![Test Results](https://img.shields.io/endpoint?url=https%3A%2F%2Fgist.githubusercontent.com%2Ftsantalis%2F19fb416d06d1b4d40820e0209540f6c0%2Fraw%2FRefactoringMiner-junit-tests.json)](https://github.com/tsantalis/RefactoringMiner/actions/workflows/gradle.yml)

### Programming languages supported by RefactoringMiner:
| Language | Refactoring detection | AST diff generation | Roadmap |
|:-----------------------|:-----------|:--------|:--------|
|<img src="https://upload.wikimedia.org/wikipedia/en/3/30/Java_programming_language_logo.svg" alt="Java" height="60"/> | ✅ | ✅ | |
|<img src="https://upload.wikimedia.org/wikipedia/commons/f/f8/Python_logo_and_wordmark.svg" alt="Python" width="120"/> | ✅ | ✅ | <ul><li>- [x] Support comments</li><li>- [x] Support version 3.14</li></ul> |
|<img src="https://upload.wikimedia.org/wikipedia/commons/7/76/Kotlin_logo_%282021-present%29.svg" alt="Kotlin" width="100"/> | ✅ | ✅ | <ul><li>- [ ] Validate precision/recall</li></ul> |
|<img src="https://upload.wikimedia.org/wikipedia/commons/4/4c/Typescript_logo_2020.svg" alt="TypeScript" width="30"/> | ✅ | ✅ | <ul><li>- [x] swc4j Parser</li><li>- [ ] Create benchmark</li></ul> |
|<img src="https://upload.wikimedia.org/wikipedia/commons/9/99/Unofficial_JavaScript_logo_2.svg" alt ="JavaScript" width="30"/> | ✅ | ✅ | <ul><li>- [x] swc4j Parser</li><li>- [ ] Validate precision/recall</li></ul> |
|<img src="https://upload.wikimedia.org/wikipedia/commons/1/18/C_Programming_Language.svg" alt ="C" width="30"/> <img src="https://upload.wikimedia.org/wikipedia/commons/1/18/ISO_C%2B%2B_Logo.svg" alt ="C++" width="30"/> | ✅ | ✅ | <ul><li>- [x] Eclipse CDT Parser</li></ul> |
|<img src="https://raw.githubusercontent.com/elixir-lang/elixir-lang.github.com/main/public/downloads/logos/elixir-dark.svg" alt="Elixir" width="100" height="42"/> ([details](#elixir-support)) | ✅ | ✅ | <ul><li>- [x] Lang AST (hand-written parser, or optionally the official Elixir parser)</li><li>- [x] ExUnit tests as methods</li><li>- [x] 67 of the 82 refactorings of the <a href="https://github.com/lucasvegi/Elixir-Refactorings">Elixir catalog</a> (57 Elixir-specific types), 3 more partially</li><li>- [x] Detection on the last 1000 commits of the 10 most popular Elixir repositories, with the new catalog types checked by hand (<a href="documentation/accuracy.md#elixir">results</a>)</li><li>- [ ] Manual validation of the other detections</li><li>- [ ] Create benchmark</li></ul> |

### Cross-language diff scenarios supported by RefactoringMiner:
| Languages | Case studies |
|:-----------------------|:-----------|
|<img src="https://upload.wikimedia.org/wikipedia/en/3/30/Java_programming_language_logo.svg" alt="Java" height="60"/> → <img src="https://upload.wikimedia.org/wikipedia/commons/7/76/Kotlin_logo_%282021-present%29.svg" alt="Kotlin" width="100"/> | [JetBrains/intellij-community@2f6c8c0](https://github.com/JetBrains/intellij-community/commit/2f6c8c057c950b8eaaea5a48c478c593aa977720)<br>[square/okhttp@34bb125](https://github.com/square/okhttp/commit/34bb12533b56eacd7b03c13b87dede4204d48629)<br>[carlphilipp/chicago-commutes@3638be6](https://github.com/carlphilipp/chicago-commutes/commit/3638be60c8bd144b968f044c0ded218e19697d69)|
|<img src="https://upload.wikimedia.org/wikipedia/commons/9/99/Unofficial_JavaScript_logo_2.svg" alt ="JavaScript" width="30"/> → <img src="https://upload.wikimedia.org/wikipedia/commons/4/4c/Typescript_logo_2020.svg" alt="TypeScript" width="30"/> | [vuejs/eslint-plugin-vue@7dc4d85](https://github.com/vuejs/eslint-plugin-vue/commit/7dc4d851ef21d5388967ead035e609b5534f1523)<br>[Musish/Musish@8194e52](https://github.com/Musish/Musish/commit/8194e5276709cbbce798262861baf16068520119)<br>[Musish/Musish@eadddbc](https://github.com/Musish/Musish/commit/eadddbcd766ad77b944c9b294cc067ca320c1229)<br>[naver/egjs-view360@9faaf8f](https://github.com/naver/egjs-view360/commit/9faaf8f2b71de1fdba2172eb765b40a1fa2c12db)<br>[iCrawl/yuudachi@e00f37b](https://github.com/iCrawl/yuudachi/commit/e00f37b65545ca82999413f5f38175bfd5dde52e)<br>[algorand/js-algorand-sdk@65ef211](https://github.com/algorand/js-algorand-sdk/commit/65ef211b186ed06110f75ee1afee6ed8cfc16ff6)<br>[zendeskgarden/react-containers@ae86a2d](https://github.com/zendeskgarden/react-containers/commit/ae86a2d419f09e97914e13c6adb77ed77b74dd54)<br>[sqlectron/sqlectron@6d20036](https://github.com/sqlectron/sqlectron/commit/6d20036cf0569b26d0a51a4237b9b23a6ccb5dfd)|
<img src="https://upload.wikimedia.org/wikipedia/commons/1/18/C_Programming_Language.svg" alt ="C" width="30"/> → <img src="https://upload.wikimedia.org/wikipedia/commons/1/18/ISO_C%2B%2B_Logo.svg" alt ="C++" width="30"/> | [alexbatalov/fallout2-ce@98c6acb](https://github.com/alexbatalov/fallout2-ce/commit/98c6acbf11c434dea899876d8d195acbc0e9b634)<br>[openpbs/openpbs@f2c5f68](https://github.com/openpbs/openpbs/commit/f2c5f6864cf264ce58d7d97ee948882e0058f4b3)|

### Elixir support:
> **Status:** initial version, developed by [Lucas Vegi](https://github.com/lucasvegi) with Claude. Each covered refactoring is detected on its example in the catalog, and the detections on about 400 commits each of [Phoenix](https://github.com/phoenixframework/phoenix) and [Ecto](https://github.com/elixir-ecto/ecto) were checked by hand, but the detection still needs a systematic manual validation (there is no Elixir benchmark with an oracle yet). On the last 1000 commits of the 10 most popular Elixir repositories, RefactoringMiner detects 14,093 refactorings in Elixir files, and 554 of the 578 detections of the new catalog types are correct by a manual check, with no wrong ones and 24 debatable ([results](documentation/accuracy.md#elixir)).

RefactoringMiner detects refactorings and generates AST diffs for Elixir source files (`.ex` and `.exs`), using a hand-written lexer and Pratt parser (`extension.base.lang.elixir`) that builds the language-neutral Lang AST (`extension.ast.builder.elixir.ElixirASTBuilder`). The parser never fails on malformed input: it skips what it cannot parse and reports the syntax errors.

Optionally, the official Elixir parser can read the files instead, with `-Drm.elixir.parser=official` (or `RM_ELIXIR_PARSER=official`) and Elixir 1.18 or later installed: RefactoringMiner runs it through [Sourceror](https://github.com/doorgan/sourceror), which it ships, and turns its trees into the trees of the hand-written parser. A file that Elixir cannot read (i.e., a broken intermediate commit), or a run without Elixir, falls back to the hand-written parser with a warning, and the run reports how many files each parser read ([how to](documentation/how-to.md#how-to-read-elixir-files-with-the-official-elixir-parser), [comparison of the two parsers](documentation/accuracy.md#official-elixir-parser)). The hand-written parser stays the default.

How Elixir code is mapped to the model:
* Each `defmodule`, including nested ones, is a class named with its full module name (i.e., `MyApp.Accounts.User`), whose namespace is its package, so a module keeps its identity when its file moves.
* The clauses of `def`, `defp`, `defmacro`, `defmacrop`, `defguard`, `defguardp` and `defdelegate` with the same name and arity are one method, whose body is a switch over its clauses; `defp`/`defmacrop` are private.
* Module attributes (`@timeout 5_000`) and `defstruct`/`defexception` fields are attributes; `@moduledoc`/`@doc` are documentation comments, `@spec` gives the return type and `@impl` is an annotation.
* `alias`, `import`, `require` and `use` (including `alias MyApp.{A, B}`) are imports.
* ExUnit `test`, `describe`, `setup`, `setup_all` and `property` blocks are methods named after their description (i.e., `test_get_user_1_returns_the_user`). A `@tag` is an annotation of the test that follows it, so a moved test carries its tags and a changed tag is a Modify Method Annotation; `@moduletag` and `@describetag` are not module attributes.
* `if`, `unless`, `case`, `cond`, `with`, `for`, `try`, `receive` and `raise` are statements, and pipes are calls with the piped value as first argument (`user |> Repo.preload(:posts)` is `Repo.preload(user, :posts)`).

Refactorings covered by the Elixir tests (`TestElixirRefactorings`): Rename Method, Extract Method, Move Method between modules, Rename Class (module), Rename Parameter, Rename Variable, Extract Variable, Add Parameter and Rename Attribute and Extract Attribute (module attribute, i.e., a literal replaced by `@pi`).

Refactorings of the [catalog of Elixir refactorings](https://github.com/lucasvegi/Elixir-Refactorings) detected inside the matched functions, or in the matched modules for a few of them (`TestElixirCatalogRefactorings`, one test per refactoring with the example of the catalog). They are detected on the original Elixir syntax, which the Lang AST normalizes (a pipe is a call, a cond is a chain of ifs), by `ElixirCatalogRefactoringDetector`: a form before is gone from a function and the form after, with the same key, is new in it.

| Refactoring | Before | After |
|:--|:--|:--|
| Transform Nested If Into Cond | `if a do .. else if b do .. end end` | `cond do a -> ..; b -> ..; true -> .. end` |
| Transform If With Pattern Matching Into Case | `if {:ok, c} = File.read(f) do .. end` | `case File.read(f) do {:ok, c} -> .. end` |
| Transform Negated Unless Into If | `unless !allowed? do .. end` | `if allowed? do .. end` |
| Remove Single Pipe | `list \|> Enum.reverse()` | `Enum.reverse(list)` |
| Replace Function Call With Raw Value In Pipeline Start | `Enum.map(list, f) \|> Enum.sort()` | `list \|> Enum.map(f) \|> Enum.sort()` |
| Replace Enum With Stream | `list \|> Enum.map(f) \|> Enum.sum()` | `list \|> Stream.map(f) \|> Enum.sum()` |
| Default Value For Absent Key In Map | `if Map.has_key?(m, k), do: m[k], else: d` | `Map.get(m, k, d)` |
| Simplify Check By Using Truthness Condition | `if is_nil(x), do: d, else: x` | `x \|\| d` |
| Reduce Boolean Equality Expression | `x == a or x == b` | `x in [a, b]` |
| Alias Expansion | `alias Foo.Bar.{Baz, Boom}` | `alias Foo.Bar.Baz` and `alias Foo.Bar.Boom` |
| Introduce Pattern Matching Over Parameter | `def f(n) do case n do 0 -> a; _ -> b end end` | `def f(0), do: a` and `def f(n), do: b` |
| Function Clauses To Case Clauses | `def f([]), do: a` and `def f(list), do: b` | `def f(list) do case list do [] -> a; _ -> b end end` |
| Struct Guard To Matching | `def f(s) when is_struct(s, Order)` | `def f(%Order{} = s)` |
| Turn Anonymous Into Local Function | `Enum.map(list, fn x -> x * 2 end)` | `Enum.map(list, &double/1)`, with a new `def double(x), do: x * 2` |
| Transform To List Comprehension | `Enum.map(list, &(&1 * &1))` | `for x <- list, do: x * x` |
| Nested List Functions To Comprehension | `Enum.filter(list, p) \|> Enum.map(f)` | `for x <- list, p(x), do: f(x)` |
| List Comprehension Simplification | `for x <- list, do: x * x` | `Enum.map(list, &(&1 * &1))` |
| Move With Clauses Without Pattern Matching | `with ref = make_ref(), {:ok, u} <- create(ref), log(u) do u end` | `ref = make_ref()` and `with {:ok, u} <- create(ref) do log(u); u end` |
| Remove Redundant Last Clause In With | `with {:ok, a} <- f(), {:ok, b} <- g(a) do {:ok, b} end` | `with {:ok, a} <- f() do g(a) end` |
| Move Expression Out Of Case | `case c do a -> v = x; h(v); b -> v = y; h(v) end` | `v = case c do a -> x; b -> y end` and `h(v)` |
| Eliminate Single Branch | `case value do {:ok, v} -> f(v) end` | `{:ok, v} = value` and `f(v)` |
| Replace Nested Conditional In Case With Guards | `{:ok, d} -> if c, do: f(d), else: d` | `{:ok, d} when c -> f(d)` and `{:ok, d} -> d` |
| Transform List Appends And Subtracts | `Enum.concat(a, b)`, `Enum.reject(a, &Enum.member?(b, &1))` | `a ++ b`, `a -- b` |
| Improve List Appending Performance | `list ++ [x]` | `[x] ++ list` |
| Replace Pipeline With Function | `list \|> Enum.filter(f) \|> Enum.count()`, `map \|> join`, `map \|> into`, `utc_now() \|> truncate(p)` | `Enum.count(list, f)`, `Enum.map_join`, `Enum.into/3`, `utc_now(p)` |
| Replace Meta With Normal Function Application | `apply(Enum, :sort, [list])` | `Enum.sort(list)` |
| Remove Unnecessary Length | `def f(list) when length(list) == 0` | `def f([])` (and `[_ \| _]` for `!= 0`) |
| Remove Import | `import Bar` and `sum(a, b)` | `Bar.sum(a, b)` |
| Introduce Import | `Bar.sum(a, b)` | `import Bar` and `sum(a, b)` |
| Add Function Specification | `def solve(a, b, c)` | `@spec solve(number, number, number) :: ...` added to it |
| Equality Guard To Pattern Matching | `def f(%Order{customer: c} = s) when c == "Jose"` | `def f(%Order{customer: "Jose"} = s)` |
| Simplify Guard Sequence | `when is_float(f) and f == 81.0`, `when is_list(l) and length(l) > 2` | `when f === 81.0`, `when length(l) > 2` |
| Eliminate Struct Field Access | `def f(%Order{} = s) when s.total >= 100.0` | `def f(%Order{total: t} = s) when t >= 100.0` |
| Simplify Nested Struct Matching | `def f(%Post{comment: %Comment{author: %Author{pet: pet}}}), do: pet` | `def f(%Post{} = post), do: post.comment.author.pet` |
| Introduce Enum Map | `[merge_sort(a), merge_sort(b)]` | `Enum.map([a, b], &merge_sort/1)` |
| Merge Matches Into List Pattern | `e1 = f(a)` and `e2 = f(b)` | `[e1, e2] = [f(a), f(b)]` |
| Remove Nested Conditional In Function Call | `convert(list, case x do ^v -> true; _ -> false end)` | `convert(list, x === v)` |
| Simplify Ecto Schema Fields | `fields = [:name, :email]` | `fields = __schema__(:fields)` |
| Remove Dead Code | `v1 = ..`, `dead = v1 / 2` (never read) and `{:ok, v1}` | `v1 = ..` and `{:ok, v1}` |
| Introduce Duplicate Definition | `v3 = v1 ** v2` | `v3 = v1 ** v2` and `v3_duplication = v1 ** v2` |
| Introduce Overloading | `def discount(s)` | `def discount(s)` kept and `def discount(s, value)` added |
| Reuse Static Structure | `def check({paid, [:car, i]}), do: {paid, [:car, i]}` | `def check({paid, [:car, _i]} = tuple), do: tuple` |
| Widen Definition Scope | `my_div = fn x, y -> .. end` and `my_div.(a, b)` | `my_div(a, b)` and a new `def my_div(x, y)` |
| Convert Closure | `def f(x), do: fn y -> x + y end` | `def f(_x), do: fn x, y -> x + y end` |
| Define Map Subset | `%{"a" => m["a"], "b" => m["b"]}` (directly or through variables) | `Map.take(m, ["a", "b"])` |
| Modify Map Keys | `v = Map.get(m, "old")`, `m = Map.put(m, "new", v)` and `Map.delete(m, "old")` | `Map.new(m, fn {"old", v} -> {"new", v}; {k, v} -> {k, v} end)` |
| Pipeline Using With | `if`/`case` checking the results of `a(x)`, `b(x)`, `c(x)` | `with {:ok, _} <- a(x), {:ok, y} <- b(x), ... do` over the same calls |
| Group Parameters In Tuple | `def rand(first, last)` | `def rand({first, last} = group)` |
| Inline Macro | `MyMacro.sum_macro(a, b)`, for `defmacro sum_macro(x, y), do: quote(do: unquote(x) + unquote(y))` | `a + b` |
| Tuple To Struct | `put_elem(t, 2, elem(t, 2) * v)` | `%Order{o \| total: o.total * v}` |
| Guards To Conditionals | `def f(x) when g1, do: a` and `def f(x) when g2, do: b` | `def f(x) do cond do g1 -> a; g2 -> b; true -> raise .. end end` |
| Add Type Declaration | `@spec f({integer, integer, integer}) :: atom` | `@type color :: {red :: integer, ..}` and `@spec f(color) :: atom` |
| Introduce Process | `write(data)` | `Task.start(fn -> write(data) end)` (or `Task.async`, `spawn`) |
| Add Tag To Messages | `send(pid, msg)` | `send(pid, {tag, msg})` |
| Register Process | `pid = create()` and `send_msg(pid, ..)` | `Process.register(pid, :name)` and `send_msg(:name, ..)` |
| Extract Behaviour | `def op(a, b)` in `Foo` | `@callback op(..)` in `Foo`, and `op` moved to a module with `@behaviour Foo` |
| Inline Behaviour | `@callback op(..)` in `Foo`, `op` in a module with `@behaviour Foo` | `op` moved back to `Foo` |

Remove Import and Introduce Import are reported for the module, once for each import, when a call of an imported function is now qualified with its module (or the reverse). Add Function Specification is reported for a matched function that gets a `@spec` it did not have. Introduce Overloading is reported for a function added with the name of a function of the module and another arity, when that function is kept with its arity (a function that only gets another parameter is an Add Parameter). Widen Definition Scope covers the widening only (an anonymous function bound to a variable that becomes a function of the module). Add Type Declaration is reported for the module, when a new `@type` replaces its definition in a `@spec` (the names of its elements, as in `red :: integer`, aside). Extract Behaviour and Inline Behaviour are reported on top of the Move Method of each function. Inline Macro expands the macros that quote code, of any file of the version before. The code compared by these detectors leaves out comments. A Merge Matches Into List Pattern is also reported by the core of RefactoringMiner as an Inline Variable of each variable, since the variables are not declared one by one any more.

A parameter that no clause of a function names, i.e., the first parameter of `def kind(0)` and `def kind(_)`, has a synthetic name (`__arg1__`), and a Rename Parameter to or from it is not reported, since no identifier was renamed.

In the JSON output (and in the descriptions of the MCP server), a refactoring of Elixir code also has its name in the catalog, in a `catalogName` field and at the end of its description, i.e., `"catalogName": "Extract constant"` and `Extract Attribute pi in class Circle (Elixir catalog: Extract constant)`. The refactorings of the catalog that RefactoringMiner detects with a type shared with the other languages are named after the catalog too:

| Catalog | RefactoringMiner type |
|:--|:--|
| Rename an identifier | Rename Method, Rename Variable, Rename Parameter, Rename Attribute, Rename Class, Move And Rename Class |
| Moving a definition | Move Method, Move And Rename Method |
| Add or remove a parameter | Add Parameter, Remove Parameter |
| Reorder parameter | Reorder Parameter |
| Extract function | Extract Method |
| Inline function | Inline Method |
| Extract constant | Extract Attribute |
| Temporary variable elimination | Inline Variable |
| Extract expressions | Extract Variable |
| Splitting a large module | Split Class, Extract Class |
| Move file | Move Class, Move Source Folder |
| Merging multiple definitions | Merge Method |
| Splitting a definition | Split Method |

To run the Elixir tests:
```shell
./gradlew test --tests '*Elixir*'
```

### Open source projects using RefactoringMiner diff tool for code reviews:
[<img src="https://www.jabref.org/assets/jabref.svg" alt="JabRef" width="30"/>](https://github.com/JabRef/jabref)

Table of Contents
=================

   * [General info](#general-info)
      * [AST diff features](#ast-diff-features)
         * [Cross-language diff](#cross-language-diff)
         * [Refactoring-aware tooltips](#refactoring-aware-tooltips)
         * [Refactoring listing with links to diffs](#refactoring-listing-with-links-to-diffs)
         * [Single Page View](#single-page-view)
         * [Embedded GitHub Code Review Comments](#embedded-github-code-review-comments)
         * [Diff for code moved between different files](#diff-for-code-moved-between-different-files)
         * [On-demand diff generation](#on-demand-diff-generation)
         * [Javadoc and comment reformatting](#javadoc-and-comment-reformatting)
      * [MCP server](#mcp-server)
      * [GitHub action and Chrome extension demo](#github-action-and-chrome-extension-demo)
   * [Refactoring Support History](documentation/history.md#refactoring-support-history) 
   * [Supported Refactoring Types](#supported-refactoring-types)
   * [Contributors](#contributors)
   * [Current precision and recall](documentation/accuracy.md#current-precision-and-recall)
      * [Java Benchmark 1](documentation/accuracy.md#java-benchmark-1)
      * [Java Benchmark 2](documentation/accuracy.md#java-benchmark-2)
      * [Python Benchmark](documentation/accuracy.md#python-benchmark)
	  * [Kotlin Benchmark](documentation/accuracy.md#kotlin-benchmark)
      * [JavaScript Benchmark](documentation/accuracy.md#javascript-benchmark)
      * [Elixir](documentation/accuracy.md#elixir)
   * [How to build RefactoringMiner](documentation/how-to.md#how-to-build-refactoringminer)
   * [How to test RefactoringMiner](documentation/how-to.md#how-to-test-refactoringminer)
   * [How to use RefactoringMiner as a maven dependency](documentation/how-to.md#how-to-use-refactoringminer-as-a-maven-dependency)
   * [How to use RefactoringMiner as a docker image](documentation/how-to.md#how-to-use-refactoringminer-as-a-docker-image)
   * [How to use RefactoringMiner as a GitHub action](documentation/how-to.md#how-to-use-refactoringminer-as-a-github-action)
   * [How to use RefactoringMiner as a Chrome extension](documentation/how-to.md#how-to-use-refactoringminer-as-a-chrome-extension)
   * [How to run RefactoringMiner from the command line](documentation/how-to.md#how-to-run-refactoringminer-from-the-command-line)
      * [Refactoring detection command line options](documentation/how-to.md#refactoring-detection-command-line-options)
      * [AST diff command line options](documentation/how-to.md#ast-diff-command-line-options)
   * [How to run RefactoringMiner as a local MCP server](documentation/mcp.md#refactoringminer-mcp-server)
      * [Agent skill for review workflows](documentation/mcp.md#agent-skill-for-review-workflows)
   * [Research](documentation/research.md#research)
      * [How to cite RefactoringMiner](documentation/research.md#how-to-cite-refactoringminer)
      * [Talks about RefactoringMiner](documentation/research.md#talks-about-refactoringminer)
      * [Papers using RefactoringMiner](documentation/research.md#papers-using-refactoringminer)
   * [Refactoring detection API usage guidelines](documentation/api.md#refactoring-detection-api-usage-guidelines)
      * [With a locally cloned git repository](documentation/api.md#with-a-locally-cloned-git-repository)
      * [With two directories containing source code](documentation/api.md#with-two-directories-containing-source-code)
      * [With file contents as strings](documentation/api.md#with-file-contents-as-strings)
      * [With a worktree](documentation/api.md#with-a-worktree)
      * [With all information fetched directly from GitHub](documentation/api.md#with-all-information-fetched-directly-from-github)
      * [With each commit in a GitHub Pull request](documentation/api.md#with-each-commit-in-a-github-pull-request)
      * [With a commit range](documentation/api.md#with-a-commit-range)
   * [AST Diff API usage guidelines](documentation/api.md#ast-diff-api-usage-guidelines)
      * [With commit of a locally cloned git repository](documentation/api.md#with-commit-of-a-locally-cloned-git-repository)
      * [With commit fetched directly from GitHub](documentation/api.md#with-commit-fetched-directly-from-github)
      * [With the files changed in a GitHub Pull Request](documentation/api.md#with-the-files-changed-in-a-github-pull-request)
      * [With two directories](documentation/api.md#with-two-directories)
      * [With commit range](documentation/api.md#with-commit-range)
      * [With GitHub Compare](documentation/api.md#with-github-compare)
      * [With worktree changes](documentation/api.md#with-worktree-changes)
   * [Purity Checker](documentation/purity.md#purity-checker)
   * [Location information for the detected refactorings](documentation/api.md#location-information-for-the-detected-refactorings)
   * [Statement matching information for the detected refactorings](documentation/api.md#statement-matching-information-for-the-detected-refactorings)

# General info
RefactoringMiner is a library/API written in Java that can detect refactorings applied in the history of a project.
Since version 3.0, RefactoringMiner can also generate Abstract Syntax Tree (AST) diff at **commit**, **pull request** and **commit range** levels.
You can also use our tool to visualize the diffs in your browser.

## AST diff features

### Cross-language diff
OkHttp migration from Java to Kotlin

https://github.com/user-attachments/assets/c2697984-f649-466d-9db8-8bec6dbf04fd

JavaScript file migrated to TypeScript
<img width="1920" height="1080" alt="JavaScriptToTypeScript" src="https://github.com/user-attachments/assets/8671e26a-0f1b-49ed-86f6-0eab2cf98e01" />

### Refactoring-aware tooltips
<img width="1920" height="1080" alt="RefactoringAwareTooltips" src="https://github.com/user-attachments/assets/e4e14c4c-a966-46e3-b4c7-6808a0506a9c" />
<img width="1920" height="1080" alt="RefactoringAwareTooltips2" src="https://github.com/user-attachments/assets/51731aaa-fcbc-4704-ae39-8365b93bcdf3" />

### Refactoring listing with links to diffs
<img width="1920" height="1080" alt="RefactoringAnalysis" src="https://github.com/user-attachments/assets/351d059a-1767-4032-a541-b9f6589ec35b" />

### Single Page View
All AST diffs loaded in a single page similar to GitHub
<img width="1920" height="1080" alt="SinglePageView" src="https://github.com/user-attachments/assets/09f3007b-db87-46e0-b61a-ab3076d3f1ce" />

### Embedded GitHub Code Review Comments
<img width="1920" height="1080" alt="GitHubCodeReviewComments" src="https://github.com/user-attachments/assets/03afa1de-7e68-4951-a466-eac74cfe5385" />

### Diff for code moved between different files
The diffs show also overlapping refactorings within the moved code
<img width="1920" height="1080" alt="MoveDiff" src="https://github.com/user-attachments/assets/5a6de2ed-9535-4a89-b025-b9f4f41e8a69" />
<img width="1920" height="1080" alt="MoveDiff2" src="https://github.com/user-attachments/assets/2a1bd916-7fd7-4bf9-ad3e-e319b7452fb5" />
<img width="1920" height="1080" alt="MoveDiff3" src="https://github.com/user-attachments/assets/170779c2-68f7-4ef6-aebd-67fcc0fb7e70" />

### On-demand diff generation
The user can select any pair of files (between modified, added and deleted files) and generate a diff
<img width="1920" height="1080" alt="OnDemandDiffGeneration" src="https://github.com/user-attachments/assets/7525366e-2377-4a05-9819-9cefaf5de86b" />

### Javadoc and comment reformatting
Our tool can match Javadoc and inline comments with formatting changes. You can also exclude diffs including only comment formatting changes by adding `--ignore-formatting` in the command-line arguments.
<img width="1920" height="1080" alt="CommentFormatting" src="https://github.com/user-attachments/assets/f69aabbd-fcce-49e2-a18b-d1a80b1676a8" />

## MCP Server
<img width="2025" height="1226" alt="claude_cli" src="https://github.com/user-attachments/assets/c7c24ab1-ffea-4249-ac38-ac85fd3509f6" />
<img width="2350" height="1225" alt="copilot_cli" src="https://github.com/user-attachments/assets/03a93833-b2be-48ce-9982-892825e37272" />

## GitHub action and Chrome extension demo
[![Refactoring Aware Commit Review Chrome Extension](https://img.youtube.com/vi/eLCOk-38T2g/hqdefault.jpg)](http://www.youtube.com/watch?v=eLCOk-38T2g)

# Supported Refactoring Types

<details>
<summary>From Fowler's book (40)</summary>

	1. Extract Method
	2. Inline Method
	3. Rename Method
	4. Move Method
	5. Move Attribute
	6. Pull Up Method
	7. Pull Up Attribute
	8. Push Down Method
	9. Push Down Attribute
	10. Extract Superclass
	11. Extract Interface
	12. Move Class
	13. Rename Class
	14. Extract and Move Method
	15. Rename Package
	16. Move and Rename Class
	17. Extract Class
	18. Extract Subclass
	19. Extract Variable
	20. Inline Variable
	21. Parameterize Variable
	22. Extract Attribute
	23. Move and Rename Method
	24. Move and Inline Method
	25. Encapsulate Attribute
	26. Parameterize Attribute
	27. Move Package
	28. Split Package
	29. Merge Package
	30. Localize Parameter
	31. Collapse Hierarchy
	32. Merge Class
	33. Inline Attribute
	34. Split Class
	35. Split Conditional
	36. Invert Condition
	37. Merge Conditional
	38. Merge Method
	39. Split Method
	40. Move Code (between methods)
</details>

<details>
<summary>API changes (54)</summary>

	1. Rename Variable
	2. Rename Parameter
	3. Rename Attribute
	4. Move and Rename Attribute
	5. Replace Variable with Attribute
	6. Replace Attribute (with Attribute)
	7. Merge Variable
	8. Merge Parameter
	9. Merge Attribute
	10. Split Variable
	11. Split Parameter
	12. Split Attribute
	13. Change Variable Type
	14. Change Parameter Type
	15. Change Return Type
	16. Change Attribute Type
	17. Add Method Annotation
	18. Remove Method Annotation
	19. Modify Method Annotation
	20. Add Attribute Annotation
	21. Remove Attribute Annotation
	22. Modify Attribute Annotation
	23. Add Class Annotation
	24. Remove Class Annotation
	25. Modify Class Annotation
	26. Add Parameter Annotation
	27. Remove Parameter Annotation
	28. Modify Parameter Annotation
	29. Add Variable Annotation
	30. Remove Variable Annotation
	31. Modify Variable Annotation
	32. Add Parameter
	33. Remove Parameter
	34. Reorder Parameter
	35. Add Thrown Exception Type
	36. Remove Thrown Exception Type
	37. Change Thrown Exception Type
	38. Change Method Access Modifier
	39. Change Attribute Access Modifier
	40. Replace Attribute with Variable
	41. Add Method Modifier (final, static, abstract, synchronized)
	42. Remove Method Modifier (final, static, abstract, synchronized)
	43. Add Attribute Modifier (final, static, transient, volatile)
	44. Remove Attribute Modifier (final, static, transient, volatile)
	45. Add Variable Modifier (final)
	46. Add Parameter Modifier (final)
	47. Remove Variable Modifier (final)
	48. Remove Parameter Modifier (final)
	49. Change Class Access Modifier
	50. Add Class Modifier (final, static, abstract)
	51. Remove Class Modifier (final, static, abstract)
	52. Change Type Declaration Kind (class, interface, enum, annotation, record)
	53. Move Annotation
	54. Extract Type Alias (TypeScript inline object type to a type alias)
</details>

<details>
<summary>Migrations (8)</summary>

	1. Replace Loop with Pipeline
	2. Replace Anonymous with Lambda
	3. Replace Pipeline with Loop
	4. Merge Catch
	5. Replace Anonymous with Class
	6. Replace Generic With Diamond
	7. Try With Resources
	8. Replace Conditional With Ternary
</details>

<details>
<summary>Test-specific (9)</summary>

	1. Parameterize Test (JUnit 5 @ParameterizedTest with @ValueSource, @CsvSource, @CsvFileSource, @EnumSource, @MethodSource, @ArgumentsSource, @NullSource, @EmptySource, @NullAndEmptySource, or a custom @...Source)
	2. Assert Throws
	3. Assert Timeout
	4. Replace Conditional with Assumption
	5. Extract Fixture
	6. Replace Assertion with Assumption
	7. Replace Ignore with Assumption
	8. Migrate Parameterized Test (JUnit 4 @RunWith(Parameterized.class) to JUnit 5 @ParameterizedTest)
	9. Split Fixture
</details>

<details>
<summary>Elixir-specific (57), from the <a href="https://github.com/lucasvegi/Elixir-Refactorings">catalog of Elixir refactorings</a></summary>

	1. Transform Nested If Into Cond (Transform nested "if" statements into a "cond")
	2. Transform If With Pattern Matching Into Case (Transform "if" statements using pattern matching into a "case")
	3. Transform Negated Unless Into If (Transform "unless" with negated conditions into "if")
	4. Remove Single Pipe (Remove single pipe)
	5. Replace Function Call With Raw Value In Pipeline Start (Replace function call with raw value in a pipeline start)
	6. Replace Enum With Stream (Replace "Enum" collections with "Stream")
	7. Default Value For Absent Key In Map (Default value for an absent key in a Map)
	8. Simplify Check By Using Truthness Condition (Simplifying checks by using truthness condition)
	9. Reduce Boolean Equality Expression (Reducing a boolean equality expression)
	10. Alias Expansion (Alias expansion)
	11. Introduce Pattern Matching Over Parameter (Introduce pattern matching over a parameter)
	12. Function Clauses To Case Clauses (Function clauses to/from case clauses)
	13. Struct Guard To Matching (Struct guard to matching)
	14. Turn Anonymous Into Local Function (Turning anonymous into local functions)
	15. Transform To List Comprehension (Transform to list comprehension)
	16. Nested List Functions To Comprehension (Nested list functions to comprehension)
	17. List Comprehension Simplification (List comprehension simplifications)
	18. Move With Clauses Without Pattern Matching (Moving "with" clauses without pattern matching)
	19. Remove Redundant Last Clause In With (Remove redundant last clause in "with")
	20. Move Expression Out Of Case (Move expression out of case)
	21. Eliminate Single Branch (Eliminate single branch)
	22. Replace Nested Conditional In Case With Guards (Replace a nested conditional in a "case" statement with guards)
	23. Transform List Appends And Subtracts (Transforming list appends and subtracts)
	24. Improve List Appending Performance (Improving list appending performance)
	25. Replace Pipeline With Function (Replace pipeline with a function)
	26. Replace Meta With Normal Function Application (From meta to normal function application)
	27. Remove Unnecessary Length (Remove unnecessary calls to length/1)
	28. Remove Import (Remove import attributes)
	29. Introduce Import (Introduce import)
	30. Add Function Specification (Typing parameters and return values)
	31. Equality Guard To Pattern Matching (Equality guard to pattern matching)
	32. Simplify Guard Sequence (Simplifying guard sequences)
	33. Eliminate Struct Field Access (Struct field access elimination)
	34. Simplify Nested Struct Matching (Simplifying pattern matching with nested structs)
	35. Introduce Enum Map (Introduce Enum.map/2)
	36. Merge Matches Into List Pattern (Merging match expressions into a list pattern)
	37. Remove Nested Conditional In Function Call (Remove nested conditional statements in function calls)
	38. Simplify Ecto Schema Fields (Simplifying Ecto schema fields validation)
	39. Remove Dead Code (Remove dead code)
	40. Introduce Duplicate Definition (Introduce a temporary duplicate definition)
	41. Introduce Overloading (Introduce overloading)
	42. Reuse Static Structure (Static structure reuse)
	43. Widen Definition Scope (Widen or narrow definition scope)
	44. Convert Closure (Closure conversion)
	45. Define Map Subset (Defining a subset of a Map)
	46. Modify Map Keys (Modifying keys in a Map)
	47. Pipeline Using With (Pipeline using "with")
	48. Group Parameters In Tuple (Grouping parameters in tuple)
	49. Inline Macro (Inline macro)
	50. Tuple To Struct (From tuple to struct)
	51. Guards To Conditionals (Converts guards to conditionals)
	52. Add Type Declaration (Add type declarations and contracts)
	53. Introduce Process (Introduce processes)
	54. Add Tag To Messages (Add a tag to messages)
	55. Register Process (Register a process)
	56. Extract Behaviour (Behaviour extraction)
	57. Inline Behaviour (Behaviour inlining)
</details>

# Contributors
* [Nikolaos Tsantalis](https://github.com/tsantalis): Core + APIs
* [Tanzim Hossain Romel](https://github.com/thromel):
   * MCP Server
   * AST diff top-down matcher performance improvement
   * C++ support: Processing of inactive C++ preprocessor declarations, C++ macro expansion source locations
   * UI improvements: Merge commit parent selection, `Viewed` toggle in PR diff
* [Moein Nasr](https://github.com/maorethians): Diff hunk dependency graph + [LLM-assisted code reviewing](https://github.com/maorethians/RefactoringMiner)
* [Antonino Guarraci](https://github.com/antoguarr): C++ support with Eclipse CDT Parser
* [Parsa Hejazi](https://github.com/Pogut): [RefactoringMiner Chrome MV3 extension](https://github.com/Pogut/refactoringminer-action-extension) + [RefactoringMiner PR GitHub Action](https://github.com/Pogut/RefactoringMiner-action)
* [Dimitris Kalaitzidis](https://github.com/dkalaitz): Lang AST infrastructure for multi-language extension
* [Lucas Vegi](https://github.com/lucasvegi): Elixir support — initial version of the refactoring detection for Elixir, including the refactorings of the [Elixir refactoring catalog](https://github.com/lucasvegi/Elixir-Refactorings), developed with Claude (still needs manual validation)
* [Danilo Ferreira e Silva](https://github.com/danilofes): Git repository mining infrastructure + APIs
* [Pouria Alikhani Fard](https://github.com/pouryafard75): [AST diff](https://github.com/pouryafard75/RM-ASTDiff) + [AST diff benchmark](https://github.com/pouryafard75/DiffBenchmark)
* [Victor Veloso](https://github.com/victorgveloso/): [Test-specific refactoring detection](https://github.com/victorgveloso/RefactoringMiner)
* [Pedram Nouri](https://github.com/pedramnoori): [Refactoring purity checker](https://github.com/pedramnoori/RefactoringMiner)
* [Tayeeb Hasan](https://github.com/flozender): [CodeTracker - block tracking](https://github.com/jodavimehran/code-tracker) + [CodeTracker Chrome extension](https://github.com/flozender/CodeTracker-Extension)
* [Mehran Jodavi](https://github.com/jodavimehran): [CodeTracker - method & variable tracking](https://github.com/jodavimehran/code-tracker)
* [Sadegh Aalizadeh](https://github.com/mosaliza): [Refactoring motivation detection](https://github.com/mosaliza/RefactoringMiner)
* [Hassan Mansour](https://github.com/hassanmansour90): [Refactoring Aware Commit Review Chrome extension](https://chrome.google.com/webstore/detail/refactoring-aware-commit/lnloiaibmonmmpnfibfjjlfcddoppmgd)
* [Ameya Ketkar](https://github.com/ameyaKetkar): [Refactoring oracle 2.0 validation](https://github.com/ameyaKetkar/RMinerEvaluationTools)
* [Davood Mazinanian](https://github.com/dmazinanian): [Refactoring oracle web application](http://refactoring.encs.concordia.ca/oracle/) + Refactoring oracle 1.0 validation
* Matin Mansouri: Rename Variable detection + Refactoring oracle 1.0 validation
* Laleh M. Eshkevari: Refactoring oracle 1.0 validation
