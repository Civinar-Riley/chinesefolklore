"""Reference sheet rendered from the actual shipped Nian geometry and reward models."""
import json
import numpy as np
from PIL import Image,ImageDraw
import preview
from courtyard_preview import font

def faces():
    geometry=json.loads((preview.ASSETS/'geo/nian.geo.json').read_text())['minecraft:geometry'][0]
    pixels=preview.texture('chinese_folklore:entity/nian');tw,th=geometry['description']['texture_width'],geometry['description']['texture_height']
    for bone in geometry['bones']:
        for c in bone['cubes']:
            x,y,z=c['origin'];w,h,d=c['size'];x=-x-w;X,Y,Z=x+w,y+h,z+d
            sides={'north':[(X,Y,z),(x,Y,z),(X,y,z)],'south':[(x,Y,Z),(X,Y,Z),(x,y,Z)],'east':[(X,Y,Z),(X,Y,z),(X,y,Z)],'west':[(x,Y,z),(x,Y,Z),(x,y,z)],'up':[(x,Y,z),(X,Y,z),(x,Y,Z)],'down':[(x,y,Z),(X,y,Z),(x,y,z)]}
            for side,points in sides.items():
                u,v=c['uv'][side]['uv'];du,dv=c['uv'][side]['uv_size']
                pts=np.asarray(points,dtype=float)
                if 'rotation' in c:
                    # Bedrock's X axis points in the opposite direction to Minecraft world X.
                    pivot=np.array(c['pivot'])*[-1,1,1]
                    rx,ry,rz=np.deg2rad(c['rotation'])
                    for i,angle in enumerate((-rx,-ry,rz)):
                        a,b=(i+1)%3,(i+2)%3
                        offsets=pts[:,[a,b]]-pivot[[a,b]]
                        co,si=np.cos(angle),np.sin(angle)
                        pts[:,[a,b]]=offsets@np.array([[co,si],[-si,co]])+pivot[[a,b]]
                yield pts,[u/tw*16,v/th*16,(u+du)/tw*16,(v+dv)/th*16],pixels

def generate():
    data=json.loads((preview.ASSETS/'geo/nian.geo.json').read_bytes())['minecraft:geometry'][0]
    cubes=sum(len(bone.get('cubes',[])) for bone in data['bones'])
    actions=json.loads((preview.ASSETS/'animations/nian.animation.json').read_bytes())['animations']
    original=preview.faces;preview.faces=lambda name:faces() if name=='__nian' else original(name)
    im=Image.new('RGB',(1440,1050),'#f4f0e5');d=ImageDraw.Draw(im)
    d.rectangle((54,43,61,111),fill='#9d362f');d.text((85,52),'围炉守岁 · 年兽',font=font(43),fill='#293d37')
    d.text((1384,79),'志怪图录 / 06',font=font(24),fill='#9d362f',anchor='rm');d.line((54,140,1386,140),fill='#394b42',width=2)
    mob=preview.render('__nian',-37,12,size=(880,470),detail=34);ratio=min(880/mob.width,470/mob.height);mob=mob.resize((round(mob.width*ratio),round(mob.height*ratio)),Image.Resampling.LANCZOS)
    im.paste(mob,(55+(900-mob.width)//2,174+(480-mob.height)//2),mob)
    d.line((1010,190,1010,625),fill='#d4cbb7')
    for i,(title,body) in enumerate([('舞狮眉眼','金色独角 · 青铜面饰'),('四足鳞甲','暗青鳞片 · 朱红鬃尾'),('两途守岁','击败年兽 / 填满惊吓'),('模型与动画',f'{cubes} 个立方体 · {len(actions)} 组动作')]):
        y=205+i*104;d.text((1050,y),title,font=font(26),fill='#9d362f');d.text((1050,y+43),body,font=font(19),fill='#6f6c59')
    d.line((54,687,1386,687),fill='#d4cbb7')
    for i,(name,title) in enumerate([('nian_lion_mask','年兽舞狮头'),('nian_head','年兽头颅摆件'),('nian_horn_stand','年兽角摆件'),('nian_lantern_on','年兽灯笼')]):
        cx=210+i*341;art=preview.render(name,-24,14,size=(210,195),detail=25);ratio=min(210/art.width,195/art.height);art=art.resize((round(art.width*ratio),round(art.height*ratio)),Image.Resampling.LANCZOS)
        im.paste(art,(cx-art.width//2,816-art.height//2),art);d.text((cx,941),title,font=font(25),fill='#293d37',anchor='mm')
    d.line((54,981,1386,981),fill='#394b42',width=2);d.text((54,1010),'CHINESE FOLKLORE / ' + preview.VERSION,font=font(18),fill='#7d6b4e')
    d.text((1386,1010),'按游戏内模型与贴图绘制',font=font(18),fill='#7d6b4e',anchor='ra')
    folder=preview.ROOT/'预览图';folder.mkdir(exist_ok=True);im.save(folder/'97-年兽与守岁战利品模型.webp',lossless=True);preview.faces=original

if __name__=='__main__':generate()
