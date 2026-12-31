"""Four pierced paper roundels. All cutters work on a binary mask before dyeing."""
from math import cos, sin, pi
from PIL import Image, ImageDraw, ImageChops
from craft import grain


def polar(a, radius, tangent=0, x=63.5, y=63.5):
    return round(x+sin(a)*radius+cos(a)*tangent), round(y-cos(a)*radius+sin(a)*tangent)


def border(p):
    for inset,w in [(1,4),(10,3)]:
        p.ellipse((inset,inset,127-inset,127-inset),outline=255,width=w)
    for i in range(24):
        a=i*pi/12
        p.polygon([polar(a,r,t) for r,t in [(53,0),(56,5),(60,0),(56,-5)]],255)
        p.line([polar(a,53),polar(a,61)],255,2)
        p.ellipse([v+d for d in (-1,1) for v in polar(a,56)],0)


def lotus(p):
    for i in range(8):
        a=i*pi/4
        def leaf(path, c=255, angle=a):
            p.polygon([polar(angle,r,t) for r,t in path],c)
        leaf([(14,0),(24,9),(36,9),(44,6),(55,0),(44,-6),(36,-9),(24,-9)])
        leaf([(20,0),(27,5),(36,6),(44,2),(47,0),(40,-4),(32,-6),(27,-5)],0)
        leaf([(15,0),(31,3),(39,0),(31,-3)])
        leaf([(23,0),(34,4),(45,7),(51,4),(54,0),(51,-4),(45,-7),(34,-4)],255,a+pi/8)
        leaf([(32,0),(46,4),(51,0),(46,-4)],0,a+pi/8)
    p.ellipse((46,46,81,81),255)
    p.ellipse((50,50,77,77),0)
    for i in range(8):
        a=(i+.5)*pi/4
        x,y=polar(a,9)
        p.ellipse((x-3,y-3,x+3,y+3),255)
        p.line([polar(a,4),polar(a,15)],255,2)
    p.ellipse((59,59,68,68),255)
    p.rectangle((62,62,65,65),0)


def cloud(p,x,y,sign=1):
    path=[(0,0),(8,-1),(11,-6),(17,-8),(22,-6),(23,-1),(20,2),(16,1),(16,-2)]
    p.line([(x+sign*u,y+v) for u,v in path],255,3,joint='curve')
    p.line([(x+sign*6,y+4),(x+sign*18,y+4),(x+sign*26,y+2)],255,2)


def dragon(p):
    # A coiled body around the flaming pearl, with a forked tail and three talons.
    spine=[(64,41),(79,40),(94,49),(101,62),(99,74),(90,86),(76,95),(57,96),(43,90),(36,79),(40,70),(50,67),(62,69),(69,65)]
    p.line(spine,255,16,joint='curve')
    p.line(spine,0,3,joint='curve')
    for a,b in zip(spine,spine[1:]):
        x,y=a;u,v=b
        dx,dy=u-x,v-y
        norm=(dx*dx+dy*dy)**.5
        c,s=dx/norm,dy/norm
        for j in (.25,.75):
            def at(i,k):return round(x+j*dx+c*i+s*k),round(y+j*dy+s*i-c*k)
            p.polygon([at(-4,6),at(0,13),at(3,6)],255)
            p.line([at(-2,6),at(0,3),at(2,6)],0,2)
            p.line([at(0,-2),at(-1,-5)],0,2)
    p.polygon([(55,66),(66,61),(69,53),(71,60),(80,52),(76,64),(81,63),(72,71),(63,73)],255)
    p.line((61,69,71,66,74,62),0,2)
    for x,y,s in [(81,41,1),(94,78,1),(51,96,-1)]:
        p.line((x,y,x+s*5,y-7,x+s*11,y-7,x+s*15,y-13),255,4)
        for i in (-1,0,1):p.line((x+s*14,y-11,x+s*(15+5*i),y-16,x+s*(17+5*i),y-17),255,2)
    # Long muzzle, sweeping brows, antlers and two windblown whiskers.
    p.polygon([(25,43),(29,36),(41,36),(47,29),(54,26),(64,30),(74,25),(71,34),
               (85,32),(76,41),(84,46),(68,47),(75,54),(62,51),(56,57),(42,58),(37,53),(52,52),(54,48),(32,48)],255)
    for path in [(55,33,60,22,75,15),(61,24,70,24,79,19),(53,31,48,22,40,19),(48,24,37,25)]:p.line(path,255,4)
    p.line((48,36,53,32,60,35,68,33),0,2)
    p.ellipse((48,36,60,44),0);p.ellipse((50,37,54,42),255)
    p.ellipse((30,39,34,42),0);p.polygon([(34,46),(40,46),(36,52)],255)
    p.line((28,44,19,38,22,31,31,29,39,33,41,37),255,3)
    p.line((42,55,34,60,25,59,20,54,14,56),255,2)
    p.line((62,44,71,41,66,40),0,2)
    p.ellipse((14,64,31,81),255);p.ellipse((18,68,27,77),0);p.ellipse((21,70,26,75),255)
    p.line((21,72,18,61,12,60),255,3)
    p.line((25,65,32,63,37,68),255,2)


