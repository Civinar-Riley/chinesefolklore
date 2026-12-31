"""Draw the courtyard catalogue page directly from the baked-model source assets."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
import preview
from spring_paper import font as noto


def font(size):
    if Path('/usr/share/fonts/opentype/noto/NotoSerifCJK-Bold.ttc').exists():return noto(size)
    return ImageFont.truetype(preview.TITLE if Path(preview.TITLE).exists() else preview.FONT,size)


def generate():
    paper='#f0ede4';dark='#243e42';grey='#566869';red='#9d4231';rule='#a9aba0'
    im=Image.new('RGB',(1640,1040),paper);d=ImageDraw.Draw(im)
    d.rectangle((62,48,71,111),fill=red)
    d.text((93,76),'庭院石作',font=font(46),fill=dark,anchor='lm')
    d.text((1578,81),'民俗器物  /  16',font=font(22),fill=grey,anchor='rm')
    d.line((62,145,1578,145),fill=rule,width=2)
    def draw(name,x,bottom,width,height,angle,pitch=19):
        art=preview.render(name,angle,pitch,size=(width,height),detail=42)
        scale=min(width/art.width,height/art.height)
        art=art.resize((round(art.width*scale),round(art.height*scale)),Image.Resampling.LANCZOS)
        im.paste(art,(x-art.width//2,bottom-art.height),art)
    def caption(x,y,text,hint):
        d.text((x,y),text,font=font(30),fill=dark,anchor='mm')
        d.text((x,y+51),hint,font=font(21),fill=grey,anchor='mm')
    draw('stone_lion_left',300,694,435,500,-21,14)
    draw('stone_lion_right',766,694,435,500,21,14)
    caption(300,772,'左石狮 · 戏球','足踏绣球')
    caption(766,772,'右石狮 · 护幼','爪下幼狮')
    d.line((1028,186,1028,890),fill=rule)
    draw('stone_lantern',1180,486,245,265,-28)
    caption(1434,334,'石灯笼','青石灯座，四面透光')
    d.line((1073,554,1578,554),fill=rule)
    draw('stone_table',1204,794,260,230,-29,24)
    draw('stone_stool',1462,794,201,154,-29,24)
    d.text((1204,855),'石桌',font=font(27),fill=dark,anchor='mm')
    d.text((1462,855),'石凳',font=font(27),fill=dark,anchor='mm')
    d.line((62,935,1578,935),fill=rule,width=2)
    d.text((62,982),'CHINESE FOLKLORE   /   ' + preview.VERSION,font=font(18),fill=grey,anchor='lm')
    d.text((1578,982),'按游戏内模型与贴图绘制',font=font(19),fill=grey,anchor='rm')
    folder=preview.ROOT/'预览图';folder.mkdir(exist_ok=True)
    im.save(folder/'156-庭院石作模型.webp',lossless=True)


if __name__=='__main__':generate()
