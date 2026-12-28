"""Folded paper attendants. Block faces sample the same 64 px atlas as PaperDollRenderer."""
from PIL import Image, ImageDraw
from mortuary import A, D, M, V, read, write


# Local lower corner, dimensions and unfolded UV origin. Feet are at height zero.
PARTS = [(3,19,5,10,10,6,0,0), (4,9,6,8,10,4,0,16), (3,2,5.5,10,7,5,0,32)]
for side in (-1,1):
    PARTS.extend([(6.5+side*4.5,27,7,3,3,3,32,0), (6.5+side*4.5,26,6,3,3,1,44,0),
                  (6.5+side*5.5,9,6,3,10,4,24,16), (7+side*5.5,7,7,2,2,2,40,16),
                  (6.5+side*2.5,0,6,3,2,4,32,32)])


def paint(awake):
    im=Image.new('RGB',(64,64),'#202435')
    pen=ImageDraw.Draw(im)
    ink, hair, black = '#242038', '#393147', '#191626'
    red, vermilion, pink = '#b22537', '#e04435', '#ff7561'
    jade, teal, dark = '#40958c', '#236774', '#183650'
    gold, pale, ivory = '#e9a949', '#ffdf8e', '#fff0c9'
    def rect(x,y,w,h,c):
        pen.rectangle((x,y,x+w-1,y+h-1),fill=c)
    def dot(x,y,c):
        pen.point((x,y),c)
    rect(0,0,32,16,ink)
    for x in [1,4,18,22,25,29]:
        rect(x,4,1,10,hair)
    rect(6,7,10,9,ivory)
    rect(6,7,10,1,'#efcc97')
    for x in (6,15):
        rect(x,7,1,4,ink)
    for x in (7,12):
        rect(x,9,3,1,ink)
        rect(x+1,11,1,1,black)
        if awake:
            rect(x,10,2,2,black)
            dot(x+1,11,vermilion)
    # Red forehead mark, rouged cheeks, wisps of hair and a paper flower on each side.
    for x in (8,10,11,13):
        dot(x,7,ink)
    for x in (7,13):
        rect(x,12,2,2,vermilion)
        dot(x,12,pink)
    rect(10,8,2,1,red)
    rect(10,14,2,1,red)
    if awake:
        rect(9,13,4,1,ink)
        dot(10,13,pale)
        dot(12,13,pale)
    rect(32,0,12,6,ink)
    rect(32,5,12,1,gold)
    rect(44,0,8,4,red)
    rect(45,2,3,1,pink)
    rect(46,1,1,3,vermilion)
    dot(46,2,pale)
    # Lapped collar, sash, gold frog fasteners and scalloped cuffs.
    rect(0,16,24,14,red)
    rect(0,20,24,7,vermilion)
    rect(24,16,14,14,teal)
    rect(24,20,14,6,jade)
    for x in range(1,38,4):
        rect(x,21,1,4,red if x<24 else teal)
        dot(x,23,gold)
    for x,w in [(0,24),(24,14)]:
        rect(x,26,w,1,pale)
        rect(x,27,w,2,dark)
        rect(x,29,w,1,gold)
        for k in range(x+1,x+w,3):
            dot(k,28,jade)
    for i in range(5):
        rect(4+i,20+i,2,1,dark)
        rect(10-i,20+i,2,1,teal)
        dot(10-i,20+i,pale)
    rect(7,27,2,2,gold)
    rect(40,16,8,4,ivory)
    rect(0,32,30,12,dark)
    for x in range(0,30,3):
        rect(x,37,2,5,teal)
        dot(x,41,jade)
        dot(x+1,40,gold)
    rect(0,42,30,1,gold)
    rect(0,43,30,1,red)
    rect(8,37,4,4,vermilion)
    rect(9,37,2,3,red)
    rect(9,39,2,1,pale)
    rect(32,32,14,5,ink)
    rect(32,37,14,1,ivory)
    im.save(A/('textures/entity/paper_doll_awake.png' if awake else 'textures/block/paper_doll.png'))


def model(lo,hi):
    elements=[]
    for x,y,z,w,h,d,u,v in PARTS:
        bottom,top=max(y,lo),min(y+h,hi)
        if top<=bottom:
            continue
        faces={}
        def face(side,a,b,dx,dy):
            faces[side]=dict(texture='#paper',uv=[a/4,b/4,(a+dx)/4,(b+dy)/4])
        for side,offset,width in [('west',0,d),('north',d,w),('east',d+w,d),('south',2*d+w,w)]:
            face(side,u+offset,v+d+y+h-top,width,top-bottom)
        if y+h==top:
            face('up',u+d,v,w,d)
        if y==bottom:
            face('down',u+d+w,v,w,d)
        elements.append({'from':[x,bottom-lo,z],'to':[x+w,top-lo,z+d],'faces':faces})
    return dict(parent=V+'block/block',textures=dict(particle='#paper',paper=M+'block/paper_doll'),elements=elements)


