"""Three baked scroll paintings, a Taiji chart and an editable wooden plaque."""
import math
from PIL import Image,ImageDraw
from mortuary import A,D,M,V,write
from relics import part
from wildlife import localize,recipe,tag
from spring_paper import font

B=M+'block/'
NAMES=['calligraphy_scroll','taiji_bagua_chart','wooden_plaque']

def silk(size):
    im=Image.new('RGBA',size);p=im.load()
    for y in range(size[1]):
        for x in range(size[0]):
            n=(x*7+y*11)%7-3;p[x,y]=(230+n,220+n,193+n,255)
    return im

def textures():
    folder=A/'textures/block';folder.mkdir(parents=True,exist_ok=True)
    for style in range(3):
        im=silk((64,128));d=ImageDraw.Draw(im);d.rectangle((1,1,62,126),outline='#a58a58',width=2)
        if style==0:
            d.ellipse((39,16,48,25),fill='#b75b3e')
            for pts,col in [([(5,78),(21,39),(32,65),(44,34),(59,76)],'#a5a394'),([(5,94),(20,63),(31,79),(42,56),(59,91)],'#747e71'),([(5,105),(21,81),(35,99),(50,79),(59,105)],'#4e6152')]:
                d.polygon(pts,fill=col)
            for y in [108,113,118]:d.line((12,y,52,y-2),fill='#989b87')
            d.text((9,13),'山',font=font(12),fill='#514f3c');d.text((9,26),'居',font=font(12),fill='#514f3c')
        elif style==1:
            for x,y,dx in [(22,113,9),(34,116,-5),(44,109,8)]:
                d.line((x,y,x+dx,25),fill='#4d604b',width=2)
                for k in range(4):
                    yy=36+k*19;xx=x+dx*(y-yy)/(y-25);d.line((xx-2,yy,xx+2,yy),fill='#858668')
                    for sign in [-1,1]:
                        d.polygon([(xx,yy),(xx+sign*13,yy-10),(xx+sign*8,yy-2)],fill='#4c6550')
            d.text((8,12),'清',font=font(12),fill='#514f3c');d.text((8,25),'竹',font=font(12),fill='#514f3c')
        else:
            d.text((32,57),'静',font=font(43),anchor='mm',fill='#3c4039')
            for i,c in enumerate('心静自安'):d.text((32,88+i*7),c,font=font(7),anchor='mm',fill='#626352')
        d.rectangle((48,111,55,119),outline='#a24c38');d.line((51,113,51,117),fill='#a24c38');d.line((49,115,54,115),fill='#a24c38')
        im.save(folder/f'scroll_art_{style}.png')
    im=silk((128,128));d=ImageDraw.Draw(im);d.rectangle((2,2,125,125),outline='#66533e',width=3)
    d.ellipse((39,39,89,89),fill='#ede4c9',outline='#343b34',width=2);d.pieslice((40,40,88,88),90,270,fill='#343b34')
    d.ellipse((52,40,76,64),fill='#343b34');d.ellipse((52,64,76,88),fill='#ede4c9')
    d.ellipse((61,49,67,55),fill='#ede4c9');d.ellipse((61,73,67,79),fill='#343b34')
    for i,bits in enumerate(['111','110','101','100','000','001','010','011']):
        theta=i*math.pi/4;normal=(math.sin(theta),-math.cos(theta));tangent=(math.cos(theta),math.sin(theta))
        for j,bit in enumerate(bits):
            radius=39+j*5
            spans=[(-9,9)] if bit=='1' else [(-9,-2),(2,9)]
            for a,b in spans:
                points=[(64+normal[0]*(radius+r)+tangent[0]*t,64+normal[1]*(radius+r)+tangent[1]*t) for t,r in [(a,-1),(b,-1),(b,1),(a,1)]]
                d.polygon(points,fill='#343b34')
    im.save(folder/'taiji_bagua_chart.png')
    im=Image.new('RGBA',(128,64),'#4d3023');d=ImageDraw.Draw(im)
    for x in range(128):
        for y in range(64):
            n=(x*3+y*11)%9;d.point((x,y),fill=(70+n,42+n//2,30+n//2))
    d.rectangle((5,5,122,58),outline='#9c723e',width=2);d.rectangle((11,11,116,52),fill='#d7b982',outline='#b59159',width=2)
    for x in [3,119]:
        for y in [3,55]:d.rectangle((x,y,x+5,y+5),outline='#bd9350')
    im.save(folder/'wooden_plaque.png')

def models():
    for name in NAMES:
        variants={}
        for style in range(3 if name=='calligraphy_scroll' else 1):
            pieces=[]
            def add(a,b,tex='art'):
                e=part(a,b,tex)
                if tex=='art':
                    for face in e['faces'].values():face['uv']=[0,0,16,16]
                pieces.append(e)
            if name=='calligraphy_scroll':
                add([2.5,1,15],[13.5,15,15.5])
                for y in [.4,14.6]:add([1.5,y,14.6],[14.5,y+1,15.9],'wood')
                art='scroll_art_'+str(style)
            elif name=='taiji_bagua_chart':add([1,1,15],[15,15,15.6]);art=name
            else:add([1,4,14.5],[15,12,15.8]);art=name
            suffix='_'+str(style) if name=='calligraphy_scroll' else ''
            write(A/f'models/block/{name}{suffix}.json',dict(parent=V+'block/block',textures=dict(art=B+art,wood=B+'dark_oak_timber',particle=B+art),elements=pieces))
            for i,facing in enumerate(['north','east','south','west']):
                key='facing='+facing+(',style='+str(style) if name=='calligraphy_scroll' else '')
                variants[key]=dict(model=B+name+suffix,**({'y':i*90} if i else {}))
        write(A/f'blockstates/{name}.json',dict(variants=variants))
        write(A/f'models/item/{name}.json',dict(parent=B+name+('_0' if name=='calligraphy_scroll' else ''),display=dict(
            gui=dict(rotation=[0,180,0],translation=[0,0,-7],scale=[.9]*3),ground=dict(rotation=[0,0,0],translation=[0,3,-4],scale=[.5]*3),
            fixed=dict(rotation=[0,180,0],translation=[0,0,-7],scale=[1]*3),thirdperson_righthand=dict(rotation=[0,90,0],translation=[0,2,0],scale=[.5]*3))))

def resources():
    labels={'block.calligraphy_scroll':('字画','Hanging Scroll'),'block.taiji_bagua_chart':('太极八卦图','Taiji Bagua Chart'),'block.wooden_plaque':('题字牌匾','Wooden Plaque')}
    for key,zh,en in [
        ('editable','空手右键题字；蜜脾封存后不可修改','Use empty-handed to write; honeycomb seals the plaque'),
        ('waxed','牌匾已封存，文字不可修改','This plaque is sealed; its writing cannot be changed'),
        ('changed','牌匾已变化或无法编辑，请重新查看','The plaque changed or is no longer editable; open it again'),
        ('title','牌匾题字','Write a Plaque'),('input','牌匾文字','Plaque text'),
        ('gold','字色：金字','Ink: gold'),('black','字色：墨字','Ink: black'),('save','保存题字','Save Writing'),('cancel','取消','Cancel'),
        ('limit','横排题字，最多 %s 字','Horizontal writing, up to %s characters'),('count','已写 %s / %s 字','%s / %s characters'),
        ('edit_tip','选内置题字或自填文字，保存前可预览。','Choose a preset or write your own; preview before saving.'),
        ('wax_tip','蜜脾封存后不能改字。拆下保留文字、字色与封存状态。','Honeycomb prevents further edits. Breaking keeps the writing, ink and seal.'),
        ('style_0','字画：山居','Scroll: Mountain Retreat'),('style_1','字画：清竹','Scroll: Bamboo'),('style_2','字画：静心','Scroll: Quiet Reflection')]:labels['decor.'+key]=(zh,en)
    localize(labels)
    costs={'calligraphy_scroll':[V+'paper']*3+[V+'stick']*2+[V+'ink_sac'],
           'taiji_bagua_chart':[V+'paper']*4+[V+'black_dye',V+'white_dye'],
           'wooden_plaque':[V+'ink_sac']+['#minecraft:planks']*3}
    for name,parts in costs.items():
        recipe(name,dict(type=V+'crafting_shapeless',category='misc',ingredients=[dict(tag=p[1:]) if p.startswith('#') else dict(item=p) for p in parts],result=dict(id=M+name,count=1)),parts[0])
        functions=[dict(function=V+'explosion_decay')]
        if name=='calligraphy_scroll':functions.insert(0,dict(function=V+'copy_state',block=M+name,properties=['style']))
        write(D/f'loot_table/blocks/{name}.json',dict(type=V+'block',pools=[] if name=='wooden_plaque' else [dict(rolls=1,entries=[dict(type=V+'item',name=M+name)])],functions=functions))
    tag('block','mineable/axe',NAMES)
    for locale,i in [('zh_cn',0),('en_us',1)]:
        pages=[dict(type='patchouli:text',title=['墙上书画','Art on the Wall'][i],text=[
            '字画、太极八卦图和题字牌匾各占一格，贴在坚固墙面，四个朝向均可放置。不能贴地板、天花板或没有承托的墙面。拆下或撤去墙面时各返还一件。$(br2)空手右键字画，在山居、清竹、静心三种样式之间循环。换款免费，拆下与重放保留款式。太极八卦图是静态装饰，不提供额外驱邪效果。',
            'Scrolls, charts and plaques each occupy one block and attach to a solid wall in any horizontal direction. Floors, ceilings and unsupported faces are rejected. Breaking the decoration or its backing returns one item.$(br2)Use a scroll empty-handed to cycle Mountain Retreat, Bamboo and Quiet Reflection. Changing art is free; the chosen style survives removal and replacement. The Taiji chart is decorative.'][i]),
          dict(type='patchouli:crafting',recipe=M+'calligraphy_scroll',recipe2=M+'taiji_bagua_chart'),
          dict(type='patchouli:text',title=['为小院题名','Name Your Courtyard'][i],text=[
            '空手右键牌匾题字，最多八字、横排，可选金字或墨字，也可从三款内置题字开始修改。保存前显示预览；取消不改原字。普通牌匾允许所有玩家编辑。$(br2)持蜜脾右键消耗一份封存，重复操作不再扣料。封存后不能改字，已打开的旧窗口也不能覆盖新题字。拆下、重新放置和世界保存均保留文字、字色及封存状态。',
            'Use a plaque empty-handed to write up to eight characters horizontally, in gold or black. Start with a preset or your own text. Preview before saving; cancel keeps the original. Unsealed plaques are shared.$(br2)Use one honeycomb to seal the plaque. Repeated sealing costs nothing. Sealing blocks open editors too, and outdated editors cannot overwrite newer writing. Removal, replacement and world saves preserve the text, ink and seal.'][i]),
          dict(type='patchouli:crafting',recipe=M+'wooden_plaque',text=[
            '任意木板三块加一只墨囊，任意排列合成一件。三类挂饰均无空闲扫描、常驻生物实体或额外驱邪判定。',
            'Three planks of any kind and one ink sac make one plaque, in any arrangement. None of these decorations scan while idle, create living entities or add warding checks.'][i])]
        write(A/f'patchouli_books/minsu_zhiguai/{locale}/entries/wall_decor.json',dict(name=['字画与题字牌匾','Scrolls and Plaques'][i],category=M+'basics',icon=M+'wooden_plaque',sortnum=34,pages=pages))

def generate():textures();models();resources()
if __name__=='__main__':generate()
