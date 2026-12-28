"""Coffins, mortuary templates and exploration loot for Minecraft 1.21.1."""
import gzip
import json
import random
import struct
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1] / 'src/main/resources'
A = ROOT / 'assets/chinese_folklore'
D = ROOT / 'data/chinese_folklore'
M = 'chinese_folklore:'
V = 'minecraft:'
COFFINS = ['wooden_coffin', 'black_coffin', 'vermilion_coffin', 'warded_coffin']
NAMES = [('普通木棺','Wooden Coffin'), ('黑漆棺材','Black Lacquer Coffin'),
         ('朱红棺材','Vermilion Coffin'), ('镇尸棺','Warded Coffin')]


def write(path, obj, compact=False):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, ensure_ascii=False, indent=None if compact else 2)+'\n', encoding='utf8')


def read(path):
    return json.loads(path.read_text(encoding='utf8'))


def recipes():
    wood, black, red, ward = [M+n for n in COFFINS]
    ingredients = [[V+'dark_oak_planks']*6+[V+'dark_oak_log']*2,
                   [wood]+[V+'black_dye']*2+[V+'gold_nugget']*2,
                   [wood]+[V+'red_dye']*2+[V+'gold_nugget']*2,
                   [[black,red]]+[M+'corpse_residue']*4+[V+'copper_ingot']*2+[M+'sealing_talisman',M+'red_cord']]
    axe = ROOT/'data/minecraft/tags/block/mineable/axe.json'
    tags = read(axe)
    for name,items in zip(COFFINS,ingredients):
        item=M+name
        if item not in tags['values']:
            tags['values'].append(item)
        inputs = [[{'item':v} for v in i] if isinstance(i,list) else {'item':i} for i in items]
        write(D/'recipe'/f'{name}.json',dict(type=V+'crafting_shapeless',result=dict(id=item),ingredients=inputs))
        adv = read(D/'advancement/recipes/peach_nail.json')
        adv['criteria']['material']['conditions']['items'][0]['items']=items[0] if name!=COFFINS[3] else items[1]
        adv['rewards']['recipes']=[item]
        write(D/'advancement/recipes'/f'{name}.json',adv)
        loot = read(D/'loot_table/blocks/peach_altar.json')
        loot['pools'][0]['entries'][0]['name']=item
        write(D/'loot_table/blocks'/f'{name}.json',loot)
    write(axe,tags)


def textures():
    rng=random.Random(723)
    for i,base in enumerate([(91,51,30),(31,25,31),(146,36,26),(64,24,30),(174,107,64),(229,174,65),(104,40,29),(210,35,25)]):
        pic=Image.new('RGB',(16,16))
        for y in range(16):
            light=rng.randrange(-8,10)
            for x in range(16):
                if rng.random()<.18: light=rng.randrange(-8,10)
                shade=light+rng.randrange(-5,5)+(12 if y%6==1 else -10 if y%6==0 else 0)
                pic.putpixel((x,y),tuple(max(0,min(255,c+shade)) for c in base))
        pic.save(A/f'textures/block/coffin_{i}.png')
    for torn in (False,True):
        pic=Image.new('RGBA',(8,16),'#e7a531' if torn else '#ffdf65'); pen=ImageDraw.Draw(pic)
        pen.rectangle((1,1,6,14),outline='#b82c17'); pen.line((2,4,4,2,5,4,3,6,5,8,2,9,4,11,3,13),fill='#9f170e')
        if torn: pen.polygon([(0,10),(3,13),(4,10),(7,9),(7,15),(0,15)],fill=(0,0,0,0))
        pic.resize((16,16),Image.Resampling.NEAREST).save(A/f'textures/block/coffin_seal{int(torn)+1}.png')
    pic=Image.new('RGBA',(16,16)); pen=ImageDraw.Draw(pic)
    gold='#f8c65b'
    for line in [[(8,1),(7,7),(3,13)],[(4,3),(12,3)],[(5,5),(11,5)],[(2,7),(13,7)],
                 [(5,9),(13,9)],[(10,8),(10,14),(8,14)],[(6,11),(7,12)]]:
        pen.line(line,gold)
    pic.save(A/'textures/block/coffin_shou.png')


