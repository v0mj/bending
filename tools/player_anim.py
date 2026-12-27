"""Turns the body movements in art/player/clips into animations for the game, with Blender.

    blender --background --factory-startup --python tools/player_anim.py -- [options] [clip ...]

    --clips DIR    where the clips are (art/player/clips)
    --sheets DIR   render a pose sheet of every clip into this folder
    --export DIR   write the sampled animations for the game into this folder
    --blend FILE   save a .blend file with one scene per clip

A clip is a JSON file. Blender makes the curves between its keys, two-bone IK makes the elbows and knees.
Space: [right, forward, up] of the player in pixels, feet at 0. Rotations: [pitch, yaw, roll] in degrees,
which lean forward, turn to the player's right, and tilt to the player's right. Time is in ticks, 20 a second.
"""
import json
import math
import sys
from pathlib import Path

import bpy
from mathutils import Matrix, Quaternion, Vector

ROOT = Path(__file__).resolve().parent.parent
SAMPLES_PER_TICK = 2

# What each control does when a clip says nothing about it.
REST = {
    "hips": [0, 0, 12],  # the middle of the hips
    "hips_rot": [0, 0, 0],
    "chest": [0, 0, 0],  # on top of the hips
    "head": [0, 0, 0],  # on top of where the player looks, so 0 keeps the eyes on the target
    "hand_r": [5.5, 0.5, 12.3], "hand_l": [-5.5, 0.5, 12.3],  # the end of the arm
    "elbow_r": [0.5, -1, -0.4], "elbow_l": [-0.5, -1, -0.4],  # the direction the elbow points to, seen from the chest
    "foot_r": [1.9, 0, 0], "foot_l": [-1.9, 0, 0],  # the sole
    "knee_r": [0.25, 1, 0], "knee_l": [-0.25, 1, 0],  # the direction the knee points to, seen from the hips
}
ROTATIONS = {"hips_rot", "chest", "head"}
# How a key is reached from the one before it.
EASES = {
    "smooth": ("BEZIER", "AUTO"), "linear": ("LINEAR", "AUTO"), "hold": ("CONSTANT", "AUTO"),
    "accelerate": ("CUBIC", "EASE_IN"), "snap": ("CUBIC", "EASE_OUT"), "settle": ("SINE", "EASE_OUT"),
    "overshoot": ("BACK", "EASE_OUT"),
}

# From the player's space into the model space of the game, where y points down from the neck, and back out to Blender.
TO_GAME = Matrix(((-1, 0, 0), (0, 0, -1), (0, -1, 0)))
UPPER_ARM, FOREARM, THIGH, SHIN = 4.0, 6.0, 6.0, 6.0
HIP = Vector((0, 12, 0))


def game_point(p):
    return TO_GAME @ Vector(p) + Vector((0, 24, 0))


def rotation(angles):
    pitch, yaw, roll = (math.radians(a) for a in angles)
    m = Matrix.Rotation(-yaw, 3, "Z") @ Matrix.Rotation(-pitch, 3, "X") @ Matrix.Rotation(roll, 3, "Y")
    return TO_GAME @ m @ TO_GAME.transposed()


def limb(start, end, pole, upper, lower, elbow):
    """Two-bone IK. Returns the rotation of the upper part, the bend in degrees and how far the end misses."""
    way = end - start
    distance = max(way.length, 1e-4)
    along = way / distance
    # No arm folds further than about 120 degrees.
    reach = min(max(distance, 5.2 if elbow else 0.6), upper + lower - 0.001)
    side = pole - along * pole.dot(along)
    if side.length < 1e-3:
        side = Vector((0, 0, 1)) if elbow else Vector((0, 0, -1))
        side -= along * side.dot(along)
    side.normalize()
    cos = max(-1.0, min(1.0, (upper ** 2 + reach ** 2 - lower ** 2) / (2 * upper * reach)))
    y = along * cos + side * math.sqrt(1 - cos * cos)  # down the upper part
    joint = start + y * upper
    low = (start + along * reach - joint).normalized()
    bend = math.degrees(math.acos(max(-1.0, min(1.0, y.dot(low)))))
    x = along.cross(side).normalized() * (1 if elbow else -1)
    z = x.cross(y)
    turn = Matrix((x, y, z)).transposed()
    return turn, -bend if elbow else bend, distance - reach if abs(distance - reach) > 0.05 else 0.0


