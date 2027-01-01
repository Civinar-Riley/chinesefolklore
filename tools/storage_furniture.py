"""Two woods, four-part storage cabinets, survival recipes and drawer instructions."""
from copy import deepcopy
from mortuary import A,D,M,V,write
from relics import part
from wildlife import tag,shapeless,localize
from furniture import WOODS
from inventory_display import fitted_gui
import peachwood

B=M+'block/'
KINDS=[('cabinet','中式木柜','Cabinet'),('medicine_cabinet','药柜','Medicine Cabinet')]

def geometry(medicine):
    pieces=[]
    def add(a,b,tex='wood'):pieces.append(part(a,b,tex))
    add([1,3,3],[31,29,15]);add([0,28.5,1.5],[32,31,16],'carving')
    add([.5,2,2],[31.5,4,16],'carving')
    for x in [1.5,28.5]:
        for z in [3,12]:add([x,0,z],[x+2,3,z+2])
    if medicine:
        for row in range(6):
            for col in range(6):
                x=2+col*4.7;y=4+row*4
                # Labels and brass pulls are painted into one shared drawer texture.
                add([x,y,1.8],[x+4.3,y+3.7,3.1],'drawer')
    else:
        for x in [2,16.5]:
            add([x,4,1.8],[x+13.5,28.5,3.1],'carving')
            add([x+1,5.5,1.5],[x+12.5,27,1.8])
            add([x+2,7,1.3],[x+11.5,25,1.5],'panel')
        add([14.5,14,1],[15.5,17,1.6],'brass');add([16.5,14,1],[17.5,17,1.6],'brass')
    return pieces

def textures():
    from PIL import Image,ImageDraw
    for wood,_,_ in WOODS:
        if wood == 'peach':
            peachwood.storage(A/'textures')
            continue
        im=Image.new('RGB',(16,16),'#483024');d=ImageDraw.Draw(im)
        d.rectangle((0,0,15,0),fill='#785336');d.rectangle((0,15,15,15),fill='#34231c')
        d.rectangle((5,3,10,7),fill='#e3c99b');d.line((6,5,9,5),fill='#5d4b34');d.rectangle((6,10,9,12),fill='#c5a154');d.rectangle((7,11,8,13),fill='#6a482b')
        im.save(A/f'textures/block/{wood}_medicine_drawer.png')
        im=Image.new('RGB',(16,16),'#b59a48');im.save(A/f'textures/block/{wood}_cabinet_brass.png')