def box(a,b,tex,top=False):
    face=dict(texture='#'+tex)
    if top: face['uv']=[0,0,16,16]
    return {'from':a,'to':b,'faces':{s:face for s in (['up'] if top else 'up down north south west east'.split())}}


def models():
    names=['wood','ebony','red','ward','silk','gold','rim','cord']
    textures={k:M+f'block/coffin_{i}' for i,k in enumerate(names)}
    for i,name in enumerate(COFFINS):
        parts=[]
        mats=dict(textures,body=textures[names[i]],particle=textures[names[i]],shou=M+'block/coffin_shou')
        whole=[]
        for head in (True,False):
            margin=1 if head else 2
            m=margin
            side='gold' if i else 'rim'
            end=0 if head else 14
            shell=[box([m,0,0],[16-m,2,16],'body'),box([m,2,end],[16-m,10,end+2],'body'),
                   box([m+1,2,1 if head else 0],[15-m,3,16 if head else 15],'silk')]
            if head: shell.append(box([4,3,2],[12,4,6],'rim'))
            for x in (m,14-m):
                shell.extend([box([x,2,0],[x+2,10,16],'body'),box([x-.15,8,0],[x+2.15,8.6,16],side),
                              box([x-.2,2,0],[x+2.2,2.6,16],side)])
                for z in [3,12]: shell.append(box([x-.3,4,z],[x+2.3,6,z+1],side))
            for opened in (True,False):
                elems=shell.copy()
                if not opened:
                    elems += [box([m-.7,10,0],[16.7-m,11,16],side),box([m-.4,11,0],[16.4-m,13,16],'body'),
                              box([m+1,13,0],[15-m,14,16],'body')]
                    if i:
                        for x in [m+1,14.5-m]: elems.append(box([x,14,0],[x+.5,14.18,16],'gold'))
                        z=1 if head else 14
                        elems.append(box([m+1,14,z],[15-m,14.2,z+.6],'gold'))
                    if i==2 and not head: elems.append(box([3,14.1,1],[13,14.3,12],'shou',True))
                    if i==3:
                        for z in [4,12]:
                            elems.append(box([m-.8,10,z],[16.8-m,14.45,z+1],'cord'))
                            for x in [m,15-m]: elems.append(box([x,13,z],[x+1,14.8,z+1],'gold'))
                    for e in elems:
                        delta=-8 if head else 8
                        whole.append({**e, **{k:[*e[k][:2],e[k][2]+delta] for k in ['from','to']}})
                suffix=('head' if head else 'foot')+('_open' if opened else '')
                model=f'{name}_{suffix}'
                write(A/'models/block'/f'{model}.json',dict(parent='block/block',render_type='minecraft:cutout',textures=mats,elements=elems),True)
                for d,face in enumerate(['north','east','south','west']):
                    for upright in (False,True):
                        cond=dict(head=str(head).lower(),open=str(opened).lower(),facing=face,upright=str(upright).lower())
                        rot=dict(x=270 if upright else 0,y=d*90)
                        parts.append(dict(when=cond,apply=dict(model=M+'block/'+model,**rot)))
                        if head and not opened:
                            for seal in (1,2):
                                parts.append(dict(when=dict(cond,seal=str(seal)),apply=dict(model=M+f'block/coffin_seal{seal}',**rot)))
        write(A/'blockstates'/f'{name}.json',dict(multipart=parts))
        write(A/'models/item'/f'{name}.json',dict(parent='block/block',render_type='minecraft:cutout',textures=mats,elements=whole,
              display={'gui':dict(rotation=[32,40,0],translation=[0,0,0],scale=[.42]*3),'ground':dict(scale=[.25]*3)}),True)
    for seal in (1,2):
        write(A/f'models/block/coffin_seal{seal}.json',dict(render_type='minecraft:cutout',textures={'paper':M+f'block/coffin_seal{seal}'},
              elements=[box([5,14.48,3],[11,14.6,15],'paper',True)]))


