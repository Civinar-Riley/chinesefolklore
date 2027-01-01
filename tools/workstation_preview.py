"""Reference models read directly from the installed resources."""
from PIL import Image, ImageDraw
import preview
from courtyard_preview import font


def main():
    sheet=Image.new("RGB",(1680,850),"#f4f0e6");draw=ImageDraw.Draw(sheet)
    draw.text((65,65),"制符台与铸钱炉",font=font(42),fill="#263f40",anchor="lm")
    draw.text((1615,65),"模型与碰撞使用同一组尺寸",font=font(23),fill="#635f4e",anchor="rm")
    draw.line((65,118,1615,118),fill="#c9beaa",width=2)
    for i,(name,title,caption) in enumerate([
        ("talisman_table","制符台","底座、内缩台身与桌面逐层贴合"),
        ("coin_mint_lit","铸钱炉","保留炉身凹进与上盖高差，适配四向摆放")]):
        x=430+i*820
        art=preview.render(name,-28,22,size=(660,490),detail=40)
        sheet.paste(art,(x-art.width//2,405-art.height//2),art)
        draw.text((x,695),title,font=font(29),fill="#263f40",anchor="mm")
        draw.text((x,740),caption,font=font(21),fill="#635f4e",anchor="mm")
    draw.text((65,812),"直接读取游戏模型与贴图绘制；实机效果见另附截图",font=font(20),fill="#635f4e",anchor="lm")
    sheet.save(preview.ROOT/"预览图/229-制符台与铸钱炉模型.webp",lossless=True)


if __name__=="__main__":main()
