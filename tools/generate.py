"""Regenerate the 1.21.1 assets, loot tables, recipes, tags and worldgen data."""
from pathlib import Path
from collections import defaultdict
from itertools import product
import json
from PIL import Image, ImageDraw, ImageChops, ImageOps
from parts import STONE, TIMBER, generate_java
from artwork import draw_textures, make_lattice

ROOT = Path(__file__).resolve().parents[1]
NS = 'chinese_folklore'
R = ROOT/'src/main/resources'
A = R/'assets'/NS
D = R/'data'/NS
T = A/'textures'
B = NS+':block/'
I = NS+':item/'
DIR = ['north','east','south','west']
woods = dict(zip('oak spruce birch jungle acacia dark_oak mangrove cherry bamboo peach'.split(),
                 '橡木 云杉木 白桦木 丛林木 金合欢木 深色橡木 红树木 樱花木 竹 桃木'.split()))
materials = {'peach':'桃木', 'dark_oak':'深色木', 'vermilion':'朱漆木'}
blocks, items, cn, en = set(), set(), {}, {}
tags = defaultdict(list)

def write(path, obj):
    path = path.with_suffix('.json')
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(obj,ensure_ascii=False,indent=2)+chr(10),encoding='utf8')

def mid(n): return NS+':'+n

def tr(k,zh,english): cn[k], en[k] = zh, english

def model(n,obj): write(A/'models/block'/n,obj)

def parent(n,p,**textures): model(n,{'parent':'minecraft:block/'+p,'textures':textures})

def icon(n,p=None):
    obj={'parent':B+p} if p else {'parent':'minecraft:item/generated','textures':{'layer0':I+n}}
    write(A/'models/item'/n,obj)

def state(n,variants=None,parts=None):
    write(A/'blockstates'/n,{'multipart':parts} if parts else {'variants':variants or {'':ref(n)}})

def ref(n,y=0,x=0,lock=False):
    obj={'model':B+n}
    if y%360: obj['y']=y%360
    if x: obj['x']=x
    if lock and (x or y%360): obj['uvlock']=True
    return obj

def entry(n,*conditions,functions=None):
    obj={'type':'minecraft:item','name':mid(n)}
    if conditions: obj['conditions']=conditions
    if functions: obj['functions']=functions
    return obj

def prop(n,**props): return dict(condition='minecraft:block_state_property',block=mid(n),properties=props)

def drops(n,*options):
    e=options[0] if len(options)==1 else {'type':'minecraft:alternatives','children':options}
    write(D/'loot_table/blocks'/n,dict(type='minecraft:block',pools=[dict(rolls=1,entries=[e])],functions=[{'function':'minecraft:explosion_decay'}]))

def count(a,b): return {'function':'minecraft:set_count','count':{'type':'minecraft:uniform','min':a,'max':b}}

def block(n,zh,english=None,tool='pickaxe',item=True,cube=False):
    blocks.add(n)
    if item:
        items.add(n); icon(n,n); drops(n,entry(n))
    if tool: tags['block','mineable/'+tool].append(mid(n))
    tr('block.'+NS+'.'+n,zh,english or n.replace('_',' ').title())
    if cube: parent(n,'cube_all',all=B+n);state(n)

def item(n,zh,english=None):
    items.add(n);icon(n);tr('item.'+NS+'.'+n,zh,english or n.replace('_',' ').title())

def tag(name,values,both=True):
    for kind in (['block','item'] if both else ['block']): tags[kind,name].extend(mid(x) for x in values)

def namespaced(n): return n if ':' in n else mid(n)

def ing(n): return {'tag':n[1:]} if n.startswith('#') else {'item':namespaced(n)}

def recipe(n,qty,kind,source,**kw):
    assert n in items, n
    key=n+('_from_'+source.split(':')[-1] if kind=='stonecutting' or (kind=='crafting_shapeless' and n.endswith('_lattice')) else '')
    obj={'type':'minecraft:'+kind,'result':{'id':mid(n),'count':qty},**kw}
    assert key not in recipes, key
    recipes[key]=obj
    write(D/'recipe'/key,obj)
    write(D/'advancement/recipes'/key, {'parent':'minecraft:recipes/root', 'criteria':{
        'material':{'trigger':'minecraft:inventory_changed','conditions':{'items':[{'items':namespaced(source)}]}}},
        'rewards':{'recipes':[mid(key)]}})

def shaped(n,q,pattern,*args):
    rows=pattern.split('/')
    keys=list(dict.fromkeys(''.join(rows).replace(' ','')))
    assert len(keys)==len(args) and len(set(map(len,rows)))==1 and max(map(len,rows))<=3 and len(rows)<=3
    recipe(n,q,'crafting_shaped',args[0],pattern=rows,key=dict(zip(keys,map(ing,args))))

def mix(n,q,*args): recipe(n,q,'crafting_shapeless',args[0],ingredients=list(map(ing,args)))

def cut(n,q,src): recipe(n,q,'stonecutting',src,ingredient=ing(src))

def fire(n,src): recipe(n,1,'smelting',src,ingredient=ing(src),experience=0.1,cookingtime=200,category='blocks')

def box(bounds,texture='tex',uv=None,faces=None):
    f = {'texture':'#'+texture}
    if uv: f['uv']=uv
    return {'from':bounds[:3], 'to':bounds[3:], 'faces':{d:f.copy() for d in (faces or DIR+['up','down'])}}

def solid(n,texture,parts,cutout=False,**extra):
    obj={'parent':'minecraft:block/block','textures':dict(tex=texture,particle=texture,**extra),'elements':parts}
    if cutout: obj['render_type']='minecraft:cutout'
    model(n,obj)

def horizontal(n): state(n,{'facing='+d:ref(n,i*90) for i,d in enumerate(DIR)})

recipes={}
tr('itemGroup.'+NS,'中式民俗','Chinese Folklore')
tr('effect.'+NS+'.calm','安神','Tranquility')
for k,zh,eng in [('need_ash','鼎内无香灰，需先填入香灰','Fill the ding with ash before inserting incense.'),('ash_full','香灰已满','The ding is full of ash.'),('sticks_full','香位已满','No more incense fits.')]:
    tr('message.'+NS+'.'+k,zh,eng)
