#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.13"
# dependencies = []
# ///
"""Rename Blockbench entity structure fields using a UUID-keyed profile."""

from __future__ import annotations

import argparse
import json
import sys
import uuid as uuidlib
from dataclasses import dataclass
from pathlib import Path
from typing import Final, Literal, TypeAlias, cast

from tools.blockbench.shared.json_model import (
    JsonObject,
    JsonValue,
    ModelFormatError,
    as_object,
    as_string,
    parse_json,
)

Direction: TypeAlias = Literal["artist", "runtime"]
Section: TypeAlias = Literal["groups", "elements", "animations"]

SECTIONS: Final[tuple[Section, ...]] = ("groups", "elements", "animations")
MAX_REPORTED_ERRORS: Final = 30


class ConversionError(Exception):
    def __init__(self, message: str) -> None:
        super().__init__(message)
        self.message = message


@dataclass(frozen=True, slots=True)
class NamePair:
    runtime: str
    artist: str

    def target(self, direction: Direction) -> str:
        return self.runtime if direction == "runtime" else self.artist


@dataclass(frozen=True, slots=True)
class Profile:
    groups: dict[str, NamePair]
    elements: dict[str, NamePair]
    animations: dict[str, NamePair]


def _read_object(path: Path) -> JsonObject:
    try:
        text = path.read_text(encoding="utf-8")
    except (OSError, UnicodeError) as exc:
        raise ConversionError(f"cannot read {path}: {exc}") from exc
    try:
        return as_object(parse_json(text), str(path))
    except json.JSONDecodeError as exc:
        raise ConversionError(
            f"invalid JSON in {path}: line {exc.lineno}, column {exc.colno}: {exc.msg}"
        ) from exc
    except ModelFormatError as exc:
        raise ConversionError(str(exc)) from exc


def _uuid_key(value: JsonValue, location: str) -> str:
    if not isinstance(value, str):
        raise ConversionError(f"{location}: expected a UUID string")
    try:
        return str(uuidlib.UUID(value))
    except ValueError as exc:
        raise ConversionError(f"{location}: invalid UUID {value!r}") from exc


def load_profile(path: Path) -> Profile:
    root = _read_object(path)
    version = root.get("format", 1)
    if version != 1:
        raise ConversionError(f"{path}: unsupported profile format {version!r}; expected 1")

    parsed: dict[Section, dict[str, NamePair]] = {}
    for section in SECTIONS:
        raw_section = root.get(section)
        if raw_section is None:
            raise ConversionError(f"{path}: missing '{section}' section")
        pairs: dict[str, NamePair] = {}
        for raw_key, raw_pair in as_object(raw_section, f"{path}.{section}").items():
            location = f"{path}.{section}[{raw_key!r}]"
            key = _uuid_key(raw_key, f"{location}.uuid")
            if key in pairs:
                raise ConversionError(f"{location}: duplicate UUID after normalization")
            pair_object = as_object(raw_pair, location)
            runtime = as_string(pair_object.get("runtime"), f"{location}.runtime")
            artist = as_string(pair_object.get("artist"), f"{location}.artist")
            if not runtime.strip():
                raise ConversionError(f"{location}.runtime: name cannot be empty")
            if not runtime.isascii():
                raise ConversionError(f"{location}.runtime: production name must be ASCII: {runtime!r}")
            if not artist.strip():
                raise ConversionError(f"{location}.artist: name cannot be empty")
            pairs[key] = NamePair(runtime, artist)
        parsed[section] = pairs
        if section != "elements":
            names = [pair.runtime for pair in pairs.values()]
            if len(names) != len(set(names)):
                raise ConversionError(f"{path}.{section}: production names must be unique")
    return Profile(parsed["groups"], parsed["elements"], parsed["animations"])


def _rename_items(
    root: JsonObject,
    field: Literal["groups", "elements"],
    pairs: dict[str, NamePair],
    direction: Direction,
    errors: list[str],
) -> None:
    raw_items = root.get(field)
    if raw_items is None:
        return
    if not isinstance(raw_items, list):
        errors.append(f"{field}: expected an array")
        return

    for index, raw_item in enumerate(raw_items):
        location = f"{field}[{index}]"
        if not isinstance(raw_item, dict):
            errors.append(f"{location}: expected an object")
            continue
        raw_uuid = raw_item.get("uuid")
        if raw_uuid is None:
            errors.append(f"{location}: missing uuid")
            continue
        try:
            key = _uuid_key(raw_uuid, f"{location}.uuid")
        except ConversionError as exc:
            errors.append(exc.message)
            continue
        pair = pairs.get(key)
        if pair is None:
            errors.append(f"{location}: unknown {field[:-1]} UUID {key} (name {raw_item.get('name')!r})")
            continue
        raw_name = raw_item.get("name")
        if not isinstance(raw_name, str):
            errors.append(f"{location}.name: expected a string")
            continue
        raw_item["name"] = pair.target(direction)


