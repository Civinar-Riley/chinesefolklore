"""Narrow, threaded cash sword and inscribed peachwood blade. GUI art uses the same dies."""
from PIL import Image, ImageDraw, ImageOps
from craft import box, grain, surface

INK='#30191d';BROWN='#633121';CARVED='#9c5127';LIGHT='#ea994c';CORD='#a91722';RED='#eb3724';GOLD='#eab253';HIGH='#ffe296'


def cash(level):
    im=Image.new('RGBA',(32,32));p=ImageDraw.Draw(im)
    high,gold,green,base,shade=(('#fff4a5','#f6b74b','#a24b24','#db7b26','#7e351d') if level else
                                ('#f7d886','#bf9452','#447462','#987446','#624331'))
    for i,c in [(0,INK),(1,gold),(3,high),(4,shade),(5,base)]:p.ellipse((i,i,31-i,31-i),c)
    p.arc((1,1,30,30),25,156,shade,2);p.arc((2,2,29,29),189,286,high,2)
    for x,y in ((3,13),(5,21),(21,24),(23,6),(26,10)):
        p.line((x,y,x+2,y+1),green,2);p.point((x,y+2),high)
    for k in range(4):
        p=ImageDraw.Draw(im)
        for line in [[(13,7),(18,7)],[(14,9),(17,9)],[(16,6),(16,10)],[(12,8),(13,9)]]:
            p.line([(x,y+1) for x,y in line],shade,2);p.line(line,high)
        im=im.transpose(Image.Transpose.ROTATE_90)
    p=ImageDraw.Draw(im)
    for i,c in [(10,shade),(11,gold),(12,INK),(13,(0,0,0,0))]:p.rectangle((i,i,31-i,31-i),c)
    return grain(im,451,4)


def blade(level):
    im=surface('#a4552e','wood',96).transpose(Image.Transpose.ROTATE_90).crop((0,0,24,96)).convert('RGBA')
    p=ImageDraw.Draw(im)
    for x,c in [(0,INK),(1,BROWN),(2,LIGHT),(3,'#c87b41'),(4,'#e7914b'),(5,'#864125'),(11,'#c36e34'),(12,'#d58c4a'),(17,BROWN),(18,'#75301f'),(21,'#b87943'),(22,'#622815'),(23,INK)]:
        p.line((x,0,x,95),c)
    if level==2:
        for x in (2,20):
            p.line((x,1,x,95),GOLD,2)
            for y in (12,33,54,75,89):p.line((x,y,x+(-3 if x==20 else 3),y+3),HIGH,2)
    stars=[(16,16),(8,25),(15,34)]
    stroke=('#c92e19','#ff4c1b',GOLD)[level]
    p.line(stars,'#491517',3);p.line(stars,stroke)
    for x,y in stars:
        p.ellipse((x-3,y-3,x+3,y+3),'#69191b');p.ellipse((x-2,y-2,x+2,y+2),stroke)
        p.point((x-1,y-1),HIGH);p.point((x,y),'#ffe47b' if level else '#7a1814')
    # Engraved cinnabar ligature with the same three-star pattern as the reference.
    for path in [(6,43,17,43),(8,47,15,47),(12,40,12,54,7,60,13,58,16,61,16,65),
                 (7,49,6,55,9,53),(15,50,18,55),(8,64,13,62,12,75,8,82,7,79),
                 (6,68,17,67,15,70),(7,73,17,72),(15,73,17,82,18,80),(9,85,16,85)]:
        p.line(tuple(u+1 for u in path),'#54201b',3);p.line(path,stroke,2)
    p.rectangle((8,88,15,93),outline=stroke);p.line((12,88,12,93),stroke)
    return grain(im,617,3)


def handle():
    im=surface('#58281c','wood',32).transpose(Image.Transpose.ROTATE_90).resize((32,80),Image.Resampling.NEAREST)
    p=ImageDraw.Draw(im)
    for y in range(-13,80,18):
        for a,b in ((0,31),(31,0)):
            p.line((a,y,b,y+18),INK,6);p.line((a,y-1,b,y+17),CORD,4);p.line((a,y-2,b,y+16),'#e14b2b')
    for y in (0,77):p.line((0,y,31,y),GOLD,3)
    return im


def materials():
    yarn=surface(CORD,'silk');p=ImageDraw.Draw(yarn)
    for x in (2,6,9,14,19,22,27):p.line((x,5,x,31),RED,2);p.line((x+2,1,x+2,28),'#781623')
    return {'relic_handle':handle(),'relic_edge':surface(BROWN,'wood'),'relic_guard':surface(CARVED,'wood'),
            'relic_tassel':yarn,'sword_gilt':surface('#c48d44','metal'),'sword_jade':surface('#397767','metal')}


def hilt(level):
    parts=[box(7.15,.51,7.17,8.85,5.18,8.83,'handle'),box(7.02,.12,7,8.98,.67,9,'gold'),
           box(7.15,-.24,7.26,8.85,.12,8.74,'guard'),box(7.75,-1.2,7.75,8.25,-.24,8.25,'tassel'),
           box(7.54,-1.64,7.55,8.46,-.83,8.45,'jade' if level else 'tassel',turn=('z',45,[8,-1.23,8])),
           box(7.64,-2.05,7.64,8.36,-1.58,8.36,'gold'),box(7.49,-3.6,7.59,8.51,-2.05,8.41,'tassel')]
    for j in range(-2,3):
        x=8+j*.31
        parts.append(box(x-.15,-4.66+.11*abs(j),7.53,x+.15,-3.43,8.47,'tassel',
                         turn=('z',j*11.25,[x,-3,8]) if abs(j)==2 else None))
    return parts


