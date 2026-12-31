"""Render the shipped firecracker and gong models as a small catalog plate."""
from PIL import Image,ImageDraw
from preview import render,ROOT,VERSION
from courtyard_preview import font


def generate():
    im=Image.new('RGB',(1440,720),'#f4f0e5');d=ImageDraw.Draw(im)
    d.rectangle((54,44,61,111),fill='#9d362f')
    d.text((85,53),'爆竹与铜锣',font=font(46),fill='#293d37')
    d.text((1383,80),'器物图录 / 06',font=font(24),fill='#9d362f',anchor='rm')
    d.line((54,139,1386,139),fill='#394b42',width=2)
    items=[('ground_firecracker','单个鞭炮','1 响 · 地面燃放 / 投掷'),('small_firecrackers','小挂鞭炮','4 响 · 8 个鞭炮合成'),('firecracker_string','整串鞭炮','16 响 · 8 小挂合成'),('bronze_gong','铜锣','空手或持木棍敲响')]
    for i,(model,title,desc) in enumerate(items):
        center=204+i*344
        if i:d.line((center-172,183,center-172,560),fill='#d4cbb7')
        art=render(model,25 if i<3 else 9,36 if i<3 else 15,size=(265,250),detail=45)
        ratio=min(265/art.width,250/art.height);art=art.resize((round(art.width*ratio),round(art.height*ratio)),Image.Resampling.LANCZOS)
        im.paste(art,(center-art.width//2,338-art.height//2),art)
        d.text((center,520),title,font=font(29),fill='#293d37',anchor='mm')
        d.text((center,565),desc,font=font(18),fill='#7d6b4e',anchor='mm')
    d.line((54,630,1386,630),fill='#394b42',width=2)
    d.text((54,665),'CHINESE FOLKLORE  /  ' + VERSION,font=font(19),fill='#7d6b4e')
    d.text((1386,665),'按实际方块模型与贴图绘制，各件独立缩放',font=font(18),fill='#7d6b4e',anchor='ra')
    folder=ROOT/'预览图';folder.mkdir(exist_ok=True);im.save(folder/'87-爆竹与铜锣模型.webp',lossless=True)


if __name__=='__main__':generate()
