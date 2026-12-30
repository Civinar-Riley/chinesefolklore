"""Reference sheet rendered from the actual shipped screen models and textures."""
from PIL import Image,ImageDraw
import preview
from spring_paper import font
from furniture import WOODS

def generate():
    im=Image.new('RGB',(1440,1080),'#eee9de');d=ImageDraw.Draw(im)
    d.rectangle((55,45,63,112),fill='#913d3c');d.text((86,46),'一扇山水 · 中式屏风',font=font(41),fill='#3e3e32')
    d.text((1385,80),'民俗器物 / 13',font=font(22),fill='#7a7765',anchor='rm');d.line((55,140,1385,140),fill='#807762',width=2)
    for col,(wood,zh,_) in enumerate(WOODS):
        cx=390+660*col;cy=500;art=preview.render(wood+'_folding_screen_inventory',-24,12)
        ratio=min(480/art.width,580/art.height);art=art.resize((round(art.width*ratio),round(art.height*ratio)),Image.Resampling.LANCZOS);im.paste(art,(cx-art.width//2,cy-art.height//2),art)
        d.text((cx,835),zh+'屏风',font=font(30),fill='#414335',anchor='mm');d.text((cx,884),'1 × 1 × 2 / 连续拼接 · 单扇回收',font=font(22),fill='#84765e',anchor='mm')
    d.line((55,985,1385,985),fill='#807762',width=2);d.text((55,1030),'CHINESE FOLKLORE / 0.6.0-alpha.13',font=font(18),fill='#7b7160');d.text((1385,1030),'按实际发布模型与贴图绘制',font=font(18),fill='#7b7160',anchor='ra')
    folder=preview.ROOT/'预览图';folder.mkdir(exist_ok=True);im.save(folder/'138-中式屏风模型.webp',lossless=True)

if __name__=='__main__':generate()
