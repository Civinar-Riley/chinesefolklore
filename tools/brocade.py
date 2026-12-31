"""Carved hardwoods, plum blossom inlay and embroidered silk for the ritual furniture."""
from math import sin,cos,pi
from random import Random
from PIL import Image, ImageDraw, ImageOps
from craft import B, grain, save, surface, tint

# Main cloth, deepest fold, gold thread, highlight, lining, flower.
SILKS = {
    'red':('#9f2035','#4e1522','#dd9a41','#ffdb87','#5f2931','#ffcfac'),
    'blue':('#25476a','#11243c','#ae9462','#ffe3a6','#123944','#b4e2da'),
    'plain':('#ded0ab','#80654b','#96643e','#fff3ce','#88684c','#ae4141')}
WOODS = {'peach':('#a75237','#642923','#dc8756'), 'dark_oak':('#523024','#291717','#97633b')}
GOLD = '#e9ae55'
LIGHT = '#ffe09a'


def blossom(d,x,y,r,c,centre):
    for a in range(5):
        u=x+round(r*cos((a*2-.5)*pi/5));v=y+round(r*sin((a*2-.5)*pi/5))
        k=r//2
        d.ellipse((u-k,v-k,u+k,v+k),c)
    d.rectangle((x-1,y-1,x+1,y+1),centre)


def plum(d,x,y,s,twig,petal,gilt):
    for points,w in [([(0,0),(9,-7),(12,-16),(18,-18),(20,-26),(27,-32)],3),
                     ([(6,-6),(17,-9),(24,-8),(28,-11)],2), ([(12,-15),(9,-22),(10,-26)],2),
                     ([(19,-20),(25,-21),(28,-24)],1), ([(17,-10),(21,-15)],1)]:
        d.line([(x+s*a,y+b) for a,b in points],twig,w)
    for a,b,r in [(10,-24,3),(17,-16,2),(24,-8,3),(25,-23,2),(27,-31,3),(6,-8,2),(22,-15,1)]:
        blossom(d,x+s*a,y+b,r,petal,gilt)


def cloud(d,x,y,s,c,w=2):
    pts=[(0,0),(8,0),(11,-2),(15,-2),(17,-4),(16,-7),(13,-8),(11,-6),(13,-5),
         (10,-5),(9,-9),(5,-9),(3,-7),(4,-4),(7,-4),(6,-6)]
    d.line([(x+s*a,y+b) for a,b in pts],c,w)


def frame(d,w,h,edge,thread,inset=1):
    d.rectangle((inset,inset,w-1-inset,h-1-inset),outline=edge,width=2)
    d.rectangle((inset+1,inset+1,w-2-inset,h-2-inset),outline=thread)
    for x,s in [(inset+2,1),(w-inset-3,-1)]:
        for y,t in [(inset+2,1),(h-inset-3,-1)]:
            d.line([(x,y+7*t),(x+4*s,y+7*t),(x+4*s,y+4*t),(x+7*s,y+4*t),(x+7*s,y)],thread)
            d.rectangle((min(x,x+2*s),min(y,y+2*t),max(x,x+2*s),max(y,y+2*t)),thread)


def rosette(d,x,y,r,shadow,thread,high):
    for k,c in [(r,shadow),(r-1,thread),(r-3,shadow)]:d.ellipse((x-k,y-k,x+k,y+k),outline=c,width=2)
    for i in range(8):
        a=pi*i/4
        def pt(f,t):return x+round(r*f*cos(a+t)),y+round(r*f*sin(a+t))
        d.polygon([pt(.13,0),pt(.49,-.27),pt(.73,0),pt(.49,.27)],thread)
        d.line([pt(.25,0),pt(.55,0)],high,2)
    d.ellipse((x-3,y-3,x+3,y+3),high,shadow);d.point((x,y),shadow)


def timber(wood):
    base,dark,edge = WOODS[wood]
    board=surface(base,'wood',32)
    post=board.transpose(Image.Transpose.ROTATE_90);d=ImageDraw.Draw(post)
    for x,c in [(0,dark),(2,edge),(4,tint(base,22)),(26,tint(base,-16)),(30,dark)]:
        d.line((x,0,x,31),c,2)
    save(wood+'_joinery',post);save(wood+'_rail',post.transpose(Image.Transpose.ROTATE_90))
    panel=surface(dark,'wood',64);d=ImageDraw.Draw(panel)
    frame(d,64,64,edge,GOLD,2);rosette(d,32,32,21,base,GOLD,LIGHT)
    for x,s in [(8,1),(55,-1)]:
        d.line([(x,36),(x+2*s,31),(x,26)],GOLD,2)
    save(wood+'_flower_panel',grain(panel,47,3))
    apron=surface(dark,'wood',64).resize((96,24),Image.Resampling.NEAREST);d=ImageDraw.Draw(apron)
    for y,c in [(0,edge),(2,base),(20,base),(22,edge)]:d.line((0,y,95,y),c,2)
    for x,s in [(3,1),(92,-1)]:
        cloud(d,x,16,s,edge);cloud(d,x+17*s,16,s,GOLD)
    rosette(d,48,12,10,base,GOLD,LIGHT);save(wood+'_apron',apron)


