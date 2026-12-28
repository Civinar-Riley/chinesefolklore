"""Peach and coin blades, bagua mirrors and altar supplies. See the project's three-view sheets."""
from PIL import Image, ImageDraw, ImageOps
import math
import random
import struct
from mortuary import A,D,M,V,read,write
from king import save_sound

T=A/'textures'
INK='#2d1820'; WOOD='#8b4521'; DARK='#55251a'; LIGHT='#d68a41'; GOLD='#e9ac4a'; HIGH='#ffe096'
RED='#ae2420'; CORD='#74121d'; HOT='#ed4531'; RUST='#563431'; PATINA='#608577'


def grain(im,seed=87,weight=8):
    rng=random.Random(seed)
    for x in range(im.width):
        for y in range(im.height):
            r,g,b,a=im.getpixel((x,y)); n=rng.randint(-weight,weight)
            if a:im.putpixel((x,y),(r+n,g+n,b+n,a))
    return im


def tile(name,im):
    im=im.convert('RGBA'); im.save(T/f'item/{name}.png');return M+'item/'+name


def coin(level):
    im=Image.new('RGBA',(16,16)); p=ImageDraw.Draw(im)
    colors=[INK,'#8b7450','#48372e','#695437','#887351'] if not level else [INK,HIGH,'#79462c',GOLD,'#c58539']
    for r,c in enumerate(colors):p.rounded_rectangle((r,r,15-r,15-r),radius=max(1,7-r),fill=c)
    p.line((3,3,5,2),HIGH if level else '#bfa974');p.line((1,6,1,9),GOLD if level else PATINA)
    p.rectangle((5,5,10,10),outline=colors[2]);p.rectangle((6,6,9,9),INK);p.rectangle((7,7,8,8),(0,0,0,0))
    p.line((11,12,13,9),PATINA);p.line((10,13,11,13),PATINA)
    for y in [6,8]:p.line((2,y,4,y),colors[2]);p.line((11,y,13,y),colors[2])
    return grain(im)


def mirror(level,back=False):
    im=Image.new('RGBA',(64,64)); p=ImageDraw.Draw(im)
    def octagon(r,c):
        e=round(.4142*r)
        p.polygon([(32+x,32+y) for x,y in [(-e,-r),(e,-r),(r,-e),(r,e),(e,r),(-e,r),(-r,e),(-r,-e)]],c)
    for r,c in [(31,INK),(30,LIGHT),(29,DARK),(28,WOOD),(26,GOLD if level else LIGHT),(25,INK),(24,'#552c1b')]:octagon(r,c)
    for i in range(8):
        a=math.pi/4*i+math.pi/8; x=round(32+30*math.cos(a));y=round(32+30*math.sin(a))
        p.rectangle((x-1,y-1,x+1,y+1),RUST);p.rectangle((x-1,y-1,x,y),HIGH if level else GOLD)
        # Eight different trigrams. Each line is either solid or split into two strokes.
        a=math.pi/4*i; dx=math.cos(a);dy=math.sin(a)
        for line in range(3):
            radius=17+3*line
            for start,end in ([(-5,-2),(2,5)] if [0,1,5,4,7,6,2,3][i]&(1<<line) else [(-5,5)]):
                pts=[(round(32+radius*dy+x*dx),round(32-radius*dx+x*dy)) for x in [start,end]]
                p.line(pts,RED if back else HIGH if level else '#c48742',2)
    for r,c in [(15,INK),(14,LIGHT),(13,DARK),(12,'#f1dbac' if level else '#bb8050')]: p.ellipse((32-r,32-r,32+r,32+r),c)
    if back:
        p.ellipse((20,20,44,44),'#ece1c6');p.pieslice((20,20,44,44),-90,90,INK)
        p.ellipse((26,20,38,32),'#ece1c6');p.ellipse((26,32,38,44),INK)
        p.ellipse((30,24,34,28),INK);p.ellipse((30,36,34,40),'#ece1c6')
    else:
        for x in range(19,46):
            for y in range(19,46):
                if (x-32)**2+(y-32)**2>134:continue
                k=x+y
                palette=['#b58a5f','#ffe9b0','#fffce2','#e5c585','#ffebaf','#d1a764','#bb8149'] if level else ['#77422c','#a5744b','#c59464','#ad784d','#c08e5b','#916042','#784428']
                p.point((x,y),palette[sum(k>s for s in [50,53,57,65,67,75])])
    return grain(im,98,6)


