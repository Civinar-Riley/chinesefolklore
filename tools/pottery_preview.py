"""Pottery sheet from the generated cuboids and water surfaces."""
from PIL import Image, ImageDraw
import preview
from courtyard_preview import font
from pottery import JAR, POT


def generate():
    paper, ink, grey, red, line = '#f0ede4', '#243e42', '#576967', '#9d4231', '#a9aba0'
    sheet = Image.new('RGB',(1640,1040),paper)
    d = ImageDraw.Draw(sheet)
    def label(x,y,value,size=24,color=ink,anchor='mm'):
        d.text((x,y),value,font=font(size),fill=color,anchor=anchor)
    def draw(name, x, bottom, width, height, yaw, pitch, level=0):
        layers = [JAR+'_'+str(level)] if level else []
        art = preview.render(name,yaw,pitch,extra_layers=layers)
        ratio = min(width/art.width,height/art.height)
        art = art.resize((round(art.width*ratio),round(art.height*ratio)),Image.Resampling.LANCZOS)
        sheet.paste(art,(x-art.width//2,bottom-art.height),art)
    d.rectangle((62,48,71,111),fill=red)
    label(93,76,'庭院陶器',46,anchor='lm')
    label(1578,81,'民俗器物  /  17',22,grey,'rm')
    for y in (145,935):d.line((62,y,1578,y),fill=line,width=2)
    draw(JAR,406,716,580,525,-25,26,3)
    label(406,793,'青釉水缸',34)
    label(406,850,'山水纹  ·  一桶可分三瓶',22,grey)
    d.line((783,198,783,881),fill=line)
    draw(POT,1178,495,494,307,25,19)
    label(1178,548,'梅枝纹大型花盆',31)
    label(1178,598,'竹子、桃木树苗或花卉，每盆一株',21,grey)
    d.line((834,655,1578,655),fill=line)
    for i,name in enumerate(('空缸','一瓶','两瓶','满缸')):
        x=912+i*190
        draw(JAR,x,837,169,153,-16,49,i)
        label(x,880,name,21)
    label(62,982,'CHINESE FOLKLORE   /   0.6.0-alpha.17',18,grey,'lm')
    label(1578,982,'按游戏内模型与贴图绘制',19,grey,'rm')
    folder=preview.ROOT/'预览图'
    folder.mkdir(exist_ok=True)
    sheet.save(folder/'161-庭院陶器模型.webp',lossless=True)


if __name__=='__main__':
    generate()
