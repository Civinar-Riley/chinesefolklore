"""Paired stone guardians. Cut granite, raised brows, spiral curls and carved paw pads."""
from PIL import ImageDraw
from craft import box, surface, grain, save
from brocade import cloud, rosette

INK='#202c33';SHADE='#445461';MID='#73828a';PALE='#acb8b5';LIGHT='#d8d9c6'


def textures():
    def tile(k,im):save('court_'+k,grain(im,147,3))
    for name,base in [('lion','#869496'),('shade','#637480'),('ivory','#b4bdb6'),('ink',INK)]:
        tile(name,surface(base,size=32,seed=name))
    im=surface('#72828c');d=ImageDraw.Draw(im)
    for r,c in ((0,SHADE),(2,PALE),(4,MID),(6,SHADE),(9,PALE),(12,INK)):
        d.rounded_rectangle((r,r,31-r,31-r),radius=14-r,fill=c)
    d.line([(13,15),(18,14),(20,18),(18,22),(10,23),(6,17),(7,10),(13,6),(21,7),(26,13),(25,22),(18,28)],MID,4)
    d.line([(14,14),(18,14),(19,16)],LIGHT,2);d.arc((3,3,28,28),189,310,LIGHT,2)
    tile('mane',im)
    im=surface('#93a0a0',size=64).resize((64,36));d=ImageDraw.Draw(im)
    for x,s in ((0,1),(63,-1)):
        def path(pts,c,w):d.line([(x+s*u,v) for u,v in pts],c,w)
        path([(1,18),(6,10),(15,7),(24,11),(29,19),(27,30),(17,34),(6,31),(1,26)],SHADE,4)
        path([(3,13),(8,6),(16,5),(27,11)],PALE,3)
        path([(4,30),(12,33),(20,31),(24,28)],LIGHT,2)
        path([(2,8),(7,2),(22,4),(28,9)],SHADE,3)
    d.line((30,8,32,13,34,8),LIGHT,2);tile('face',im)
    im=surface('#667680');d=ImageDraw.Draw(im)
    for r,c in ((2,SHADE),(4,PALE),(6,LIGHT),(9,INK)):
        d.ellipse((r,r,31-r,31-r),c)
    d.ellipse((10,10,21,23),INK);d.rectangle((10,10,13,13),'#fff4d4');d.line((16,24,23,21),MID,2)
    tile('eye',im)
    im=surface(PALE);d=ImageDraw.Draw(im)
    for s in (-1,1):
        for x,y in ((5,17),(11,20),(10,14)):d.ellipse((15+s*x,y,17+s*x,y+2),MID)
        d.line([(16,8),(16,23),(16+6*s,26),(16+13*s,23)],SHADE,2)
    d.line((5,5,25,5),LIGHT,2);tile('muzzle',im)
    im=surface('#9c302b','silk',32);d=ImageDraw.Draw(im)
    for y in (1,28):d.line((0,y,31,y),'#daa457',3)
    for x in (3,10,17,24):d.polygon([(x,15),(x+3,9),(x+6,15),(x+3,21)],'#e6a44c')
    tile('collar',im)
    im=surface('#727e80');d=ImageDraw.Draw(im);rosette(d,16,16,15,SHADE,LIGHT,PALE)
    tile('ball',im)
    im=surface('#a3aeac');d=ImageDraw.Draw(im)
    for x in (8,23):
        d.ellipse((x-5,6,x+5,18),LIGHT,SHADE,2);d.ellipse((x-3,9,x+3,16),INK);d.point((x-2,10),LIGHT)
        d.line((x-4,4,x+3,4),SHADE,2)
    d.ellipse((8,16,23,29),LIGHT);d.polygon([(11,17),(20,17),(16,22)],INK);d.line((12,24,16,22,20,24),SHADE,2)
    tile('cub',im)
    im=surface('#60727d',size=64).resize((80,20));d=ImageDraw.Draw(im)
    for y,c in ((0,LIGHT),(2,SHADE),(17,PALE),(19,SHADE)):d.line((0,y,79,y),c)
    for x,s in [(4,1),(75,-1)]:
        for a in (0,12):cloud(d,x+s*a,14,s,PALE)
    rosette(d,40,10,9,INK,PALE,LIGHT);tile('lion_base',im)
    tile('lion_brass',surface('#c19655','metal'))