generate_java(ROOT)
draw_textures(T)
for n,zh in zip('cinnabar glutinous_rice incense_ash lit_incense wet_blue_brick blue_brick unfired_tile roof_tile'.split(),
                '朱砂 糯米 香灰 点燃的香 湿青砖 青砖砖坯 瓦坯 瓦片'.split()): item(n,zh)
for n,zh in zip('blue_bricks bluestone roof_tiles polished_bluestone lime_wall aged_lime_wall rammed_earth mossy_blue_bricks cracked_blue_bricks meander_stone_bricks cloud_stone_bricks'.split(),
                '青砖块 青石板 瓦片块 磨制青石板 白灰墙 陈旧白灰墙 夯土 苔藓青砖 裂纹青砖 回纹雕花石砖 祥云纹雕花石砖'.split()): block(n,zh,cube=True)
clay='minecraft:clay_ball'
shaped('wet_blue_brick',4,'aaa/ a ',clay)
shaped('unfired_tile',6,'aaa',clay)
fire('blue_brick','wet_blue_brick'); fire('roof_tile','unfired_tile'); fire('cracked_blue_bricks','blue_bricks')
for n,src,q in [('blue_bricks','blue_brick',1),('roof_tiles','roof_tile',1),('polished_bluestone','bluestone',4),('lime_wall','minecraft:calcite',4)]: shaped(n,q,'aa/aa',src)
mix('bluestone',4,*['minecraft:stone']*4,'minecraft:gray_dye')
mix('aged_lime_wall',4,*['lime_wall']*4,'minecraft:dirt')
mix('rammed_earth',4,*['minecraft:dirt']*4,'minecraft:wheat')
mix('mossy_blue_bricks',1,'blue_bricks','minecraft:vine')
for k in ['meander','cloud']:cut(k+'_stone_bricks',1,'minecraft:stone_bricks')

plank='peach_planks'
block(plank,'桃木木板','Peach Planks','axe',cube=True);tag('planks',[plank])
logs=['peach_log','peach_wood','stripped_peach_log','stripped_peach_wood']
for n,zh in zip(logs,['桃木原木','桃木','去皮桃木原木','去皮桃木']):
    block(n,zh,tool='axe'); bark=n.replace('wood','log')
    end=bark+('_top' if n.endswith('log') else '')
    parent(n,'cube_column',side=B+bark,end=B+end)
    state(n,{'axis=y':ref(n),'axis=x':ref(n,90,90),'axis=z':ref(n,0,90)})
    if n.endswith('wood'): shaped(n,3,'aa/aa',bark)
tag(mid('peach_logs'),logs); tag('logs_that_burn',logs)
mix(plank,4,'#'+mid('peach_logs'))
for n,zh in [('peach_leaves','桃树叶'),('peach_sapling','桃木树苗')]:
    block(n,zh,tool='hoe' if 'leaves' in n else None);state(n)
    if 'leaves' in n: model(n,{'parent':'minecraft:block/leaves','render_type':'minecraft:cutout_mipped','textures':{'all':B+n}});tag('leaves',[n])
    else:
        model(n,{'parent':'minecraft:block/cross','render_type':'minecraft:cutout','textures':{'cross':B+n}})
        write(A/'models/item'/n,{'parent':'minecraft:item/generated','textures':{'layer0':B+n}});tag('saplings',[n])
silk={'condition':'minecraft:match_tool','predicate':{'predicates':{'minecraft:enchantments':[{'enchantments':'minecraft:silk_touch','levels':{'min':1}}]}}}
shears={'condition':'minecraft:match_tool','predicate':{'items':'minecraft:shears'}}
drops('peach_leaves',entry('peach_leaves',dict(condition='minecraft:any_of',terms=[silk,shears])),entry('peach_sapling',dict(condition='minecraft:table_bonus',enchantment='minecraft:fortune',chances=[.05,.0625,.083333,.1])))

for prefix,src,zh in [('peach',plank,'桃木'),('blue_brick','blue_bricks','青砖'),('bluestone','bluestone','青石板'),('roof_tile','roof_tiles','瓦片')]:
    wood=prefix=='peach'
    for suffix,label,pattern,q in [('stairs','楼梯','a  /aa /aaa',4),('slab','台阶','aaa',6),('wall','墙','aaa/aaa',6)]:
        if suffix=='wall' and prefix in ['peach','roof_tile']: continue
        n=prefix+'_'+suffix
        block(n,zh+label,tool='axe' if wood else 'pickaxe');shaped(n,q,pattern,src)
        if not wood:cut(n,2 if suffix=='slab' else 1,src)
        tag(('wooden_' if wood else '')+suffix+('s' if suffix!='stairs' else ''),[n])
        tex=dict(bottom=B+src,top=B+src,side=B+src)
        if suffix=='stairs':
            for shape in ['','_inner','_outer']:parent(n+shape,shape[1:]+'_'+'stairs' if shape else 'stairs',**tex)
            variants={}
            for i,half,shape in product(range(4),['bottom','top'],['straight','inner_left','inner_right','outer_left','outer_right']):
                y=(i-1)*90+(-90 if half=='bottom' and shape.endswith('left') else 90 if half=='top' and shape.endswith('right') else 0)
                variants[f'facing={DIR[i]},half={half},shape={shape}']=ref(n+('' if shape=='straight' else '_'+shape.split('_')[0]),y,180 if half=='top' else 0,True)
            state(n,variants)
        elif suffix=='slab':
            parent(n,'slab',**tex);parent(n+'_top','slab_top',**tex)
            state(n,{'type=bottom':ref(n),'type=top':ref(n+'_top'),'type=double':ref(src)})
            drops(n,entry(n,functions=[{'function':'minecraft:set_count','count':2,'conditions':[prop(n,type='double')]}]))
        else:
            for k in ['post','side','side_tall','inventory']:parent(n+'_'+k,('template_wall_'+k if k!='inventory' else 'wall_inventory'),wall=B+src)
            icon(n,n+'_inventory');parts=[{'when':{'up':'true'},'apply':ref(n+'_post')}]
            for i,d in enumerate(DIR):
                for h in ['low','tall']:parts.append({'when':{d:h},'apply':ref(n+'_side'+('_tall' if h=='tall' else ''),90*i,0,True)})
            state(n,parts=parts)

