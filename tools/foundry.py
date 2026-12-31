"""Cast bronze bells, glazed wind chimes and a coal-fired coin mint."""
from random import Random
from PIL import Image, ImageDraw
from brocade import frame, cloud, rosette, plum
from craft import grain, box, surface, save, tint

GOLD='#d5a452';HIGH='#ffe091';RUST='#783e23';PINE='#1e4942';TURQ='#5e9c83';INK='#302123'


def bronze(base='#8c5831',patina=True):
    im=surface(base,'metal',32);d=ImageDraw.Draw(im);rng=Random(142)
    for _ in range(37):
        x,y=rng.randint(0,31),rng.randint(1,30)
        c=rng.choice([PINE,'#345c50','#467063']) if patina else tint(base,rng.randint(-16,11))
        d.line((x,y,x+rng.randint(1,3),y),c)
        if rng.random()<.25:d.point((x+1,y-1),TURQ if patina else GOLD)
    return im


def bells():
    def tile(k,im):save('garden_'+k,grain(im,19,4))
    for k,c in [('brim','#b58242'),('bronze','#845331'),('glaze','#22625e'),('iron','#30242a')]:
        tile(k,bronze(c,k in ('bronze','glaze')))
    im=bronze().resize((48,48),Image.Resampling.NEAREST);d=ImageDraw.Draw(im)
    frame(d,48,48,'#49331e',GOLD)
    for x in (6,36):
        for y in (12,20,28,36):
            d.ellipse((x,y-2,x+5,y+3),INK);d.ellipse((x,y-2,x+4,y+2),GOLD);d.point((x+1,y-1),HIGH)
    d.rounded_rectangle((14,5,33,42),4,PINE,INK,2);d.rounded_rectangle((16,7,31,40),2,outline=GOLD)
    # An archaic, stepped thunder pattern down the central rib.
    for path in [(23,9,23,14,19,14,19,20,27,20,27,17,23,17),(25,22,25,26,20,26,20,33,27,33,27,29,24,29),(23,34,23,38)]:
        d.line(path,GOLD,2)
    tile('bell',im)
    im=bronze('#50452e').resize((48,24),Image.Resampling.NEAREST);d=ImageDraw.Draw(im)
    for x,s in [(1,1),(46,-1)]:cloud(d,x,16,s,GOLD)
    rosette(d,24,12,9,INK,GOLD,HIGH);tile('bell_cloud',im)
    im=bronze(PINE).resize((48,16),Image.Resampling.NEAREST);d=ImageDraw.Draw(im)
    for y,c in [(0,HIGH),(2,RUST),(13,RUST),(15,GOLD)]:d.line((0,y,47,y),c)
    for x in (0,12,24,36):d.line((x,12,x,4,x+9,4,x+9,11,x+4,11,x+4,7,x+6,7),GOLD,2)
    tile('meander',im)
    im=surface('#22544c','silk',32);d=ImageDraw.Draw(im)
    plum(d,0,32,1,'#1a2933','#f3e5ca','#e29954');tile('chime_bloom',im)
    im=surface('#eddbb2','silk',32).resize((32,64),Image.Resampling.NEAREST);d=ImageDraw.Draw(im)
    frame(d,32,64,'#8a2b27','#d19549');d.ellipse((8,14,20,26),'#c74529')
    for pts,c in [([(3,42),(15,27),(24,35),(28,30),(28,54),(3,54)],'#8ca68e'),
                  ([(3,35),(14,45),(23,37),(28,40),(28,54),(3,54)],'#386f64')]:d.polygon(pts,c)
    d.line((5,49,16,47,23,51,26,50),'#f8e8bf',2);d.line((6,53,18,52),HIGH,2)
    d.ellipse((13,4,18,9),'#75261c');tile('slip',im)


