"""Exports every art/<name>/<name>.bbmodel into the mod as GeckoLib entity assets.

Writes geo/entity/<name>.geo.json, animations/entity/<name>.animation.json and
textures/entity/<name>.png. The .bbmodel is the source of truth, including its embedded texture.
Anything this script cannot convert faithfully is an error, never a silent change.

Usage: python tools/export_assets.py [name ...]
"""
import base64
import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ART = ROOT / "art"
ASSETS = ROOT / "src/main/resources/assets/elementalmod"


class ExportError(Exception):
    pass


def tidy(value):
    if isinstance(value, float):
        value = round(value, 5)
        return int(value) if value.is_integer() else value
    return value


def negate(value):
    if isinstance(value, str):
        return f"-({value})"
    return tidy(-value) if value else 0


def number_or_molang(value):
    if isinstance(value, str):
        try:
            return tidy(float(value))
        except ValueError:
            return value.strip()
    return tidy(value)


# Blockbench and Bedrock/GeckoLib use opposite X directions.
def flip_position(v):
    return [negate(v[0]), tidy(v[1]), tidy(v[2])]


def flip_rotation(v):
    return [negate(v[0]), negate(v[1]), tidy(v[2])]


def export_cube(cube):
    if cube.get("type", "cube") != "cube":
        raise ExportError(f"'{cube['name']}' is a {cube['type']}; GeckoLib only supports cubes")
    start, end = cube["from"], cube["to"]
    out = {
        "origin": [negate(end[0]), tidy(start[1]), tidy(start[2])],
        "size": [tidy(end[i] - start[i]) for i in range(3)],
    }
    if any(cube.get("rotation", [])):
        out["pivot"] = flip_position(cube["origin"])
        out["rotation"] = flip_rotation(cube["rotation"])
    if cube.get("inflate"):
        out["inflate"] = cube["inflate"]
    if cube.get("box_uv"):
        out["uv"] = cube.get("uv_offset", [0, 0])
        if cube.get("mirror_uv"):
            out["mirror"] = True
        return out

    out["uv"] = {}
    for name, face in cube["faces"].items():
        if face.get("texture") is None:
            continue
        if face.get("rotation"):
            raise ExportError(f"'{cube['name']}' has a rotated {name} face UV, which is not supported here")
        u1, v1, u2, v2 = face["uv"]
        if name in ("up", "down"):
            u1, v1, u2, v2 = u2, v2, u1, v1
        out["uv"][name] = {"uv": [tidy(u1), tidy(v1)], "uv_size": [tidy(u2 - u1), tidy(v2 - v1)]}
    return out


def export_geometry(model, name):
    elements = {e["uuid"]: e for e in model["elements"]}
    groups = {g["uuid"]: g for g in model["groups"]}
    bones, seen = [], set()

    def visit(node, parent):
        if isinstance(node, str):
            raise ExportError(f"'{elements[node]['name']}' is not inside a group")
        group = groups[node["uuid"]]
        if group["name"] in seen:
            raise ExportError(f"two groups are named '{group['name']}'")
        seen.add(group["name"])
        bone = {"name": group["name"]}
        if parent:
            bone["parent"] = parent
        bone["pivot"] = flip_position(group["origin"])
        if any(group.get("rotation", [])):
            bone["rotation"] = flip_rotation(group["rotation"])
        cubes, locators, children = [], {}, []
        for child in node.get("children", []):
            if not isinstance(child, str):
                children.append(child)
            elif elements[child].get("type") == "locator":
                locators[elements[child]["name"]] = flip_position(elements[child]["position"])
            else:
                cubes.append(export_cube(elements[child]))
        if cubes:
            bone["cubes"] = cubes
        if locators:
            bone["locators"] = locators
        bones.append(bone)
        for child in children:
            visit(child, group["name"])

    for node in model["outliner"]:
        visit(node, None)

    return {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": f"geometry.{name}",
                "texture_width": model["resolution"]["width"],
                "texture_height": model["resolution"]["height"],
                "visible_bounds_width": 3,
                "visible_bounds_height": 3,
                "visible_bounds_offset": [0, 0.5, 0],
            },
            "bones": bones,
        }],
    }


