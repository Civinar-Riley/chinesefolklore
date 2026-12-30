"""Carved wooden lattice. All dragon, pearl, wave and fret paths are authored here.
The only raster input is the distinct rectangular meander design (木窗格-1).
"""
from functools import lru_cache
from random import Random
from PIL import Image, ImageDraw


@lru_cache(maxsize=1)
def dragon_cut():
    # The five pigments describe cut-through, heartwood, recessed lines, raised edges and sapwood.
    air, wood, low, high, light = range(5)
    plate = Image.new('L', (128,128))
    d = ImageDraw.Draw(plate)

    def cubic(a,b,c,e,t):
        return tuple(round((1-t)**3*x+3*(1-t)**2*t*y+3*(1-t)*t*t*z+t**3*w)
                     for x,y,z,w in zip(a,b,c,e))

    def curve(points, width=3, color=wood):
        assert len(points)%3==1
        line = [cubic(*points[i:i+4], t/40) for i in range(0,len(points)-1,3) for t in range(41)]
        d.line(line, color, width, joint='curve')

    def stroke(points, width=3, color=wood):
        d.line(points, color, width, joint='curve')

    def ring(x,y,r,color=wood,w=3):d.ellipse((x-r,y-r,x+r,y+r), outline=color, width=w)

    def fret(points,rotation):
        for _ in range(rotation):points=[(127-y,x) for x,y in points]
        stroke(points,3)

    # Each corner key bridges the roundel to the stiles. A narrow shared rail is part of the cut.
    d.rectangle((0,0,127,127),outline=wood,width=3)
    for r in range(4):
        fret([(1,29),(11,29),(11,12),(20,12),(20,20),(1,20)],r)
        fret([(29,1),(29,11),(20,11)],r)
        fret([(20,20),(27,27)],r)
        fret([(1,47),(10,47)],r);fret([(47,1),(47,10)],r)
    d.ellipse((7,7,120,120),outline=wood,width=5)
    d.ellipse((9,9,118,118),outline=high,width=1)
    # Horns fork above the brows, swept back from a long open muzzle.
    stroke([(51,36),(39,27),(30,26),(23,22)],4)
    stroke([(41,29),(38,19),(36,17)],3)
    stroke([(57,31),(54,20),(45,13)],4)
    stroke([(53,20),(59,16),(61,10)],3)
    stroke([(41,25),(46,26),(50,31)],3)
    stroke([(45,22),(48,27),(42,24)],2,high)
    stroke([(43,28),(34,23),(32,18)],2)
    d.polygon([(47,40),(27,40),(30,36),(20,35),(26,45),(13,47),(25,51),(19,60),(41,51)],wood)
    stroke([(24,41),(33,44),(40,41)],2,low)
    # A foreleg reaches for the pearl, with three fingers clear of the pearl's contour.
    curve([(48,65),(65,75),(79,62),(88,56)],6)
    stroke([(85,58),(96,55),(99,49)],4);stroke([(90,57),(100,59),(103,55)],3)
    stroke([(86,57),(89,51),(87,47)],3);stroke([(74,64),(82,63),(86,58)],1,high)
    # Tail fan and the rising neck form one continuous open S.
    d.polygon([(45,96),(32,91),(20,72),(22,86),(15,83),(24,96),(42,102),(35,94)],wood)
    curve([(47,42),(17,52),(25,82),(67,68),(107,54),(111,100),(73,103),
           (53,105),(35,98),(26,89)],14)
    for i in range(6):
        x=38+i*8; y=[79,80,79,77,74,73][i]
        d.polygon([(x-4,y-3),(x+4,y-5),(x+3,y+3)],wood)
    for j in range(4):
        y=70+j*7
        d.polygon([(95,y),(109,y-2),(99,y+7)],wood)
    curve([(49,43),(23,53),(27,78),(65,65),(107,50),(117,104),(73,107),
           (50,110),(31,98),(24,89)],2,low)
    curve([(46,44),(16,53),(29,88),(69,72),(101,59),(102,95),(73,98),
           (55,100),(43,96),(35,90)],2,high)
    for x,y in [(35,57),(37,64),(44,69),(52,70),(60,69),(68,66),(76,64),(84,64),
                (92,67),(98,73),(100,81),(98,89),(92,96),(85,100),(77,102),(68,103),(59,102),(50,100)]:
        stroke([(x-3,y-1),(x,y+2),(x+3,y-1)],1,low)
        stroke([(x-2,y-2),(x,y),(x+2,y-2)],1,high)
    # Folded hind leg and the tail's flame-shaped tip.
    stroke([(77,101),(84,88),(75,83),(64,89)],5)
    stroke([(67,88),(60,85),(54,88)],3);stroke([(67,89),(59,91),(56,95)],3)
    stroke([(78,100),(83,88),(77,84)],1,high)
    # Pierced lower jaw and hooked top lip.
    d.polygon([(32,36),(43,37),(49,29),(61,26),(65,31),(71,34),(76,30),(80,30),
               (83,36),(80,41),(69,40),(62,44),(73,46),(78,44),(76,51),
               (61,54),(54,52),(43,54),(36,49),(42,46),(32,46),(39,41)],wood)
    stroke([(48,48),(58,47),(65,50),(74,48)],2,low)
    d.polygon([(65,40),(70,39),(68,44)],light)
    d.polygon([(47,31),(62,21),(59,28),(67,25),(61,34),(50,35)],wood)
    stroke([(49,31),(55,30),(62,34),(69,34)],3,high)
    d.polygon([(50,35),(56,34),(64,37),(61,42),(55,42)],air)
    ring(58,38,3,light,2);d.point((57,37),high)
    stroke([(47,34),(42,41),(50,45),(40,49)],2,low)
    stroke([(75,34),(78,34),(79,36)],2,low)
    stroke([(55,48),(51,57),(44,59)],3);stroke([(60,52),(65,57),(62,61)],3)
    # Two long whiskers and the flaming pearl join the rim, without a floating centre.
    curve([(74,37),(87,33),(73,16),(84,20),(92,22),(85,28),(83,24)],2)
    curve([(73,38),(93,39),(103,56),(111,43)],2)
    curve([(92,33),(94,24),(102,24),(99,18)],3)
    ring(96,34,8,wood,4);ring(96,34,6,light,2)
    stroke([(102,30),(106,25),(107,30)],2)
    # Swirling breakers anchor the belly and the underside of the tail.
    curve([(26,90),(21,74),(7,72),(13,65),(18,60),(24,68),(18,69)],3)
    curve([(98,92),(106,84),(118,92),(114,74),(111,65),(104,72),(108,75)],3)
    stroke([(49,101),(44,107),(38,108)],3);stroke([(68,105),(65,117)],3)
    # Shallow scale facets and a contrasting jaw line stay readable on very pale timber.
    stroke([(47,39),(42,44),(46,45)],2,high)
    stroke([(61,48),(71,49),(75,46)],1,high)
    stroke([(63,36),(68,37),(73,34)],1,low)
    stroke([(30,43),(34,46),(39,45)],2,high)
    # Delete isolated pixels at sharp polygon tips. A pierced screen must remain one piece.
    pixels=plate.load()
    for y in range(1,127):
        for x in range(1,127):
            if pixels[x,y] and not (pixels[x-1,y] or pixels[x+1,y] or pixels[x,y-1] or pixels[x,y+1]):
                pixels[x,y]=air
    return plate


def dragon(base):
    mask=dragon_cut()
    pixels=mask.load(); im=Image.new('RGBA', mask.size); out=im.load()
    rng=Random(10452)
    color=bytes.fromhex(base)
    for y in range(128):
        grain=rng.randrange(-5,6)
        for x in range(128):
            tag=pixels[x,y]
            if not tag:continue
            lit=(x>0 and not pixels[x-1,y]) or (y>0 and not pixels[x,y-1])
            dark=(x<127 and not pixels[x+1,y]) or (y<127 and not pixels[x,y+1])
            bevel=30 if lit else -39 if dark else 0
            shade=bevel+grain+rng.randint(-3,3)+[0,0,-38,39,58][tag]
            out[x,y]=tuple(max(0,min(255,c+shade)) for c in color)+(255,)
    return im
