"""Reference sheet rendered from the shipped wall-decoration models and textures."""
from PIL import Image,ImageDraw
import preview
from spring_paper import font

def generate():
    im=Image.new('RGB',(1560,910),'#eee9de');d=ImageDraw.Draw(im)
    d.rectangle((55,45,63,112),fill='#65503a');d.text((86,46),'墙上书画 · 为小院题名',font=font(41),fill='#3e3e32')
    d.text((1505,80),'民俗器物 / 15',font=font(22),fill='#7a7765',anchor='rm');d.line((55,140,1505,140),fill='#807762',width=2)
    entries=[('calligraphy_scroll_0','山居'),('calligraphy_scroll_1','清竹'),('calligraphy_scroll_2','静心'),('taiji_bagua_chart','太极八卦图'),('wooden_plaque','题字牌匾')]
    for i,(model,title) in enumerate(entries):
        cx=195+i*292;cy=395;art=preview.render(model,-8,5)
        ratio=min(230/art.width,370/art.height);art=art.resize((round(art.width*ratio),round(art.height*ratio)),Image.Resampling.LANCZOS)
        im.paste(art,(cx-art.width//2,cy-art.height//2),art)
        d.text((cx,650),title,font=font(28),fill='#414335',anchor='mm')
    d.text((780,724),'三种字画款式 / 四向墙面放置 / 牌匾八字题名与蜜脾封存',font=font(24),fill='#84765e',anchor='mm')
    d.line((55,795,1505,795),fill='#807762',width=2);d.text((55,846),'CHINESE FOLKLORE / 0.6.0-alpha.15',font=font(18),fill='#7b7160')
    d.text((1505,846),'按实际发布模型与贴图绘制；牌匾文字在游戏中显示',font=font(18),fill='#7b7160',anchor='ra')
    folder=preview.ROOT/'预览图';folder.mkdir(exist_ok=True);im.save(folder/'149-字画与牌匾模型.webp',lossless=True)

if __name__=='__main__':generate()
