# Sourceror

The `lib` folder is [Sourceror](https://github.com/doorgan/sourceror) 1.13.0 (commit 67a8f05), by Dorgan, under the Apache License 2.0 (`LICENSE`).
RefactoringMiner compiles it at the start of the Elixir process that parses Elixir files with the official Elixir parser (`-Drm.elixir.parser=official`).

Changed: `lib/sourceror.ex` no longer reads its documentation from `README.md`, which is not shipped (`@moduledoc false`).
