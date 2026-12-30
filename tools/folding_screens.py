"""Two-block static screens, original ink panels and neighbour-driven hinges."""
from copy import deepcopy
from PIL import Image,ImageDraw
from mortuary import A,D,M,V,write
from relics import part
from wildlife import tag,recipe,localize
from furniture import WOODS

B=M+'block/'
PATTERNS={'peach':['SPS','SPS','SPS'],'dark_oak':['SSS','PPP','SSS']}

def textures():
    im=Image.new('RGB',(64,128),'#dfd5b8');d=ImageDraw.Draw(im)
    for y in range(128):
        for x in range(64):
            if (x*31+y*17)%29==0:d.point((x,y),fill='#d4c9ab')
    d.ellipse((42,12,54,24),fill='#c28468')
    d.polygon([(0,81),(13,53),(23,71),(36,37),(48,69),(63,48),(63,109),(0,109)],fill='#b2b09b')
    d.polygon([(0,97),(10,74),(22,87),(34,65),(47,90),(63,72),(63,118),(0,118)],fill='#818d80')
    d.polygon([(0,112),(15,98),(27,105),(39,89),(49,103),(63,94),(63,127),(0,127)],fill='#56685e')
    d.line([(0,93),(18,83),(25,58),(42,46),(55,24)],fill='#454d43',width=3)
    for a,b in [((24,61),(10,40)),((38,49),(32,27)),((48,34),(62,29))]:d.line([a,b],fill='#454d43',width=2)
    for x,y in [(10,40),(14,45),(18,49),(31,28),(32,35),(41,45),(54,24),(59,29)]:
        for dx,dy in [(-2,0),(2,0),(0,-2),(0,2)]:d.ellipse((x+dx-1,y+dy-1,x+dx+1,y+dy+1),fill='#aa534b')
        d.point((x,y),fill='#dfb76c')
    for upper in [False,True]:im.crop((0,0 if upper else 64,64,64 if upper else 128)).save(A/f'textures/block/screen_paper_{"upper" if upper else "lower"}.png')

def geometry():
    pieces=[]
    def add(a,b,t='wood'):
        element=part(a,b,t)
        if t.startswith('paper'):
            for face in element['faces'].values():face['uv']=[0,0,16,16]
        pieces.append(element)
    for x in [0,14]:add([x,4,7],[x+2,31,9])
    for y in [4,29]:add([2,y,7],[14,y+2,9],'carving')
    add([2,6,7.5],[14,16,8.5],'paper_lower');add([2,16,7.5],[14,29,8.5],'paper_upper')
    for x in [2,12]:
        add([x,0,4],[x+2,4,12]);add([x-.5,0,3.5],[x+2.5,1,12.5],'carving')
    add([2,6,7],[14,7,9],'carving')
    return pieces

def models():
    for wood,_,_ in WOODS:
        name=wood+'_folding_screen';pieces=geometry()
        tex=dict(wood=B+wood+'_timber',carving=B+wood+'_carving',paper_lower=B+'screen_paper_lower',paper_upper=B+'screen_paper_upper',hinge=B+wood+'_cabinet_brass',particle=B+wood+'_timber')
        multipart=[]
        for upper in [False,True]:
            half='upper' if upper else 'lower';low=16 if upper else 0;elements=[]
            for original in pieces:
                if original['to'][1]<=low or original['from'][1]>=low+16:continue
                e=deepcopy(original);e['from'][1]=max(low,e['from'][1])-low;e['to'][1]=min(low+16,e['to'][1])-low;elements.append(e)
            write(A/f'models/block/{name}_{half}.json',dict(parent=V+'block/block',textures=tex,elements=elements))
            for i,facing in enumerate(['north','east','south','west']):
                def apply(suffix):return dict(model=B+name+'_'+suffix,**({'y':i*90} if i else {}))
                multipart.append(dict(when=dict(facing=facing,half=half),apply=apply(half)))
                for side in ['left','right']:multipart.append(dict(when=dict(facing=facing,half=half,**{side:'true'}),apply=apply('hinge_'+side)))
        for side,x in [('left',0),('right',15)]:write(A/f'models/block/{name}_hinge_{side}.json',dict(parent=V+'block/block',textures=tex,elements=[part([x,8,6.5],[x+1,11,9.5],'hinge')]))
        write(A/f'blockstates/{name}.json',dict(multipart=multipart))
        write(A/f'models/block/{name}_inventory.json',dict(parent=V+'block/block',textures=tex,elements=pieces,display=dict(gui=dict(rotation=[17,208,0],translation=[0,-4,0],scale=[.5]*3),ground=dict(translation=[0,3,0],scale=[.25]*3),fixed=dict(translation=[0,-3,0],scale=[.55]*3))))
        write(A/f'models/item/{name}.json',dict(parent=B+name+'_inventory'))

def resources():
    names=[];labels={}
    for wood,zh,en in WOODS:
        name=wood+'_folding_screen';names.append(name);labels['block.'+name]=(zh+'屏风',en+' Folding Screen')
        recipe(name,dict(type=V+'crafting_shaped',category='misc',pattern=PATTERNS[wood],key={'S':dict(item=V+'stick'),'P':dict(item=V+'paper')},result=dict(id=M+name,count=2)),V+'paper')
        write(D/f'loot_table/blocks/{name}.json',dict(type=V+'block',pools=[dict(rolls=1,entries=[dict(type=V+'item',name=M+name)])],functions=[dict(function=V+'explosion_decay')]))
    tag('block','mineable/axe',names);localize(labels)
    for locale,i in [('zh_cn',0),('en_us',1)]:
        pages=[dict(type='patchouli:text',title=['一扇山水','Ink Landscape Screens'][i],text=[
            '屏风占1×1×2格，桃木和深色橡木各一款。放置时朝向自己，先检查上下两格与脚下承托；空间不足不消耗。$(br2)同材质、同朝向的屏风并排放置，自动显出连接扣。每扇仍独立：拆上半或下半、撤去脚下承托，都只回收该扇一次，其他屏风保留。相邻拆装后连接扣随之更新。',
            'Each screen occupies 1×1×2 blocks and faces the player when placed. Both spaces and the floor support are checked before consuming an item.$(br2)Matching wood and facing join automatically when placed side by side. Each panel remains independent: breaking either half or its floor returns that screen once and preserves its neighbours. Hinges update as neighbouring panels are placed or removed.'][i]),
            dict(type='patchouli:crafting',recipe=M+'peach_folding_screen',recipe2=M+'dark_oak_folding_screen',text=[
            '两款均用木棍六根、纸三张，每次得两扇。桃木：三行均为「棍纸棍」。深色橡木：上、下行铺木棍，中行铺纸。$(br2)仅使用静态方块模型；无库存、常驻实体或空闲扫描。',
            'Both recipes use six sticks and three paper and produce two screens. Peachwood: stick/paper/stick in every row. Dark oak: sticks across the top and bottom, paper across the middle.$(br2)Static block models only, with no inventory, persistent entities or idle scanning.'][i])]
        write(A/f'patchouli_books/minsu_zhiguai/{locale}/entries/folding_screens.json',dict(name=['中式屏风','Folding Screens'][i],category=M+'basics',icon=M+'peach_folding_screen',sortnum=32,pages=pages))

def generate():textures();models();resources()
if __name__=='__main__':generate()
