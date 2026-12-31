"""Lacquered bamboo feet, wound sandalwood and a grey, glowing ember."""
from random import Random
from PIL import Image, ImageDraw
from craft import B, block, box, grain, save, surface, tint

MATERIAL = {k:B+v for k,v in [('foot','incense_red'),('powder','incense_powder'),('thread','incense_thread'),
    ('burn','incense_char'),('ash','incense_tip'),('fire','incense_ember'),('cord','incense_cord')]}


def sticks(x,z,base,shoulder,end,r=.31):
    def ring(lo,hi,w,key):return box(x-w,lo,z-w,x+w,hi,z+w,key)
    return [ring(base,shoulder,.76*r,'foot'),ring(shoulder,shoulder+.38,1.09*r,'thread'),
            ring(shoulder+.38,end-.36,r,'powder'),ring(end-.36,end,r,'powder')]


def ember(x,z,y,r=.31):
    def ring(lo,hi,w,key):return box(x-w,y+lo,z-w,x+w,y+hi,z+w,key)
    hot = ring(-.27,.29,r+.06,'fire')
    hot['neoforge_data'] = dict(block_light=15, ambient_occlusion=False)
    return [ring(-.53,-.27,r+.014,'burn'),hot,ring(.29,.62,r+.025,'ash'),
            box(x-r*.5,y+.62,z-r*.8,x+r*.89,y+.81,z+r*.33,'ash')]


def offering(name,x,z):
    block(name,sticks(x,z,8,11.9,19),MATERIAL,'powder')
    block(name+'_fire',ember(x,z,19),MATERIAL,'fire')


def icon(lit):
    im = Image.new('RGBA',(64,64));p = ImageDraw.Draw(im)
    for x,top in ([(15,10)] if lit else [(8,8),(18,5),(28,10)]):
        def line(lo,hi,dx,c,width=1):
            p.line((x+dx+lo//2,59-lo,x+dx+hi//2,59-hi),c,width)
        length = 59-top
        line(0,length,0,'#411e22',7);line(1,15,0,'#ae2026',4);line(2,15,-1,'#ff6950',2)
        line(15,length-1,0,'#af5c33',5);line(15,length-2,-1,'#efa953',3);line(16,length-2,-2,'#ffda88')
        for y in (14,17):line(y,y+1,0,'#ffce65',6)
        if lit:
            line(length-5,length,0,'#401a23',6);line(length-4,length-2,0,'#f24c1d',7)
            line(length-4,length-3,-1,'#fff485',4);line(length-1,length+2,0,'#b6a89b',5)
            p.line([(41,6),(44,5),(43,3),(46,1)],'#cecec3',2);p.point((35,8),'#ff982e')
    if not lit:
        p.polygon([(11,41),(14,35),(39,40),(36,47)],'#62202a')
        p.line((13,39,36,44),'#d93624',3);p.line((14,37,38,42),'#ffb632')
        p.ellipse((22,38,28,44),'#a62920','#ffcd5a');p.rectangle((24,40,26,42),'#fdd27e')
    save('lit_incense' if lit else 'incense',im,'item')


def incense():
    for k,c in zip(MATERIAL,['#ac2b23','#b77345','#dfa342','#49212a','#b5aa9c','#ff6524','#8c2028']):
        im = surface(c,'silk' if k=='cord' else 'metal' if k=='thread' else 'stone',16)
        p = ImageDraw.Draw(im)
        if k in ('foot','powder'):
            for x,v in [(0,-26),(1,-16),(4,30),(5,28),(6,18),(13,-12),(14,-21),(15,-32)]:
                p.line((x,0,x,15),tint(c,v))
        if k=='fire':
            for y,s in enumerate(['#ee3020','#fe6419','#ffbe25','#fff897','#ffb928','#ee461c','#ae2319']):
                p.line((0,2*y+1,15,2*y+1),s,2)
        save(MATERIAL[k].split('/')[-1],im)
    for lit in (False,True):
        parts = []
        for x,z,y in [(6.9,8.4,9.1),(8,7.3,9.65),(9.1,8.4,9.35)]:
            parts += sticks(x,z,0,2.65,y,.35)
            if lit:parts += ember(x,z,y,.35)
        for lo,hi,t in [(1.3,1.9,'cord'),(1.48,1.62,'thread')]:
            w = .04 if t=='thread' else 0
            parts.append(box(6.5-w,lo,6.9-w,9.5+w,hi,8.8+w,t))
        parts.append(box(7.62,1.17,6.56,8.38,2.05,6.9,'cord'))
        block('incense_lit' if lit else 'incense',parts,MATERIAL,'powder')
        icon(lit)
    im = Image.new('RGBA',(48,48));d = ImageDraw.Draw(im);rng=Random(386)
    d.polygon([(2,33),(10,27),(16,24),(19,19),(26,14),(35,24),(42,28),(46,35),(31,40),(8,38)],'#4c4141')
    for y in range(35,15,-1):
        for x in range(24-(y-15),26+(y-15)):
            c = '#e1d8c9' if x+y*.4 < 34 else '#afa295' if x<31 else '#827674'
            d.point((x,y+rng.randint(-1,1)),tint(c,rng.randint(-15,15)))
    for x,y in [(2,39),(31,42),(13,26),(28,21),(22,30),(7,33),(39,39)]:
        d.line((x,y,x+3,y-1),'#504041',2);d.point((x+1,y-1),'#ee9a53')
    save('incense_ash',im,'item')
