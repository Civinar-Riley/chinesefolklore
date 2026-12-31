"""Original woodblock-style pair for the 0.72 x 1.65 block door panels."""
from math import sin, cos, pi
from PIL import Image, ImageDraw, ImageOps
from craft import grain

INK='#261c25'; BLACK='#16202b'; ASH='#49505b'; TEAL='#136061'; JADE='#42a383'
RED='#bd3021'; HOT='#fa5730'; WINE='#771e2c'; YELLOW='#fac25b'; OCHRE='#bf6527'
GOLD='#e39733'; PALE='#ffdf83'; WHITE='#fff0bd'; BLUE='#30457a'; SKY='#628ab0'


def frame(p, dark):
    for y in range(0,288,14):
        for x in range(0,128,14):
            p.line((x,y+7,x+7,y,x+14,y+7,x+7,y+14,x,y+7),'#ac2d2a',2)
            p.rectangle((x+6,y+6,x+8,y+8),'#c13e2c')
    for i,c,w in [(0,INK,2),(2,GOLD,3),(3,PALE,1),(5,WINE,2),(7,YELLOW,1)]:
        p.rectangle((i,i,127-i,287-i),outline=c,width=w)
    for x,s in [(8,1),(119,-1)]:
        for y,t in [(8,1),(279,-1)]:
            p.line([(x+s*a,y+t*b) for a,b in [(0,28),(10,28),(10,20),(4,20),(4,24),
                    (7,24),(7,23),(7,24),(4,24),(4,14),(14,14),(14,4),(24,4),(24,7),
                    (20,7),(20,11),(28,11),(28,0)]],YELLOW,2)
            p.polygon([(x+s*a,y+t*b) for a,b in [(4,8),(8,4),(11,8),(8,11)]],PALE)
    for r,c in [(53,WINE),(51,PALE),(49,INK),(47,TEAL if not dark else BLUE),(43,PALE),(41,OCHRE),(40,YELLOW)]:
        p.ellipse((64-r,78-r,64+r,78+r),c)
    for j in range(36):
        a=j*pi/18
        p.line([(64+r*sin(a),78-r*cos(a)) for r in (44,47)],GOLD,2)
    for x,y,s in [(9,163,1),(117,192,-1),(12,242,1),(118,243,-1),(76,268,-1),(51,267,1)]:
        for c,w in [(OCHRE,5),(PALE,2)]:
            p.line([(x+s*u,y+v) for u,v in [(0,0),(8,0),(12,-5),(17,-6),(20,-10),(25,-9),
                      (28,-5),(27,-1),(23,0),(22,-4)]],c,w,joint='curve')
            p.line((x+4*s,y+5,x+25*s,y+4,x+36*s,y+1),c,w)