def octagon(parts,lo,hi,r,trim,side=None,cap=False):
    """Eight real sides. Slightly inset diagonal rails avoid overlapping horizontal faces."""
    for angle in (0,45):
        y,Y=lo+angle/2250,hi-angle/2250
        w=r*.415
        for s in (-1,1):
            d=0 if cap else r-min(r*.36,.84)
            a,b=sorted((8+s*r,8+s*d))
            turn=('y',angle,[8,8,8]) if angle else None
            if cap and s==1:continue
            if cap:a,b=8-r,8+r
            for horizontal in (True,False):
                if horizontal:coords=(8-w,y,a,8+w,Y,b);outer=('north','south')
                else:coords=(a,y,8-w,b,Y,8+w);outer=('west','east')
                faces=list(outer)+['up','down']
                # End walls are hidden by adjacent octants. The inner surface stays dark.
                cover=side[angle==45] if isinstance(side,tuple) else side or trim
                faces_tex={face:cover if cap or (i==1)==(s>0) else 'iron' for i,face in enumerate(outer)}
                e=box(*coords,trim,turn=turn,faces=faces,**faces_tex)
                if cap and not horizontal:
                    e['from'][1]+=0.008;e['to'][1]-=0.008
                parts.append(e)


def bell(active):
    a=[box(6.4,15.39,7.27,9.6,16,8.73,'brim'),box(6.42,12.75,7.42,7.18,15.39,8.58,'bronze'),
       box(8.82,12.75,7.42,9.58,15.39,8.58,'bronze'),box(6.1,12.86,7.23,9.9,13.36,8.77,'brim')]
    for lo,hi,r,t in [(12.32,12.85,2.73,'brim'),(11.52,12.32,3.57,'bronze'),(11,11.52,4.14,'brim')]:
        octagon(a,lo,hi,r,t,cap=True)
    octagon(a,6.1,11,4.47,'bronze',('bell','bell_cloud'))
    octagon(a,5.66,6.1,4.74,'brim');octagon(a,4.36,5.66,4.97,'bronze','meander')
    octagon(a,3.55,4.36,5.29,'bronze');octagon(a,2.96,3.55,5.64,'brim');octagon(a,2.51,2.96,5.96,'bronze')
    for x in (6.61,9.39):
        for y in (7.05,8.32,9.63):
            for z in (3.37,12.63):a.append(box(x-.21,y,z-.23,x+.21,y+.44,z+.23,'brim'))
    t=('z',22.5,[8,7,8]) if active else None
    a += [box(7.67,1.44,7.67,8.33,11,8.33,'iron',turn=t),box(7.05,.64,7.05,8.95,2.25,8.95,'bronze',turn=t),
          box(6.91,.91,6.91,9.09,1.33,9.09,'brim',turn=t),box(7.52,.2,7.52,8.48,.64,8.48,'brim',turn=t)]
    return a


def chime(active):
    a=[box(7.8,12.15,7.8,8.2,16,8.2,'red'),box(7.37,13.3,7.37,8.63,14.43,8.63,'brim'),
       box(7.59,14.43,7.59,8.41,14.78,8.41,'glaze')]
    for lo,hi,r,t in [(12.31,12.92,1.29,'brim'),(11.9,12.31,1.94,'glaze'),(11.36,11.9,2.38,'glaze')]:
        octagon(a,lo,hi,r,t,cap=True)
    octagon(a,8.96,11.36,2.74,'glaze','chime_bloom');octagon(a,8.41,8.96,2.97,'brim');octagon(a,8.06,8.41,3.38,'glaze')
    octagon(a,7.8,8.06,3.57,'brim')
    t=('z',22.5,[8,8,8]) if active else None
    a += [box(7.83,4.53,7.83,8.17,11.4,8.17,'red',turn=t),box(7.27,6.45,7.27,8.73,7.66,8.73,'brim',turn=t),
          box(7.49,5.57,7.49,8.51,6.45,8.51,'glaze',turn=t),box(7.6,4.85,7.6,8.4,5.3,8.4,'brim',turn=t),
          box(6.78,.23,7.89,9.22,4.92,8.11,'red',front='slip',back='slip',turn=t)]
    for side in (-1,1):
        x=8+side*2.21
        a.append(box(x-.1,6.8,7.9,x+.1,7.96,8.1,'red'))
        a.append(box(x-.28,6.29,7.72,x+.28,6.8,8.28,'brim'))
    return a


