"""Qing zombie. Separate head, braid, sleeves, cuffs, claws and robe hem."""
from PIL import Image, ImageDraw
from random import Random


def generate_qing(A, T, write):
    rng = Random(927)
    atlas = Image.new('RGB',(128,64))
    # The cube faces share 16-pixel fabric swatches. Only the front of the head uses face art.
    def uv(i): return [16*(i%8),16*(i//8)]
    def tile(i, color):
        surface=Image.new('RGB',(16,16),color)
        d=ImageDraw.Draw(surface)
        if i==1:
            d.rectangle((0,0,15,2),'#53636b')
            for x in (1,10):
                d.rectangle((x,6,x+4,9),'#5f5157');d.rectangle((x,6,x+4,8),'#261e26')
                d.rectangle((x+2,7,x+3,8),'#a64230');d.point((x+2,7),'#ffc580')
                d.line((x,5,x+4,5),'#464249')
                d.line((x+1,10,x+1,11),'#5c696e')
            d.line((5,13,10,13),'#363035');d.point((5,14),'#eee2c8');d.point((10,14),'#eee2c8')
            d.rectangle((7,9,8,11),'#637077')
        if i in (2,3):
            for x in range(1,16,4): d.line((x,0,x,15),'#1c3849')
            d.line((0,15,15,15),'#0f1b26');d.line((0,14,15,14),'#415360')
        if i==4:
            d.rectangle((0,0,15,15),outline='#d19e59');d.rectangle((1,1,14,14),outline='#72593a')
            d.line([(2,12),(6,9),(9,11),(13,8)],'#c79a53');d.line((4,13,12,13),'#85714f')
            d.polygon([(3,5),(7,7),(9,6),(10,8),(6,9),(4,8)],'#dcba76')
            d.line([(9,7),(10,4),(12,4),(13,5)],'#ffdf92');d.point((11,4),'#47281e')
            d.line((3,3,6,3),'#8b6e42');d.line((2,4,4,4),'#a48e57');d.point((7,10),'#f0ad4d')
        if i==5: d.line((0,14,15,14),'#685336');d.line((0,1,15,1),'#42383a')
        if i==6:
            for x in range(1,16,3):d.line((x,0,x,15),'#a8231d')
        if i in (8,9):
            d.line((2,1,13,1),'#ae3018'); d.line((8,0,8,14),'#a53218')
            d.line([(2,5),(5,3),(8,5),(11,3),(13,5)],'#c12b1b');d.line((2,7,13,7),'#ba2416')
            d.line([(8,8),(3,11),(13,11),(8,8)],'#be2c18');d.line((5,14,10,14),'#b52816')
        if i==10: d.line((0,13,15,13),'#a58d72')
        if i==11: d.rectangle((0,12,15,15),'#baa786')
        for x in range(16):
            for y in range(16):
                k=rng.randint(-6,6)
                surface.putpixel((x,y),tuple(c+k for c in surface.getpixel((x,y))))
        atlas.paste(surface,uv(i))
    for i,c in enumerate(['#839495','#95a6a4','#153042','#162938','#203344','#17171d','#c63323','#302a2b',
                          '#ffc942','#bc974d','#dfd3bb','#15151f','#bea15c','#444650','#0c1018']): tile(i,c)
    atlas.save(T/'entity/qing_zombie.png')
    def cube(x,y,z,w,h,l,tex,**faces):
        return dict(origin=[x,y,z],size=[w,h,l],uv={f:dict(uv=uv(faces.get(f,tex)),uv_size=[16,16])
                    for f in ['east','west','up','down','south','north']})
    for bound,name in [(False,'qing_zombie'),(True,'qing_bound')]:
        body=[cube(-4,14,-2.5,8,9,5,2),cube(-4.2,14,-2.7,8.4,1.3,5.4,5),cube(1.8,13.4,-3,1,1.9,.5,5),
              cube(-2.8,16,-2.61,5.6,5.6,.18,4),cube(-2.8,16,2.43,5.6,5.6,.18,4),cube(-2,23,-2,4,1,4,5)]
        legs=[cube(-4,5,-2.5,8,9,5,2),cube(-4.4,3.6,-2.8,8.8,2,5.6,3),cube(-.12,4,-2.87,.24,10,.4,5)]
        head=[cube(-3.3,23.6,-3.3,6.6,6,6.6,0,north=1),cube(-3.7,28.7,-3.7,7.4,1.1,7.4,5),
              cube(-4.2,29.7,-4.2,8.4,1,8.4,5),cube(-3.4,30.7,-3.4,6.8,.9,6.8,6),
              cube(-2.6,31.6,-2.6,5.2,.7,5.2,6),cube(-.5,32.3,-.5,1,.45,1,12),cube(-.68,32.75,-.68,1.36,1.2,1.36,6),
              cube(-.9,22.8 if bound else 26.7,-4.36,1.8,7.3 if bound else 3.4,.14,8 if bound else 9)]
        for i in range(12):
            head.append(cube(-.6+(i%2)*.17,26.6-i*1.24,3.27,1.05,1.34,1.1,5 if i%2 else 7))
        bones=[dict(name='root',pivot=[0,0,0],cubes=legs),dict(name='body',parent='root',pivot=[0,14,0],cubes=body),
               dict(name='head',parent='body',pivot=[0,23.6,0],cubes=head)]
        for side,sign in [('left',-1),('right',1)]:
            x=sign*5.7
            sleeve=[cube(x-1.85,18.4,-7.4,3.7,4.55,9.7,2),cube(x-1.9,18.5,-9.4,3.8,4.5,2,10),
                    cube(x-1.45,19.6,-11.5,2.9,2.6,2.1,0)]
            for a in range(4):
                sleeve.append(cube(x-1.35+a*.75,19.15,-12.8,.42,1.9,1.34,13))
                sleeve.append(cube(x-1.33+a*.75,18.6,-13.15,.35,1.2,.5,14))
            legs.extend([cube(sign*2-1.3,1,-2,2.6,3,4,5),cube(sign*2-1.38,0,-2.9,2.76,1.6,5,11)])
            bones.append(dict(name=side,parent='body',pivot=[x,21,0],cubes=sleeve))
        desc=dict(identifier='geometry.'+name,texture_width=128,texture_height=64,
                  visible_bounds_width=3,visible_bounds_height=3,visible_bounds_offset=[0,1,0])
        write(A/'geo'/(name+'.geo.json'),{'format_version':'1.12.0','minecraft:geometry':[dict(description=desc,bones=bones)]})
    def anim(duration,body,head,arms,loop=True):
        def turn(values):return {'rotation':{str(round(k*duration/2,3)):[v,0,0] for k,v in enumerate(values)}}
        return dict(loop=loop,animation_length=duration,bones=dict(body=turn(body),head=turn(head),left=turn(arms),right=turn(arms)))
    write(A/'animations/qing_zombie.animation.json',dict(format_version='1.8.0',animations={
        'idle':anim(2.6,[-2,2,-2],[2,-3,2],[1,-3,1]),'hop':anim(.45,[1,7,1],[0,-5,0],[3,-9,3]),
        'strike':anim(.30,[0,19,0],[0,-9,0],[-5,12,-5],False),'bound':anim(2,[2,2,2],[17,17,17],[-9,-9,-9])}))
    coin=Image.new('RGBA',(16,16));d=ImageDraw.Draw(coin)
    d.ellipse((1,1,14,14),'#c88c3b','#613920');d.ellipse((2,2,13,13),outline='#ffda7c');d.rectangle((5,5,10,10),'#ffd16a','#6c3c23')
    d.rectangle((6,6,9,9),(0,0,0,0));d.line((3,6,3,9),'#825032');d.line((12,6,12,9),'#825032')
    d.line((6,3,9,3),'#92532b');d.line((6,12,9,12),'#905028');coin.save(T/'item/copper_coin.png')
