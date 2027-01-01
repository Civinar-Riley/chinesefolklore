"""Reference views read from the final handbell JSON and its shipped textures."""
import json
from PIL import Image, ImageDraw
import preview
from courtyard_preview import font


def generate():
    models = [json.loads((preview.ASSETS / ("models/item/escort_bell" + suffix + ".json")).read_bytes())["base"]
              for suffix in ("", "_blessed")]
    page = Image.new("RGB", (1600, 1020), "#f3efe5"); d = ImageDraw.Draw(page)
    ink, red, grey = "#293e3b", "#973f31", "#776b58"

    def label(x, y, text, size=25, color=ink, anchor="lm"):
        d.text((x, y), text, font=font(size), fill=color, anchor=anchor)

    def art(im, x, y):
        page.paste(im, (round(x-im.width/2), round(y-im.height/2)), im)

    d.rectangle((60, 43, 69, 111), red)
    label(92, 78, "赶尸铃", 48)
    label(1540, 82, "掌中铜铃  /  PROCESSION BELL", 24, red, "rm")
    for y in (144, 936):
        d.line((60, y, 1540, y), ink, 2)
    for model, x, text in zip(models, (315, 800), ("素铃 · 铜身与短红绳", "开光 · 朱砂符印")):
        art(preview.render(model, -23, 10, size=(370, 600), detail=42), x, 492)
        label(x, 850, text, 27, ink, "mm")
    d.line((1060, 189, 1060, 884), "#c5bca9", 2)
    art(preview.render(models[1], -30, -53, size=(350, 280), detail=30), 1300, 348)
    label(1300, 530, "八棱收肩 · 中空铃口", 25, ink, "mm")
    label(1300, 574, "细卷边与独立铃舌", 23, grey, "mm")
    label(1130, 670, "细木柄 · 铜箍 · 短绳结", 23, grey)
    label(1130, 716, "左右手均以柄心为握点", 23, grey)
    for x, suffix in ((1222, ""), (1380, "_blessed")):
        icon = Image.open(preview.ASSETS / ("textures/item/escort_bell"+suffix+".png")).convert("RGBA")
        art(icon.resize((96, 96), Image.Resampling.NEAREST), x, 832)
    label(60, 976, "CHINESE FOLKLORE  /  " + preview.VERSION, 19, grey)
    label(1540, 976, "按最终游戏资源绘制；双铃等比例，右侧为独立放大视图", 19, grey, "rm")
    page.save(preview.ROOT / "预览图/赶尸铃模型.webp", lossless=True)


if __name__ == "__main__":
    generate()