stick='minecraft:stick'
for part,zh in [('door','门'),('trapdoor','活板门'),('fence','栅栏'),('fence_gate','栅栏门'),('button','按钮'),('pressure_plate','压力板'),('sign','告示牌'),('hanging_sign','悬挂式告示牌'),('wall_sign','墙上告示牌'),('wall_hanging_sign','墙上悬挂式告示牌')]:
    n='peach_'+part
    block(n,'桃木'+zh,tool='axe',item=not part.startswith('wall_'))
    if 'sign' in part:
        model(n,{'textures':{'particle':B+plank}});state(n)
        if not part.startswith('wall_'): icon(n)
        tag({'sign':'standing_signs','wall_sign':'wall_signs','hanging_sign':'ceiling_hanging_signs','wall_hanging_sign':'wall_hanging_signs'}[part],[n],False)
        continue
    tag('fence_gates' if part=='fence_gate' else 'wooden_'+part+'s',[n])
    variants={}
    if part=='fence':
        for k in ['post','side','inventory']: parent(n+'_'+k,'fence_'+k,texture=B+plank)
        state(n,parts=[{'apply':ref(n+'_post')}]+[{'when':{d:'true'},'apply':ref(n+'_side',90*i,0,True)} for i,d in enumerate(DIR)])
        icon(n,n+'_inventory');continue
    if part=='button':
        for k in ['','_pressed','_inventory']:parent(n+k,'button'+k,texture=B+plank)
        icon(n,n+'_inventory')
    if part=='door':
        icon(n);drops(n,entry(n,prop(n,half='lower')))
    for i,d in enumerate(DIR):
        for p in ['false','true']:
            on=p=='true';key='facing='+d
            if part=='button':
                for face,x in [('floor',0),('wall',90),('ceiling',180)]:
                    variants[f'face={face},{key},powered={p}']=ref(n+('_pressed' if on else ''),i*90+(180 if x==180 else 0),x,x==90)
            if part=='pressure_plate':
                suffix='_down' if on else ''
                parent(n+suffix,part+(suffix or '_up'),texture=B+plank);variants['powered='+p]=ref(n+suffix)
            if part=='fence_gate':
                for wall in ['true','false']:
                    k=('_wall' if wall=='true' else '')+('_open' if on else '')
                    parent(n+k,'template_fence_gate'+k,texture=B+plank)
                    variants[f'{key},in_wall={wall},open={p}']=ref(n+k,i*90+180,0,True)
            if part=='trapdoor':
                for half in ['bottom','top']:
                    k='open' if on else half;flip=on and half=='top'
                    model(n+'_'+k,{'parent':'minecraft:block/template_orientable_trapdoor_'+k,'render_type':'minecraft:cutout','textures':{'texture':B+n}})
                    variants[f'{key},half={half},open={p}']=ref(n+'_'+k,i*90+180*flip,180*flip)
                icon(n,n+'_bottom')
            if part=='door':
                for half,hinge in product(['lower','upper'],['left','right']):
                    k=('bottom' if half=='lower' else 'top')+'_'+hinge+('_open' if on else '')
                    model(n+'_'+k,{'parent':'minecraft:block/door_'+k,'render_type':'minecraft:cutout','textures':{'top':B+n+'_top','bottom':B+n+'_bottom'}})
                    variants[f'{key},half={half},hinge={hinge},open={p}']=ref(n+'_'+k,i*90-90+on*(90 if hinge=='left' else -90))
    state(n,variants)
tags['item','signs'].append(mid('peach_sign'));tags['item','hanging_signs'].append(mid('peach_hanging_sign'))
shaped('peach_fence',3,'asa/asa',plank,stick);shaped('peach_fence_gate',1,'sas/sas',stick,plank)
shaped('peach_door',3,'aa/aa/aa',plank);shaped('peach_trapdoor',2,'aaa/aaa',plank)
shaped('peach_sign',3,'aaa/aaa/ s ',plank,stick);shaped('peach_hanging_sign',6,'c c/aaa/aaa','minecraft:chain','stripped_peach_log')
mix('peach_button',1,plank);shaped('peach_pressure_plate',1,'aa',plank)

for n,zh in [('peach_boat','桃木船'),('peach_chest_boat','桃木运输船')]:
    item(n,zh);tags['item','chest_boats' if 'chest' in n else 'boats'].append(mid(n))
shaped('peach_boat',1,'a a/aaa',plank);mix('peach_chest_boat',1,'peach_boat','minecraft:chest')
n='peach_lantern'; block(n,'桃木灯笼',tool='axe'); mix(n,2,*[plank]*4,'minecraft:lantern')
for on in [False,True]:
    pieces=[box((4,4,4,12,13,12),'paper'),box((3,3,3,13,4,13)),box((3,13,3,13,14,13)),
            box((7,14,7,9,16,9)),box((7,0,7,9,3,9),'tassel')]
    for x,z in product([3.5,11.5],repeat=2):pieces.append(box((x,4,z,x+1,13,z+1)))
    solid(n if on else n+'_off',B+'peach_timber',pieces,False,paper=B+('paper_lit' if on else 'paper_off'),tassel=B+'lacquer')
solid(n+'_mount',B+'peach_timber',[box((7,14,0,9,16,7)),box((6,11,0,10,14,1))])
state(n,parts=[{'when':{'OR':[{'powered':'true'},{'manual':'true'}]},'apply':ref(n)},
               {'when':{'powered':'false','manual':'false'},'apply':ref(n+'_off')}]+
              [{'when':{'support':d},'apply':ref(n+'_mount',90*i)} for i,d in enumerate(DIR)])

