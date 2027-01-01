"""Long Ming saber, with an explicit palm anchor for each display context."""
import json
import math
from pathlib import Path

from PIL import Image, ImageDraw, ImageOps

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / 'src/main/resources/assets/chinese_folklore'
PALM = (8, -3.8, 8)


def held(rotation, scale):
    # Palm-anchor reference: riley-more-weapons/tools/generate_ciling.py.
    # Minecraft applies display XYZ rotation around (8,8,8). Move the grip
    # centre back to that attachment point, including pitch and handedness.
    rx, ry, rz = map(math.radians, rotation)
    reach = (8 - PALM[1]) * scale
    x, y, z = -math.sin(rz) * math.cos(ry), math.cos(rz), math.sin(rz) * math.sin(ry)
    return dict(rotation=rotation, scale=[scale] * 3, translation=[round(reach * v, 5) for v in
                (x, y * math.cos(rx) - z * math.sin(rx), y * math.sin(rx) + z * math.cos(rx))])


def textures():
    folder = ASSETS / 'textures/item'
    # A continuous lengthwise fuller, satin steel and a bright cutting bevel.
    im = Image.new('RGBA', (32, 128)); d = ImageDraw.Draw(im)
    steel = ['#404d5b', '#596b7b', '#91a7b6', '#b9cad1', '#849ba9', '#536775',
             '#718996', '#a9bec8', '#c3d3d8', '#d2dfe1', '#b6c9ce', '#9bb3bd',
             '#c2d3d8', '#dce8e8', '#eff4ec', '#fff9df']
    for x in range(32):
        d.line((x, 0, x, 127), steel[x // 2])
    for y in (12, 31, 58, 93):
        d.line((15, y + 5, 23, y), '#d8e4e6')
    for y in (111, 116, 121):
        d.line((8, y, 13, y - 3), '#b68b4b')
    im.save(folder / 'saber_blade.png')
    im = Image.new('RGBA', (32, 64), '#211c23'); d = ImageDraw.Draw(im)
    for y in range(-16, 80, 12):
        for a, b in ((0, 31), (31, 0)):
            d.line((a, y, b, y + 16), '#0f1720', 7)
            d.line((a, y - 1, b, y + 15), '#812b29', 5)
            d.line((a, y - 2, b, y + 14), '#bd4937', 2)
    for y in (1, 61):
        d.line((0, y, 31, y), '#d4ab64', 2)
    im.save(folder / 'saber_wrap.png')
    im = Image.new('RGBA', (32, 32), '#94703e'); d = ImageDraw.Draw(im)
    d.rectangle((1, 1, 30, 30), '#c8a05b', '#f2d18c', 2)
    d.rectangle((5, 5, 26, 26), '#805631', '#b58a48', 2)
    for y in (10, 20):
        d.line([(7, y + 2), (11, y - 2), (17, y - 2), (20, y), (24, y)], '#edca80', 2)
    im.save(folder / 'saber_brass.png')


def geometry():
    elements = []

    def box(name, bounds, texture, uv=None):
        lo, hi = bounds[:3], bounds[3:]
        faces = {side: dict(texture='#' + texture, uv=[0, 0, 16, 16])
                 for side in ('up', 'down', 'north', 'south', 'west', 'east')}
        if uv:
            for side in ('north', 'south'):
                faces[side]['uv'] = [round(v, 5) for v in uv]
        elements.append(dict(name=name, **{'from': lo, 'to': hi}, faces=faces))

    # A long, slightly flared wrapped grip. Separate metal fittings remain
    # readable at a distance, without a large fantasy crossguard.
    box('Wrapped grip', [7.10, -8.30, 7.18, 8.90, .55, 8.82], 'grip')
    box('Grip collar', [6.97, -.05, 7.04, 9.03, .95, 8.96], 'brass')
    box('Grip collar rim', [6.84, .70, 6.95, 9.16, 1.08, 9.05], 'brass')
    box('Pommel', [6.82, -9.48, 6.95, 9.18, -8.12, 9.05], 'brass')
    box('Pommel cap', [7.02, -9.91, 7.12, 8.98, -9.42, 8.88], 'brass')
    box('Pommel inset', [7.42, -9.25, 6.88, 8.58, -8.46, 9.12], 'grip')
    # Chamfer the oval guard in three nested steps.
    box('Guard centre', [5.10, 1.06, 6.75, 10.90, 1.84, 9.25], 'brass')
    box('Guard outer left', [4.54, 1.18, 7.10, 5.14, 1.71, 8.90], 'brass')
    box('Guard outer right', [10.86, 1.18, 7.10, 11.46, 1.71, 8.90], 'brass')
    box('Guard lower rim', [5.40, .91, 7.02, 10.60, 1.07, 8.98], 'brass')
    box('Guard upper rim', [5.40, 1.83, 7.02, 10.60, 2.02, 8.98], 'brass')
    box('Blade collar', [6.55, 1.86, 7.35, 9.45, 3.55, 8.65], 'brass')
    box('Blade collar lip', [6.46, 2.01, 7.29, 9.54, 2.32, 8.71], 'brass')
    # Each section shares its UV window with its neighbours. The two shallow
    # side bevels produce a real thin cutting edge, rather than a square bar.
    profile = [(3.5, 6.65, 9.28), (15.5, 6.65, 9.28),
               (20.5, 6.56, 9.19), (22.5, 6.40, 9.03), (24, 6.20, 8.83),
               (25.3, 5.96, 8.57), (26.5, 5.69, 8.24), (27.6, 5.40, 7.83),
               (28.6, 5.11, 7.37), (29.45, 4.84, 6.86), (30.15, 4.63, 6.32),
               (30.75, 4.47, 5.79), (31.22, 4.36, 5.27), (31.60, 4.31, 4.79),
               (31.88, 4.30, 4.34)]
    index = 0
    for (a, left0, right0), (b, left1, right1) in zip(profile, profile[1:]):
        count = 1 if a < 20.5 else math.ceil((b-a)/.28)
        for j in range(count):
            lo, hi = a + (b-a)*j/count, a + (b-a)*(j+1)/count
            t = (j+.5)/count
            left, right = left0+(left1-left0)*t, right0+(right1-right0)*t
            edge = right - (right-left)*.24
            v0, v1 = (31.88-hi)*16/28.38, (31.88-lo)*16/28.38
            box(f'Steel {index}', [left, lo, 7.62, edge, hi, 8.38], 'blade', [0, v0, 12.16, v1])
            box(f'Cutting bevel {index}', [edge, lo, 7.85, right, hi, 8.15], 'blade', [12.16, v0, 16, v1])
            index += 1
    assert all(-16 <= v <= 32 for e in elements for key in ('from', 'to') for v in e[key])
    return elements


def generate():
    textures()
    display = dict(ground=dict(rotation=[0, 0, 78], translation=[0, 3, 0], scale=[.40] * 3),
                   fixed=dict(rotation=[0, 0, -45], translation=[-.65, -.65, 0], scale=[.46] * 3),
                   head=dict(rotation=[0, 180, 0], translation=[0, 10, 0], scale=[.65] * 3))
    for hand, side in (('right', 1), ('left', -1)):
        display['firstperson_' + hand + 'hand'] = held([-32, side * 90, -side * 10], .78)
        display['thirdperson_' + hand + 'hand'] = held([0, side * 90, side * 35], 1)
    model = dict(loader='neoforge:separate_transforms', gui_light='front', base=dict(
        parent='minecraft:block/block', render_type='minecraft:cutout', textures={
            'blade': 'chinese_folklore:item/saber_blade', 'grip': 'chinese_folklore:item/saber_wrap',
            'brass': 'chinese_folklore:item/saber_brass', 'particle': 'chinese_folklore:item/saber_brass'},
        elements=geometry(), display=display), perspectives=dict(gui=dict(parent='minecraft:item/generated',
        textures=dict(layer0='chinese_folklore:item/xiuchun_saber'))))
    (ASSETS / 'models/item/xiuchun_saber.json').write_text(
        json.dumps(model, ensure_ascii=False, indent=2) + '\n', encoding='utf8')
    # The inventory silhouette comes from the shipped geometry and textures.
    import preview
    preview.texture.cache_clear()
    art = preview.render(model['base'], yaw=0, pitch=0, size=(180, 640), detail=18)
    art = art.rotate(-43, Image.Resampling.NEAREST, expand=True)
    art = ImageOps.contain(art.crop(art.getbbox()), (62, 62), Image.Resampling.NEAREST)
    icon = Image.new('RGBA', (64, 64)); icon.alpha_composite(art, ((64-art.width)//2, (64-art.height)//2))
    icon.save(ASSETS / 'textures/item/xiuchun_saber.png')
    print('Xiuchun saber:', len(model['base']['elements']), 'cuboids; palm', PALM)


if __name__ == '__main__':
    generate()
