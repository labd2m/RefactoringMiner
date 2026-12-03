#!/bin/bash
# Runs RefactoringMiner on the Elixir files of the last 1000 commits of each repository given, one at a time,
# with ElixirRunner.java, and writes <name>.json and <name>.log for each in the current folder.
# Usage, after ./gradlew installDist in the root of RefactoringMiner:
#   documentation/elixir-benchmark/run.sh /path/to/phoenix /path/to/ecto ...
here=$(cd "$(dirname "$0")" && pwd)
root=$(cd "$here/../.." && pwd)
CP="$root/build/install/RefactoringMiner/lib/*"
for repo in "$@"; do
  name=$(basename "$repo")
  git -C "$repo" rev-list --max-count=1000 HEAD > "$name.commits"
  java -Xmx4g -cp "$CP" "$here/ElixirRunner.java" "$repo" "$name.commits" "$name.json" 300 > "$name.log" 2>&1
  grep FINISHED "$name.log" | sed "s/^/$name /"
done
