"""Reference plates for the redesigned items, using only the installed models and textures."""
import json

from PIL import Image, ImageDraw, ImageOps

import preview
from courtyard_preview import font
from craft import fit


INK, RED, GREY, RULE = '#263f40', '#9f3e30', '#635f4e', '#c9beaa'
WIDTH, HEIGHT = 1680, 1120


class Plate:
    def __init__(self, title, section):
        self.image = Image.new('RGB', (WIDTH, HEIGHT), '#f4f0e6')
        self.draw = ImageDraw.Draw(self.image)
        self.draw.rectangle((62, 45, 71, 111), fill=RED)
        self.label(94, 76, title, 46, anchor='lm')
        self.label(1618, 82, section, 25, RED, 'rm')
        for y in (142, 1032):
            self.draw.line((62, y, 1618, y), INK, width=2)
        self.label(62, 1072, 'CHINESE FOLKLORE   /   ' + preview.VERSION, 19, GREY, 'lm')
        self.label(1618, 1072, '按游戏模型与贴图绘制，各件独立缩放', 20, GREY, 'rm')

    def label(self, x, y, value, size=28, color=INK, anchor='mm'):
        self.draw.text((x, y), value, font=font(size), fill=color, anchor=anchor)

    def paste(self, art, x, y):
        self.image.paste(art, (x - art.width // 2, y - art.height // 2), art)

    def model(self, model, x, y, width, height, yaw=-26, pitch=18, layers=()):
        art = preview.render(model, yaw, pitch, size=(width, height), detail=48, extra_layers=layers)
        self.paste(ImageOps.contain(art, (width, height), Image.Resampling.LANCZOS), x, y)

    def texture(self, name, x, y, scale):
        with Image.open(preview.ASSETS / 'textures' / (name + '.png')) as source:
            art = source.convert('RGBA')
        art = art.crop(art.getbbox())
        self.paste(art.resize((art.width * scale, art.height * scale), Image.Resampling.NEAREST), x, y)

    def save(self, file):
        folder = preview.ROOT / '预览图'
        folder.mkdir(exist_ok=True)
        self.image.save(folder / (file + '.webp'), lossless=True)


def minerals_and_charms():
    page = Plate('朱砂与八道符箓', '矿石与符纸  /  01')
    for i, (key, name) in enumerate([('cinnabar_ore', '朱砂矿石'), ('deepslate_cinnabar_ore', '深层朱砂矿石'),
                                     ('cinnabar_cluster', '朱砂晶簇'), ('cinnabar', '朱砂'), ('talisman_paper', '符纸')]):
        x = 218 + 311 * i
        if i < 3:
            page.model(key, x, 327, 263, 245, pitch=23)
        else:
            page.texture('item/' + key, x, 327, 4)
        page.label(x, 505, name)
    page.draw.line((62, 562, 1618, 562), RULE)
    charms = ['sealing_talisman', 'explosive_talisman', 'revelation_talisman', 'house_ward',
              'swift_talisman', 'cleanse_talisman', 'guard_talisman', 'thunder_talisman']
    for i, name in enumerate(charms):
        x = 161 + 194 * i
        page.texture('item/' + name, x, 768, 5)
        kind = 'block' if name == 'house_ward' else 'item'
        page.label(x, 968, preview.NAMES[f'{kind}.chinese_folklore.{name}'])
    page.save('195-朱砂与八道符箓')


def weapons():
    page = Plate('桃木剑、铜钱剑与拂尘', '法器与背包图标  /  02')
    items = [('peach_sword', '桃木剑'), ('peach_sword_blessed', '开光桃木剑'),
             ('peach_sword_tempered', '金线强化桃木剑'), ('coin_sword', '铜钱剑'),
             ('coin_sword_blessed', '开光铜钱剑'), ('taoist_whisk', '拂尘')]
    for i, (item, label) in enumerate(items):
        data = json.loads((preview.ASSETS / 'models/item' / (item + '.json')).read_bytes())
        x = 193 + 259 * i
        page.model(data['base'], x, 483, 242, 570, -15, 6)
        page.label(x, 824, label)
        page.draw.line((x - 60, 867, x + 60, 867), RULE)
        icon = data['perspectives']['gui']['textures']['layer0'].split(':')[1]
        page.texture(icon, x, 943, 2)
    page.save('196-桃木剑铜钱剑与拂尘')


def closed_coffin(name):
    """Join the two placed blocks, including the actual chain, lock and seal layers."""
    state = json.loads((preview.ASSETS / 'blockstates' / (name + '.json')).read_bytes())
    layers = []
    for head in (True, False):
        properties = dict(head=str(head).lower(), facing='north', upright='false', open='false',
                          seal='1' if name in ('warded_coffin', 'chained_coffin') else '0')
        for part in state['multipart']:
            if not all(properties[k] in values.split('|') for k, values in part['when'].items()):
                continue
            key = part['apply']['model'].split(':')[1]
            model = json.loads((preview.ASSETS / 'models' / (key + '.json')).read_bytes())
            model['elements'] = fit(model['elements'], offset=(0, 0, 0 if head else 16))
            layers.append(model)
    return layers


def furniture():
    page = Plate('供桌与五种棺材', '木作与封印  /  03')
    for i, (wood, label) in enumerate([('peach', '桃木供桌'), ('dark_oak', '深色橡木供桌')]):
        x = 450 + i * 780
        page.model(wood + '_altar_inventory', x, 327, 634, 264, -21, 15)
        page.label(x, 506, label)
    page.draw.line((62, 562, 1618, 562), RULE)
    for i, kind in enumerate(('wooden', 'black', 'vermilion', 'warded', 'chained')):
        key = kind + '_coffin'
        layers = closed_coffin(key)
        x = 218 + 311 * i
        page.model(layers[0], x, 767, 288, 318, 144, 38, layers[1:])
        page.label(x, 972, preview.NAMES['block.chinese_folklore.' + key])
    page.save('197-供桌与五种棺材')


def paper():
    page = Plate('门神与窗花', '门庭贴饰  /  04')
    for i, (key, name) in enumerate([('qin', '秦琼'), ('yuchi', '尉迟恭')]):
        x = 262 + i * 397
        page.texture('block/door_god_' + key, x, 555, 2)
        page.label(x, 913, name)
    page.draw.line((855, 193, 855, 979), RULE)
    for i, key in enumerate(('red', 'dragon', 'phoenix', 'fish')):
        x, y = 1065 + 356 * (i % 2), 371 + 404 * (i // 2)
        page.texture('block/' + key + '_papercut', x, y, 2)
        page.label(x, y + 168, preview.NAMES[f'block.chinese_folklore.{key}_papercut'])
    page.save('198-门神与窗花')


def bronze_and_incense():
    page = Plate('双鼎、铸钱炉与香', '香火与铸造  /  05')
    vessels = [('round_bronze_ding', '三足圆鼎', 8, 12),
               ('square_bronze_ding', '四足方鼎', 19, 12),
               ('coin_mint', '铸钱炉 · 熄火', -27, 21),
               ('coin_mint_lit', '铸钱炉 · 生火', -27, 21)]
    for index, (model, label, yaw, pitch) in enumerate(vessels):
        x = 257 + index * 389
        page.model(model, x, 350, 336, 306, yaw, pitch)
        page.label(x, 548, label)
    page.draw.line((62, 605, 1618, 605), RULE)
    for index, (model, label) in enumerate([('incense', '落地 · 未点燃'), ('incense_lit', '落地 · 已点燃')]):
        x = 218 + 311 * index
        page.model(model, x, 789, 240, 266, -17, 12)
        page.label(x, 965, label)
    page.draw.line((684, 660, 684, 982), RULE)
    for index, (key, label) in enumerate([('incense', '香'), ('lit_incense', '点燃的香'), ('incense_ash', '香灰')]):
        x = 840 + 311 * index
        page.texture('item/' + key, x, 789, 4 if index < 2 else 5)
        page.label(x, 965, label)
    page.save('199-双鼎铸钱炉与香')


def ding_placement():
    """Show each unfilled vessel and project the feet hidden below its rim."""
    page = Plate('双鼎的摆放方向', '玩家视角  /  06')
    page.draw.line((840, 180, 840, 991), RULE)
    for x, key, name in [(450, 'round_bronze_ding', '三足圆鼎'), (1230, 'square_bronze_ding', '四足方鼎')]:
        model = json.loads((preview.ASSETS / 'models/block' / (key + '.json')).read_bytes())
        page.label(x, 204, name, 34)
        # Passing the base model directly shows the empty vessel as it is first placed.
        page.model(model, x, 386, 382, 278, yaw=0, pitch=9)
        page.draw.line((x - 310, 567, x + 310, 567), RULE)
        top = preview.render(model, yaw=0, pitch=90, size=(330, 330), detail=32)
        top.putalpha(top.getchannel('A').point(lambda v: round(v * .29)))
        cy = 771
        page.paste(top, x, cy)
        # Local north (low Z) faces the player. Looking south puts east on the left.
        ends = [v for e in model['elements'] for v in (e['from'], e['to'])]
        scale = (top.width - 1) / (max(v[0] for v in ends) - min(v[0] for v in ends))
        for e in model['elements']:
            a, b = e['from'], e['to']
            if a[1] != 0 and b[1] != 16:
                continue
            left, right = [round(x + (8 - v[0]) * scale) for v in (b, a)]
            up, down = [round(cy + (8 - v[2]) * scale) for v in (b, a)]
            if b[1] == 16:
                page.draw.rectangle((left, up, right, down), fill='#b1894c', outline=INK, width=2)
                side = -1 if right < x else 1
                page.draw.line((x + side * 168, cy, x + side * 219, cy), INK, width=2)
                page.label(x + side * 268, cy, '左耳' if side < 0 else '右耳', 25)
            else:
                near = up > cy
                page.draw.rectangle((left, up, right, down), fill=RED if near else INK, outline='#fff8e8', width=2)
                page.label((left + right) // 2, (up + down) // 2, '前' if near else '后', 23, '#fff8e8')
        page.draw.polygon([(x, 953), (x - 11, 966), (x + 11, 966)], fill=RED)
        page.label(x, 990, '玩家站位', 25, RED)
    page.save('216-双鼎摆放方向')


if __name__ == '__main__':
    minerals_and_charms()
    weapons()
    furniture()
    paper()
    bronze_and_incense()
    ding_placement()
