"""Red cord knot, pleated silk swag and a row of five coloured streamers."""
from PIL import Image, ImageDraw
from mortuary import A, D, M, V, write
from relics import part
from wildlife import localize, recipe, shapeless

KNOT, SILK, STREAMERS = 'chinese_knot', 'red_silk', 'hanging_streamers'
NAMES = {KNOT: ('中国结', 'Chinese Knot'), SILK: ('红绸', 'Red Silk'),
         STREAMERS: ('悬挂彩带', 'Hanging Streamers')}
B = M+'block/'
INK, SHADOW, RED, BRIGHT, LIGHT = '#570f20', '#8e1426', '#cb1f27', '#fc4930', '#ff9057'
GOLD, HIGH, LOW = '#eda536', '#ffec99', '#99421c'
TEAL, JADE = '#145451', '#62cfaa'
RIBBONS = [(1.5,6,'scarlet'), (4.75,4.5,'jade_green'), (8,3,'ochre'),
           (11.25,4.5,'jade_green'), (14.5,6,'scarlet')]


def textures():
    folder = A/'textures/block'
    folder.mkdir(parents=True, exist_ok=True)

    def canvas(w=16, h=16, color=(0,0,0,0)):
        im = Image.new('RGBA', (w,h), color)
        return im, ImageDraw.Draw(im)

    def save(name):
        im.save(folder/f'festive_{name}.png')

    for name, palette in [('cord',(SHADOW,RED,BRIGHT)), ('gold',(LOW,GOLD,HIGH))]:
        im,d = canvas(16,16,palette[1])
        for x in range(16):
            for y in range(16):
                v=(x+2*y)%8
                if v in (0,1,4):d.point((x,y),palette[0 if v<2 else 2])
        save(name)

    # Four folded loops around an openwork, alternating over-under diamond lattice.
    im,d = canvas(64,64)
    def rope(points):
        for width,color in [(7,INK),(5,RED),(3,BRIGHT),(1,LIGHT)]:
            d.line(points,color,width=width,joint='curve')
    for k in range(4):
        loop=[(22,18),(16,12),(16,7),(20,4),(24,5),(30,11),(34,11),
              (40,5),(44,4),(48,7),(48,12),(42,18)]
        for _ in range(k):loop=[(63-y,x) for x,y in loop]
        rope(loop)
    # Grid coordinates make the strand crossings independent of drawing order.
    def xy(i,j):return 32+5*(i-j),7+5*(i+j)
    for i in range(6):
        rope([xy(i,0),xy(i,5)])
        rope([xy(0,i),xy(5,i)])
    for i in range(1,5):
        for j in range(1,5):
            x,y=xy(i,j);dy=3 if (i+j)%2 else -3
            rope([(x-3,y-dy),(x+3,y+dy)])
    for x,y in [(32,7),(7,32),(57,32),(32,57)]:
        d.rectangle((x-2,y-2,x+2,y+2),LOW);d.rectangle((x-1,y-1,x+1,y+1),GOLD);d.point((x-1,y-1),HIGH)
    save('pan_chang')
    im,d=canvas(16,16,LOW)
    for i,c in enumerate((LOW,GOLD,HIGH,TEAL,'#308b75')):d.rectangle((i,i,15-i,15-i),c)
    d.polygon([(7,4),(11,8),(8,11),(4,7)],JADE);d.rectangle((6,5,7,6),'#ddffce')
    save('jade')
    im,d=canvas(16,32)
    for x in range(1,15):
        v=([SHADOW,RED,BRIGHT,RED,INK,BRIGHT,RED])[x%7]
        d.line((x,0,x,31-((x*5)%4)),v)
    for y,c in enumerate((LOW,GOLD,HIGH,GOLD,LOW,SHADOW,BRIGHT)):d.line((0,y,15,y),c)
    save('fringe')

    # The two outer edges have the same height and colour, so adjacent swags meet.
    im,d=canvas(64,32)
    for x in range(64):
        u=min(x,63-x);top=round(13*(1-(u/31)**2))
        for n in range(19):
            color=(INK,SHADOW,BRIGHT,LIGHT,BRIGHT,RED,RED,SHADOW,RED,BRIGHT,RED,RED,
                   SHADOW,INK,LOW,GOLD,HIGH,RED,INK)[n]
            if 4<=n<13 and (2*u+n)%14==0:color=BRIGHT
            d.point((x,top+n),color)
    save('swag')
    im,d=canvas(32,32)
    for y in range(32):
        left=round((y/31)**1.4*17)
        for i in range(15):
            if y>31-min(i,14-i)//2:continue
            color=(INK,RED,GOLD,SHADOW,RED,BRIGHT,LIGHT,BRIGHT,RED,RED,SHADOW,RED,GOLD,RED,INK)[i]
            d.point((left+i,y),color)
    save('tail')
    im.transpose(Image.Transpose.FLIP_LEFT_RIGHT).save(folder/'festive_tail_left.png')
    im,d=canvas(32,32)
    for x,y in [(14,2),(22,5),(26,14),(22,23),(14,26),(6,23),(2,14),(6,5)]:
        d.rounded_rectangle((x-2,y-2,x+7,y+7),radius=3,fill=SHADOW,outline=INK)
        d.rounded_rectangle((x,y,x+5,y+5),radius=2,fill=RED,outline=BRIGHT)
    d.ellipse((6,6,25,25),fill=RED,outline=INK)
    d.ellipse((9,9,22,22),fill=BRIGHT,outline=LIGHT)
    for x,y in [(15,5),(25,15),(15,25),(5,15)]:d.line((x,y,15,15),SHADOW,width=2)
    save('rosette')

    # Five brass ties share one cutout layer over the continuous cord.
    im,d=canvas(128,16)
    for x,_,_ in RIBBONS:
        left=int(x*8)-5
        for y,color in enumerate((LOW,HIGH,GOLD,LOW,GOLD,HIGH,GOLD,LOW,GOLD,HIGH,GOLD,LOW)):
            d.line((left,y+2,left+9,y+2),color)
        d.line((left,2,left,13),LOW);d.line((left+8,3,left+8,12),HIGH)
    save('ties')

    # Two woven borders and a small gold lozenge on each swallowtail ribbon.
    for name,dark,main,glint in [('scarlet',SHADOW,RED,BRIGHT),('jade_green',TEAL,'#138678',JADE),
                                 ('ochre','#b0551a','#ef9a21','#ffdf69')]:
        im,d=canvas(16,48)
        for x in range(16):
            end=47-min(x,15-x)
            c=dark if x in (0,3,12,15) else HIGH if x in (1,14) else glint if x in (4,5,10) else main
            d.line((x,0,x,end),c);d.point((x,end-2),GOLD);d.point((x,end),dark)
        for y,c in [(1,LOW),(2,GOLD),(4,HIGH),(6,dark)]:d.line((1,y,14,y),c)
        d.polygon([(7,13),(13,21),(8,29),(2,21)],dark,outline=HIGH)
        d.polygon([(7,17),(10,21),(8,25),(5,21)],GOLD);d.rectangle((7,20,8,22),HIGH)
        save(name)


