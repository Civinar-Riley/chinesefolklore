"""Shipped plaque model with the project's original pixel lettering atlas."""
from PIL import Image, ImageDraw, ImageFont
import preview
from entrance_plaques import CHARS


def caption(image,xy,text,scale=2,center=False):
    font=ImageFont.load_default();box=font.getbbox(text)
    stamp=Image.new('RGBA',(box[2]+2,box[3]+2));ImageDraw.Draw(stamp).text((0,0),text,font=font,fill='#65513c')
    stamp=stamp.resize((stamp.width*scale,stamp.height*scale),Image.Resampling.NEAREST)
    x,y=xy
    if center:x-=stamp.width//2
    image.paste(stamp,(x,y),stamp)


def generate():
    image=Image.new('RGB',(1560,670),'#eee9de');draw=ImageDraw.Draw(image)
    draw.rectangle((55,44,63,109),fill='#65503a')
    caption(image,(85,49),'ENTRANCE PLAQUES',3)
    draw.line((55,135,1505,135),fill='#807762',width=2)
    plaque=preview.render('wooden_plaque',0,0,size=(390,225))
    plaque=plaque.resize((390,round(plaque.height*390/plaque.width)),Image.Resampling.LANCZOS)
    atlas=Image.open(preview.ASSETS/'textures/font/entrance_pixel.png').convert('RGBA')
    for i,(text,label) in enumerate((('义庄','MORTUARY / 6 LAYOUTS'),('道观','TAOIST TEMPLE'),('土地庙','EARTH SHRINE'))):
        x=285+i*495;y=318
        image.paste(plaque,(x-plaque.width//2,y-plaque.height//2),plaque)
        scale=7 if len(text)==2 else 6
        lettering=Image.new('RGBA',(len(text)*16,16))
        for j,char in enumerate(text):
            mask=atlas.crop((CHARS.index(char)*16,0,(CHARS.index(char)+1)*16,16)).getchannel('A')
            glyph=Image.new('RGBA',(16,16),'#87501c');glyph.putalpha(mask);lettering.paste(glyph,(j*16,0),glyph)
        lettering=lettering.resize((lettering.width*scale,lettering.height*scale),Image.Resampling.NEAREST)
        image.paste(lettering,(x-lettering.width//2,y-lettering.height//2),lettering)
        caption(image,(x,487),label,2,True)
    draw.line((55,566,1505,566),fill='#807762',width=2)
    caption(image,(55,600),'PROJECT MODEL + ORIGINAL PIXEL GLYPHS / NO EXTERNAL FONT FILES',2)
    destination=preview.ROOT/'预览图/门头题字牌匾模型.webp'
    image.save(destination,lossless=True)
    print(destination)


if __name__=='__main__':
    generate()