def wooden(level):
    a=hilt(level)
    a += [box(4.91,5,7.06,11.09,6.27,8.94,'guard'),box(5.17,5.11,6.94,10.83,5.4,9.06,'edge'),
          box(6.7,4.85,6.83,9.3,6.61,9.17,'gold' if level==2 else 'guard'),
          box(7.29,5.23,6.7,8.71,6.24,9.3,'gold'),box(7.61,5.39,6.63,8.39,6.11,9.37,'jade' if level else 'edge')]
    for s in (-1,1):
        x=8+s*3.29;t=('z',s*22.5,[x,5.76,8])
        a.append(box(x-.78,5.27,7.05,x+.78,6.41,8.95,'guard',turn=t))
        x+=s*.63
        a.append(box(x-.23,5.68,7.19,x+.23,6.86,8.81,'gold' if level else 'edge',turn=t))
    # UV windows preserve a single engraving through both bevels and the point.
    for lo,hi,w in [(6.56,18.75,1.51),(18.75,19.51,1.32),(19.51,20.24,1.09),(20.24,20.87,.84),(20.87,21.52,.55),(21.52,22,.26)]:
        u=8-w*8/1.51
        paint=('blade',(u,(22-hi)*16/15.44,16-u,(22-lo)*16/15.44))
        a.append(box(8-w,lo,7.61,8+w,hi,8.39,'gold' if level==2 else 'edge',front=paint,back=paint))
    return a


def coins(level):
    a=hilt(level)
    # Stepped perimeter slices leave a metal rim at glancing angles. Each disc has a
    # pierced square centre in the face and a red tie emerging just above the centre.
    for i,(x,y) in enumerate([(5.76,5.98),(10.24,5.98)]+[(8,5.98+k*1.8) for k in range(9)]):
        depth=.76 if i<2 else .95 if i==2 else .39+.125*(i%2)
        r=1.38
        for u,v,w in [(0,4,10),(4,8,14),(8,24,16),(24,28,14),(28,32,10)]:
            face=('disc',((16-w)/2,u/2,(16+w)/2,v/2))
            a.append(box(x-r*w/16,y+r*(1-v/16),8-depth,x+r*w/16,y+r*(1-u/16),8+depth,
                         'gold' if level else 'jade',front=face,back=face))
        if i<2:
            a.append(box(x-.5,y-.13,7.2,x+.5,y+.13,8.8,'cord'))
    for z in (7.4,8.6):a.append(box(7.88,6.39,z-.092,8.12,21.56,z+.092,'cord'))
    a += [box(7.86,5.02,6.96,8.14,7.18,9.04,'cord'),box(7.61,21.46,7.7,8.39,21.89,8.3,'gold'),
          box(7.79,21.89,7.81,8.21,22.28,8.19,'gold')]
    return a


def icon(level,coin=False):
    im=Image.new('RGBA',(40,112));p=ImageDraw.Draw(im)
    p.rectangle((16,65,23,87),INK);im.paste(handle().resize((6,21),Image.Resampling.NEAREST),(17,66))
    p.rectangle((16,86,23,89),GOLD,INK);p.line((19,90,19,95),CORD,3);p.rectangle((17,92,21,95),RED,INK)
    p.polygon([(18,96),(21,96),(24,107),(20,109),(15,108)],CORD,INK);p.line((19,99,18,106),RED,2);p.line((18,97,21,97),GOLD,2)
    if coin:
        die=cash(level).resize((14,14),Image.Resampling.NEAREST)
        for x,y in [(4,60),(22,60)]+[(13,60-7*i) for i in range(8,-1,-1)]:im.alpha_composite(die,(x,y))
        p.line((19,6,19,69),CORD,3);p.line((19,8,19,67),RED);p.polygon([(17,5),(19,0),(22,5)],GOLD,INK)
    else:
        edge=blade(level).resize((14,62),Image.Resampling.NEAREST)
        mask=Image.new('L',edge.size);ImageDraw.Draw(mask).polygon([(6,0),(8,0),(13,12),(13,61),(0,61),(0,12)],255)
        im.paste(edge,(13,1),mask);p.line((13,60,13,13,19,1,20,1,26,13,26,60),INK)
        p.polygon([(2,58),(6,57),(10,61),(30,61),(34,57),(38,58),(36,64),(30,67),(9,67),(3,64)],CARVED,INK,2)
        p.line((5,60,10,63,29,63,35,60),GOLD if level else LIGHT,2);p.rectangle((15,60,24,68),GOLD,INK,2)
        p.rectangle((18,63,21,65),'#2c7364' if level else '#903729')
    im=im.rotate(-45,Image.Resampling.NEAREST,expand=True)
    return ImageOps.pad(im.crop(im.getbbox()),(64,64),Image.Resampling.NEAREST,color=(0,0,0,0))
