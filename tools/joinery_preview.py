"""Architectural catalogue drawn directly from the block models and their textures."""
from PIL import Image, ImageDraw
from courtyard_preview import font
import preview


def generate():
    paper, ink, grey, red, rule = '#f0ede4', '#233f41', '#566965', '#a44932', '#abad9e'
    sheet = Image.new('RGB', (1780, 1330), paper)
    draw = ImageDraw.Draw(sheet)

    def label(x, y, text, size, color=ink, anchor='mm'):
        draw.text((x, y), text, font=font(size), anchor=anchor, fill=color)

    def model(name, x, y, yaw, pitch, width, height):
        art = preview.render(name, yaw, pitch)
        scale = min(width / art.width, height / art.height)
        art = art.resize(tuple(round(n * scale) for n in art.size), Image.Resampling.LANCZOS)
        sheet.paste(art, (x - art.width // 2, y - art.height // 2), art)

    draw.rectangle((60, 45, 69, 108), fill=red)
    label(91, 74, '窗棂与梁架', 46, anchor='lm')
    label(1720, 78, '民俗器物  /  22', 22, grey, 'rm')
    for y in (140, 549, 1241):
        draw.line((60, y, 1720, y), fill=rule, width=2)
    axes = [269, 683, 1097, 1511]
    upper = [('peach_meander_lattice', 12, 6), ('dark_oak_dragon_lattice', 12, 6),
             ('vermilion_dougong', 32, 16), ('eave_tile', 27, 27)]
    for x, (name, yaw, pitch) in zip(axes, upper):
        model(name, x, 319, yaw, pitch, 325, 277)
        label(x, 496, preview.NAMES['block.chinese_folklore.' + name], 28)

    label(60, 592, '四种接法', 26, red, 'lm')
    label(1720, 592, '朱漆木雕花横梁与青砖院墙', 22, grey, 'rm')
    joints = [('', '直连', 'EW'), ('_corner', '转角', 'NE'),
              ('_tee', '丁字', 'NES'), ('_cross', '十字', 'NESW')]
    for x, (suffix, title, sides) in zip(axes, joints):
        model('vermilion_carved_beam' + suffix, x, 751, 29, 46, 305, 225)
        model('courtyard_wall' + suffix, x, 1014, 29, 33, 305, 250)
        # The plan view makes the rear arm visible even when the wall hides it.
        for side in sides:
            dx, dy = {'N': (0, -18), 'E': (18, 0), 'S': (0, 18), 'W': (-18, 0)}[side]
            draw.line((x-51, 1187, x-51+dx, 1187+dy), fill=red, width=7)
        label(x+16, 1186, title, 28)
    label(60, 1282, 'CHINESE FOLKLORE   /   ' + preview.VERSION, 18, grey, 'lm')
    label(1720, 1282, '按游戏内模型与贴图绘制，各件独立缩放', 19, grey, 'rm')
    folder = preview.ROOT / '预览图'
    folder.mkdir(exist_ok=True)
    sheet.save(folder / '194-窗棂与梁架模型.webp', lossless=True)


if __name__ == '__main__':
    generate()
