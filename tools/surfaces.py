"""Tileable pixel art for the courtyard, including the connected faces used in game.

Run this script alone to rebuild the building finishes, or as part of generate.py.
An optional output directory (the mod's assets root) is useful for a clean comparison.
"""
import json
from math import cos, pi, sin
from pathlib import Path
from random import Random

from PIL import Image, ImageDraw, ImageChops, ImageFilter

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / 'src/main/resources/assets/chinese_folklore'
BLOCK = 'chinese_folklore:block/'
SIDES = ['north', 'east', 'south', 'west']
N = 32


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + '\n', encoding='utf8', newline='\n')


def tone(base, light):
    if isinstance(base, str):
        base = bytes.fromhex(base.lstrip('#'))
    return tuple(max(0, min(255, int(v+light))) for v in base)


def field(color, seed, contrast, stretch=1):
    """Periodic washes with a few cut-pixel highlights, not independent white noise."""
    rng = Random(seed)
    value = [[0.] * N for _ in range(N)]
    for width, weight in [(8, .75), (4, .55), (2, .32), (1, .23)]:
        w, h = max(1, N//(width*stretch)), N//width
        dots = [[rng.uniform(-1, 1) for _ in range(w)] for _ in range(h)]
        for y in range(N):
            j, b = divmod(y*h, N)
            for x in range(N):
                i, a = divmod(x*w, N)
                c = (N-a)*dots[j][i] + a*dots[j][(i+1)%w]
                d = (N-a)*dots[(j+1)%h][i] + a*dots[(j+1)%h][(i+1)%w]
                value[y][x] += weight*((N-b)*c+b*d)/(N*N)
    im = Image.new('RGB', (N, N))
    im.putdata([tone(color, round(v*contrast/3)*3) for row in value for v in row])
    return im


def match_edges(im, reference=None):
    # Same edge profile even between two randomly selected siblings.
    ref = reference if reference is not None else im
    for i in range(N):
        im.putpixel((0, i), ref.getpixel((0, i)))
        im.putpixel((N-1, i), ref.getpixel((0, i)))
    for i in range(N):
        im.putpixel((i, 0), ref.getpixel((i, 0)))
        im.putpixel((i, N-1), ref.getpixel((i, 0)))
    return im


def streaks(im, rng, count, length, strength):
    for _ in range(count):
        x, y = rng.randrange(N), rng.randrange(N)
        c = tone(im.getpixel((x, y)), rng.choice((-1, 1))*rng.randint(strength//2, strength))
        for j in range(rng.randint(1, length)):
            im.putpixel(((x+j)%N, y), c)
    return im


def masonry(kind, v):
    """Running bond. Brick profiles crossing either edge are shared across weathering variants."""
    slab = kind == 'bluestone'
    rng = Random(6100 + v)
    h, w = (16, 32) if slab else (8, 16)
    im = field('616b72' if slab else '495056', 680, 7)
    for row, y in enumerate(range(0, N, h)):
        offset = (8 if row else 24) if slab else [4, 12, 4, 12][row]
        for j in range(N//w):
            x = offset+j*w
            # Form one stone and wrap it. Shading on the left and right belongs to the same brick.
            r = Random(273 + row*13+j*49+(0 if x+w>N else 87*v))
            base = r.choice(['819397','87979b','819196','86969b'] if slab else
                            ['6c797d','727f82','687479','768185','6f787b','707f83'])
            tile = field(base, 410+row*11+j*21+v, 9, 2)
            streaks(tile, r, 55, 5, 9)
            for b in range(1,h):
                for a in range(w-1):
                    tint = 0
                    if b==1: tint = 14 if a!=w-2 else 5
                    elif a==0: tint = 8
                    elif b==h-1: tint = -11
                    elif a==w-2: tint = -7
                    if (b==1 or b==h-1) and (a==0 or a==w-2) and r.randrange(3): tint = -14
                    c = tone(tile.getpixel((a, b)), tint)
                    im.putpixel(((x+a)%N, y+b-1), c)
            for _ in range(3 if slab else 2):
                a = (x+r.randint(1,w-3))%N
                b = y+r.choice([0,h-2]); im.putpixel((a,b),tone(base,-r.randint(7,20)))
            if slab:
                for _ in range(4):
                    a = (x+r.randint(2,w-4))%N; b = y+r.randint(3, h-4)
                    for step in range(r.randint(1,4)):
                        im.putpixel(((a+step)%N,b),tone(base,r.choice([-7,8])))
    d = ImageDraw.Draw(im)
    if kind=='cracked_blue_bricks':
        for x,y in [[(8,0),(22,14),(14,21)],[(19,6),(6,15)],[(12,9),(25,20),(2,3)],[(15,2),(24,21)]][v]:
            points=[(x,y)]
            for k in range(5):
                x+=rng.choice([-2,-1,1,1]);y+=rng.choice([1,2]);points.append((x,y))
            d.line([(i+1,j) for i,j in points],'#839094');d.line(points,'#3d484e')
            x,y=points[2];d.line([(x,y),(x-2,y+1),(x-4,y)],'#4b5458')
    if kind=='mossy_blue_bricks':
        for _ in range(8):
            x,y=rng.randrange(2,30),rng.choice([7,15,23,30])
            for _ in range(rng.randrange(8,22)):
                i,j=x+rng.randint(-4,4),y+rng.choice([-4,-2,-1,-1,0,0,1,2])
                if not (1<=i<30 and 1<=j<31):continue
                d.line((i,j,i+1,j),fill=rng.choice(['#425748','#4f6350','#53664b']))
                d.point((i,j-1),fill=rng.choice(['#78884d','#869456','#687c4b','#627046']))
    # Keep the single horizontal mortar joint on the last scanline, never a second one at the top.
    if v:
        ref=masonry(kind,0)
        for x in [0, N-1]: im.paste(ref.crop((x,0,x+1,N)), (x,0))
        im.paste(ref.crop((0,N-1,N,N)),(0,N-1))
    return im


def plaster(kind, v):
    aged = kind=='aged_lime_wall'
    earth = kind=='rammed_earth'
    base = 'b58e61' if earth else 'c7bea5' if aged else 'e9e3d4'
    rng=Random(503+v)
    im=field(base,910+v,13 if aged else 10 if earth else 6,3 if earth else 1)
    streaks(im,rng,42,6 if earth else 3,7 if not earth else 12)
    d=ImageDraw.Draw(im)
    if earth:
        for y in [3,13,22,28]:
            for offset in [0,1,8,18,21]:
                x = rng.randrange(2,27); b = y+rng.randrange(-1,2)
                d.line((x,b,min(31,x+5),b),tone(base,rng.choice([10,-6,-14])))
        for _ in range(14):
            x,y=rng.randrange(1,30),rng.randrange(2,30)
            d.line((x,y,x+1,y),fill=rng.choice(['#95704f','#cfa476','#aa815d']))
    if aged:
        # Pinholes, exposed ochre undercoat and localised rain trails, never a block-wide tide mark.
        for x,y in [(rng.randint(6,26),rng.randint(5,23)) for _ in range(2+v%2)]:
            for _ in range(13):
                i,j=x+rng.randint(-4,4),y+rng.randint(-2,3)
                d.line((i,j,i,min(30,j+rng.randint(0,4))),tone(base,rng.choice([-9,-12,-14])))
            for _ in range(14):
                i,j=x+rng.randint(-3,3),y+rng.randint(-2,2)
                d.point((i,j+1),'#d8cbae'); d.line((i,j,i+1,j),rng.choice(['#ad9979','#afa287','#a5997f']))
        if v%2:
            x,y=8+v*4,3+v*2
            d.line([(x,y),(x-2,y+4),(x,y+6),(x-1,y+9),(x+2,y+12)],'#a69c88')
            d.line((x,y+6,x+4,y+4),'#b1a68e')
    return match_edges(im,plaster(kind,0) if v else None)


def roof():
    # Four semicircular cover tiles. The two halves are mirror phased across each run.
    im=field('48545c',431,6); rng=Random(238)
    for y in range(N):
        for x in range(N):
            a=x%8;b=y%16
            rib=[-14,-6,8,23,18,3,-9,-14][a]
            lip=(12 if b==1 else -18 if b==0 else -7 if b==15 else 0)
            patina=[1,-2,3,0][x//8] + (2 if y>=16 else 0)
            if b==2 and a in [2,3,4,5]:lip+=7
            im.putpixel((x,y),tone(im.getpixel((x,y)),rib+lip+patina+rng.randrange(-2,3)))
    for x in [0,8,16,24]:
        for y in (0,16):
            im.putpixel((x,y+1),tone('344049',0));im.putpixel((x+7,y+1),tone('35424c',0))
    return im


def eave_face():
    im=field('46535a',91,8,2);d=ImageDraw.Draw(im)
    for y in [0,8,16,24]:
        d.line((0,y+7,31,y+7),'#2d363e');d.line((0,y,31,y),'#647178')
        for x in range(0,N,8):
            d.ellipse((x,y,x+7,y+7),fill='#5b6a71',outline='#303c44')
            d.arc((x+1,y+1,x+6,y+6),160,326,fill='#879392')
            d.ellipse((x+2,y+2,x+5,y+5),fill='#35434a')
            d.line((x+3,y+3,x+4,y+3),'#91a09e');d.point((x+3,y+4),'#b1b8a3')
    return im


def masks():
    """Clockwise N,E,S,W then NE,SE,SW,NW. A corner matters only between two joins."""
    for m in range(256):
        if all(not m & (16<<i) or (m & (1<<i) and m & (1<<((i+1)%4))) for i in range(4)):
            yield m


def stone_edge(mask, x, y, size):
    """Nearest exposed border, including the notch around a missing diagonal."""
    dist = (y, size-1-x, size-1-y, x)
    edges = [(v,k) for k,v in enumerate(dist) if not mask & (1<<k)]
    for i in range(4):
        j = (i+1)%4
        if mask & (1<<i) and mask & (1<<j) and not mask & (16<<i):
            edges.append((max(dist[i],dist[j]), i if dist[i]>dist[j] else j))
    return min(edges, default=(size,0))


CLOUD_SIZE = 64
CLOUD_PAD = 3  # the cast shadow extends two texels past a one-texel cut


def cloud_relief(mask):
    """Ruyi scrolls on an oversize stencil so shadows can cross the four joins."""
    pad, scale = CLOUD_PAD, 6
    size = CLOUD_SIZE + 2*pad
    path = Image.new('L', (size*scale, size*scale))
    pen = ImageDraw.Draw(path)

    def ribbon(start, *curves, offset=(0, 0)):
        # Cubic control points, endpoint and taper radius, in final texels.
        x0, y0, r0 = start
        for a, b, c, d, x1, y1, r1 in curves:
            for i in range(61):
                t = i/60
                u = 1-t
                x = pad + offset[0] + u**3*x0 + 3*u*u*t*a + 3*u*t*t*c + t**3*x1
                y = pad + offset[1] + u**3*y0 + 3*u*u*t*b + 3*u*t*t*d + t**3*y1
                r = r0*u + r1*t
                pen.ellipse(tuple(round(v*scale) for v in (x-r, y-r, x+r, y+r)), 255)
            x0, y0, r0 = x1, y1, r1

    # Crown, paired curls, and two fine trails under the main sweep.
    ribbon((18.7,24.4,2.25), (17.7,16.5,24,11.2,31,11.8,2.85), (44,12.7,45,30,33,30.4,2.8),
           (25,30.5,23,23.7,27.5,20.6,2.15), (31.5,18.2,35.6,21.5,32,24.6,1.3))
    ribbon((18.9,24.4,2.25), (10,22.3,8.6,38.6,17.5,38.6,2.65), (26.2,38.6,24.7,28,18.5,29.6,1.6),
           (16.1,30.5,16.5,33.4,18.8,33.6,.82))
    ribbon((40.8,23.4,2.2), (48.5,18.2,56.2,25.5,51.2,33,2.6), (47,39,38.6,35.3,42.6,29.1,1.85),
           (44.6,27,48.7,28.1,46.5,31.3,1.15))
    ribbon((48,35.5,2.4), (33,34,31,41.5,23,44,2.5), (17,46,13,45.2,10,43,.45))
    ribbon((14.8,50,.38), (27,54.7,32,41.7,44,43,2.25))
    ribbon((31,53,.45), (39,49,43,48.6,47.8,50.2,1.55), (50.2,51,52,50.6,53,49.8,.45))
    if not mask & 2:
        ribbon((44,43,2.25), (49,43.3,51.5,46,54,43,.4))
    for bit, x in ((2, 0), (8, -64)):
        if mask & bit:
            ribbon((44,43,2.25), (53,43.5,55,49.4,64,45.6,1.7),
                   (70,43,73,42,80,45,1.6), offset=(x,0))

    # Split the small cloud over four stones, or centre it on a narrow vertical run.
    for bit, y, left, right in ((1,0,128,16), (4,64,64,32)):
        if not mask & bit:
            continue
        centres = [x for x, corner in ((0,left), (64,right)) if mask & corner]
        for x in centres or [30]:
            centre = (x, y if centres else y-1)
            ribbon((21,-3,.4), (10,-2,8,6.5,-5,5.3,1.95), (-14,4,-14,-6,-6,-6,2.05),
                   (1.8,-6,0,2.7,-5,.5,1.35), (-6,.5,-6,-1,-5,-1.3,.6), offset=centre)
            ribbon((1,-2,.4), (7,-3,8,-6,16,-5.5,1.2), (17,-5,19,-5,20,-5.7,.5), offset=centre)
            ribbon((-10,3,1.6), (-15,.5,-18,4,-21,5,.45), offset=centre)
    # A hard threshold keeps the carved edges pixel sharp at inventory scale.
    return path.resize((size,size), Image.Resampling.BOX).point(lambda p: 255 if p >= 128 else 0)


def cloud_stone(mask):
    relief = cloud_relief(mask)
    ink = relief.load()
    cut = relief.filter(ImageFilter.MaxFilter(3)).load()
    im = field('62767a', 580, 10, 2).resize((CLOUD_SIZE, CLOUD_SIZE), Image.Resampling.NEAREST)
    rng = Random(920)
    draw = ImageDraw.Draw(im)
    for _ in range(128):
        x, y = rng.randrange(1,60), rng.randrange(1,63)
        draw.line((x,y,x+rng.randrange(4),y), tone(im.getpixel((x,y)),rng.choice((-10,-6,7,10))))
    light = ('40535c','afc1ba','7d9394','4d636a','9caea6','3a4c54','475c64')
    dark = ('364952','5f747a','758989','4d636a','9fb0a6','3a5056','76898b')
    for y in range(CLOUD_SIZE):
        for x in range(CLOUD_SIZE):
            u, v = x+CLOUD_PAD, y+CLOUD_PAD
            grain = im.getpixel((x,y))[0] - 98 + rng.randrange(-4,5,2)
            if ink[u,v]:
                if not ink[u,v-1]: color = 'c8d4c4'
                elif not ink[u-1,v]: color = 'aec2bf'
                elif not ink[u,v+1]: color = '566a71'
                elif not ink[u+1,v]: color = '6c8487'
                elif not ink[u-1,v-1]: color = 'a8bbb4'
                elif not ink[u+1,v+1]: color = '788e8e'
                elif not ink[u,v-2]: color = 'adbbb1'
                elif not ink[u,v+2]: color = '839794'
                else: color = '95a5a3'
            elif cut[u,v]:
                color = '33474f' if ink[u-1,v] or ink[u,v-1] else '42565c'
            elif cut[u-1,v-2]:
                color = '495d63'
            else:
                color = '60747a'
            edge, side = stone_edge(mask, x, y, CLOUD_SIZE)
            if edge < len(light):
                color = (light if side in (0,3) else dark)[edge]
            # Mitred corners with an inset diamond on the outside of a panel.
            a,b = min(x,63-x), min(y,63-y)
            sides = (8 if x<32 else 2) | (1 if y<32 else 4)
            if a>=4 and b>=4 and a+b<=18 and not mask & sides:
                color = '7f9393' if a+b<16 else '405459' if a+b<18 else '94a7a1'
                if a==4 or b==4: color='abbbb2' if a+b<16 else '495f68'
                dot = abs(a-7)+abs(b-7)
                if dot <= 3: color='455960'
                if dot <= 1: color='c0cdbb' if a+b<=14 else '91a4a0'
            im.putpixel((x,y), tone(color,grain))
    return im


def meander_relief(mask):
    relief = Image.new('L',(N,N)); d=ImageDraw.Draw(relief)
    def line(points, width=2):
        d.line(points,255,width)
    # Paired angular hooks, joined with an uninterrupted central fret.
    hook = [(6,24),(6,6),(25,6),(25,25),(11,25),(11,11),(20,11),(20,20),(15,20),(15,16),(17,16)]
    line(hook)
    for i,points in enumerate([[(16,0),(16,6)],[(25,15),(31,15)],[(16,25),(16,31)],[(0,15),(6,15)]]):
        if mask & (1<<i):line(points)
    if mask&4:line([(6,24),(6,27),(11,27),(11,25)],1)
    return relief


def stone(kind, mask):
    if kind=='cloud_stone_bricks':
        return cloud_stone(mask)
    polished=kind=='polished_bluestone'
    im=field('829393' if polished else '75878a', 178 if polished else 857, 7 if polished else 11, 2)
    streaks(im,Random(317),36,6,5 if polished else 8)
    if polished:
        d=ImageDraw.Draw(im)
        d.line([(6,23),(9,22),(13,22),(15,20),(19,20),(21,19)],'#8a9a9a')
        d.line([(15,20),(13,20),(11,21)],'#778b8c')
    match_edges(im)
    if not polished:
        relief=meander_relief(mask)
        # Chisel a dark recess, then catch light on the raised upper left lip.
        expanded=relief.copy()
        for a,b in [(-1,0),(1,0),(0,1),(0,-1)]:
            expanded=ImageChops.lighter(expanded,ImageChops.offset(relief,a,b))
        low=ImageChops.offset(expanded,0,1)
        im.paste('#596972',mask=low);im.paste('#485b63',mask=expanded)
        im.paste('#859799',mask=relief)
        hi=ImageChops.subtract(relief,ImageChops.offset(relief,0,1))
        hi=ImageChops.lighter(hi,ImageChops.subtract(relief,ImageChops.offset(relief,1,0)))
        im.paste('#b2bfba',mask=hi)
    for y in range(N):
        for x in range(N):
            v,k=stone_edge(mask,x,y,N)
            light = k in (0,3)
            if v==0: im.putpixel((x,y),tone('576e74' if polished else '42535b',6 if light else -4))
            if v==1: im.putpixel((x,y),tone('8b9c9d',23 if light else -25))
            if v==2 and not polished:im.putpixel((x,y),tone('94a29e',7 if light else -13))
            if v==3 and not polished:im.putpixel((x,y),tone('586971',-7 if light else 7))
    return im


def stone_sheet(name):
    sprites=list(masks())
    assert len(sprites)==47
    size = CLOUD_SIZE if name=='cloud_stone_bricks' else N
    sheet=Image.new('RGB',(8*size,6*size))
    for i,mask in enumerate(sprites+[255]):
        sheet.paste(stone(name,mask),(i%8*size,i//8*size))
    return sheet


def grain(base, seed, contrast=8):
    rng=Random(seed)
    im=field(base,seed,contrast,4)
    for y in range(N):
        depth=rng.randint(-contrast,contrast)
        for x in range(N):
            im.putpixel((x,y),tone(im.getpixel((x,y)),depth))
    for j in range(12):
        x=rng.randrange(N); y=rng.randrange(2,N-3)
        for i in range(rng.randrange(5,20)):
            b=int(1.6*sin((i+3)*pi/17))
            im.putpixel(((x+i)%N,y+b),tone(base,contrast*(1.6 if j%3 else -1.8)))
    streaks(im,rng,40,7,6)
    return match_edges(im)


def planks(v):
    im=grain('cb815f',541+v)
    d=ImageDraw.Draw(im)
    for i, y in enumerate(range(0,32,8)):
        x=[[9,25,5,21],[17,4,23,11],[23,12,24,7],[5,20,11,27]][v][i]
        d.line((0,y,31,y),'#e49e71');d.line((0,y+7,31,y+7),'#96573e')
        d.line((x,y,x,y+6),'#9e5b40');d.line((x+1,y+1,x+1,y+4),'#e19869');d.point((x,y),'#ab6747')
        d.point((x-1,y+6),'#ae6648')
    x,y=[(15,12),(9,20),(17,27),(22,4)][v]
    d.line([(x-5,y),(x-3,y-1),(x+1,y-1),(x+4,y)],'#ad6849')
    d.line((x-1,y,x+1,y),'#a96243');d.line([(x-4,y+1),(x-2,y+2),(x+2,y+2)],'#e3976a')
    if v:
        ref=planks(0)
        for x in [0,31]:im.paste(ref.crop((x,0,x+1,N)),(x,0))
    return im


def peach_tree(bare, end):
    if end:
        im=field('de976b',76,10)
        d=ImageDraw.Draw(im)
        for x,y,i,j in [(0,0,31,31),(5,4,27,26),(9,8,24,23),(12,12,20,19),(15,15,18,17)]:
            d.rounded_rectangle((x,y,i,j),radius=2,outline='#b36444' if x or bare else '#673b31',width=1 if x or bare else 3)
            if i-x>5:d.line([(x+2,j-1),(x+1,j-3),(x+1,y+2),(x+2,y+1),(i-3,y+1)],'#efb37d')
        d.line([(29,8),(25,11),(24,13),(22,14)],'#a76144')
        if not bare:
            for x,y in [(0,0),(31,0),(0,31),(31,31)]:d.point((x,y),'#51302b')
        return im
    im=grain('cd7e57' if bare else '683d33', 274 if bare else 211,10 if bare else 16)
    rng=Random(186)
    for _ in range(37):
        x,y=rng.randrange(N),rng.randrange(2,30)
        for j in range(rng.randint(3,13)):
            at=((x+j)%N, y+int(j>6))
            im.putpixel(at,tone('ce805a' if bare else '59352d',-14 if bare else -10))
            if not bare:im.putpixel((at[0],at[1]+1),tone('8d5441',rng.randint(-8,7)))
    return match_edges(im).transpose(Image.Transpose.ROTATE_90)


TIMBER={'peach':'b76b4b','dark_oak':'503327','vermilion':'9e3024'}


def carving_band(wood,base):
    im=grain(base,48,5)
    d=ImageDraw.Draw(im)
    gilt='#edbf70' if wood!='peach' else '#ffcf80'
    for y in [1,8,21,28]:
        d.line((0,y,31,y),tone(base,-36));d.line((0,y+1,31,y+1),'#daa05e')
    for y in [10,20]:d.line((0,y,31,y),'#22524e' if wood!='peach' else '#713b2d')
    for x in (0,16):
        for delta,color in [(1,'#542c20'),(0,gilt)]:
            path=[(0,19),(2,19),(2,12),(13,12),(13,18),(6,18),(6,15),(10,15),(10,16)]
            d.line([(x+i,j+delta) for i,j in path],color)
        for a,b in [(2,12),(13,18),(6,15)]:d.point((x+a,b),'#ffe6a8')
        d.line((x+15,11,x+15,19),'#b37c42')
    return im


def peach_door(trap=False):
    h=32 if trap else 64
    im=Image.new('RGBA',(N,h));d=ImageDraw.Draw(im)
    for y in range(0,h,N):im.paste(grain('ad6041',415).transpose(Image.Transpose.ROTATE_90),(0,y))
    d.rectangle((0,0,31,h-1),outline='#66382b');d.line([(1,h-2),(1,1),(30,1)],'#e19360')
    d.line([(2,h-2),(30,h-2),(30,2)],'#86472f')
    for x in [3,28]:d.line((x,3,x,h-4),'#89472e')
    d.rectangle((4,4,27,27),fill='#713c2d')
    d.rectangle((5,5,26,26),fill=(0,0,0,0))
    for j in [5,21]:
        for i in [5,21]:d.rectangle((i,j,i+5,j+5),outline='#d1814b')
    d.rectangle((8,8,23,23),outline='#b36a3c');d.rectangle((9,9,22,22),outline='#e6a26a')
    for i in range(4):
        points=[(15,5),(15,10),(10,15),(5,15)]
        for _ in range(i):points=[(31-y,x) for x,y in points]
        d.line(points,'#c67b49')
    d.rectangle((13,13,18,18),fill='#834528',outline='#df9a55');d.rectangle((15,15,16,16),fill='#f5c562')
    if not trap:
        for x in [4,17]:
            d.rectangle((x,35,x+10,59),fill='#995032',outline='#6d3d2b')
            d.line([(x+1,58),(x+1,36),(x+9,36)],'#f3a365')
            d.rectangle((x+3,39,x+8,56),outline='#b66a44')
            d.line((x+5,42,x+5,53),'#cf8655')
        for x in [1,26]:
            for y in [4,56]:
                d.rectangle((x,y,x+4,y+2),fill='#5c392a'); d.point((x+2,y+1),'#d7a358')
        d.rounded_rectangle((22,28,28,35),1,fill='#754425',outline='#563424')
        d.ellipse((23,30,27,35),outline='#e6a242');d.line((24,30,26,30),'#ffdc81');d.point((25,31),'#c18538')
    return im


def leaves(v):
    rng=Random(971+v)
    im=field('c87578', 74+v,18).convert('RGBA');d=ImageDraw.Draw(im)
    for _ in range(75):
        x,y=rng.randrange(N),rng.randrange(N)
        c=rng.choice(['#8d5057','#a75a66','#d58386','#d8978d',(0,0,0,0)])
        d.rectangle((x,y,x+2,y+rng.randint(1,3)),fill=c)
    for _ in range(22):
        x,y=rng.randrange(N),rng.randrange(N)
        d.line((x-1,y+2,x+2,y-1),'#526049',2);d.line((x,y,x+1,y-1),'#909454')
    for _ in range(38):
        x,y=rng.randrange(N),rng.randrange(N)
        c=rng.choice(['#ed9da1','#eb9499','#f8bac1','#f2a8a7'])
        for dx,dy in [(-2,0),(0,-2),(1,-2),(2,0),(0,1)]:
            d.rectangle((x+dx,y+dy,x+dx+1,y+dy+1),fill=c)
        d.line((x-1,y-1,x+1,y-1),'#ffd9ca');d.point((x-2,y),'#ffded0');d.point((x,y),'#f5c468')
        d.point((x+1,y+1),'#c96e79')
    return im


def ore(deep):
    # Broken, faceted inclusions. Keep the stone matrix visible between the veins.
    im=field('49484e' if deep else '85817c',149 if deep else 78,18,2 if deep else 1)
    rng=Random(81)
    streaks(im,rng,120,6 if deep else 3,13)
    d=ImageDraw.Draw(im)
    for x,y,w,h in [(3,6,6,5),(9,4,4,3),(15,8,3,4),(19,16,7,5),(26,14,3,3),
                    (9,22,6,6),(7,18,3,3),(23,26,3,2),(3,27,4,3),(24,3,4,4)]:
        d.polygon([(x-1,y+1),(x+2,y-1),(x+w,y),(x+w,y+h-1),(x+w-2,y+h+1),(x,y+h)],'#522a2b' if deep else '#663c39')
        d.polygon([(x,y+1),(x+2,y),(x+w-1,y),(x+w-1,y+h-2),(x+1,y+h-1)],'#b42622')
        d.line([(x,y+2),(x+2,y),(x+w-2,y)],'#f44825',2)
        d.line((x+1,y+1,x+2,y),'#ffa254');d.point((x+w-2,y+h-1),'#8e1c1c')
    return im


def desk():
    im=grain('7d3826',302); d=ImageDraw.Draw(im)
    d.rectangle((0,0,31,31),outline='#502e25');d.rectangle((1,1,30,30),outline='#bc7a38')
    d.rectangle((4,3,19,29),fill='#542b20');d.rectangle((5,3,19,28),fill='#e2a13f')
    d.rectangle((6,4,18,27),fill='#f6c555',outline='#ffdb72')
    for y in [6,10,14]:d.line((8,y,16,y),'#b02c1c')
    d.line([(9,7),(12,9),(15,7),(12,9),(12,17),(9,20),(15,20),(10,24),(14,24)],'#aa301e',2)
    d.line((17,24,17,26),'#da5522');d.line((15,26,17,26),'#da5522')
    d.rounded_rectangle((21,4,28,12),2,fill='#24262a',outline='#565050')
    d.ellipse((22,5,27,9),fill='#101c22');d.line((23,6,25,6),'#596267')
    for x in [22,26]:
        d.line((x,13,x,26),'#391e1c',2);d.line((x,14,x,23),'#e1a255');d.point((x,23),'#e9bb6f')
        d.line((x,24,x,26),'#ae6744' if x==22 else '#edddbd');d.point((x,27),'#1f2226')
    return im


def generate(root=ASSETS):
    tex=root/'textures/block'
    (tex/'connected').mkdir(parents=True, exist_ok=True)
    (root/'textures/item').mkdir(parents=True, exist_ok=True)
    def save(name,image):image.save(tex/(name+'.png'))
    for name in ('blue_bricks','bluestone','cracked_blue_bricks','mossy_blue_bricks','lime_wall',
                 'aged_lime_wall','rammed_earth','peach_planks','peach_leaves'):
        variants=[]
        for v in range(4):
            part=name+('_'+str(v+1) if v else '')
            if name=='peach_planks': image=planks(v)
            elif name=='peach_leaves':image=leaves(v)
            elif name in ('lime_wall','aged_lime_wall','rammed_earth'): image=plaster(name,v)
            else: image=masonry(name,v)
            save(part,image)
            if v:
                write(root/f'models/block/{part}.json',dict(parent=BLOCK+name,textures={'all':BLOCK+part}))
            variants.append(dict(model=BLOCK+part))
        write(root/f'blockstates/{name}.json',dict(variants={'':variants}))
    for name in ['polished_bluestone','meander_stone_bricks','cloud_stone_bricks']:
        sheet=stone_sheet(name)
        save(name,sheet.crop((0,0,sheet.width//8,sheet.height//6)))
        save('connected/'+name,sheet)
    for bare in [True,False]:
        for end in [True,False]:save(('stripped_' if bare else '')+'peach_log'+('_top' if end else ''),peach_tree(bare,end))
    for wood,base in TIMBER.items():
        board=grain(base,81,5 if wood=='vermilion' else 8)
        save(wood+'_timber',board.transpose(Image.Transpose.ROTATE_90));save(wood+'_beam_side',board)
        save(wood+'_carving',carving_band(wood,base))
    save('roof_tiles',roof());save('tile_lips',eave_face())
    save('altar_wood',grain('522921',41,6));save('altar_red',field('93251f',135,10,3))
    save('cinnabar_ore',ore(False));save('deepslate_cinnabar_ore',ore(True));save('talisman_desk',desk())
    door=peach_door();save('peach_door_top',door.crop((0,0,N,N)));save('peach_door_bottom',door.crop((0,N,N,2*N)))
    save('peach_trapdoor',peach_door(True))
    icon=Image.new('RGBA',(N,N));icon.paste(door.resize((16,32),0),(8,0));icon.save(root/'textures/item/peach_door.png')


if __name__=='__main__':
    import sys
    generate(Path(sys.argv[1]) if len(sys.argv)>1 else ASSETS)
