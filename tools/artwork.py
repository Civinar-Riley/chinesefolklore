"""Small, reproducible pixel art for the first playable build."""
from PIL import Image, ImageDraw, ImageColor, ImageOps, ImageEnhance
from random import Random
from itertools import product
import peachwood

rng = Random(271228)
woods = dict(zip('oak spruce birch jungle acacia dark_oak mangrove cherry bamboo peach'.split(),
                 'b98950 785032 d9bf84 ad684e c96336 523222 9d423a e797a1 c3a54d c68065'.split()))

def color(base, delta=0):
    return tuple(max(0,min(255,c+delta)) for c in ImageColor.getrgb('#'+base))

def field(base, jitter=8, grain=False, size=16):
    img=Image.new('RGBA',(size,size))
    lines=[rng.randint(-12,12) if grain else 0 for i in range(size)]
    for x,y in product(range(size),repeat=2):img.putpixel((x,y),color(base,lines[y]+rng.randint(-jitter,jitter)))
    return img

def make_lattice(root,tex,wood,name,idx):
    if idx == 1:
        from window_art import dragon, dragon_cut
        img = peachwood.lattice(dragon_cut()) if wood == 'peach' else dragon(woods[wood])
        img.save(tex/'block'/(name+'.png'))
        return
    original=Image.open(root/'建模参考'/'木窗格-1.png').convert('RGBA')
    # A shared rail is half a sixteenth per pane. Keep only three pixels of flat rim beneath it.
    original=original.crop((3,3,125,125)).resize((128,128), Image.Resampling.NEAREST)
    mask=original.getchannel('A').point(lambda a:255 if a>=130 else 0)
    if wood == 'peach':
        peachwood.lattice(mask.point(lambda a: int(bool(a)))).save(tex/'block'/(name+'.png'))
        return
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
    peachwood.accessories(t)
    # The retired wood generator consumed 5,693 32-bit draws on this seed.
    # Keep the sequence for clay, crops, ores and all subsequent art unchanged.
    rng.getrandbits(5693 * 32)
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
    from surfaces import stone
    for n in ['meander_stone_bricks','cloud_stone_bricks']:
        field('8c9393')  # Preserve the seeded sequence for the unrelated textures below.
        save(n,stone(n,0))
    im=field('435367');d=ImageDraw.Draw(im)
    for x in range(16):
        for y in range(16):im.putpixel((x,y),color('435367',[-18,18,4,-6][x%4]+(10 if y%8==0 else -23 if y%8==7 else 0)+rng.randint(-4,4)))
    save('roof_tiles',im)
    for n,base in [('wet_blue_brick','908b82'),('blue_brick','586778'),('unfired_tile','a89a89'),('roof_tile','41546b')]:
        im=blank();d=ImageDraw.Draw(im);d.polygon([(1,7),(10,3),(14,5),(14,9),(5,13),(1,11)],fill=color(base,-23),outline=color(base,-49));d.polygon([(1,7),(10,3),(14,5),(5,9)],fill=color(base,35));d.line((5,9,14,5),color(base,60))
        if 'tile' in n:d.line([(2,6),(4,6),(6,8),(14,5)],color(base,-18),2);d.line((3,7,11,4),color(base,65))
        icon(n,im)
    # Cinnabar now uses its own seed. Advance the original stream for unrelated crops.
    for base in ('dc321d','ff6732','776963','383237'):
        field(base,8 if base in ('dc321d','ff6732') else 11,base=='383237')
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
    # Keep the paper lantern RNG independent of the new incense icons.
    for _ in range(70):
        y=rng.randint(6,11);rng.randint(12-y,3+y);rng.randint(-38,42)
    im=blank(18);d=ImageDraw.Draw(im)
    for x in [2,5,8,11,14]:d.polygon([(x,15),(x-2,10),(x,5 if x==8 else 8),(x+2,10)],fill='#9edccb',outline='#345953')
    d.line((3,15,14,15),'#f5cc75');d.point((8,2),'#fff5b2');save('calm',im,'mob_effect')
    for lit in [True,False]:
        im=field('ffe7a3' if lit else '997553',5);d=ImageDraw.Draw(im)
        for i in (1,6,10,14): d.line((0,i,15,i),'#edbd64' if lit else '#715039')
        save('paper_lit' if lit else 'paper_off',im)