def phoenix(p):
    # The far wing, curved neck and crest meet the rim at the tips of the feathers.
    p.polygon([(50,62),(34,58),(21,44),(25,56),(13,52),(23,64),(15,65),(27,72),(45,73)],255)
    p.line((19,57,31,65,42,66),0,2)
    p.polygon([(31,44),(39,34),(46,29),(54,30),(59,35),(58,42),(51,49),(52,55),
               (65,55),(81,62),(70,75),(55,80),(43,75),(37,65),(39,55),(48,42),(43,39)],255)
    p.ellipse((43,33,51,38),0);p.rectangle((45,33,47,36),255)
    p.line((54,41,46,54,45,62,48,67,55,70),0,2)
    for path in [(52,32,50,23,38,20),(54,33,59,24,70,22,75,14),(57,34,66,29,74,28)]:
        p.line(path,255,3)
        x,y=path[-2:];p.ellipse((x-3,y-3,x+3,y+3),255)
    p.polygon([(51,65),(65,46),(79,36),(89,22),(86,39),(99,30),(94,46),(110,42),
               (101,54),(114,53),(104,65),(89,72),(67,74)],255)
    for path in [(58,62,69,48,82,36),(63,64,83,51,93,40),(70,66,88,58,102,49),(84,66,100,61,107,56)]:p.line(path,0,3)
    # Three long, eye-spotted tail plumes.
    for path in [[(66,71),(92,70),(100,74),(105,83),(98,92),(89,93),(85,88),(88,82),(93,83)],
                 [(61,72),(77,80),(79,92),(74,102),(60,105),(52,98),(54,91),(62,89),(66,95)],
                 [(50,73),(40,78),(36,87),(32,91),(26,86),(28,82)]]:
        p.line(path,255,9,joint='curve');p.line(path,0,3,joint='curve')
        x,y=path[-1];p.ellipse((x-5,y-5,x+5,y+5),255);p.ellipse((x-2,y-2,x+2,y+2),0)
    p.line((76,98,84,105,79,113),255,3)
    p.line((52,97,44,99,41,110),255,3)
    p.line((94,73,109,68,116,70),255,3)


def carp(p):
    # Forked tail, raised dorsal fin, overlapping scales and two barbels.
    p.polygon([(73,65),(85,49),(96,45),(105,35),(108,53),(103,61),(96,64),
               (104,69),(111,81),(107,91),(96,83),(85,80)],255)
    for path in [(86,63,98,53,104,43),(92,63,101,58,104,52),(86,68,99,73,107,85),(90,68,101,70)]:p.line(path,0,2)
    p.polygon([(28,52),(42,38),(58,30),(75,34),(70,39),(83,39),(71,54)],255)
    for x in range(44,71,6):p.line((x,49,x+6,36),0,2)
    p.polygon([(18,65),(27,52),(42,44),(58,43),(72,49),(86,60),(90,69),(76,74),(66,83),
               (49,87),(34,83),(24,76),(18,77),(14,72),(23,69)],255)
    p.ellipse((25,54,39,68),0);p.ellipse((28,56,36,64),255);p.line((36,61,40,61),255,3);p.rectangle((29,57,31,59),0)
    p.line((43,50,48,59,47,69,42,76,34,77),0,3)
    for i in range(4):
        x=48+i*8
        for y in range(50+4*(i%2),81,10):
            if (i==3 and not 58<=y<=70) or (i==2 and y==50):continue
            p.arc((x-2,y-5,x+7,y+5),275,85,0,2)
    p.line((25,72,20,84,28,88,33,84),255,2)
    p.line((21,66,14,64,10,59),255,2)
    p.polygon([(44,71),(49,69),(64,87),(52,92),(39,89)],255)
    for x in (43,48,53):p.line((x,78,x+2,87),0,2)
    cloud(p,30,37);cloud(p,93,31,-1)
    for i in (0,1):
        y=97+i*8
        p.line((33+i*8,y,46,y-2,57,y+2,71,y-3,82,y-1,101-i*12,y-5),255,3)
    p.line((75,76,88,89,87,94),255,3)
    p.line((44,89,38,96,49,105,53,115),255,3)
    p.line((83,95,78,102,85,109),255,3)


def cut(name):
    mask=Image.new('L',(128,128));p=ImageDraw.Draw(mask)
    border(p)
    {'red':lotus,'dragon':dragon,'phoenix':phoenix,'fish':carp}[name.split('_')[0]](p)
    # Discard slivers and isolated dots left by intersecting knife cuts.
    ImageDraw.floodfill(mask,(63,2),128)
    mask=mask.point(lambda v: 255 if v==128 else 0)
    # Only colour the visible fibres. A single bright cut edge reads against dark lattice.
    art=Image.new('RGBA',mask.size,'#c41c23')
    art.paste('#ed422d',mask=ImageChops.subtract(mask,ImageChops.offset(mask,1,1)))
    art.paste('#921025',mask=ImageChops.subtract(mask,ImageChops.offset(mask,-1,-1)))
    art.putalpha(mask)
    return grain(art,264,5)
