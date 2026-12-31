"""Original seal-script motifs, on fibrous yellow paper. Fragments use scrolls.py."""
from random import Random
from PIL import Image, ImageDraw
from craft import grain, surface

INK = '#9f1716'
RED = '#c72315'
# Each design carries a different head, central ligature, tail and seal.
SIGNS = {
    'sealing': ('#a81812',[
        (13,7, 11,10, 14,10, 12,14), (13,16, 13,23, 8,26, 10,30, 16,26, 19,29, 17,31),
        (8,18, 17,18),(10,21, 16,21),(7,27, 6,36, 3,38),(13,30, 9,35, 16,32, 9,40, 4,44),
        (12,34, 15,34, 15,41, 18,44, 20,42),(18,34, 21,34),(12,39, 7,46, 10,45), (17,40, 19,47)]),
    'explosive': ('#e95116',[
        (4,14, 6,10, 10,12, 13,5, 16,12, 20,9, 21,15, 17,18, 8,18, 4,14),
        (10,15, 12,12, 15,16),(7,21, 19,21),(10,19, 10,24, 16,24, 16,19),
        (5,25, 8,29, 5,33, 11,31, 14,25, 15,30, 21,27, 18,34, 20,37),
        (8,36, 14,31, 11,38, 16,36, 14,40, 9,44, 7,42),(14,39, 19,45, 21,44),(5,38, 3,43)]),
    'revelation': ('#136677',[
        (4,13, 9,9, 14,8, 20,11, 22,13, 17,16, 12,17, 6,15, 4,13), (13,4, 13,7),(6,6,8,8),(19,6,17,8),
        (7,20, 13,22, 19,19),(13,18, 13,26, 8,28, 9,35, 18,34, 18,26, 12,26), (9,31, 17,30),
        (13,33, 12,38, 6,43, 4,42, 5,40), (15,35, 15,42, 20,44, 22,41),(9,39, 5,36, 4,32)]),
    'house_ward': ('#9b261b',[
        (3,14, 7,13, 13,6, 20,13, 23,13), (5,16, 20,16), (7,16, 7,23, 17,23, 19,16),
        (13,11, 13,19),(10,19, 16,19), (5,27, 13,25, 20,27), (7,26, 7,34, 4,41),
        (17,26, 18,39, 22,43), (9,31, 16,30, 11,34, 15,35, 12,39, 12,46, 9,43), (7,40, 17,38)]),
    'swift': ('#15735d',[
        (4,9, 16,9, 19,7, 18,5, 16,6),(8,13, 22,12, 21,15), (4,17, 15,17, 10,22, 17,21),
        (6,25, 20,24, 13,29, 8,34, 14,32, 10,38, 5,43, 4,41), (18,26, 18,31, 21,29),
        (4,29, 10,28),(4,33, 6,32), (15,32, 13,39, 16,43, 22,41),(12,41, 9,46)]),
    'cleanse': ('#a35317',[
        (4,12, 9,13, 13,6, 17,13, 22,12),(8,9, 7,6),(18,9,19,6), (7,17, 18,17),(13,14, 13,23),
        (3,25, 10,22, 17,22, 22,25), (6,25, 10,28, 17,28, 20,25),(11,25, 11,37, 13,44, 15,37, 15,25),
        (8,31, 4,35, 6,38, 3,43), (18,31, 21,35, 19,39, 22,44)]),
    'guard': ('#234984',[
        (13,5, 17,9, 21,10, 20,18, 13,23, 6,18, 5,10, 9,9, 13,5), (13,9, 13,19),(9,13, 17,13),
        (10,16, 16,16),(5,26, 9,24, 13,27, 17,24, 21,26),(7,29, 7,36, 13,42, 19,36, 19,29, 7,29),
        (13,27, 13,46), (10,33, 16,33),(5,37, 3,41, 7,43), (21,37, 23,41, 19,43)]),
    'thunder': ('#642859',[
        (6,7, 20,7), (13,6, 13,14),(4,14, 5,10, 21,10, 21,14),(7,14, 10,14),(16,14,19,14),
        (6,17, 19,17, 19,25, 7,25, 6,17), (13,17, 13,25), (7,21, 19,21),
        (14,25, 7,35, 13,34, 9,45, 20,31, 14,31, 17,26),(4,28, 6,30),(20,37, 22,40),(3,39, 6,38)])}


