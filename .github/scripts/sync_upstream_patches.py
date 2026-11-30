#!/usr/bin/env python3
"""Rebuild the feature patch directories after merging Folia upstream.

Run while `git merge --no-commit upstream/ver/26.3.x` is in progress.

Folia's own patches are taken from upstream as-is (their numbers change whenever upstream adds,
removes or reorders patches), and the Vanilife patches are kept where they were relative to them:
each Vanilife patch stays right after the upstream patch it followed before. Everything is then
renumbered from 0001 so paperweight applies them in that order.

This replaces git's merge of these directories, which cannot follow renumbered patches and
produces rename/rename conflicts or two patches with the same number.

Usage: sync_upstream_patches.py <old upstream> <new upstream> <ours>
  old upstream  the upstream commit merged last time (merge base)
  new upstream  the upstream commit being merged
  ours          our branch before the merge
"""

import re
import shutil
import subprocess
import sys
from pathlib import Path

PATCH = re.compile(r"^(?P<dir>.+-patches/features)/(?P<num>\d{4})-(?P<name>.+\.patch)$")
END = object()


def git(*args: str) -> bytes:
    return subprocess.run(["git", *args], check=True, capture_output=True).stdout


def patches(ref: str) -> dict[str, list[tuple[str, str]]]:
    """Feature patches in a commit: directory -> [(name without number, blob)] in apply order."""
    result: dict[str, list[tuple[str, str]]] = {}
    for line in git("ls-tree", "-r", ref).decode().splitlines():
        meta, path = line.split("\t", 1)
        match = PATCH.match(path)
        if match:
            result.setdefault(match["dir"], []).append((match["num"], match["name"], meta.split()[2]))
    return {d: [(name, blob) for _, name, blob in sorted(entries)] for d, entries in result.items()}


def main() -> int:
    old_upstream, new_upstream, ours = sys.argv[1:4]
    old_up, new_up, our = patches(old_upstream), patches(new_upstream), patches(ours)
    errors = []

    for directory in sorted(set(new_up) | set(our)):
        old_blobs = dict(old_up.get(directory, []))
        upstream = new_up.get(directory, [])
        upstream_names = {name for name, _ in upstream}

        # Vanilife patches, grouped by the upstream patch they follow (None = before all of them).
        groups: dict[object, list[tuple[str, str]]] = {}
        anchor: object = None
        for name, blob in our.get(directory, []):
            if name in old_blobs:
                if blob != old_blobs[name]:
                    errors.append(f"{directory}/{name}: upstream patch was modified on our side")
                anchor = name
                continue
            if name in upstream_names:
                errors.append(f"{directory}/{name}: upstream added a patch with the same name as ours")
                continue
            groups.setdefault(anchor if anchor is None or anchor in upstream_names else END, []).append((name, blob))

        ordered = list(groups.get(None, []))
        for name, blob in upstream:
            ordered.append((name, blob))
            ordered.extend(groups.get(name, []))
        ordered.extend(groups.get(END, []))

        if errors:
            continue

        git("rm", "-r", "-q", "--cached", "--ignore-unmatch", "--", directory)
        shutil.rmtree(directory, ignore_errors=True)
        Path(directory).mkdir(parents=True)
        for number, (name, blob) in enumerate(ordered, start=1):
            Path(directory, f"{number:04d}-{name}").write_bytes(git("cat-file", "blob", blob))
        git("add", "--", directory)
        print(f"{directory}: {len(upstream)} upstream + {len(ordered) - len(upstream)} Vanilife patches")

    for error in errors:
        print(f"::error::{error}")
    return 1 if errors else 0


if __name__ == "__main__":
    sys.exit(main())
