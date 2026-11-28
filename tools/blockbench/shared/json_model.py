from __future__ import annotations

import json
from dataclasses import dataclass
from typing import TypeAlias, cast, override

__all__ = [
    "JsonArray",
    "JsonObject",
    "JsonScalar",
    "JsonValue",
    "ModelFormatError",
    "as_array",
    "as_number",
    "as_object",
    "as_string",
    "parse_json",
]

JsonScalar: TypeAlias = None | bool | int | float | str
JsonValue: TypeAlias = JsonScalar | list["JsonValue"] | dict[str, "JsonValue"]
JsonObject: TypeAlias = dict[str, JsonValue]
JsonArray: TypeAlias = list[JsonValue]


@dataclass(frozen=True, slots=True)
class ModelFormatError(Exception):
    location: str
    detail: str

    @override
    def __str__(self) -> str:
        return f"{self.location}: {self.detail}"


def parse_json(source: str, location: str | None = None) -> JsonValue:
    """Parse JSON text, optionally reporting syntax errors against a source path."""
    try:
        return cast(JsonValue, json.loads(source))
    except json.JSONDecodeError as exc:
        if location is None:
            raise
        raise ModelFormatError(
            location,
            f"invalid JSON: line {exc.lineno}, column {exc.colno}: {exc.msg}",
        ) from exc


def as_object(value: JsonValue, location: str) -> JsonObject:
    if isinstance(value, dict):
        return value
    raise ModelFormatError(location, "expected an object")


def as_array(value: JsonValue, location: str) -> JsonArray:
    if isinstance(value, list):
        return value
    raise ModelFormatError(location, "expected an array")


def as_string(value: JsonValue, location: str) -> str:
    if isinstance(value, str):
        return value
    raise ModelFormatError(location, "expected a string")


def as_number(value: JsonValue, location: str) -> float:
    if isinstance(value, bool):
        raise ModelFormatError(location, "expected a number")
    if isinstance(value, int | float):
        return float(value)
    raise ModelFormatError(location, "expected a number")
