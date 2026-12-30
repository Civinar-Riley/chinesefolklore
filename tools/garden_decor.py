"""Bamboo shade, bronze bell, wooden fish, wind chime and a single-stick table censer."""
import math
import random
import struct
from PIL import Image, ImageDraw
from mortuary import A, D, M, V, read, write
from relics import part
from king import save_sound
from wildlife import localize, recipe, tag

B = M + 'block/'
BLIND, BELL, FISH, CHIME, CENSER = 'bamboo_blind', 'bronze_bell', 'wooden_fish', 'wind_chime', 'table_censer'
TITLES = {BLIND: ('竹帘', 'Bamboo Blind'), BELL: ('铜钟', 'Bronze Bell'), FISH: ('木鱼', 'Wooden Fish'),
          CHIME: ('风铃', 'Wind Chime'), CENSER: ('桌面香炉', 'Table Censer')}
CAPTIONS = {BELL: ('铜钟鸣响', 'Bronze bell tolls'), FISH: ('木鱼轻叩', 'Wooden fish knocks'),
            CHIME: ('风铃轻响', 'Wind chime tinkles')}
BRASS, GOLD, AGED, PATINA, PINE = '#c88b47', '#ffde86', '#62432e', '#34756c', '#193f40'
RUST, RED, CREAM, INK = '#671f1c', '#bb352c', '#fff0ba', '#27171a'


