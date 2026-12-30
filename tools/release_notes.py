#!/usr/bin/env python3
"""The GitHub release notes for a tag: its section of CHANGELOG.md, with which jar to take.

    python3 tools/release_notes.py v0.12.0

Fails when the changelog has no section for the tag, so a release never goes out with commit messages for notes.
"""
import re
import sys
from pathlib import Path


def section(changelog, tag):
    """The heading's title and the text of the tag's section, up to the next version's heading."""
    m = re.search(r"^## " + re.escape(tag) + r"(?![\w.])([^\n]*)\n(.*?)(?=^## |\Z)", changelog, re.S | re.M)
    if not m or not m.group(2).strip():
        sys.exit(f"CHANGELOG.md has no section for {tag}")
    return m.group(1), m.group(2).strip()


def main():
    tag = sys.argv[1]
    _, text = section((Path(__file__).parent.parent / "CHANGELOG.md").read_text(encoding="utf-8"), tag)
    v = tag.removeprefix("v")
    print(f"""Take the one jar for your Minecraft version and mod loader:

| | Fabric (with Fabric API) | NeoForge |
|---|---|---|
| **Minecraft 26.3** | `wildcatter-fabric-{v}+26.3.jar` | `wildcatter-neoforge-{v}+26.3.jar` |
| **Minecraft 26.4 and 26.4.1** | `wildcatter-fabric-{v}+26.4.jar` | `wildcatter-neoforge-{v}+26.4.jar` |

**Kits:** unzip `wildcatter_kit.zip` into a world's `datapacks` folder and run `/reload`.

{text}""")


if __name__ == "__main__":
    main()
