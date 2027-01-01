"""A palm-sized, hollow octagonal ritual handbell; shared by both variants."""
import json
import math
from pathlib import Path

from PIL import Image, ImageDraw, ImageOps

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/chinese_folklore"
PALM = (8, 12.4, 8)
FIRST_PERSON_LIFT = 7.2


def held(rotation, scale=.5):
    rx, ry, rz = map(math.radians, rotation)
    reach = (8 - PALM[1]) * scale
    x, y, z = -math.sin(rz) * math.cos(ry), math.cos(rz), math.sin(rz) * math.sin(ry)
    return dict(rotation=rotation, scale=[scale] * 3, translation=[round(reach * v, 6) for v in
                (x, y * math.cos(rx) - z * math.sin(rx), y * math.sin(rx) + z * math.cos(rx))])


def textures():
    folder = ASSETS / "textures/item"
    folder.mkdir(parents=True, exist_ok=True)
    im = Image.new("RGB", (32, 32)); d = ImageDraw.Draw(im)
    colors = ["#684f31", "#896334", "#ad8347", "#ba9355", "#c6a263", "#b58c4b", "#98713c", "#795932"]
    for x in range(32):
        d.line((x, 0, x, 31), colors[x // 4])
    # Small cast-metal marks and patina, rather than broad wood-like stripes.
    for x, y in ((2, 3), (5, 25), (27, 8), (29, 27), (3, 15), (26, 20)):
        d.rectangle((x, y, x + 1, y + 1), "#526c56")
    for y in (4, 25):
        d.line((0, y, 31, y), "#695131")
        d.line((0, y + 1, 31, y + 1), "#d0ad6b")
    for x in (5, 13, 21):
        d.line([(x, 10), (x + 4, 10), (x + 4, 13), (x + 1, 13), (x + 1, 12)], "#806137")
        d.line([(x, 17), (x + 2, 15), (x + 5, 15)], "#d1ac6a")
    im.save(folder / "escort_bell_bronze.png")
    for name, base, light, dark in (
        ("gilt", "#b18b48", "#e1c57e", "#785b32"),
        ("inside", "#56402a", "#715635", "#403323"),
        ("handle", "#482c27", "#6b4031", "#302122"),
        ("cord", "#8f2b26", "#c64a37", "#5c2024"),
    ):
        im = Image.new("RGB", (16, 16), base); d = ImageDraw.Draw(im)
        d.line((1, 0, 1, 15), light); d.line((13, 0, 13, 15), dark)
        if name == "handle":
            for y in (3, 7, 11):
                d.line((3, y, 12, y + 2), dark)
                d.line((3, y - 1, 12, y + 1), light)
        im.save(folder / ("escort_bell_" + name + ".png"))
    im = Image.new("RGB", (16, 32), "#c8a65d"); d = ImageDraw.Draw(im)
    d.rectangle((1, 1, 14, 30), "#e4c47c", "#8d6834", 1)
    d.line([(7, 4), (9, 7), (5, 10), (11, 10), (7, 14), (10, 18), (5, 22), (9, 25), (7, 28)], "#9c3328", 2)
    for y in (6, 16, 24):
        d.line((4, y, 11, y), "#9c3328")
    im.save(folder / "escort_bell_seal.png")


def geometry(blessed=False):
    elements = []

    def box(name, bounds, material, rotation=0, inner=None, uv=None):
        faces = {s: dict(texture="#" + material, uv=uv or [0, 0, 16, 16])
                 for s in ("north", "south", "east", "west", "up", "down")}
        if inner:
            faces[inner]["texture"] = "#inside"
        e = dict(name=name, **{"from": [round(v, 5) for v in bounds[:3]],
                                 "to": [round(v, 5) for v in bounds[3:]]}, faces=faces)
        if rotation:
            e["rotation"] = dict(origin=[8, 8, 8], axis="y", angle=rotation)
        elements.append(e)

    def ring(name, low, high, radius, material="bronze", wall=.43):
        half = radius * math.tan(math.pi / 8) + .035
        for angle in (0, 45):
            bounds = (
                ("N", [8-half, low, 8-radius, 8+half, high, 8-radius+wall], "south"),
                ("S", [8-half, low, 8+radius-wall, 8+half, high, 8+radius], "north"),
                ("W", [8-radius, low, 8-half, 8-radius+wall, high, 8+half], "east"),
                ("E", [8+radius-wall, low, 8-half, 8+radius, high, 8+half], "west"),
            )
            for side, b, inner in bounds:
                v0, v1 = (9.65-high)*16/7.6, (9.65-low)*16/7.6
                ring_uv = [2, round(v0, 4), 14, round(v1, 4)] if material == "bronze" else [0, 0, 16, 16]
                box(f"{name} {angle} {side}", b, material, angle, inner, ring_uv)

    # The mouth stays open. Overlapping thin walls close every stepped seam.
    profile = [(2.3, 2.7, 3.35), (2.7, 3.2, 3.10), (3.2, 3.8, 2.85),
               (3.8, 4.6, 2.65), (4.6, 5.8, 2.50), (5.8, 7.1, 2.40),
               (7.1, 7.8, 2.30), (7.8, 8.35, 2.10), (8.35, 8.85, 1.85),
               (8.85, 9.25, 1.55), (9.25, 9.6, 1.25)]
    for i, (low, high, radius) in enumerate(profile):
        ring(f"Cast shell {i}", low, high, radius)
    ring("Rolled lip", 2.05, 2.32, 3.40, "gilt", .32)
    ring("Fine waist wire", 7.12, 7.27, 2.34, "gilt", .22)
    box("Closed crown", [7, 9.23, 7, 9, 9.65, 9], "bronze")
    box("Clapper stem", [7.84, 2.4, 7.84, 8.16, 9.3, 8.16], "inside")
    box("Clapper", [7.50, 1.48, 7.50, 8.50, 2.58, 8.50], "gilt")
    box("Clapper end", [7.66, 1.32, 7.66, 8.34, 1.62, 8.34], "bronze")
    box("Handle socket", [7.16, 9.5, 7.16, 8.84, 10.2, 8.84], "gilt")
    box("Rosewood grip", [7.42, 10.1, 7.42, 8.58, 14.8, 8.58], "handle")
    for y in (10.22, 14.45):
        box("Grip ferrule", [7.30, y, 7.30, 8.70, y+.25, 8.70], "gilt")
    box("Finial", [7.17, 14.8, 7.32, 8.83, 15.22, 8.68], "gilt")
    box("Finial crest", [7.56, 15.22, 7.52, 8.44, 15.65, 8.48], "bronze")
    box("Cord tie", [7.19, 10.16, 7.19, 8.81, 10.44, 8.81], "cord")
    box("Cord knot", [8.77, 10.07, 7.59, 9.29, 10.65, 8.19], "cord")
    box("Short cord", [9.12, 8.4, 7.59, 9.39, 10.3, 7.87], "cord")
    box("Second cord", [9.48, 8.9, 7.82, 9.73, 10.25, 8.10], "cord")
    if blessed:
        box("Consecrated knot band", [8.99, 9.79, 7.51, 9.49, 10.05, 8.0], "gilt")
        box("Consecrated seal", [7.43, 5.0, 5.46, 8.57, 7.04, 5.59], "seal")
    return elements


def model(blessed=False):
    display = dict(ground=dict(translation=[0, 3, 0], scale=[.40]*3),
                   fixed=dict(rotation=[0, 180, 0], translation=[0, .25, 0], scale=[.76]*3),
                   head=dict(translation=[0, 8, 0], scale=[.65]*3))
    for hand, side in (("right", 1), ("left", -1)):
        first = held([-12, side*15, -side*8], .42)
        # Vanilla's first-person attachment sits low. Raise the wrist so the
        # hanging body stays visible instead of disappearing below the screen.
        first["translation"][1] += FIRST_PERSON_LIFT
        first["translation"][0] -= 1.25
        display["firstperson_" + hand + "hand"] = first
        # The hand layer supplies -90 degrees of pitch; cancel it for a hanging bell.
        display["thirdperson_" + hand + "hand"] = held([90, 0, 0])
    suffix = "_blessed" if blessed else ""
    resources = {key: "chinese_folklore:item/escort_bell_" + key
                 for key in ("bronze", "gilt", "inside", "handle", "cord", "seal")}
    resources["particle"] = resources["bronze"]
    obj = dict(loader="neoforge:separate_transforms", gui_light="front", base=dict(
        parent="minecraft:block/block", textures=resources, elements=geometry(blessed), display=display),
        perspectives=dict(gui=dict(parent="minecraft:item/generated", textures=dict(
            layer0="chinese_folklore:item/escort_bell" + suffix))))
    if not blessed:
        obj["overrides"] = [dict(predicate={"chinese_folklore:blessed": 1},
                                 model="chinese_folklore:item/escort_bell_blessed")]
    return obj


def artwork():
    textures()
    import preview
    preview.texture.cache_clear()
    for blessed in (False, True):
        art = preview.render(model(blessed)["base"], yaw=-17, pitch=8, size=(160, 224), detail=12)
        art = ImageOps.contain(art.crop(art.getbbox()), (26, 30), Image.Resampling.LANCZOS)
        icon = Image.new("RGBA", (32, 32))
        icon.alpha_composite(art, ((32-art.width)//2, (32-art.height)//2))
        icon.save(ASSETS / ("textures/item/escort_bell" + ("_blessed" if blessed else "") + ".png"))


def models():
    for blessed in (False, True):
        obj = model(blessed)
        name = "escort_bell" + ("_blessed" if blessed else "")
        (ASSETS / ("models/item/" + name + ".json")).write_text(
            json.dumps(obj, ensure_ascii=False, indent=2) + "\n", encoding="utf8")
        print(name, len(obj["base"]["elements"]), "cuboids; palm", PALM)


def generate():
    artwork()
    models()


if __name__ == "__main__":
    generate()
