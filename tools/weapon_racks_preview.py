"""Reference sheet using all six shipped weapon-rack models and textures."""
from PIL import Image,ImageDraw
import preview
from spring_paper import font
from weapon_racks import KINDS

def generate():
    im=Image.new('RGB',(1560,1110),'#eee9de');d=ImageDraw.Draw(im)
    d.rectangle((55,45,63,112),fill='#654332');d.text((86,46),'藏锋有处 · 刀剑陈设',font=font(41),fill='#3e3e32');d.text((1505,80),'民俗器物 / 09',font=font(22),fill='#7a7765',anchor='rm');d.line((55,140,1505,140),fill='#807762',width=2)
    for row,(wood,zh) in enumerate([('peach','桃木'),('dark_oak','深色橡木')]):
        for col,(kind,title,_) in enumerate(KINDS):
            cx=290+490*col;cy=335+398*row;art=preview.render(wood+'_'+kind+'_weapon_rack_inventory',-27,17)
            ratio=min(370/art.width,260/art.height);art=art.resize((round(art.width*ratio),round(art.height*ratio)),Image.Resampling.LANCZOS);im.paste(art,(cx-art.width//2,cy-art.height//2),art)
            d.text((cx,cy+150),zh+title,font=font(27),fill='#414335',anchor='mm');d.text((cx,cy+194),{'horizontal':'上下两层 / 两把','upright':'双格高 / 四把','wall':'实墙悬挂 / 一把'}[kind],font=font(20),fill='#84765e',anchor='mm')
    d.line((55,1000,1505,1000),fill='#807762',width=2);d.text((55,1044),'CHINESE FOLKLORE / 0.6.0-alpha.9',font=font(18),fill='#7b7160');d.text((1505,1044),'按实际发布模型与贴图绘制',font=font(18),fill='#7b7160',anchor='ra');folder=preview.ROOT/'预览图';folder.mkdir(exist_ok=True);im.save(folder/'115-刀剑架模型.webp',lossless=True)

if __name__=='__main__':generate()
