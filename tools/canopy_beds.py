"""Two independent native sleeping positions under a static, three-colour canopy."""
from copy import deepcopy
from PIL import Image, ImageDraw
from mortuary import A,D,M,V,write
from relics import part
from wildlife import tag,shapeless,localize
from furniture import WOODS

B=M+'block/'
COLORS=[('red','红幔','Red', 'red'),('blue','蓝幔','Blue','blue'),('plain','素幔','Plain','white')]

def geometry():
    pieces=[]
    def add(a,b,t='wood'):pieces.append(part(a,b,t))
    add([1,3,1],[31,7,47]);add([2,7,2],[30,10,46],'cloth')
    for x in [3,17]:add([x,10,4],[x+12,12,12],'pillow')
    for x in [1,29]:
        for z in [1,45]:add([x,0,z],[x+2,48,z+2])
    for x in [0,30]:add([x,44,0],[x+2,48,48],'carving')
    for z in [0,46]:add([2,44,z],[30,48,z+2],'carving')
    for x in [1.2,29.8]:
        for z in [3,37]:add([x,14,z],[x+1,44,z+8],'cloth')
    add([2,13,1.5],[30,44,2.5],'cloth');add([3,38,45.5],[29,44,46.5],'cloth')
    add([2,10,1],[30,24,3],'carving')
    return pieces

def textures():
    for color,_,_,_ in COLORS:
        base,light,dark={'red':('#972e35','#d0a455','#69232d'),'blue':('#304967','#c0ad79','#21354e'),'plain':('#d9cfb6','#aa8b52','#b5aa90')}[color]
        im=Image.new('RGB',(16,16),base);d=ImageDraw.Draw(im)
        for x in [2,6,10,14]:d.line((x,0,x,15),fill=dark)
        d.rectangle((0,12,15,14),fill=light);d.line((0,11,15,11),fill=dark)
        for x in [1,9]:d.rectangle((x,3,x+4,7),outline=light);d.rectangle((x+1,4,x+3,6),outline=base)
        im.save(A/f'textures/block/canopy_{color}.png')
    im=Image.new('RGB',(16,16),'#e5dbc4');d=ImageDraw.Draw(im);d.rectangle((1,1,14,14),outline='#b3a283');d.line((3,4,12,4),fill='#d4c7aa');im.save(A/'textures/block/canopy_pillow.png')

def models():
    for wood,_,_ in WOODS:
        for color,_,_,_ in COLORS:
            name=f'{wood}_{color}_canopy_bed';pieces=geometry();variants={}
            textures=dict(wood=B+wood+'_timber',carving=B+wood+'_carving',cloth=B+'canopy_'+color,pillow=B+'canopy_pillow',particle=B+wood+'_timber')
            for cell in range(18):
                low=[cell%2*16,cell//6*16,32-cell//2%3*16];elements=[]
                for original in pieces:
                    if any(original['to'][axis]<=lo or original['from'][axis]>=lo+16 for axis,lo in enumerate(low)):continue
                    e=deepcopy(original)
                    for axis,lo in enumerate(low):e['from'][axis]=max(lo,e['from'][axis])-lo;e['to'][axis]=min(lo+16,e['to'][axis])-lo
                    elements.append(e)
                write(A/f'models/block/{name}_{cell}.json',dict(parent=V+'block/block',textures=textures,elements=elements))
                for i,d in enumerate(['north','east','south','west']):variants[f'facing={d},part={cell}']=dict(model=B+name+'_'+str(cell),**({'y':i*90} if i else {}))
            write(A/f'blockstates/{name}.json',dict(variants=variants))
            # Vanilla element coordinates must stay in [-16,32], including in the inventory.
            for e in pieces:
                for key in ['from','to']:e[key]=[v*.5 for v in e[key]]
            write(A/f'models/block/{name}_inventory.json',dict(parent=V+'block/block',textures=textures,elements=pieces,display=dict(gui=dict(rotation=[22,218,0],translation=[0,-2,-2],scale=[.72]*3),ground=dict(translation=[0,2,0],scale=[.3]*3),fixed=dict(scale=[.6]*3))))
            write(A/f'models/item/{name}.json',dict(parent=B+name+'_inventory'))

def resources():
    names=[];labels={}
    for wood,zh,en in WOODS:
        planks=(M if wood=='peach' else V)+wood+'_planks'
        for color,cn,eng,vanilla in COLORS:
            name=f'{wood}_{color}_canopy_bed';names.append(name);labels['block.'+name]=(zh+cn+'架子床',en+' '+eng+' Canopy Bed')
            shapeless(name,1,[V+vanilla+'_bed']*2+[planks]*4+[V+vanilla+'_wool']*3)
            write(D/f'loot_table/blocks/{name}.json',dict(type=V+'block',pools=[dict(rolls=1,entries=[dict(type=V+'item',name=M+name)])],functions=[dict(function=V+'explosion_decay')]))
    tag('block','mineable/axe',names);localize(labels)
    for locale,i in [('zh_cn',0),('en_us',1)]:
        pages=[dict(type='patchouli:text',title=['一榻双眠','Canopy Beds'][i],text=[
            '架子床占2×3×3格，有桃木、深色橡木两种框架，红、蓝、素色三种床幔。面对放置方向为床头；先检查全部18格空间、六格地面和边界，空间不足不消耗。$(br2)点击左右任一侧的床架或床幔，分别使用该侧的枕位，两人可同时睡。沿用原版睡眠与重生规则：白天可设重生点，夜间或雷暴可入睡，附近怪物和床上方实心障碍会阻止休息。',
            'Canopy beds occupy 2×3×3 blocks. Peachwood and dark oak frames each have red, blue and plain curtains. The head points in the placement direction. All 18 spaces, six floor supports and boundaries are checked before consuming an item.$(br2)Use either side of the frame or canopy to choose its independent pillow. Two players can sleep together. Vanilla sleep and respawn rules apply: daytime use sets a spawn point; night or thunder allows sleep. Monsters and solid obstructions prevent rest.'][i]),
            dict(type='patchouli:text',text=[
            '离床、掉线与死亡不保留占位。拆任意部分或移除任一地面承托，只返还一件架子床，并让睡眠者起身。跨区块的剩余部分在区块加载后清理，不强制加载远处区块。$(br2)重生优先寻找所选侧床边安全位置，四周堵死或整床不完整时失效。下界和末地沿用原版床的爆炸规则。床幔不阻挡离床，无常驻座位实体或空闲计时。',
            'Waking, disconnecting and dying leave no occupancy flag. Breaking any part or floor support returns one bed and wakes sleepers. Unloaded sections are cleaned when their chunks return, without forcing loads.$(br2)Respawning searches safe positions beside the selected pillow first; an incomplete bed or fully blocked surroundings invalidates it. Beds explode in the Nether and End, as vanilla beds do. Curtains do not block exit. Empty beds have no seat entities or idle tickers.'][i])]
        for color,_,_,_ in COLORS:pages.append(dict(type='patchouli:crafting',recipe=M+f'peach_{color}_canopy_bed',recipe2=M+f'dark_oak_{color}_canopy_bed',text=['两张同色床、对应羊毛三块与木板四块，无序合成。素色款使用白床和白羊毛。','Craft two matching beds, three matching wool and four planks in any order. Plain curtains use white beds and white wool.'][i]))
        write(A/f'patchouli_books/minsu_zhiguai/{locale}/entries/canopy_beds.json',dict(name=['中式架子床','Canopy Beds'][i],category=M+'basics',icon=M+'dark_oak_red_canopy_bed',sortnum=31,pages=pages))

def generate():textures();models();resources()
if __name__=='__main__':generate()
