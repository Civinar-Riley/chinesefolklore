"""Final reference sheet rendered from the shipped Zhongyuan block models."""
from PIL import Image,ImageDraw
import preview
from spring_paper import font

def generate():
    im=Image.new('RGB',(1400,820),'#eeeae0');d=ImageDraw.Draw(im)
    d.rectangle((54,45,61,108),fill='#41666a');d.text((84,47),'灯照归途 · 中元',font=font(42),fill='#293f47');d.text((1344,78),'民俗器物 / 07',font=font(23),fill='#627777',anchor='rm');d.line((54,138,1346,138),fill='#415e62',width=2)
    entries=[('river_lantern','普通河灯','纸灯初渡 · 首次开场可用'),('lotus_river_lantern','莲花河灯','莲瓣承烛 · 成功奖励两盏'),('zhongyuan_tablet','中元专属牌位','金边乌木 · 魂归故里')]
    for i,(name,title,caption) in enumerate(entries):
        cx=248+i*450;art=preview.render(name,-28,21);ratio=min(320/art.width,360/art.height);art=art.resize((round(art.width*ratio),round(art.height*ratio)),Image.Resampling.LANCZOS);im.paste(art,(cx-art.width//2,400-art.height//2),art)
        d.text((cx,626),title,font=font(31),fill='#293f47',anchor='mm');d.text((cx,678),caption,font=font(20),fill='#7b7160',anchor='mm')
    d.line((54,735,1346,735),fill='#415e62',width=2);d.text((54,766),'CHINESE FOLKLORE / 0.6.0-alpha.7',font=font(18),fill='#7b7160');d.text((1346,766),'按实际发布模型与贴图绘制',font=font(18),fill='#7b7160',anchor='ra');folder=preview.ROOT/'预览图';folder.mkdir(exist_ok=True);im.save(folder/'103-中元河灯与牌位模型.webp',lossless=True)

if __name__=='__main__':generate()