def lowest(pos, turn, bend):
    """How far down the lowest corner of a sole is, in the space of the game."""
    fold = Matrix.Rotation(math.radians(bend), 3, "X")
    knee = Vector((0, THIGH, 0))
    return max((pos + turn @ (knee + fold @ Vector((x, SHIN, z)))).y for x in (-2, 2) for z in (-2, 2))


def solve(c):
    """The parts of the player model for one pose, in the space of the game. Positions leave out the hips' own way."""
    hips_way = game_point(c["hips"]) - HIP
    hips = rotation(c["hips_rot"])
    chest = hips @ rotation(c["chest"])
    parts = {"hips": hips_way, "body": (HIP + chest @ Vector((0, -12, 0)), chest), "miss": {}}
    parts["head"] = (parts["body"][0].copy(), rotation(c["head"]))
    for name, side in (("r", 1), ("l", -1)):
        shoulder = HIP + chest @ Vector((-5 * side, -10, 0))
        hand = game_point(c["hand_" + name]) - hips_way
        # The shoulder goes along when the hand reaches far.
        way = hand - shoulder
        stretch = way.length - (UPPER_ARM + FOREARM) * 0.96
        if stretch > 0:
            shoulder = shoulder + way.normalized() * min(stretch, 1.5)
        turn, bend, miss = limb(shoulder, hand, chest @ (TO_GAME @ Vector(c["elbow_" + name])), UPPER_ARM, FOREARM, True)
        parts["arm_" + name] = (shoulder, turn, bend)
        parts["miss"]["hand_" + name] = miss
        socket = HIP + hips @ Vector((-1.9 * side, 0, 0))
        foot = game_point(c["foot_" + name]) - hips_way
        knee = hips @ (TO_GAME @ Vector(c["knee_" + name]))
        turn, bend, miss = limb(socket, foot, knee, THIGH, SHIN, False)
        # The sole tilts with the shin. The foot stands on its lowest edge instead of sinking into the ground.
        for _ in range(4):
            sunk = lowest(socket + hips_way, turn, bend) - 24
            if sunk > 0.02:
                foot.y -= sunk
                turn, bend, miss = limb(socket, foot, knee, THIGH, SHIN, False)
        parts["leg_" + name] = (socket, turn, bend)
        parts["miss"]["foot_" + name] = miss
    return parts


