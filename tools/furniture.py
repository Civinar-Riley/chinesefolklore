"""Peachwood and dark-oak square tables, two-place benches and armchairs."""
from copy import deepcopy
from mortuary import A,D,M,V,write
from relics import part
from wildlife import tag,shapeless,localize

B=M+'block/'
KINDS=[('square_table','方桌','Square Table'),('bench','长凳','Bench'),('armchair','太师椅','Armchair')]
WOODS=[('peach','桃木','Peachwood'),('dark_oak','深色橡木','Dark Oak')]

def geometry(kind):
    pieces=[]
    def add(a,b,tex='wood'):pieces.append(part(a,b,tex))
    if kind=='square_table':
        add([0,12,0],[16,14,16]);add([1,10,1],[15,12,15],'carving')
        for x in [1.5,12.5]:
            for z in [1.5,12.5]:
                add([x,0,z],[x+2,12,z+2]);add([x-.2,.7,z-.2],[x+2.2,1.4,z+2.2],'carving')
        for z in [2,12.5]:add([3,3,z],[13,4, z+1.5])
        for x in [2,12.5]:add([x,3,3],[x+1.5,4,13])
    elif kind=='bench':
        add([0,6.5,2.5],[32,8,13.5]);add([.5,5.5,3],[31.5,6.5,13],'carving')
        for x in [2,28]:
            for z in [4,10]:add([x,0,z],[x+2,6.5,z+2])
            add([x,1.5,4],[x+2,2.5,12],'carving')
        for z in [4.5,10]:add([3,2,z],[29,3,z+1.5])
    else:
        add([1,6.5,1],[15,8,14]);add([2,5,2],[14,6.5,13],'carving')
        for x in [2,12]:
            for z in [2,11]:add([x,0,z],[x+2,6.5,z+2])
            add([x,2,3],[x+2,3,12]);add([x,8,3],[x+1.5,12,4.5]);add([x-1,11,2],[x+2,12.5,14],'carving')
        for x in [1.5,12.5]:add([x,8,12],[x+2,27,14.5])
        add([1,26,11.5],[15,28.5,15],'carving');add([3.5,13,12.5],[12.5,15,14])
        add([4,15,12.7],[12,25,13.7],'carving');add([5,16,12.4],[11,24,12.9]);add([6,19,12.1],[10,21,12.5],'carving')
    return pieces

def models():
    for wood,_,_ in WOODS:
        textures=dict(wood=B+wood+'_timber',carving=B+wood+'_carving',particle=B+wood+'_timber')
        for kind,_,_ in KINDS:
            name=wood+'_'+kind;parts=geometry(kind);variants={}
            def model(elements,inventory=False):
                result=dict(parent=V+'block/block',textures=textures,elements=elements)
                if inventory:
                    scale={'square_table':.7,'bench':.47,'armchair':.44}[kind]
                    result['display']=dict(gui=dict(rotation=[25,225,0],translation=[-3.5 if kind=='bench' else 0,-3 if kind=='armchair' else 0,0],scale=[scale]*3),ground=dict(translation=[0,3,0],scale=[.23]*3),fixed=dict(scale=[.45]*3))
                return result
            for section in ([0] if kind=='square_table' else [0,1]):
                elements=[];axis=0 if kind=='bench' else 1;low=section*16;high=low+16
                for original in parts:
                    e=deepcopy(original)
                    if kind!='square_table':
                        if e['to'][axis]<=low or e['from'][axis]>=high:continue
                        e['from'][axis]=max(low,e['from'][axis])-low;e['to'][axis]=min(high,e['to'][axis])-low
                    elements.append(e)
                suffix='' if kind=='square_table' else '_'+str(section)
                write(A/f'models/block/{name}{suffix}.json',model(elements))
                for i,d in enumerate(['north','east','south','west']):
                    key='facing='+d+('' if kind=='square_table' else ',part='+str(section))
                    variants[key]=dict(model=B+name+suffix,**({'y':i*90} if i else {}))
            write(A/f'blockstates/{name}.json',dict(variants=variants))
            write(A/f'models/block/{name}_inventory.json',model(parts,True))
            write(A/f'models/item/{name}.json',dict(parent=B+name+'_inventory'))

def resources():
    names=[];labels={}
    for wood,zh,en in WOODS:
        planks=(M if wood=='peach' else V)+wood+'_planks'
        for kind,cn,eng in KINDS:
            name=wood+'_'+kind;names.append(name);labels['block.'+name]=(zh+cn,en+' '+eng)
            count,sticks={'square_table':(3,4),'bench':(3,2),'armchair':(5,3)}[kind]
            shapeless(name,1,[planks]*count+[V+'stick']*sticks)
            write(D/f'loot_table/blocks/{name}.json',dict(type=V+'block',pools=[dict(rolls=1,entries=[dict(type=V+'item',name=M+name)])],functions=[dict(function=V+'explosion_decay')]))
    tag('block','mineable/axe',names);localize(labels)
    for locale,i in [('zh_cn',0),('en_us',1)]:
        pages=[dict(type='patchouli:text',title=['一桌两席','Tables and Seats'][i],text=[
            '方桌占一格，按桌面四角各展示一件。普通右键摆放，空手右键取回所指位置；已有物品不会被覆盖。手持非符箓物品潜行右键已有陈设，每次旋转45度，不消耗手中物品。$(br2)耐久、附魔、名称和开光状态保留。拆桌或撤去承托时，桌子与四件陈设各返还一次。',
            'Square tables occupy one block and display four items, one at each corner. Use to place one item, or use an empty hand to retrieve that corner. Occupied positions are never replaced. Sneak-use a displayed item while holding any non-talisman item to turn it 45 degrees without consuming the held item.$(br2)Durability, enchantments, names and consecration persist. Breaking the table or its support returns the table and all displays once.'][i]),
            dict(type='patchouli:text',text=[
            '长凳占横向两格，左右各坐一人。空手点击想坐的半边，座位各自占用。太师椅占两格高，点击任一半供一人落座。坐下仍可打开背包、进食和聊天，潜行离座。$(br2)两种木材都可制作。放置前检查整体空间与地面承托；空间不足不消耗家具。拆任一部分只收回一件，同时解除座位。空座不生成实体；退出、死亡或重载不保存占位。',
            'Benches span two blocks and seat two players independently: use the half where you want to sit with an empty hand. Armchairs stand two blocks tall and seat one player from either half. Inventory, food and chat remain available; sneak to leave.$(br2)Both woods have survival recipes. Placement checks the entire space and floor support before consuming an item. Breaking either part returns one furniture item and releases its seats. Empty furniture creates no entities; occupancy is not saved across departure, death or reload.'][i])]
        for kind,_,_ in KINDS:pages.append(dict(type='patchouli:crafting',recipe=M+'peach_'+kind,recipe2=M+'dark_oak_'+kind))
        write(A/f'patchouli_books/minsu_zhiguai/{locale}/entries/furniture.json',dict(name=['方桌与座具','Tables and Seats'][i],category=M+'basics',icon=M+'peach_armchair',sortnum=29,pages=pages))

def generate():models();resources()
if __name__=='__main__':generate()