def charm(name, torn=False):
    im = Image.new('RGBA',(26,60));p = ImageDraw.Draw(im)
    p.polygon([(3,0),(22,0),(25,3),(25,57),(22,59),(2,59),(0,57),(0,3)],'#743322')
    p.rounded_rectangle((1,1,24,58),2,'#cc7e21');p.rounded_rectangle((2,1,23,57),2,'#f6b533')
    p.rectangle((3,2,22,56),'#ffda61');p.line((2,6,2,53),'#ffe686');p.line((4,2,21,2),'#fff1a5')
    r = Random(951)
    for i in range(92):
        x,y = r.randrange(3,22),r.randrange(3,56)
        p.line((x,y,x+r.randrange(3),y),r.choice(['#f6c854','#ffe97a','#edb643']))
    if name == 'paper':
        return grain(im,41,3)
    band,strokes = SIGNS[name]
    # Faded border and four folded corners. Keep the centre open for the brush.
    for x,s in [(2,1),(23,-1)]:
        for y,t in [(3,1),(56,-1)]:
            p.line((x,y+4*t,x,y,x+4*s,y),'#bc7024');p.point((x+s,y+t),band)
        for y in [17,25,30]:p.point((x,y),RED)
    if name=='sealing':
        p.ellipse((6,4,19,16),outline=INK,width=2);p.arc((6,4,19,16),185,295,RED)
    if name=='revelation':
        p.ellipse((10,9,16,15),band);p.ellipse((12,10,14,14),'#361b1a');p.point((13,10),'#fffbd0')
    for i,line in enumerate(strokes):
        p.line(line,INK,2 if len(line)>4 or i%3!=1 else 1,joint='curve')
        if len(line)>=8:
            p.line(line[:4],RED);p.point((line[-2]-1,line[-1]+1),RED)
    # A carved square stamp with negative-space strokes and a small colour tab.
    p.rectangle((8,47,17,56),band);p.rectangle((9,48,16,55),'#ffd35a');p.rectangle((10,49,15,54),band)
    variant = list(SIGNS).index(name)
    p.line((12,49,12,54),'#ffdf72')
    for x,y in [(10,50+variant%3),(13,50+(variant//3)%3)]:p.line((x,y,x+2,y),'#ffdf72')
    if variant%2:p.line((14,49,14,51),'#ffdf72')
    for x in (3,19):
        p.rectangle((x,51,x+3,55),band);p.line((x,52,x+3,52),'#f6be4b')
    if torn:
        p.polygon([(0,40),(5,45),(8,41),(12,48),(15,44),(20,46),(25,38),(25,60),(0,60)],(0,0,0,0))
        p.polygon([(0,12),(5,16),(0,15)],(0,0,0,0))
        p.line((0,39,5,44,8,40,12,47,15,43,20,45,25,37),'#80321c',2)
    return grain(im,20,5)


def icon(name):
    im = Image.new('RGBA',(64,64))
    im.alpha_composite(charm(name),(19,2))
    return im


def desk():
    im = surface('#73301f','wood',64);d = ImageDraw.Draw(im)
    for pad,c in [(0,'#441e22'),(2,'#cb8441'),(3,'#eca958'),(5,'#4c1e1e')]:
        d.rectangle((pad,pad,63-pad,63-pad),outline=c)
    d.rectangle((10,7,34,57),'#481b18')
    im.paste(charm('sealing').resize((23,49),Image.Resampling.NEAREST),(11,7))
    for pad,c in [(0,'#2b171c'),(1,'#867063'),(2,'#373136'),(4,'#1c1d26')]:
        d.rounded_rectangle((38+pad,8+pad,54-pad,25-pad),3,c)
    d.arc((41,12,51,21),175,295,'#828187');d.line((43,17,46,16),'#4c4649')
    for x in (42,50):
        d.line((x,30,x,51),'#2d191a',4);d.line((x-1,31,x-1,46),'#e2a253',2)
        d.line((x-1,44,x+1,44),'#f4cb79',2);d.polygon([(x-2,48),(x+2,48),(x,55)],'#edcd94')
        d.line((x,52,x,55),INK if x==42 else '#241621',2)
    return im
