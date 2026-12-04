# Parses Elixir files with the official Elixir parser, through Sourceror, for RefactoringMiner.
#
# Usage: elixir refactoringminer_ast.exs <the folder of Sourceror>
#
# It prints READY once Sourceror is compiled. Then, for each file, it reads a line with the length of the file in bytes,
# then the file, and prints one line of JSON: {"ok":true,"ast":<node>} or {"ok":false,"error":"<message>"}.
# A node is the ElixirNode of RefactoringMiner as JSON: k kind, v value, s and e its start and end as [line, column]
# (columns counted in characters, end exclusive), r receiver, c children, b body, g guard, p parens, a anonymous,
# cl clauses, d the sections of a do block as [[name, block], ...], ds the start of its do keyword, i the interpolations.

[sourceror_dir] = System.argv()

# the parenthesized expressions of the hand-written parser need the parens metadata of Elixir 1.18
unless Version.match?(System.version(), ">= 1.18.0") do
  IO.puts("ERROR Elixir 1.18 or later is required, found " <> System.version())
  System.halt(1)
end

:io.setopts(:standard_io, encoding: :latin1)
Code.put_compiler_option(:ignore_module_conflict, true)
{:ok, _, _} = Kernel.ParallelCompiler.compile(Path.wildcard(Path.join(sourceror_dir, "lib/**/*.ex")), return_diagnostics: true)

defmodule RefactoringMiner.JSON do
  @moduledoc false

  def encode(nil), do: "null"
  def encode(true), do: "true"
  def encode(false), do: "false"
  def encode(n) when is_integer(n), do: Integer.to_string(n)
  def encode(s) when is_binary(s), do: [?", escape(s, []), ?"]
  def encode(list) when is_list(list), do: [?[, list |> Enum.map(&encode/1) |> Enum.intersperse(?,), ?]]

  def encode(%{} = map) do
    [?{, map |> Enum.map(fn {k, v} -> [encode(to_string(k)), ?:, encode(v)] end) |> Enum.intersperse(?,), ?}]
  end

  defp escape(<<>>, acc), do: Enum.reverse(acc)
  defp escape(<<?", rest::binary>>, acc), do: escape(rest, ["\\\"" | acc])
  defp escape(<<?\\, rest::binary>>, acc), do: escape(rest, ["\\\\" | acc])
  defp escape(<<?\n, rest::binary>>, acc), do: escape(rest, ["\\n" | acc])
  defp escape(<<?\r, rest::binary>>, acc), do: escape(rest, ["\\r" | acc])
  defp escape(<<?\t, rest::binary>>, acc), do: escape(rest, ["\\t" | acc])

  defp escape(<<c, rest::binary>>, acc) when c < 0x20,
    do: escape(rest, [:io_lib.format("\\u~4.16.0B", [c]) | acc])

  defp escape(<<c, rest::binary>>, acc), do: escape(rest, [c | acc])
end

