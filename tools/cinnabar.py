"""Cinnabar in brecciated stone, exposed crystal clusters and the mined specimen."""
from random import Random
from PIL import Image, ImageDraw
from craft import B, FACES, block, box, grain, save, surface, tint

# Pixel centres, radius and height of the largest inclusions on each face.
POCKETS = (
    [(16,16,8,7),(26,21,5,5),(43,38,7,9),(34,43,4,4),(16,51,4,4),(54,13,4,3)],
    [(11,41,7,6),(19,37,4,5),(34,25,7,8),(42,19,5,5),(51,48,6,4),(18,9,4,3)],
    [(12,23,5,6),(27,46,7,7),(49,18,8,7),(38,24,6,4),(29,35,4,4),(54,52,4,4)])
COLORS = ['#3c1421','#701024','#9c1423','#ca1c1a','#ed3219','#ff5120','#ff8041','#ffc47d']


def shard(d,x,y,w,h,light=0):
    """A broken rhombohedron, with different cleavage on the top, left and right."""
    def poly(index, *pts):
        d.polygon([(x+round(w*a/8),y+round(h*b/8)) for a,b in pts],COLORS[min(7,index+light)])
    poly(0,(-8,-3),(-4,-8),(5,-7),(8,-3),(7,6),(2,9),(-6,7),(-8,1))
    poly(2,(-7,-2),(-3,-7),(5,-6),(7,-2),(6,5),(1,7),(-5,6))
    poly(4,(-7,-2),(-3,-7),(5,-6),(7,-2),(0,0))
    poly(5,(-7,-2),(-3,-7),(4,-6),(1,-3))
    poly(3,(-7,-2),(0,0),(1,7),(-5,5))
    poly(4,(-7,-2),(-4,-1),(-2,5),(-5,4))
    poly(1,(0,0),(7,-2),(5,5),(1,7))
    poly(3,(0,0),(7,-2),(4,1),(2,4))
    poly(6,(-6,-3),(-3,-7),(1,-6),(-3,-5))
    d.line((x-w//2,y-h+1,x,y-h+1),COLORS[7])


def ore(deep, variant=0):
    rng = Random(615+variant+deep*50)
    base = '#43434d' if deep else '#777477'
    im = surface(base,size=64,seed=314+variant+deep*7)
    d = ImageDraw.Draw(im)
    # Ragged plates carry the red seams. Break strata up before adding the finer grit.
    for _ in range(40):
        x,y = rng.randrange(-10,62),rng.randrange(-5,64)
        w,h = rng.randint(8,21),rng.randint(4,8 if deep else 13)
        v = rng.randint(-14,13)
        p = [(x,y+2),(x+4,y),(x+w-4,y),(x+w,y+2),(x+w-2,y+h-1),(x+5,y+h),(x,y+h-3)]
        d.polygon(p,tint(base,v));d.line(p[3:7],tint(base,v-15));d.line(p[:3],tint(base,v+10))
        d.line((x+3,y+2,x+w//2,y+2),tint(base,v+5))
    for x,y,w,h in POCKETS[variant]:
        a,b = x,y
        for i in range(10):
            u,v = a+rng.randint(-4,5),b+rng.randint(-1,4)
            d.line((a,b,u,v),'#4d2529' if deep else '#683835',2)
            d.line((a,b,u,v),rng.choice(['#812d2b','#bd3925','#69272c']))
            a,b = u,v
        for _ in range(45):
            a,b = round(rng.gauss(x,w*.96)), round(rng.gauss(y,h*.97))
            if 1<=a<=62 and 1<=b<=62:
                d.point((a,b),rng.choice(['#50282a','#673437','#9d2c23','#cf3c25','#db5942']))
        for _ in range(3):
            a,b = x+rng.randint(-w-2,w+2),y+rng.randint(-h-2,h+2)
            if 3<a<60 and 3<b<60:shard(d,a,b,rng.randint(1,3),rng.randint(2,3))
        shard(d,x,y,w,h)
    return grain(im,seed=52+variant,amount=5)


def crystal(top=False):
    im = Image.new('RGB',(32,32),'#ba1618')
    d = ImageDraw.Draw(im)
    if top:
        d.polygon([(0,0),(31,0),(26,6),(7,7),(0,21)],'#ff7d37')
        d.polygon([(0,21),(8,7),(22,6),(31,1),(31,24),(11,31),(0,31)],'#ef3514')
        d.polygon([(3,27),(9,7),(26,4),(19,19)],'#ff5921')
        d.line((3,20,7,6,21,4),'#ffb065',2)
        d.polygon([(6,28),(20,15),(25,5),(31,3),(30,18),(21,24)],'#cb1915')
        d.line((0,25,6,28,19,31),'#95131b',2)
        d.line((18,25,29,20,31,14),'#f05225',2)
    else:
        d.polygon([(0,0),(12,0),(18,32),(0,32)],'#e22b18')
        d.polygon([(14,0),(31,0),(31,32),(23,32)],'#991023')
        d.polygon([(0,0),(31,0),(27,4),(11,8),(0,6)],'#fa4f1b')
        d.polygon([(1,4),(7,2),(11,19),(7,24)],'#ff6327')
        d.polygon([(0,23),(8,19),(17,24),(31,17),(31,32),(0,32)],'#8f1422')
        d.polygon([(21,20),(29,17),(31,27),(25,31)],'#751020')
        d.line((2,2,5,2,6,11),'#ffa856',2);d.line((12,6,16,20),'#f84920',2)
        d.line((0,26,7,23,15,27),'#bf201a',2);d.line((18,6,29,3),'#ff7b39')
    return grain(im,5,6)


def icon():
    im = Image.new('RGBA',(64,64));d = ImageDraw.Draw(im)
    for x,y,w,h in [(40,28,12,15),(16,31,9,12),(28,24,12,19),
                    (49,36,11,9),(40,42,9,11),(22,43,13,12),(12,49,6,5),(31,53,7,5),(52,50,4,4)]:
        shard(d,x,y,w,h)
    d.polygon([(17,20),(21,10),(29,7),(36,12),(30,17)],'#ff5a20')
    d.polygon([(28,18),(38,13),(40,29),(34,36)],'#a30c1c')
    d.line((20,14,23,9,30,8),'#ffdf91',2);d.line((13,38,17,34,25,35),'#ffb65d',2)
    d.line((20,21,22,29),'#ff7c3c',2);d.line((43,24,48,21),'#ff9554',2)
    for x,y in [(6,37),(26,54),(56,27),(45,53)]:shard(d,x,y,3,3)
    return grain(im,522,5)


def inclusion(side,x,y,w,h,depth):
    # UV frame of the face, in block coordinates, measured from its top left.
    def pos(u,v,t):
        return {'north':(16-u,16-v,-t),'south':(u,16-v,16+t),
                'east':(16+t,16-v,16-u),'west':(-t,16-v,u),
                'up':(u,16+t,v),'down':(u,-t,16-v)}[side]
    a,b = pos((x-w)/4,(y-h)/4,0),pos((x+w)/4,(y+h)/4,depth)
    opp = FACES[(FACES.index(side)+2)%4] if side in FACES[:4] else ('down' if side=='up' else 'up')
    e = box(*map(min,a,b),*map(max,a,b),'ruby',faces=[s for s in FACES if s!=opp], **{side:'tip'})
    for face in e['faces'].values():face['cullface'] = side
    return e


def minerals():
    save('cinnabar',icon(),'item');save('crystal',crystal());save('crystal_tip',crystal(True))
    tex = dict(ruby=B+'crystal',tip=B+'crystal_tip')
    for deep in (False,True):
        name = ('deepslate_' if deep else '')+'cinnabar_ore'
        textures = dict(tex)
        for i in range(3):
            tile = name+('_'+str(i+1) if i else '')
            save(tile,ore(deep,i));textures['rock'+str(i)] = B+tile
        body = box(0,0,0,16,16,16,'rock0');parts = [body]
        for idx,side in enumerate(FACES):
            variant = [0,1,0,1,2,2][idx]
            body['faces'][side].update(texture='#rock'+str(variant),cullface=side)
            for k in (0,2):
                x,y,w,h = POCKETS[variant][k]
                parts.append(inclusion(side,x,y,w-3,h-3,.26 if k else .48))
                if not k:parts.append(inclusion(side,x-1,y-1,max(1,w-5),h-4,.83))
        block(name,parts,textures,'rock0')
    parts = []
    # A rooted group with a large, cleaved centre and smaller crystals growing outwards.
    for x,z,w,h,axis,angle in [(7.5,8,4.8,10,'y',22.5),(5.4,9,3.1,6,'z',22.5),
            (10,6,3.6,7.5,'z',-22.5),(8.5,10.6,2.7,5,'x',22.5),(6.4,5.1,2.9,5.6,'x',-22.5),
            (11.7,9.4,2.6,3.9,'y',45),(4.6,5.7,2.7,3.7,'y',-22.5),(5.6,11.5,2,2.7,'y',22.5),
            (10.1,11.4,1.8,2.2,'y',-22.5),(11.4,4.1,1.6,2,'y',22.5),(7.8,3.5,1.5,2.3,'y',45)]:
        for lo,hi,r in [(0,h-w*.21,w*.5),(h-w*.21,h,w*.36)]:
            dx = w*.09*(-1 if x>8 else 1) if lo else 0
            parts.append(box(x-r+dx,lo,z-r,x+r+dx,hi,z+r,'ruby',top='tip',
                             uv=(0,0,16,5) if lo else (0,0,16,16),turn=(axis,angle,[x,0,z])))
    block('cinnabar_cluster',parts,tex,'ruby')