def localized():
    messages={
        'coffin_empty':('空棺','Empty'), 'coffin_forever':('镇尸 · 永久封印','Permanently sealed'),
        'coffin_free':('封印失效','Unsealed'), 'coffin_left':('封印剩余 %s 天','Sealed for %s more days'),
        'coffin_near':('打开空棺，将自己的队员引至三格内','Bring a follower within 3 blocks of an open, empty coffin.'),
        'coffin_store':('已入棺，请在十秒内潜行持镇尸符封棺','Sneak with a sealing talisman within 10 seconds.'),
        'coffin_failed':('需有效封印和可站立的出口','An intact seal and a safe exit are required.'),
        'coffin_sleep':('只能在无人使用的水平空棺中睡眠','Only an empty, horizontal coffin can be slept in.'),
        'coffin_nail':('仅可加固一次有效的限时封印','A timed seal can only be reinforced once.'),
        'coffin_seal':('潜行持符封棺，空棺或永久封印无须贴符','Sneak to seal an occupied coffin without a permanent seal.'),
        'coffin_wake':('符纸已揭，三秒后苏醒','Seal removed. Wakes in 3 seconds.'),
        'reveal_read':('已解锁显形符图样，使用萤石粉描符','Revelation pattern unlocked. Trace it with glowstone dust.'),
        'reveal_known':('已读过这本古籍','Already studied.'), 'reveal_locked':('先读义庄古籍','Read the tome'),
        'no_spirit':('周围没有可显形的志怪','No hidden spirits nearby.')}
    for lang,idx in [('zh_cn',0),('en_us',1)]:
        path=A/'lang'/f'{lang}.json'
        data=read(path)
        data.update({'block.chinese_folklore.'+k:v[idx] for k,v in zip(COFFINS,NAMES)})
        data.update({'fuzhou.chinese_folklore.'+k:v[idx] for k,v in messages.items()})
        data['item.chinese_folklore.revelation_tome']=('义庄古籍·显形篇','Mortuary Tome of Revelation')[idx]
        data['item.chinese_folklore.revelation_talisman']=('显形符','Revelation Talisman')[idx]
        data['structure.chinese_folklore.mortuary']=('义庄','Mortuary')[idx]
        write(path,data)
        text=[('普通放置为卧棺，潜行放置为竖棺。空手开关棺盖，潜行空手可在卧放的空棺里睡觉。$(br2)将队员引到打开的空棺三格内，持开光铃右键入棺。十秒内潜行持镇尸符右键封棺。',
               'Sneak to place upright. Use an empty hand to toggle the lid. Sneak empty-handed to sleep in an empty horizontal coffin.$(br2)Bring a follower within 3 blocks of an open coffin. Use a blessed bell to store it, then sneak with a seal within 10 seconds.'),
              ('普通木棺可封三天，漆棺七天。桃木钉可加固一次，时限翻倍。镇尸棺贴符后永久封存。$(br2)封印有效时潜行持开光铃取出队员。潜行空手揭符，三秒后苏醒。破棺会放出原来的僵尸。',
               'Wood lasts 3 days and lacquer 7. A peach nail doubles the duration once. A warded coffin holds a permanent seal.$(br2)Sneak with a blessed bell to recruit a sealed occupant. Sneak empty-handed to peel the seal and wake it in 3 seconds. Breaking releases it.'),
              ('在义庄偏房的箱中寻找显形篇。阅读后将萤石粉放入制符台辅料槽，沿底稿描绘显形符。夜里先留意破损的黄符和敲棺声，再决定补符或带走队员。',
               'Look for a tome in the side room. Read it, then trace the pattern with glowstone dust at a talisman table. Watch for torn seals and knocking at night.')]
        pages=[dict(type='patchouli:text',text=t[idx]) for t in text]
        pages.extend(dict(type='patchouli:crafting',recipe=M+COFFINS[j],recipe2=M+COFFINS[j+1]) for j in (0,2))
        write(A/'patchouli_books/minsu_zhiguai'/lang/'entries/mortuary.json',dict(name=('义庄与封棺','The Mortuary')[idx],category=M+'basics',icon=M+'vermilion_coffin',sortnum=5,pages=pages))