def models():
    for wood,_,_ in WOODS:
        tex=dict(wood=B+wood+'_timber',carving=B+wood+'_carving',panel=B+wood+'_carving',drawer=B+wood+'_medicine_drawer',brass=B+wood+'_cabinet_brass',particle=B+wood+'_timber')
        for kind,_,_ in KINDS:
            name=wood+'_'+kind;pieces=geometry(kind=='medicine_cabinet');variants={}
            for section in range(4):
                out=[];lowx=16*(section%2);lowy=16*(section//2)
                for original in pieces:
                    e=deepcopy(original)
                    if e['to'][0]<=lowx or e['from'][0]>=lowx+16 or e['to'][1]<=lowy or e['from'][1]>=lowy+16:continue
                    for axis,lo in [(0,lowx),(1,lowy)]:e['from'][axis]=max(lo,e['from'][axis])-lo;e['to'][axis]=min(lo+16,e['to'][axis])-lo
                    # Keep complete label texture on every drawer face.
                    if e['faces']['north']['texture']=='#drawer':e['faces']['north']['uv']=[0,0,16,16]
                    out.append(e)
                write(A/f'models/block/{name}_{section}.json',dict(parent=V+'block/block',textures=tex,elements=out))
                for i,d in enumerate(['north','east','south','west']):variants[f'facing={d},part={section}']=dict(model=B+name+'_'+str(section),**({'y':i*90} if i else {}))
            write(A/f'blockstates/{name}.json',dict(variants=variants))
            for e in pieces:
                if e['faces']['north']['texture']=='#drawer':e['faces']['north']['uv']=[0,0,16,16]
            write(A/f'models/block/{name}_inventory.json',dict(parent=V+'block/block',textures=tex,elements=pieces,display=dict(gui=fitted_gui(pieces,[20,210,0],.42),ground=dict(translation=[0,3,0],scale=[.22]*3),fixed=dict(scale=[.4]*3))))
            write(A/f'models/item/{name}.json',dict(parent=B+name+'_inventory'))

def resources():
    names=[];labels={}
    for wood,zh,en in WOODS:
        planks=(M if wood=='peach' else V)+wood+'_planks'
        for kind,cn,eng in KINDS:
            name=wood+'_'+kind;names.append(name);labels['block.'+name]=(zh+cn,en+' '+eng)
            ingredients=[M+wood+'_cabinet']+[planks]*4+[V+'glass_pane']*4 if kind=='medicine_cabinet' else [V+'chest']*2+[planks]*6+[V+'iron_nugget']
            shapeless(name,1,ingredients)
            recipe=__import__('json').loads((D/f'recipe/{name}.json').read_text(encoding='utf8'));recipe['type']=M+'empty_storage_crafting';write(D/f'recipe/{name}.json',recipe)
            write(D/f'loot_table/blocks/{name}.json',dict(type=V+'block',pools=[dict(rolls=1,entries=[dict(type=V+'item',name=M+name)])],functions=[dict(function=V+'explosion_decay')]))
    tag('block','mineable/axe',names);localize(labels)
    from pathlib import Path
    import json
    ui={
      'assign':('指定材料','Assign filters'),'finish':('完成指定','Done assigning'),
      'assign_hint':('拿起样品后点抽屉指定；空手点击清除。样品不消耗。','Carried sample assigns; empty cursor clears. No cost.'),
      'normal_hint':('36格共享收纳 · 金色拉手表示已指定材料','36 shared drawers · Gold pulls mark assigned materials'),
      'sample_hint':('用光标上的样品指定；空手清除，已有材料须相同。','Use a carried sample to assign, or empty cursor to clear. Stored items must match.'),
      'reserved':('指定：%s（空屉）','Reserved: %s (empty)'),
      'unassigned':('空屉','Empty')}
    for locale,i in [('zh_cn',0),('en_us',1)]:
        p=A/f'lang/{locale}.json';data=json.loads(p.read_text(encoding='utf8'));data.update({'storage.chinese_folklore.'+k:v[i] for k,v in ui.items()});write(p,data)
        pages=[dict(type='patchouli:text',title=['百屉藏珍','Cabinets and Drawers'][i],text=[
            '中式木柜与药柜均占2×1×2格。桃木、深色橡木各一款，点击任一部分打开同一份共享库存。木柜有54格，药柜有36格抽屉，遵循普通物品最大堆叠数。$(br2)放置前检查全部空间与两侧承托；拆任一部分或撤去承托，家具与库存各返还一次。耐久、附魔、自定义名称及开光状态保留，抽屉样品不是实物，不产生掉落。',
            'Both cabinet types occupy 2×1×2 blocks and come in peachwood and dark oak. Use any section to open the shared inventory: 54 general slots or 36 medicine drawers, with normal stack limits.$(br2)Placement checks every section and both floor supports. Breaking any section or support returns one cabinet and its contents once. Durability, enchantments, names and consecration persist. Filter samples are references and never drop as items.'][i]),
          dict(type='patchouli:text',text=[
            '药柜先显示材料名称与数量。点「指定材料」，从背包拿起样品，再左键目标抽屉；样品不消耗，按完整物品数据匹配，可区分不同药水。空光标左键清除指定，已有库存与样品不同则拒绝改指定。完成后点「完成指定」。$(br2)普通模式沿用取放、快捷转移与拖放。快捷存入优先匹配的指定屉，再放未指定屉。取空后仍保留指定，关闭、离开或重载会保存库存和指定。两名玩家可同时使用；离开八格或拆柜后不能继续操作。',
            'Medicine drawers show the material name and quantity. Choose Assign filters, pick up a sample from your inventory, then left-click a drawer. Samples are not consumed. Full item components are matched, including potion type. An empty cursor clears the filter. A sample that conflicts with existing contents is rejected. Choose Done assigning to return.$(br2)Normal pickup, quick transfer and dragging remain available. Quick deposits prefer matching assigned drawers, then unassigned ones. Filters remain when emptied and persist with the inventory. Players may share a cabinet; moving eight blocks away or dismantling it ends access.'][i])]
        for kind,_,_ in KINDS:pages.append(dict(type='patchouli:crafting',recipe=M+'peach_'+kind,recipe2=M+'dark_oak_'+kind,text=['合成用的箱子与木柜必须为空，带库存的物品不能参与。','Crafting requires empty chests and cabinets; carried contents are rejected.'][i]))
        write(A/f'patchouli_books/minsu_zhiguai/{locale}/entries/storage_furniture.json',dict(name=['木柜与药柜','Cabinets and Drawers'][i],category=M+'basics',icon=M+'dark_oak_medicine_cabinet',sortnum=30,pages=pages))

def generate():textures();models();resources()
if __name__=='__main__':generate()
