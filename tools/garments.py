"""Four embroidered sets, crocodile leather, and the Xiuchun saber."""
from PIL import Image, ImageDraw
from mortuary import A, D, M, V, read, write
from relics import grain, tile, INK, RUST, GOLD, HIGH, RED
from wildlife import T, tag, recipe, shapeless, localize, item_model

SUITS = ['indigo', 'yellow', 'guard', 'official', 'crocodile']
PARTS = ['helmet', 'chestplate', 'leggings', 'boots']
CLOTH = ['indigo_cloth', 'yellow_cloth', 'black_cloth', 'scarlet_cloth', 'crocodile_hide']
NAMES = [
    ('靛蓝道冠 靛蓝道袍 靛蓝云袜 靛蓝云履', ['Indigo Taoist Crown','Indigo Taoist Robe','Indigo Cloud Socks','Indigo Cloud Shoes']),
    ('明黄道冠 明黄法衣 明黄云袜 明黄云履', ['Yellow Ritual Crown','Yellow Ritual Robe','Yellow Cloud Socks','Yellow Cloud Shoes']),
    ('锦衣卫官帽 飞鱼服 锦裤 锦衣卫官靴', ['Brocade Guard Cap','Flying Fish Robe','Brocade Trousers','Brocade Guard Boots']),
    ('乌纱帽 圆领官服 官裤 大明官靴', ['Winged Gauze Cap','Round-Collared Robe','Official Trousers','Ming Court Boots']),
    ('鳄鱼皮帽 鳄鱼皮甲 鳄鱼皮护腿 鳄鱼皮靴', ['Crocodile Cap','Crocodile Tunic','Crocodile Leggings','Crocodile Boots'])]
SET = [('靛蓝道袍','Indigo Taoist'),('明黄法衣','Yellow Ritual'),('锦衣卫飞鱼服','Brocade Guard'),
       ('大明官服','Ming Official'),('鳄鱼皮套装','Crocodile Hide')]
BONUS = [
    ('每张符两成概率节墨，使用法器两成概率不损耐久','20%% chance to save ink per talisman or prevent ritual tool wear.'),
    ('对志怪增伤 10%%、减伤 15%%，延长普通封印，降低感染率','+10%% damage to spirits, −15%% from spirits. Longer seals, lower infection risk.'),
    ('移速 +10%%，攻速 +5%%，摔伤 −20%%，绣春刀伤害 +5%%','+10%% speed, +5%% attack speed, −20%% fall damage, +5%% saber damage.'),
    ('村民绿宝石价 −15%%，道观九折，委托铜钱 +10%%','−15%% emerald prices, −10%% temple bills, +10%% commission coins.'),
    ('两件防鳄，四件护宠、游速 +25%%、延长呼吸并看清水下','2 pieces deter crocodiles. 4 protect pets, +25%% swim speed, more air and clear vision.')]


def shaped(name, pattern, keys):
    recipe(name, dict(type=V+'crafting_shaped', category='equipment', pattern=pattern,
        key={k: dict(item=v) for k,v in keys.items() if k in ''.join(pattern)}, result=dict(id=M+name)), keys['c'])