def painting(dark=False):
    im=Image.new('RGB',(128,288),'#991b29');p=ImageDraw.Draw(im)
    frame(p,dark)
    robe,bright,trim=(TEAL,JADE,BLUE) if dark else (BLUE,SKY,TEAL)
    skin,rose,lit=('#97503b','#6d332e','#cb7750') if dark else ('#f5b376','#cc623a','#ffdc91')

    def poly(c,points,edge=INK,w=2):
        p.polygon(points,c,outline=edge,width=w)

    def jewel(x,y,r,c=RED):
        for d,k in [(r,INK),(r-1,PALE),(r-3,c)]:
            p.ellipse((x-d,y-d,x+d,y+d),k)
        p.rectangle((x-1,y-2,x,y-1),WHITE)

    def scales(x,y,cols,rows,dx):
        for j in range(rows):
            for i in range(cols):
                a=x+i*8+dx*j;b=y+5*j
                p.polygon([(a,b),(a+8,b),(a+7,b+5),(a+4,b+7),(a+1,b+5)],GOLD,INK)
                p.line((a+2,b+3,a+4,b+5,a+6,b+3),PALE)

    # Layered skirt and turned-up shoes. A wider second stance distinguishes the pair.
    for x,y,s in [(42,257,-1),(88+4*dark,253,1)]:
        poly(BLACK,[(x-10,y-38),(x+10,y-38),(x+9*s,y-12),(x+20*s,y-8),
                    (x+23*s,y-11),(x+24*s,y-3),(x+18*s,y+4),(x-11*s,y+4),(x-8*s,y-12)])
        p.line((x-9*s,y,x+15*s,y,x+21*s,y-3),WHITE,3)
        p.line((x-6*s,y-24,x+2*s,y-9,x+12*s,y-6),ASH,3)
        p.line((x-6,y-23,x+9,y-24),GOLD,4)
    poly(WINE,[(34,138),(95,138),(118,229),(95,223),(69,239),(36,229),(10,234)])
    poly(robe,[(38,146),(85,146),(98,180),(114,214),(79,228),(56,226),(16,212),(31,177)])
    for x,s in [(40,-1),(89,1)]:
        poly(GOLD,[(x,153),(x+17*s,178),(x+24*s,211),(x-4*s,222),(x-13*s,213)],INK)
        scales(x-11 if s<0 else x-4,171,3,8,s)
        p.line((x+s*16,174,x+s*22,209,x-s*3,218),PALE,3)
        p.line((x+s*2,161,x+s*11,191,x+s*9,214),RED,4)
    poly(RED,[(47,158),(79,158),(86,210),(71,233),(54,231),(39,211)])
    poly(trim,[(50,164),(77,164),(81,209),(68,226),(56,223),(44,207)],YELLOW,3)
    for y in (180,192,204):
        p.line((49,y+3,55,y+3,61,y-3,65,y-3,72,y+4,77,y+4),YELLOW,2)
        p.rectangle((61,y+2,65,y+6),PALE)
    # A flared sash flows back behind the bent elbow.
    poly(HOT,[(49,120),(20,148),(11,166),(15,196),(19,185),(24,196),(26,168),(57,147)])
    p.line((43,136,20,159,16,178),PALE,2)
    poly(robe,[(44,87),(83,87),(104,99),(112,127),(96,143),(91,162),(38,164),(30,139),(13,130),(21,102)])
    poly(GOLD,[(35,110),(92,108),(93,139),(82,155),(39,155),(32,133)])
    scales(36,114,7,7,0)
    p.line((34,112,48,129,62,135,77,129,91,111),INK,7)
    p.line((34,112,48,129,62,135,77,129,91,111),PALE,3)
    for x,s in [(35,-1),(91,1)]:
        # Beast-head pauldrons with brows, an open jaw and a hinged arm guard.
        poly(bright,[(x-15,104),(x+13,105),(x+13,136),(x+4,144),(x-12,140)])
        for y in (121,129,137):p.line((x-11,y-4,x,y,x+12,y-3),INK,3)
        poly(GOLD,[(x-15,116),(x-17,104),(x-10,94),(x,97),(x+10,94),(x+17,104),
                   (x+15,116),(x+6,123),(x-6,123)])
        p.line((x-13,108,x-9,101,x,104,x+9,101,x+13,108),PALE,3)
        for i in (-1,1):
            p.ellipse((x+i*7-3,105,x+i*7+3,111),INK);p.point((x+i*7,107),WHITE)
        p.line((x-9,115,x,112,x+9,115),WINE,3)
        p.line((x-5,119,x+5,119),WHITE,2)
        jewel(x,99,5,trim)
    # Lobed belt buckle, shoulder knots and the breastplate mirror.
    poly(WINE,[(34,144),(92,148),(95,162),(78,167),(35,161)])
    for i in range(6):
        x=37+i*9;y=148+i
        p.rectangle((x,y,x+8,y+9),GOLD,INK);p.rectangle((x+2,y+2,x+5,y+6),PALE)
    jewel(62,155,12,trim);jewel(63,132,12,RED)
    p.polygon([(63,124),(66,130),(71,132),(65,135),(63,140),(61,135),(55,132),(61,130)],PALE)

    # Neck flaps, cheek guards and a plumed winged helmet.
    for s in (-1,1):
        def side(coords):return [(64+s*x,y) for x,y in coords]
        poly(robe,side([(14,62),(33,57),(33,76),(42,87),(37,95),(23,100),(17,87)]))
        for i in range(3):
            p.line(side([(24,72+i*7),(30,78+i*7),(36,75+i*7)]),GOLD,3)
        poly(GOLD,side([(19,58),(31,46),(47,41),(44,56),(35,67),(20,65)]))
        p.line(side([(24,58),(40,49),(36,55),(28,60)]),PALE,3)
        jewel(64+s*29,61,7,trim)
    poly(HOT,[(62,42),(54,32),(43,29),(35,31),(30,36),(31,23),(44,15),(58,15),
              (71,22),(74,32),(68,41)])
    p.line((36,26,47,20,58,22,66,30),PALE,3);p.line((47,25,56,26,64,34),WINE,2)
    poly(robe,[(36,60),(40,44),(53,36),(68,33),(85,40),(91,56),(85,66),(44,67)])
    for x in (44,52,64,76,84):p.line((x,55,64+(x-64)//2,38),YELLOW,3)
    jewel(63,35,7,RED)
    poly(GOLD,[(37,55),(52,52),(63,46),(74,51),(91,54),(92,64),(67,60),(37,66)])
    p.line((41,58,55,55,64,51,75,54,88,57),PALE,2)
    jewel(66,54,8,RED)
    # Faces turn towards the seam, with raised outer brows and a hooked moustache.
    poly(skin,[(40,65),(54,61),(68,60),(87,64),(89,76),(83,93),(74,100),(54,96),(43,87)])
    poly(rose,[(42,70),(48,76),(49,84),(62,92),(78,94),(68,99),(49,93),(42,82)],None)
    for x,s in [(56,-1),(79,1)]:
        p.ellipse((x-6,70,x+6,77),WHITE,INK)
        p.ellipse((x-1,70,x+4,77),INK);p.point((x+1,72),WHITE)
        p.line((x-7*s,71,x+1*s,67,x+8*s,65,x+10*s,62),BLACK,4)
        p.line((x-4*s,78,x+4*s,78,x+7*s,75),rose,2)
    p.line((68,70,66,79,71,82,76,81,73,78),rose,3)
    p.line((69,72,70,78,73,80),lit,2)
    p.ellipse((60,85,80,94),WINE,INK);p.line((65,89,75,89),WHITE,2)
    end=128 if dark else 112
    poly(BLACK,[(41,75),(49,85),(59,91),(71,94),(82,89),(87,82),(89,94),
                (83,107),(86,end-8),(77,end-13),(71,end),(62,end-6),(56,end-2),
                (52,107),(42,100),(45,92)])
    for x in (49,55,62,69,78):
        p.line((x,95,x+3,101,x-1,end-11),ASH,2)
    p.line((47,83,51,88,62,84,69,86,76,84,87,88,91,83),BLACK,4)
    if not dark:p.line((62,94,71,96,79,93),lit,2)

    def weapon(x,y,tilt):
        # One continuous shaft passes behind the fist and into the grip.
        def at(h,w=0):return round(x+tilt*h+w),round(y-h+tilt*w)
        def bar(a,b,r,c,border=INK):
            poly(c,[at(a,-r),at(b,-r),at(b,r),at(a,r)],border,1)
        bar(-25,76,3,ASH);bar(-23,14,2,WINE)
        if dark:
            for j in range(7):
                h=17+8*j
                bar(h,h+7,5 if j<5 else 4,ASH)
                bar(h,h+3,6 if j<5 else 5,GOLD);p.line((at(h+3,-2),at(h+6,-2)),WHITE,2)
            bar(73,78,3,PALE)
        else:
            poly(YELLOW,[at(14,-5),at(68,-4),at(77),at(68,4),at(14,5)])
            p.line((at(18,-2),at(68,-2)),WHITE,2);p.line((at(18,2),at(68,2)),OCHRE,3)
        bar(9,16,8,GOLD);bar(12,14,7,PALE,None)
        jewel(*at(-24),5,RED)
        poly(skin,[at(-9,-8),at(-3,-10),at(7,-7),at(8,6),at(-6,9),at(-10,4)])
        for h in (-5,0,4):p.line((at(h,-7),at(h,2)),rose,2)
        p.line((at(-6,5),at(4,4),at(6,-2)),lit,3)
    for x,y,t in [(27,143+dark*5,-.135),(95,131-dark*5,.175)]:
        poly(bright,[(x-12,y-2),(x-7,y-12),(x+8,y-10),(x+15,y+5),(x+7,y+15),(x-7,y+11)])
        p.line((x-9,y+6,x+2,y+10,x+10,y+7),PALE,4)
        weapon(x,y,t)
    return grain(ImageOps.mirror(im) if dark else im,971+dark,5).convert('RGBA')


def icons(paintings):
    """Keep each 4:9 print upright on the square canvas used by item/generated."""
    canvas = Image.new('RGBA', (128, 128))
    width, height = (56, 126) if len(paintings) == 1 else (52, 117)
    left = (canvas.width - width - 60 * (len(paintings) - 1)) // 2
    for index, painting in enumerate(paintings):
        print_image = painting.resize((width, height), Image.Resampling.LANCZOS)
        canvas.alpha_composite(print_image, (left + 60 * index, (canvas.height - height) // 2))
    return canvas
