#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.13"
# dependencies = []
# ///
# ─── How to run ───
# Install uv if needed: https://docs.astral.sh/uv/getting-started/installation/
# Run from repository root:
#   uv run --python 3.13 python -m tools.blockbench.normalize_geckolib_animations --input <file> --output <file>
# ``--input`` and ``--output`` may name the same file.
# ──────────────────
"""Normalize legacy GeckoLib animation pre/post keyframes in a JSON file.

Only ``animations -> bones -> rotation/position/scale`` keyframe nodes are
rewritten; Molang strings, axis values, metadata, loop/duration and events are
preserved verbatim.  See ``tools.blockbench.shared.animation_keyframes`` for the
GeckoLib 5.5.3 baking contract.
"""
from __future__ import annotations

import argparse
import json
from pathlib import Path

from tools.blockbench.shared.animation_keyframes import normalize_animation_document
from tools.blockbench.shared.json_model import as_object, parse_json


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "--input", required=True, type=Path, help="GeckoLib animation JSON to read"
    )
    parser.add_argument(
        "--output",
        required=True,
        type=Path,
        help="destination JSON (may equal --input)",
    )
    args = parser.parse_args()

    source = args.input.read_text(encoding="utf-8")
    document = as_object(parse_json(source, str(args.input)), str(args.input))
    normalized = as_object(
        normalize_animation_document(document), str(args.input)
    )
    args.output.parent.mkdir(parents=True, exist_ok=True)
    _ = args.output.write_text(
        json.dumps(normalized, ensure_ascii=False, indent=2) + "\n",
        encoding="utf-8",
    )


if __name__ == "__main__":
    main()
