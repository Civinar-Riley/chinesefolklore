"""Finish the original two-block display tables without changing their saved identities."""
from copy import deepcopy
import json
from mortuary import A,D,M,V,write
from relics import part
from furniture import WOODS
from inventory_display import fitted_gui

B=M+'block/'

def geometry():
    pieces=[]
    def add(a,b,tex='wood'):pieces.append(part(a,b,tex))
    add([0,12,0],[32,14,16])
    for z in [1,14]:add([1,9,z],[31,12,z+1],'carving')
    for x in [1.5,28.5]:
        for z in [2,12]:
            add([x,0,z],[x+2,12,z+2])
            add([x-.25,.75,z-.25],[x+2.25,1.5,z+2.25],'carving')
        add([x,3,3],[x+2,4.5,13],'carving')
    for z in [2.5,12]:add([3,3.5,z],[29,4.5,z+1.5])
    return pieces

def models():
    for wood,_,_ in WOODS:
        name=wood+'_long_table';pieces=geometry();variants={}
        tex=dict(wood=B+wood+'_timber',carving=B+wood+'_carving',particle=B+wood+'_timber')
        for section in range(3):
            # Long tables historically use part=1 and part=2. Keep the unused part=0 model valid.
            low=16*max(0,section-1);out=[]
            for original in pieces:
                if original['to'][0]<=low or original['from'][0]>=low+16:continue
                e=deepcopy(original);e['from'][0]=max(low,e['from'][0])-low;e['to'][0]=min(low+16,e['to'][0])-low;out.append(e)
            write(A/f'models/block/{name}_{section}.json',dict(parent=V+'block/block',textures=tex,elements=out))
            for i,d in enumerate(['north','east','south','west']):
                variants[f'facing={d},part={section}']=dict(model=B+name+'_'+str(section),**({'y':i*90} if i else {}))
        write(A/f'blockstates/{name}.json',dict(variants=variants))
        write(A/f'models/block/{name}_inventory.json',dict(parent=V+'block/block',textures=tex,elements=pieces,display=dict(
            gui=fitted_gui(pieces,[25,225,0],.46),
            ground=dict(translation=[-2,3,0],scale=[.23]*3),fixed=dict(translation=[-3,0,0],scale=[.4]*3))))
        write(A/f'models/item/{name}.json',dict(parent=B+name+'_inventory'))

def resources():
    for wood,_,_ in WOODS:
        path=D/f'recipe/{wood}_altar.json'
        recipe=json.loads(path.read_text(encoding='utf8'));recipe['type']=M+'empty_storage_crafting';write(path,recipe)
    for locale,i in [('zh_cn',0),('en_us',1)]:
        pages=[dict(type='patchouli:text',title=['长案陈设','Long Display Tables'][i],text=[
            '桃木与深色橡木长案横跨两格，每半边从左至右各有三个陈设位置，共展示六件物品。普通右键放入一件，空手右键取回所指位置；已有陈设不会被覆盖。$(br2)持非符箓物品潜行右键已有陈设，每次旋转45度，不消耗手中物品。六个位置向所有玩家共享，耐久、附魔、名称与开光状态保留。',
            'Peachwood and dark oak long tables span two blocks. Each half has three display positions, six in total. Use to place one item; use an empty hand to retrieve the selected position. Occupied places are never replaced.$(br2)Sneak-use an existing display with a non-talisman item to turn it 45 degrees at no cost. All players share the six positions. Durability, enchantments, names and consecration persist.'][i]),
          dict(type='patchouli:crafting',recipe=M+'peach_long_table',recipe2=M+'dark_oak_long_table'),
          dict(type='patchouli:text',title=['从长案到供桌','From Table to Altar'][i],text=[
            '放置前检查两格空间与各自的地面承托，空间不足不消耗物品。拆任一半或撤去一侧承托时，只回收一件长案，六件陈设各返还一次。跨区块未加载的部分会在重载后清理，不强行加载远处区块。$(br2)空长案加同材质木板两块、红色地毯一块，在工作台任意排列可升级为供桌。带库存数据的长案不能用作材料。长案本身不举行仪式，供桌仍沿用原有法坛操作。',
            'Placement checks both blocks and their floor supports before consuming an item. Breaking either half or support returns one table and all six displays once. Unloaded sections are cleaned when their chunks return; distant chunks are never forced to load.$(br2)Craft an empty table with two matching planks and one red carpet to make an altar. Tables carrying inventory data cannot be ingredients. Rituals use the altar and its existing controls.'][i]),
          dict(type='patchouli:crafting',recipe=M+'peach_altar',recipe2=M+'dark_oak_altar')]
        write(A/f'patchouli_books/minsu_zhiguai/{locale}/entries/long_tables.json',dict(name=['长案陈设','Long Display Tables'][i],category=M+'basics',icon=M+'peach_long_table',sortnum=33,pages=pages))

def generate():models();resources()
if __name__=='__main__':generate()
