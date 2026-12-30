"""Courtyard stonework: one pair of guardian lions, a lamp and two usable furnishings."""
from random import Random
from PIL import Image, ImageDraw
from mortuary import A, D, M, V, write
from relics import part
from wildlife import tag, localize, recipe

B = M+'block/'
NAMES = {
    'stone_lion_left': ('左石狮·戏球','Left Guardian Lion (Ball)'),
    'stone_lion_right': ('右石狮·护幼','Right Guardian Lion (Cub)'),
    'stone_lantern': ('石灯笼','Stone Lantern'),
    'stone_table': ('石桌','Stone Table'),
    'stone_stool': ('石凳','Stone Stool'),
}
DARK, SHADOW, MID, LIGHT, EDGE = '#242f38', '#394952', '#64757b', '#a2afb0', '#c3ceca'
RED, DEEP, GOLD = '#b23e2f', '#692e29', '#e6ad52'


def textures():
    def save(name, im):
        im.save(A/f'textures/block/court_{name}.png')

    def stone(base, seed):
        im=Image.new('RGB',(16,16),base)
        rng=Random(seed)
        for y in range(16):
            for x in range(16):
                n=rng.randrange(-8,9)+(4 if (x//3+y//2)%3==0 else -2)
                im.putpixel((x,y),tuple(v+n for v in base))
        return im,ImageDraw.Draw(im)

    for key,base in [('cut',(124,140,145)),('deep',(74,90,99)),('pale',(165,177,175))]:
        im,d=stone(base,key);save(key,im)
    im,d=stone((95,110,118),'scroll')
    d.line((0,0,15,0),LIGHT);d.line((0,15,15,15),SHADOW)
    for x in (0,8):
        d.line([(x,11),(x,3),(x+6,3),(x+6,11),(x+3,11),(x+3,7),(x+4,7)],SHADOW,width=2)
        d.line([(x+1,11),(x+1,4),(x+5,4),(x+5,10)],LIGHT)
    save('scroll',im)
    im,d=stone((125,137,142),'table')
    d.rectangle((0,0,15,15),outline=LIGHT);d.rectangle((1,1,14,14),outline=SHADOW)
    for x in (2,11):
        for y in (2,11):d.rectangle((x,y,x+2,y+2),outline=LIGHT);d.point((x+1,y+1),SHADOW)
    d.line([(8,4),(11,7),(8,10),(7,10),(4,7),(7,4),(8,4)],MID)
    d.rectangle((7,7,8,8),fill=LIGHT);save('inlay',im)
    im,d=stone((95,108,117),'mane')
    for x in (0,8):
        for y in (0,8):
            d.line([(x+3,y+7),(x+1,y+5),(x+1,y+2),(x+3,y),(x+6,y),(x+7,y+2),(x+7,y+5),(x+4,y+5),(x+4,y+3)],SHADOW,width=2)
            d.line([(x+2,y+5),(x+2,y+2),(x+5,y+2),(x+5,y+3)],LIGHT)
    save('mane',im)
    im,d=stone((145,157,158),'face')
    d.rectangle((0,0,15,1),fill=MID)
    for x in (1,9):
        d.rectangle((x,6,x+5,10),fill=SHADOW)
        d.rectangle((x+1,6,x+4,9),fill=EDGE)
        pupil=x+(3 if x==1 else 1)
        d.rectangle((pupil-1,7,pupil+1,9),fill=DARK);d.point((pupil,7),'#f3eede')
        d.line([(x,4),(x+1,3),(x+4,3),(x+5,5)],DARK,width=2)
        d.line([(x,3),(x+1,2),(x+4,2),(x+5,4)],LIGHT)
    d.rectangle((6,9,9,13),fill=LIGHT);d.line((0,13,15,13),SHADOW);save('face',im)
    im,d=stone((166,176,171),'muzzle')
    d.rectangle((4,0,11,5),fill=SHADOW);d.rectangle((5,1,10,2),fill=MID)
    for x in (4,9):d.rectangle((x,4,x+2,6),fill=DARK)
    d.line([(1,7),(3,10),(12,10),(14,7)],DARK,width=3)
    d.rectangle((5,10,10,12),fill=DEEP)
    for x in (3,11):d.rectangle((x,8,x+1,11),fill='#e1dfc8')
    save('muzzle',im)
    im,d=stone((151,45,39),'collar');d.line((0,1,15,1),GOLD);d.line((0,14,15,14),DEEP)
    d.polygon([(7,0),(10,6),(8,14),(7,14),(5,6)],GOLD);d.rectangle((7,6,8,9),fill=DEEP);save('collar',im)
    im,d=stone((100,116,124),'ball')
    d.rectangle((1,1,14,14),outline=LIGHT,width=2)
    d.polygon([(8,1),(14,8),(8,14),(1,8)],SHADOW,outline=EDGE)
    d.rectangle((6,6,9,9),fill=LIGHT);save('ball',im)
    im,d=stone((156,169,171),'cub')
    d.rectangle((0,0,15,2),fill=MID);d.rectangle((5,8,10,13),fill=EDGE)
    for x in (2,10):
        d.rectangle((x,4,x+3,7),fill=DARK);d.point((x+1,5),EDGE)
    d.rectangle((6,9,9,10),fill=DARK);d.line((5,12,10,12),SHADOW);save('cub',im)
    im=Image.new('RGB',(16,16),'#f09a39');d=ImageDraw.Draw(im)
    d.rectangle((1,1,14,14),fill='#ffd66c');d.rectangle((3,3,12,12),fill='#fff0a4')
    d.rectangle((0,0,15,15),outline=SHADOW,width=2)
    for i in (4,11):
        d.line((i,1,i,14),MID);d.line((1,i,14,i),MID)
    d.rectangle((6,6,9,9),fill='#fffbd3');save('light',im)


def geometry(name):
    parts=[]
    def add(a,b,tex='cut',front=None,top=None,side=None):
        piece=part(list(a),list(b),tex)
        if side:
            for f in ('north','south','east','west'):piece['faces'][f]['texture']='#'+side
        if front:piece['faces']['north']['texture']='#'+front
        if top:piece['faces']['up']['texture']='#'+top
        parts.append(piece)
    if name.startswith('stone_lion'):
        left=name.endswith('_left')
        add((1,0,1),(15,1,15),'deep');add((2,1,2),(14,2.5,14),side='scroll');add((1,2.5,1),(15,3.25,15),'pale')
        add((3,3.25,7),(13,7.5,14),'cut');add((4,6,5),(12,11,11.7),'cut')
        add((2.9,8,4.3),(13.1,9.5,11),'collar');add((2,9.5,4),(14,15,12),'mane')
        for x in (1.7,11.3):add((x,13,4.5),(x+3,16,8.3),'deep',front='mane')
        add((3.5,9.35,2.5),(12.5,15.5,8),'cut',front='face')
        add((5,9,1),(11,11.7,3),'pale',front='muzzle')
        for cheek in (1.6,11.4):add((cheek,9,3),(cheek+3,13,6.5),'mane')
        add((5,14.8,3.8),(11,16,8.5),'mane')
        add((6,11,0.7),(10,12.1,2.6),'deep')
        add((6,7.3,3.7),(10,9,5),'collar')
        # The raised forefoot rests on the embroidered ball or the little cub.
        x,f=(3,9.5) if left else (9,3.5)
        add((f,4.5,3.5),(f+3,8.4,7),'cut');add((f-.5,3.25,2),(f+3.5,4.7,5),'pale')
        add((x,6.6,2.6),(x+3.5,8.4,7),'pale');add((x-.3,3.25,1.7),(x+3.8,6.6,5.8),'ball' if left else 'cut',front='ball' if left else 'cub')
        if not left:
            for off in (-.35,2.7):add((x+off,6,1.9),(x+off+1.2,7.1,3),'deep')
    elif name=='stone_lantern':
        add((2,0,2),(14,1,14),'deep');add((3,1,3),(13,2,13),'pale')
        add((6,2,6),(10,5,10),'cut');add((3,5,3),(13,6,13),'cut',side='scroll')
        add((4,6,4),(12,11,12),'deep',side='light')
        for x in (3.5,11):
            for z in (3.5,11):add((x,5.95,z),(x+1.5,11.05,z+1.5),'deep')
        add((1,11,1),(15,12,15),'deep');add((3,12,3),(13,13,13))
        add((5,13,5),(11,14,11),'pale');add((6.5,14,6.5),(9.5,16,9.5),'deep')
    elif name=='stone_table':
        add((0,12,0),(16,14,16),'cut',top='inlay');add((1,10.5,1),(15,12,15),'deep',side='scroll')
        add((3.5,9,3.5),(12.5,10.5,12.5),'pale');add((5,2.5,5),(11,9,11),'cut')
        add((4,1.5,4),(12,3,12),'deep');add((2,0,2),(14,1.5,14),'cut')
    else:
        add((2,0,2),(14,1,14),'deep');add((3,1,3),(13,2,13),'pale')
        add((3.5,2,3.5),(12.5,6,12.5),'cut',side='scroll')
        add((3,6,3),(13,6.5,13),'deep');add((2,6.5,2),(14,8,14),'cut',top='inlay')
    return parts


def models():
    for name in NAMES:
        pieces=geometry(name)
        used={f['texture'][1:] for p in pieces for f in p['faces'].values()}
        textures={key:B+'court_'+key for key in sorted(used)}
        textures['particle']=B+'court_cut'
        write(A/f'models/block/{name}.json',dict(parent=V+'block/block',textures=textures,elements=pieces))
        variants={}
        for i,facing in enumerate(('north','east','south','west')):
            variants['facing='+facing]=dict(model=B+name,y=90*i)
        write(A/f'blockstates/{name}.json',dict(variants=variants))
        scale=.67 if name=='stone_table' else .77
        gui=dict(rotation=[28,213,0],translation=[0,2.5 if name=='stone_stool' else 0,0],scale=[scale]*3)
        write(A/f'models/item/{name}.json',dict(parent=B+name,display=dict(gui=gui)))
    # Use both actual sculptures for the kit's inventory icon.
    pair=[]
    for index,name in enumerate(('stone_lion_left','stone_lion_right')):
        for p in geometry(name):
            for key in ('from','to'):
                x,y,z=p[key];p[key]=[x*.55+index*8-.4,y*.55+3.6,z*.55+3.6]
            pair.append(p)
    used=sorted({f['texture'][1:] for p in pair for f in p['faces'].values()})
    textures={k:B+'court_'+k for k in used};textures['particle']=B+'court_cut'
    write(A/'models/item/stone_lion_set.json',dict(parent=V+'block/block',textures=textures,elements=pair,
          display=dict(gui=dict(rotation=[15,190,0],scale=[.95]*3))))


def resources():
    for name in NAMES:
        write(D/f'loot_table/blocks/{name}.json',dict(type=V+'block',pools=[dict(rolls=1,entries=[dict(type=V+'item',name=M+name)])],
                                                          functions=[dict(function=V+'explosion_decay')]))
    tag('block','mineable/pickaxe',NAMES)
    stone=M+'bluestone'
    for name,pattern,key,n in [
        ('stone_table',['sss',' s '],{'s':stone},1),
        ('stone_stool',['s','s'],{'s':stone},2),
        ('stone_lantern',[' s ','sts',' s '],{'s':stone,'t':V+'torch'},1),
        ('stone_lion_set',['sss','s s','sss'],{'s':V+'stone_bricks'},1)]:
        recipe(name,dict(type=V+'crafting_shaped',category='building',pattern=pattern,
                         key={symbol:dict(item=value) for symbol,value in key.items()},result=dict(id=M+name,count=n)),key['s'])
    labels={'block.'+k:v for k,v in NAMES.items()}
    labels['item.stone_lion_set']=('石狮子套件','Guardian Lion Pair')
    labels['courtyard.kit_contents']=('右键拆出左、右石狮各一尊','Use to unpack one lion with a ball and one with a cub.')
    labels['courtyard.kit_full']=('背包装不下两尊石狮，套件保持完整','Make room for both lions. The pair is still packed.')
    localize(labels)
    for locale,i in [('zh_cn',0),('en_us',1)]:
        pages=[dict(type='patchouli:text',title=['石狮守门','Guardian Lions'][i],text=[
            '用八块石砖围成一圈，合成一套石狮子。手持套件对空右键，一次拆出戏球的左石狮和护幼的右石狮各一尊。背包装不下整对时，套件会完整保留。$(br2)面向院门，在两旁的坚实地面各放一尊。两尊石狮可分别移动，拆下时各自回收。$(br2)用四块青石板围住一支火把，做成常亮的石灯笼。春节布置还需点亮红灯笼。',
            'Use the kit in air to unpack two lions, one with a ball and one with a cub. Make room for both first.$(br2)Place each on solid ground. Move them separately.$(br2)Stone lanterns glow all night. Use red lanterns for the Spring Festival.'][i]),
          dict(type='patchouli:crafting',recipe=M+'stone_lion_set',recipe2=M+'stone_lantern'),
          dict(type='patchouli:text',title=['庭中小坐','In the Courtyard'][i],text=[
            '三块青石板排成桌面，下方正中再放一块做桌脚。摆成两行两列会得到磨制青石板。两块青石板上下叠放，做成一对石凳。$(br2)石桌四角各放一件物品。空手右键取回，手持非符箓物品潜行右键旋转。拆桌时，桌面陈设一并返还。$(br2)空手右键石凳坐下，潜行起身。一凳只坐一人。',
            'A T makes a table. A square makes polished bluestone.$(br2)Use each corner to show an item. Take it back empty-handed. Sneak-use a non-talisman to turn it.$(br2)Use a stool empty-handed to sit. Sneak to get up.'][i]),
          dict(type='patchouli:crafting',recipe=M+'stone_table',recipe2=M+'stone_stool')]
        write(A/f'patchouli_books/minsu_zhiguai/{locale}/entries/courtyard.json',dict(name=['庭院石作','Courtyard Stonework'][i],
              category=M+'basics',icon=M+'stone_lion_left',sortnum=35,pages=pages))


def generate():
    textures();models();resources()


if __name__=='__main__':generate()
