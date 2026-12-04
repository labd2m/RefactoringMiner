#!/usr/bin/env python3
"""Writes every version of the Elixir files (.ex and .exs, outside deps) that the commits of the benchmark changed,
before and after each commit, once per distinct content, as <out>/<repository>/<xx>/<blob>_<file name>, for ParserDiff.java.
Usage: file_versions.py <out> /path/to/phoenix:phoenix.commits /path/to/ecto:ecto.commits ...
(the .commits files are the ones run.sh writes: one commit per line)"""
import os, subprocess, sys

out = sys.argv[1]
seen = set()
for argument in sys.argv[2:]:
    repo, commits = argument.rsplit(':', 1)
    name = os.path.basename(os.path.realpath(repo))
    blobs = []
    for commit in open(commits).read().split():
        diff = subprocess.run(['git', '-C', repo, 'diff-tree', '-r', '--no-commit-id', '-m', '--first-parent', '--raw', commit],
                              capture_output=True, text=True).stdout
        for line in diff.splitlines():
            meta, path = line.split('\t', 1)
            path = path.split('\t')[-1]
            if not path.endswith(('.ex', '.exs')) or '/deps/' in path or path.startswith('deps/'):
                continue
            fields = meta.split()
            for blob in (fields[2], fields[3]):
                if set(blob) != {'0'}:
                    blobs.append((blob, path))
    cat = subprocess.Popen(['git', '-C', repo, 'cat-file', '--batch'], stdin=subprocess.PIPE, stdout=subprocess.PIPE)
    count = 0
    for blob, path in blobs:
        if blob in seen:
            continue
        seen.add(blob)
        cat.stdin.write((blob + '\n').encode())
        cat.stdin.flush()
        header = cat.stdout.readline().split()
        if header[1] == b'missing':
            continue
        data = cat.stdout.read(int(header[2]))
        cat.stdout.read(1)
        folder = os.path.join(out, name, blob[:2])
        os.makedirs(folder, exist_ok=True)
        with open(os.path.join(folder, blob + '_' + os.path.basename(path)), 'wb') as f:
            f.write(data)
        count += 1
    cat.stdin.close()
    cat.wait()
    print(name, count)