def exploration():
    for lang,ct,tip in [('zh_cn','尸王封印棺','后堂封印尚未解开'),('en_us','Chained Coffin','The back hall remains sealed.')]:
        path=A/'lang'/f'{lang}.json'
        data=read(path)
        data['block.chinese_folklore.chained_coffin']=ct
        data['fuzhou.chinese_folklore.chained']=tip
        write(path,data)
    # The fixed boss encounter has no obtainable item or regular coffin inventory.
    state=read(A/'blockstates/warded_coffin.json')
    for part in state['multipart']:
        part['apply']['model']=part['apply']['model'].replace('warded_coffin','chained_coffin')
    write(A/'blockstates/chained_coffin.json',state)
    for side in ['head','foot']:
        model=read(A/f'models/block/warded_coffin_{side}.json')
        model['textures']['iron']='minecraft:block/iron_block'
        for z in [2,9]:
            for x in range(1,15,2):
                model['elements'].append(box([x,13.8,z],[x+2,15.1 if x%4==1 else 14.8,z+1.35],'iron'))
        for suffix in ['','_open']:
            write(A/f'models/block/chained_coffin_{side}{suffix}.json',model,True)
    for name in ['revelation_tome','revelation_talisman']:
        im=Image.new('RGBA',(16,16)); p=ImageDraw.Draw(im)
        if name.endswith('tome'):
            p.rectangle((1,1,14,15),'#311a16');p.rectangle((2,11,13,14),'#ebc783')
            p.rectangle((2,1,13,12),'#29535b');p.rectangle((2,1,4,13),'#15313c')
            p.rectangle((8,2,12,10),'#f9d381');p.line((10,3,10,8),'#7c231b')
            for y in (3,6,9): p.line((1,y,4,y),'#e2b77b')
        else:
            p.rectangle((4,0,11,15),'#7d4019');p.rectangle((5,1,10,14),'#ffed87')
            p.line((5,3,8,2,10,3,8,4,8,12,6,11),'#b32e15')
            p.polygon([(5,7),(8,5),(10,7),(8,9)],'#aa301b');p.point((8,7),'#fffacd')
        im.save(A/f'textures/item/{name}.png')
        write(A/f'models/item/{name}.json',dict(parent=V+'item/generated',textures=dict(layer0=M+'item/'+name)))
    write(D/'recipe/revelation_talisman.json',dict(type=M+'fuzhou_crafting',catalyst=dict(item=V+'glowstone_dust'),result=dict(id=M+'revelation_talisman')))
    write(D/'tags/entity_type/revealable.json',dict(replace=False,values=[dict(id=M+e,required=False) for e in ('wandering_ghost','hostile_paper_doll')]))
    def entry(item, low=1, high=1):
        item = item if ':' in item else M+item
        return dict(type=V+'item',name=item,functions=[dict(function=V+'set_count',count=dict(type=V+'uniform',min=low,max=high))])
    write(D/'loot_table/chests/mortuary.json',dict(type=V+'chest',pools=[
        dict(rolls=1,entries=[entry('copper_coin',3,16)]),dict(rolls=1,entries=[entry('revelation_tome')]),
        dict(rolls=1,entries=[entry('sealing_talisman',1,2)]),
        dict(rolls=3,entries=[entry('cinnabar',1,4),entry('talisman_paper',2,6),entry('ritual_candle',1,3),
                              entry(V+'glowstone_dust',1,3),entry('incense',1,4),entry('glutinous_rice',2,5)])]))


