#!/bin/bash
# Runs RefactoringMiner on the Elixir files of the last 1000 commits of each repository given, one at a time,
# with ElixirRunner.java, and writes <name>.json and <name>.log for each in the current folder.
# Usage, after ./gradlew installDist in the root of RefactoringMiner:
#   documentation/elixir-benchmark/run.sh /path/to/phoenix /path/to/ecto ...
# With RM_ELIXIR_PARSER=official, the official Elixir parser reads the files (Elixir 1.18 or later on the PATH),
# and the counts of each parser are written to <name>.stats.json.
here=$(cd "$(dirname "$0")" && pwd)
root=$(cd "$here/../.." && pwd)
CP="$root/build/install/RefactoringMiner/lib/*"
for repo in "$@"; do
  name=$(basename "$repo")
  git -C "$repo" rev-list --max-count=1000 HEAD > "$name.commits"
  stats=""
  [ "$RM_ELIXIR_PARSER" = "official" ] && stats="-Drm.elixir.parser.stats=$name.stats.json"
  java -Xmx4g $stats -cp "$CP" "$here/ElixirRunner.java" "$repo" "$name.commits" "$name.json" 300 > "$name.log" 2>&1
  grep FINISHED "$name.log" | sed "s/^/$name /"
done