def textures():
    def save(key, image):
        image.save(A / f'textures/block/garden_{key}.png')

    def grain(key, color, size=16, contrast=8):
        image = Image.new('RGB', (size, size), color)
        base = image.getpixel((0, 0))
        rng = random.Random(key)
        for y in range(size):
            for x in range(size):
                delta = rng.randint(-contrast, contrast) + (x // 3 + 2*y // 7) % 4 - 2
                image.putpixel((x, y), tuple(max(0, min(255, c + delta)) for c in base))
        return image, ImageDraw.Draw(image)

    for key, color in [('brass', '#bd8546'), ('edge', '#e2aa55'), ('aged', AGED), ('red', RED), ('cord', RUST),
                       ('jade', PATINA), ('teak', '#984020'), ('straw', '#b07936'),
                       ('black', INK), ('soot', '#615352'), ('ash', '#bbb1a1'), ('ember', '#ff6e28')]:
        im, d = grain(key, color)
        if key in ('brass', 'edge', 'jade', 'teak', 'straw'):
            d.line((0, 0, 15, 0), {'teak': '#dc7836', 'jade': '#7db9a2'}.get(key, GOLD))
            d.line((0, 15, 15, 15), PINE if key == 'jade' else AGED)
        if key == 'ember':
            d.rectangle((0, 0, 15, 6), CREAM)
        save(key, im)

    # Fine bamboo slats tied with two vertical cords, and a small brush-painted bamboo grove.
    im, d = grain('blind', '#d8af63', 64, 6)
    for y in range(0, 64, 4):
        d.line((0,y,63,y), '#89612d'); d.line((0,y+1,63,y+1), '#f2ce78')
        x = (13*y + 7) % 64
        d.line((x,y+1,x,y+3), '#ad7f3e')
    for x in (5, 57):
        d.line((x,0,x,63), PINE, width=2)
        for y in range(0,64,4): d.line((x,y+1,x+1,y+2), '#78a182')
    for a,b,c,color in [(11,20,14,'#50654a'), (27,33,0,'#354b35'), (42,37,23,'#74804b')]:
        d.line((a,63,b,c), color, width=2)
        for y in range(57,c,-13):
            x = a + round((b-a)*(63-y)/(63-c))
            d.line((x-2,y,x+2,y), color); d.line((x-1,y+1,x+1,y+1), '#c5a75e')
    for x,y,k in [(16,31,-1),(17,31,1),(28,48,-1),(31,24,1),(32,11,-1),(41,46,1),(38,31,1)]:
        d.line((x,y,x+9*k,y-6), '#455c40')
        for dx,dy,lx,ly in [(4,-3,3,-9),(5,-3,7,5),(8,-5,8,-5),(8,-5,8,1)]:
            a,b=x+dx*k,y+dy
            d.polygon(((a,b),(a+lx*k//2-1,b+ly//2-1),(a+lx*k,b+ly),(a+lx*k//2+1,b+ly//2+1)), '#304e38')
    save('blind',im)
    im,d = grain('roll','#d1a25b',32)
    for y in range(1,32,5): d.line((0,y,31,y),'#916634',width=2)
    for x in (3,28): d.line((x,0,x,31),PINE,width=2)
    save('roll',im)

    # Raised bosses flank a central seal. Narrow bands use a continuous meander.
    im,d = grain('bell','#966336',32,11)
    for x in (0, 10, 20, 30): d.rectangle((x,0,x+1,31), AGED)
    for y in (0, 29):
        d.rectangle((0,y,31,y+2),BRASS); d.line((0,y,31,y),GOLD)
    for x in (2,6,22,26):
        for y in (5,12,19,25):
            d.rectangle((x,y,x+3,y+3),AGED);d.rectangle((x,y,x+2,y+2),BRASS);d.point((x,y),GOLD)
    d.rectangle((11,4,20,27),PINE,outline=GOLD)
    d.line([(15,6),(15,10),(13,10),(13,14),(18,14),(18,18),(13,18),(13,22),(16,22),(16,25)],GOLD,width=2)
    d.point((18,9),CREAM);save('bell',im)
    im,d = grain('meander',PINE,32)
    for x in range(0,32,8):
        d.line([(x,25),(x,7),(x+6,7),(x+6,25),(x+3,25),(x+3,14)],BRASS,width=2)
    for y in (1,30):d.line((0,y,31,y),GOLD,width=2)
    save('meander',im)
    im,d = grain('cloud',PATINA,32)
    for y in (0,30):d.line((0,y,31,y),GOLD,width=2)
    for x,y in [(2,12),(10,6),(18,15)]:
        d.line([(x,y+8),(x+10,y+8),(x+10,y),(x+3,y),(x+3,y+4),(x+6,y+4)],'#efc478',width=2)
    save('cloud',im)
    im,d = grain('slip','#f0e4b6',16)
    d.rectangle((0,0,15,15),outline=RUST); d.rectangle((5,2,10,4),RED)
    d.polygon([(1,11),(6,6),(11,11)],PATINA);d.polygon([(7,12),(12,8),(15,12)],PINE)
    d.line((2,13,13,13),PATINA);save('slip',im)

    im,d = grain('carving','#a34922',32,10)
    for x in (1,20):
        d.polygon([(x,16),(x+4,9),(x+9,8),(x+10,17),(x+7,23),(x+3,19)],'#733121',outline='#f2a347',width=2)
        d.rectangle((x+3,11,x+7,16),GOLD);d.rectangle((x+4,12,x+6,15),INK)
        d.point((x+4,12),CREAM)
    d.line([(11,14),(15,10),(19,14),(19,20),(15,24),(11,20),(11,14)],BRASS,width=2)
    d.rectangle((14,15,16,19),RUST)
    # The resonating slit widens to two round holes behind the carved rim.
    d.line((6,26,25,26),BRASS,width=3); d.line((6,26,25,26),INK,width=2)
    for x in (6,25): d.ellipse((x-2,24,x+2,28),fill=INK)
    save('carving',im)
    im,d=grain('foot','#905a32',16,9)
    d.rectangle((0,0,15,2),fill=AGED); d.line((0,3,15,3),BRASS)
    d.rectangle((0,12,15,15),fill=BRASS); d.line((0,12,15,12),GOLD)
    d.line((3,5,3,10),'#be8545'); d.line((12,5,12,10),AGED); save('foot',im)
    im,d = grain('pad','#912626')
    for x in (0,4,8,12): d.line([(x,1),(x+2,8),(x+4,1)],'#f59a49')
    d.line((0,14,15,14),GOLD);save('pad',im)
    im,d = grain('crown','#bb5d2c')
    d.line((2,9,13,9),INK,width=2);d.rectangle((6,7,9,11),INK)
    d.line((2,11,5,11),BRASS);d.line((10,11,13,11),BRASS);save('crown',im)


def geometry(name, active=False, stage=0, table=False):
    parts = []
    def add(a,b,tex,face=None,side=None,top=None):
        p = part(list(a),list(b),tex,face)
        if side:
            for f in ('north','south','east','west'):p['faces'][f]['texture'] = '#'+side
        if top:p['faces']['up']['texture'] = '#'+top
        if table:
            for k in ('from','to'):p[k][1] -= 2
        parts.append(p)
    if name == BLIND:
        add((0,15,7),(16,16,9),'aged')
        if active:
            add((0,12,6.25),(16,15,9.75),'straw','roll')
            for x in (1,14):add((x,12,6),(x+.75,15,10),'jade')
        else:
            add((0,1,7.6),(16,14,8.4),'straw','blind')
            add((0,14,6.5),(16,15,9.5),'straw','roll')
            add((0,0,7),(16,1,9),'aged')
            for x in (1,14.25):add((x,0,6.85),(x+.75,1.4,9.15),'jade')
    elif name == BELL:
        add((6,15,7),(10,16,9),'aged')
        for x in (6,9):add((x,13,7),(x+1,15,9),'edge')
        add((5,12,5),(11,13,11),'brass')
        add((4,11,4),(12,12,12),'edge')
        add((3.5,5,3.5),(12.5,11,12.5),'brass',side='bell')
        add((3,3.5,3),(13,5,13),'jade',side='meander')
        add((2,2.5,2),(14,3.5,14),'edge')
        add((3,2.25,3),(13,2.5,13),'black')
        x = 9.5 if active else 8
        add((x-.5,1.25,7.5),(x+.5,2.25,8.5),'cord')
        add((x-1, .25,7),(x+1,1.25,9),'brass')
    elif name == CHIME:
        add((7.5,12,7.5),(8.5,16,8.5),'cord')
        add((6.5,11.5,6.5),(9.5,13,9.5),'edge')
        add((5.5,9,5.5),(10.5,11.5,10.5),'jade',side='cloud')
        add((4.5,8,4.5),(11.5,9,11.5),'edge')
        add((5.25,7.75,5.25),(10.75,8,10.75),'black')
        x = 9 if active else 8
        add((x-.25,4.75,7.75),(x+.25,7.75,8.25),'red')
        add((x-.75,6.2,7.25),(x+.75,7.45,8.75),'brass')
        add((x-1.25,.5,7.75),(x+1.25,5.25,8.25),'red','slip')
    elif name == FISH:
        add((2.5,0,2.5),(13.5,1.75,13.5),'red',side='pad')
        add((4,1.75,4),(12,2.5,12),'aged')
        add((3,2.5,3),(13,6.5,13),'teak','carving')
        add((4,6.5,4),(12,7.75,12),'teak',top='crown')
        add((2,3.5,5),(3,6,11),'brass');add((13,3.5,5),(14,6,11),'brass')
        y = 8.5 if active else 7.75
        add((3,y+.5,6),(12,y+1.25,6.75),'straw')
        add((9,y,5.5),(11,y+1.75,7.25),'aged')
    elif name == CENSER:
        for x,z in ((4,4),(10,4),(7,10)):add((x,0,z),(x+2,2,z+2),'aged',side='foot')
        add((4,2,4),(12,3,12),'brass')
        add((3.5,3,3.5),(12.5,5.75,12.5),'jade',side='cloud')
        add((3,5.75,3),(13,6.5,13),'edge')
        add((4,6.5,4),(12,6.625,12),'ash' if stage==3 else 'soot')
        for x in (1.75,12.5): add((x,4,6.5),(x+1.75,5.75,9.5),'brass')
        if stage in (1,2):
            add((7.65,6.625,7.65),(8.35,9,8.35),'red')
            add((7.65,9,7.65),(8.35,14.5,8.35),'straw')
            add((7.6,14.5,7.6),(8.4,15,8.4),'ember' if stage==2 else 'aged')
    return parts


def models():
    # The underside of a timber beam is 4 px above the block boundary (3 px on carved beams).
    write(A/'models/block/garden_hook.json', dict(parent=V+'block/block',
        textures=dict(particle=B+'garden_brass', bronze=B+'garden_brass', edge=B+'garden_edge'),
        elements=[part([7,16,7],[9,16.75,9],'edge'), part([7.5,16.75,7.5],[8.5,20,8.5],'bronze')]))
    for name in TITLES:
        variants = {}
        for table in ([False,True] if name in (FISH,CENSER) else [False]):
            for index in range(4 if name==CENSER else 2):
                attrs = [f'on_table={str(table).lower()}'] if name in (FISH,CENSER) else []
                suffix = '_table' if table else ''
                if name == CENSER:
                    attrs.append(f'stage={index}')
                    suffix += ('','_ready','_lit','_ash')[index]
                else:
                    attrs.append(('open=' if name==BLIND else 'ringing=')+str(bool(index)).lower())
                    if index: suffix += '_rolled' if name==BLIND else '_struck'
                parts = geometry(name, bool(index), index, table)
                keys = sorted({f['texture'][1:] for p in parts for f in p['faces'].values()})
                tex = {k:B+'garden_'+k for k in keys}
                tex['particle'] = B+'garden_'+{BLIND:'straw', BELL:'brass', FISH:'teak', CHIME:'jade', CENSER:'jade'}[name]
                write(A/f'models/block/{name}{suffix}.json',dict(parent=V+'block/block', textures=tex, elements=parts))
                for i,facing in enumerate(('north','east','south','west')):
                    variants[','.join(['facing='+facing,*attrs])] = dict(model=B+name+suffix, y=90*i)
        if name in (BLIND, BELL, CHIME):
            layers = [dict(when=dict(pair.split('=') for pair in key.split(',')), apply=model)
                      for key,model in variants.items()]
            layers.append(dict(when=dict(on_beam='true'), apply=dict(model=B+'garden_hook')))
            write(A/f'blockstates/{name}.json',dict(multipart=layers))
        else:
            write(A/f'blockstates/{name}.json',dict(variants=variants))
        tilt,angle,dy,scale = {BLIND:(12,203,0,.83), BELL:(18,208,0,.80), CHIME:(14,204,0,.94),
                               FISH:(27,203,2.4,.86), CENSER:(26,207,3.2,.88)}[name]
        gui=dict(rotation=[tilt,angle,0], translation=[0,dy,0], scale=[scale]*3)
        write(A/f'models/item/{name}.json',dict(parent=B+name, display=dict(gui=gui)))


def sounds():
    # Single impacts with independently damped modes. Each effect is made from scratch.
    events=read(A/'sounds.json')
    modes = {
        BELL: (3.85, [(174,.54,1.78),(176,.18,1.33),(371,.23,1.21),(527,.28,.75),(843,.19,.62),
                      (1228,.15,.34),(1713,.11,.23),(2419,.08,.14)], .19, .021),
        FISH: (.38, [(417,.24,.048),(792,.62,.076),(1121,.28,.053),(1793,.21,.037),(2449,.13,.023)], .47, .009),
        CHIME: (1.65, [(1059,.36,.56),(1064,.14,.48),(1823,.19,.31),(2456,.13,.23),(3362,.06,.13)], .085, .012)}
    for key,(length,partials,noise,contact) in modes.items():
        events[key] = dict(subtitle='subtitles.chinese_folklore.'+key, sounds=[M+key])
        path=A/f'sounds/{key}.ogg'
        if path.exists():continue
        rng=random.Random(key)
        pcm=bytearray()
        for i in range(round(length*32000)):
            t=i/32000
            strike=sum(a*math.sin(math.tau*f*t)*math.exp(-t/d) for f,a,d in partials)
            strike += rng.uniform(-noise,noise)*math.exp(-t/contact)
            envelope=min(1,t/(.0007 if key==FISH else .003))*min(1,(length-t)/(.045 if key==FISH else .3))
            pcm.extend(struct.pack('<h',round(26200*envelope*math.tanh(strike))))
        save_sound(path,pcm)
    write(A/'sounds.json',events)


def resources():
    write(D/'tags/block/hanging_beams.json', dict(replace=False, values=[
        M+wood+'_'+shape for wood in ('peach','dark_oak','vermilion') for shape in ('beam','carved_beam')]))
    copper, thread = V+'copper_ingot', V+'string'
    recipes = {
        BLIND: (['sss','bbb','bbb'], {'s':thread, 'b':V+'bamboo'}, V+'bamboo', 2),
        BELL: (['cgc','c c','c c'], {'c':copper,'g':V+'gold_nugget'}, copper, 1),
        FISH: ([' s ','ppp',' p '], {'s':V+'stick','p':'#'+V+'planks'}, V+'stick', 1),
        CHIME: (['csc',' s ',' p '], {'c':copper,'s':thread,'p':V+'paper'}, thread, 1),
        CENSER: ([' c ','cmc',' c '], {'c':copper,'m':V+'mossy_cobblestone'}, copper, 1)}
    for name,(pattern,ingredients,unlock,count) in recipes.items():
        keys={k:(dict(tag=v[1:]) if v.startswith('#') else dict(item=v)) for k,v in ingredients.items()}
        recipe(name,dict(type=V+'crafting_shaped', category='building', pattern=pattern,
                         key=keys, result=dict(id=M+name,count=count)), unlock)
        write(D/f'loot_table/blocks/{name}.json',dict(type=V+'block',pools=[dict(rolls=1,entries=[dict(type=V+'item',name=M+name)])],
              functions=[dict(function=V+'explosion_decay')]))
    tag('block','mineable/pickaxe',[BELL, CHIME, CENSER])
    tag('block','mineable/axe',[FISH, BLIND])
    localize({'block.'+name:label for name,label in TITLES.items()})
    localize({'subtitles.'+name:caption for name,caption in CAPTIONS.items()})
    for locale,i in [('zh_cn',0),('en_us',1)]:
        def text(title,body):return dict(type='patchouli:text', title=title[i], text=body[i])
        def craft(a,b=None):
            page=dict(type='patchouli:crafting',recipe=M+a)
            if b:page['recipe2']=M+b
            return page
        pages=[text(('帘下听风','Under the Eaves'),(
            '把竹帘和风铃挂在梁下。每次可做两幅竹帘。空手右键帘面卷起，再点上方的卷轴放下。相邻的帘子可独立收放，人能从帘下穿过。$(br2)风铃偶尔随风轻响，也可空手或拿木棍轻敲。成排悬挂时会限制响声频率。',
            'Hang blinds and chimes under a beam. Right-click a blind with an empty hand to roll it up or down. You can walk through it.$(br2)Chimes tinkle in the breeze. Tap one by hand or with a stick. Only a few chimes can sound at once.')),
            craft(BLIND,CHIME),text(('钟声与木鱼','Bell and Fish'),(
            '铜钟悬在梁下，木鱼摆在坚实平面上。空手或手持木棍右键敲击。两者都不触发年兽活动，守岁仍要用铜锣。$(br2)想在桌上敲木鱼或点香，潜行右键空方桌、石桌或长案的空半边。普通右键只作陈设。',
            'Hang a bell or set down a wooden fish. Tap by hand or with a stick. Only the gong counts for New Year.$(br2)Sneak and place a fish or censer on an empty table or one free end of a long table. A normal click just puts it on display.')),
            craft(BELL,FISH),text(('案上一炷香','A Stick of Incense'),(
            '香炉可放在坚实平面，也可潜行放到桌上。插入一支香，用打火石或点燃的香引燃。十分钟后空手取灰。未点燃的香可空手取回，燃烧中拆炉会损失这支香。$(br2)桌面香炉只作日常焚香，不提供安神与驱避效果，不能替代仪式用的青铜鼎。',
            'Light one stick with flint and steel or lit incense. With an empty hand, take out an unlit stick or collect ash after ten minutes. Breaking the censer wastes burning incense.$(br2)For rituals and wards, use a bronze ding.')),
            craft(CENSER)]
        write(A/f'patchouli_books/minsu_zhiguai/{locale}/entries/garden_decor.json',dict(name=('檐下与案头','Garden Furnishings')[i],
              category=M+'basics',icon=M+CHIME,sortnum=37,pages=pages))


def generate():
    textures()
    models()
    resources()
    sounds()


if __name__=='__main__':
    generate()