def mint_tiles():
    for key,c in [('mint_alloy','#a35b30'),('mint_band','#cf984e'),('mint_patina','#2f605b'),('mint_cast','#483a33')]:save(key,bronze(c))
    im=surface('#414049',size=64);p=ImageDraw.Draw(im)
    for y in range(0,64,12):
        for x in range(-16 if y%24 else 0,64,32):
            p.rectangle((x,y,x+31,y+11),outline='#272632');p.line((x+1,y+1,x+30,y+1),'#66606a');p.line((x+2,y+10,x+29,y+10),'#32303b')
    save('mint_brick',im)
    im=bronze('#995c31').resize((64,64),Image.Resampling.NEAREST);p=ImageDraw.Draw(im)
    for r,c in [(1,INK),(3,GOLD),(6,RUST),(8,'#274645'),(10,GOLD),(12,'#89512d')]:p.ellipse((r,r,63-r,63-r),outline=c,width=3)
    p.rectangle((21,21,42,42),INK,GOLD,3);p.rectangle((25,25,38,38),'#13131d')
    for x,y in [(15,31),(47,31),(31,15),(31,47)]:
        p.line((x-3,y-2,x+4,y-2,x+4,y+3,x-3,y+3),HIGH,2);p.line((x,y-4,x,y+5),GOLD,2)
    save('mint_cash',grain(im,143,3))
    for lit in (False,True):
        im=surface('#241824','stone',32).resize((64,40),Image.Resampling.NEAREST);p=ImageDraw.Draw(im)
        if lit:
            for x,y in [(3,17),(13,4),(24,12),(38,1),(52,11),(59,8)]:
                p.polygon([(x-10,39),(x-8,y+8),(x,y),(x-1,y+10),(x+5,y+4),(x+12,39)],'#ac2918')
                p.polygon([(x-5,39),(x-1,y+7),(x+3,y+15),(x+5,39)],'#ff7419')
                p.polygon([(x-3,39),(x+3,y+17),(x+9,39)],'#ffe05b')
        rng=Random(88)
        for y in range(27,40,4):
            for x in range(0,64,6):
                t=rng.randint(-1,2);c=rng.choice(['#fff072','#ff6a19','#941d17']) if lit else '#3e3441'
                p.polygon([(x,y+t),(x+5,y+t-1),(x+7,y+4),(x+2,y+5)],c,'#532123' if lit else '#19151c')
        save('mint_fire' if lit else 'mint_dark',grain(im,13,5))


def mint():
    a=[box(0,0,0,16,1.32,16,'cast'),box(.28,1.32,.28,15.72,1.78,15.72,'alloy'),
       box(.48,1.78,2.46,15.52,12.32,15.52,'brick'),box(.5,1.78,.47,15.5,3.16,2.46,'cast'),
       box(.5,9.5,.47,15.5,12.32,2.46,'brick'),box(3.24,3.16,2.13,12.76,9.5,2.46,'cast',front='fire'),
       box(2.32,2.56,0,13.68,3.26,2.44,'alloy'),box(3.16,9.36,.23,12.84,10,2.46,'alloy'),
       box(4.27,9.01,.1,11.73,9.5,2.44,'band'),box(2.16,10.2,.16,13.84,12.1,.46,'patina',front='meander'),
       box(.13,12.32,.13,15.87,12.85,15.87,'band'),box(0,12.85,0,16,13.84,16,'alloy',sides='meander'),
       box(.47,13.84,.47,15.53,14.21,15.53,'cast'),box(2.44,14.21,2.44,13.56,14.92,13.56,'patina',top='cash'),
       box(6.47,14.92,6.47,9.53,15.26,9.53,'cast')]
    for x in (0,14):
        for z in (0,14):
            a.append(box(x+.1,1.78,z+.06,x+1.9,12.32,z+1.96,'alloy'))
            for y in (2.1,10.71):a.append(box(x,y,z,x+2,y+.63,z+2,'band'))
    for x in (1.9,12.76):a.append(box(x,3.26,.23,x+1.34,9.5,2.46,'alloy'))
    for x in (3.21,11.79):a.append(box(x,8.12,.33,x+1,9.47,2.39,'band'))
    for x in (4.33,6.61,8.89,11.17):a.append(box(x,3.26,.65,x+.5,6.13,1.24,'cast'))
    for x in (6,9.5):a.append(box(x,14.92,6,x+.5,15.58,10,'band'))
    for z in (6,9.5):a.append(box(6.5,14.92,z,9.5,15.58,z+.5,'alloy'))
    for x in (.19,15.52):
        a.append(box(x,4,4.7,x+.29,10.63,11.33,'cast',sides='cash'))
    return a
