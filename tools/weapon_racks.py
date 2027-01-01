"""Six static weapon racks, survival recipes and bilingual display guide."""
from copy import deepcopy
from PIL import Image, ImageDraw
from mortuary import A,D,M,V,write
from relics import part
from wildlife import tag,shapeless,localize
from inventory_display import fitted_gui

B=M+'block/'
KINDS=[('horizontal','横式刀剑架','Horizontal Sword Rack'),('upright','立式兵器架','Upright Weapon Rack'),('wall','壁挂刀剑架','Wall Sword Rack')]

def geometry(kind):
    pieces=[]
    def add(bounds,texture='wood'):pieces.append(part(bounds[:3],bounds[3:],texture))
    if kind=='horizontal':
        for x in [2,12]:
            add([x,0,3,x+2,2,13]);add([x+.35,2,8,x+1.65,13,10]);
            for y in [4.4,9.8]:
                add([x+.1,y,4.1,x+1.9,y+1.1,9],'iron');add([x+.1,y,3.9,x+1.9,y+2.3,4.7],'iron')
        add([2,2,8,14,3.8,10],'carving');add([2,11,8,14,12.5,10],'carving')
    elif kind=='upright':
        add([.5,0,4,15.5,2.5,12]);add([1,2.5,5,15,3.4,11],'carving')
        for x in [.8,13.5]:
            add([x,2.5,8,x+1.7,28,10]);add([x-.3,27,7.7,x+2,29,10.3],'carving')
        for y in [10,22,26]:add([1.4,y,8.1,14.6,y+1.7,9.9],'carving')
        for x in [2.1,5.7,9.3,12.9]:
            add([x-.6,3.4,5.4,x+.8,4.1,7.5],'iron');add([x-.6,22,5.4,x+.8,22.8,8.8],'iron')
            add([x-.6,22,5,x+.8,24,5.7],'iron')
    else:
        add([1,4,14,15,12,15.8],'carving');add([1.7,4.7,13.7,14.3,11.3,14.1])
        for x in [3,11]:
            add([x,5.4,11.2,x+2,6.5,14.2],'iron');add([x,5.4,10.8,x+2,8.4,11.6],'iron')
    return pieces

def models():
    im=Image.new('RGB',(16,16));p=ImageDraw.Draw(im)
    for x in range(16):
        for y in range(16):
            n=(x*7+y*3)%13;p.point((x,y),(67+n,68+n,62+n))
    p.line((0,0,15,0),fill='#b6aa85');im.save(A/'textures/block/rack_iron.png')
    for wood,_,_ in [('peach','桃木','Peachwood'),('dark_oak','深色橡木','Dark Oak')]:
        tex=dict(wood=B+wood+'_timber',carving=B+wood+'_carving',iron=B+'rack_iron',particle=B+wood+'_timber')
        for kind,_,_ in KINDS:
            name=wood+'_'+kind+'_weapon_rack';parts=geometry(kind)
            def model(elements,inventory=False):
                result=dict(parent=V+'block/block',textures=tex,elements=elements)
                if inventory:
                    size=.42 if kind=='upright' else .75
                    gui=fitted_gui(elements,[25,225,0],size) if kind=='wall' else dict(rotation=[25,225,0],translation=[0,-3 if kind=='upright' else 0,0],scale=[size]*3)
                    result['display']=dict(gui=gui,
                        ground=dict(translation=[0,3,0],scale=[.25]*3),fixed=dict(scale=[.5]*3),thirdperson_righthand=dict(rotation=[75,45,0],translation=[0,2.5,0],scale=[.35]*3))
                return result
            variants={}
            for half in (['lower','upper'] if kind=='upright' else ['']):
                elements=[]
                for original in parts:
                    e=deepcopy(original);low,high=(0,16) if half!='upper' else (16,32)
                    if e['to'][1]<=low or e['from'][1]>=high:continue
                    e['from'][1]=max(low,e['from'][1])-low;e['to'][1]=min(high,e['to'][1])-low;elements.append(e)
                suffix='_'+half if half else ''
                write(A/f'models/block/{name}{suffix}.json',model(elements))
                for i,d in enumerate(['north','east','south','west']):
                    key='facing='+d+(',half='+half if half else '')
                    variants[key]=dict(model=B+name+suffix,**({'y':i*90} if i else {}))
            write(A/f'blockstates/{name}.json',dict(variants=variants))
            write(A/f'models/block/{name}_inventory.json',model(parts,True))
            write(A/f'models/item/{name}.json',dict(parent=B+name+'_inventory'))

