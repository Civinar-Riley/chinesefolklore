"""A copper candle stand with a removable red candle and a wooden ancestral tablet."""
import random
from PIL import Image, ImageDraw
from mortuary import A, D, M, V, write
from relics import part
from wildlife import localize, recipe, tag

STAND, TABLET = 'candle_stand', 'memorial_tablet'
B = M+'block/'
LABELS = {STAND: ('烛台', 'Candle Stand'), TABLET: ('普通牌位', 'Memorial Tablet')}


def textures():
    folder = A / 'textures/block'
    folder.mkdir(parents=True, exist_ok=True)
    gold, high, red = '#e9ad54', '#ffe2a0', '#a33324'

    def grain(key, rgb, size=(16,16), wood=False):
        im = Image.new('RGB', size, rgb)
        rng = random.Random(key)
        r, g, b = im.getpixel((0,0))
        for x in range(im.width):
            band = rng.randint(-8,8) if wood else (x//3 % 3)*3-3
            for y in range(im.height):
                d = band + rng.randint(-5,5)
                im.putpixel((x,y), (r+d,g+d,b+d))
        return im, ImageDraw.Draw(im)

    def save(key, image):
        image.save(folder/f'ritual_{key}.png')

    for key, color in [('bronze','#a86531'), ('brass','#dd9949'), ('brown','#6b3023'),
                       ('lacquer','#461d20'), ('jade','#2c655b'), ('wick','#30181b'), ('coal','#ff7837')]:
        im, d = grain(key, color, wood=key in ('brown','lacquer'))
        if key in ('bronze','brass','jade'):
            d.line((0,0,15,0), high if key=='brass' else '#ffca72' if key=='bronze' else '#78a77f')
            d.line((0,15,15,15),'#874a26' if key=='brass' else '#623923' if key=='bronze' else '#183e40')
        if key=='coal': d.rectangle((0,0,15,7),'#fff6a3')
        save(key,im)

    # Repeated lotus petals on the cup, with an engraved bead border below.
    im,d = grain('petals','#264b49',(64,16))
    for x in range(0,64,16):
        d.polygon([(x,2),(x+7,6),(x+15,2),(x+12,12),(x+7,15),(x+3,12)],'#789770')
        d.polygon([(x+7,1),(x+13,8),(x+7,14),(x+2,8)],'#d88d38',outline=high)
        d.polygon([(x+7,4),(x+10,8),(x+7,11),(x+5,8)],'#9c4a22')
    save('petals',im)
    im,d = grain('rim','#773c28',(64,16))
    for x in range(0,64,8):
        d.rectangle((x+2,6,x+5,9),gold);d.rectangle((x+2,6,x+3,7),high)
    for y in (1,13): d.line((0,y,63,y),gold,width=2)
    save('rim',im)
    im,d = grain('wax','#c62b24',(16,32))
    for x in (0,1,13,14,15):d.line((x,0,x,31),'#9f1e21')
    for x,n in [(2,7),(5,3),(11,12),(14,4)]:
        d.line((x,0,x,n),'#f55634',width=2);d.point((x,n),'#ff9b65')
    d.line((0,0,15,0),'#ffb879',width=2)
    for y in (22,28):d.line((0,y,15,y),gold)
    d.line((3,24,6,26,9,24,12,26),high,width=2)
    save('wax',im)
    im,d = grain('melt','#eb5a32')
    d.ellipse((1,1,14,14),fill='#ff9552',outline='#ffb879');d.ellipse((4,4,11,11),fill='#a12822')
    save('melt',im)

    # Pixel lettering for 先祖, drawn on the front only. The event tablet has its own inscription.
    im,d = grain('ancestral','#2a171a',(32,64),True)
    d.rectangle((0,0,31,63),outline=gold)
    d.rectangle((2,2,29,61),outline='#975638')
    for x in (2,25):
        for y in (2,57):d.rectangle((x,y,x+4,y+4),outline=gold)
    def stroke(*coords): d.line(coords,high,width=2)
    stroke(11,9,10,13,7,17);stroke(10,13,23,13);stroke(16,8,16,20);stroke(6,20,25,20)
    stroke(13,20,12,26,7,30);stroke(19,20,19,28,21,29,25,29,25,25)
    stroke(8,34,11,37);stroke(6,39,13,39,10,44,5,48);stroke(10,44,10,55);stroke(11,44,14,47)
    stroke(16,54,16,36,24,36,24,54);stroke(16,42,24,42);stroke(16,48,24,48);stroke(13,54,27,54)
    d.rectangle((13,57,19,61),fill=red);d.line((15,58,17,58,17,60),gold)
    save('ancestral',im)
    im,d = grain('scroll','#662222',(64,16),True)
    for x in (0,32):
        d.line((x,9,x+6,9,x+6,5,x+13,5,x+13,10,x+10,10),gold,width=2)
        d.line((x+31,9,x+25,9,x+25,5,x+18,5,x+18,10,x+21,10),gold,width=2)
    for y in (1,14):d.line((0,y,63,y),'#ae6231')
    save('scroll',im)


def geometry(name, stage, table):
    elements = []
    def add(bounds, tex, side=None, top=None, front=None):
        elem = part(list(bounds[:3]),list(bounds[3:]),tex)
        if table:
            for key in ('from','to'):elem[key][1] -= 2
        if side:
            for face in ('north','south','west','east'):elem['faces'][face]['texture'] = '#'+side
        if top:elem['faces']['up']['texture'] = '#'+top
        if front:elem['faces']['north']['texture'] = '#'+front
        elements.append(elem)
    if name == STAND:
        add((3,0,3,13,.75,13),'bronze')
        add((3.5,.75,3.5,12.5,1.75,12.5),'brass',side='rim')
        add((4.75,1.75,4.75,11.25,2.5,11.25),'jade')
        add((6.5,2.5,6.5,9.5,5.75,9.5),'bronze')
        add((5.75,3.5,5.75,10.25,4.25,10.25),'brass')
        add((5.25,5.75,5.25,10.75,6.5,10.75),'brass')
        add((4,6.5,4,12,8,12),'jade',side='petals')
        add((3,8,3,13,8.5,13),'brass')
        add((5.75,8.5,5.75,10.25,9,10.25),'bronze',top='wick')
        if stage:
            add((6.5,9,6.5,9.5,14,9.5),'wax',top='melt')
            add((7.7,14,7.7,8.3,15,8.3),'coal' if stage==2 else 'wick')
    else:
        add((2,0,4,14,1,12),'lacquer')
        add((2.5,1,4.5,13.5,2.5,11.5),'brown',side='scroll')
        add((3,2.5,5,13,3,11),'brass')
        add((4,3,6,12,13.75,10),'brown')
        add((4.75,3.5,5.875,11.25,13.5,6),'lacquer',front='ancestral')
        add((3.75,13.75,5.75,12.25,14.25,10.25),'brass')
        add((4.5,14.25,6,11.5,15,10),'lacquer')
        add((5.5,15,6.5,10.5,16,9.5),'brown')
        for x in (4,11.5):add((x,3,5.75,x+.5,13.75,6),'lacquer')
    return elements


def models():
    for name in LABELS:
        variants = {}
        for table in (False,True):
            for stage in range(3 if name==STAND else 1):
                key = name+('_table' if table else '')+('','_ready','_lit')[stage]
                parts = geometry(name,stage,table)
                tex = {f['texture'][1:] for e in parts for f in e['faces'].values()}
                textures = {v:B+'ritual_'+v for v in sorted(tex)}
                textures['particle'] = textures['bronze' if name==STAND else 'brown']
                write(A/f'models/block/{key}.json',dict(parent=V+'block/block', textures=textures, elements=parts))
                for i,face in enumerate(('north','east','south','west')):
                    state = f'facing={face},on_table={str(table).lower()}'
                    if name == STAND:state+=f',stage={stage}'
                    variants[state] = dict(model=B+key, y=i*90)
        write(A/f'blockstates/{name}.json',dict(variants=variants))
        tilt, yaw, dy, scale = (25,207,2.5,.97) if name==STAND else (14,198,0,.86)
        gui = dict(rotation=[tilt,yaw,0],translation=[0,dy,0],scale=[scale]*3)
        write(A/f'models/item/{name}.json',dict(parent=B+name,display=dict(gui=gui)))


def resources():
    for name, pattern, keys, count, unlock in [
            (STAND, ['i','b','i'], {'i':dict(item=V+'copper_ingot'),'b':dict(item=V+'copper_block')},2,'copper_ingot'),
            (TABLET, [' d ','ppp'], {'d':dict(item=V+'black_dye'),'p':dict(tag=V+'planks')},1,'black_dye')]:
        recipe(name,dict(type=V+'crafting_shaped',category='building',pattern=pattern,key=keys,
                         result=dict(id=M+name,count=count)),V+unlock)
        write(D/f'loot_table/blocks/{name}.json',dict(type=V+'block',pools=[dict(rolls=1,entries=[dict(type=V+'item',name=M+name)])],
                                                       functions=[dict(function=V+'explosion_decay')]))
    tag('block','mineable/pickaxe',[STAND]);tag('block','mineable/axe',[TABLET])
    localize({'block.'+k:v for k,v in LABELS.items()})
    for i,loc in enumerate(('zh_cn','en_us')):
        def text(titles, body):return dict(type='patchouli:text',title=titles[i],text=body[i])
        def craft(a,b):return dict(type='patchouli:crafting',recipe=M+a,recipe2=M+b)
        pages = [text(('一台一烛','A Single Candle'),(
            '一个铜块上下各放一枚铜锭，可做一对烛台。每台插一支用红绳缠好的红烛，用打火石或火焰弹点亮。空手右键熄灭，再点一次取回。$(br2)两支点燃的红烛可用于驱除、超度或中元祭祀。放在地上的红烛也算。',
            'Fit one ritual candle per stand. Light it with flint and steel or a fire charge. Use an empty hand to snuff it, then take it back.$(br2)Two lit candles count for rites and Zhongyuan, on stands or on the ground.')),
            craft(STAND,'ritual_candle'),text(('案前追思','In Remembrance'),(
            '普通牌位刻有「先祖」二字，可用黑色染料和木板制作。「魂归故里」牌位只在中元祭祀成功后获得。$(br2)烛台和普通牌位可放在坚实平面上。要安放到方桌、石桌或长案上，先清空那一侧，再潜行右键桌面。供桌请留给仪式。',
            'Craft an ancestral tablet with planks and black dye. The Zhongyuan tablet is a festival reward.$(br2)Set these pieces on solid ground or sneak to place them on an empty table or one free end of a long table. Keep altars clear.')),
            craft(TABLET,'offering_plate')]
        write(A/f'patchouli_books/minsu_zhiguai/{loc}/entries/candle_stand.json',dict(
            name=('烛台与牌位','Candles and Tablets')[i],category=M+'basics',icon=M+STAND,sortnum=38,pages=pages))


def generate():
    textures()
    models()
    resources()


if __name__=='__main__':
    generate()
