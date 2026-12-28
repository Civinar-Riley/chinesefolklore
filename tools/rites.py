"""Table joinery, ritual implements and short non-musical bell cues."""
from PIL import Image, ImageDraw
import math, subprocess, struct, shutil


def cues(folder):
    folder.mkdir(exist_ok=True)
    # Offsets, resonant frequency, ring time and decay for each command.
    for key, (times, pitch, length, decay) in {
        'march': ([0,.23], 930, .86, 5), 'halt': ([0], 755, .32, 13),
        'renew': ([0], 840, 1.55, 3.4), 'dismiss': ([0,.23,.46], 740, 1.12, 6),
        'lost': ([0], 440, .45, 9), 'warning': ([0,.12,.24,.36], 1080, .85, 9)
    }.items():
        path=folder/('bell_'+key+'.ogg')
        if path.exists(): continue
        if not shutil.which('ffmpeg'): raise RuntimeError('ffmpeg is required to generate new bell cues')
        samples=bytearray()
        for frame in range(round(32000*length)):
            t=frame/32000
            out=0
            for start in times:
                if start>t: continue
                x=t-start
                for f,w in [(1,.56),(2.58,.22),(4.13,.15),(6.42,.07)]:
                    out+=min(1,x*800)*w*math.sin(math.tau*pitch*x*f)*math.exp(-decay*x*(.7+.3*f))
            samples.extend(struct.pack('<h',round(18000*out*min(1,(length-t)*100))))
        subprocess.run(['ffmpeg','-loglevel','error','-f','s16le','-ar','32000','-ac','1','-i','-',
                        '-c:a','libvorbis','-q:a','5',str(path)],input=samples,check=True)


def artwork(T):
    def tile(name,color,shine):
        pic=Image.new('RGB',(16,16),color); pen=ImageDraw.Draw(pic)
        for y in range(1,16,4): pen.line((0,y,15,y),fill=shine)
        pic.save(T/'block'/(name+'.png'))
    tile('bell_bronze','#a66429','#c58137'); tile('bell_gilt','#f3b542','#ffde75')
    tile('altar_red','#8a201c','#b33624');tile('altar_wood','#451d18','#58261c')
    def icon(name,draw):
        pic=Image.new('RGBA',(16,16)); pen=ImageDraw.Draw(pic);draw(pen)
        pic.save(T/(name+'.png'))
    def cord(p):
        for col,w in [('#531523',4),('#bf2a24',2),('#f65a33',1)]:
            p.line([(3,13),(11,4),(10,2),(7,2),(3,6),(4,9),(8,11),(13,6),(13,4)],col,w)
    icon('item/red_cord',cord)
    def shard(p):
        p.polygon([(1,13),(2,9),(6,6),(8,1),(12,5),(11,8),(15,11),(13,14),(4,15)],'#202132')
        p.polygon([(3,12),(8,4),(10,6),(8,10),(12,10),(13,12),(8,13)],'#535264')
        p.line([(4,11),(7,7),(6,11),(10,12)],'#97bf88');p.point((12,3),'#90ce9b')
    icon('item/corpse_residue',shard)
    def nail(p):
        p.line((2,13,11,4),'#542327',4);p.line((1,14,11,4),'#df8660',2)
        p.line((8,2,14,8),'#502824',4);p.line((8,1,14,7),'#c7b4a6',2);p.line((6,7,8,9),'#af2218',2)
    icon('item/peach_nail',nail)
    def bell(p,blessed):
        p.rectangle((6,0,9,5),'#571f14');p.rectangle((7,1,8,3),'#d69344')
        p.polygon([(1,13),(1,11),(3,10),(4,5),(6,4),(9,4),(11,5),(12,10),(14,11),(14,13)],'#46211a')
        p.rectangle((7,14,8,15),'#74412a');p.rectangle((4,6,11,10),'#bb7028');p.rectangle((6,5,9,10),'#e49e39')
        p.rectangle((2,11,13,12),'#ffd363');p.line((5,6,5,9),'#fff295')
        if blessed:
            p.line((5,4,12,4,14,7,13,10),'#e63220',2);p.rectangle((7,6,9,9),'#ffe781');p.line((8,6,8,9),'#ad3623')
    for suffix in ['','_blessed']: icon('item/escort_bell'+suffix,lambda p:bell(p,bool(suffix)))
    def poison(p):
        p.polygon([(8,0),(14,8),(13,13),(10,15),(5,15),(2,12),(2,8)],'#1d302b')
        p.polygon([(8,2),(13,9),(12,13),(5,14),(3,10)],'#70984e')
        p.rectangle((5,7,10,10),'#ccdda0');p.rectangle((6,11,9,12),'#ccdda0');p.point((6,9),'black');p.point((9,9),'black')
    icon('mob_effect/corpse_poison',poison)
