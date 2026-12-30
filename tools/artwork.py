"""Small, reproducible pixel art for the first playable build."""
from PIL import Image, ImageDraw, ImageColor, ImageOps, ImageEnhance
from random import Random
from itertools import product

rng = Random(271228)
woods = dict(zip('oak spruce birch jungle acacia dark_oak mangrove cherry bamboo peach'.split(),
                 'b98950 785032 d9bf84 ad684e c96336 523222 9d423a e797a1 c3a54d cd7455'.split()))

def color(base, delta=0):
    return tuple(max(0,min(255,c+delta)) for c in ImageColor.getrgb('#'+base))

def field(base, jitter=8, grain=False, size=16):
    img=Image.new('RGBA',(size,size))
    lines=[rng.randint(-12,12) if grain else 0 for i in range(size)]
    for x,y in product(range(size),repeat=2):img.putpixel((x,y),color(base,lines[y]+rng.randint(-jitter,jitter)))
    return img

def make_lattice(root,tex,wood,name,idx):
    if idx == 1:
        from window_art import dragon
        dragon(woods[wood]).save(tex/'block'/(name+'.png'))
        return
    original=Image.open(root/'建模参考'/'木窗格-1.png').convert('RGBA')
    # A shared rail is half a sixteenth per pane. Keep only three pixels of flat rim beneath it.
    original=original.crop((3,3,125,125)).resize((128,128), Image.Resampling.NEAREST)
    mask=original.getchannel('A').point(lambda a:255 if a>=130 else 0)
    pixels=ImageOps.grayscale(original);base=woods[wood]
    img=Image.new('RGBA',mask.size)
    for x,y in product(range(mask.width),range(mask.height)):
        if not mask.getpixel((x,y)):continue
        v=(pixels.getpixel((x,y))-35)//2
        if y==0 or x==0 or not mask.getpixel((x,y-1)) or not mask.getpixel((x-1,y)):v+=31
        elif x==127 or y==127 or not mask.getpixel((x,y+1)) or not mask.getpixel((x+1,y)):v-=35
        img.putpixel((x,y),color(base,v))
    img.save(tex/'block'/(name+'.png'))