def blade_art(level):
    im=Image.new('RGBA',(16,64),WOOD); p=ImageDraw.Draw(im);rng=random.Random(723)
    for x in range(16):
        p.line((x,0,x,63),[INK,DARK,LIGHT,'#a15329','#914529','#a95829','#9d5323','#c47235','#9f5425','#78371e','#984a22','#874623','#8b421c','#b9622b',DARK,INK][x])
    for _ in range(40):
        x=rng.randrange(3,13);y=rng.randrange(63);p.line((x,y,x,y+rng.randrange(2,11)),'#b76a30' if x<8 else '#77311a')
    rune=HOT if level else '#76251c'; dark=RED if level else DARK
    path=[(10,4),(4,12),(11,20)];p.line(path,dark,2)
    for x,y in path:
        p.ellipse((x-2,y-2,x+2,y+2),CORD);p.rectangle((x-1,y-1,x+1,y+1),rune);p.point((x,y),GOLD if level else WOOD)
    for line in [[(3,26),(12,26)],[(5,30),(10,30)],[(8,25),(8,50),(5,54)],[(4,35),(11,32),(11,41),(4,41),(4,38),(6,38)],[(11,46),(13,51),(11,55)],[(3,47),(3,54),(5,58),(10,58)]]:
        p.line([(x+1,y+1) for x,y in line],dark,2);p.line(line,rune,1)
    if level==2:
        for x in [2,13]:p.line((x,0,x,63),GOLD)
        for y in [3,12,21,29,39,49,60]:p.line((2,y,4,y+1),HIGH);p.line((13,y,11,y+1),HIGH)
    return grain(im)