def geometry(name, wall):
    z=14.5 if wall else 8
    pieces=[]
    def body(x,y,dx,dy,depth,texture,front=None):
        pieces.append(part([x,y,z-depth/2],[x+dx,y+dy,z+depth/2],texture,front))
    def cloth(x,y,width,height,depth,pattern,back=None):
        # The outline is openwork. Render the decorated faces without a solid rectangular rim.
        panel=part([x,y,z-depth/2],[x+width,y+height,z+depth/2],pattern,pattern,back)
        panel['faces']={face:panel['faces'][face] for face in ('north','south')}
        pieces.append(panel)
    body(7.625,13.75,.75,2.25,.625,'cord')
    body(7.25,14.875,1.5,.75,3 if wall else 1.5,'gold')
    if name==KNOT:
        cloth(3,5,10,10,.75,'pan_chang')
        body(6.75,8.75,2.5,2.5,1.5,'gold','jade')
        body(7.5,4.625,1,1.625,.875,'cord')
        body(6.375,4.5,3.25,.625,1.125,'gold')
        for x in (6.875,9.125):
            body(x-.5,3.75,1,1,1.25,'gold','jade')
            cloth(x-.875,0,1.75,4,.625,'fringe')
    elif name==SILK:
        cloth(0,6,16,8,.5,'swag')
        cloth(2.125,2,5.875,10,.875,'tail','tail_left')
        cloth(8,2,5.875,10,.875,'tail_left','tail')
        cloth(4.75,8.375,6.5,6.5,1.25,'rosette')
        body(7.125,10.75,1.75,1.75,2,'gold','jade')
    else:
        body(0,13.375,16,.625,.75,'cord')
        cloth(0,12.5,16,2,1,'ties')
        for x,y,color in RIBBONS:
            cloth(x-1.375,y,2.75,13-y,.5,color)
    return pieces