# Structure entities also use doubles for their position.
def nbt(obj):
    if isinstance(obj,float): return 6,struct.pack('>d',obj)
    if isinstance(obj,int): return 3,struct.pack('>i',obj)
    if isinstance(obj,str):
        text=obj.encode('utf8')
        return 8,struct.pack('>H',len(text))+text
    if isinstance(obj,list):
        tags=[nbt(v) for v in obj]
        kind=tags[0][0] if tags else 10
        assert all(t==kind for t,_ in tags)
        return 9,struct.pack('>Bi',kind,len(tags))+b''.join(v for _,v in tags)
    fields=bytearray()
    for key,value in obj.items():
        kind,content=nbt(value)
        fields.append(kind)
        fields.extend(nbt(key)[1]); fields.extend(content)
    return 10,bytes(fields)+b'\0'


class Court:
    def __init__(self, layout, royal):
        self.blocks={}
        self.rng=random.Random(396+layout)
        self.layout=layout
        self.royal=royal
        self.width=[25,29,33][layout]
        self.depth=[31,33,35][layout]
        self.mid=self.width//2

    def put(self,x,y,z,name,tag=None,**props):
        assert 0<=x<self.width and 0<=z<self.depth and 0<=y<15,(x,y,z,name)
        name=name if ':' in name else M+name
        self.blocks[x,y,z]=(name,tuple((k,str(v).lower()) for k,v in props.items()),tag)

    def paper_display(self, places, ambush):
        # Only structure templates can mix in a monster. Placed blocks never perform a spawn roll.
        entities=[]
        for i,(x,y,z) in enumerate(places):
            for dy,half in enumerate(('lower','upper')):
                if i==ambush:
                    self.put(x,y+dy,z,V+'air')
                else:
                    self.put(x,y+dy,z,'paper_doll',half=half,facing='south')
            if i==ambush:
                entities.append(dict(blockPos=[x,y,z],pos=[x+.5,float(y),z+.5],
                                     nbt=dict(id=M+'hostile_paper_doll',PersistenceRequired=1)))
        return entities

    def save(self, name, folder='mortuary', height=15, entities=None):
        palette={}; blocks=[]
        for pos,(item,props,tag) in self.blocks.items():
            index=palette.setdefault((item,props),len(palette))
            b=dict(pos=list(pos),state=index)
            if tag: b['nbt']=tag
            blocks.append(b)
        states=[dict(Name=k,Properties=dict(v)) if v else dict(Name=k) for k,v in palette]
        root=dict(DataVersion=3955,size=[self.width,height,self.depth],palette=states,blocks=blocks,entities=entities or [])
        path=D/f'structure/{folder}/{name}.nbt'
        path.parent.mkdir(parents=True,exist_ok=True)
        path.write_bytes(gzip.compress(b'\x0a\0\0'+nbt(root)[1],mtime=0))

    def tree(self,x,z):
        put=self.put
        for dx in range(-2,3):
            for dz in range(-2,3):
                if abs(dx)+abs(dz)>3: continue
                if max(abs(dx),abs(dz))==2: put(x+dx,2,z+dz,'blue_brick_slab')
                else:
                    put(x+dx,1,z+dz,V+'grass_block')
                    if (dx+dz)%2: put(x+dx,2,z+dz,V+'short_grass')
        put(x,1,z,V+'grass_block')
        for y in range(2,7): put(x,y,z,'peach_log')
        for dx,dz in [(1,0),(-1,0),(0,1),(0,-1)]: put(x+dx,5,z+dz,'peach_log',axis='x' if dx else 'z')
        for y,r in [(5,2),(6,3),(7,2),(8,1)]:
            for dx in range(-r,r+1):
                for dz in range(-r,r+1):
                    if abs(dx)+abs(dz)>r+1 or (y==5 and self.rng.random()<.45): continue
                    if self.blocks[x+dx,y,z+dz][0]==V+'air': put(x+dx,y,z+dz,'peach_leaves',persistent=True)

    def hall(self,cx,cz,rx,rz,main=False,closed=False):
        put=self.put
        top=7 if main else 6
        for dx in range(-rx-1,rx+2):
            x=cx+dx
            for dz in range(-rz-1,rz+2):
                z=cz+dz
                rise=rz+1-abs(dz)
                if abs(dx)<=rx and abs(dz)<=rz:
                    put(x,1,z,V+'dark_oak_planks')
                    for y in range(2,top+rise):
                        if abs(dx)==rx or abs(dz)==rz:
                            post=abs(dx)==rx or (abs(dx)==2 and dz==rz)
                            if dz==rz and abs(dx)<2 and not closed and y<top-1: continue
                            material='aged_lime_wall' if self.rng.random()>.22 else 'lime_wall'
                            if post and (abs(dz)==rz or dz==0): material=V+'dark_oak_log'
                            if y==top-1 or y>=top: material=V+'dark_oak_planks'
                            if dz==rz and abs(dx)>2 and abs(dx)<rx and y in [3,4]:
                                put(x,y,z,'dark_oak_meander_lattice',along_x=True)
                            else: put(x,y,z,material)
                if not (dx==-rx+1 and dz==1 and not closed):
                    if dz==0:
                        put(x,top+rise,z,'roof_tiles')
                        put(x,top+rise+1,z,'chiwen' if abs(dx)>rx else 'ridge',facing='east' if dx< -rx else 'west' if dx>rx else 'north')
                    else: put(x,top+rise,z,'roof_tile_stairs',facing='north' if dz>0 else 'south')
                if dz==rz+1:
                    put(x,top-1,z,'dark_oak_dougong' if abs(dx) in [2,rx] else 'dark_oak_carved_beam')
                    if abs(dx) in [2,rx]:
                        for y in range(2,top-1): put(x,y,z,'dark_oak_pillar')
                        put(x,1,z,'square_base')
                    if abs(dx)==1:
                        put(x,top-2,z-1,V+'dark_oak_planks')
                        put(x,top-2,z,'peach_lantern',support='north')
                    put(x,top,z+1,'upturned_eave' if abs(dx)>rx else 'eave_tile',facing='south')
        for side in [-1,1]:
            for dz in range(-rz-1,rz+2):
                x=cx+side*(rx+1)
                if dz!=0: put(x,top+rz+1-abs(dz),cz+dz,'sloping_ridge',facing='south' if dz>0 else 'north')
            if main:
                for y in range(2,6): put(cx+side*2,y,cz+rz+1,'vermilion_pillar')
                put(cx+side*2,4,cz+rz+2,'old_paper',facing='south')
                put(cx+side*2,4,cz+rz+1,V+'dark_oak_log')
        put(cx-rx+1,top-2,cz-rz+1,V+'cobweb')
        put(cx+rx-1,top-2,cz+rz-1,V+'cobweb')

    def coffin(self,x,z,kind,age,up=False):
        name=COFFINS[kind] if kind>=0 else 'chained_coffin'
        paper=1 if age>12000 else 2 if age>0 else 0
        for head in [False,True]:
            tag=dict(id=M+'coffin',OldSeal=age) if not head and kind>=0 else None
            self.put(x,2+int(up and head),z-int(head and not up),name,tag,
                     upright=up,head=head,open=False,facing='north',seal=paper)

    def build(self):
        put=self.put; c=self.mid; front=self.depth-2
        for x in range(self.width):
            for z in range(self.depth):
                for y in range(2,15): put(x,y,z,V+'air')
                put(x,0,z,'blue_bricks')
                tile=self.rng.choice(['blue_bricks']*6+['mossy_blue_bricks','cracked_blue_bricks'])
                if abs(x-c)<=1: tile='polished_bluestone' if x!=c else 'cloud_stone_bricks'
                put(x,1,z,tile)
                if x in [0,self.width-1] or z in [0,front]:
                    if z==front and abs(x-c)<2: continue
                    for y in [2,3,4]: put(x,y,z,'blue_bricks' if y==2 else 'aged_lime_wall')
                    put(x,5,z,'wall_cap',facing='east' if x in [0,self.width-1] else 'north')
        for side in [-1,1]:
            x=0 if side<0 else self.width-1
            for z in range(2,front,5):
                for y in (2,3,4): put(x,y,z,'blue_bricks')
                put(x,5,z,'roof_tiles')
            for z in (8,14,front-3):
                for j in range(1,3):
                    put(x-side*j,1,z,V+'moss_block')
                    put(x-side*j,2,z,V+'fern')
        # A four-sided gate with two lanterns and old yellow paper on the posts.
        for dx in range(-4,5):
            x=c+dx
            if abs(dx)==2:
                for y in range(2,7): put(x,y,front,V+'dark_oak_log')
                put(x,4,front+1,'old_paper',facing='south')
            put(x,6,front,'dark_oak_carved_beam')
            put(x,7,front,'roof_tiles');put(x,8,front,'ridge')
            for dz in [-1,1]:
                put(x,7,front+dz,'upturned_eave' if abs(dx)==4 else 'eave_tile',facing='south' if dz==1 else 'north')
            if abs(dx)==1: put(x,5,front,'peach_lantern',support='east' if dx>0 else 'west')
        if self.royal:
            self.hall(c,3,4,1,closed=True)
            self.coffin(c,3,-1,72000,True)
            for dx in (-2,2):
                put(c+dx,2,3,'ritual_candle',lit=True,candles=3)
                put(c+dx,4,3,V+'chain')
        self.hall(c,10,7,4,main=True)
        for dx in [-1,0,1]: put(c+dx,2,8,'dark_oak_altar',facing='south',part=1-dx)
        put(c,2,10,'round_bronze_ding')
        for dx in [-2,2]: put(c+dx,2,9,'ritual_candle',lit=True,candles=2)
        for dx in [-5,5]:
            self.coffin(c+dx,8,1 if dx<0 else 2,48000,True)
            self.coffin(c+dx,12,0 if dx<0 else 1,9200 if dx<0 else -1)
            put(c+dx,5,7,'peach_lantern',support='north')
        # West study, east study with a pool, or paired wings with a paved gallery.
        wings=[[-1],[1],[-1,1]][self.layout]
        for side in wings:
            sx=c+side*(c-5); sz=20+self.layout
            self.hall(sx,sz,3,2)
            for x in [-2,-1,0]:
                for y in [2,3]: put(sx+x,y,sz-1,V+'bookshelf')
            put(sx+2,2,sz-1,'talisman_table')
            if side==wings[0]: put(sx+1,2,sz-1,V+'chest',dict(id=V+'chest',LootTable=M+'chests/mortuary'),facing='south')
            else: put(sx+1,2,sz-1,V+'barrel',facing='up')
            self.tree(c-side*5,front-5)
            for dx in (-2,2):
                put(sx+dx,2,sz+4,'mossy_blue_bricks')
                put(sx+dx,3,sz+4,V+'flower_pot')
        if self.layout==1:
            for x in range(3,10):
                for z in range(18,23):
                    put(x,1,z,V+'water' if 3<x<9 and 18<z<22 else 'bluestone')
            put(5,2,20,V+'lily_pad'); put(8,2,19,V+'lily_pad')
        if self.layout==2:
            for x in range(c-7,c+8):
                put(x,5,17,'dark_oak_carved_beam')
                for z in [16,17,18]: put(x,6,z,'roof_tiles' if z==17 else 'roof_tile_slab')
                if abs(x-c) in (3,7):
                    for y in [2,3,4]: put(x,y,17,'dark_oak_pillar')
        for dx in (-3,3):
            put(c+dx,2,front-2,'mossy_blue_bricks')
            put(c+dx,3,front-2,'ritual_candle',lit=True)


