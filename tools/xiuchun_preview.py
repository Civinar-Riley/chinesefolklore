"""Reference plate rendered from the installed saber resource, at matching scales."""
import json
from PIL import Image, ImageDraw, ImageOps
import preview
from courtyard_preview import font


def generate():
    model=json.loads((preview.ASSETS/'models/item/xiuchun_saber.json').read_bytes())['base']
    page=Image.new('RGB',(1680,1120),'#f3efe5');d=ImageDraw.Draw(page)
    ink,red,grey='#283d41','#943d31','#716a5a'
    def label(x,y,text,size=25,color=ink,anchor='lm'):
        d.text((x,y),text,font=font(size),fill=color,anchor=anchor)
    def art(image,x,y):page.paste(image,(int(x-image.width/2),int(y-image.height/2)),image)
    d.rectangle((62,45,71,111),fill=red)
    label(94,77,'绣春刀',46);label(1618,82,'明式长刀  /  XIUCHUN SABER',24,red,'rm')
    for y in (142,1032):d.line((62,y,1618,y),ink,2)
    for x,yaw,title in [(300,0,'正面 · 弧刃与刀尖'),(720,-34,'斜侧 · 刀脊与刃口')]:
        art(preview.render(model,yaw,6,size=(360,770),detail=26),x,559)
        label(x,990,title,25,ink,'mm')
    d.line((1000,187,1000,984),'#c8bdab',2)
    label(1070,220,'铜装护手与红黑缠柄',29)
    hilt=dict(model,elements=[e for e in model['elements'] if e['to'][1]<=3.55])
    art(preview.render(hilt,-24,16,size=(350,330),detail=28),1300,435)
    label(1070,665,'全长 41.79 模型单位',27)
    label(1070,712,'修长单刃 · 连续刀槽 · 薄刃口',24,grey)
    label(1070,766,'左右手分别设置握点',24,grey)
    label(1070,820,'背包图标与三维模型同源',24,grey)
    icon=Image.open(preview.ASSETS/'textures/item/xiuchun_saber.png').convert('RGBA')
    art(icon.resize((128,128),Image.Resampling.NEAREST),1320,940)
    label(62,1072,'CHINESE FOLKLORE  /  '+preview.VERSION,19,grey)
    label(1618,1072,'按最终游戏资源绘制，双视图使用相同尺寸',20,grey,'rm')
    page.save(preview.ROOT/'预览图/231-绣春刀模型.webp',lossless=True)


if __name__=='__main__':generate()