def resources():
    labels = {'item.embroidery':('通用刺绣件','Embroidered Panel'), 'item.xiuchun_saber':('绣春刀','Xiuchun Saber'),
              'fuzhou.suit_repair':('修补用料 · %s','Repair with %s'),
              'advancement.ming_attire':('衣冠大明','Robes of the Ming'),
              'advancement.ming_attire_desc':('集齐锦衣卫与大明官服的八件衣冠','Collect all eight Brocade Guard and Ming Official pieces')}
    for i, (wool, zh, en) in enumerate([('blue','靛蓝','Indigo'),('yellow','明黄','Golden Yellow'),
                                        ('black','玄黑','Ink Black'),('red','绯红','Scarlet')]):
        name = CLOTH[i]
        labels['item.'+name] = (zh+'布匹', en+' Cloth')
        shapeless(name,4,[V+wool+'_wool']*2+[V+'string'])
        item_model(name)
    shapeless('embroidery', 2, [M+'gold_thread']*2+[V+'string']*2+[V+'paper'])
    item_model('embroidery')
    shaped('xiuchun_saber',['  c',' cc','sgl'],dict(c=V+'iron_ingot',g=V+'gold_ingot',s=V+'stick',l=V+'leather'))
    tag('item','swords',['xiuchun_saber'])
    criteria = {}
    for i, suit in enumerate(SUITS):
        labels['fuzhou.'+suit+'_set'] = (SET[i][0]+' · 四件套',SET[i][1]+' · Full set')
        labels['fuzhou.'+suit+'_bonus'] = BONUS[i]
        for j, part in enumerate(PARTS):
            name = suit+'_'+part
            labels['item.'+name] = (NAMES[i][0].split()[j],NAMES[i][1][j])
            item_model(name)
            cloth = CLOTH[2] if suit=='official' and j==0 else CLOTH[i]
            pattern = [['cgc','c c'],['c c','cec','ccc'],['ccc','c c','c c'],['c c','l l']][j]
            if suit=='yellow' and j in (1,2): pattern[2 if j==1 else 0]='cxc'
            if suit=='guard' and j==1: pattern[2]='cec'
            if suit=='crocodile': pattern = [''.join('c' if k!=' ' else k for k in row) for row in pattern]
            shaped(name, pattern, dict(c=M+cloth,g=V+'gold_nugget' if suit=='guard' else M+'gold_thread',
                   e=M+'embroidery',l=V+'leather',x=M+'cinnabar'))
            if suit in ('guard','official'):
                criteria[name]=dict(trigger=V+'inventory_changed',conditions=dict(items=[dict(items=M+name)]))
    for part, slot in zip(PARTS, ['head','chest','leg','foot']):
        tag('item',slot+'_armor',[s+'_'+part for s in SUITS])
    write(D/'advancement/ming_attire.json',dict(parent=M+'first_material',display=dict(icon=dict(id=M+'official_helmet'),
          title=dict(translate='advancement.chinese_folklore.ming_attire'),
          description=dict(translate='advancement.chinese_folklore.ming_attire_desc'),frame='challenge',hidden=True),
          criteria=criteria, rewards=dict(experience=10)))
    localize(labels)


# body, fold, silk highlight, piping and belt
DYES = [('#2f386d','#181d42','#485589','#f5eed9','#191927'),
        ('#f3b72b','#b96b19','#ffdc56','#bd2717','#a12118'),
        ('#222432','#11121e','#383b4a','#efbe64','#601d23'),
        ('#b42c2d','#751929','#d44536','#f8bf60','#211b27'),
        ('#5b6b3a','#293427','#85924e','#dec684','#39432c')]
BLACK = '#161722'
PEARL = '#f9f1d4'
JADE = '#73c59a'
BRONZE = '#a35a24'


def cloud(d,x,y,c):
    d.line([(x,y+5),(x+5,y+5),(x+5,y+3),(x+3,y+3),(x+3,y+1),
            (x+5,y-1),(x+8,y-1),(x+10,y+1),(x+10,y+3),(x+8,y+3),
            (x+8,y+5),(x+13,y+5)],c)
    d.line([(x+5,y+1),(x+7,y+1),(x+7,y+2)],c)
    d.line([(x,y+3),(x+1,y+2),(x+2,y+2)],c)
    d.line([(x+11,y+2),(x+12,y+2),(x+13,y+3)],c)


def taiji(d,x,y,r,c):
    d.ellipse((x-r,y-r,x+r,y+r),c)
    d.pieslice((x-r,y-r,x+r,y+r),-90,90,BLACK)
    h=r//2
    d.ellipse((x-h,y-r,x+h,y),c);d.ellipse((x-h,y,x+h,y+r),BLACK)
    d.point((x,y-h),BLACK);d.point((x,y+h),c)


def trigrams(d,c):
    import math
    for k,number in enumerate([0,1,5,4,7,6,2,3]):
        dx,dy=math.cos(k*math.pi/4),math.sin(k*math.pi/4)
        for i in range(3):
            for a,b in ([(-3,-1),(1,3)] if number & (1<<i) else [(-3,3)]):
                d.line([(round(18+t*dx+(10+2*i)*dy),round(18+t*dy-(10+2*i)*dx)) for t in (a,b)],c)
    taiji(d,18,18,6,c)


def insignia(d):
    # A crowned crane above the sea, inside a stitched square rank badge.
    d.rectangle((4,6,31,33),BRONZE,BLACK)
    d.rectangle((5,7,30,32),'#22354b',HIGH)
    d.rectangle((7,9,28,30),outline=GOLD)
    d.ellipse((21,11,25,15),'#e8572b',GOLD)
    for x in (8,14,20):
        d.line([(x,27),(x+2,25),(x+4,27),(x+6,27)],JADE)
        d.line([(x,29),(x+2,27),(x+4,29),(x+6,29)],'#80bbcf')
    d.polygon([(20,22),(16,19),(9,11),(10,18),(13,21),(9,24),(16,23),(19,24)],PEARL)
    d.line([(19,22),(21,20),(16,16),(17,13),(19,13)],PEARL,2)
    d.line((18,14,21,14),GOLD);d.line((17,12,19,12),'#f04224');d.point((18,13),BLACK)
    d.polygon([(15,22),(25,16),(26,20),(21,23)],'#e7cea1');d.line((17,22,24,17),PEARL)
    for k in range(3):d.line((10+k,16+k,12+k,18+k),GOLD)