def structures():
    entries=[]
    for layout in range(3):
        for royal in [False,True]:
            name=['west','pond','gallery'][layout]+('_rear' if royal else '')
            court=Court(layout,royal); court.build()
            places=[(court.mid+dx,2,10) for dx in (-3,3)]+[(court.mid+dx,2,15) for dx in (-4,4)]
            figures=court.paper_display(places, [0,None,1][layout])
            court.save(name,entities=figures)
            element=dict(element_type=V+'single_pool_element',location=M+'mortuary/'+name,projection='rigid',processors=V+'empty')
            entries.append(dict(weight=1 if royal else 3,element=element))
    write(D/'worldgen/template_pool/mortuary.json',dict(name=M+'mortuary',fallback=V+'empty',elements=entries))
    write(D/'tags/worldgen/biome/has_structure/mortuary.json',dict(replace=False,values=[V+b for b in
          ['plains','sunflower_plains','forest','birch_forest','taiga','meadow','cherry_grove']]))
    write(D/'worldgen/structure/mortuary.json',dict(type=V+'jigsaw',biomes='#'+M+'has_structure/mortuary',
          step='surface_structures',spawn_overrides={},terrain_adaptation='beard_thin',start_pool=M+'mortuary',
          size=1,start_height=dict(absolute=0),project_start_to_heightmap='WORLD_SURFACE_WG',
          max_distance_from_center=48,use_expansion_hack=False))
    write(D/'worldgen/structure_set/mortuary.json',dict(structures=[dict(structure=M+'mortuary',weight=1)],
          placement=dict(type=V+'random_spread',spacing=33,separation=14,salt=271227396)))
    write(A/'blockstates/old_paper.json',dict(variants={'facing='+face:dict(model=M+'block/old_paper',y=90*i)
          for i,face in enumerate(['north','east','south','west'])}))
    write(A/'models/block/old_paper.json',dict(render_type='minecraft:cutout',textures=dict(particle=M+'block/coffin_seal2'),
          elements=[box([5,1,15.6],[11,15,16],'particle')]))
    for locale,name in [('zh_cn','残破旧符'),('en_us','Torn Seal')]:
        path=A/'lang'/f'{locale}.json'; lang=read(path); lang['block.chinese_folklore.old_paper']=name; write(path,lang)


