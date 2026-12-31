"""Render the project's cuboid block models and pixel textures onto a Chinese reference sheet."""
import json
import os
import re
from functools import lru_cache
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / 'src/main/resources/assets/chinese_folklore'
NAMES = json.loads((ASSETS/'lang/zh_cn.json').read_text(encoding='utf8'))
FONT_DIR = Path(os.environ.get('WINDIR', 'C:/Windows'))/'Fonts'
FONT = os.environ.get('PREVIEW_FONT', str(FONT_DIR/'msyh.ttc'))
TITLE = os.environ.get('PREVIEW_TITLE_FONT', str(FONT_DIR/'STZHONGS.TTF'))
VERSION = re.search(r"^version = '([^']+)'", (ROOT/'build.gradle').read_text(encoding='utf8'), re.M)[1]


@lru_cache(None)
def texture(name):
    path = ASSETS/'textures'/(name.split(':')[1]+'.png')
    return np.asarray(Image.open(path).convert('RGBA'))


def faces(model):
    """Emit top-left, top-right and bottom-left vertices for each face, with block UVs."""
    if isinstance(model,dict):data=model
    else:data=json.loads((ASSETS/'models/block'/(model+'.json')).read_text(encoding='utf8'))
    for element in data['elements']:
        x,y,z=element['from']
        X,Y,Z=element['to']
        corners={
            'north': ((X,Y,z),(x,Y,z),(X,y,z),(16-X,16-Y,16-x,16-y)),
            'south': ((x,Y,Z),(X,Y,Z),(x,y,Z),(x,16-Y,X,16-y)),
            'east':  ((X,Y,Z),(X,Y,z),(X,y,Z),(16-Z,16-Y,16-z,16-y)),
            'west':  ((x,Y,z),(x,Y,Z),(x,y,z),(z,16-Y,Z,16-y)),
            'up':    ((x,Y,z),(X,Y,z),(x,Y,Z),(x,z,X,Z)),
            'down':  ((x,y,Z),(X,y,Z),(x,y,z),(x,16-Z,X,16-z)),
        }
        for side,props in element['faces'].items():
            a,b,c,uv=corners[side]
            points=np.array([a,b,c],dtype=float)
            # Turn the UV frame around the face, including non-square beam and wall ends.
            for _ in range(props.get('rotation', 0) // 90):
                a, b, c = points
                points = np.array([b, b+c-a, a])
            if 'rotation' in element:
                rotation=element['rotation']
                rad=np.deg2rad(rotation['angle'])
                co,si=np.cos(rad),np.sin(rad)
                center=np.array(rotation['origin'])
                matrix={'x':[[1,0,0],[0,co,si],[0,-si,co]],'y':[[co,0,-si],[0,1,0],[si,0,co]],
                        'z':[[co,si,0],[-si,co,0],[0,0,1]]}[rotation['axis']]
                points=(points-center)@np.array(matrix)+center
            yield points,props.get('uv',uv),texture(data['textures'][props['texture'][1:]])


def render(model, yaw=31, pitch=23, *, extra_layers=(), size=(290, 222), detail=15):
    layers=[model, *extra_layers]
    if isinstance(model,str) and model.endswith('_ding'):
        layers.append(model+'_ash')
        for i in range(1,4 if model.startswith('round') else 5):
            layers.extend([f'{model}_{i}',f'{model}_{i}_fire'])
    az,el=np.deg2rad([yaw,pitch])
    ca,sa=np.cos(az),np.sin(az)
    ce,se=np.cos(el),np.sin(el)
    cam=np.array([[-ca,0,-sa],[sa*se,-ce,-ca*se],[sa*ce,se,-ca*ce]])
    quads=[]
    for layer in layers:
        for verts,uv,pixels in faces(layer):
            a,b,c=verts
            n=np.cross(c-a,b-a)
            n/=np.linalg.norm(n)
            if n@cam[2] <= 1e-6: continue
            light=.78+.24*n[1]-.19*n[0]-.19*n[2]
            quads.append((verts@cam.T,uv,pixels,light))
    all_xy=np.vstack([np.vstack([v,v[1]+v[2]-v[0]])[:,:2] for v,_,_,_ in quads])
    low=all_xy.min(axis=0)
    span=all_xy.max(axis=0)-low
    scale=3*min(size[0]/span[0],size[1]/span[1],detail)
    w,h=np.ceil(span*scale).astype(int)+2
    img=np.zeros((h,w,4),dtype=np.uint8)
    depth=np.full((h,w),-np.inf)
    for verts,uv,pixels,light in quads:
        verts[:,:2]=(verts[:,:2]-low)*scale+1
        a,b,c=verts
        u,v=b-a,c-a
        xy=np.vstack([a,b,c,a+u+v])[:,:2]
        left,top=np.floor(xy.min(axis=0)).astype(int)
        right,bottom=np.ceil(xy.max(axis=0)).astype(int)
        yy,xx=np.mgrid[top:bottom,left:right]
        dx,dy=xx+.5-a[0],yy+.5-a[1]
        det=u[0]*v[1]-v[0]*u[1]
        s,t=(dx*v[1]-dy*v[0])/det,(dy*u[0]-dx*u[1])/det
        z=a[2]+u[2]*s+v[2]*t
        keep=(s>=0)&(s<=1)&(t>=0)&(t<=1)&(z>depth[yy,xx])
        py,px=yy[keep],xx[keep]
        iu=((uv[0]+s[keep]*(uv[2]-uv[0]))*pixels.shape[1]/16).astype(int)%pixels.shape[1]
        iv=((uv[1]+t[keep]*(uv[3]-uv[1]))*pixels.shape[0]/16).astype(int)%pixels.shape[0]
        rgba=pixels[iv,iu]
        mask=rgba[:,3]>0
        depth[py[mask],px[mask]]=z[keep][mask]
        rgba[:,:3]=np.clip(rgba[:,:3]*light,0,255)
        img[py[mask],px[mask]]=rgba[mask]
    return Image.fromarray(img).resize((max(1,w//3),max(1,h//3)),Image.Resampling.LANCZOS)


def sheet():
    sheet=Image.new('RGB',(1760,1270),'#f5f1e7')
    d=ImageDraw.Draw(sheet)
    ink,red,muted,line='#243936','#983f2e','#776544','#c8bea6'
    def label(x,y,text,size,color=ink,font=FONT,anchor='lm'):
        d.text((x,y),text,font=ImageFont.truetype(font,size),anchor=anchor,fill=color)
    d.rectangle((76,57,84,127),fill=red)
    label(108,90,'中式民俗',62,font=TITLE)
    label(407,99,'器物与建筑构件',32,muted)
    label(1684,94,'模型图录   /   01',29,red,anchor='rm')
    d.line((76,161,1684,161),fill=ink,width=2)
    models=[('round_bronze_ding',4),('square_bronze_ding',28),('peach_lantern',34),('cinnabar_cluster',30),
            ('vermilion_dougong',32),('peach_carved_beam',33),('dark_oak_spandrel',26),('peach_dragon_lattice',17),
            ('upturned_eave',31),('chiwen',46),('courtyard_wall',30),('round_base',29)]
    for i,(name,yaw) in enumerate(models):
        col,row=i%4,i//4
        x,top=265+col*410,179+row*336
        if col==0 and row: d.line((76,top-4,1684,top-4),fill=line)
        # Low angles expose the back legs as well as the burning tips.
        pitch={'round_bronze_ding':14,'square_bronze_ding':12}.get(name,23)
        icon=render(name,yaw,pitch)
        cy=top+133
        shadow=Image.new('L',(350,60))
        sx=min(124,icon.width//2)
        ImageDraw.Draw(shadow).ellipse((175-sx,15,175+sx,45),fill=45)
        sheet.paste('#4b4330',(x-175,cy+icon.height//2-36,x+175,cy+icon.height//2+24),shadow.filter(ImageFilter.GaussianBlur(8)))
        sheet.paste(icon,(x-icon.width//2,cy-icon.height//2),icon)
        label(x,top+281,NAMES['block.chinese_folklore.'+name],31,anchor='mm')
    d.line((76,1191,1684,1191),fill=ink,width=2)
    label(76,1228,'CHINESE FOLKLORE    /    '+VERSION,19,muted)
    label(1684,1228,'按游戏模型与贴图绘制，各件独立缩放',20,muted,anchor='rm')
    folder=ROOT/'预览图'
    folder.mkdir(exist_ok=True)
    sheet.save(folder/'07-器物与建筑构件.png')


if __name__=='__main__':
    sheet()