def flying_fish(d):
    # A leaping, horned fish with a forked tail and two feathered fins.
    d.line([(4,28),(10,28),(13,26),(17,27),(25,24),(30,26)],BRONZE)
    d.polygon([(9,22),(9,13),(15,9),(23,11),(25,17),(21,20),(12,22),
               (10,25),(18,24),(25,26),(28,22),(32,18),(31,25),(26,29),
               (17,30),(9,28),(6,25)],'#b8792b',GOLD)
    d.polygon([(8,22),(4,22),(2,17),(6,18),(8,15),(12,17),(16,17),(12,21)],GOLD)
    d.line([(10,16),(9,10),(6,7),(7,12),(3,10)],HIGH)
    d.line([(11,17),(16,12),(21,13),(20,16),(17,19)],HIGH,2)
    d.line([(19,11),(24,7),(29,7),(26,11),(24,14)],GOLD)
    for k in range(3):
        d.line([(21+k,16+k),(26+k,16+k),(31-k,11+k)],HIGH)
        d.line((13+k*3,25,15+k*3,27),BLACK)
    d.point((7,19),BLACK);d.line((3,21,6,21),RED)
    d.line([(4,22),(3,26),(8,31),(15,32)],HIGH)
    d.line([(26,28),(30,30),(33,29)],GOLD)
    d.ellipse((5,13,7,15),'#ec4625');d.line((9,22,16,20),HIGH)


