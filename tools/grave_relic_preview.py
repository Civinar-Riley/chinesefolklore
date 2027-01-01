"""A final plate rendered from the installed relic models and textures."""
from PIL import Image,ImageDraw,ImageOps
import preview
from courtyard_preview import font


def generate():
    im=Image.new('RGB',(1680,1220),'#f0ebde');d=ImageDraw.Draw(im)
    d.rectangle((54,44,63,112),fill='#496c60');d.text((88,50),'墓中旧事 · 遗物与六种收藏',font=font(42),fill='#293f38')
    d.text((1626,92),'民俗器物 / 墓地探索',font=font(22),fill='#8a6847',anchor='rm');d.line((54,145,1626,145),fill='#547568',width=2)
    def model(name,cx,cy,w,h):
        art=preview.render(name,-27,20,size=(w,h),detail=40);art=ImageOps.contain(art,(w,h),Image.Resampling.LANCZOS);im.paste(art,(cx-art.width//2,cy-art.height//2),art)
    for i,(name,title,caption) in enumerate([('soul_guiding_lamp','引魂灯','显形后引魂 · 每支香六十秒有效时间'),('spirit_lot_tube','问灵签筒','循迹问灵 · 同一阶段提示可免费重看')]):
        cx=445+i*790;model(name,cx,328,365,260);d.text((cx,510),title,font=font(31),fill='#293f38',anchor='mm');d.text((cx,553),caption,font=font(22),fill='#7a6b50',anchor='mm')
    d.line((54,602,1626,602),fill='#c3b79c',width=2)
    entries=[('epitaph_rubbing','墓志拓片'),('grave_paper_effigy','守墓纸偶'),('tomb_beast','镇墓兽摆件')]
    for row,route in enumerate(('reposed','plundered')):
        cy=753+row*246;d.text((70,cy),('安魂','破禁')[row],font=font(27),fill=('#456f5b','#98764b')[row],anchor='lm')
        for col,(name,title) in enumerate(entries):
            cx=370+col*520;model(name+'_'+route,cx,cy,285,170);d.text((cx,cy+105),title,font=font(24),fill='#4e5141',anchor='mm')
    d.line((54,1148,1626,1148),fill='#547568',width=2);d.text((54,1180),'CHINESE FOLKLORE / '+preview.VERSION,font=font(18),fill='#746d57');d.text((1626,1180),'按游戏模型与贴图绘制 · 各件独立缩放',font=font(18),fill='#746d57',anchor='ra')
    folder=preview.ROOT/'预览图';folder.mkdir(exist_ok=True);im.save(folder/'墓地遗物与六种收藏.webp',lossless=True)


if __name__=='__main__':generate()
