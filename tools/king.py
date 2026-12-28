"""Armoured corpse king, seal stages, telegraphs and encounter resources."""
import ctypes as ct
import math
import random
import shutil
import struct
import subprocess
from PIL import Image, ImageDraw
from mortuary import A, D, M, V, read, write, box

INK='#121724'; EDGE='#302938'; BRASS='#b37b3c'; LIT='#f4ca79'; DARK='#25343e'; JADE='#47766b'
OCHRE='#835332'; RED='#8b2425'; SCARLET='#c94826'; VERMILION='#fb6b2d'; CLOTH='#491b2a'


def armour():
    rng=random.Random(6623)
    atlas=Image.new('RGB',(128,64),INK)
    colors=[DARK,'#283742',JADE,'#3c514f','#607068',RED,'#835332','#192532',CLOTH,'#404f56',
            '#442437','#c18c48','#4f3034','#537065','#20232a','#9e2528','#1f272e',DARK,'#e2ac47','#384248']
    for i,c in enumerate(colors):
        im=Image.new('RGB',(16,16),c); d=ImageDraw.Draw(im)
        if i in (0,1,2,9):
            for y in range(0,16,4):
                for x in range(-2 if y%8 else 0,16,4):
                    d.rectangle((x,y,x+3,y+3),outline=INK)
                    d.line((x+1,y+1,x+2,y+1),['#54656a','#627578','#72978a','#696f70'][[0,1,2,9].index(i)])
                    d.point((x+1,y+2),BRASS if (x+y)%3==0 else '#4a625b')
            if i in (1,2,9):
                for y in [0,14]: d.line((0,y,15,y),BRASS); d.line((0,y+1,15,y+1),OCHRE)
                for x in [1,7,13]: d.point((x,14),LIT)
        if i==3:
            d.rectangle((0,0,15,15),outline=INK); d.rectangle((1,1,14,14),outline=BRASS)
            for side in [0,1]:
                def m(x): return 15-x if side else x
                for x,y in [(2,4),(3,4),(4,5),(5,5),(6,6),(6,7),(5,8),(4,8),(4,7),(3,10),(4,11),(5,11),(6,10)]:
                    d.point((m(x),y),LIT);d.point((m(x),y+1),OCHRE)
            d.rectangle((7,2,8,12),BRASS); d.point((7,4),LIT)
        if i==4: # cold face, recessed vermilion eyes and split black beard
            d.rectangle((0,0,15,2),DARK)
            for x in (0,13): d.rectangle((x,3,x+2,15),'#3b484c')
            for x in (1,9):
                d.rectangle((x,5,x+5,8),'#364045'); d.rectangle((x,5,x+5,7),INK)
                d.line((x+1,6,x+4,6),'#a63129'); d.line((x+2,6,x+3,6),'#ffb849'); d.point((x+3,6),'#fff6b1')
                d.line((x+2,9,x+3,9),'#809482')
            d.line((0,3,6,5),INK,2);d.line((9,5,15,3),INK,2)
            d.rectangle((7,7,8,10),'#899485');d.point((8,10),DARK)
            d.rectangle((1,12,14,15),INK);d.line((5,11,10,11),INK)
            for x in (4,10):d.line((x,12,x,14),'#eddfbb');d.point((x+1,12),'#bfa576')
        if i in (5,8,15):
            for x in range(0,16,4): d.line((x,0,x,15),CLOTH if i!=8 else '#321b2c')
            d.line((0,14,15,14),BRASS);d.line((0,15,15,15),OCHRE)
            if i==15:
                for y in range(0,15,5):d.line((0,y+3,15,y),SCARLET,2)
        if i==6:
            d.rectangle((0,0,15,15),outline=INK); d.ellipse((0,0,15,15),'#683c29',LIT)
            d.ellipse((2,2,13,13),JADE,BRASS);d.ellipse((3,3,12,12),'#84977c',DARK)
            d.line((4,7,7,4),'#c7d4ab',2);d.line((9,11,11,9),'#a5b493')
            d.line([(10,0),(8,6),(10,6),(6,11),(7,12),(5,15)],INK,2)
            d.line([(9,7),(11,8),(15,7)],INK);d.line([(7,10),(4,9),(0,11)],INK)
        if i in (7,13,14,16):
            d.rectangle((0,0,15,15),outline=INK);d.line((0,1,15,1),'#546066');d.line((0,14,15,14),'#0a1018')
            if i==7:
                for x in [2,7,12]: d.rectangle((x,7,x+1,8),BRASS);d.point((x,7),LIT)
            if i==14:
                for x in (2,5,8,11,14):d.line((x,1,x-1,15),'#39414a')
        if i==10:
            d.rectangle((0,0,15,15),outline=OCHRE); d.polygon([(8,1),(14,8),(8,14),(1,8)],BRASS,INK)
            d.rectangle((6,5,9,10),RED);d.line((7,5,7,8),SCARLET)
        if i==11:
            d.line((0,0,15,0),LIT); d.line((0,15,15,15),OCHRE)
            d.line((0,3,15,3),OCHRE); d.line((0,11,15,11),OCHRE)
            for x in (1,7,13): d.rectangle((x,6,x+2,9),LIT)
        if i==12:
            for x in (0,4,8,12): d.line((x,0,x+3,15),INK);d.line((x+1,0,x+4,15),BRASS)
        if i==17: # iron links inset in the diagonal chest strap
            for x in [-4,4,12]:
                d.rectangle((x,3,x+6,12),INK,'#819599',2); d.rectangle((x+4,6,x+10,9),'#58616c',INK)
                d.line((x+4,6,x+8,6),'#b7b9ab')
        if i==18:
            d.rectangle((0,0,15,15),outline='#b17037'); d.line((2,2,13,2),RED,2);d.line((8,1,8,12),RED,2)
            d.line([(2,4),(10,5),(4,7),(12,9),(3,10),(10,13)],RED,2);d.line((2,13,4,13),RED)
        if i==19:
            for x in range(1,16,5): d.line((x,6,x,15),INK);d.line((x+1,7,x+1,15),'#647260')
            d.line((1,3,13,2),'#718377')
        for x in range(16):
            for y in range(16):
                v=rng.randint(-7,7)
                im.putpixel((x,y),tuple(max(0,min(255,k+v)) for k in im.getpixel((x,y))))
        atlas.paste(im,(i%8*16,i//8*16))
    atlas.save(A/'textures/block/corpse_king.png')
    return atlas


def cube(x,y,z,w,h,l,t,front=None,**extras):
    def uv(i):return dict(uv=[i%8*16,i//8*16],uv_size=[16,16])
    faces={k:uv(front if k=='north' and front!=None else t) for k in ('east','west','up','down','north','south')}
    return dict(origin=[x,y,z],size=[w,h,l],uv=faces,**extras)


def helmet():
    parts=[cube(-4.5,32,-4.6,9,8,9,13,4),cube(-2.6,29.8,-5,5.2,3.7,1.1,14),
           cube(-5,39,-5,10,3,10,1),cube(-5.6,38.75,-5.65,11.2,1,11.3,7),
           cube(-4.3,42,-4.2,8.6,1.7,8.4,2),cube(-2,38.8,-5.9,4,4.25,1.1,10),
           cube(-1.45,43.65,-1.3,2.9,1.8,2.6,11),cube(-1.25,45,-1.65,2.5,3,4,15),
           cube(-1.15,45.6,2.2,2.3,2.1,4.2,5),cube(-1,42.8,5.9,2,4,2,5)]
    for s in [-1,1]:
        parts+= [cube(s*4.55-1,32.8,-4.3,2,6.1,8.7,1,9),cube(s*5.1-1.2,37.1,-4.9,2.4,2.1,2.4,11)]
    return parts


def general():
    def bone(name,pivot,cubes,parent='body'):
        return dict(name=name,pivot=pivot,cubes=cubes,**({'parent':parent} if parent else {}))
    torso=[cube(-6.5,18.5,-3.8,13,13.25,7.6,0),cube(-6.9,18.5,-4.1,13.8,2.4,8.2,7),
           cube(-2.5,18,-4.45,5,3.1,1.1,10),cube(-5.85,30.8,-3.9,11.7,1.6,7.8,5),
           cube(-4,23,-4.55,8,7.9,1.2,6),cube(-5,7,3.8,10,24,1.3,8),cube(-3.9,9,-4.7,7.8,9.5,1,2,3)]
    bones=[bone('root',[0,0,0],[],None),bone('body',[0,18.5,0],torso,'root'),bone('head',[0,32,0],helmet())]
    chains=[]
    for side,s in [('left',-1),('right',1)]:
        arm=[cube(s*8.65-2.6,17,-2.6,5.2,13.2,5.2,8),cube(s*8.55-3.85,27,-3.8,7.7,5.4,7.6,2,3),
             cube(s*9.1-3.55,25,-3.5,7.1,2.5,7,9),cube(s*8.7-2.85,17.3,-2.9,5.7,6.5,5.8,1),
             cube(s*8.7-2.65,13.7,-3.1,5.3,4.5,5.9,19),cube(s*8.7-2.99,18.2,-3.1,5.98,1.65,6.2,17)]
        leg=[cube(s*3.28-3.15,8,-3.8,6.3,11,7.6,1),cube(s*3.2-2.4,2,-2.7,4.8,8,5.4,9),
             cube(s*3.2-2.6,0,-4.1,5.2,3.3,7.1,7)]
        bones.extend([bone(side,[s*7.9,29,0],arm),bone(side+'_leg',[s*3.2,18,0],leg,'root')])
        torso.append(cube(s*5.25-1.1,20.6 if s<0 else 14,-4.36,2.2,8.1,.36,18))
        chains.append(cube(-8,24,-5,16,2.2,.55,17,pivot=[0,25,-5],rotation=[0,0,30*s]))
    bones.append(bone('chains',[0,25,0],chains))
    for name,parts in [('corpse_king',bones),('king_fury',bones[:-1])]:
        desc=dict(identifier='geometry.'+name,texture_width=128,texture_height=64,
                  visible_bounds_width=4,visible_bounds_height=4.5,visible_bounds_offset=[0,1.6,0])
        write(A/f'geo/{name}.geo.json',{'format_version':'1.12.0','minecraft:geometry':[dict(description=desc,bones=parts)]},True)
    def anim(seconds,**channels):
        def keys(vals):return {str(round(i*seconds/(len(vals)-1),3)):v if isinstance(v,list) else [v,0,0] for i,v in enumerate(vals)}
        return dict(loop=True,animation_length=seconds,bones={k:dict(rotation=keys(v)) for k,v in channels.items()})
    poses=dict(idle=anim(2.4,body=[2,-1,2],head=[-1,4,-1],left=[-12,-17,-12],right=[-13,-19,-13]),
               walk=anim(.84,body=[[4,-6,0],[4,6,0],[4,-6,0]],left_leg=[-24,24,-24],right_leg=[24,-24,24],left=[6,-31,6],right=[-31,6,-31]),
               bound=anim(1.6,head=[24,25,24],body=[14,14,14],left=[-23,-22,-23],right=[-23,-22,-23]),
               punch=anim(.5,body=[[0,0,0],[-9,20,0],[16,-18,0]],right=[-18,-38,-104],left=[-20,-68,-9]),
               crouch=anim(1.1,body=[6,28,22],head=[-6,-25,-18],left=[-20,24,40],right=[-20,24,40]),
               leap=anim(.6,body=[28,31,28],head=[-23,-26,-23],left=[-113,-125,-113],right=[-113,-125,-113],left_leg=[-41,-47,-41],right_leg=[20,24,20]),
               quake=anim(1.6,body=[0,-14,-14,-14,38],head=[0,8,8,8,-12],left=[-25,-138,-152,-162,-42],right=[-25,-138,-152,-162,-42]),
               breath=anim(1.5,body=[0,-12,-8,13],head=[0,-18,-10,6],left=[-16,-34,-35,-44],right=[-16,-34,-35,-44]),
               call=anim(1.8,head=[-5,-26,-12],left=[[-34,0,18],[-70,0,44],[-98,0,39]],right=[[-34,0,-18],[-70,0,-44],[-98,0,-39]]))
    write(A/'animations/corpse_king.animation.json',dict(format_version='1.8.0',animations=poses))


def trophies(atlas):
    for name in ['king_armor_fragment','broken_heart_mirror']:
        im=Image.new('RGBA',(16,16)); p=ImageDraw.Draw(im)
        if name=='king_armor_fragment':
            p.polygon([(2,2),(13,1),(12,5),(15,7),(12,13),(6,15),(5,12),(1,11)],INK)
            for x,y in [(3,3),(7,2),(5,7),(9,6),(7,11)]:
                p.rectangle((x,y,x+3,y+3),JADE,INK);p.line((x,y,x+2,y),LIT);p.point((x+1,y+2),'#7e9983')
            p.line([(1,4),(2,9),(1,10),(3,12),(5,12)],BRASS);p.line([(12,6),(13,8),(12,11)],OCHRE)
        else:
            im.paste(atlas.crop((96,0,112,16)),(0,0));mask=Image.new('L',(16,16));d=ImageDraw.Draw(mask)
            d.ellipse((0,0,15,15),255);d.polygon([(10,0),(8,6),(11,6),(14,9),(15,0)],0);im.putalpha(mask)
        im.save(A/f'textures/item/{name}.png')
        write(A/f'models/item/{name}.json',dict(parent='minecraft:item/generated',textures=dict(layer0=M+'item/'+name)))
    n='corpse_king_head'; variants={}
    for wall in [False,True]:
        elements=[]
        for part in helmet():
            x,y,z=part['origin']; a,b,c=part['size']; scale=.8
            origin=[8+x*scale,(y-29.8)*scale+int(wall),8+z*scale+(1.5 if wall else 0)]
            end=[u+v*scale for u,v in zip(origin,(a,b,c))]; faces={}
            for side,uv in part['uv'].items():
                u,v=uv['uv'];faces[side]=dict(uv=[u/8,v/4,u/8+2,v/4+4],texture='#all')
            elements.append({'from':[round(v,3) for v in origin],'to':[round(v,3) for v in end],'faces':faces})
        model=n+('_wall' if wall else '')
        write(A/f'models/block/{model}.json',dict(parent='minecraft:block/block',textures=dict(all=M+'block/corpse_king',particle=M+'block/corpse_king'),elements=elements),True)
        for i,face in enumerate(['north','east','south','west']):
            variants[f'facing={face},wall={str(wall).lower()}']=dict(model=M+'block/'+model,y=i*90)
    write(A/f'blockstates/{n}.json',dict(variants=variants)); write(A/f'models/item/{n}.json',dict(parent=M+'block/'+n))
    write(D/f'loot_table/blocks/{n}.json',dict(type=V+'block',pools=[dict(rolls=1,entries=[dict(type=V+'item',name=M+n)],conditions=[dict(condition=V+'survives_explosion')])]))


def chained():
    # Three papers, then two, then one. Chain-only and unlocked share the original lid.
    parts=[]
    for side in ['head','foot']:
        path=A/f'models/block/chained_coffin_{side}.json'
        model=read(A/f'models/block/warded_coffin_{side}.json')
        write(path,model,True)
        iron=[]
        for z in [2,11]:
            for x in range(1,15,2):
                high=x%4==1
                iron.append(box([x,14,z],[x+2,15.2 if high else 14.8,z+1.2],'iron' if high else 'dark'))
        if side=='head':iron.append(box([6.5,14,10],[9.5,15.45,13],'lock'))
        write(A/f'models/block/chained_coffin_{side}_open.json',dict(textures=dict(iron=V+'block/iron_block',dark=V+'block/iron_bars',lock=M+'block/coffin_5'),elements=iron),True)
    for i,x in enumerate([8,4,12]):
        name=f'king_seal_{i}'
        write(A/f'models/block/{name}.json',dict(render_type='minecraft:cutout',textures=dict(paper=M+'block/coffin_seal1'),
            elements=[box([x-1.8,15.5,3.6],[x+1.8,15.58,13.7],'paper',True)]))
    for i,face in enumerate(['north','east','south','west']):
        for upright in (False,True):
            for side in ['foot','head']:
                common=dict(facing=face,upright=str(upright).lower(),head=str(side=='head').lower())
                def part(suffix,**extra):
                    parts.append(dict(when={**common,**extra},apply=dict(model=M+'block/'+suffix,x=270 if upright else 0,y=90*i)))
                part('chained_coffin_'+side)
                part('chained_coffin_'+side+'_open',open='false')
                part('chained_coffin_'+side+'_open',open='true',seal='1|2')
                if side=='head':
                    for n,values in enumerate(['0|1|2','1|2','1']):part('king_seal_'+str(n),open='false',seal=values)
    write(A/'blockstates/chained_coffin.json',dict(multipart=parts))


def telegraphs():
    rng=random.Random(845)
    for name in ['quake','breath','leap','call','interrupt']:
        w=256; im=Image.new('RGBA',(w,w)); d=ImageDraw.Draw(im)
        def point(a,r):return (round(128+math.sin(math.radians(a))*r),round(128-math.cos(math.radians(a))*r))
        def arc(r,a,b,col,weight=1):d.line([point(deg,r) for deg in range(a,b+1)],fill=col,width=weight)
        if name=='quake':
            arc(125,0,360,(66,21,15,236),5);arc(124,0,360,(253,165,62,252),2)
            for a in range(0,360,12):
                path=[point(a,124)];ang=a
                for r in range(118,rng.randint(28,97),-7):
                    ang+=rng.randint(-5,5);path.append(point(ang,r))
                d.line(path,(57,22,20,216),5);d.line(path,(255,107,29,252),2)
                d.line([path[1],point(a+6,100)],(241,132,48,246),2)
        elif name=='breath':
            d.polygon([(128,128)]+[point(a,126) for a in range(-45,46)],(34,97,46,100))
            for a in [-45,45]:d.line([(128,128),point(a,126)],(156,226,98,243),2)
            for r in [48,88,125]:
                arc(r,-45,45,(24,73,38,234),5);arc(r,-45,45,(143,207,85,235),2)
                for a in range(-36,40,18):d.line([point(a-3,r-9),point(a,r-2),point(a+3,r-9)],(184,234,103,238),2)
        elif name in ('leap','call'):
            color=(255,181,88,249) if name=='leap' else (107,222,203,236)
            for a in range(0,360,45):
                arc(121,a+4,a+41,color,5);arc(112,a+8,a+37,color,2)
                d.polygon([point(a-5,105),point(a,80),point(a+5,105)],color)
                if name=='call':d.line([point(a,92),point(a+135,92)],color,3)
        else:
            # Floating octagonal mirror marks interruptible windups.
            ring=[point(a+22.5,113) for a in range(0,360,45)];d.polygon(ring,'#441916',LIT,9)
            d.polygon([point(a+22.5,89) for a in range(0,360,45)],'#a3341f',BRASS,5)
            d.rectangle((117,61,139,143),'#fff3b2');d.rectangle((117,163,139,186),'#fff3b2')
        im.save(A/f'textures/entity/king_{name}.png')


def save_sound(path,samples):
    if shutil.which('ffmpeg'):
        subprocess.run(['ffmpeg','-loglevel','error','-f','s16le','-ar','32000','-ac','1','-i','-',
                        '-c:a','libvorbis','-q:a','5','-y',str(path)],input=samples,check=True)
        return
    class Info(ct.Structure):
        _fields_=[('frames',ct.c_longlong),('rate',ct.c_int),('channels',ct.c_int),('format',ct.c_int),('sections',ct.c_int),('seekable',ct.c_int)]
    lib=ct.CDLL('libsndfile.so.1');lib.sf_open.restype=ct.c_void_p
    info=Info(0,32000,1,0x200060,0,0); file=ct.c_void_p(lib.sf_open(str(path).encode(),0x20,ct.byref(info)))
    if not file:raise OSError(path)
    try:
        if lib.sf_write_short(file,bytes(samples),len(samples)//2)!=len(samples)//2:raise OSError(path)
    finally:lib.sf_close(file)


def cues():
    rng=random.Random(9282); sounds=read(A/'sounds.json')
    for name,seconds in [('king_wake',1.72),('king_charge',1.02),('king_leap',.74)]:
        sounds[name]=dict(subtitle='subtitles.chinese_folklore.'+name,sounds=[M+name]); path=A/f'sounds/{name}.ogg'
        if path.exists():continue
        low=body=phase=0.; buf=bytearray()
        for n in range(int(seconds*32000)):
            t=n/32000; u=t/seconds;noise=rng.uniform(-1,1);low+=.095*(noise-low);body+=.035*(low-body)
            envelope=min(1,24*t)*min(1,(1-u)*5)
            if name=='king_wake':
                phase+=2*math.pi*(101-44*u+8*body+4*math.sin(31*t))/32000
                wave=(.33*math.sin(phase)+.25*math.sin(phase*2.01)+.2*math.sin(phase*4.07)+body*1.7)*(.7+.23*math.sin(42*t))
            elif name=='king_charge':
                phase+=2*math.pi*(143+122*u*u)/32000
                wave=(.27*math.sin(phase)+.22*math.sin(phase*1.018)+low)*(.5+.4*u)
                for x in [.02,.33,.64]:
                    if t>x: wave+=.27*math.sin((t-x)*3910)*math.exp(-16*(t-x))
            else:wave=(low*1.24+.53*math.sin((143-48*u)*t*6.28))*math.exp(-u*3)+body*1.7*math.sin(math.pi*u)
            buf.extend(struct.pack('<h',round(23600*math.tanh(wave)*envelope)))
        save_sound(path,buf)
    write(A/'sounds.json',sounds)


def resources():
    write(D/'tags/entity_type/corpse_kings.json',dict(replace=False,values=[M+'corpse_king']))
    path=D/'tags/entity_type/supernatural.json'; data=read(path)
    if M+'corpse_king' not in data['values']:data['values'].append(M+'corpse_king')
    write(path,data)
    items={'entity.corpse_king':('尸王','Corpse King'),'block.corpse_king_head':('尸王头颅','Corpse King Trophy'),
           'item.king_armor_fragment':('尸王残甲','King’s Armor Fragment'),'item.broken_heart_mirror':('破损护心镜','Broken Heart Mirror'),
           'subtitles.king_wake':('棺中传来低吼','Corpse king awakens'),'subtitles.king_charge':('尸王蓄力，可用镜打断','Corpse king charges — use mirror'),
           'subtitles.king_leap':('尸王蓄势扑击','Corpse king prepares to leap'),
           'taoist.kingJob':('除掉尸王','Slay the King'),'taoist.king_reward':('破损护心镜 · 10 经验','Broken mirror · 10 XP'),
           'taoist.task3':('在义庄参战并击败尸王','Help defeat the king at a mortuary'),
           'advancement.king_slayer':('尸王伏诛','A General Laid to Rest'),'advancement.king_slayer_desc':('在义庄参战，首次击败尸王','Help defeat a corpse king for the first time'),
           'advancement.mirror_break':('以镜制邪','Ward of Bronze'),'advancement.mirror_break_desc':('用开光八卦镜打断尸王蓄力','Interrupt the king with a blessed bagua mirror')}
    tips={'king_busy':('此处已有挑战或仪式','A challenge is already underway.'),
          'king_peel':('潜行空手揭符 · 还剩 %s 张','Sneak and use an empty hand · %s seals left'),
          'king_chain':('用铁斧或更好的斧头右键斩断铁链','Use an iron axe or better to cut the chains.'),
          'king_lid':('铁链已断 · 右键棺盖确认解封','Chains broken. Use the lid to confirm.'),
          'king_title':('义庄后堂','The Back Hall'),'king_wait':('再等 %s 秒可重召','Next challenge in %s seconds'),
          'king_count':('尸王将在 %s 秒后苏醒','The king wakes in %s seconds'),
          'king_blocked':('解封中止，请检查材料并清出三格高的空地','Interrupted. Check supplies and clear three blocks of headroom.'),
          'king_first':('解开封印','Break the Seal'),'king_again':('夜祭重召','Night Ritual'),
          'king_caution':('三秒后尸王苏醒。请先留出退路。','The king wakes in 3 seconds. Leave a way out.'),
          'king_help':('镇尸符能定住尸王两秒。看见金边八角标记，举起开光八卦镜打断蓄力。','A seal binds the king for 2 seconds. When the gold octagon appears, use a blessed bagua mirror to interrupt.'),
          'king_loss':('全员阵亡或离场一分钟，挑战重置。首次失败可免费重试。','If all fighters die or leave for a minute, the challenge resets. Retry free until victory.'),
          'king_price':('十秒后扣料，返还空瓶。失败不退。','Takes 10s. Bottle returned. No refund on defeat.'),
          'king_night':('等到夜间再举行仪式','The ritual requires nightfall.'),'king_confirm':('确认唤醒','Awaken'),'king_cancel':('暂不挑战','Leave'),
          'king_disabled':('检查难度、材料与当前场次','Check difficulty, supplies and active fights.'),
          'king_free':('首次挑战不消耗材料','No offerings needed before the first win.')}
    for k,v in tips.items():items['fuzhou.'+k]=v
    for name,icon,hidden in [('king_slayer','corpse_king_head',False),('mirror_break','broken_heart_mirror',True)]:
        disp=dict(icon=dict(id=M+icon),title=dict(translate='advancement.chinese_folklore.'+name),
                  description=dict(translate='advancement.chinese_folklore.'+name+'_desc'),frame='challenge' if hidden else 'goal',hidden=hidden)
        adv=dict(display=disp,criteria=dict(done=dict(trigger=V+'impossible')))
        if hidden:adv.update(parent=M+'king_slayer',rewards=dict(experience=10))
        else:disp['background']='minecraft:textures/block/deepslate_tiles.png'
        write(D/f'advancement/{name}.json',adv)
    for i,lang in enumerate(['zh_cn','en_us']):
        path=A/f'lang/{lang}.json'; labels=read(path)
        for k,v in items.items():labels[k.replace('.','.chinese_folklore.',1)]=v[i]
        labels.pop('fuzhou.chinese_folklore.chained',None)
        write(path,labels)
        pages=[('$(bold)模组原创 · 义庄后堂$()$(br2)约四分之一的义庄藏着一口缠链立棺。潜行空手依次揭下三张封印符，用铁斧或更好的斧头斩断锁链，再右键棺盖确认。三秒后尸王苏醒。准备好三格高的通道和退路。',
                '$(bold)Original encounter$()$(br2)Roughly one mortuary in four has a chained coffin. Sneak with an empty hand to peel its three seals, cut the chains with an iron axe or better, then confirm at the lid. Clear a three-block-high exit. The king wakes in three seconds.'),
               ('躲开扑击扬尘。降至六成半生命后，避开裂纹圈和暗绿色扇面。金边八角标记表示能用开光八卦镜打断。余三成生命时铁链断裂，留神第二次扑击。镇尸符只定身两秒，之后十五秒内再贴无效。',
                'Avoid dusty landing marks. At 65% health, dodge the cracked ring and green cone. The gold octagon means a blessed mirror can interrupt. At 30% the chains break. Dodge twice. Seals bind for 2s, followed by 15s of immunity.'),
               ('解封、造成伤害、有效控制、打断或为参战者驱除尸毒都能参战。全员阵亡或全员离开六十四格一分钟，挑战重置。首胜前三步可免费重来。召来的清朝僵尸只能镇住，不能带走换钱。',
                'Open the coffin, deal damage, bind, interrupt or cure a fighter to participate. If all fighters die or stay outside 64 blocks for a minute, the challenge resets. Retries are free until the first win. Summoned guards cannot be traded.'),
               ('通关后等三个游戏日，夜间在原棺前用尸气残渣八份、镇尸符四张、满瓶黑狗血一瓶、朱砂四份和铜钱三十二枚重召。十秒后唤醒成功才扣料并返空瓶，冷却立即开始。重召失败不退款。',
                'After victory, wait three game days. At night, bring 8 residue, 4 seals, a full bottle of dog blood, 4 cinnabar and 32 coins. The 10s ritual takes payment at awakening, returns the bottle and starts a new cooldown. Defeat gives no refund.')]
        write(A/f'patchouli_books/minsu_zhiguai/{lang}/entries/corpse_king.json',dict(name=('义庄尸王','The Corpse King')[i],category=M+'basics',icon=M+'king_armor_fragment',sortnum=19,pages=[dict(type='patchouli:text',text=p[i]) for p in pages]))


def generate():
    trophies(armour()); general(); chained(); telegraphs(); cues(); resources()


if __name__=='__main__':
    generate()
