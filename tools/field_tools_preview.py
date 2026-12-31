"""Reference sheet from the exact shipped whisk and luopan cuboids and textures."""
from PIL import Image,ImageDraw
import preview
from courtyard_preview import font

def generate():
    im=Image.new('RGB',(1400,900),'#eee9de');d=ImageDraw.Draw(im)
    d.rectangle((55,46,62,110),fill='#475956');d.text((85,48),'挥尘寻迹 · 行旅法器',font=font(41),fill='#293e3c');d.text((1344,80),'民俗器物 / 08',font=font(22),fill='#697770',anchor='rm');d.line((55,139,1345,139),fill='#617773',width=2)
    entries=[('taoist_whisk','拂尘','木柄 · 素丝 · 黄铜束箍','挥尘退邪 / 净化志怪状态'),('luopan','罗盘','桃木八角盘 · 铜圈 · 红针','寻邪 / 循已知线索寻迹')]
    for i,(name,title,caption,use) in enumerate(entries):
        cx=360+i*680;art=preview.render('field_'+name,-25,18,size=(420,405),detail=28);ratio=min(420/art.width,405/art.height);art=art.resize((round(art.width*ratio),round(art.height*ratio)),Image.Resampling.LANCZOS);im.paste(art,(cx-art.width//2,410-art.height//2),art)
        d.text((cx,664),title,font=font(35),fill='#293e3c',anchor='mm');d.text((cx,716),caption,font=font(22),fill='#82715b',anchor='mm');d.text((cx,758),use,font=font(20),fill='#62766d',anchor='mm')
    d.line((55,810,1345,810),fill='#617773',width=2);d.text((55,844),'CHINESE FOLKLORE / ' + preview.VERSION,font=font(18),fill='#7b7160');d.text((1345,844),'按游戏内模型与贴图绘制',font=font(18),fill='#7b7160',anchor='ra');folder=preview.ROOT/'预览图';folder.mkdir(exist_ok=True);im.save(folder/'109-拂尘与罗盘模型.webp',lossless=True)

if __name__=='__main__':generate()
