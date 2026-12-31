"""Render the actual six inventory models and shipped textures."""
from PIL import Image,ImageDraw
import preview
from courtyard_preview import font
from canopy_beds import COLORS,WOODS

def generate():
    im=Image.new('RGB',(1560,1230),'#eee9de');d=ImageDraw.Draw(im)
    d.rectangle((55,45,63,112),fill='#913d3c');d.text((86,46),'一榻双眠 · 中式架子床',font=font(41),fill='#3e3e32')
    d.text((1505,80),'民俗器物 / 12',font=font(22),fill='#7a7765',anchor='rm');d.line((55,140,1505,140),fill='#807762',width=2)
    for row,(wood,zh,_) in enumerate(WOODS):
        for col,(color,title,_,_) in enumerate(COLORS):
            cx=295+485*col;cy=380+445*row;art=preview.render(f'{wood}_{color}_canopy_bed_inventory',-25,14,size=(430,340),detail=28)
            ratio=min(430/art.width,340/art.height);art=art.resize((round(art.width*ratio),round(art.height*ratio)),Image.Resampling.LANCZOS);im.paste(art,(cx-art.width//2,cy-art.height//2),art)
            d.text((cx,cy+195),zh+title+'架子床',font=font(25),fill='#414335',anchor='mm');d.text((cx,cy+231),'2 × 3 × 3 / 左右独立睡位',font=font(19),fill='#84765e',anchor='mm')
    d.line((55,1145,1505,1145),fill='#807762',width=2);d.text((55,1190),'CHINESE FOLKLORE / ' + preview.VERSION,font=font(18),fill='#7b7160');d.text((1505,1190),'按游戏内模型与贴图绘制',font=font(18),fill='#7b7160',anchor='ra')
    folder=preview.ROOT/'预览图';folder.mkdir(exist_ok=True);im.save(folder/'133-中式架子床模型.webp',lossless=True)

if __name__=='__main__':generate()