def wood_sounds():
    """Short wood impacts and a sliding lid. The audio files are checked in."""
    import math
    import subprocess
    sounds=read(A/'sounds.json')
    labels=[('coffin_open','棺盖滑开','Coffin lid opens'),('coffin_close','棺盖合上','Coffin lid shuts'),
            ('coffin_knock','棺内传来敲击声','Knocking inside coffin')]
    for idx,lang in enumerate(['zh_cn','en_us']):
        path=A/'lang'/f'{lang}.json'; data=read(path)
        for event,*caption in labels:
            data['subtitles.chinese_folklore.'+event]=caption[idx]
        write(path,data)
    for event,*_ in labels:
        sounds[event]=dict(subtitle='subtitles.chinese_folklore.'+event,sounds=[M+event])
        path=A/'sounds'/f'{event}.ogg'
        if path.exists() and path.stat().st_size: continue
        opening=event=='coffin_open'; knock=event=='coffin_knock'
        impacts=[.02,.27] if knock else [.015,.46] if opening else [.30,.35]
        rng=random.Random(event); noise=0; samples=bytearray()
        for frame in range(26000):
            t=frame/32000
            noise=noise*.77+rng.uniform(-.23,.23)
            sound=0
            for hit in impacts:
                x=t-hit
                if 0<=x<.34:
                    tap=sum(w*math.sin(math.tau*f*x)*math.exp(-decay*x) for f,w,decay in
                            [(111,.47,21),(187,.28,26),(337,.14,40),(623,.09,44)])
                    sound+=(tap+noise*math.exp(-45*x))*min(1,x*1300)
            length=.46 if opening else .30
            if not knock and t<length:
                sound+=.56*noise*math.sin(math.pi*t/length)*(1+.32*math.sin(163*t))
            samples.extend(struct.pack('<h',round(max(-1,min(1,sound))*25000)))
        subprocess.run(['ffmpeg','-loglevel','error','-f','s16le','-ar','32000','-ac','1','-i','-',
                        '-c:a','libvorbis','-q:a','5',str(path)],input=samples,check=True)
    write(A/'sounds.json',sounds)


def generate():
    recipes()
    textures()
    models()
    localized()
    exploration()
    structures()
    wood_sounds()


if __name__ == '__main__':
    generate()