for wood,zh in woods.items():
    names=[wood+'_'+style+'_lattice' for style in ('meander','dragon')]
    src=plank if wood=='peach' else 'minecraft:'+wood+'_planks'

    for idx,n in enumerate(names):
        block(n,zh+['回纹','龙纹'][idx]+'窗格',tool='axe'); mix(n,1,names[1-idx])
        if idx==0:shaped(n,4,'sps/ s /sps',stick,src)
        make_lattice(ROOT,T,wood,n,idx)
        # Preserve the circular motif on corner arms by giving it a square opening.
        side=B+('peach_planks' if wood=='peach' else wood+'_frame')
        for suffix,x0,x1 in [('',0,16),('_arm',8,16)]:
            inset=4 if idx==1 and suffix else 0
            pieces=[box((x0,inset,7.4,x1,16-inset,8.6),'tex',[0,0,16,16],['north','south'])]
            if inset:
                for y in [3,12]: pieces.append(box((x0+1,y,7,x1-1,y+1,9),'frame'))
            for b in [(x0,0,7,x1,1,9),(x0,15,7,x1,16,9),(x0,1,7,x0+1,15,9),(x1-1,1,7,x1,15,9)]:pieces.append(box(b,'frame'))
            solid(n+suffix,B+n,pieces,True,frame=side)
        parts=[]
        for flags in product([False,True],repeat=4):
            cond={d:str(v).lower() for d,v in zip(DIR,flags)}
            z=flags[0] or flags[2];x=flags[1] or flags[3]
            if z and x:
                for i,on in enumerate(flags):
                    if on:parts.append({'when':cond,'apply':ref(n+'_arm',i*90-90)})
            elif z or x: parts.append({'when':cond,'apply':ref(n,90 if z else 0)})
            else:
                for axis in ['true','false']:parts.append({'when':dict(cond,along_x=axis),'apply':ref(n,0 if axis=='true' else 90)})
        state(n,parts=parts)
        write(A/'models/item'/n,{'parent':'minecraft:item/generated','textures':{'layer0':B+n}})

for mat,zh in materials.items():
    for (kind,boxes),label,q in zip(TIMBER.items(),['柱','横梁','雕花横梁','斗拱','雀替','柱头'],[1,1,1,2,2,2]):
        n=mat+'_'+kind;block(n,zh+label,tool='axe');horizontal(n)
        solid(n,B+mat+'_timber',[box(b,'ornament' if kind in ['carved_beam','dougong','spandrel','capital'] and i==0 else 'tex') for i,b in enumerate(boxes)],ornament=B+mat+'_carving')
        if kind!='pillar': cut(n,q,mat+'_pillar')
        elif mat!='vermilion': cut(n,1,'stripped_peach_log' if mat=='peach' else 'minecraft:stripped_dark_oak_log')
stripped=[('minecraft:' if w!='peach' else NS+':')+'stripped_'+w+'_log' for w in woods if w!='bamboo']
tags['item',mid('stripped_overworld_logs')]=stripped
shaped('vermilion_pillar',8,'aaa/ada/aaa','#'+mid('stripped_overworld_logs'),'minecraft:red_dye')
for (n,boxes),label,q in zip(STONE.items(),'斜屋瓦 檐口瓦 飞檐 正脊 斜脊 瓦当 鸱吻 院墙墙帽 方形柱础 圆形柱础 青砖院墙'.split(),[2,2,1,2,2,4,1,2,1,1,1]):
    block(n,label);horizontal(n)
    solid(n,B+('bluestone' if 'base' in n else 'roof_tiles'),[box(b,'brick' if n=='courtyard_wall' and i==0 else 'tex') for i,b in enumerate(boxes)],brick=B+'blue_bricks')
    if n=='courtyard_wall':mix(n,1,'wall_cap','blue_brick_wall')
    else:cut(n,q,'bluestone' if 'base' in n else 'roof_tiles')

# Ore loot has an exact +1 per Fortune level, with Silk Touch taking precedence.
for n,zh in [('cinnabar_ore','朱砂矿石'),('deepslate_cinnabar_ore','深层朱砂矿石'),('cinnabar_cluster','朱砂晶簇')]:
    block(n,zh)
    if n.endswith('cluster'):
        pieces=[]
        for x,z,w,h in [(5,6,5,10),(2,3,4,6),(10,4,3,8),(9,10,4,5),(4,11,3,4)]:
            pieces.extend([box((x,0,z,x+w,h-1,z+w),'tex',[0,0,16,16]),box((x+.6,h-1,z+.6,x+w-.6,h,z+w-.6),'tip')])
        solid(n,B+'crystal',pieces,tip=B+'crystal_tip')
        state(n,{'facing='+d:ref(n,i*90,90) for i,d in enumerate(DIR)}|{'facing=up':ref(n),'facing=down':ref(n,0,180)})
        drops(n,entry(n,silk),entry('cinnabar',functions=[count(2,4)]))
    else:
        pieces=[box((0,0,0,16,16,16))]
        for d in DIR+['up','down']:pieces[0]['faces'][d]['cullface']=d
        for bounds in [(3,8,-.6,6,10,0),(7,13,16,9,15,16.6),(-.6,7,4,0,10,6),(16,4,8,16.6,6,10),(4,16,6,7,16.8,9),(11,-.45,4,13,0,6)]:
            a=list(bounds)
            for k in range(3):
                if a[k]==16 and a[k+3]==16:a[k+3]=16.55
            pieces.append(box(a,'ore',[0,0,16,16]))
        solid(n,B+n,pieces,ore=B+'crystal');state(n)
        options=[entry(n,silk)]
        for level in [3,2,1]:
            condition={'condition':'minecraft:match_tool','predicate':{'predicates':{'minecraft:enchantments':[{'enchantments':'minecraft:fortune','levels':{'min':level}}]}}}
            options.append(entry('cinnabar',condition,functions=[count(1+level,2+level)]))
        drops(n,*options,entry('cinnabar',functions=[count(1,2)]))
        tag('needs_iron_tool',[n],False);tag('c:ores/cinnabar',[n]);tag('c:ores',[n])

crop='glutinous_rice_crop'; rice='glutinous_rice'
block(crop,'糯稻','Glutinous Rice Crop',None,False)
for i in range(8):
    n=crop+'_'+str(i)
    model(n,{'parent':'minecraft:block/cross','render_type':'minecraft:cutout','textures':{'cross':B+n}})
state(crop,{f'age={i}':ref(crop+'_'+str(i)) for i in range(8)})
drops(crop,entry(rice,prop(crop,age='7'),functions=[count(2,4)]),entry(rice));tag('crops',[crop],False)
tags['item','c:crops/rice']=[mid(rice)];tags['item','c:seeds/rice']=[mid(rice)]