def textures():
    for name in ['handle','guard','tassel','rim','edge','knot']:
        im=Image.new('RGBA',(16,16),WOOD);d=ImageDraw.Draw(im)
        if name=='handle':
            for x in range(0,16,4):d.line((x,0,x,15),DARK)
            for i in (-8,0,8):
                for a,b in [(4,12),(12,4)]:
                    d.line((0,i+a,15,i+b),CORD,4);d.line((0,i+a-1,15,i+b-1),RED,2)
        elif name=='tassel':
            d.rectangle((0,0,15,15),CORD)
            for x in range(0,16,3):d.line((x,0,x,15),RED,2)
            d.line((4,0,4,13),HOT);d.line((0,2,15,2),INK)
        elif name=='knot':
            im=Image.new('RGBA',(16,16)); d=ImageDraw.Draw(im);d.ellipse((1,0,14,13),DARK);d.ellipse((2,1,13,12),outline=GOLD,width=2)
            d.rectangle((6,11,9,15),RED)
        else:
            for y in range(16):
                colors=['#45352a','#b27e4a','#574034','#95643e'] if name=='rim' else [DARK,'#974626',WOOD,LIGHT]
                d.line((0,y,15,y),colors[(y//3)%4])
            if name=='edge':d.line((2,0,2,15),GOLD); d.line((13,0,13,15),INK)
        tile('relic_'+name,grain(im))
    for i,suffix in enumerate(['','_blessed','_tempered']):
        tile('peach_edge'+suffix,blade_art(i))
        if i==2:continue
        tile('mirror_face'+suffix,mirror(i));tile('mirror_reverse'+suffix,mirror(i,True));tile('coin_disc'+suffix,coin(i))
        im=Image.new('RGBA',(16,16),CORD if not i else RED);p=ImageDraw.Draw(im)
        for y in range(-2,16,4): p.line((0,y+3,15,y),RED if not i else HOT,2)
        tile('coin_cord'+suffix,grain(im))
    im=Image.new('RGBA',(16,16));p=ImageDraw.Draw(im)
    for x,y in [(0,0),(1,3),(1,6)]:
        p.ellipse((x+1,y+1,x+13,y+8),outline=RUST,width=2);p.arc((x+1,y+1,x+13,y+8),18,202,GOLD,2);p.point((x+3,y+7),HIGH)
    tile('gold_thread',im);write(A/'models/item/gold_thread.json',dict(parent=V+'item/generated',textures=dict(layer0=M+'item/gold_thread')))


def icon(name,level,suffix):
    im=Image.new('RGBA',(48,48));p=ImageDraw.Draw(im)
    if name=='bagua_mirror':
        im.alpha_composite(mirror(level).resize((40,40),Image.Resampling.NEAREST),(4,8));p.ellipse((20,0,28,8),outline=GOLD,width=2);p.rectangle((22,6,26,10),RED)
    else:
        p.rectangle((21,30,26,40),WOOD,INK)
        for y in [31,34,37]:p.line((21,y,26,y+2),HOT,2)
        p.rectangle((22,40,25,42),RED);p.rectangle((21,43,26,47),CORD);p.line((23,43,23,47),HOT)
        if name=='peach_sword':
            p.polygon([(19,30),(19,7),(24,0),(28,7),(28,30)],WOOD,INK);p.line((20,7,20,29),GOLD if level==2 else LIGHT)
            p.line([(24,5),(23,9),(25,12),(24,26)],RED if not level else HOT,2)
            p.line((20,17,26,17),HOT if level else DARK);p.line((21,20,26,20),HOT if level else DARK)
            p.polygon([(14,27),(20,29),(28,29),(33,27),(32,31),(27,33),(20,33),(15,31)],LIGHT,INK)
            if level==2:p.rectangle((22,29,26,32),GOLD)
        else:
            c=coin(level).resize((10,10),Image.Resampling.NEAREST)
            for x,y in [(13,24),(25,24)]+[(19,z) for z in range(0,27,5)]: im.alpha_composite(c,(x,y))
            p.line((23,2,23,33),HOT if level else RED,2)
        im=im.rotate(-45,Image.Resampling.NEAREST,expand=True); im=ImageOps.contain(im.crop(im.getbbox()),(32,32),Image.Resampling.NEAREST)
    tile(name+suffix,im if im.width==im.height else ImageOps.pad(im,(32,32),Image.Resampling.NEAREST,color=(0,0,0,0)))


def part(start,end,texture,front=None,back=None,crop=None):
    faces={d:{'texture':'#'+texture,'uv':[0,0,16,16]} for d in ['up','down','north','south','west','east']}
    if front:
        faces['north']={'texture':'#'+front,'uv':crop or [0,0,16,16]}
        faces['south']={'texture':'#'+(back or front),'uv':crop or [0,0,16,16]}
    return {'from':start,'to':end,'faces':faces}


def models():
    for name in ['peach_sword','coin_sword','bagua_mirror']:
        suffixes=['','_blessed']+(['_tempered'] if name=='peach_sword' else [])
        for level,suffix in enumerate(suffixes):
            icon(name,level,suffix)
            textures={key:M+'item/relic_'+key for key in ['handle','edge','guard','tassel','rim','knot']}
            textures['particle']=textures['guard']
            parts=[]
            if name=='bagua_mirror':
                textures.update(face=M+'item/mirror_face'+suffix,back=M+'item/mirror_reverse'+suffix)
                # Horizontal slices give the octagonal rim real, solid sides.
                for a,b,x in [(0,1,3),(1,2,2),(2,3,1),(3,9,0),(9,10,1),(10,11,2),(11,12,3)]:
                    u=16/12
                    parts.append(part([2+x,1+a,7.1],[14-x,1+b,8.9],'rim','face','back',[x*u,16-b*u,16-x*u,16-a*u]))
                parts.append(part([5.75,4.75,6.88],[10.25,9.25,7.11],'rim','face','back',[5,5,11,11]))
                parts.append(part([6.4,12.8,7.56],[9.6,16,8.44],'knot'))
                elements=[]
                for shape in parts:
                    e={**shape}
                    for key in ['from','to']:
                        x,y,z=shape[key];e[key]=[x,y,round(z+7,3)]
                    elements.append(e)
                write(A/f'models/block/wall_mirror{suffix}.json',dict(parent=V+'block/block',render_type=V+'cutout',textures=textures,elements=elements),True)
            else:
                parts=[part([7.05,.4,7.05],[8.95,5.4,8.95],'handle'),part([7.28,-.6,7.28],[8.72,.4,8.72],'tassel'),
                       part([7.42,-4.2,7.45],[8.58,-.6,8.55],'tassel'),part([7,-4.6,7.15],[9,-3.8,8.85],'tassel')]
                if name=='peach_sword':
                    textures['blade']=M+'item/peach_edge'+suffix
                    parts.extend([part([4.4,5.15,6.8],[11.6,6.25,9.2],'guard'),part([6.9,4.9,6.62],[9.1,6.46,9.38],'rim' if level==2 else 'guard')])
                    for x in [4,10.95]:parts.append(part([x,5.6,6.96],[x+1.05,6.73,9.04],'guard'))
                    for low,high,x in [(6.25,19.1,1.47),(19.1,20.1,1.14),(20.1,21.1,.78),(21.1,22,.4)]:
                        offset=(1.47-x)*16/2.94
                        parts.append(part([8-x,low,7.57],[8+x,high,8.43],'edge','blade',None,[offset,(22-high)*16/15.75,16-offset,(22-low)*16/15.75]))
                else:
                    textures.update(disc=M+'item/coin_disc'+suffix,cord=M+'item/coin_cord'+suffix)
                    # Discs overlap, with a staggered depth that keeps adjacent rims separate.
                    for i,(x,y) in enumerate([(6,5.9),(10,5.9)]+[(8,5.9+1.82*k) for k in range(9)]):
                        depth=.77 if i<3 else .36+.13*(i%2)
                        if i==2:depth=.97
                        parts.append(part([x-1.35,round(y-1.35,3),8-depth],[x+1.35,round(y+1.35,3),8+depth],'disc'))
                    parts.append(part([7.84,5.5,7.42],[8.16,21.6,8.58],'cord'))
                    parts.append(part([7.84,5.5,6.96],[8.16,7.2,9.04],'cord'))
                    parts.append(part([7.73,21.25,7.74],[8.27,21.95,8.26],'rim'))
            mirror_item=name=='bagua_mirror'
            def transform(rot,trans,s):return dict(rotation=rot,translation=trans,scale=[s,s,s])
            display=dict(ground=transform([0,0,0],[0,3,0],.48),fixed=transform([0,0,0],[0,0,0],1.05 if mirror_item else .96),
                         head=transform([0,180,0],[0,12,0],.8))
            for hand in ['righthand','lefthand']:
                display['firstperson_'+hand]=transform([0,155,0],[-.35,4.8,-3.25],.58) if mirror_item else transform([0,151,-15],[-.25,6.65,-4.75],.56)
                display['thirdperson_'+hand]=transform([79,0,0],[0,1,0],.64) if mirror_item else transform([0,90,60],[0,2.25,3.65],.86)
            model={'loader':'neoforge:separate_transforms','base':dict(parent=V+'block/block',render_type=V+'cutout',textures=textures,elements=parts,display=display),
                   'perspectives':{'gui':dict(parent=V+'item/generated',textures=dict(layer0=M+'item/'+name+suffix))}}
            if not level:model['overrides']=[{'predicate':{M+'blessed':i},'model':M+'item/'+name+s} for i,s in enumerate(suffixes) if i]
            write(A/f'models/item/{name}{suffix}.json',model,True)
    variants={}
    for i,face in enumerate(['north','east','south','west']):
        for lit in [False,True]:variants[f'facing={face},lit={str(lit).lower()}']=dict(model=M+'block/wall_mirror'+('_blessed' if lit else ''),y=90*i)
    write(A/'blockstates/wall_mirror.json',dict(variants=variants))


def supplies():
    for key,pattern,items in [('peach_sword',[' p ',' p ',' sr'],dict(p=M+'peach_planks',s=V+'stick',r=M+'red_cord')),
                              ('coin_sword',['ccc','ccc',' s '],dict(c=M+'copper_coin',s=V+'stick')),
                              ('bagua_mirror',['cgc','gpg','cgc'],dict(c=V+'copper_ingot',g=V+'glass_pane',p=M+'peach_planks')),
                              ('gold_thread',None,dict(g=V+'gold_nugget',s=V+'string'))]:
        recipe=dict(result=dict(id=M+key,count=1 if pattern else 4),category='equipment' if pattern else 'misc')
        if pattern:recipe.update(type=V+'crafting_shaped',pattern=pattern,key={k:dict(item=v) for k,v in items.items()})
        else:recipe.update(type=V+'crafting_shapeless',ingredients=[dict(item=v) for v in items.values()])
        write(D/f'recipe/{key}.json',recipe)
        source=next(iter(items.values()))
        write(D/f'advancement/recipes/{key}.json',dict(parent=V+'recipes/root',criteria=dict(material=dict(trigger=V+'inventory_changed',conditions=dict(items=[dict(items=source)]))),rewards=dict(recipes=[M+key])))
    path=D.parent/'minecraft/tags/item/swords.json'
    tags=read(path) if path.exists() else dict(replace=False,values=[])
    for blade in [M+'peach_sword',M+'coin_sword']:
        if blade not in tags['values']:tags['values'].append(blade)
    write(path,tags)
    labels={'item.peach_sword':('桃木剑','Peachwood Sword'),'item.coin_sword':('铜钱剑','Coin Sword'),
            'item.bagua_mirror':('八卦镜','Bagua Mirror'),'block.wall_mirror':('悬挂的八卦镜','Hanging Bagua Mirror'),
            'item.gold_thread':('金线','Gold Thread'),'fuzhou.strengthen':('强化桃木剑','Temper Peachwood'),
            'fuzhou.rite0':('法器开光','Bless'),'fuzhou.tool_altar':('摆上供桌，潜行空手打开法坛开光','Place on the altar. Sneak with empty hands to bless it.'),
            'fuzhou.change_tool':('切换法器','Next tool'),'fuzhou.tempered':('已开光 · 金线强化','Blessed · Tempered'),
            'fuzhou.tool_missing':('请将符合条件的法器摆上供桌','Place the required tool on the altar.'),
            'fuzhou.wave_hint':('右键释放追踪剑气 · 十格内','Use to seek a target within 10 blocks.'),
            'fuzhou.peach_hint':('克制僵尸与游魂','Strong against corpses and wandering ghosts.'),
            'fuzhou.mirror_hint':('右键照妖 · 潜行右键墙面悬挂','Use to reveal. Sneak and use on a wall to hang.'),
            'fuzhou.wave_miss':('十格内没有可追踪的目标','No valid target within 10 blocks.'),
            'subtitles.peach_strike':('桃木剑击中僵尸','Peachwood strikes a corpse'),'subtitles.coin_wave':('铜钱剑气破空','Coin blade rings out')}
    pages=[('$(bold)模组原创 · 开光$()$(br2)法器与材料分格摆上供桌。潜行空手右键，选择「法器开光」，用「切换法器」选中目标。五秒后开光完成。桃木剑需朱砂一份、燃香一支。铜钱剑和八卦镜各需朱砂两份、燃香三支，另备镇尸符一张或灵墨一份。',
            '$(bold)Blessing$()$(br2)Place each tool and offering separately on an altar. Sneak empty-handed and use it. Select Bless and cycle tools. Peachwood needs 1 cinnabar and 1 lit stick. Coins and mirrors need 2 cinnabar and 3 sticks, plus a seal or spirit ink, respectively.'),
           ('开光铜钱剑右键可追踪十格内最近的敌对僵尸或已显形的游魂。剑气跳过已封印者、赶尸队伍和正在治疗的僵尸村民。主手铜钱剑、副手八卦镜都开光时，潜行右键空气照妖，普通右键释放剑气。',
            'Use the blessed coin sword to hit the closest hostile corpse or revealed ghost within 10 blocks. Sealed, escorted and curing targets are safe. With a blessed mirror in the other hand, sneak and use in the air to activate the mirror.'),
           ('八卦镜开光后可照亮前方五格内的生物十五秒，揭穿纸人，令游魂显形。尸王震地、吐息、召唤时出现八角标记，照妖可打断。潜行右键墙壁悬镜，照射前方八格。游魂离开后仍显形五秒。',
            'The blessed mirror lights a 5-block cone for 15s, exposing ghosts and paper dolls. Flash at the octagonal sign to stop the king’s quake, breath or summons. Sneak and use on a wall to cover 8 blocks. Ghosts stay revealed for 5s after leaving.'),
           ('开光桃木剑对僵尸额外造成六点伤害。再用两份尸王残甲、两份朱砂和一份金线在供桌上强化十秒，伤害加成提高到八点。耐久上限和剩余耐久翻倍，原名与附魔保留。',
            'Blessing raises the peachwood bonus against corpses to 6. Temper it for 10s with 2 armor fragments, 2 cinnabar and 1 gold thread. The bonus becomes 8. Remaining and maximum durability double. Names and enchantments stay.')]
    for i,lang in enumerate(['zh_cn','en_us']):
        path=A/f'lang/{lang}.json'; data=read(path)
        for k,pair in labels.items():data[k.replace('.','.chinese_folklore.',1)]=pair[i]
        write(path,data)
        entry=[dict(type='patchouli:text',text=pair[i]) for pair in pages]
        for a,b in [('peach_sword','coin_sword'),('bagua_mirror','gold_thread')]:entry.append(dict(type='patchouli:crafting',recipe=M+a,recipe2=M+b))
        write(A/f'patchouli_books/minsu_zhiguai/{lang}/entries/relics.json',dict(name=('开光与照妖','Blessing and Revelation')[i],category=M+'basics',icon=M+'bagua_mirror',sortnum=18,pages=entry))
    path=D/'advancement/mirror_break.json'; adv=read(path);adv['display']['icon']['id']=M+'bagua_mirror';write(path,adv)


def cues():
    rng=random.Random(821); sounds=read(A/'sounds.json')
    for name,s in [('peach_strike',.33),('coin_wave',.63)]:
        path=A/f'sounds/{name}.ogg';sounds[name]=dict(subtitle='subtitles.chinese_folklore.'+name,sounds=[M+name])
        if path.exists():continue
        buf=bytearray();low=0
        for k in range(round(s*32000)):
            t=k/32000; noise=rng.uniform(-1,1);low+=.35*(noise-low)
            if name=='peach_strike':value=(.44*math.sin(1080*t)+.33*math.sin(2330*t)+.52*low)*math.exp(-22*t)+noise*math.exp(-120*t)*.52
            else:value=(.26*math.sin(9040*t)+.23*math.sin(15275*t)+.13*math.sin(23810*t))*math.exp(-6*t)+low*.45*math.exp(-14*(t-.18)**2)
            buf.extend(struct.pack('<h',round(24200*value*min(1,850*t,60*(s-t)))))
        save_sound(path,buf)
    write(A/'sounds.json',sounds)


def generate():
    textures();models();supplies();cues()


if __name__=='__main__':
    generate()