class Clip:
    def __init__(self, path):
        self.name = path.stem
        self.data = json.loads(path.read_text(encoding="utf-8"))
        self.length = self.data["length"]
        self.loop = self.data.get("loop", False)
        self.curves = {}
        self.scene = bpy.data.scenes.new(self.name)
        self.scene.render.fps = 20
        self.scene.frame_start, self.scene.frame_end = 0, math.ceil(self.length)
        unknown = set(self.data["tracks"]) - set(REST)
        if unknown:
            raise SystemExit(f"{self.name}: unknown controls {sorted(unknown)}, known are {sorted(REST)}")
        for control, rest in REST.items():
            self.key(control, self.data["tracks"].get(control) or [[0, rest]])

    def key(self, control, keys):
        empty = bpy.data.objects.new(f"{self.name}.{control}", None)
        empty.empty_display_size = 1.2
        self.scene.collection.objects.link(empty)
        action = bpy.data.actions.new(empty.name)
        empty.animation_data_create().action = action
        empty.rotation_mode = "YXZ"
        times = [k[0] for k in keys]
        if times != sorted(set(times)):
            raise SystemExit(f"{self.name}: the times of {control} must rise, are {times}")
        if self.loop and len(keys) > 1:
            if keys[0][1] != keys[-1][1] or times[0] != 0 or times[-1] != self.length:
                raise SystemExit(f"{self.name}: {control} must start at 0 and end at {self.length} with the same values")
            # The turns before and after give the curve the right slope at the seam.
            keys = [[k[0] - self.length] + k[1:] for k in keys[:-1]] + keys + [[k[0] + self.length] + k[1:] for k in keys[1:]]
        curves = []
        for axis in range(3):
            curve = action.fcurves.new("rotation_euler" if control in ROTATIONS else "location", index=axis)
            curve.keyframe_points.add(len(keys))
            for point, k in zip(curve.keyframe_points, keys):
                point.co = (k[0], self.blender_value(control, k[1])[axis])
                point.handle_left_type = point.handle_right_type = "AUTO_CLAMPED"
                point.interpolation = "BEZIER"
            for i in range(1, len(keys)):
                ease = keys[i][2] if len(keys[i]) > 2 else "smooth"
                if ease not in EASES:
                    raise SystemExit(f"{self.name}: unknown ease {ease}, known are {sorted(EASES)}")
                curve.keyframe_points[i - 1].interpolation, curve.keyframe_points[i - 1].easing = EASES[ease]
            curve.update()
            curves.append(curve)
        self.curves[control] = curves

    @staticmethod
    def blender_value(control, v):
        if control in ROTATIONS:
            return math.radians(v[0]), -math.radians(v[2]), -math.radians(v[1])
        return -v[0], -v[1], v[2]

    def pose(self, t):
        pose = {}
        for control, curves in self.curves.items():
            x, y, z = (curve.evaluate(t) for curve in curves)
            pose[control] = [math.degrees(x), -math.degrees(z), -math.degrees(y)] if control in ROTATIONS else [-x, -y, z]
        return pose

    def times(self):
        return [i / SAMPLES_PER_TICK for i in range(int(round(self.length * SAMPLES_PER_TICK)) + 1)]

    def report(self):
        """What the eye may miss on a sheet: feet that slide or cannot reach, hands in the body, speed."""
        notes, before = [], None
        worst = {}
        for t in self.times():
            pose = self.pose(t)
            parts = solve(pose)
            for control, miss in parts["miss"].items():
                if abs(miss) > (0.3 if "foot" in control else 1.5) and abs(miss) > abs(worst.get(control, (0, 0))[1]):
                    worst[control] = (t, miss)
            chest_pos, chest = parts["body"]
            for name in "rl":
                hand = game_point(pose["hand_" + name]) - parts["hips"]
                local = chest.transposed() @ (hand - chest_pos)
                if abs(local.x) < 4.5 and -0.5 < local.y < 12 and abs(local.z) < 3:
                    notes.append(f"tick {t}: hand_{name} is inside the chest")
                head = parts["head"][1].transposed() @ (hand - parts["head"][0])
                if max(abs(head.x), abs(head.y + 4), abs(head.z)) < 4.5:
                    notes.append(f"tick {t}: hand_{name} is inside the head")
                if before:
                    a, b = pose["foot_" + name], before["foot_" + name]
                    slide = math.dist(a[:2], b[:2])
                    if a[2] < 0.3 and b[2] < 0.3 and slide > 0.15:
                        notes.append(f"tick {t}: foot_{name} slides {slide:.1f} px on the ground")
            before = pose
        for control, (t, miss) in worst.items():
            notes.append(f"tick {t}: {control} is {abs(miss):.1f} px {'out of reach' if miss > 0 else 'too close'}")
        return notes

    def export(self, folder):
        def numbers(values):
            return [round(v, 4) + 0.0 for v in values]

        samples, last = [], {}
        for t in self.times():
            parts = solve(self.pose(t))
            row = numbers(parts["hips"])
            for part in ("body", "head", "arm_r", "arm_l", "leg_r", "leg_l"):
                turn = parts[part][1].to_quaternion()
                if part in last and last[part].dot(turn) < 0:
                    turn = -turn
                last[part] = turn
                row += numbers(parts[part][0]) + numbers((turn.x, turn.y, turn.z, turn.w))
                row += numbers([math.radians(parts[part][2])]) if len(parts[part]) > 2 else []
            samples.append(row)
        meta = {k: v for k, v in self.data.items() if k not in ("tracks", "notes")}
        folder.mkdir(parents=True, exist_ok=True)
        rows = ",\n".join(json.dumps(row, separators=(",", ":")) for row in samples)
        (folder / f"{self.name}.json").write_text(
            json.dumps(meta)[:-1] + f', "samples_per_tick": {SAMPLES_PER_TICK}, "samples": [\n{rows}\n]}}\n', encoding="utf-8", newline="\n")


# --- pictures ---------------------------------------------------------------------------------------------------------

COLORS = {"skin": (0.80, 0.55, 0.40), "shirt": (0.20, 0.42, 0.62), "right": (0.88, 0.50, 0.16), "left": (0.22, 0.62, 0.72),
          "pants": (0.24, 0.24, 0.42), "pants_r": (0.42, 0.26, 0.20), "hair": (0.16, 0.10, 0.07), "eye": (0.02, 0.02, 0.05),
          "floor": (0.72, 0.68, 0.55), "text": (0.05, 0.05, 0.05), "path_r": (0.95, 0.30, 0.05), "path_l": (0.05, 0.50, 0.75)}


def material(name):
    found = bpy.data.materials.get("anim_" + name)
    if not found:
        found = bpy.data.materials.new("anim_" + name)
        found.diffuse_color = (*COLORS[name], 1)
    return found


