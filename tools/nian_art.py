"""Scale, fur, eye and metal paintings shared by the Nian rig and festival souvenirs."""
from math import cos, sin, pi
from PIL import Image, ImageDraw, ImageEnhance
from craft import grain, surface, save, tint

INK='#151320'; BLACK='#112129'; DEEP='#172f3d'; SCALE='#184851'; JADE='#24736f'
MINT='#6faba0'; BROWN='#69341f'; OCHRE='#b86526'; GOLD='#eb9c30'; HIGH='#ffdd74'
PEARL='#fff1bc'; IVORY='#e4c392'; TAN='#a6663d'; RED='#c32424'; FIRE='#fa4c20'
WINE='#6e1224'; RUBY='#92162c'; ROSE='#ff8a39'; WHITE='#fff8dc'
N=64


def scales(base,highlight,detail):
    im=Image.new('RGB',(N,N),base);p=ImageDraw.Draw(im)
    for j in range(-1,9):
        for x in range(-8 if j%2 else 0,72,16):
            y=8*j
            for k,c in [(0,BLACK),(2,highlight),(3,base)]:
                p.polygon([(x+k,y),(x+15-k,y),(x+13-k,y+7-k),(x+8,y+10-k),(x+3+k,y+7-k)],c)
            p.line((x+5,y+4,x+8,y+6,x+10,y+5),detail,2)
            if (x//8+j*3)%5==0:p.point((x+3,y+4),HIGH)
    return im


def mane(shadow,base,light):
    im=Image.new('RGB',(N,N),base);p=ImageDraw.Draw(im)
    for x in range(-10,72,13):
        p.polygon([(x,0),(x+7,0),(x+1,20),(x+5,34),(x+11,51),(x+5,64),(x-1,64),
                   (x+3,50),(x-5,21)],shadow)
        p.line((x+9,0,x+5,18,x+7,31,x+12,43),light,3)
        p.line((x+9,24,x+11,34,x+14,41),tint(light,25))
        p.line((x+15,45,x+14,55,x+10,63),light,2)
    return im


def ring(p,x,y,r,c):p.ellipse((x-r,y-r,x+r,y+r),c)


def coil(p,x,y,r,start=0):
    pts=[]
    for i in range(65):
        a=i*.15+start;dist=r*(1-i/72)
        pts.append((round(x+dist*cos(a)),round(y+dist*sin(a))))
    for w,c in [(max(3,r//2),INK),(max(2,r//3),GOLD),(max(1,r//8),HIGH)]:p.line(pts,c,w,joint='curve')


def scroll(base):
    im=Image.new('RGB',(N,N),base);p=ImageDraw.Draw(im)
    for i,c in [(0,WINE),(3,RED),(6,ROSE),(9,RUBY)]:p.ellipse((i,i,63-i,63-i),c)
    coil(p,32,31,26,-.7)
    return im


def mask():
    # Compact continuous face for the lantern paper, separate from the moving head.
    im=mane(WINE,RED,FIRE);p=ImageDraw.Draw(im)
    p.polygon([(1,10),(9,4),(25,11),(32,2),(40,11),(55,4),(62,10),(61,36),(52,55),
               (33,62),(12,55),(2,36)],GOLD,INK,2)
    p.polygon([(4,15),(29,22),(32,18),(35,22),(59,15),(59,31),(49,46),(32,52),(14,46),(4,31)],RUBY)
    for x,s in [(17,-1),(46,1)]:
        for r,c in [(13,INK),(11,JADE),(10,PEARL),(8,INK),(5,GOLD),(4,INK)]:ring(p,x,28,r,c)
        ring(p,x-2,25,2,WHITE)
        for w,c in [(7,INK),(5,HIGH),(2,WHITE)]:p.line((x-11*s,21,x+4*s,12,x+12*s,12),c,w)
        p.polygon([(x-4,44),(x+4,42),(x,56)],PEARL,INK)
    p.rounded_rectangle((22,34,41,44),4,INK);p.line((24,36,37,36,39,40),MINT,2)
    p.line((22,46,32,44,42,46),PEARL,3);p.line((21,51,32,54,43,51),INK,3)
    ring(p,32,11,6,INK);ring(p,32,11,4,JADE);ring(p,31,10,2,HIGH)
    return im


def eye():
    im=Image.new('RGB',(N,N),WINE);p=ImageDraw.Draw(im)
    for i,c in [(0,INK),(3,GOLD),(5,HIGH),(7,BLACK),(10,JADE),(12,MINT),(14,PEARL),
                (17,WHITE),(19,INK),(22,OCHRE),(24,GOLD),(26,HIGH)]:
        p.ellipse((i,i,63-i,63-i),c)
    ring(p,31,33,10,INK);ring(p,26,25,5,WHITE);ring(p,38,38,2,PEARL)
    p.arc((6,6,57,57),18,148,OCHRE,3)
    return im


def rim():
    im=surface(OCHRE,'metal',N);p=ImageDraw.Draw(im)
    for k in (0,1):
        for y,c in [(0,INK),(3,GOLD),(6,HIGH),(10,BROWN),(13,SCALE)]:
            a=63-y if k else y;p.line((0,a,63,a),c,4)
    p.rectangle((0,14,63,49),DEEP)
    for x in (0,32):
        path=(x,44,x+27,44,x+27,20,x+7,20,x+7,35,x+18,35,x+18,28)
        p.line(path,GOLD,5);p.line(path,HIGH,2);p.line((x+27,20,x+32,20),GOLD,4)
    return im


def flank():
    im=scales(SCALE,JADE,MINT);p=ImageDraw.Draw(im)
    for x,y in [(10,18),(34,24),(57,17)]:
        for w,c in [(10,DEEP),(6,JADE),(3,MINT)]:p.line((x-9,y-19,x-1,y-4,x+4,y+18,x+8,y+25),c,w)
    for w,c in [(6,INK),(4,OCHRE),(2,HIGH)]:
        p.line((0,44,16,44,29,33,42,33,52,24,64,24),c,w)
        p.line((13,54,25,54,33,47,48,47,54,42,64,42),c,w)
    coil(p,16,36,10,1.58);coil(p,46,40,8,1.6)
    return im


def chest():
    im=mane(WINE,RUBY,RED);p=ImageDraw.Draw(im)
    for y,c in [(3,INK),(6,GOLD),(9,PEARL),(12,INK),(15,GOLD)]:
        p.line((0,y,32,y+23,63,y),c,4)
    for r,c in [(15,INK),(13,GOLD),(11,HIGH),(9,JADE),(5,BLACK),(3,RED)]:ring(p,32,35,r,c)
    return im


def palette():
    art={
        'scale':scales(SCALE,JADE,MINT),'dark':scales(DEEP,SCALE,JADE),
        'jade':scales(JADE,MINT,'#92b88d'),'flank':flank(),
        'mane':mane(WINE,RED,FIRE),'red':mane('#491326',RUBY,RED),
        'flame':mane(RED,FIRE,ROSE),'curl':scroll(RED),
        'gold':surface('#d38b30','metal',N),'bronze':surface('#9f622c','metal',N),
        'horn':surface('#edab3b','metal',N),'tusk':surface(IVORY,'silk',N),
        'fur':mane('#b48659','#e8c895',WHITE),'snow':mane(IVORY,PEARL,WHITE),
        'ink':surface('#201b28','stone',N),'teal':surface('#226561','metal',N),
        'eye':eye(),'mask':mask(),'rim':rim(),'chest':chest(),
        'nose':surface('#1d2128','stone',N),'mouth':surface('#45101f','silk',N),
        'muzzle':surface(IVORY,'silk',N),'ear':surface(RUBY,'silk',N),
        'brow':mane(RED,FIRE,ROSE),'claw':surface('#efd59e','metal',N),
        'tongue':surface('#c23738','silk',N),'paw':surface('#193238','stone',N),
    }
    p=ImageDraw.Draw(art['horn'])
    for y in (12,43):
        p.line((0,y,19,y+6,45,y+3,63,y-4),OCHRE,4);p.line((0,y-2,19,y+4,45,y+1,63,y-6),HIGH,3)
    p=ImageDraw.Draw(art['nose'])
    p.line((4,21,16,10,49,10,61,21),JADE,5);p.line((9,16,20,10,35,10),MINT,3)
    for x in (14,49):
        ring(p,x,39,10,INK);p.arc((x-10,29,x+10,49),15,150,'#49505b',3)
    p.line((31,39,31,63),INK,4)
    p=ImageDraw.Draw(art['muzzle'])
    for x in [4,13,22,40,49,58]:
        p.ellipse((x-1,34+x%7,x+2,39+x%7),TAN)
        p.line((x,54,x+3,63),PEARL,2)
    p.line((31,0,31,49),BROWN,3);p.line((0,50,16,58,31,48,45,58,63,50),BROWN,3)
    p=ImageDraw.Draw(art['ear']);p.polygon([(5,11),(47,16),(60,59),(18,50)],GOLD,INK,3)
    p.polygon([(11,18),(43,20),(52,51),(22,44)],WINE);p.line((17,21,27,37,43,46),FIRE,4)
    p=ImageDraw.Draw(art['brow']);coil(p,32,31,24)
    p=ImageDraw.Draw(art['paw'])
    for x in (12,32,52):p.arc((x-11,22,x+11,69),180,360,JADE,3)
    return {k:grain(v,514+i,4) for i,(k,v) in enumerate(art.items())}


def horn_icon():
    im=Image.new('RGBA',(64,64));p=ImageDraw.Draw(im)
    p.polygon([(4,50),(10,38),(18,34),(19,26),(30,21),(34,11),(53,3),(60,4),(49,15),
               (44,25),(44,35),(39,43),(36,56),(24,62),(10,59)],INK)
    p.polygon([(7,50),(13,39),(21,35),(22,28),(33,23),(36,13),(55,5),(46,14),(41,26),
               (42,34),(36,42),(33,55),(24,59),(11,56)],OCHRE)
    p.polygon([(8,49),(14,40),(22,36),(23,28),(33,24),(37,13),(53,6),(40,21),(34,35),(22,54)],GOLD)
    p.line((14,41,25,36,25,30,34,25,39,15,50,8),HIGH,3)
    for pts in [(13,39,31,43,37,51),(23,28,35,32,40,37),(35,18,44,22)]:
        p.line(pts,BROWN,3);p.line([v-1 if i%2 else v for i,v in enumerate(pts)],HIGH)
    p.polygon([(5,49),(19,50),(34,56),(25,61),(11,59)],JADE,INK,2)
    p.line((9,53,18,54,27,57),MINT,2)
    return grain(im,985,6)


# Texture order is the atlas index used by both entity generation and inspection.
ART=palette()
KEYS=tuple(ART)


def textures():
    atlas=Image.new('RGB',(8*N,4*N),INK)
    for i,name in enumerate(KEYS):atlas.paste(ART[name],(i%8*N,i//8*N))
    save('nian',atlas,'entity')
    for name,tile in [('scale','scale'),('mane','mane'),('gold','gold'),('face','mask'),
                      ('cream','snow'),('curl','curl'),('eye','eye'),('rim','rim'),
                      ('nose','nose'),('horn','horn'),('ear','ear'),('teal','teal'),('ink','ink'),
                      ('muzzle','muzzle'),('tuft','flame'),('brass','bronze')]:save('nian_'+name,ART[tile])
    save('nian_lantern_on',ImageEnhance.Brightness(ART['mask']).enhance(1.18))
    save('nian_lantern_off',ImageEnhance.Brightness(ART['mask']).enhance(.51))
    save('nian_horn',horn_icon(),'item')
