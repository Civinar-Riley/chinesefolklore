"""Reference sheet from shipped coffin geometry and the renderer's side hinge."""
from copy import deepcopy
import json
from PIL import Image, ImageDraw
import preview
from courtyard_preview import font


def assembly(name, opened):
    models=preview.ASSETS/'models/block'
    whole=json.loads((models/f'{name}_foot.json').read_text(encoding='utf8'))
    whole['elements']=[]
    for head in (False,True):
        end='head' if head else 'foot'
        for lid in (False,True):
            suffix=f'lid_{end}' if lid else f'{end}_open'
            source=json.loads((models/f'{name}_{suffix}.json').read_text(encoding='utf8'))
            whole['textures'].update(source['textures'])
            for element in deepcopy(source['elements']):
                offset=-16 if head else 0
                for bound in ('from','to'):element[bound][2]+=offset
                if lid and opened:
                    element['rotation']=dict(origin=[15.5,10,0],axis='z',angle=-105)
                whole['elements'].append(element)
    return whole


def generate():
    page=Image.new('RGB',(1600,1150),'#f3efe6')
    d=ImageDraw.Draw(page)
    def text(x,y,value,size=24,color='#49382f',anchor='lm'):
        d.text((x,y),value,font=font(size),fill=color,anchor=anchor)
    d.rectangle((60,45,69,110),'#8b332d')
    text(92,78,'棺盖侧向开合',47)
    text(1540,82,'完整盖板  /  四款棺木',24,'#8b332d','rm')
    d.line((60,144,1540,144),'#49382f',2)
    for i,(name,label) in enumerate([('wooden_coffin','普通木棺'),('black_coffin','黑漆棺材'),
                                    ('vermilion_coffin','朱红棺材'),('warded_coffin','镇尸棺')]):
        x=420+(i%2)*760;y=344+(i//2)*400
        im=preview.render(assembly(name,True),yaw=32,pitch=28,size=(650,320),detail=34)
        page.paste(im,(round(x-im.width/2),round(y-im.height/2)),im)
        text(x,y+168,label,29,anchor='mm')
    d.line((60,992,1540,992),'#49382f',2)
    text(60,1034,'约半秒平滑掀开  ·  关盖沿原路合回  ·  卧棺与竖棺使用同一副盖板',26)
    text(60,1092,'按最终游戏模型、贴图与 105° 侧轴变换绘制；独立缩放的模型参考图',21,'#786b55')
    page.save(preview.ROOT/'预览图/棺盖侧向开合模型.webp',lossless=True)


if __name__=='__main__':generate()