def altar_silk():
    save('fitting_gold',surface('#c08742','metal'))
    save('fitting_dark',surface('#683128','wood'))
    save('fitting_cord',surface('#a52422','silk'))
    runner=surface('#971d28','silk',64);d=ImageDraw.Draw(runner)
    for y,c in [(0,'#59141b'),(2,GOLD),(4,'#752326'),(59,'#752326'),(61,GOLD),(63,'#59141b')]:d.line((0,y,63,y),c)
    for x in (9,31,53):
        rosette(d,x,32,9,'#76201a','#c64a26','#d27435')
    save('altar_runner',runner)
    for centre in (True,False):
        im = surface('#a81b26' if centre else '#8e1824','silk',64).resize((96,56),Image.Resampling.NEAREST)
        d = ImageDraw.Draw(im);frame(d,96,56,'#591524',GOLD)
        for x,s in [(9,1),(86,-1)]:
            cloud(d,x,24,s,GOLD);cloud(d,x+3*s,39,s,'#ca6d32');d.line((x,28,x+12*s,28),LIGHT)
            if not centre:plum(d,x,47,s,'#551820','#ffc275',GOLD)
        if centre:
            rosette(d,48,28,21,'#6e1621',GOLD,LIGHT)
            for x in (22,74):blossom(d,x,30,2,LIGHT,'#7d1d19')
        else:
            # Two mirrored clouds frame an upright lotus on the side leaves.
            for x,s in [(48,1),(48,-1)]:
                for i in range(3):
                    a=x+(10-i*3)*s
                    d.polygon([(48,37),(a,30-i*3),(a+4*s,26-i*3),(a+5*s,32-i*2)],tint(GOLD,12*i))
                d.line((48,40,48+s*13,39),GOLD,2)
            d.polygon([(44,25),(48,13),(52,25),(48,33)],LIGHT)
        save('altar_'+('medallion' if centre else 'lotus'),grain(im,312,3))


def fabrics():
    pillow=surface('#eddec4','silk',32).resize((64,32),Image.Resampling.NEAREST)
    d=ImageDraw.Draw(pillow);frame(d,64,32,'#b27859','#e9b66c');blossom(d,32,16,4,'#c98468','#97473a')
    save('canopy_pillow',pillow)
    for name,(base,dark,gilt,light,lining,petal) in SILKS.items():
        im=surface(base,'silk',64).resize((48,96),Image.Resampling.NEAREST);d=ImageDraw.Draw(im)
        for x in (0,3,43,46):d.line((x,0,x,95),dark if x in (0,46) else gilt,2)
        for y,c in [(0,dark),(2,gilt),(87,gilt),(89,dark),(92,gilt),(94,lining)]:d.line((0,y,47,y),c,2)
        plum(d,6,85,1,lining,petal,light)
        for y in (14,34):
            for x in (13,33):blossom(d,x,y,2,gilt,light)
        save('canopy_'+name,grain(im,603,3))
        im=surface(base,'silk',64).resize((96,32),Image.Resampling.NEAREST);d=ImageDraw.Draw(im)
        for y,c in [(0,dark),(3,gilt),(26,gilt),(28,lining),(30,light)]:d.line((0,y,95,y),c,2)
        for x,s in [(4,1),(91,-1)]:cloud(d,x,20,s,gilt);cloud(d,x+s*15,18,s,light)
        rosette(d,48,15,11,dark,gilt,light);save('canopy_'+name+'_valance',im)
        im=surface(base,'silk',96);d=ImageDraw.Draw(im);frame(d,96,96,dark,gilt,2)
        for x,s in [(8,1),(87,-1)]:
            plum(d,x,87,s,lining,petal,gilt);cloud(d,x,24,s,gilt)
        rosette(d,48,45,23,dark,gilt,light)
        save('canopy_'+name+'_quilt',grain(im,20,3))
        save('canopy_'+name+'_lining',surface(lining,'silk',32))


def furniture_textures(wood):
    return dict(wood=B+wood+'_joinery',rail=B+wood+'_rail',carving=B+wood+'_apron',panel=B+wood+'_flower_panel',
                gold=B+'fitting_gold',dark=B+'fitting_dark',cord=B+'fitting_cord')
