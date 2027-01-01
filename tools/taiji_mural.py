"""Make the portable mural from the temple's original nine texture tiles."""
from PIL import Image, ImageDraw, ImageFont
from mortuary import A, D, M, V, read, write
from wildlife import localize, recipe, tag

NAME = 'taiji_mural'


def generate():
    # Reuse the exact temple block models, keeping the full three-block dimensions.
    write(A / f'blockstates/{NAME}.json', read(A / 'blockstates/temple_panel.json'))
    art = Image.new('RGBA', (48, 48))
    for tile in range(9):
        art.paste(Image.open(A / f'textures/block/temple_panel_{tile}.png'),
                  (tile % 3 * 16, tile // 3 * 16))
    (A / 'textures/item').mkdir(parents=True, exist_ok=True)
    art.save(A / f'textures/item/{NAME}.png')
    item = dict(parent=V+'block/block', textures=dict(
        art=M+'item/'+NAME, wood=M+'block/altar_wood', particle=M+'item/'+NAME),
        elements=[dict(**{'from': [0, 0, 5.333333], 'to': [16, 16, 10.666667]}, faces={
            face: dict(texture='#art' if face == 'north' else '#wood', uv=[0, 0, 16, 16])
            for face in ['north', 'south', 'east', 'west', 'up', 'down']})],
        display=dict(gui=dict(rotation=[8, 165, 0], translation=[0, 0, 0], scale=[.85, .85, .85]),
                     ground=dict(rotation=[0, 0, 0], translation=[0, 3, 0], scale=[.4, .4, .4]),
                     fixed=dict(rotation=[0, 180, 0], translation=[0, 0, 0], scale=[.85, .85, .85]),
                     firstperson_righthand=dict(rotation=[0, 165, 0], translation=[1, 2, 0], scale=[.55, .55, .55]),
                     thirdperson_righthand=dict(rotation=[75, 135, 0], translation=[0, 2.5, 0], scale=[.375, .375, .375])))
    write(A / f'models/item/{NAME}.json', item)
    recipe(NAME, dict(type=V+'crafting_shaped', category='building',
                     pattern=['PPP', 'BWG', 'PPP'],
                     key=dict(P=dict(item=V+'dark_oak_planks'), B=dict(item=V+'black_dye'),
                              W=dict(item=V+'white_dye'), G=dict(item=V+'gold_nugget')),
                     result=dict(id=M+NAME, count=1)), V+'dark_oak_planks')
    write(D / f'loot_table/blocks/{NAME}.json', dict(type=V+'block', pools=[dict(rolls=1,
          entries=[dict(type=V+'item', name=M+NAME)], conditions=[dict(condition=V+'survives_explosion')])]))
    tag('block', 'mineable/axe', [NAME])
    localize({
        'block.taiji_mural': ('太极壁画', 'Grand Taiji Mural'),
        'mural.placement': ('完整 3×3×1 壁画；点击位置为底边中央，正面朝向你',
                            'Full 3×3×1 wall; clicked cell is bottom centre, facing you'),
        'mural.recovery': ('拆除任意一格，整幅回收一件', 'Break any section to recover one complete mural'),
        'advancement.taiji_at_home': ('太极入室', 'Taiji at Home'),
        'advancement.taiji_at_home_desc': ('亲手摆下一整幅太极壁画', 'Place a complete Grand Taiji Mural')})
    write(D / 'advancement/taiji_at_home.json', dict(parent=M+'first_material', display=dict(
        icon=dict(id=M+NAME), title=dict(translate='advancement.chinese_folklore.taiji_at_home'),
        description=dict(translate='advancement.chinese_folklore.taiji_at_home_desc'),
        frame='task', show_toast=True, announce_to_chat=False, hidden=False), criteria=dict(placed=dict(
            trigger=V+'placed_block', conditions=dict(location=[dict(
                condition=V+'block_state_property', block=M+NAME, properties=dict(tile='7'))])))))
    for lang in ['zh_cn', 'en_us']:
        cn = lang == 'zh_cn'
        write(A / f'patchouli_books/minsu_zhiguai/{lang}/entries/taiji_mural.json', dict(
            name='太极壁画' if cn else 'Grand Taiji Mural', category=M+'basics', icon=M+NAME, sortnum=35, pages=[dict(
                type='patchouli:text', title='把道观壁画带回家' if cn else 'The temple mural at home',
                text=('道观同款原幅图案，宽三格、高三格、厚一格。$(br2)面对壁画正面，点击地面或墙面放置。点击位置为底边中央，左右各留一格、上方留两格。九格内有方块、液体或实体挡住时，不放置、不扣物品。$(br2)拆任意一格只回收一件整幅；创造模式拆除不掉落。首次成功放置解锁「太极入室」。' if cn else
                      'Original temple artwork: 3 wide, 3 high, 1 deep.$(br2)Click the bottom centre; the art faces you. Leave one cell on each side and two above. All nine cells must be clear of blocks, fluids and mobs. Failed placement keeps the item.$(br2)Break any part to recover one mural. Creative breaking drops nothing. Place it to earn Taiji at Home.')),
                dict(type='patchouli:crafting', recipe=M+NAME, text=(
                    '六块深色橡木木板、黑白染料各一份、金粒一颗。可在创造物品栏搜索「太极壁画」，对道观原壁画按选取方块键也能拿到。' if cn else
                    'Six dark oak planks, one black dye, one white dye and one gold nugget. Find Grand Taiji Mural in the creative inventory, or pick a block from the original temple mural.'))]))


def preview():
    import preview as renderer
    def font(size):
        return ImageFont.truetype(renderer.FONT, size)
    # Expand the shipped orientable models to their actual 3 x 3 wall arrangement.
    textures, elements = {}, []
    for tile in range(9):
        model = read(A / f'models/block/temple_panel_{tile}.json')
        for key, value in model['textures'].items():
            textures[f'{key}{tile}'] = value
        x, y = (2-tile % 3)*16, (2-tile // 3)*16
        elements.append(dict(**{'from': [x, y, 0], 'to': [x+16, y+16, 16]}, faces={
            face: dict(texture='#'+('front' if face == 'north' else 'top' if face in ['up', 'down'] else 'side')+str(tile), uv=[0, 0, 16, 16])
            for face in ['north', 'south', 'east', 'west', 'up', 'down']}))
    model = dict(textures=textures, elements=elements)
    sheet = Image.new('RGB', (1440, 960), '#eee9de'); d = ImageDraw.Draw(sheet)
    d.text((65, 54), '太极入室 · 完整太极壁画', font=font(42), fill='#3e4037')
    d.line((65, 128, 1375, 128), fill='#81715b', width=2)
    for cx, cy, data, size, label in [(470, 485, model, (700, 600), '原幅图案 / 3×3×1 装饰墙'),
                                      (1125, 480, read(A / f'models/item/{NAME}.json'), (300, 330), '独立物品 / 一件整幅')]:
        art = renderer.render(data, -13, 7, size=size, detail=18)
        sheet.paste(art, (cx-art.width//2, cy-art.height//2), art)
        d.text((cx, 820), label, font=font(28), fill='#554b3e', anchor='mm')
    d.line((65, 875, 1375, 875), fill='#81715b', width=2)
    d.text((65, 917), '按游戏内实际模型与贴图绘制', font=font(23), fill='#746655')
    folder = renderer.ROOT / '预览图'; folder.mkdir(exist_ok=True)
    sheet.save(folder / '220-太极壁画模型与物品.webp', lossless=True)


if __name__ == '__main__':
    import sys
    preview() if '--preview' in sys.argv else generate()