def textiles(i):
    main,fold,light,edge,belt=DYES[i]
    # Each rectangle has its own UV island. The skirt is split at the inseam.
    atlas=Image.new('RGBA',(256,128));uv={}
    def patch(key,x,y,w,h,color,pleats=False):
        uv[key]=(x,y,w,h)
        im=Image.new('RGBA',(w,h),color);d=ImageDraw.Draw(im)
        if pleats:
            for a in range(1,w,8):
                d.line((a,0,a,h),fold);d.line((a+2,0,a+2,h),light)
        return im,d
    def put(key,im):atlas.paste(im,uv[key][:2])
    for k,c in enumerate([main,fold,light,belt,BLACK,'#373341',BRONZE,GOLD,HIGH,JADE,PEARL]):
        im,d=patch(k,k*8,112,8,8,c);put(k,im)
    for back,key in enumerate(['front','back']):
        im,d=patch(key,back*36,0,36,48,main)
        d.rectangle((0,0,35,47),outline=fold);d.line((2,0,2,47),light);d.line((33,0,33,47),light)
        if i<2:
            if back:trigrams(d,GOLD if i==0 else edge)
            else:
                d.polygon([(6,0),(30,0),(18,20)],BLACK)
                for points in [[(7,-1),(20,19)],[(28,-1),(17,20),(4,36),(4,47)]]:
                    d.line(points,fold,8);d.line(points,edge,5);d.line(points,PEARL if i==0 else '#e14b1d',2)
                taiji(d,27,20,5,GOLD if i==0 else edge)
        elif i==2:
            d.line([(5,0),(18,9),(30,0)],fold,5);d.line([(6,0),(18,8),(29,0)],GOLD,1)
            flying_fish(d)
        else:
            d.ellipse((7,-12,28,5),BLACK,HIGH,2);insignia(d)
        d.rectangle((0,36,35,42),belt,fold)
        d.line((0,37,35,37),edge if i<2 else GOLD)
        put(key,im)
    im,d=patch('arm',72,0,24,40,main)
    for x in [1,21]:
        d.line((x,1,x,39),fold);d.line((x+1,3,x+1,39),light)
    d.line((0,0,23,0),light,2)
    if i<2:
        d.rectangle((0,28,23,39),PEARL if i==1 else fold)
        for x in [-2,11]:cloud(d,x,31,edge)
        d.line((0,28,23,28),edge);d.line((0,38,23,38),edge,2)
    elif i==2:
        d.rectangle((0,22,23,39),BLACK);d.line((0,22,23,22),GOLD,2)
        for y in [24,29,34]:d.line([(0,y),(12,y+4),(23,y)],BRONZE,2)
        for x in [3,11,19]:d.polygon([(x,6),(x+3,10),(x,14),(x-3,10)],outline=GOLD)
    else:
        d.rectangle((0,30,23,39),PEARL);d.rectangle((0,27,23,30),belt,edge)
        cloud(d,5,20,edge)
    put('arm',im)
    im,d=patch('hem',96,0,40,40,main,True)
    if i==2:
        for x in range(0,40,5):d.line((x,1,x,38),BRONZE)
    d.rectangle((0,28,39,39),PEARL if i==1 else fold)
    for x in [-1,12,25]:cloud(d,x,31,edge)
    for y in [28,38]:d.line((0,y,39,y),edge,2)
    put('hem',im)
    for key,x in [('hem1',96),('hem2',116)]:uv[key]=(x,0,20,40)
    im,d=patch('sock',136,0,20,48,PEARL if i<2 else main,True)
    d.rectangle((0,5,19,15),PEARL if i<2 else fold)
    for y in [5,15]:d.line((0,y,19,y),main if i==0 else edge)
    cloud(d,3,8,main if i==0 else edge);put('sock',im)
    im,d=patch('boot',156,0,20,16,BLACK)
    d.rectangle((0,13,19,15),PEARL if i<2 else '#846149')
    d.line((0,0,19,0),fold if i<2 else GOLD,2)
    cloud(d,3,6,edge if i!=1 else HIGH);put('boot',im)
    im,d=patch('sash',156,16,36,8,belt)
    for y in [0,7]:d.line((0,y,35,y),BRONZE if i>1 else fold)
    for x in range(2,36,6):d.rectangle((x,2,x+2,5),GOLD if i>1 else fold)
    d.rectangle((13,0,22,7),BRONZE,HIGH);d.rectangle((15,2,20,5),JADE if i>1 else belt)
    put('sash',im)
    im,d=patch('lotus',0,48,32,16,BLACK)
    for x in [0,8,24,16]:
        y=1 if x==16 else 4
        d.polygon([(x,y),(x+5,y+5),(x+4,13),(x,15),(x-4,13),(x-5,y+5)],GOLD,BRONZE)
        d.line((x-2,y+4,x,y+1),HIGH,2);d.line((x,6,x,13),BRONZE)
    d.ellipse((13,8,19,14),JADE,HIGH);d.rectangle((0,14,31,15),GOLD);put('lotus',im)
    im,d=patch('hat',32,48,36,16,BLACK)
    d.line((0,1,35,1),'#393543');d.rectangle((0,12,35,15),belt if i==2 else '#302e37')
    if i==2:
        d.line((0,12,35,12),GOLD);d.line([(4,0),(8,6),(14,9),(21,9),(27,6),(31,0)],BRONZE)
        d.polygon([(17,5),(22,10),(17,15),(12,10)],GOLD,HIGH);d.rectangle((16,8,18,12),JADE)
    else:
        d.rectangle((15,9,20,15),GOLD,BRONZE);d.rectangle((16,10,19,13),JADE)
    put('hat',im)
    im,d=patch('wing',68,48,24,8,BLACK);d.rectangle((1,1,22,6),outline='#484454');d.line((3,4,20,4),'#302d3a');put('wing',im)
    im,d=patch('ribbon',92,48,6,32,BLACK);d.line((1,0,1,31),'#3e3943');d.line((0,29,5,29),GOLD,2);put('ribbon',im)
    im,d=patch('hair',98,48,24,16,BLACK)
    for y in range(2,16,3):d.line([(0,y),(5,y+1),(17,y+1),(23,y)],'#34303a')
    put('hair',im)
    return grain(atlas,61+i,6),uv


