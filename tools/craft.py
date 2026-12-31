"""Shared pixel surfaces and Minecraft cuboids. UVs are always in model units (0..16)."""
from copy import deepcopy
from math import sin, cos, pi
from random import Random
from PIL import Image, ImageColor, ImageDraw
from mortuary import A, M, V, write

B = M + 'block/'
I = M + 'item/'
SIDES = ('north', 'east', 'south', 'west')
FACES = SIDES + ('up', 'down')
FULL = (0, 0, 16, 16)


def tint(c, k):
    if isinstance(c, str):
        c = ImageColor.getrgb(c)
    return tuple(max(0, min(255, int(v+k))) for v in c[:3])


def grain(im, seed=31, amount=5, size=2):
    """A clustered, seeded dither. Preserve cutouts and alpha exactly."""
    rng = Random(seed)
    pix = im.load()
    for j in range(0, im.height, size):
        for i in range(0, im.width, size):
            v = rng.randint(-amount, amount)
            for y in range(j, min(j+size, im.height)):
                for x in range(i, min(i+size, im.width)):
                    c = pix[x,y]
                    if len(c)==4 and not c[3]:
                        continue
                    pix[x,y] = tint(c, v+rng.randint(-2,2)) + c[3:]
    return im


def surface(base, kind='stone', size=32, seed=38):
    """Striped satin, rubbed metal, vein-cut timber, or cleaved stone."""
    rng = Random(seed)
    im = Image.new('RGB',(size,size),base)
    d = ImageDraw.Draw(im)
    if kind == 'wood':
        for y in range(size):
            k = rng.randrange(-11,12)
            d.line((0,y,size,y),tint(base,k))
            x = rng.randrange(size)
            d.line((x,y,x+rng.randrange(4,size),y),tint(base,k+8))
        for i in range(size//6):
            x,y = rng.randrange(size), rng.randrange(size)
            d.arc((x-16,y-2,x+17,y+3), 110, 330,tint(base,-19))
            d.line((x-3,y,x+4,y),tint(base,-13))
            d.line((x-2,y+1,x+2,y+1),tint(base,12))
    elif kind in ('metal','silk'):
        for x in range(size):
            t = x/size
            v = (21*cos(2*pi*(t-.28))+9*cos(8*pi*(t-.25))) if kind=='metal' else 12*cos(8*pi*t)+5*cos(16*pi*t+.8)
            d.line((x,0,x,size),tint(base,round(v/4)*4))
        if kind == 'metal':
            for y,k in [(0,40),(1,16),(size-2,-20),(size-1,-34)]:
                d.line((0,y,size,y),tint(base,k))
    elif kind == 'stone':
        for _ in range(size*2):
            x,y = rng.randrange(-5,size),rng.randrange(-3,size)
            w,h = rng.randint(2,9),rng.randint(1,4)
            d.polygon([(x,y+h),(x+2,y),(x+w,y),(x+w-1,y+h)],tint(base,rng.randrange(-12,13)))
    return grain(im,seed,3 if kind in ('metal','silk') else 5)


def save(name, im, folder='block'):
    path = A/'textures'/folder/(name+'.png')
    path.parent.mkdir(parents=True, exist_ok=True)
    im.save(path)


def box(x,y,z, X,Y,Z, tex, *, sides=None, front=None, back=None, top=None, uv=FULL,
        faces=FACES, turn=None, **overrides):
    """Each override is a texture key or a (key, uv) pair. Local front faces north."""
    assert x<X and y<Y and z<Z, (tex,x,y,z,X,Y,Z)
    def face(k):
        if k in overrides: value = overrides[k]
        elif front and k=='north': value = front
        elif back and k=='south': value = back
        elif top and k=='up': value = top
        elif sides and k in SIDES: value = sides
        else: value = tex
        key, rect = value if isinstance(value,tuple) else (value,uv)
        return dict(texture='#'+key, uv=[round(v,5) for v in rect])
    e = {'from':[round(v,5) for v in (x,y,z)],'to':[round(v,5) for v in (X,Y,Z)],
         'faces':{k:face(k) for k in faces}}
    if turn:
        axis,angle,pivot = turn
        e['rotation'] = dict(axis=axis, angle=angle, origin=pivot)
    return e


def fit(parts, scale=1, offset=(0,0,0)):
    out = deepcopy(parts)
    def point(p): return [round(v*scale+d,5) for v,d in zip(p,offset)]
    for e in out:
        for k in ('from','to'): e[k] = point(e[k])
        if 'rotation' in e: e['rotation']['origin'] = point(e['rotation']['origin'])
    return out


def cell(parts, origin):
    """Split furniture at cell boundaries, preserving the painted motif across seams."""
    frames = {'north':(-1,-2),'south':(1,-2),'east':(-3,-2),'west':(3,-2),'up':(1,3),'down':(1,-3)}
    normals = {1:'east',-1:'west',2:'up',-2:'down',3:'south',-3:'north'}
    result = []
    for e in parts:
        start,end = e['from'],e['to']
        a = [max(v,o) for v,o in zip(start,origin)]
        b = [min(v,o+16) for v,o in zip(end,origin)]
        if any(u>=v for u,v in zip(a,b)):continue
        assert 'rotation' not in e
        clipped = fit([e],offset=[-v for v in origin])[0]
        for k,point in [('from',a),('to',b)]:
            clipped[k] = [round(v-o,5) for v,o in zip(point,origin)]
        faces = clipped['faces']
        for i in range(3):
            if a[i]>start[i]:faces.pop(normals[-i-1],None)
            if b[i]<end[i]:faces.pop(normals[i+1],None)
        for side,face in faces.items():
            uv = face['uv']
            for n,axis in enumerate(frames[side]):
                i = abs(axis)-1
                span = end[i]-start[i]
                lo,hi = (a[i]-start[i])/span,(b[i]-start[i])/span
                if axis<0: lo,hi = 1-hi,1-lo
                u,du = uv[n],uv[n+2]-uv[n]
                uv[n],uv[n+2] = round(u+du*lo,5),round(u+du*hi,5)
        if faces: result.append(clipped)
    return result


def model(parts, textures, particle, *, cutout=False, **fields):
    used = sorted({f['texture'][1:] for e in parts for f in e['faces'].values()})
    obj = dict(parent=V+'block/block', textures={'particle':textures[particle], **{k:textures[k] for k in used}}, elements=parts, **fields)
    if cutout:obj['render_type'] = V+'cutout'
    return obj


def block(name, parts, textures, particle, **fields):
    write(A/f'models/block/{name}.json',model(parts,textures,particle,**fields),True)


def transform(rotation=(0,0,0), translation=(0,0,0), scale=1):
    return dict(rotation=rotation,translation=translation,scale=[scale]*3)