# Incense and bronze ritual vessels. The fire tips are separate, so partially lit batches remain visible.
block('incense','香','Incense',None);icon('incense')
mix('incense',4,'minecraft:paper',stick,stick)
drops('incense',entry('incense',prop('incense',burning='0')))
for lit in [False,True]:
    pieces=[]
    for x,z in [(6,8),(8,7),(10,8)]:
        pieces.extend([box((x-.3,0,z-.3,x+.3,3,z+.3),'foot'),box((x-.3,3,z-.3,x+.3,9,z+.3)),box((x-.3,9,z-.3,x+.3,9.6,z+.3),'tip')])
    solid('incense'+('_lit' if lit else ''),B+'sandalwood',pieces,foot=B+'lacquer',tip=B+('ember' if lit else 'sandalwood'))
state('incense',parts=[{'when':{'burning':'0'},'apply':ref('incense')},{'when':{'burning':'1|2|3|4'},'apply':ref('incense_lit')}])
for cap,n,zh in [(3,'round_bronze_ding','三足圆鼎'),(4,'square_bronze_ding','四足方鼎')]:
    block(n,zh);moss='minecraft:mossy_cobblestone';copper='minecraft:copper_block'
    if cap==3:shaped(n,1,' m /mcm/ m ',moss,copper)
    else:shaped(n,1,'imi/mcm/imi','minecraft:copper_ingot',moss,copper)
    feet=[(4,5),(12,5),(8,12)] if cap==3 else list(product([3,13],repeat=2))
    pieces=[]
    for x,z in feet:
        pieces.extend([box((x-1.25,0,z-1.25,x+1.25,5,z+1.25)),box((x-1.5,.4,z-1.5,x+1.5,1.4,z+1.5),'rim')])
    # Four straight and four diagonal panels make a hollow, flared octagonal bowl.
    # The slightly different cap heights avoid coplanar faces at the joins.
    if cap==3:
        pieces.append(box((3.5,4,3.5,12.5,6,12.5)))
        for angle in [0,45]:
            for depth,width,low,high,tex in [(6.7,2.79,5,11,'mask'),(7.25,3.02,11,12,'rim')]:
                lo,hi=8-width,8+width
                for x,z,xx,zz in [(lo,8-depth,hi,3),(lo,13,hi,8+depth),(8-depth,lo,3,hi),(13,lo,8+depth,hi)]:
                    panel=box((x,low-.02*(angle>0),z,xx,high+.02*(angle>0),zz),tex,[0,0,16,16])
                    if angle: panel['rotation']={'axis':'y','origin':[8,8,8],'angle':angle}
                    pieces.append(panel)
        ash=[box((3.5,6,3.5,12.5,8,12.5)),dict(box((3.5,6,3.5,12.5,7.98,12.5)),rotation={'axis':'y','origin':[8,8,8],'angle':45})]
    else:
        pieces.append(box((2,4,2,14,6,14)))
        for a,b,c,d,e,f in [(1,5,1,15,11,2),(1,5,14,15,11,15),(1,5,2,2,11,14),(14,5,2,15,11,14)]:
            pieces.append(box((a,b,c,d,e,f),'mask',[0,0,16,16]))
            pieces.append(box((a-.25,11,c-.25 if a==1 and d==15 else c+.25,d+.25,12,f+.25 if a==1 and d==15 else f-.25),'rim'))
        ash=[box((2.1,6,2.1,13.9,8,13.9))]
    for x in [1,13.5]:
        pieces.extend([box((x,12,z,x+1.5,15,z+1.25),'rim') for z in [5,9.75]])
        pieces.append(box((x,15,5,x+1.5,16,11),'rim'))
    solid(n,B+'bronze',pieces,mask=B+'taotie',rim=B+'bronze_rim')
    solid(n+'_ash',B+'ash',ash)
    parts=[{'apply':ref(n)},{'when':{'ash_layer':'true'},'apply':ref(n+'_ash')}]
    for j in range(1,cap+1):
        x=8+2*(j-(cap+1)/2);z=7.5+j%2
        s=n+'_'+str(j)
        solid(s,B+'sandalwood',[box((x-.28,8,z-.28,x+.28,12,z+.28),'foot'),box((x-.28,12,z-.28,x+.28,19,z+.28))],foot=B+'lacquer')
        solid(s+'_fire',B+'ember',[box((x-.36,19,z-.36,x+.36,19.8,z+.36),uv=[0,0,16,16])])
        values='|'.join(map(str,range(j,5)))
        parts.extend([{'when':{'sticks':values},'apply':ref(s)},{'when':{'burning':values},'apply':ref(s+'_fire')}])
    state(n,parts=parts)

# Datapack features use a single chunk origin, with per-biome placement filters.
def provider(n):return {'type':'minecraft:simple_state_provider','state':{'Name':namespaced(n)}}
peach_config=dict(decorators=[],dirt_provider=provider('minecraft:dirt'),foliage_provider=provider('peach_leaves'),trunk_provider=provider('peach_log'),
    ignore_vines=True,force_dirt=False,minimum_size=dict(type='minecraft:two_layers_feature_size',limit=1,lower_size=0,upper_size=2),
    foliage_placer=dict(type='minecraft:cherry_foliage_placer',height=4,radius=3,offset=0,corner_hole_chance=.16,wide_bottom_layer_hole_chance=.12,hanging_leaves_chance=.14,hanging_leaves_extension_chance=.2),
    trunk_placer=dict(type='minecraft:cherry_trunk_placer',base_height=4,height_rand_a=1,height_rand_b=1,
        branch_count=dict(type='minecraft:weighted_list',distribution=[dict(data=i,weight=1) for i in [1,2]]),
        branch_end_offset_from_top=-1,
        branch_horizontal_length=dict(type='minecraft:uniform',min_inclusive=2,max_inclusive=3),
        branch_start_offset_from_top=dict(min_inclusive=-3,max_inclusive=-2)))