def models():
    for name in NAMES:
        layers=[]
        for wall in (False,True):
            key=name+('_wall' if wall else '')
            pieces=geometry(name,wall)
            # Beam mounting adds a two-part garden_hook above the hanging.
            assert 4 <= len(pieces) <= (12 if wall else 10), key
            refs=sorted({face['texture'][1:] for e in pieces for face in e['faces'].values()})
            textures={t:B+'festive_'+t for t in refs}
            textures['particle']=B+'festive_cord'
            write(A/f'models/block/{key}.json',dict(parent=V+'block/block',render_type=V+'cutout',
                  textures=textures,elements=pieces),compact=True)
            for i,face in enumerate(('north','east','south','west')):
                layers.append(dict(when=dict(facing=face,mount='wall' if wall else 'ceiling|beam'),
                                   apply=dict(model=B+key,y=i*90)))
        layers.append(dict(when=dict(mount='beam'),apply=dict(model=B+'garden_hook')))
        write(A/f'blockstates/{name}.json',dict(multipart=layers))
        gui=dict(rotation=[8,191,0],translation=[0,0 if name==KNOT else -1,0],scale=[.94]*3)
        write(A/f'models/item/{name}.json',dict(parent=B+name,display=dict(gui=gui)))
        write(D/f'loot_table/blocks/{name}.json',dict(type=V+'block',pools=[dict(rolls=1,
              entries=[dict(type=V+'item',name=M+name)])],functions=[dict(function=V+'explosion_decay')]))


def resources():
    recipe(KNOT,dict(type=V+'crafting_shaped',category='building',pattern=[' r ','rrr',' r '],
           key={'r':dict(item=M+'red_cord')},result=dict(id=M+KNOT,count=2)),M+'red_cord')
    shapeless(SILK,4,[M+'scarlet_cloth',M+'red_cord'])
    recipe(STREAMERS,dict(type=V+'crafting_shaped',category='building',pattern=['rsr'],
           key={'r':dict(item=M+SILK),'s':dict(item=V+'string')},result=dict(id=M+STREAMERS,count=2)),M+SILK)
    localize({'block.'+name:labels for name,labels in NAMES.items()})
    for i,loc in enumerate(('zh_cn','en_us')):
        def text(zh,en):return dict(type='patchouli:text',text=(zh,en)[i])
        def pair(a,b):return dict(type='patchouli:crafting',recipe=M+a,recipe2=M+b)
        pages=[text('把五根红绳摆成十字，可编一对中国结。绯红布匹和红绳合成四幅红绸。$(br2)对准坚固墙面右键，挂饰会贴在墙上。也可以站在梁下，抬头点横梁底面，挂饰会朝向你。',
                    'Arrange five red cords in a cross for two knots. Combine scarlet cloth and red cord for four lengths of silk.$(br2)Use a solid wall to mount them flat, or click the underside of a beam to hang them facing you.'),
               pair(KNOT,SILK),
               text('把线夹在两幅红绸中间，横排可做两串彩带。沿梁同向挂上一排，彩带的红绳就能首尾相接。$(br2)三种挂饰都能穿过。拆掉承托，各自掉落一件。守岁布置场地时，记得另挂红灯笼。',
                    'Place string between two lengths of red silk in a row. Hang the streamers side by side facing the same way to join the cords.$(br2)Walk through all three decorations. Each drops once if its support breaks. New Year still needs red lanterns.'),
               pair(STREAMERS,'red_cord')]
        write(A/f'patchouli_books/minsu_zhiguai/{loc}/entries/festive_hangings.json',dict(
            name=('结绳与挂彩','Festive Hangings')[i],category=M+'basics',icon=M+KNOT,sortnum=39,pages=pages))


def generate():
    textures()
    models()
    resources()


if __name__=='__main__':
    generate()
