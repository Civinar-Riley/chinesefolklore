"""Reference sheet from the two complete shipped long-table models."""
from PIL import Image,ImageDraw
import preview
from spring_paper import font
from furniture import WOODS

def generate():
    im=Image.new('RGB',(1560,860),'#eee9de');d=ImageDraw.Draw(im)
    d.rectangle((55,45,63,112),fill='#654332');d.text((86,46),'长案陈设 · 六席藏物',font=font(41),fill='#3e3e32')
    d.text((1505,80),'民俗器物 / 14',font=font(22),fill='#7a7765',anchor='rm');d.line((55,140,1505,140),fill='#807762',width=2)
    for col,(wood,zh,_) in enumerate(WOODS):
        cx=415+730*col;cy=400;art=preview.render(wood+'_long_table_inventory',-29,21)
        ratio=min(620/art.width,340/art.height);art=art.resize((round(art.width*ratio),round(art.height*ratio)),Image.Resampling.LANCZOS)
        im.paste(art,(cx-art.width//2,cy-art.height//2),art)
        d.text((cx,625),zh+'长案',font=font(32),fill='#414335',anchor='mm')
        d.text((cx,675),'横跨两格 / 六处陈设 / 可逐件旋转',font=font(23),fill='#84765e',anchor='mm')
    d.line((55,755,1505,755),fill='#807762',width=2);d.text((55,800),'CHINESE FOLKLORE / 0.6.0-alpha.14',font=font(18),fill='#7b7160')
    d.text((1505,800),'按实际发布模型与贴图绘制',font=font(18),fill='#7b7160',anchor='ra')
    folder=preview.ROOT/'预览图';folder.mkdir(exist_ok=True);im.save(folder/'143-长案模型.webp',lossless=True)

if __name__=='__main__':generate()
