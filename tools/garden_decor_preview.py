"""Make the catalogue from the same models, hooks and textures shipped in the mod."""
from PIL import Image, ImageDraw
import preview
from courtyard_preview import font
from garden_decor import BLIND, BELL, CHIME, FISH, CENSER


def generate():
    paper, ink, grey, red, line = '#f0ede4', '#243e42', '#576967', '#9d4231', '#a9aba0'
    sheet = Image.new('RGB', (1640,1040), paper)
    d = ImageDraw.Draw(sheet)

    def label(x,y,value,size=24,color=ink,anchor='mm'):
        d.text((x,y),value,font=font(size),fill=color,anchor=anchor)

    def draw(model,x,y,width,height,yaw,pitch,hook=False):
        art = preview.render(model,yaw,pitch,extra_layers=['garden_hook'] if hook else [],size=(width,height),detail=38)
        scale = min(width/art.width,height/art.height)
        art = art.resize((round(art.width*scale),round(art.height*scale)),Image.Resampling.LANCZOS)
        sheet.paste(art,(x-art.width//2,y-art.height//2),art)

    d.rectangle((62,48,71,111),fill=red)
    label(93,76,'檐下与案头',46,anchor='lm')
    label(1578,81,'民俗器物  /  18',22,grey,'rm')
    for y in (145,935): d.line((62,y,1578,y),fill=line,width=2)
    d.line((627,184,627,897),fill=line)
    d.line((683,545,1578,545),fill=line)
    draw(BLIND,338,393,435,440,16,6,True)
    draw(BLIND+'_rolled',338,695,424,114,16,6)
    label(338,819,'竹帘',32)
    label(338,870,'空手点帘面卷起，点卷轴放下',21,grey)
    draw(BELL,879,322,327,280,23,8,True)
    draw(CHIME,1339,322,245,280,-20,8,True)
    label(879,494,'铜钟',29)
    label(1339,494,'风铃',29)
    draw(FISH,879,704,287,233,26,20)
    draw(CENSER+'_lit',1339,695,253,250,-20,16)
    label(879,835,'木鱼',29)
    label(1339,835,'桌面香炉',29)
    label(879,880,'空手或持木棍轻敲',20,grey)
    label(1339,880,'一炷香燃尽后可取灰',20,grey)
    label(62,982,'CHINESE FOLKLORE   /   ' + preview.VERSION,18,grey,'lm')
    label(1578,982,'按游戏内模型与贴图绘制',19,grey,'rm')
    folder=preview.ROOT/'预览图'
    folder.mkdir(exist_ok=True)
    sheet.save(folder/'169-檐下与案头模型.webp',lossless=True)


if __name__=='__main__':
    generate()
