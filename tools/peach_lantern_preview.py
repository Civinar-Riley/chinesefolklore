"""Reference sheet rendered from the shipped peach lantern models and atlas textures."""
from PIL import Image, ImageDraw
import preview
from courtyard_preview import font


def generate():
    page=Image.new('RGB',(1600,1060),'#f3efe6')
    d=ImageDraw.Draw(page)
    ink,muted,red,line='#283d38','#786b55','#9a4933','#c8bdab'
    def label(x,y,text,size=24,color=ink,anchor='lm'):
        d.text((x,y),text,font=font(size),fill=color,anchor=anchor)
    def art(model,x,y,size,yaw=-26,pitch=12,layers=()):
        im=preview.render(model,yaw,pitch,extra_layers=layers,size=size,detail=45)
        page.paste(im,(round(x-im.width/2),round(y-im.height/2)),im)
    d.rectangle((60,46,69,110),red)
    label(92,78,'桃木灯笼',48)
    label(1540,82,'四方纱灯  /  PEACHWOOD LANTERN',23,red,'rm')
    for y in (145,970):d.line((60,y,1540,y),ink,2)
    art('peach_lantern',335,500,(470,610))
    label(335,851,'点亮 · 桃花回纹与暖色纱面',27,anchor='mm')
    art('peach_lantern_off',875,500,(440,610),yaw=25)
    label(875,851,'熄灭 · 保留纸纹与木色',27,anchor='mm')
    d.line((1150,190,1150,908),line,2)
    art('peach_lantern',1350,387,(280,355),yaw=-30,pitch=21,layers=('garden_hook',))
    label(1350,637,'叠层灯帽 · 细柱铜箍',23,anchor='mm')
    label(1350,682,'短红穗 · 梁下铜钩',23,muted,'mm')
    label(1350,770,'52 个四边形面',25,red,'mm')
    label(1350,814,'64 × 64 小贴图',23,muted,'mm')
    label(1350,857,'静态方块模型',23,muted,'mm')
    label(60,1013,'CHINESE FOLKLORE  /  '+preview.VERSION,19,muted)
    label(1540,1013,'按最终游戏模型与贴图绘制；右侧挂钩视图独立缩放',19,muted,'rm')
    page.save(preview.ROOT/'预览图/桃木灯笼模型.webp',lossless=True)


if __name__=='__main__':generate()
