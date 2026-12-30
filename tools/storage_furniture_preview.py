"""Reference sheet rendered directly from the shipped cabinet models and textures."""
from PIL import Image,ImageDraw
import preview
from spring_paper import font
from storage_furniture import WOODS,KINDS

def generate():
    im=Image.new('RGB',(1460,1190),'#eee9de');d=ImageDraw.Draw(im)
    d.rectangle((55,45,63,112),fill='#654332');d.text((86,46),'百屉藏珍 · 木柜与药柜',font=font(41),fill='#3e3e32')
    d.text((1405,80),'民俗器物 / 11',font=font(22),fill='#7a7765',anchor='rm');d.line((55,140,1405,140),fill='#807762',width=2)
    for row,(wood,zh,_) in enumerate(WOODS):
        for col,(kind,title,_) in enumerate(KINDS):
            cx=390+680*col;cy=360+430*row;art=preview.render(wood+'_'+kind+'_inventory',-24,14)
            ratio=min(490/art.width,310/art.height);art=art.resize((round(art.width*ratio),round(art.height*ratio)),Image.Resampling.LANCZOS);im.paste(art,(cx-art.width//2,cy-art.height//2),art)
            d.text((cx,cy+180),zh+title,font=font(27),fill='#414335',anchor='mm');d.text((cx,cy+216),'2 × 1 × 2 / '+('54格共享收纳' if kind=='cabinet' else '36格抽屉 / 逐屉指定'),font=font(20),fill='#84765e',anchor='mm')
    d.line((55,1095,1405,1095),fill='#807762',width=2);d.text((55,1140),'CHINESE FOLKLORE / 0.6.0-alpha.11',font=font(18),fill='#7b7160');d.text((1405,1140),'按实际发布模型与贴图绘制',font=font(18),fill='#7b7160',anchor='ra')
    folder=preview.ROOT/'预览图';folder.mkdir(exist_ok=True);im.save(folder/'127-木柜与药柜模型.webp',lossless=True)

if __name__=='__main__':generate()
