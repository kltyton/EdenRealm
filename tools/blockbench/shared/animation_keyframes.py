"""Keyframe normalization for GeckoLib 5.5.3 Bedrock animation JSON.

``ActorBoneAnimationKeyframe`` reads an object's own ``vector``, ``lerp_mode`` /
``easing`` and ``easingArgs`` independently from nested ``pre`` / ``post``
keyframes.  Nested keyframes bake at ``timestamp -/+ EPSILON`` with their own
interpolation, so ``{"post": [...], "lerp_mode": "catmullrom"}`` currently bakes
as a LINEAR post-only keyframe instead of the authored Catmull-Rom value.

Normalization rewrites only animation bone value nodes:

* a post-only value collapses to ``{"vector": [...], "lerp_mode": ...}``;
* equal pre/post values collapse to a single ``vector`` keyframe;
* genuinely different pre/post values keep both microtimestamp keyframes, with
  the inherited interpolation/easing arguments moved into each nested value;
* step-style ``pre``/``post`` pairs without inherited interpolation are left
  untouched.

Unknown fields, Molang strings, axis values and surrounding animation metadata
are passed through unchanged.
"""
from __future__ import annotations

from typing import Final, cast

from tools.blockbench.shared.json_model import JsonObject, JsonValue

__all__ = [
    "normalize_animation_document",
    "normalize_channel_entry",
    "normalize_keyframe",
]

_CHANNELS: Final = ("rotation", "position", "scale")
_INTERPOLATION_KEYS: Final = ("lerp_mode", "easing")
_MISSING: Final = object()


def _pure_value(node: JsonValue) -> JsonValue | object:
    """Return the authored value of a plain keyframe, or ``_MISSING``."""
    if isinstance(node, dict):
        if set(node) != {"vector"}:
            return _MISSING
        return node["vector"]
    if isinstance(node, (list, str, int, float)):
        return node
    return _MISSING


def _collapse(node: JsonObject, values: JsonValue) -> JsonObject:
    """Replace pre/post with one authored ``vector`` keyframe."""
    collapsed: JsonObject = {}
    for key, value in node.items():
        if key in ("pre", "post"):
            if "vector" not in collapsed:
                collapsed["vector"] = values
        else:
            collapsed[key] = value
    collapsed.setdefault("vector", values)
    return collapsed


def _with_inherited(
    node: JsonValue,
    interpolation_key: str | None,
    interpolation: JsonValue,
    easing_args: JsonValue,
) -> JsonValue:
    """Move outer interpolation metadata into a nested value, preserving overrides."""
    if isinstance(node, dict):
        result = dict(node)
        if "pre" in result or "post" in result:
            return result
        if (
            interpolation_key is not None
            and interpolation is not None
            and not any(key in result for key in _INTERPOLATION_KEYS)
        ):
            result[interpolation_key] = interpolation
        if easing_args is not None and "easingArgs" not in result:
            result["easingArgs"] = easing_args
        return result

    wrapped: JsonObject = {"vector": node}
    if interpolation_key is not None and interpolation is not None:
        wrapped[interpolation_key] = interpolation
    if easing_args is not None:
        wrapped["easingArgs"] = easing_args
    return wrapped


def _relocate(
    node: JsonObject,
    interpolation_key: str | None,
    interpolation: JsonValue,
    easing_args: JsonValue,
) -> JsonObject:
    """Keep a real pre/post discontinuity and inherit outer interpolation metadata."""
    relocated: JsonObject = {}
    for key, value in node.items():
        if key in _INTERPOLATION_KEYS or key == "easingArgs":
            continue
        if key in ("pre", "post"):
            relocated[key] = _with_inherited(
                value, interpolation_key, interpolation, easing_args
            )
        else:
            relocated[key] = value
    return relocated


def normalize_keyframe(node: JsonValue) -> JsonValue:
    """Return ``node`` with legacy GeckoLib pre/post keyframes normalized."""
    if not isinstance(node, dict):
        return node

    normalized = dict(node)
    for key in ("pre", "post"):
        if key in normalized:
            normalized[key] = normalize_keyframe(normalized[key])

    has_pre = "pre" in normalized
    has_post = "post" in normalized
    if "vector" in normalized or not (has_pre or has_post):
        return normalized

    interpolation_key = next(
        (key for key in _INTERPOLATION_KEYS if key in normalized), None
    )
    interpolation = (
        normalized.get(interpolation_key) if interpolation_key is not None else None
    )
    easing_args = normalized.get("easingArgs")

    if has_post and not has_pre:
        post_values = _pure_value(normalized["post"])
        if post_values is not _MISSING:
            return _collapse(normalized, cast(JsonValue, post_values))
    elif has_pre and has_post:
        pre_values = _pure_value(normalized["pre"])
        post_values = _pure_value(normalized["post"])
        if (
            pre_values is not _MISSING
            and post_values is not _MISSING
            and pre_values == post_values
        ):
            return _collapse(normalized, cast(JsonValue, post_values))

    if interpolation is None and easing_args is None:
        return normalized
    return _relocate(normalized, interpolation_key, interpolation, easing_args)


def _is_timestamp(key: str) -> bool:
    try:
        float(key)
    except ValueError:
        return False
    return True


def normalize_channel_entry(entry: JsonValue) -> JsonValue:
    """Normalize a rotation/position/scale entry (one keyframe or a timestamp map)."""
    if not isinstance(entry, dict):
        return normalize_keyframe(entry)
    if not entry or "vector" in entry or not all(_is_timestamp(key) for key in entry):
        return normalize_keyframe(entry)
    return {key: normalize_keyframe(value) for key, value in entry.items()}


def normalize_animation_document(document: JsonValue) -> JsonValue:
    """Normalize only ``animations -> bones -> rotation/position/scale`` nodes."""
    if not isinstance(document, dict):
        return document
    animations = document.get("animations")
    if not isinstance(animations, dict):
        return document

    normalized_animations: JsonObject = {}
    for name, animation in animations.items():
        if not isinstance(animation, dict):
            normalized_animations[name] = animation
            continue
        bones = animation.get("bones")
        if not isinstance(bones, dict):
            normalized_animations[name] = animation
            continue

        normalized_bones: JsonObject = {}
        for bone_name, bone in bones.items():
            if not isinstance(bone, dict):
                normalized_bones[bone_name] = bone
                continue
            normalized_bone = dict(bone)
            for channel in _CHANNELS:
                if channel in bone:
                    normalized_bone[channel] = normalize_channel_entry(bone[channel])
            normalized_bones[bone_name] = normalized_bone

        normalized_animation = dict(animation)
        normalized_animation["bones"] = normalized_bones
        normalized_animations[name] = normalized_animation

    normalized_document = dict(document)
    normalized_document["animations"] = normalized_animations
    return normalized_document