write(D/'worldgen/configured_feature/peach_tree',dict(type='minecraft:tree',config=peach_config))
for n in ['wild_peach','cinnabar_veins','cinnabar_outcrop']:
    tree=n=='wild_peach'
    write(D/'worldgen/configured_feature'/n,dict(type=mid(n),config={}))
    write(D/'worldgen/placed_feature'/n,dict(feature=mid(n),placement=[{'type':'minecraft:biome'}] if not tree else [{'type':'minecraft:heightmap','heightmap':'MOTION_BLOCKING_NO_LEAVES'},{'type':'minecraft:biome'}]))
    biomes=['minecraft:'+s for s in 'plains sunflower_plains forest birch_forest flower_forest meadow cherry_grove'.split()] if tree else '#minecraft:is_overworld'
    write(D/'neoforge/biome_modifier'/n,dict(type='neoforge:add_features',biomes=biomes,features=mid(n),step='vegetal_decoration' if tree else 'underground_ores'))
# The same milestone also grants a handbook to existing phase-one players.
tags['item',mid('handbook_materials')]=[mid(k) for k in logs+[plank,'cinnabar',rice]]
write(D/'advancement/first_material',{'criteria':{'obtained':{'trigger':'minecraft:inventory_changed','conditions':{'items':[{'items':'#'+mid('handbook_materials')}]}}}})
from fuzhou import artwork, guide
artwork(T)
guide(A,D,write,mid)
for n,zh in [('spirit_ink','灵墨'),('black_dog_blood','黑狗血'),('chicken_blood','鸡血'),('talisman_brush','符笔'),
             ('talisman_paper','符纸'),('sealing_talisman','镇尸符'),('explosive_talisman','爆炸符')]: item(n,zh)
item('black_dog_spawn_egg','黑狗刷怪蛋')
write(A/'models/item/black_dog_spawn_egg',{'parent':'minecraft:item/template_spawn_egg'})
block('talisman_table','制符台');state('talisman_table')
solid('talisman_table', B+'meander_stone_bricks', [box((1,0,1,15,2,15),'base'),box((2,2,2,14,12,14)),
      box((1,11,1,15,12,15),'trim'),box((0,12,0,16,15,16),'base'),box((0,15,0,16,16,16),'top')],
      top=B+'talisman_desk',base=B+'polished_bluestone',trim=B+'bronze_rim')
shaped('talisman_paper',4,'pyp','minecraft:paper','minecraft:yellow_dye')
shaped('talisman_table',1,'s s/ r /s s','minecraft:stone_bricks','minecraft:red_carpet')
mix('talisman_brush',1,'minecraft:stick','minecraft:feather','minecraft:ink_sac')
mix('spirit_ink',2,'cinnabar','cinnabar','minecraft:charcoal','chicken_blood')
write(D/'recipe/minsu_zhiguai',{'type':'minecraft:crafting_shapeless','ingredients':[ing(n) for n in ['minecraft:book','cinnabar','talisman_paper']],
      'result':{'id':'patchouli:guide_book','components':{'patchouli:book':mid('minsu_zhiguai')}}})
for n,extra in [('sealing_talisman','black_dog_blood'),('explosive_talisman','minecraft:gunpowder')]:
    write(D/'recipe'/n,dict(type=mid('fuzhou_crafting'),catalyst=ing(extra),result=dict(id=mid(n))))
from qing import generate_qing
generate_qing(A,T,write)
item('copper_coin','铜钱');item('qing_zombie_spawn_egg','清朝僵尸刷怪蛋')
tr('entity.'+NS+'.qing_zombie','清朝僵尸','Qing Zombie')
write(A/'models/item/qing_zombie_spawn_egg',{'parent':'minecraft:item/template_spawn_egg'})
tags['item',mid('handbook_materials')].append(mid('copper_coin'))
tags['entity_type',mid('zombie_like')]=['minecraft:'+k for k in ['zombie','zombie_villager','husk','drowned']]+[mid('qing_zombie')]
tags['entity_type','undead'].append(mid('qing_zombie'))
write(D/'neoforge/biome_modifier/qing_zombie',dict(type='neoforge:add_spawns',
    biomes=['minecraft:'+b for b in ['plains','sunflower_plains','forest','birch_forest','taiga','meadow']],
    spawners=[dict(type=mid('qing_zombie'),weight=3,minCount=1,maxCount=2)]))
bonus={'function':'minecraft:enchanted_count_increase','enchantment':'minecraft:looting','count':{'type':'minecraft:uniform','min':0,'max':1}}
write(D/'loot_table/entities/qing_zombie',dict(type='minecraft:entity',pools=[
    dict(rolls=1,entries=[entry('copper_coin',functions=[count(1,3),bonus])]),
    dict(rolls=1,conditions=[dict(condition='minecraft:random_chance',chance=.5)],
         entries=[dict(type='minecraft:item',name='minecraft:rotten_flesh',functions=[count(0,2)])])]))
tags['entity_type',mid('sealable')]=['#'+mid('zombie_like')]
write(D/'neoforge/biome_modifier/black_dog',dict(type='neoforge:add_spawns',
    biomes=['minecraft:'+b for b in ['plains','forest','birch_forest','taiga','meadow','cherry_grove']],
    spawners=[dict(type=mid('black_dog'),weight=8,minCount=1,maxCount=2)]))
for kind,n,zh,english in [('entity','black_dog','黑狗','Black Dog'),('entity','talisman_projectile','飞符','Flying Talisman'),
        ('effect','sealed','封印','Sealed'),('effect','fear','惊惧','Fear'),('book','name','民俗志怪','Folklore & Spirits'),
        ('book','intro','先采朱砂，用玻璃瓶收集鸡血，制成灵墨。备好符纸与符笔，在制符台描出第一张符。$(br2)镇尸符用黑狗血，爆炸符用火药。','Start with cinnabar and a bottle of chicken blood. Mix ink, dye paper, craft a brush and trace a pattern at the table.$(br2)Use black dog blood for a seal or gunpowder for a blast.')]:
    tr(kind+'.'+NS+'.'+n,zh,english)