def draw_textures(t):
    for folder in ['block','item','mob_effect']:(t/folder).mkdir(parents=True,exist_ok=True)
    def save(n,img,k='block'):img.save(t/k/(n+'.png'))
    def blank(size=16):return Image.new('RGBA',(size,size))
    def icon(n,im):save(n,im,'item')
    # Heartwood, bark and sawn boards
    for n,base in [('peach_log','6a3c34'),('stripped_peach_log','cd7958')]:
        bark=field(base,11,True).transpose(Image.Transpose.ROTATE_90);d=ImageDraw.Draw(bark)
        for i in range(22):
            x,y=rng.randrange(16),rng.randrange(16);d.line((x,y,x,y+rng.randint(1,6)),color(base,rng.choice([-32,25])))
        save(n,bark);end=field('d88e66');d=ImageDraw.Draw(end)
        for i in [0,3,6]:d.rectangle((i,i,15-i,15-i),outline=color(base) if not i else '#b87150')
        d.line((3,3,6,3),'#e9a878');d.point((7,7),'#935033');save(n+'_top',end)
    plank=field('d68967',6,True);d=ImageDraw.Draw(plank)
    for y,x in zip(range(0,16,4),[2,12,5,10]):
        d.line((0,y,15,y),'#f1ab86');d.line((0,y+3,15,y+3),'#a35a47');d.line((x,y,x,y+2),'#9c5440')
        d.line(((x+2)%14,y+1,(x+2)%14+2,y+1),'#c07253')
    save('peach_planks',plank)
    for name,base in [('peach','b8654b'),('vermilion','a53024'),('dark_oak','513224')]:
        timber=field(base,5,True).transpose(Image.Transpose.ROTATE_90);save(name+'_timber',timber)
        ornament=field(base,4,True);d=ImageDraw.Draw(ornament)
        for y in [1,13]:d.line((0,y,15,y),color(base,-34));d.line((0,y+1,15,y+1),'#daa75e')
        for x in (0,8):
            d.line([(x,10),(x,5),(x+6,5),(x+6,10),(x+2,10),(x+2,7),(x+4,7),(x+4,8)],'#e4b265')
        save(name+'_carving',ornament)
    foliage=field('f4b2b6',14);d=ImageDraw.Draw(foliage)
    for i in range(50):
        x,y=rng.randrange(16),rng.randrange(16)
        d.rectangle((x,y,x+rng.randrange(2),y+1),fill=rng.choice(['#cf788b','#ffe2db','#e696a8','#ffcecf','#fcedd8',(0,0,0,0)]))
    save('peach_leaves',foliage)
    sap=blank();d=ImageDraw.Draw(sap);d.line([(7,15),(8,11),(7,6),(10,3)],'#713f32',2);d.line([(8,10),(4,6),(5,3)],'#834b40',2)
    for x,y in [(4,4),(11,7),(9,3),(5,9),(8,7)]:
        d.rectangle((x-2,y-1,x+2,y+1),'#d07b8e');d.rectangle((x-1,y-2,x+1,y+1),'#ffbabb');d.point((x,y-1),'#fff1d8')
    save('peach_sapling',sap)
    for n in ['peach_door_bottom','peach_door_top','peach_trapdoor']:
        im=plank.copy();d=ImageDraw.Draw(im);d.rectangle((0,0,15,15),outline='#894632');d.rectangle((1,1,14,14),outline='#eca580')
        if n!='peach_door_bottom':
            d.rectangle((2,2,13,13),fill=(0,0,0,0),outline='#a55139')
            for i in (5,10):
                d.line((i,2,i,13),'#bb684a');d.line((2,i,13,i),'#bf7053')
            d.rectangle((4,4,11,11),outline='#edab7d')
        else:
            for x in (3,9):d.rectangle((x,3,x+3,12),outline='#90482c');d.line((x+1,4,x+1,10),'#f6b98b')
            d.rectangle((12,1,14,3),fill='#6e4236');d.point((13,2),'#efbe53')
        save(n,im)
    door=blank();door.paste(Image.open(t/'block/peach_door_top.png').resize((8,8),0),(4,0));door.paste(Image.open(t/'block/peach_door_bottom.png').resize((8,8),0),(4,8));icon('peach_door',door)
    for hanging in [False,True]:
        im=blank();d=ImageDraw.Draw(im)
        if hanging:
            for x in (3,12):d.line((x,1,x,6),'#544747',2);d.point((x,3),'#e4c58e')
        else:d.rectangle((7,8,8,15),fill='#8c5336')
        y=5 if hanging else 2;im.paste(plank.crop((0,0,14,8)),(1,y));d.rectangle((1,y,14,y+7),outline='#733e30')
        icon('peach_hanging_sign' if hanging else 'peach_sign',im)
    # Fired clay, masonry and ceramic glazes
    for n,base in [('bluestone','73808a'),('polished_bluestone','85969d'),('lime_wall','e5dfcf'),('aged_lime_wall','c7bfa6'),('rammed_earth','b18a5c')]:
        im=field(base,6 if n!='aged_lime_wall' else 14,n=='rammed_earth');d=ImageDraw.Draw(im)
        if 'bluestone' in n:
            d.rectangle((0,0,15,15),outline=color(base,-18));d.line([(0,14),(0,0),(14,0)],color(base,19))
            if 'polished' not in n:d.line([(0,7),(7,7),(7,9),(15,9)],'#505862');d.line((10,0,10,9),'#505862')
        if 'aged' in n:
            for x in range(16):d.line((x,15-rng.randint(0,3),x,15),'#ad9d7e')
        save(n,im)
    bricks=field('424752');d=ImageDraw.Draw(bricks)
    for y in range(0,16,4):
        for x in range(-4 if y%8 else 0,16,8):
            tile=field(rng.choice(['606a72','6a7377','596369','65727a']),7).crop((0,0,7,3));bricks.paste(tile,(x,y));d.line((x,y,x+5,y),'#7d8893')
    save('blue_bricks',bricks)
    for n in ['mossy','cracked']:
        im=bricks.copy();d=ImageDraw.Draw(im)
        if n=='mossy':
            for i in range(55):d.point((rng.randrange(16),rng.choice([2,3,4,7,10,11,12,15])),rng.choice(['#647442','#445634','#84934e']))
        else:d.line([(3,0),(6,5),(4,7),(6,9),(3,15)],'#33373f');d.line([(6,9),(10,10),(13,7)],'#393c42')
        save(n+'_blue_bricks',im)
    for n in ['meander','cloud']:
        im=field('8c9393');d=ImageDraw.Draw(im);d.rectangle((0,0,15,15),outline='#515962');d.rectangle((1,1,14,14),outline='#bbc3be')
        if n=='meander':d.line([(3,12),(3,3),(12,3),(12,12),(6,12),(6,6),(9,6),(9,9)],'#4c5961',2)
        else:
            for x,y in [(2,6),(6,3),(9,7)]:d.ellipse((x,y,x+4,y+4),outline='#52626c')
            d.line((3,11,12,11),'#4b5960');d.line((4,12,11,12),'#b9c4c5')
        save(n+'_stone_bricks',im)
    im=field('435367');d=ImageDraw.Draw(im)
    for x in range(16):
        for y in range(16):im.putpixel((x,y),color('435367',[-18,18,4,-6][x%4]+(10 if y%8==0 else -23 if y%8==7 else 0)+rng.randint(-4,4)))
    save('roof_tiles',im)
    for n,base in [('wet_blue_brick','908b82'),('blue_brick','586778'),('unfired_tile','a89a89'),('roof_tile','41546b')]:
        im=blank();d=ImageDraw.Draw(im);d.polygon([(1,7),(10,3),(14,5),(14,9),(5,13),(1,11)],fill=color(base,-23),outline=color(base,-49));d.polygon([(1,7),(10,3),(14,5),(5,9)],fill=color(base,35));d.line((5,9,14,5),color(base,60))
        if 'tile' in n:d.line([(2,6),(4,6),(6,8),(14,5)],color(base,-18),2);d.line((3,7,11,4),color(base,65))
        icon(n,im)
    # Cinnabar flecks and faceted rock crystal
    crystal=field('dc321d');d=ImageDraw.Draw(crystal)
    d.polygon([(0,0),(5,0),(8,15),(0,15)],fill='#ff5c25');d.polygon([(11,0),(15,0),(15,15),(8,15)],fill='#a51414');d.line((2,1,3,9),'#ffb052',2);d.line((0,15,15,15),'#8d1310',2)
    save('crystal',crystal);save('crystal_tip',field('ff6732'))
    for deep in [False,True]:
        im=field('383237' if deep else '776963',11,deep);d=ImageDraw.Draw(im)
        for x,y in [(2,2),(8,3),(4,8),(11,10),(6,13),(13,5),(1,12)]:
            d.rectangle((x-1,y,x+2,y+2),fill='#66241d');d.rectangle((x,y-1,x+1,y+1),fill='#cc2618');d.point((x,y-1),'#ff9a49');d.point((x+1,y),'#f7471c')
        save(('deepslate_' if deep else '')+'cinnabar_ore',im)
    im=blank();d=ImageDraw.Draw(im)
    for x,y,w,h in [(6,1,5,11),(2,6,4,7),(9,7,4,7),(5,10,4,5)]:
        d.polygon([(x,y+2),(x+w//2,y),(x+w,y+2),(x+w,y+h),(x,y+h)],'#901615');d.rectangle((x+1,y+2,x+w-1,y+h-1),'#df2819');d.line((x+1,y+1,x+1,y+4),'#ff9c38')
    icon('cinnabar',im)
    # Rice shoots, leaves, nodding seed heads
    for age in range(8):
        im=blank(); d=ImageDraw.Draw(im)
        for j,x in enumerate([3,7,12,5,10]):
            h=2+age*2-(j%3);top=max(1,16-h);bend=1 if j%2 else -1
            d.line((x,15,x+bend,top),'#54702a' if age<6 else '#958034')
            for i in range(2+age//2):
                s=1 if (i+j)%2 else -1; y=15-int((15-top)*i/(2+age//2))
                d.line((x,y,x+s*(1+age//3),max(top,y-2-age//3)),['#90b443','#72a835','#749b32','#629132','#648b29','#91a436','#ac9e39','#b99c40'][age])
            if age>=5:
                for i in range(age-3):
                    xx=x+bend*(1+i//2);yy=top+i
                    d.point((xx,yy),'#cfb54b' if age<7 else '#ffdb72');d.point((xx+bend,yy+1),'#a17929' if age<7 else '#eed08a')
        save('glutinous_rice_crop_'+str(age),im)
    im=blank();d=ImageDraw.Draw(im)
    for x,y in [(3,9),(6,6),(9,3),(10,9),(6,11),(2,4)]:
        d.line((x,y+3,x+3,y),'#947a53',3);d.line((x,y+2,x+2,y),'#eee0b5',2);d.line((x+1,y+1,x+2,y),'#fffdeb')
    icon('glutinous_rice',im)
    # Dings: dark cast bronze, rubbed edges and verdigris scrollwork
    for n,c in [('bronze','37534b'),('bronze_rim','987044'),('sandalwood','daa660'),('ash','8e8378'),('lacquer','991f18'),('ember','ff6021')]:
        im=field(c,13,True)
        if 'bronze' in n:
            d=ImageDraw.Draw(im)
            for i in range(33):d.point((rng.randrange(16),rng.randrange(16)),rng.choice(['#407266','#315749','#906434']))
        save(n,im)
    mask=field('304c44',14,size=32);d=ImageDraw.Draw(mask)
    for y in (0,24):
        for x in range(0,32,8):
            d.rectangle((x,y,x+7,y+7),fill='#473527');d.line([(x,y+6),(x,y+1),(x+6,y+1),(x+6,y+6),(x+2,y+6),(x+2,y+3),(x+4,y+3)],'#b0874e')
    for side in [0,1]:
        def stroke(points,c,w=1):d.line([(31-x if side else x,y) for x,y in points],c,w)
        stroke([(15,23),(14,12),(10,9),(6,9),(4,12),(7,12)],'#c39350',2)
        stroke([(12,16),(8,13),(2,13),(3,18),(8,20),(11,19),(12,16)],'#9f713e',2)
        stroke([(5,15),(8,15),(9,17),(6,17),(5,15)],'#e3b670')
        stroke([(0,20),(4,23),(10,23),(12,21)],'#a67f48')
    save('taotie',mask)
    for n in ['incense','lit_incense']:
        im=blank();d=ImageDraw.Draw(im)
        for x in ([4] if n=='lit_incense' else [2,5,8]):
            d.line((x,14,x+5,2),'#643621',2);d.line((x,13,x+5,2),'#e2ad60');d.line((x,14,x+1,11),'#c53222',2)
            if n=='lit_incense':d.rectangle((x+4,2,x+6,3),'#f44812');d.point((x+5,1),'#ffe889');d.point((x+4,0),'#cec7ba')
        icon(n,im)
    im=blank();d=ImageDraw.Draw(im);d.polygon([(1,11),(6,6),(10,6),(14,11),(12,13),(4,13)],'#625956')
    for i in range(70):
        y=rng.randint(6,11);x=rng.randint(12-y,3+y);d.point((x,y),color('afa598',rng.randint(-38,42)))
    icon('incense_ash',im)
    im=blank(18);d=ImageDraw.Draw(im)
    for x in [2,5,8,11,14]:d.polygon([(x,15),(x-2,10),(x,5 if x==8 else 8),(x+2,10)],fill='#9edccb',outline='#345953')
    d.line((3,15,14,15),'#f5cc75');d.point((8,2),'#fff5b2');save('calm',im,'mob_effect')
    for lit in [True,False]:
        im=field('ffe7a3' if lit else '997553',5);d=ImageDraw.Draw(im)
        for i in (1,6,10,14): d.line((0,i,15,i),'#edbd64' if lit else '#715039')
        save('paper_lit' if lit else 'paper_off',im)
    for hanging in [False,True]:
        folder=t/'entity/signs'/('hanging' if hanging else ''); folder.mkdir(parents=True, exist_ok=True)
        sign=Image.new('RGBA',(64,32))
        for x in range(0,64,16):
            for y in [0,16]:sign.paste(plank,(x,y))
        if hanging: ImageDraw.Draw(sign).rectangle((0,0,63,5),'#624938')
        sign.save(folder/'peach.png')
    for chest in [False,True]:
        folder=t/'entity'/('chest_boat' if chest else 'boat');folder.mkdir(parents=True,exist_ok=True)
        hull=Image.new('RGBA',(128,128 if chest else 64))
        for x in range(0,128,16):
            for y in range(0,hull.height,16): hull.paste(plank,(x,y))
        d=ImageDraw.Draw(hull)
        for y in [15,27,39,51]:d.line((0,y,127,y),'#703225')
        if chest:
            d.rectangle((0,59,48,96),'#a26231');d.rectangle((0,59,48,96),outline='#653e26',width=2)
            for x in [0,12,24,36,47]:d.line((x,59,x,96),'#442d20',2)
            for y in [72,75,88,95]:d.line((0,y,48,y),'#482b20')
            d.rectangle((0,59,5,64),'#ffd997')
        hull.save(folder/'peach.png')
        im=blank();d=ImageDraw.Draw(im);d.polygon([(0,7),(5,5),(15,7),(14,11),(9,14),(2,12)],'#813c2b');d.polygon([(1,8),(5,6),(14,8),(9,11)],'#ffc79b');d.line([(1,9),(9,12),(14,9)],'#dc8462');d.line((2,3,9,10),'#984833',2)
        if chest:
            d.rectangle((7,3,13,9),'#b86a2d',outline='#593820');d.line((7,5,13,5),'#543129');d.rectangle((10,5,11,6),'#ffe2a5')
        icon('peach_chest_boat' if chest else 'peach_boat',im)
