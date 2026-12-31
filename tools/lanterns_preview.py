"""Catalogue of the seven lanterns, using the installed multipart model layers."""
from PIL import Image, ImageDraw
from courtyard_preview import font
import preview


LAMPS = [('peach_lantern',15), ('red_lantern',15), ('white_paper_lantern',12),
         ('palace_lantern',15), ('shadow_lantern',14), ('red_lantern_string',15), ('nian_lantern',15)]


def generate():
    paper, ink, grey, red, rule = '#f0ede4', '#233f41', '#566965', '#a44932', '#abad9e'
    sheet = Image.new('RGB', (1856,1060), paper)
    d = ImageDraw.Draw(sheet)

    def label(x,y,text,size,color=ink,anchor='mm'):
        d.text((x,y),text,font=font(size),anchor=anchor,fill=color)

    d.rectangle((60,45,69,108),fill=red)
    label(91,74,'梁下与墙前',46,anchor='lm')
    label(1796,78,'民俗器物  /  21',22,grey,'rm')
    for y in (140,966):
        d.line((60,y,1796,y),fill=rule,width=2)
    label(60,184,'梁下点灯',25,red,'lm')
    label(1796,184,'普通梁与雕花梁共用铜钩',21,grey,'rm')
    label(60,610,'壁挂熄灯',25,red,'lm')
    label(1796,610,'四向墙面共用桃木支架',21,grey,'rm')

    for i,(name,light) in enumerate(LAMPS):
        x = 184 + 248*i
        if i:
            for top,bottom in ((225,541),(655,919)):
                d.line((x-124,top,x-124,bottom),fill='#cdc9b9')
        lit = name+'_on' if name=='nian_lantern' else name
        for key,layer,angle,pitch,cy in [(lit,'garden_hook',16,9,351),
                                         (name+'_off','peach_lantern_mount',116,19,788)]:
            art = preview.render(key,angle,pitch,extra_layers=(layer,),size=(206,240),detail=29)
            scale = min(206/art.width,240/art.height)
            art = art.resize(tuple(round(n*scale) for n in art.size),Image.Resampling.LANCZOS)
            sheet.paste(art,(x-art.width//2,cy-art.height//2),art)
        label(x,505,preview.NAMES['block.chinese_folklore.'+name],26)
        label(x,547,f'亮度  {light}',20,grey)

    label(60,1010,'CHINESE FOLKLORE   /   ' + preview.VERSION,18,grey,'lm')
    label(1796,1010,'按游戏内模型与贴图绘制',19,grey,'rm')
    folder = preview.ROOT/'预览图'
    folder.mkdir(exist_ok=True)
    sheet.save(folder/'186-七款灯笼模型.webp',lossless=True)


if __name__=='__main__':
    generate()