defmodule RefactoringMiner.AST do
  @moduledoc false

  @binary ~w(= + - * / ++ -- +++ --- .. <> // ** == != === !== =~ < > <= >= |> <<< >>> <<~ ~>> <~ ~> <~> <|> in || ||| or && &&& and :: | => <- \\\\ when ^^^)a
  @unary ~w(- + ! ^ not ~~~)a

  defmodule Unsupported do
    defexception [:message]
  end

  def parse(source) do
    case Sourceror.parse_string(source) do
      {:ok, ast} ->
        root = block(ast)
        {:ok, Map.merge(root, %{"s" => [1, 1], "e" => nil})}

      {:error, error} ->
        {:error, message(error)}
    end
  rescue
    e in Unsupported -> {:error, "unsupported: " <> e.message}
    e -> {:error, "conversion: " <> Exception.message(e)}
  end

  defp message({meta, message, token}) when is_list(meta),
    do: "line #{meta[:line]}: #{message_text(message)}#{token}"

  defp message(other), do: inspect(other)

  defp message_text({a, b}), do: "#{a}#{b}"
  defp message_text(text), do: to_string(text)

  # ------------------------------------------------------------- positions

  defp pos(nil), do: nil
  defp pos(keyword), do: [keyword[:line], keyword[:column]]

  # Sourceror 1.13 ends a multiline sigil after the column of its start, so its end comes from its last line
  defp range({sigil, meta, [{:<<>>, _, segments}, modifiers]} = node) when is_atom(sigil) and is_list(meta) and is_list(modifiers) do
    last = List.last(segments)

    with "sigil_" <> _ <- Atom.to_string(sigil),
         delimiter when delimiter not in [nil, ~s("""), "'''"] <- meta[:delimiter],
         true <- is_binary(last) and String.contains?(last, "\n"),
         {s, _} <- sourceror_range(node),
         false <- is_nil(s) do
      lines = segments |> Enum.filter(&is_binary/1) |> Enum.join() |> String.split("\n")
      [line, _] = s
      {s, [line + length(lines) - 1, String.length(List.last(lines)) + 2 + length(modifiers)]}
    else
      _ -> sourceror_range(node)
    end
  end

  defp range(node), do: sourceror_range(node)

  defp sourceror_range(node) do
    case Sourceror.get_range(node) do
      %{start: s, end: e} -> with_parens(node, {pos(s), pos(e)})
      _ -> fallback_range(node)
    end
  rescue
    _ -> fallback_range(node)
  end

  # a parenthesized expression spans its parentheses, as in the hand-written parser
  defp with_parens({_, meta, _}, {s, e}) when is_list(meta) do
    case meta[:parens] do
      [_ | _] = parens ->
        open = if parens[:line], do: [parens[:line], parens[:column]], else: nil
        close = if is_list(parens[:closing]), do: [parens[:closing][:line], parens[:closing][:column] + 1], else: nil
        {earliest(s, open), latest(e, close)}

      _ ->
        {s, e}
    end
  end

  defp with_parens(_, range), do: range

  defp earliest(nil, b), do: b
  defp earliest(a, nil), do: a
  defp earliest(a, b), do: if(compare(a, b) == :gt, do: b, else: a)
  defp latest(nil, b), do: b
  defp latest(a, nil), do: a
  defp latest(a, b), do: if(compare(a, b) == :lt, do: b, else: a)

  defp fallback_range({_, meta, _} = node) when is_list(meta) do
    p = if meta[:line], do: [meta[:line], meta[:column]], else: nil
    with_parens(node, {p, p})
  end

  defp fallback_range(_), do: {nil, nil}

  defp node(kind, ast, fields \\ %{}) do
    {s, e} = range(ast)
    Map.merge(%{"k" => kind, "s" => s, "e" => e}, fields)
  end

  defp span(kind, first, last, fields) do
    {s, _} = range(first)
    {_, e} = range(last)
    Map.merge(%{"k" => kind, "s" => s, "e" => e}, fields)
  end

  # ------------------------------------------------------------- blocks and clauses

  # the statements of a block, i.e., the file, a do section or the body of a clause
  defp block({:__block__, meta, stmts} = ast) when is_list(stmts) and is_list(meta) do
    if literal_wrapper?(ast), do: block_of([ast]), else: block_of(stmts)
  end

  defp block(clauses) when is_list(clauses) do
    if clauses != [] and Enum.all?(clauses, &match?({:->, _, _}, &1)) do
      %{"k" => "BLOCK", "cl" => true, "c" => Enum.map(clauses, &clause/1)} |> spanned()
    else
      block_of(clauses)
    end
  end

  defp block(other), do: block_of([other])

  defp block_of(stmts) do
    %{"k" => "BLOCK", "c" => Enum.map(stmts, &conv/1)} |> spanned()
  end

  # a block spans from its first child to its last, as in the hand-written parser
  defp spanned(%{"c" => [first | _] = children} = block),
    do: Map.merge(block, %{"s" => first["s"], "e" => List.last(children)["e"]})

  defp spanned(block), do: Map.merge(block, %{"s" => nil, "e" => nil})

  defp clause({:->, meta, [args, body]} = ast) do
    {patterns, guard} =
      case args do
        [{:when, _, when_args}] when is_list(when_args) and when_args != [] ->
          {Enum.drop(when_args, -1), List.last(when_args)}

        _ ->
          {args, nil}
      end

    body = block(body)
    children = items(patterns)
    {_, arrow_end} = range(ast)
    arrow = [meta[:line], meta[:column]]
    start = if children == [], do: arrow, else: hd(children)["s"]
    body = if body["s"] == nil, do: Map.merge(body, %{"s" => [meta[:line], meta[:column] + 2], "e" => [meta[:line], meta[:column] + 2]}), else: body

    %{"k" => "CLAUSE", "s" => start, "e" => body["e"] || arrow_end, "c" => children, "b" => body}
    |> put("g", guard && conv(guard))
  end

  # ------------------------------------------------------------- expressions

  defp literal_wrapper?({:__block__, meta, [x]}) when is_list(meta) do
    not match?({_, _, _}, x) and
      (is_atom(x) or is_number(x) or is_binary(x) or is_list(x) or match?({_, _}, x))
  end

  defp literal_wrapper?(_), do: false

  # clauses in parentheses, i.e., the type (module -> term), span the parentheses
  def conv({:__block__, meta, [[{:->, _, _} | _] = clauses]} = ast) when is_list(meta),
    do: conv(clauses) |> Map.delete("pw") |> Map.merge(range_map(ast))

  # parentheses around a single expression without positions, i.e., &(!valid?(&1)): the expression
  def conv({:__block__, meta, [{_, _, _} = x]} = ast) when is_list(meta) do
    if meta[:line], do: Map.merge(block(ast), range_map(ast)), else: conv(x)
  end

  def conv({:__block__, meta, [x]} = ast) when is_list(meta) do
    if literal_wrapper?(ast), do: literal(ast, x, meta), else: Map.merge(block(ast), range_map(ast))
  end

  def conv({:__block__, _, stmts} = ast) when is_list(stmts), do: Map.merge(block(ast), range_map(ast))

  # an alias on an expression, i.e., foo.Foo or unquote(m).Bar, is a chain of calls, as in the hand-written parser
  def conv({:__aliases__, _, [first | names]} = ast) when not is_atom(first) do
    if special_var?(first) do
      alias_node(ast)
    else
      {s, _} = range(ast)

      Enum.reduce(names, conv(first), fn name, receiver ->
        %{"k" => "CALL", "v" => Atom.to_string(name), "r" => receiver, "s" => s, "e" => nil}
      end)
    end
  end

  def conv({:__aliases__, _, _} = ast), do: alias_node(ast)

  # __MODULE__.Foo is an alias
  defp special_var?({name, _, ctx}) when is_atom(name) and is_atom(ctx), do: String.starts_with?(Atom.to_string(name), "__")
  defp special_var?(_), do: false

  defp alias_node({:__aliases__, _, parts} = ast) do
    names =
      Enum.map(parts, fn
        name when is_atom(name) -> Atom.to_string(name)
        {name, _, ctx} when is_atom(name) and is_atom(ctx) -> Atom.to_string(name)
        other -> raise Unsupported, message: "alias part #{inspect(other, limit: 3)}"
      end)

    node("ALIAS", ast, %{"v" => Enum.join(names, ".")})
  end

  def conv({:.., _, []} = ast), do: node("VAR", ast, %{"v" => ".."})

  def conv({name, _, ctx} = ast) when is_atom(name) and is_atom(ctx), do: node("VAR", ast, %{"v" => Atom.to_string(name)})

  def conv({:fn, _, clauses} = ast), do: node("FN", ast, %{"c" => Enum.map(clauses, &clause/1)})

  def conv({:%{}, _, [{:|, _, [map, entries]}]} = ast),
    do: node("MAP", ast, %{"r" => conv(map), "c" => entries(entries)})

  def conv({:%{}, _, entries} = ast), do: node("MAP", ast, %{"c" => entries(entries)})

  def conv({:%, _, [name, {:%{}, _, map_entries}]} = ast) do
    struct_name = conv(name)
    # %__MODULE__{} names a module, as an alias
    struct_name = if struct_name["k"] == "VAR" and String.starts_with?(struct_name["v"], "__"), do: Map.put(struct_name, "k", "ALIAS"), else: struct_name

    children =
      case map_entries do
        [{:|, _, [updated, kv]}] ->
          u = conv(updated)
          [Map.merge(%{"k" => "BINARY", "v" => "|", "c" => [u]}, %{"s" => u["s"], "e" => u["e"]}) | entries(kv)]

        _ ->
          entries(map_entries)
      end

    node("STRUCT", ast, %{"v" => struct_name["v"], "r" => struct_name, "c" => children})
  end

  def conv({:{}, _, elements} = ast), do: node("TUPLE", ast, %{"c" => items(elements)})

  def conv({:<<>>, meta, segments} = ast) do
    if meta[:delimiter],
      do: node("STRING", ast, %{"i" => interpolations(segments)}),
      else: node("BITSTRING", ast, %{"c" => Enum.map(segments, &conv/1)})
  end

  # an interpolated atom, i.e., :"#{name}_path"
  def conv({{:., _, [:erlang, :binary_to_atom]}, meta, [{:<<>>, _, segments}, :utf8]} = ast) when is_list(meta) do
    if meta[:delimiter],
      do: node("ATOM", ast, %{"i" => interpolations(segments)}),
      else: call(ast)
  end

  # an interpolated charlist, i.e., 'a#{b}c'
  def conv({{:., _, [List, :to_charlist]}, meta, [segments]} = ast) when is_list(segments) do
    if meta[:delimiter],
      do: node("CHARLIST", ast, %{"i" => interpolations(segments)}),
      else: call(ast)
  end

  def conv({sigil, _, [{:<<>>, _, _}, modifiers]} = ast) when is_atom(sigil) and is_list(modifiers) do
    if String.starts_with?(Atom.to_string(sigil), "sigil_"), do: node("SIGIL", ast), else: call(ast)
  end

  def conv({:@, _, [{name, _, args}]} = ast) when is_atom(name) do
    children = if is_list(args) and args != [], do: [conv(hd(args))], else: []
    node("ATTRIBUTE", ast, %{"v" => Atom.to_string(name), "c" => children})
  end

  def conv({:&, _, [{:__block__, _, [n]}]} = ast) when is_integer(n), do: node("CAPTURE_ARG", ast)
  def conv({:&, _, [n]} = ast) when is_integer(n), do: node("CAPTURE_ARG", ast)
  def conv({:&, _, [x]} = ast), do: node("UNARY", ast, %{"v" => "&", "c" => [conv(x)]})

  # a not in b
  def conv({:not, meta, [{:in, _, [a, b]}]} = ast) do
    {as, _} = range(a)
    not_at = [meta[:line], meta[:column]]

    if as != nil and compare(as, not_at) == :lt,
      do: span("BINARY", a, b, %{"v" => "not in", "c" => [conv(a), conv(b)]}),
      else: node("UNARY", ast, %{"v" => "not", "c" => [conv({:in, meta, [a, b]})]})
  end

  # the rest of a list in a query, i.e., [s, ...]
  def conv({:..., _, []} = ast), do: node("VAR", ast, %{"v" => "..."})

  def conv({:"..//", _, [a, b, c]} = ast) do
    # as the hand-written parser reads it: a..(b//c)
    step = span("BINARY", b, c, %{"v" => "//", "c" => [conv(b), conv(c)]})
    node("BINARY", ast, %{"v" => "..", "c" => [conv(a), step]})
  end

  def conv({op, _, [x]} = ast) when op in @unary, do: node("UNARY", ast, %{"v" => Atom.to_string(op), "c" => [conv(x)]})

  def conv({op, _, [l, r]} = ast) when op in @binary do
    right = if op == :| and keywords?(r), do: keyword_list(r), else: conv(r)
    node("BINARY", ast, %{"v" => Atom.to_string(op), "c" => [conv(l), right]})
  end

  # subject[key]: the module is the bare atom Access, as Access.get(subject, key) is written with an alias
  # (Elixir 1.17 adds from_brackets: true to its metadata, which older versions lack)
  def conv({{:., _, [Access, :get]}, _, [subject, key]} = ast),
    do: node("ACCESS", ast, %{"r" => conv(subject), "c" => [conv(key)]})

  def conv({_, _, args} = ast) when is_list(args), do: call(ast)

  # an atom or a list outside a literal block, i.e., the keyword list of @moduletag skip: true; its position comes from its tokens
  def conv(atom) when is_atom(atom), do: %{"k" => "ATOM", "v" => inspect(atom), "s" => nil, "e" => nil}

  # clauses in parentheses, i.e., the type (module -> term)
  def conv([{:->, _, _} | _] = list) do
    if Enum.all?(list, &match?({:->, _, _}, &1)),
      do: %{"k" => "BLOCK", "cl" => true, "pw" => true, "c" => Enum.map(list, &clause/1)} |> spanned(),
      else: raise(Unsupported, message: "clauses mixed with expressions")
  end

  def conv(list) when is_list(list) do
    if keywords?(list),
      do: keyword_list(list),
      else: %{"k" => "LIST", "c" => items(list)} |> spanned()
  end

  def conv(other), do: raise(Unsupported, message: inspect(other, limit: 5))

  defp range_map(ast) do
    {s, e} = range(ast)
    if s, do: %{"s" => s, "e" => e}, else: %{}
  end

  defp compare([l1, c1], [l2, c2]) do
    cond do
      l1 < l2 or (l1 == l2 and c1 < c2) -> :lt
      l1 == l2 and c1 == c2 -> :eq
      true -> :gt
    end
  end

  defp literal(ast, x, meta) do
    cond do
      x in [true, false] -> node("BOOL", ast, %{"v" => Atom.to_string(x)})
      x == nil -> node("NIL", ast, %{"v" => "nil"})
      is_atom(x) -> node("ATOM", ast)
      is_number(x) and is_binary(meta[:token]) and String.starts_with?(meta[:token], "?") -> node("CHAR", ast)
      is_number(x) -> node("NUMBER", ast)
      is_binary(x) -> node("STRING", ast, %{"i" => []})
      is_list(x) and meta[:delimiter] != nil -> node("CHARLIST", ast, %{"i" => []})
      is_list(x) -> node("LIST", ast, %{"c" => items(x)})
      match?({_, _}, x) -> node("TUPLE", ast, %{"c" => items(Tuple.to_list(x))})
    end
  end

  defp interpolations(segments) do
    for {:"::", _, [{{:., _, [Kernel, :to_string]}, _, [expr]}, _]} <- segments, do: conv(expr)
  end

  # ------------------------------------------------------------- calls

  defp call({callee, meta, args} = ast) do
    {args, sections} =
      # a do block: its keys carry no keyword format, i.e., do, else, rescue
      if meta[:do] != nil and meta[:end] != nil and args != [] and is_list(List.last(args)),
        do: {Enum.drop(args, -1), List.last(args)},
        else: {args, nil}

    base =
      case callee do
        {:., _, [receiver, name]} when is_atom(name) ->
          v = Atom.to_string(name)
          {call_start, _} = range(ast)
          # an Erlang module, i.e., :erlang.foo(), is a bare atom without a position
          r = if is_atom(receiver), do: %{"k" => "ATOM", "v" => inspect(receiver), "s" => call_start, "e" => call_start}, else: conv(receiver)
          # a multi alias, i.e., alias A.{B, C}, has braces, not parentheses
          %{"v" => v, "r" => r, "p" => v != "{}" and meta[:closing] != nil}

        {:., _, [fun]} ->
          r = conv(fun)
          %{"v" => if(r["k"] == "VAR", do: r["v"], else: "fun"), "r" => r, "a" => true, "p" => true}

        name when is_atom(name) ->
          %{"v" => Atom.to_string(name), "p" => meta[:closing] != nil}

        {_, _, _} ->
          r = conv(callee)
          %{"v" => r["v"], "r" => r, "a" => true, "p" => true}

        other ->
          raise Unsupported, message: "callee #{inspect(other, limit: 3)}"
      end

    fields = Map.put(base, "c", items(args))

    fields =
      if sections do
        d =
          Enum.map(sections, fn {key, body} ->
            name = keyword_name(key)
            b = block(body)
            b = if b["s"] == nil, do: Map.merge(b, %{"s" => key_end(key, name), "e" => key_end(key, name)}), else: b
            [name, b]
          end)

        Map.merge(fields, %{"d" => d, "ds" => pos(meta[:do])})
      else
        fields
      end

    node("CALL", ast, fields)
  end

  defp key_end({:__block__, meta, [_]}, name), do: [meta[:line], (meta[:column] || 0) + String.length(name)]
  defp key_end(_, _), do: nil

  # ------------------------------------------------------------- lists, keywords and maps

  defp keyword_key?({:__block__, meta, [atom]}) when is_atom(atom) and is_list(meta), do: meta[:format] == :keyword
  defp keyword_key?({:<<>>, meta, _}) when is_list(meta), do: meta[:format] == :keyword
  # an interpolated key, i.e., "#{name}": value
  defp keyword_key?({{:., _, [:erlang, :binary_to_atom]}, meta, _}) when is_list(meta), do: meta[:format] == :keyword
  defp keyword_key?(_), do: false

  defp keywords?(list) when is_list(list), do: list != [] and Enum.all?(list, &match?({k, _} when not is_list(k), &1)) and Enum.all?(list, fn {k, _} -> keyword_key?(k) end)
  defp keywords?({:__block__, meta, [list]}) when is_list(list) and is_list(meta), do: keywords?(list)
  defp keywords?(_), do: false

  defp keyword_name({:__block__, _, [atom]}) when is_atom(atom), do: Atom.to_string(atom)
  # an interpolated key takes its text from its token
  defp keyword_name(_), do: nil

  defp pair({key, value}) do
    v = conv(value)
    {s, _} = range(key)
    %{"k" => "KW_PAIR", "b" => v, "s" => s, "e" => v["e"]} |> put("v", keyword_name(key))
  end

  defp keyword_list({:__block__, _, [list]}) when is_list(list), do: keyword_list(list)

  defp keyword_list(list) do
    pairs = Enum.map(list, &pair/1)
    %{"k" => "KW_LIST", "c" => pairs, "s" => hd(pairs)["s"], "e" => List.last(pairs)["e"]}
  end

  # the elements of a list, a tuple or the arguments of a call, with a run of keyword pairs as a KW_LIST
  defp items(elements) do
    {done, run} =
      Enum.reduce(elements, {[], []}, fn element, {done, run} ->
        if match?({k, _} when not is_list(k), element) and keyword_key?(elem(element, 0)),
          do: {done, [element | run]},
          else: {flush(done, run) ++ [unwrap_args(element)], []}
      end)

    flush(done, run)
  end

  # the trailing keyword list of a call without brackets, i.e., foo(a, b: 1), is a list of pairs in the AST
  defp unwrap_args(element) do
    if is_list(element) and keywords?(element), do: keyword_list(element), else: conv(element)
  end

  defp flush(done, []), do: done
  defp flush(done, run), do: done ++ [keyword_list(Enum.reverse(run))]

  # the entries of a map, keyword pairs as KW_PAIR and the others as BINARY =>
  defp entries({:__block__, _, [list]}) when is_list(list), do: entries(list)

  defp entries(list) when is_list(list) do
    Enum.flat_map(list, fn
      {key, value} ->
        if keyword_key?(key) do
          [pair({key, value})]
        else
          k = conv(key)
          v = conv(value)
          [%{"k" => "BINARY", "v" => "=>", "c" => [k, v], "s" => k["s"], "e" => v["e"]}]
        end

      other ->
        [conv(other)]
    end)
  end

  defp put(map, _key, nil), do: map
  defp put(map, key, value), do: Map.put(map, key, value)
end

defmodule RefactoringMiner.Loop do
  @moduledoc false

  def run do
    case IO.binread(:stdio, :line) do
      line when is_binary(line) ->
        size = line |> String.trim() |> String.to_integer()
        source = if size == 0, do: "", else: IO.binread(:stdio, size)

        response =
          case RefactoringMiner.AST.parse(source) do
            {:ok, ast} -> ["{\"ok\":true,\"ast\":", RefactoringMiner.JSON.encode(ast), "}"]
            {:error, message} -> ["{\"ok\":false,\"error\":", RefactoringMiner.JSON.encode(message), "}"]
          end

        IO.binwrite(:stdio, [response, ?\n])
        run()

      _ ->
        :ok
    end
  end
end

IO.binwrite(:stdio, "READY\n")
RefactoringMiner.Loop.run()