def add_mesh(scene, name, vertices, faces, color, place):
    mesh = bpy.data.meshes.new(name)
    mesh.from_pydata([place @ Vector((v[0], v[2], 24 - v[1])) for v in vertices], [], faces)
    mesh.materials.append(material(color))
    mesh.update()
    thing = bpy.data.objects.new(name, mesh)
    scene.collection.objects.link(thing)
    return thing


BOX = [(0, 1, 2, 3), (7, 6, 5, 4), (0, 4, 5, 1), (1, 5, 6, 2), (2, 6, 7, 3), (3, 7, 4, 0)]


def ring(low, high, y):
    return [Vector((low[0], y, low[2])), Vector((high[0], y, low[2])), Vector((high[0], y, high[2])), Vector((low[0], y, high[2]))]


def draw_box(scene, name, pos, turn, low, high, color, place):
    vertices = [pos + turn @ v for v in ring(low, high, low[1]) + ring(low, high, high[1])]
    add_mesh(scene, name, vertices, BOX, color, place)


def draw_limb(scene, name, pos, turn, bend, low, high, joint, colors, place):
    """The same mitred joint that the game draws."""
    angle = math.radians(bend)
    fold = Matrix.Rotation(angle, 3, "X")
    center = Vector((0, joint, 0))
    slant = max(-1.3, min(1.3, math.tan(angle / 2)))
    middle = [Vector((v.x, joint - v.z * slant, v.z)) for v in ring(low, high, joint)]
    top = ring(low, high, low[1])
    bottom = [center + fold @ (v - center) for v in ring(low, high, high[1])]
    for label, a, b, color in (("upper", top, middle, colors[0]), ("lower", middle, bottom, colors[1])):
        add_mesh(scene, f"{name}_{label}", [pos + turn @ v for v in a + b], BOX, color, place)


def draw_player(scene, name, parts, place):
    way = parts["hips"]
    pos, turn = parts["body"]
    draw_box(scene, name + "_body", pos + way, turn, (-4, 0, -2), (4, 12, 2), "shirt", place)
    pos, turn = parts["head"]
    draw_box(scene, name + "_head", pos + way, turn, (-4, -8, -4), (4, 0, 4), "skin", place)
    draw_box(scene, name + "_hair", pos + way, turn, (-4.2, -8.3, -4.1), (4.2, -6, 4.2), "hair", place)
    for x in (-3, 1):
        draw_box(scene, name + "_eye", pos + way, turn, (x, -4.4, -4.15), (x + 2, -3.3, -4), "eye", place)
    for side, x in (("r", -3), ("l", -1)):
        pos, turn, bend = parts["arm_" + side]
        draw_limb(scene, f"{name}_arm_{side}", pos + way, turn, bend, (x, -2, -2), (x + 4, 10, 2), 4, ("right" if side == "r" else "left", "skin"), place)
        pos, turn, bend = parts["leg_" + side]
        color = "pants_r" if side == "r" else "pants"
        draw_limb(scene, f"{name}_leg_{side}", pos + way, turn, bend, (-2, 0, -2), (2, 12, 2), 6, (color, color), place)


