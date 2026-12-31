"""Reference sheet rendered from the six shipped furniture models and textures."""
from PIL import Image,ImageDraw
import preview
from courtyard_preview import font
from furniture import KINDS,WOODS

def generate():
    im=Image.new('RGB',(1560,1110),'#eee9de');d=ImageDraw.Draw(im)
    d.rectangle((55,45,63,112),fill='#654332');d.text((86,46),'一桌两席 · 方桌与座具',font=font(41),fill='#3e3e32')
    d.text((1505,80),'民俗器物 / 10',font=font(22),fill='#7a7765',anchor='rm');d.line((55,140,1505,140),fill='#807762',width=2)
    for row,(wood,zh,_) in enumerate(WOODS):
        for col,(kind,title,_) in enumerate(KINDS):
            cx=290+490*col;cy=335+398*row;art=preview.render(wood+'_'+kind+'_inventory',-29,20,size=(370,260),detail=27)
            ratio=min(370/art.width,260/art.height);art=art.resize((round(art.width*ratio),round(art.height*ratio)),Image.Resampling.LANCZOS)
            im.paste(art,(cx-art.width//2,cy-art.height//2),art)
            d.text((cx,cy+150),zh+title,font=font(27),fill='#414335',anchor='mm')
            d.text((cx,cy+194),{'square_table':'四角陈设 / 四件','bench':'横跨双格 / 两人','armchair':'两格高背 / 一人'}[kind],font=font(20),fill='#84765e',anchor='mm')
    d.line((55,1000,1505,1000),fill='#807762',width=2);d.text((55,1044),'CHINESE FOLKLORE / ' + preview.VERSION,font=font(18),fill='#7b7160')
    d.text((1505,1044),'按游戏内模型与贴图绘制',font=font(18),fill='#7b7160',anchor='ra');folder=preview.ROOT/'预览图';folder.mkdir(exist_ok=True);im.save(folder/'121-方桌与座具模型.webp',lossless=True)

if __name__=='__main__':generate()