def models():
    paint(False)
    paint(True)
    variants={}
    for half,lo in [('lower',0),('upper',16)]:
        part='paper_doll_'+half
        write(A/f'models/block/{part}.json',model(lo,lo+16),True)
        for i,face in enumerate(['north','east','south','west']):
            variants[f'facing={face},half={half}']=dict(model=M+'block/'+part,y=i*90)
    write(A/'blockstates/paper_doll.json',dict(variants=variants))
    icon=model(0,32)
    for part in icon['elements']:
        for corner in ('from','to'):
            part[corner][1]-=7
    icon['display']=dict(gui=dict(rotation=[16,205,0],translation=[0,0,0],scale=[.5]*3),
                         ground=dict(translation=[0,3,0],scale=[.25]*3),
                         thirdperson_righthand=dict(rotation=[0,180,0],translation=[0,2,0],scale=[.36]*3),
                         firstperson_righthand=dict(rotation=[0,165,0],translation=[0,2,0],scale=[.36]*3))
    write(A/'models/item/paper_doll.json',icon,True)
    write(A/'models/item/hostile_paper_doll_spawn_egg.json',dict(parent=V+'item/template_spawn_egg'))


def resources():
    doll=M+'paper_doll'
    items=['paper']*6+['stick']*2+['red_dye']
    write(D/'recipe/paper_doll.json',dict(type=V+'crafting_shapeless',ingredients=[dict(item=V+i) for i in items],result=dict(id=doll,count=1)))
    when=dict(trigger=V+'inventory_changed',conditions=dict(items=[dict(items=V+'paper')]))
    write(D/'advancement/recipes/paper_doll.json',dict(parent=V+'recipes/root',criteria=dict(material=when),rewards=dict(recipes=[doll])))
    drop=read(D/'loot_table/blocks/peach_door.json')
    item=drop['pools'][0]['entries'][0]
    item['name']=item['conditions'][0]['block']=doll
    write(D/'loot_table/blocks/paper_doll.json',drop)
    write(D/'tags/damage_type/firecracker.json',dict(replace=False,values=[dict(id=M+'firecracker',required=False)]))
    for zh,lang in [(True,'zh_cn'),(False,'en_us')]:
        path=A/f'lang/{lang}.json'
        labels=read(path)
        labels['block.chinese_folklore.paper_doll']='装饰纸人' if zh else 'Paper Attendant'
        labels['entity.chinese_folklore.hostile_paper_doll']='敌对纸人' if zh else 'Haunted Paper Doll'
        labels['item.chinese_folklore.hostile_paper_doll_spawn_egg']='敌对纸人刷怪蛋' if zh else 'Haunted Paper Doll Spawn Egg'
        labels['subtitles.chinese_folklore.paper_step']='纸人窸窣作响' if zh else 'Paper rustles'
        write(path,labels)
        pages=[dict(type='patchouli:text',text=(
            '走过义庄或墓地时，记住彩衣纸人站在哪里。有人在十六格内正对它、视线未被墙挡住时，伪装的纸人便不会走动。$(br2)所有人移开视线半秒后，它就能跟上来。别让它靠近三格，破了伪装，盯着它也没用了。' if zh else
            'Memorize the positions of the red-cheeked figures at graves and mortuaries. Looking at a disguised doll within 16 blocks keeps it still. Walls block your gaze.$(br2)Half a second after everyone looks away, it can follow. Within 3 blocks it attacks even when watched.')),
            dict(type='patchouli:crafting',recipe=doll,text=(
            '亲手做的纸人永远安全。放在坚固的地面上，头顶要留空。$(br2)显形符能揭穿敌对纸人。火焰对它造成双倍伤害，镇宅符能将它驱离。' if zh else
            'Crafted figures are always safe. Leave two blocks clear above solid ground.$(br2)Revelation unmasks hostile dolls. Fire deals double damage. House wards repel them.'))]
        write(A/f'patchouli_books/minsu_zhiguai/{lang}/entries/paper_doll.json',dict(name='纸人回眸' if zh else 'Paper Attendants',
              category=M+'basics',icon=doll,sortnum=12,pages=pages))


def rustle():
    """Short paper folds with a low, soft footfall. Checked-in audio only needs rebuilding when edited."""
    import math
    import random
    import struct
    import subprocess
    sounds=read(A/'sounds.json')
    sounds['paper_step']=dict(subtitle='subtitles.chinese_folklore.paper_step',sounds=[M+'paper_step'])
    write(A/'sounds.json',sounds)
    path=A/'sounds/paper_step.ogg'
    if path.exists() and path.stat().st_size:
        return
    rng=random.Random(27088)
    samples=bytearray()
    low=mid=0
    for frame in range(9600):
        t=frame/32000
        noise=rng.uniform(-1,1)
        low+=.13*(noise-low)
        mid+=.69*(noise-mid)
        folds=0
        for start,decay,volume in [(.005,53,.4),(.033,42,.72),(.061,90,.33),(.094,34,.58),(.126,65,.22),(.157,46,.13)]:
            x=t-start
            if x>=0:
                folds+=volume*min(1,x*600)*math.exp(-decay*x)
        scrape=folds*(mid-low)*(.73+.17*math.sin(263*t)+.10*math.cos(477*t))
        tap=.24*math.sin(2*math.pi*(197-380*t)*t)*math.exp(-47*t)*min(1,t*180)
        samples.extend(struct.pack('<h',round(26000*(scrape+tap))))
    subprocess.run(['ffmpeg','-loglevel','error','-f','s16le','-ar','32000','-ac','1','-i','-',
                    '-c:a','libvorbis','-q:a','5','-y',str(path)],input=samples,check=True)


def generate():
    rustle()
    models()
    resources()


if __name__=='__main__':
    generate()