def _walk_outliner(
    nodes: list[JsonValue],
    location: str,
    profile: Profile,
    direction: Direction,
    errors: list[str],
) -> None:
    for index, node in enumerate(nodes):
        node_location = f"{location}[{index}]"
        if isinstance(node, str):
            continue
        if not isinstance(node, dict):
            errors.append(f"{node_location}: expected a group object or element UUID string")
            continue

        raw_uuid = node.get("uuid")
        if raw_uuid is None:
            errors.append(f"{node_location}: group node has no uuid")
        else:
            try:
                key = _uuid_key(raw_uuid, f"{node_location}.uuid")
            except ConversionError as exc:
                errors.append(exc.message)
            else:
                pair = profile.groups.get(key)
                if pair is None:
                    errors.append(f"{node_location}: unknown group UUID {key} (name {node.get('name')!r})")
                elif "name" in node:
                    raw_name = node.get("name")
                    if not isinstance(raw_name, str):
                        errors.append(f"{node_location}.name: expected a string")
                    else:
                        node["name"] = pair.target(direction)

        children = node.get("children")
        if children is None:
            continue
        if not isinstance(children, list):
            errors.append(f"{node_location}.children: expected an array")
            continue
        _walk_outliner(children, f"{node_location}.children", profile, direction, errors)


def _rename_outliner(
    root: JsonObject,
    profile: Profile,
    direction: Direction,
    errors: list[str],
) -> None:
    raw_outliner = root.get("outliner")
    if raw_outliner is None:
        return
    if not isinstance(raw_outliner, list):
        errors.append("outliner: expected an array")
        return
    _walk_outliner(raw_outliner, "outliner", profile, direction, errors)


def _rename_animations(
    root: JsonObject,
    profile: Profile,
    direction: Direction,
    errors: list[str],
) -> None:
    raw_animations = root.get("animations")
    if raw_animations is None:
        return
    if not isinstance(raw_animations, list):
        errors.append("animations: expected an array")
        return

    for index, raw_animation in enumerate(raw_animations):
        location = f"animations[{index}]"
        if not isinstance(raw_animation, dict):
            errors.append(f"{location}: expected an object")
            continue

        raw_uuid = raw_animation.get("uuid")
        if raw_uuid is None:
            errors.append(f"{location}: missing uuid")
        else:
            try:
                key = _uuid_key(raw_uuid, f"{location}.uuid")
            except ConversionError as exc:
                errors.append(exc.message)
            else:
                pair = profile.animations.get(key)
                if pair is None:
                    errors.append(
                        f"{location}: unknown animation UUID {key} (name {raw_animation.get('name')!r})"
                    )
                else:
                    raw_name = raw_animation.get("name")
                    if not isinstance(raw_name, str):
                        errors.append(f"{location}.name: expected a string")
                    else:
                        raw_animation["name"] = pair.target(direction)

        raw_animators = raw_animation.get("animators")
        if raw_animators is None:
            continue
        if not isinstance(raw_animators, dict):
            errors.append(f"{location}.animators: expected an object")
            continue

        for raw_key, raw_animator in raw_animators.items():
            animator_location = f"{location}.animators[{raw_key!r}]"
            if not isinstance(raw_animator, dict):
                errors.append(f"{animator_location}: expected an object")
                continue
            animator_type = raw_animator.get("type")
            if animator_type == "effect":
                continue
            if animator_type not in (None, "bone"):
                continue
            try:
                bone_key = _uuid_key(raw_key, f"{animator_location}.uuid")
            except ConversionError as exc:
                errors.append(exc.message)
                continue
            bone_pair = profile.groups.get(bone_key)
            if bone_pair is None:
                errors.append(
                    f"{animator_location}: unknown bone UUID {bone_key} "
                    f"(name {raw_animator.get('name')!r})"
                )
                continue
            raw_name = raw_animator.get("name")
            if not isinstance(raw_name, str):
                errors.append(f"{animator_location}.name: expected a string")
                continue
            raw_animator["name"] = bone_pair.target(direction)


def _report(direction: Direction, errors: list[str]) -> str:
    visible = errors[:MAX_REPORTED_ERRORS]
    lines = [f"cannot convert to {direction}; no file was written:"]
    lines.extend(f"  - {error}" for error in visible)
    if len(errors) > len(visible):
        lines.append(f"  ... and {len(errors) - len(visible)} more")
    return "\n".join(lines)


def convert(root: JsonValue, profile: Profile, direction: Direction) -> JsonObject:
    project = as_object(root, "input")
    errors: list[str] = []
    _rename_items(project, "groups", profile.groups, direction, errors)
    _rename_items(project, "elements", profile.elements, direction, errors)
    _rename_outliner(project, profile, direction, errors)
    _rename_animations(project, profile, direction, errors)
    if errors:
        raise ConversionError(_report(direction, errors))
    return project


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(
        description="Bidirectional Blockbench entity structure name converter."
    )
    parser.add_argument("--profile", required=True, type=Path, help="UUID-keyed name profile JSON")
    parser.add_argument(
        "--to",
        required=True,
        choices=("artist", "runtime"),
        dest="direction",
        help="target naming style",
    )
    parser.add_argument("input", type=Path, help="source .bbmodel")
    parser.add_argument("output", type=Path, help="destination .bbmodel")
    args = parser.parse_args(argv)

    try:
        if args.input.resolve() == args.output.resolve():
            raise ConversionError("input and output must be different paths")
        profile = load_profile(args.profile)
        project = convert(_read_object(args.input), profile, cast(Direction, args.direction))
        payload = json.dumps(project, ensure_ascii=False, indent=2) + "\n"
        try:
            args.output.write_text(payload, encoding="utf-8", newline="\n")
        except OSError as exc:
            raise ConversionError(f"cannot write {args.output}: {exc}") from exc
    except (ConversionError, ModelFormatError) as exc:
        print(f"error: {exc}", file=sys.stderr)
        return 2

    print(f"wrote {args.output}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
