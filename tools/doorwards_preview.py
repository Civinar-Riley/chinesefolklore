"""Render the shipped peach door textures and the actual door-paper geometry."""
from PIL import Image,ImageDraw
import numpy as np
import preview
from courtyard_preview import font


def quad(points,uv,texture):
    return np.asarray(points,dtype=float),uv,preview.texture('chinese_folklore:'+texture)


def door(kind):
    for bottom,top,name in [(0,16,'bottom'),(16,32,'top')]:
        t='block/peach_door_'+name
        yield quad([(0,top,3),(16,top,3),(0,bottom,3)],[0,0,16,16],t)
        yield quad([(16,top,0),(0,top,0),(16,bottom,0)],[0,0,16,16],t)
        yield quad([(0,top,0),(0,top,3),(0,bottom,0)],[0,0,3,16],t)
        yield quad([(16,top,3),(16,top,0),(16,bottom,3)],[13,0,16,16],t)
        yield quad([(0,top,0),(16,top,0),(0,top,3)],[0,0,16,3],t)
    def paper(texture,width,low,high,depth=-.035):
        return quad([(8+width/2,high,depth),(8-width/2,high,depth),(8+width/2,low,depth)],[0,0,16,16],texture)
    if kind<2:yield paper('block/door_god_'+('qin' if kind==0 else 'yuchi'),11.52,2.88,29.28)
    else:
        yield paper('block/'+('fu_paper' if kind==2 else 'inverted_fu_paper'),10.88,17.92,28.8)
        if kind==2:yield paper('block/house_ward',4.16,5.6,15.36,-.05)
        else:yield paper('item/peach_nail',3.52,1.28,4.8,-.05)


def generate():
    original=preview.faces
    preview.faces=lambda name:door(int(name[-1])) if name.startswith('doorward_') else original(name)
    im=Image.new('RGB',(1440,900),'#f4f0e5');d=ImageDraw.Draw(im)
    d.rectangle((54,43,61,111),fill='#9d362f');d.text((85,52),'门庭护宅',font=font(46),fill='#293d37')
    d.text((1384,79),'器物图录 / 06',font=font(24),fill='#9d362f',anchor='rm');d.line((54,140,1386,140),fill='#394b42',width=2)
    items=[('秦琼门神','淡面金甲 · 双锏'),('尉迟恭门神','深面长须 · 竹节双鞭'),('正福与镇宅符','门扇贴饰 · 独立符纸槽'),('倒福与桃木钉','木门加固 · 保留原门材质')]
    for i,(name,desc) in enumerate(items):
        cx=204+i*344
        if i:d.line((cx-172,180,cx-172,725),fill='#d4cbb7')
        art=preview.render('doorward_'+str(i),-18,9,size=(245,430),detail=23)
        ratio=min(245/art.width,430/art.height);art=art.resize((round(art.width*ratio),round(art.height*ratio)),Image.Resampling.LANCZOS)
        im.paste(art,(cx-art.width//2,426-art.height//2),art)
        d.text((cx,682),name,font=font(28),fill='#293d37',anchor='mm');d.text((cx,725),desc,font=font(18),fill='#7d6b4e',anchor='mm')
    d.line((54,790,1386,790),fill='#394b42',width=2);d.text((54,831),'CHINESE FOLKLORE  /  ' + preview.VERSION,font=font(19),fill='#7d6b4e')
    d.text((1386,831),'按实际桃木门与贴饰几何、贴图绘制',font=font(18),fill='#7d6b4e',anchor='ra')
    folder=preview.ROOT/'预览图';folder.mkdir(exist_ok=True);im.save(folder/'92-门庭贴饰模型.webp',lossless=True)
    preview.faces=original


if __name__=='__main__':generate()