def geometry(left):
    a=[box(.6,0,.6,15.4,.64,15.4,'shade'),box(.96,.64,.96,15.04,1,15.04,'ivory'),
       box(1.56,1,1.56,14.44,2.46,14.44,'shade',sides='lion_base'),
       box(.96,2.46,.96,15.04,2.76,15.04,'shade'),box(.68,2.76,.68,15.32,3.2,15.32,'lion'),
       box(4,3.2,6.35,12,8.3,13.5,'lion'),box(4.4,5.42,4.6,11.6,11,11.51,'lion'),
       box(3.36,8.04,4.24,12.64,9.13,11.63,'collar'),box(7,7.03,3.75,9,8.5,4.6,'lion_brass'),
       box(7.42,6.9,3.65,8.58,7.18,4.24,'shade'),box(3.04,9.14,4.4,12.96,14.8,12,'shade'),
       box(3.57,10.3,2.75,12.43,14.36,7.25,'lion',front='face'),
       box(4.72,8.73,2.03,11.28,9.68,5.91,'lion'),box(5.12,9.68,2.09,10.88,10.64,3.71,'ink'),
       box(5,10.33,1.21,11,11.89,3.83,'ivory',front='muzzle'),box(6.36,11.34,.74,9.64,12.36,2.62,'shade'),
       box(7.05,12.18,1.37,8.95,13.27,2.87,'lion'),box(6.37,9.54,1.95,9.63,9.92,2.16,'shade')]
    for s in (-1,1):
        def piece(x,y,z,X,Y,Z,t,**kw):
            lo,hi=sorted((8+s*x,8+s*X))
            a.append(box(lo,y,z,hi,Y,Z,t,**kw))
        piece(2.11,3.2,8.2,5.17,6.59,13.08,'lion');piece(3.04,3.2,6.6,5.45,4.65,10.42,'ivory')
        piece(4.36,5.68,8.75,5.32,7.24,11.11,'mane')
        # Two large eyes, tilted brow ridges and curled ears.
        piece(1.19,11.8,2.36,3.66,13.92,2.94,'shade',front='eye')
        piece(.76,13.28,2.22,3.64,14.07,3.26,'ivory',turn=('z',s*22.5,[8+s*2.2,13.64,2.8]))
        piece(3.64,13.24,5.73,6,15.29,8.03,'shade',front='mane');piece(4.06,14.06,5.61,5.55,15.45,6.12,'ivory')
        piece(.65,11.59,.67,1.24,12.01,.74,'ink');piece(1.69,9.47,1.91,2.24,10.43,2.52,'ivory')
        piece(2.07,10.9,2.16,4.11,11.73,3.23,'ivory');piece(2.94,10.15,2.52,4.19,11,4.27,'lion')
        # Staggered locks trace the cheeks, the crown and the back of the neck.
        for x,y,z,r in [(5.06,10.28,4.15,1.18),(5.31,12.41,4.3,1.09),(4.1,14.29,4.61,1.01),
                        (2.07,14.92,4.53,1.06),(5.39,10.98,6.73,1.15),(5.22,11.41,9.11,1.36),
                        (4.61,13.69,9.83,1.22),(4.08,10.51,11.69,1.16),(2.18,12.53,11.67,1.23),
                        (2.61,14.43,8.29,1.43)]:
            piece(x-r,y-r,z-r,x+r,y+r,z+r,'mane')
    a += [box(6.84,13.9,3.26,9.16,16,5.44,'mane'),box(6,14.5,5.46,10,15.68,9.35,'shade'),
          box(6.38,10.37,11.47,9.62,13.68,12.95,'mane'),box(6.89,4.23,13,9.11,7.77,14.48,'mane')]
    raised,flat=(4.86,11.12) if left else (11.14,4.88)
    for x,h in [(flat,3.2),(raised,6.38)]:
        a.append(box(x-1.36,h+1,4.02,x+1.36,8.3,7.25,'lion'))
        a.append(box(x-1.55,h,2.13,x+1.55,h+1.37,5.49,'lion'))
        for j in (-1,0,1):
            a.append(box(x+j-.44,h+.01,1.56+abs(j)*.18,x+j+.44,h+1.04,2.26,'ivory'))
    x=raised
    if left:
        for w,y,Y in [(1.36,3.2,3.63),(1.82,3.63,6),(1.37,6,6.38)]:
            a.append(box(x-w,y,3.58-w,x+w,Y,3.58+w,'shade',sides='ball'))
        a.append(box(x-1.19,3.77,1.63,x+1.19,5.93,1.76,'ball'))
    else:
        a.append(box(x-1.28,3.2,2.11,x+1.28,5.38,5.54,'lion'))
        a.append(box(x-1.54,3.88,1.57,x+1.54,6.38,4.6,'shade',front='cub'))
        for s in (-1,1):
            a.append(box(x+s*1.43-.44,5.61,1.92,x+s*1.43+.44,6.49,3.1,'mane'))
            a.append(box(x+s*.85-.42,3.2,1.34,x+s*.85+.42,3.94,2.58,'ivory'))
    return a