def sheet(clip, folder, columns=9):
    """The movement from two sides: three quarters from the front, and from its right. Then the ways of the hands."""
    scene = bpy.data.scenes.new("sheet_" + clip.name)
    times = clip.data.get("sheet") or [clip.length * i / (columns - 1) for i in range(columns)]
    wide, tall = 34, 46
    views = (("front", math.radians(32)), ("side", math.radians(90)))
    for row, (_, yaw) in enumerate(views):
        for column in range(len(times) + 1):
            place = Matrix.Translation((column * wide, 0, -row * tall)) @ Matrix.Rotation(yaw, 4, "Z")
            t = times[min(column, len(times) - 1)]
            add_mesh(scene, "floor", [Vector((x, 24.05, z)) for x, z in ((-13, -13), (13, -13), (13, 13), (-13, 13))], [(0, 1, 2, 3)], "floor", place)
            if column < len(times):
                draw_player(scene, f"p{row}_{column}", solve(clip.pose(t)), place)
                label = f"tick {t:g}"
            else:
                label = "hands"
                for moment in clip.times():
                    pose = clip.pose(moment)
                    size = 0.75 if moment % 1 == 0 else 0.4
                    for side in "rl":
                        p = game_point(pose["hand_" + side])
                        draw_box(scene, "path", p, Matrix.Identity(3), (-size,) * 3, (size,) * 3, "path_" + side, place)
            text = bpy.data.curves.new("label", "FONT")
            text.body, text.size, text.align_x = label, 3.4, "CENTER"
            text.materials.append(material("text"))
            thing = bpy.data.objects.new("label", text)
            thing.location, thing.rotation_euler = (column * wide, -16, -row * tall - 7.5), (math.pi / 2, 0, 0)
            scene.collection.objects.link(thing)
    camera = bpy.data.objects.new("camera", bpy.data.cameras.new("camera"))
    scene.collection.objects.link(camera)
    scene.camera = camera
    width, height = (len(times) + 1) * wide, 2 * tall + 10
    camera.data.type, camera.data.ortho_scale, camera.data.clip_end = "ORTHO", max(width, height), 2000
    tilt = math.radians(10)
    middle = Vector((len(times) * wide / 2, 0, 13 - tall / 2))
    camera.rotation_euler = (math.pi / 2 - tilt, 0, 0)
    camera.location = middle + Vector((0, -math.cos(tilt), math.sin(tilt))) * 500
    scene.render.engine = "BLENDER_WORKBENCH"
    scene.display.shading.light, scene.display.shading.color_type = "STUDIO", "MATERIAL"
    scene.display.shading.show_object_outline = scene.display.shading.show_cavity = True
    scene.display.shading.show_shadows = True
    scene.display.render_aa = "8"
    scene.world = bpy.data.worlds.new("sky")
    scene.world.color = (0.30, 0.42, 0.55)
    scene.view_settings.exposure = 0.9
    scene.view_settings.view_transform = "Standard"
    scene.render.resolution_x, scene.render.resolution_y = 2400, int(2400 * height / width)
    folder.mkdir(parents=True, exist_ok=True)
    scene.render.filepath = str(folder / f"{clip.name}.png")
    bpy.ops.render.render(write_still=True, scene=scene.name)
    bpy.data.scenes.remove(scene)


def show_in_blend(clip):
    """Boxes that move along with the controls, so that the movement can be played in Blender."""
    draw_player(clip.scene, clip.name, solve(clip.pose(0)), Matrix.Identity(4))
    boxes = [thing for thing in clip.scene.collection.objects if thing.type == "MESH"]
    count = [len(box.data.vertices) for box in boxes]
    for box in boxes:
        box.shape_key_add(name="Basis")
    for tick in range(math.ceil(clip.length) + 1):
        scratch = bpy.data.scenes.new("scratch")
        draw_player(scratch, "s", solve(clip.pose(tick)), Matrix.Identity(4))
        posed = list(scratch.collection.objects)
        for box, model, vertices in zip(boxes, posed, count):
            key = box.shape_key_add(name=f"tick_{tick}")
            for i in range(vertices):
                key.data[i].co = model.data.vertices[i].co
            for frame, value in ((tick - 1, 0), (tick, 1), (tick + 1, 0)):
                key.value = value
                key.keyframe_insert("value", frame=frame)
        for thing in posed:
            bpy.data.objects.remove(thing)
        bpy.data.scenes.remove(scratch)


def main():
    arguments = sys.argv[sys.argv.index("--") + 1:] if "--" in sys.argv else []
    options, names = {}, []
    while arguments:
        word = arguments.pop(0)
        if word.startswith("--"):
            options[word[2:]] = Path(arguments.pop(0)).resolve()
        else:
            names.append(word)
    folder = options.get("clips", ROOT / "art/player/clips")
    files = [folder / f"{name}.json" for name in names] or sorted(folder.glob("*.json"))
    for file in files:
        clip = Clip(file)
        notes = clip.report()
        print(f"[anim] {clip.name}: {clip.length} ticks" + ("" if notes else ", no problems found"))
        for note in notes[:12]:
            print(f"[anim]   {note}")
        if len(notes) > 12:
            print(f"[anim]   and {len(notes) - 12} more")
        if "sheets" in options:
            sheet(clip, options["sheets"])
        if "export" in options:
            clip.export(options["export"])
        if "blend" in options:
            show_in_blend(clip)
    if "blend" in options:
        bpy.data.scenes.remove(bpy.data.scenes["Scene"])
        options["blend"].parent.mkdir(parents=True, exist_ok=True)
        # No bending.blend1 next to it.
        bpy.context.preferences.filepaths.save_version = 0
        bpy.ops.wm.save_as_mainfile(filepath=str(options["blend"]), compress=True)


main()
