"""Render the final copper candle stand and ancestral tablet from the game assets."""
from PIL import Image, ImageDraw
from courtyard_preview import font
import preview


def generate():
    paper, ink, muted, red, line = '#f0ede4', '#233f41', '#566965', '#a44932', '#abad9e'
    sheet = Image.new('RGB', (1640, 1000), paper)
    draw = ImageDraw.Draw(sheet)

    def label(x, y, text, size, color=ink, anchor='mm'):
        draw.text((x,y), text, font=font(size), fill=color, anchor=anchor)

    def model(name, x, bottom, scale, yaw, pitch):
        art = preview.render(name, yaw, pitch)
        size = tuple(round(n * scale) for n in art.size)
        art = art.resize(size, Image.Resampling.NEAREST)
        sheet.paste(art, (x-art.width//2, bottom-art.height), art)

    draw.rectangle((62,48,71,111),fill=red)
    label(93,77,'烛台与牌位',46,anchor='lm')
    label(1578,81,'民俗器物  /  19',22,muted,'rm')
    for y in (145,899):draw.line((62,y,1578,y),fill=line,width=2)
    draw.line((1008,190,1008,853),fill=line)
    model('candle_stand',287,666,2.05,25,17)
    model('candle_stand_lit',762,666,2.05,25,17)
    model('memorial_tablet',1298,666,1.90,-13,10)
    for x,title,hint in [(287,'铜烛台','每台可插一支红烛'),(762,'烛台与红烛','空手熄灭，再点取回'),
                         (1298,'普通牌位','三块木板与一份黑色染料')]:
        label(x,751,title,32)
        label(x,811,hint,22,muted)
    label(62,948,'CHINESE FOLKLORE   /   0.6.0-alpha.19',18,muted,'lm')
    label(1578,948,'按游戏内模型与贴图绘制',19,muted,'rm')
    folder = preview.ROOT/'预览图'
    folder.mkdir(exist_ok=True)
    sheet.save(folder/'175-烛台与牌位模型.webp',lossless=True)


if __name__=='__main__':
    generate()