def robe(i):
    atlas,uv=textiles(i)
    (T/'armor').mkdir(exist_ok=True)
    atlas.save(T/f'armor/{SUITS[i]}.png')
    def cube(x,y,z,w,h,depth,sides,front=None,back=None,top=None,**extra):
        def face(k):
            a,b,u,v=uv[sides if k is None else k]
            return dict(uv=[a,b],uv_size=[u,v])
        faces=dict(east=face(None),west=face(None),up=face(top),down=face(top),north=face(front),south=face(back))
        return dict(origin=[x,y,z],size=[w,h,depth],uv=faces,**extra)
    bones=[]
    def bone(key,pivot,parts,parent=None):
        b=dict(name=key,pivot=pivot,cubes=parts)
        if parent:b['parent']=parent
        bones.append(b)
    if i<2:
        head=[cube(-4.59,29.6,-4.58,9.18,2.95,9.16,'hair',top=4),
              cube(-3.05,32.5,-2.55,6.1,2.15,5.6,'lotus',top=4),
              cube(-2.42,34.6,-2.02,4.84,1.02,4.64,'hair',top=4),
              cube(-1.5,35.6,-1.2,3,.72,3,'hair'),
              cube(-4.7,33.65,-.15,9.5,.68,.68,9),cube(4.58,33.34,-.48,1.2,1.32,1.32,9)]
        for s in (-1,1):
            head.append(cube(2.7*s-.75,23.25,4.55,1.5,9,.48,'ribbon',pivot=[s*2.7,32,4.6],rotation=[6,0,8*s]))
    else:
        head=[cube(-4.62,29.24,-4.62,9.24,3.95,9.24,'hair','hat',top=4),
              cube(-4,33.15,-3 if i==2 else -1.8,8,1.7 if i==2 else 2.5,7 if i==2 else 5.8,'hair',top=4)]
        if i==3:
            for x in [-10.7,4.48]:head.append(cube(x,30.26,1.9,6.22,1.95,.8,'wing'))
        else:head.append(cube(-2.3,28.2,4.59,4.6,4.2,.42,4))
    bone('armorHead',[0,24,0],head)
    bone('armorBody',[0,24,0],[cube(-4.48,11.73,-2.49,8.96,12.7,4.98,0,'front','back'),
                              cube(-4.72,12.84,-2.67,9.44,1.92,5.34,3,'sash',3)])
    for sign,side in [(1,'Right'),(-1,'Left')]:
        width=[5.18,5.18,4.76,6.24][i]; depth=[5.7,5.7,4.88,7.5][i]
        bone('armor'+side+'Arm',[5*sign,22,0],[cube(6*sign-width/2,14.4,-depth/2,width,10.1,depth,'arm',top=0)])
        leg='armor'+side+'Leg';pivot=[2*sign,12,0]
        bone(leg,pivot,[])
        bone('sock'+side,pivot,[cube(.03 if sign==1 else -4.36,.27,-2.34,4.33,11.93,4.68,'sock',top=1)],leg)
        # Two independent panels follow vanilla leg poses, including crouching and riding.
        length=[9.35,9.35,6.57,8.9][i];width=4.99 if i!=2 else 4.62
        bone('hem'+side,pivot,[cube(0 if sign==1 else -width,12.36-length,-2.78,width,length,5.56,
                 'hem1' if sign==1 else 'hem2','hem1' if sign==1 else 'hem2','hem2' if sign==1 else 'hem1',1)],leg)
        bootHeight=2.55 if i<2 else 4.85
        bone('armor'+side+'Boot',pivot,[cube(.02 if sign==1 else -4.56,-.12,-3.05,4.54,bootHeight,5.61,'boot',top=4)])
    desc=dict(identifier='geometry.'+SUITS[i]+'_robe',texture_width=256,texture_height=128,
              visible_bounds_width=3,visible_bounds_height=3,visible_bounds_offset=[0,1,0])
    write(A/f'geo/{SUITS[i]}_robe.geo.json',{'format_version':'1.12.0','minecraft:geometry':[dict(description=desc,bones=bones)]},True)
    return atlas,uv


