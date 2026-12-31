"""Wrapped paper tubes, fuse knots and stepped end caps for three firecracker sizes."""
from math import sin, cos, radians
from PIL import Image, ImageDraw
from craft import B, box, block, grain, save, surface, tint

SCARLET='#cf2421'; RED='#a21626'; DARK='#531326'; INK='#361822'; HOT='#fa4420'
GOLD='#ec9f2f'; HIGH='#ffe788'; COAL='#42302a'; IVORY='#fff1bf'


def flower(p,x,y,r):
    for i in range(5):
        a=radians(72*i);u=x+round(r*.65*sin(a));v=y-round(r*.65*cos(a))
        w=max(1,r//3);p.ellipse((u-w,v-w,u+w,v+w),GOLD)
    p.ellipse((x-2,y-2,x+2,y+2),DARK);p.rectangle((x-1,y-1,x+1,y+1),HIGH)


def artwork():
    # The long coordinate follows the roll, including on the two side facets.
    wrap=Image.new('RGB',(32,64),SCARLET);p=ImageDraw.Draw(wrap)
    for x in range(32):
        k=round(29*cos((x-10)*.15)+8*cos(x*.7))
        p.line((x,0,x,63),tint(SCARLET,k))
    for y in (1,8,54,61):
        for i,c in [(-1,DARK),(0,GOLD),(1,HIGH),(2,RED)]:p.line((0,y+i,31,y+i),c)
    for y in (6,12,51,57):p.line((0,y,31,y),GOLD)
    for x in range(1,32,6):
        p.line((x,18,x+2,16,x+4,18),GOLD,2);p.line((x,45,x+2,47,x+4,45),GOLD,2)
    for r,c in [(12,DARK),(10,GOLD),(8,RED)]:
        p.polygon([(16,32-r),(16+r,32),(16,32+r),(16-r,32)],c)
    flower(p,16,32,6)
    save('cracker_wrapper',grain(wrap,632,5))
    cap=Image.new('RGB',(32,32),DARK);p=ImageDraw.Draw(cap)
    for t,c in [(0,RED),(2,GOLD),(3,HIGH),(4,DARK),(6,'#d59257'),(7,'#edd399'),(10,'#ba7856'),(11,'#ffdc94'),(13,COAL)]:
        p.ellipse((t,t,31-t,31-t),c)
    p.arc((6,6,25,25),70,188,'#975641',2);p.arc((8,8,23,23),230,345,IVORY,2)
    save('cracker_cap',grain(cap,911,5))
    fuse=Image.new('RGB',(16,16),COAL);p=ImageDraw.Draw(fuse)
    for y in range(-6,19,6):
        p.line((0,y+5,15,y),'#b99960',4);p.line((0,y+6,15,y+1),IVORY)
    save('cracker_fuse',grain(fuse,335,5))
    save('cracker_twist',surface('#aa1f1c','silk'))
    ember=Image.new('RGB',(16,16),SCARLET);p=ImageDraw.Draw(ember)
    for r,c in [(2,HOT),(4,'#ff9226'),(5,HIGH),(6,'#fffdbd')]:p.rectangle((r,r,15-r,15-r),c)
    save('cracker_ember',ember)
    for kind,name in enumerate(['firecracker','small_firecrackers','firecracker_string']):
        save(name,icon(kind),'item')


def icon(kind):
    im=Image.new('RGBA',(64,64));p=ImageDraw.Draw(im)
    if kind==0:
        path=(27,22,23,16,25,9,32,8,37,4,42,5)
        p.line(path,INK,5,joint='curve');p.line(path,'#e8b872',2,joint='curve')
        for x,y in [(25,13),(30,9),(37,5)]:p.line((x,y,x+1,y+1),COAL,2)
        t=Image.new('RGBA',(26,46));d=ImageDraw.Draw(t)
        d.rounded_rectangle((0,1,25,45),6,INK);d.rounded_rectangle((2,3,23,43),4,RED)
        d.rectangle((3,7,18,40),SCARLET);d.rectangle((5,7,10,42),HOT)
        for y in (8,12,35,39):
            d.line((2,y+1,23,y+1),DARK,3);d.line((2,y,23,y),GOLD,2);d.line((5,y,11,y),HIGH)
        for x,y,c in [(0,0,INK),(2,2,GOLD),(4,3,'#eecca3'),(8,4,INK)]:d.ellipse((x,y,25-x,9-y),c)
        d.polygon([(12,15),(22,24),(12,33),(3,24)],DARK,GOLD,2);flower(d,12,24,6)
        im.alpha_composite(t.rotate(27,resample=Image.Resampling.NEAREST,expand=True),(11,10))
    else:
        p.line((32,4,32,56),INK,5);p.line((32,4,32,56),GOLD,3)
        piece=Image.new('RGBA',(13,23));d=ImageDraw.Draw(piece)
        d.rounded_rectangle((0,0,12,22),3,INK);d.rectangle((2,2,10,19),RED)
        d.rectangle((3,2,8,19),SCARLET);d.line((4,2,4,19),HOT,2)
        for y in (3,6,15,18):d.line((2,y,10,y),GOLD,2);d.line((3,y,6,y),HIGH)
        d.ellipse((2,19,10,21),'#af6742');d.polygon([(6,8),(9,11),(6,14),(3,11)],HIGH)
        rows=4 if kind==1 else 8
        for j in reversed(range(rows)):
            y=(6+11*j) if kind==1 else (13+4.7*j)
            for s in (-1,1):
                cy=round(y)+s
                p.line((32,cy,32+9*s,cy+3),INK,4);p.line((32,cy,32+9*s,cy+3),GOLD,2)
                tube=piece.rotate(s*(41 if kind==1 else 60-j*3),Image.Resampling.NEAREST,expand=True)
                im.alpha_composite(tube,(32+15*s-tube.width//2,cy+10-tube.height//2))
            p.ellipse((29,round(y)-1,35,round(y)+4),RED,INK);p.line((30,round(y),33,round(y)),HIGH)
        if kind==2:
            p.polygon([(32,0),(45,12),(32,25),(19,12)],DARK,INK,2)
            p.polygon([(32,2),(42,12),(32,22),(22,12)],RED,GOLD,2);flower(p,32,12,6)
        else:
            p.ellipse((28,1,36,10),outline=INK,width=3);p.ellipse((29,2,35,9),outline=GOLD)
    return grain(im,92+kind,3)


def tube(x,y,z,r,length,angle):
    """A roll sliced into three chords, its fuse at local -Z. UVs stay continuous."""
    def rot():return ('y',angle,[x,y,z])
    parts=[]
    for left,right,h in [(-1,-.55,.58),(-.55,.55,1),(.55,1,.58)]:
        u,v=(left+1)*8,(right+1)*8
        cover=('wrap',(u,0,v,16))
        face=('cap',(u,8-8*h,v,8+8*h))
        part=box(x+r*left,y-r*h,z,x+r*right,y+r*h,z+length,'wrap',top=cover,down=cover,
                 front=face,back=face,turn=rot())
        for key in ('east','west'):part['faces'][key]['rotation']=90
        if left<-.55:part['faces'].pop('east')
        if right>.55:part['faces'].pop('west')
        parts.append(part)
    for dist in (.06,length-.27):
        parts.append(box(x-r*.57,y+r,z+dist,x+r*.57,y+r*1.056,z+dist+.21,'gold',turn=rot()))
    parts.append(box(x-.12,y-.12,z-1.05,x+.12,y+.12,z+.02,'fuse',turn=rot()))
    return parts


def models(names):
    tex={k:B+'cracker_'+s for k,s in dict(wrap='wrapper',cap='cap',fuse='fuse',
                                          gold='gold',cord='twist',ember='ember').items()}
    for i,name in enumerate(names):
        if i==0:
            parts=tube(9,1.35,5,1.35,5.85,-22.5)
            parts.extend([box(9.27,1.21,3.63,10.38,1.48,4.19,'fuse'),
                          box(10.07,1.19,2.67,10.4,1.51,3.78,'fuse')])
            tip=(10.24,1.35,2.68)
        else:
            parts=[box(7.7,.47,1.98,8.3,1.01,13.48,'cord'),box(7.85,.54,.75,8.15,.86,2.4,'fuse')]
            for j in range(4 if i==1 else 8):
                z=2.18+j*(2.81 if i==1 else 1.38)
                y=.92 if i==1 else .8+1.59*(j%2)
                for sign in (-1,1):
                    parts+=tube(8+sign*.76,y,z,.92 if i==1 else .8,4.55 if i==1 else 4.86,sign*45)
                parts.append(box(7.63,.38,z-.95,8.37,y+.27,z-.38,'gold' if j%2==0 else 'cord'))
            if i==2:
                parts.extend([box(7.83,2.27,3,8.17,2.61,12.9,'cord'),
                              box(6.65,2.62,1.65,9.35,3.12,4.35,'gold',turn=('y',45,[8,2.8,3])),
                              box(6.87,3.12,1.87,9.13,3.23,4.13,'cord',turn=('y',45,[8,2.8,3])),
                              box(7.61,3.23,2.61,8.39,3.33,3.39,'gold')])
            tip=(8,.7,.75)
        x,y,z=tip
        sparks=[box(x-.38,y-.35,z-.32,x+.38,y+.35,z+.42,'ember'),
                box(x-.12,y+.26,z-.13,x+.12,y+1.1,z+.13,'ember',turn=('z',-22.5,[x,y,z])),
                box(x-.14,y+.31,z-.11,x+.14,y+.9,z+.11,'gold',turn=('z',45,[x,y,z]))]
        for part in sparks:part['neoforge_data']=dict(block_light=15, ambient_occlusion=False)
        block(name,parts,tex,'wrap')
        block(name+'_lit',parts+sparks,tex,'wrap')