for k,zh,english in [
    ('gift','已获《民俗志怪》，翻开手册学习制符。','Open Folklore & Spirits to learn your first talismans.'),
    ('portions','剩余 %s/4 瓶','%s/4 left'),('owner','仅限主人采集','Only the owner may collect blood.'),
    ('young','幼崽不能采血','Only adults can give blood.'),('health','生命过低，不能采血','Too little health to give blood.'),
    ('wait','还需等待 %s 秒','Wait %s seconds.'),('invalid','此物不受镇尸符所制','This creature cannot be sealed.'),
    ('no_post','此处不能张贴','Cannot post a talisman here.'),('slot0','符纸','Paper'),('slot1','灵墨','Ink'),
    ('slot2','黑狗血或火药','Blood or powder'),('slot3','符笔','Brush'),('trace','首次描绘','First tracing'),
    ('learned','已掌握','Mastered'),('coverage','覆盖 %s%%','Coverage %s%%'),('undo','撤销','Undo'),('clear','重画','Clear'),
    ('done','完成描绘','Finish'),('assist','开启辅助','Enable assist'),('assist_on','辅助已开启','Assist on'),
    ('need','请补齐材料','Fill all slots'),('limit','可制 %s 张','Up to %s'),('max','满','Max'),
    ('retry','检查偏离与缺笔','Check strokes'),('take','点击取走成品','Take result'),('hint','沿底稿描绘','Trace the guide')]:
    tr('fuzhou.'+NS+'.'+k,zh,english)
# The altar and escort bell are obtainable with the materials from the workshop.
from rites import artwork as rite_art, cues
rite_art(T)
cues(A/'sounds')
item('red_cord','红绳');item('corpse_residue','尸气残渣');item('peach_nail','桃木钉');item('escort_bell','赶尸铃','Procession Bell')
mix('red_cord',4,'minecraft:string','minecraft:red_dye');mix('peach_nail',4,'peach_planks','minecraft:iron_nugget')
shaped('escort_bell',1,' r /ccc/cgc','red_cord','minecraft:copper_ingot','minecraft:gold_nugget')
tags['entity_type',mid('escortable')]=['#'+mid('zombie_like')]
tags['entity_type',mid('coffinable')]=['#'+mid('zombie_like')]
for suffix in ['','_blessed']:
    key='escort_bell'+suffix
    pieces=[box(q,mat) for q,mat in [([7,11,7,9,16,9],'wood'),([6,13,6,10,14,10],'rim'),
            ([5,9,5,11,11,11],'body'),([4,4,4,12,9,12],'body'),([3,2,3,13,4,13],'rim'),
            ([4,1,4,12,2,12],'wood'),([7,0,7,9,1,9],'rim'),([3.8,7,3.8,12.2,8,12.2],'rim')]]
    if suffix:
        pieces.extend([box([5.5,11,5.5,10.5,12,10.5],'red'),box([10,9,6,14,11,8],'red'),
                       box([13,5,6,14,10,8],'red'),box([6.5,4.1,3.55,9.5,8.8,3.8],'rim'),box([7.5,5,3.4,8.5,8,3.55],'red')])
    base=dict(parent='minecraft:block/block',textures=dict(particle=B+'bell_bronze',body=B+'bell_bronze',rim=B+'bell_gilt',wood=B+'altar_wood',red=B+'altar_red'),elements=pieces,
        display={k:dict(rotation=[0,0,180],translation=[0,1,0],scale=[.72]*3) for k in ['firstperson_righthand','firstperson_lefthand','thirdperson_righthand','thirdperson_lefthand']})
    base['display']['fixed']=dict(scale=[1.15]*3)
    obj=dict(loader='neoforge:separate_transforms',base=base,perspectives=dict(gui={'parent':'minecraft:item/generated','textures':{'layer0':I+key}}))
    if not suffix: obj['overrides']=[dict(predicate={mid('blessed'):1},model=I+'escort_bell_blessed')]
    write(A/'models/item'/key,obj)
for wood,cnwood in [('peach','桃木'),('dark_oak','深色橡木')]:
    planks=(wood if wood=='peach' else 'minecraft:dark_oak')+'_planks'
    tex=(B if wood=='peach' else 'minecraft:block/')+wood+'_planks'
    for altar in [False,True]:
        n=wood+('_altar' if altar else '_long_table');block(n,cnwood+('供桌' if altar else '长案'),tool='axe')
        if altar: mix(n,1,wood+'_long_table',planks,planks,'minecraft:red_carpet')
        else: shaped(n,1,'xxx/xxx/s s',planks,'minecraft:stick')
        variants={}
        for i in range(3):
            parts=[box([0,12,0,16,14,16]),box([0,9,1,16,12,15],'trim'),box([0,10,0.8,16,11,15.2],'gold')]
            if altar: parts.extend([box([0,14,0,16,14.2,16],'red'),box([0,6,0,16,14,.6],'red'),box([0,6,-.1,16,7,.7],'gold'),
                                    box([6,8,-.2,10,12,0],'gold'),box([7,9,-.3,9,11,0],'red')])
            if i!=1 or not altar:
                x=11 if i==2 else 2
                for z in [2,11]:parts.extend([box([x,0,z,x+3,12,z+3]),box([x-.2,1,z-.2,x+3.2,2,z+3.2],'gold')])
                parts.append(box([x+.5,3,3,x+2.5,5,13],'trim'))
            name=n+'_'+str(i)
            solid(name,tex,parts,trim=B+'altar_wood',gold=B+'bell_gilt',red=B+'altar_red')
            for j,d in enumerate(DIR): variants[f'facing={d},part={i}']=ref(name,j*90)
        state(n,variants);icon(n,n+'_2')
block('ritual_candle','红烛','Ritual Candle',tool=None)
mix('ritual_candle',2,'minecraft:red_candle','red_cord');tags['block','candles'].append(mid('ritual_candle'))
state('ritual_candle',{f'candles={i},lit={str(lit).lower()}':dict(model='minecraft:block/red_candle_'+['one_candle','two_candles','three_candles','four_candles'][i-1]+('_lit' if lit else '')) for i in range(1,5) for lit in [True,False]})
write(A/'models/item/ritual_candle',{'parent':'minecraft:item/generated','textures':{'layer0':'minecraft:item/red_candle'}})
drops('ritual_candle',*[entry('ritual_candle',prop('ritual_candle',candles=str(i)),functions=[{'function':'minecraft:set_count','count':i}]) for i in range(1,5)])
tr('effect.'+NS+'.corpse_poison','尸毒','Corpse Poison')
sounds={}
for k,zh,eng in [('march','赶尸铃：起行','Procession starts'),('halt','赶尸铃：停步','Procession stops'),('renew','赶尸铃：续铃','Control renewed'),('dismiss','赶尸铃：解散','Procession dismissed'),('warning','赶尸铃：还剩十秒','Ten seconds left'),('lost','赶尸铃：队员失联','Follower lost')]:
    sub='subtitles.'+NS+'.bell_'+k
    tr(sub,zh,eng);sounds['bell_'+k]=dict(subtitle=sub,sounds=[mid('bell_'+k)])