def resources():
    names=[];labels={}
    for wood,zh,en in [('peach','桃木','Peachwood'),('dark_oak','深色橡木','Dark Oak')]:
        planks=(M if wood=='peach' else V)+wood+'_planks'
        for kind,cn,eng in KINDS:
            name=wood+'_'+kind+'_weapon_rack';names.append(name);labels['block.'+name]=(zh+cn,en+' '+eng)
            count={'horizontal':3,'upright':4,'wall':2}[kind]
            ingredients=[planks]*count+[V+'stick']*({'horizontal':2,'upright':4,'wall':0}[kind])+[V+('iron_ingot' if kind=='upright' else 'iron_nugget')]* (1 if kind=='upright' else 2)
            shapeless(name,1,ingredients)
            write(D/f'loot_table/blocks/{name}.json',dict(type=V+'block',pools=[dict(rolls=1,entries=[dict(type=V+'item',name=M+name)])],functions=[dict(function=V+'explosion_decay')]))
    tag('block','mineable/axe',names)
    write(D/'tags/item/display_weapons.json',dict(replace=False,values=['#minecraft:swords','#minecraft:axes',V+'bow',V+'crossbow',V+'trident',V+'mace']))
    labels.update({'fuzhou.rack_weapons_only':('这里只能展示刀剑、斧、弓弩、三叉戟和重锤','Display swords, axes, bows, crossbows, tridents or maces here'),
        'fuzhou.rack_occupied':('这个位置已有武器，请先空手取回','This position is occupied; retrieve its weapon with an empty hand')})
    localize(labels)
    for locale,i in [('zh_cn',0),('en_us',1)]:
        pages=[dict(type='patchouli:text',title=['刀剑陈设','Weapons on Display'][i],text=[
            '横式刀剑架可放两把，按上、下层分别取放。立式兵器架占两格高，有四个横向位置，点击上半部也能存取同一底座。壁挂架横放一把，只能挂在坚固墙面。$(br2)普通右键放一把，空手右键取回所指位置。已有武器不会被替换。',
            'Horizontal racks hold two weapons, one on each tier. Upright racks stand two blocks tall and have four positions across their width; either half accesses the same foot. Wall racks hold one weapon horizontally on a solid wall.$(br2)Use to insert one weapon; use with an empty hand to retrieve the indicated position. Occupied slots are never replaced.'][i]),
            dict(type='patchouli:text',text=[
            '两种木材均可制作三类架子，配方可在工作台任意排列。接受桃木剑、铜钱剑、绣春刀及原版剑、斧、弓弩、三叉戟和重锤；数据包可扩展 display_weapons 物品标签。$(br2)保留耐久、附魔、名称与开光状态。拆任一半或移除承托均只回收一件架子，武器完整返还一次。家具向所有玩家共享，操作沿用领地交互检查。空闲时不扫描、不计时，不生成展示实体。',
            'All three forms are available in peachwood and dark oak, using shapeless workbench recipes. They accept ritual swords, Xiuchun sabers and vanilla swords, axes, bows, crossbows, tridents and maces. Data packs can extend the display_weapons item tag.$(br2)Durability, enchantments, names and consecration persist. Breaking either half or removing support returns one rack and its weapons once. Racks are shared and respect interaction checks. Idle racks have no ticking, scans or display entities.'][i]) ]
        for kind,_,_ in KINDS:pages.append(dict(type='patchouli:crafting',recipe=M+'peach_'+kind+'_weapon_rack',recipe2=M+'dark_oak_'+kind+'_weapon_rack'))
        write(A/f'patchouli_books/minsu_zhiguai/{locale}/entries/weapon_racks.json',dict(name=['刀剑陈设','Weapon Racks'][i],category=M+'basics',icon=M+'peach_upright_weapon_rack',sortnum=28,pages=pages))

def generate():models();resources()
if __name__=='__main__':generate()