def scales(im,box):
    main,fold,light,edge,belt=DYES[4]
    x0,y0,x1,y1=box
    patch=Image.new('RGBA',(x1-x0+1,y1-y0+1),fold);d=ImageDraw.Draw(patch)
    for y in range(0,patch.height,4):
        for x in range(-6+(y//4%2)*3,patch.width,6):
            d.rectangle((x,y,x+4,y+2),main);d.line((x+1,y+3,x+3,y+3),main)
            d.line((x+1,y,x+3,y),light);d.point((x+1,y+1),'#9aa660')
    im.paste(patch,(x0,y0))


def crocodile_armor():
    folder=T/'models/armor';folder.mkdir(parents=True,exist_ok=True)
    for layer in [1,2]:
        im=Image.new('RGBA',(128,64));d=ImageDraw.Draw(im)
        main,fold,light,edge,belt=DYES[4]
        if layer==1:
            scales(im,(16,0,47,15));scales(im,(0,16,63,31))
            d.rectangle((16,22,31,31),(0,0,0,0));d.rectangle((13,26,34,31),(0,0,0,0))
            d.line((15,21,32,21),edge);d.line((19,20,28,20),BRONZE)
            scales(im,(40,32,71,39));scales(im,(32,40,79,63))
            d.polygon([(41,40),(54,40),(49,44),(46,44)],(0,0,0,0));d.line([(40,40),(46,45),(49,45),(55,40)],edge,2)
            for y in range(46,61,3):
                d.rectangle((43,y,52,y+1),'#aa965e');d.line((44,y,51,y),edge)
                d.rectangle((70,y-5,73,y-3),fold);d.line((71,y-5,72,y-5),light)
            d.rectangle((32,59,79,63),belt);d.rectangle((45,59,50,62),BRONZE,edge)
            scales(im,(88,32,95,39));scales(im,(80,40,111,56));d.line((80,55,111,55),edge,2)
            scales(im,(0,52,31,63));scales(im,(16,32,23,39));d.line((0,53,31,53),edge);d.line((0,63,31,63),belt,2)
        else:
            scales(im,(32,40,79,49));scales(im,(40,32,71,39));scales(im,(8,32,23,39));scales(im,(0,40,31,61))
            d.line((0,42,31,42),edge);d.line((0,51,31,51),belt,2)
        grain(im,99+layer,7).save(folder/f'crocodile_layer_{layer}.png')


def icons(i,atlas=None,uv=None):
    main,fold,light,edge,belt=DYES[i]
    def textile(key,rect):
        x,y,w,h=uv[key];a,b,c,e=rect
        im.alpha_composite(atlas.crop((x,y,x+w,y+h)).resize((c-a+1,e-b+1),Image.Resampling.NEAREST),(a,b))
    if i<4:
        im=Image.new('RGBA',(32,32));d=ImageDraw.Draw(im)
        for y in (7,3):
            d.polygon([(2,y+11),(17,y+1),(29,y+4),(29,y+13),(15,y+22),(2,y+19)],fold,INK)
            d.polygon([(3,y+11),(17,y+2),(28,y+4),(14,y+14)],main)
            d.line([(3,y+12),(15,y+15),(28,y+5)],light,2)
            d.line([(4,y+15),(14,y+18),(25,y+11)],main,2)
            d.line([(7,y+9),(19,y+12),(19,y+18)],GOLD,3)
            d.line((8,y+8,19,y+11),HIGH)
        tile(CLOTH[i],grain(im,73,6))
    for j,part in enumerate(PARTS):
        im=Image.new('RGBA',(32,32));d=ImageDraw.Draw(im)
        if j==0:
            if i<2:
                for x,s in [(8,-1),(21,1)]:
                    d.line((x,16,x+3*s,29),INK,4);d.line((x,17,x+3*s,28),BLACK,2);d.line((x+3*s-1,28,x+3*s+1,28),edge,2)
                d.rounded_rectangle((8,3,23,14),5,BLACK,INK);d.line((12,5,19,5),'#54505f')
                d.rectangle((2,11,29,12),JADE);d.ellipse((0,9,5,14),JADE,fold)
                d.rounded_rectangle((5,10,26,21),3,BLACK,INK)
                textile('lotus',(6,10,25,18));d.line((6,20,25,20),edge,2)
            elif i<4:
                if i==3:
                    for x in (0,24):d.rectangle((x,16,x+7,20),BLACK,INK);d.line((x+1,17,x+6,17),'#54505f')
                x=8 if i==3 else 4
                d.rounded_rectangle((x+1,5,30-x,19),4,BLACK,INK);d.line((x+5,7,25-x,7),'#494657')
                d.rectangle((x-1,12,32-x,25),BLACK,INK);textile('hat',(x,13,31-x,24))
            else:
                scales(im,(4,6,27,25));d.rectangle((4,6,27,25),outline=INK,width=2)
                d.rectangle((10,16,21,26),(0,0,0,0));d.line([(9,24),(9,15),(22,15),(22,24)],fold,2)
                d.line((9,14,22,14),edge,2)
        elif j==1:
            if i<4:
                for x in (1,24):
                    d.rectangle((x-1,5,x+7,20),fold,INK);textile('arm',(x,6,x+6,19))
                d.rectangle((7,4,24,28),main,INK);textile('front',(8,5,23,25));textile('sash',(8,21,23,24))
                d.line((8,26,23,26),light);d.line((11,4,20,4),BLACK,2)
            else:
                scales(im,(2,5,29,15));scales(im,(7,5,24,27));d.rectangle((7,5,24,27),outline=fold, width=2)
                d.polygon([(11,5),(15,10),(20,5)],(0,0,0,0));d.line([(10,5),(15,11),(21,5)],edge,2)
                for y in [14,17,20,23]:d.line((12,y,19,y),edge,2)
                d.line((8,25,23,25),belt,2)
        elif j==2:
            for x in (5,17):
                d.rectangle((x,4,x+9,28),main,INK)
                if i==4:scales(im,(x+1,6,x+8,27))
                else:textile('sock',(x+1,5,x+8,27))
                d.line((x+1,24,x+8,24),main if i==0 else edge,2)
            if i>=2:
                d.rectangle((5,3,26,13),main,INK);d.rectangle((6,5,25,8),belt);d.rectangle((13,5,18,8),BRONZE,edge)
            else:
                for x in (5,17):d.rectangle((x-2,25,x+7,29),PEARL,fold)
        else:
            for x in [2,17]:
                base=BLACK if i!=4 else main
                d.polygon([(x,26),(x,20),(x+4,16),(x+4,8),(x+12,8),(x+12,26)],base,INK)
                d.rectangle((x+5,9,x+11,15),main);d.line((x+4,9,x+12,9),edge,2)
                d.line([(x+1,22),(x+5,20),(x+7,22),(x+9,20),(x+8,18)],edge,1)
                d.line((x+1,25,x+11,25),PEARL if i<2 else BRONZE,2)
        tile(SUITS[i]+'_'+part,grain(im,71,5))


def saber():
    from relics import part
    im=Image.new('RGBA',(32,32));d=ImageDraw.Draw(im)
    d.rectangle((3,3,28,28),'#542022',INK);d.rectangle((5,5,26,26),RED,GOLD,2)
    for y in [9,23]:d.line((7,y,24,y),BRONZE)
    cloud(d,9,14,HIGH);d.line((7,21,24,21),GOLD)
    for x in (2,28):
        for y in (6,12,18,24):d.line((x,y,x+2,y),HIGH,2)
    tile('embroidery',grain(im))
    im=Image.new('RGBA',(16,64));d=ImageDraw.Draw(im)
    for x,c in enumerate(['#5a6273','#748396','#c4d3d5','#576071','#748599','#a5b7c9','#b0c1ce','#c1d0d9',
                          '#becad8','#bdcbd5','#cfdbde','#eaf5f2','#ffffff','#fffeef','#f5f4e9','#a2b8c7']):d.line((x,0,x,63),c)
    for y in (3,16,42,46):d.line((5,y+6,12,y),'#dae6ed',2)
    for y in (54,57,61):d.line((3,y,6,y-2),BRONZE,2)
    textures=dict(blade=tile('saber_blade',grain(im,1,3)))
    im=Image.new('RGBA',(16,32),BLACK);d=ImageDraw.Draw(im)
    for y in range(-8,36,8):
        d.line((0,y,15,y+8),'#5b2820',3);d.line((0,y+8,15,y),'#c04627',3);d.line((0,y+6,15,y-2),'#e37b3c')
    textures['grip']=tile('saber_wrap',grain(im))
    im=Image.new('RGBA',(16,16),BRONZE);d=ImageDraw.Draw(im)
    d.rectangle((1,1,14,14),GOLD,HIGH,2);d.rectangle((3,4,12,11),RUST,BRONZE)
    for x in (4,11):d.rectangle((x,5,x+1,10),HIGH)
    textures['brass']=tile('saber_brass',grain(im));textures['particle']=textures['brass']
    parts=[part([7.19,-.63,7.2],[8.81,5.48,8.8],'grip'),part([6.94,-1.38,7.02],[9.06,-.43,8.98],'brass'),
           part([5.45,5.3,6.6],[10.55,6.07,9.4],'brass'),part([6.84,6.07,7.39],[9.16,7.2,8.61],'brass')]
    # Offset the spine at the tip. The exposed bevel continues around the blade.
    for a,b,x1,x2 in [(7.2,16,7,9),(16,19,6.8,8.8),(19,20.5,6.53,8.53),(20.5,21.6,6.25,8.02),
                       (21.6,22.5,6,7.55),(22.5,23.2,5.85,6.96),(23.2,23.96,5.72,6.29)]:
        shape=part([x1,a,7.7],[x2,b,8.3],'blade','blade',None,[0,round((23.96-b)*.95,3),16,round((23.96-a)*.95,3)])
        for side,x in [('east',13),('west',1)]:shape['faces'][side]['uv']=[x,0,x+1,16]
        parts.append(shape)
    display=read(A/'models/item/peach_sword.json')['base']['display']
    model={'loader':'neoforge:separate_transforms','base':dict(parent=V+'block/block',render_type=V+'cutout',
        textures=textures,elements=parts,display=display),'perspectives':{'gui':dict(parent=V+'item/generated',textures=dict(layer0=M+'item/xiuchun_saber'))}}
    write(A/'models/item/xiuchun_saber.json',model,True)
    im=Image.new('RGBA',(32,32));d=ImageDraw.Draw(im)
    d.polygon([(8,20),(22,6),(26,3),(29,1),(29,6),(27,10),(13,24)],'#9cacbd',BLACK)
    d.line([(12,22),(25,9),(28,4)],'#f7ffff',2);d.line((13,17,22,8),'#d2e6ef')
    d.line((2,29,11,20),INK,5);d.line((2,29,11,20),RED,2)
    for x in (3,6,9):d.line((x-1,30-x,x+1,32-x),GOLD)
    d.line((6,16,16,26),INK,5);d.line((6,16,16,26),GOLD,3);d.line((6,15,16,25),HIGH)
    d.rectangle((1,26,5,30),GOLD,INK);d.point((3,28),HIGH)
    tile('xiuchun_saber',im)


def book():
    advice=[('靛蓝布匹修补。每张符有两成机会省一份灵墨，法器也有两成机会免一次磨损。黑狗血仍按张扣除。',
             'Repair with indigo cloth. Each talisman has a 20% chance to save its ink. Ritual tools have the same chance to avoid wear. Blood use stays the same.'),
            ('明黄布匹修补。对志怪增伤一成，受伤少一成半。尸毒感染概率减半。普通封印延长四分之一，尸王仍只定身两秒。',
             'Repair with yellow cloth. Deal 10% more and take 15% less damage against spirits. Halve infection risk. Seals last 25% longer, except on the Corpse King.'),
            ('黑色羊毛修补。移速提高一成，攻速提高百分之五，摔伤减少两成。配绣春刀近战增伤百分之五。刀用铁锭修补。',
             'Repair with black wool. Gain 10% speed and 5% attack speed, and take 20% less fall damage. The Xiuchun Saber deals 5% more melee damage. Repair it with iron ingots.'),
            ('四件均用红色羊毛修补，包括乌纱帽。村民绿宝石报价降一成半，最低一枚。道观按整单减一成，委托铜钱多一成，零头舍去。',
             'Use red wool for all four repairs, even the black cap. Pay 15% fewer emeralds, at least one. Save 10% on temple orders and get 10% more commission coins, rounded down.'),
            ('鳄鱼皮修补。穿两件鳄鱼便不主动攻击你。穿齐后，游速提升四分之一，水下呼吸可达三十秒，水中看得更远。八格内自己的宠物也受保护。攻击鳄鱼后仍会遭到反击。',
             'Repair with hide. Two pieces deter crocodiles. All four grant 25% swim speed, 30s of air, clearer underwater vision and protection for your pets within eight blocks. They still retaliate.')]
    for index,lang in enumerate(['zh_cn','en_us']):
        pages=[dict(type='patchouli:text',text=['$(bold)制衣$()$(br2)两块同色羊毛加一根线，得四匹布。金线、线和纸能绣出两件通用刺绣。穿齐同一套的头、胸、腿和足，才能发挥全套效果。',
              'Use two wool of the same color and one string for four cloth. Combine gold thread, string and paper for two panels. Equip the matching head, chest, legs and feet for a full bonus.'][index])]
        def pair(a,b):pages.append(dict(type='patchouli:crafting',recipe=M+a,recipe2=M+b))
        pair(*CLOTH[:2]);pair(*CLOTH[2:4]);pair('gold_thread','embroidery')
        for i,s in enumerate(SUITS):
            pages.append(dict(type='patchouli:text',text='$(bold)'+SET[i][index]+'$()$(br2)'+advice[i][index]))
            pair(s+'_helmet',s+'_chestplate');pair(s+'_leggings',s+'_boots')
            if s=='guard':pages.append(dict(type='patchouli:crafting',recipe=M+'xiuchun_saber'))
        folder=A/'patchouli_books/minsu_zhiguai'/lang/'entries'
        write(folder/'garments.json',dict(name=['衣冠与佩刀','Robes and Saber'][index],category=M+'basics',
                icon=M+'guard_chestplate',sortnum=23,pages=pages))


def generate():
    resources()
    for i in range(4):icons(i,*robe(i))
    write(A/'animations/robes.animation.json',dict(format_version='1.8.0',animations={}))
    icons(4);crocodile_armor();saber();book()


if __name__=='__main__':generate()
