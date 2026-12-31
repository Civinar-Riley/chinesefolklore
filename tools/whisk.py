"""A tied horsehair whisk, with a stepped ferrule and an off-centre fall of hair."""
from math import sin, cos, radians
from random import Random
from PIL import Image, ImageDraw
from craft import box, surface, grain, save, tint

FIBRES={'silk':'#ece4cb','flax':'#bdb29d','ivory':'#fff6df','pearl':'#d5d3c9'}


def textures():
    for i,(name,base) in enumerate(FIBRES.items()):
        im=Image.new('RGB',(16,48),base);p=ImageDraw.Draw(im);rng=Random(i)
        for x in range(16):
            p.line((x,0,x,47),tint(base,rng.randint(-20,12)))
            y=rng.randint(1,31);p.line((x,y,x,y+12),tint(base,rng.randint(-15,12)))
        save('field_'+name,grain(im,i,2),'item')
    save('field_bamboo',surface('#7d432b','wood').transpose(Image.Transpose.ROTATE_90),'item')
    save('field_cuff',surface('#c18c47','metal'),'item')
    save('field_nephrite',surface('#39816e','metal'),'item')
    im=Image.new('RGBA',(64,64));p=ImageDraw.Draw(im)
    p.line((4,60,9,55,10,51),'#5d1820',4);p.line((4,60,9,55,10,51),'#ec4523',2)
    p.line((9,53,41,13),'#341d20',8);p.line((9,53,41,13),'#955732',5);p.line((8,51,39,12),'#e6a956',2)
    for x,y in [(9,52),(17,42),(30,26)]:
        p.line((x-3,y-3,x+3,y+3),'#552829',5);p.line((x-3,y-3,x+3,y+3),'#eab455',3)
    for i in range(11):
        p.line([(37,13),(43+i,7+i//4),(51+i,15),(50+i,28),(42+i,41),(41+i,49+i%4)],'#665b52',5)
    for i in range(13):
        last=45+i%4*2
        p.line([(37,13),(43+i,7+i//4),(49+i,15),(48+i,28),(40+i,41),(39+i,last)],list(FIBRES.values())[i%4],2)
    p.line((31,14,41,23),'#432426',9);p.line((31,14,41,23),'#f4bd61',6);p.line((33,16,39,21),'#27675f',3)
    p.line((29,19,36,25),'#c52220',3);p.line((31,22,31,30,27,36),'#782229',3)
    p.line((30,23,30,30,26,36),'#ec4b2a');save('taoist_whisk',grain(im,25,3),'item')


def geometry():
    a=[]
    def ring(lo,hi,r,t):a.append(box(8-r,lo,8-r,8+r,hi,8+r,t))
    ring(-2.4,11.8,.64,'bamboo')
    for y in (-2.28,2.13,9.41):
        ring(y,y+.38,.82,'cuff');ring(y+.38,y+.66,.71,'nephrite')
    ring(-2.91,-2.4,.73,'cuff');ring(-3.86,-2.91,.23,'red')
    ring(-4.52,-3.86,.49,'nephrite');ring(-5.66,-4.52,.34,'red')
    ring(11.8,12.45,.86,'red');ring(12.45,13.01,.99,'cuff');ring(13.01,14.16,1.14,'nephrite');ring(14.16,14.6,1.31,'cuff')
    a += [box(6.48,11.75,7.64,7.28,12.52,8.36,'red'),box(6.47,10.09,7.86,6.81,11.89,8.14,'red'),
          box(6.22,9.47,7.63,7.05,10.09,8.37,'cuff'),box(6.25,7.83,7.67,7.01,9.47,8.33,'red')]
    # Each lock follows the same continuous arch, then fans away from the shaft.
    for i,(z,w,dx,drop,t) in enumerate([(6.83,.77,.05,.8,'pearl'),(7.57,.88,.51,1.17,'silk'),(8.48,.93,.3,.03,'ivory'),
            (9.19,.75,.03,1.55,'pearl'),(7.1,.77,-.57,1.82,'flax'),(8.01,1.23,-.72,1.03,'pearl'),
            (8.96,.75,-.58,2.5,'flax'),(7.26,.73,1.11,3.2,'ivory'),(8.63,.79,1.05,2.23,'silk')]):
        x=7.8+dx;y=14.55
        for j,(length,ang) in enumerate([(1.3+dx*.46,180),(2.08+dx*.53,135),(1.56,90),(1.92,45),(2.28,0),
                                         (4.22+dx*.61,22.5),(3.73,0),(2.72-drop*.56,-22.5)]):
            r=w*(.53 if j<6 else .44 if j==6 else .31)
            theta=ang if abs(ang)<=45 else ang-90 if ang<180 else 0
            u=x+length*sin(radians(ang))/2;v=y-length*cos(radians(ang))/2
            long=length/2+.16
            rx,ry=(long,r) if (ang-theta)%180 else (r,long)
            a.append(box(u-rx,v-ry,z-r,u+rx,v+ry,z+r,t,turn=('z',theta,[round(u,5),round(v,5),z]) if theta else None))
            x+=length*sin(radians(ang));y-=length*cos(radians(ang))
    return a