def export_keyframe(key, where):
    if len(key["data_points"]) != 1:
        raise ExportError(f"{where}: keys with separate pre and post values are not supported")
    interpolation = key.get("interpolation", "linear")
    if interpolation not in ("linear", "catmullrom"):
        raise ExportError(f"{where}: '{interpolation}' keys are not supported; use linear or catmullrom")
    point = key["data_points"][0]
    vector = [number_or_molang(point[axis]) for axis in "xyz"]
    if key["channel"] == "rotation":
        vector = flip_rotation(vector)
    elif key["channel"] == "position":
        vector = flip_position(vector)
    out = {"vector": vector}
    easing = key.get("easing") or (interpolation if interpolation != "linear" else None)
    if easing and easing != "linear":
        out["easing"] = easing
        if key.get("easingArgs"):
            out["easingArgs"] = key["easingArgs"]
    return out


def export_animations(model):
    group_names = {g["uuid"]: g["name"] for g in model["groups"]}
    animations = {}
    for clip in model.get("animations", []):
        out = {}
        if clip["loop"] == "loop":
            out["loop"] = True
        elif clip["loop"] == "hold":
            out["loop"] = "hold_on_last_frame"
        out["animation_length"] = tidy(clip["length"])
        out["bones"] = {}
        for uuid, animator in clip.get("animators", {}).items():
            if not animator.get("keyframes"):
                continue
            if uuid not in group_names:
                raise ExportError(f"{clip['name']}: keys on '{animator.get('name', uuid)}', which is not a group")
            bone = out["bones"].setdefault(group_names[uuid], {})
            for key in sorted(animator["keyframes"], key=lambda k: k["time"]):
                where = f"{clip['name']} / {group_names[uuid]} at {key['time']}s"
                bone.setdefault(key["channel"], {})[str(float(round(key["time"], 4)))] = export_keyframe(key, where)
        animations[clip["name"]] = out
    return {"format_version": "1.8.0", "animations": animations}


def write_json(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


def export_model(source):
    name = source.stem
    model = json.loads(source.read_text(encoding="utf-8"))
    if model["meta"]["model_format"] != "geckolib_model":
        raise ExportError(f"format is '{model['meta']['model_format']}', expected geckolib_model")
    if not model["meta"]["format_version"].startswith("5."):
        raise ExportError("saved by an older Blockbench; open it in Blockbench 5 and save it again")
    if len(model["textures"]) != 1:
        raise ExportError(f"expected exactly one texture, found {len(model['textures'])}")

    geometry = export_geometry(model, name)
    animations = export_animations(model)
    prefix, _, data = model["textures"][0]["source"].partition(",")
    if prefix != "data:image/png;base64":
        raise ExportError("the texture is not embedded as a PNG")

    write_json(ASSETS / f"geo/entity/{name}.geo.json", geometry)
    write_json(ASSETS / f"animations/entity/{name}.animation.json", animations)
    texture = ASSETS / f"textures/entity/{name}.png"
    texture.parent.mkdir(parents=True, exist_ok=True)
    texture.write_bytes(base64.b64decode(data))
    print(f"{name}: {len(geometry['minecraft:geometry'][0]['bones'])} bones, "
          f"{len(animations['animations'])} animations")


def main():
    names = sys.argv[1:] or sorted(p.parent.name for p in ART.glob("*/*.bbmodel") if p.stem == p.parent.name)
    failed = False
    for name in names:
        try:
            export_model(ART / name / f"{name}.bbmodel")
        except (ExportError, FileNotFoundError) as error:
            failed = True
            print(f"{name}: FAILED, {error}", file=sys.stderr)
    return 1 if failed or not names else 0


if __name__ == "__main__":
    sys.exit(main())
