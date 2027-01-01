"""Joined assemblies rendered from the shipped model JSON and pixel textures."""
import copy
import json
from PIL import Image, ImageDraw
import preview
from courtyard_preview import font


def assembly(instances):
    result=dict(elements=[],textures={})
    for index,(name,position,turns) in enumerate(instances):
        data=json.loads((preview.ASSETS/f'models/block/{name}.json').read_text(encoding='utf8'))
        # Minecraft's standard stair parent has a lower slab and an east-facing step.
        if data.get('parent')=='minecraft:block/stairs':
            data['textures']['tex']=data['textures']['side']
            data['elements']=[dict(zip(('from','to'),(a,b)),faces={s:dict(texture='#tex') for s in ('north','east','south','west','up','down')})
                              for a,b in [([0,0,0],[16,8,16]),([8,8,0],[16,16,16])]]
        prefix=f'p{index}_'
        result['textures'].update({prefix+k:v for k,v in data['textures'].items()})
        for item in data['elements']:
            e=copy.deepcopy(item);x,y,z=e['from'];X,Y,Z=e['to']
            for _ in range(turns%4):x,X,z,Z=16-Z,16-z,x,X
            e['from']=[x+position[0],y+position[1],z+position[2]]
            e['to']=[X+position[0],Y+position[1],Z+position[2]]
            faces={}
            for side,props in e['faces'].items():
                props['texture']='#'+prefix+props['texture'][1:]
                props.pop('cullface',None)
                if side in ('north','east','south','west'):
                    side=('north','east','south','west')[(('north','east','south','west').index(side)+turns)%4]
                faces[side]=props
            e['faces']=faces;result['elements'].append(e)
    return result


def generate():
    paper,ink,red,grey='#f0ede4','#233f41','#a44932','#62716e'
    sheet=Image.new('RGB',(1680,1190),paper);d=ImageDraw.Draw(sheet)
    d.rectangle((55,46,64,105),fill=red)
    d.text((86,75),'柱础、梁架与灰瓦接合',font=font(42),fill=ink,anchor='lm')
    d.text((1620,78),'CHINESE FOLKLORE  /  '+preview.VERSION,font=font(19),fill=grey,anchor='rm')
    d.line((55,135,1625,135),fill='#a9aba0',width=2)
    scenes=[
        ('柱础承柱','柱础顶部与圆柱底面相接',[("round_base",(0,0,0),0),("vermilion_pillar",(0,16,0),0),("vermilion_pillar",(0,32,0),0)],27,16),
        ('梁柱与斗拱','侧向接合段与梁顶承托',[("vermilion_pillar",(0,0,0),0),("vermilion_dougong",(0,16,0),0),
            ("vermilion_joint_arm",(0,16,0),1),("vermilion_carved_beam",(16,16,0),0),
            ("vermilion_beam_up_joint",(16,16,0),0),("vermilion_dougong",(16,32,0),0)],24,18),
        ('斜脊、瓦片楼梯与飞檐','斜脊底座接瓦，檐口保持同一高度',[("sloping_ridge",(0,0,0),0),("sloping_ridge",(0,16,16),0),
            ("roof_tile_stairs",(-16,0,0),1),("roof_tile_stairs",(-16,16,16),1),
            ("upturned_eave",(0,0,-16),0),("eave_tile",(-16,0,-16),0)],35,31),
        ('鸱吻接正脊','端部承座延续正脊的三层轮廓',[("ridge",(0,0,0),0),("ridge",(16,0,0),0),("chiwen",(32,0,0),3)],20,19)
    ]
    for i,(title,caption,instances,yaw,pitch) in enumerate(scenes):
        x=440+800*(i%2);y=366+492*(i//2)
        art=preview.render(assembly(instances),yaw,pitch,size=(650,333),detail=24)
        scale=min(650/art.width,333/art.height);art=art.resize((round(art.width*scale),round(art.height*scale)),Image.Resampling.LANCZOS)
        sheet.paste(art,(x-art.width//2,y-art.height//2),art)
        d.text((x,y+203),title,font=font(29),fill=ink,anchor='mm')
        d.text((x,y+246),caption,font=font(20),fill=grey,anchor='mm')
    d.line((55,1125,1625,1125),fill='#a9aba0',width=2)
    d.text((55,1155),'读取成品模型与贴图绘制；各组独立缩放',font=font(20),fill=grey,anchor='lm')
    sheet.save(preview.ROOT/'预览图/223-建筑构件接合模型.webp',lossless=True)


if __name__=='__main__':generate()
