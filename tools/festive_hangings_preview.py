"""Catalogue plate rendered from the three installed block models."""
from PIL import Image, ImageDraw
from courtyard_preview import font
from festive_hangings import KNOT, SILK, STREAMERS, NAMES
import preview


def generate():
    sheet = Image.new('RGB', (1640,1000), '#f0ede4')
    d = ImageDraw.Draw(sheet)
    ink, muted, rule = '#233f41', '#566965', '#abad9e'

    def label(x,y,text,size,color=ink,anchor='mm'):
        d.text((x,y),text,font=font(size),anchor=anchor,fill=color)

    d.rectangle((62,48,71,111),fill='#a44932')
    label(93,77,'结绳与挂彩',46,anchor='lm')
    label(1578,81,'民俗器物  /  20',22,muted,'rm')
    for y in (145,899):d.line((62,y,1578,y),fill=rule,width=2)
    for x in (530,1064):d.line((x,202,x,843),fill=rule)
    for name,x,angle,hint in [(KNOT,290,12,'五根红绳编成一对'),(SILK,797,-12,'绯红布匹配红绳，一次四幅'),
                              (STREAMERS,1320,14,'两幅红绸与一根线，一次两串')]:
        art=preview.render(name,angle,7)
        scale=min(450/art.width,468/art.height)
        art=art.resize(tuple(round(n*scale) for n in art.size),Image.Resampling.NEAREST)
        sheet.paste(art,(x-art.width//2,448-art.height//2),art)
        label(x,751,NAMES[name][0],32)
        label(x,811,hint,22,muted)
    label(62,948,'CHINESE FOLKLORE   /   0.6.0-alpha.20',18,muted,'lm')
    label(1578,948,'按游戏内模型与贴图绘制',19,muted,'rm')
    folder=preview.ROOT/'预览图'
    folder.mkdir(exist_ok=True)
    sheet.save(folder/'181-结绳与挂彩模型.webp',lossless=True)


if __name__=='__main__':
    generate()