write(A/'sounds',sounds)
for k,zh,eng in [
    ('blessed','已开光','Consecrated'),('unblessed','先在供桌为赶尸铃开光','Consecrate this bell at an altar first.'),
    ('bell_hint','短按停走，长按续铃，潜行长按解散','Tap to halt or follow. Hold to renew. Sneak and hold to dismiss.'),
    ('no_party','附近没有可响应的队员','No followers within reach.'),('no_member','先用镇尸符封印可编队的僵尸','Seal an eligible zombie first.'),
    ('foreign','只能移出自己的队员','You can only release your own followers.'),('full','队伍已满或等待接管','Party full or awaiting recovery.'),
    ('march','赶尸 · 跟随 %s 具　剩 %s 秒','Following · %s members · %s s'),('halt','赶尸 · 停步 %s 具　剩 %s 秒','Halted · %s members · %s s'),
    ('reclaim','原地等候 %s 具　%s 秒内摇铃接管','Waiting · %s members · ring within %s s'),('lost','　失联 %s 具　找回剩 %s 秒',' · %s lost · %s s to recover'),
    ('rite0','赶尸铃开光','Bless bell'),('rite1','驱除尸毒','Cure poison'),('rite2','驱除僵尸','Banish'),('incense','鼎中燃香','Lit incense'),
    ('begin','开始仪式','Begin'),('cancel','取消仪式','Cancel'),('target','目标　%s','Target  %s'),('target_missing','未找到目标','None in range'),
    ('change','切换目标','Next'),('complete','仪式完成','Ritual complete.'),('interrupted','仪式中止，未消耗材料','Interrupted. No materials spent.'),
    ('ok','齐备','OK'),('lack','缺少','Need'),('seconds','用时 %s 秒','%s seconds'),('back','返回','Back'),('layout','查看布置','Layout'),
    ('bounds','供桌中心向外三格，上下两格','Within 3 blocks across and 2 vertically'),
    ('layout_hint','在桌上分开放置材料。将香插入有灰的鼎中点燃。驱除还需点燃两支红烛。','Place materials on the table. Light incense in an ash-filled ding. Both purging rites also need two lit candles.')]:
    tr('fuzhou.'+NS+'.'+k,zh,eng)
for locale,zh in [('zh_cn',True),('en_us',False)]:
    pages=[dict(type='patchouli:text',text='在供桌上分别放好铜铃、两份朱砂和一张镇尸符。在附近有灰的鼎里点燃三支香。潜行空手右键供桌，确认开光。$(br2)用开光铃右键被封印的僵尸编队。短按空气停走，长按一秒续铃，潜行长按两秒解散。' if zh else 'Place a bell, two cinnabar and a sealing talisman on the altar. Light three incense sticks in a nearby ash-filled ding. Sneak and interact empty-handed to bless the bell.$(br2)Use it on a sealed zombie. Tap to start or halt. Hold one second to renew or sneak and hold two to dismiss.'),
        dict(type='patchouli:crafting',recipe=mid('red_cord'),recipe2=mid('escort_bell')),
        dict(type='patchouli:crafting',recipe=mid('peach_long_table'),recipe2=mid('peach_altar')),
        dict(type='patchouli:text',text='超过二十四格会失联，十五秒内靠近并摇铃找回。离线、死亡或换维度后有六十秒接管。解散后仍有十秒封印。$(br2)清朝僵尸可能传染尸毒。吃糯米可暂缓十五秒。在法坛点燃两支红烛，按提示放入供品可驱毒或驱除僵尸。' if zh else 'Beyond 24 blocks, approach and ring within 15 seconds. Recover within 60 seconds of leaving, dying or changing dimensions. Dismissed followers remain sealed for 10 seconds.$(br2)Rice suppresses corpse poison for 15 seconds. Light two candles and follow the altar instructions to cure or banish.')]
    write(A/'patchouli_books/minsu_zhiguai'/locale/'entries/escort_bell',dict(name='开光与赶尸' if zh else 'The Procession',category=mid('basics'),icon=mid('escort_bell'),sortnum=4,pages=pages))
for (kind,k),values in tags.items():
    ns,key=k.split(':') if ':' in k else ('minecraft',k)
    write(R/'data'/ns/'tags'/kind/key,dict(replace=False,values=values))
write(A/'lang/zh_cn',cn);write(A/'lang/en_us',en)
print(f'{len(blocks)} blocks, {len(items)} items, {len(recipes)} recipes, {len(cn)} translations per locale')

# Extend the base translations, sounds and block tags.
import mortuary
mortuary.generate()
import economy
economy.generate()
import shrine
shrine.generate()
import temple
temple.generate()
import graves
graves.generate()

import scrolls
scrolls.generate()
import spirits
spirits.generate()
import paper_dolls
paper_dolls.generate()

import king
king.generate()

import relics
relics.generate()

import ornaments
ornaments.generate()

import wildlife
wildlife.generate()
import garments
garments.generate()

import household_lights
household_lights.generate()

import spring_paper
spring_paper.generate()

import red_packets
red_packets.generate()

import firecrackers
firecrackers.generate()

import door_wards
door_wards.generate()

import nian
nian.generate()

import zhongyuan
zhongyuan.generate()

import field_tools
field_tools.generate()

import weapon_racks
weapon_racks.generate()

import furniture
furniture.generate()

import storage_furniture
storage_furniture.generate()

import canopy_beds
canopy_beds.generate()

import folding_screens
folding_screens.generate()

import long_tables
long_tables.generate()

import wall_decor
wall_decor.generate()

import courtyard
courtyard.generate()

import pottery
pottery.generate()

import garden_decor
garden_decor.generate()

import candle_stand
candle_stand.generate()

import festive_hangings
festive_hangings.generate()
