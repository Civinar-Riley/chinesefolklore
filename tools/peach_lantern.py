"""Low-cost peachwood gauze lantern: eleven boxes and a 64px atlas per light state."""
import json
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / 'src/main/resources/assets/chinese_folklore'
B = 'chinese_folklore:block/'


def texture(lit):
    im = Image.new('RGB', (64, 64), '#78452e')
    d = ImageDraw.Draw(im)
    # Warm gauze centre; frame colours are identical in both light states.
    for y in range(32):
        for x in range(32):
            glow = max(0, 1 - ((x - 15.5) / 22) ** 2 - ((y - 15.5) / 24) ** 2)
            base = (224, 188, 129) if lit else (185, 166, 128)
            lift = (27, 42, 48) if lit else (19, 20, 20)
            grain = ((x * 17 + y * 31) % 5) - 2
            im.putpixel((x, y), tuple(min(255, round(c + a * glow + grain)) for c, a in zip(base, lift)))
    brown, amber, light = '#814a2d', '#b78042', '#e4b866'
    d.rectangle((1, 1, 30, 30), outline=brown)
    for x, sx in ((3, 1), (28, -1)):
        for y, sy in ((3, 1), (28, -1)):
            d.line([(x, y + 5 * sy), (x, y), (x + 7 * sx, y),
                    (x + 7 * sx, y + 3 * sy), (x + 3 * sx, y + 3 * sy)], fill=brown)
            d.point((x + sx, y + sy), fill=light)
    d.line([(16, 6), (25, 15), (16, 24), (7, 15), (16, 6)], fill=amber)
    d.line([(16, 8), (23, 15), (16, 22), (9, 15), (16, 8)], fill=brown)
    # Five-petal peach blossom within the diamond fretwork.
    for bounds in ((14, 10, 17, 14), (17, 12, 21, 15), (17, 16, 20, 19),
                   (12, 16, 16, 19), (11, 12, 15, 15)):
        d.ellipse(bounds, fill='#a66a43')
    d.rectangle((15, 14, 17, 16), fill='#d8a75d')
    d.point((16, 15), fill='#f4d28b')
    # Moulded horizontal rails, fine brass inlay and a return-key band.
    shades = ('#4d2d22', '#be884b', '#e7bd75', '#875033', '#663a28', '#875033', '#b17a43', '#482a21')
    for y, color in enumerate(shades):
        d.line((32, y, 63, y), fill=color)
    for x in range(34, 63, 8):
        d.line([(x, 5), (x, 3), (x + 5, 3), (x + 5, 5), (x + 3, 5)], fill='#c69858')
    for x in range(32, 40):
        color = ('#5b3325', '#7b452d', '#aa7044', '#945b37', '#9c633b', '#825032', '#6b3c29', '#472a21')[x - 32]
        d.line((x, 8, x, 31), fill=color)
    for y in (10, 29):
        d.line((32, y, 39, y), fill='#c19353')
    for x, y, end in ((34, 14, 21), (37, 18, 26)):
        d.line((x, y, x, end), fill='#71402a')
    # Opaque copper and silk keep the ordinary solid chunk layer.
    for x in range(48, 56):
        c = ('#60452b', '#8d6537', '#b78d4c', '#d9b66c', '#c19a54', '#a27a40', '#805a32', '#513b27')[x - 48]
        d.line((x, 8, x, 31), fill=c)
    for x in range(56, 64):
        c = ('#612923', '#85382b', '#b45138', '#cd7049', '#b04b34', '#c06442', '#8d382b', '#602923')[x - 56]
        d.line((x, 8, x, 31), fill=c)
    for y, color in ((8, '#8b6033'), (9, '#dfba6b'), (10, '#a87a3f'), (11, '#712f25'), (15, '#e0af58')):
        d.line((56, y, 63, y), fill=color)
    for y in (18, 23, 28):
        for x in (57, 59, 61):
            d.point((x, y), fill='#713027')
    for y in range(32, 64):
        for x in range(32, 64):
            tone = (x * 3 + (y // 3) * 5) % 9 - 4
            im.putpixel((x, y), (122 + tone, 72 + tone, 44 + tone))
    d.rectangle((33, 33, 62, 62), outline='#4e2d22')
    d.rectangle((35, 35, 60, 60), outline='#bd8c4e')
    for y in (40, 48, 56):
        d.line((38, y, 57, y), fill='#6b3d29')
    return im


def geometry():
    parts = []
    uv = dict(paper=[0, 0, 8, 8], rail=[8, 0, 16, 2], post=[8, 2, 10, 8],
              wood=[8, 8, 16, 16], brass=[12, 2, 14, 8], silk=[14, 2, 16, 8])

    def box(name, bounds, material, sides=('north', 'east', 'south', 'west', 'up', 'down')):
        faces = {side: dict(texture='#atlas', uv=uv['wood' if side in ('up', 'down') else material]) for side in sides}
        parts.append(dict(name=name, **{'from': list(bounds[:3]), 'to': list(bounds[3:])}, faces=faces))

    vertical = ('north', 'east', 'south', 'west')
    box('recessed gauze and peach blossom fretwork', (4.5, 4.4, 4.5, 11.5, 12.6, 11.5), 'paper', vertical)
    for x in (4, 11.25):
        for z in (4, 11.25):
            box('slender peachwood stile', (x, 4.4, z, x + .75, 12.6, z + .75), 'post', vertical)
    box('lower rebated frame', (3.5, 3.5, 3.5, 12.5, 4.4, 12.5), 'rail')
    box('projecting cornice', (3.5, 12.6, 3.5, 12.5, 13.5, 12.5), 'rail')
    box('stepped crown', (4.25, 13.5, 4.25, 11.75, 14.4, 11.75), 'rail', (*vertical, 'up'))
    box('recessed foot', (4.5, 2.95, 4.5, 11.5, 3.5, 11.5), 'rail', (*vertical, 'down'))
    box('slim copper suspension', (7.45, 14.4, 7.45, 8.55, 16, 8.55), 'brass', (*vertical, 'up'))
    parts[-1]['faces']['up']['uv'] = [12, 2, 14, 4]
    box('bound silk tassel', (7.3, 0, 7.65, 8.7, 2.95, 8.35), 'silk', (*vertical, 'down'))
    parts[-1]['faces']['down']['uv'] = [14, 7, 16, 8]
    return parts


def generate(assets=ASSETS):
    folder = assets / 'textures/block'
    folder.mkdir(parents=True, exist_ok=True)
    parts = geometry()
    assert len(parts) == 11 and sum(len(p['faces']) for p in parts) == 52
    for lit in (True, False):
        suffix = '' if lit else '_off'
        atlas = 'peach_lantern_' + ('on' if lit else 'off')
        texture(lit).save(folder / (atlas + '.png'), optimize=True)
        model = dict(parent='minecraft:block/block',
                     textures=dict(atlas=B + atlas, particle=B + 'peach_timber'), elements=parts)
        path = assets / ('models/block/peach_lantern' + suffix + '.json')
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(json.dumps(model, ensure_ascii=False, indent=2) + '\n', encoding='utf8')


if __name__ == '__main__':
    generate()
