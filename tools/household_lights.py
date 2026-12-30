"""Six basic household lanterns, cut paper and a static river lantern."""
from math import sqrt
from PIL import Image, ImageDraw, ImageEnhance
from mortuary import A,D,M,V,read,write
from wildlife import T,localize,shapeless,recipe,tag

LAMPS = [('red_lantern','大红灯笼','Red Lantern'),('white_paper_lantern','白纸灯笼','White Paper Lantern'),
         ('palace_lantern','六角宫灯','Hexagonal Palace Lantern'),('shadow_lantern','走马灯','Shadow Lantern'),
         ('red_lantern_string','成串红灯笼','String of Red Lanterns')]
CUTS = [('red_papercut','红色窗花','Red Window Paper Cut'),('dragon_papercut','龙纹剪纸','Dragon Paper Cut'),
        ('phoenix_papercut','凤纹剪纸','Phoenix Paper Cut'),('fish_papercut','鱼纹剪纸','Fish Paper Cut')]
B=M+'block/'

def box(bounds,texture='frame',uv=None):
    face=dict(texture='#'+texture)
    if uv is not None:face['uv']=uv
    return dict(**{'from':bounds[:3],'to':bounds[3:]},faces={s:face.copy() for s in ['up','down','north','east','south','west']})

def model(name,elements,textures):
    write(A/f'models/block/{name}.json',dict(parent=V+'block/block',render_type=V+'cutout',
        textures=dict(particle=textures.get('paper',textures['frame']),**textures),elements=elements))

def textures():
    folder=T/'block';folder.mkdir(parents=True,exist_ok=True)
    for name,color in [('lantern_frame',(73,39,29)),('lantern_gold',(213,154,52)),('lantern_tassel',(161,29,35)),('river_wax',(255,237,163))]:
        im=Image.new('RGB',(16,16),color);d=ImageDraw.Draw(im)
        for y in range(16):
            for x in range(16):
                f=((x*13+y*7)%9)-4
                d.point((x,y),tuple(max(0,min(255,c+f)) for c in color))
        im.save(folder/(name+'.png'))
    for kind,color in [('red',(222,64,38)),('white',(245,232,194)),('palace',(251,214,139)),('shadow',(245,203,121))]:
        im=Image.new('RGB',(32,32),color);d=ImageDraw.Draw(im)
        for y in range(32):
            for x in range(32):
                f=((x*13+y*7)%7)-3
                d.point((x,y),tuple(max(0,min(255,c+f)) for c in color))
        if kind in ('red','white'):
            for x in [3,10,21,28]:d.line((x,0,x,31),fill=(180,44,30) if kind=='red' else (213,200,166))
            for y in [3,28]:d.line((0,y,31,y),fill=(244,166,67) if kind=='red' else (153,126,85))
        else:
            d.rectangle((2,2,29,29),outline=(126,64,35));d.line((2,5,29,5),fill=(174,100,45));d.line((2,26,29,26),fill=(174,100,45))
            if kind=='palace':
                for x,y in [(12,12),(18,12),(10,17),(20,17),(15,20)]: d.ellipse((x-3,y-3,x+3,y+3),fill=(195,64,49))
                d.rectangle((14,13,17,16),fill=(245,178,69));d.line((16,22,16,26),fill=(63,104,70),width=2)
                d.line((11,24,16,26,22,22),fill=(63,104,70),width=2)
            else:
                # A static horse-and-cloud silhouette, with readable negative space.
                c=(65,40,33)
                d.polygon([(6,15),(10,11),(18,12),(21,8),(25,9),(27,13),(23,14),(22,19),(12,20),(9,17)],fill=c)
                d.line((12,18,11,24,8,24),fill=c,width=2);d.line((19,18,22,24,25,24),fill=c,width=2)
                d.line((8,14,4,11,3,14),fill=c,width=2);d.point((24,11),fill=color)
            # Draw the rails into the silk, including small return corners and a narrow gilded rim.
            frame,ink,brass,shine='#53261d','#8d3623','#dc8d30','#ffe397'
            for y,c in enumerate((frame,brass,shine,ink)):
                d.line((0,y,31,y),fill=c);d.line((0,31-y,31,31-y),fill=c)
            for x,c in enumerate((frame,ink,brass)):
                d.line((x,0,x,31),fill=c);d.line((31-x,0,31-x,31),fill=c)
            for x,sx in [(3,1),(28,-1)]:
                for y,sy in [(4,1),(27,-1)]:
                    d.line([(x,y+4*sy),(x,y),(x+6*sx,y),(x+6*sx,y+2*sy),(x+3*sx,y+2*sy)],fill=ink)
                    d.point((x+sx,y+sy),fill=brass)
        im.save(folder/f'lantern_{kind}_on.png')
        ImageEnhance.Brightness(ImageEnhance.Color(im).enhance(.72)).enhance(.53).save(folder/f'lantern_{kind}_off.png')
    for name,_,_ in CUTS:
        im=Image.new('RGBA',(32,32));d=ImageDraw.Draw(im);c=(193,34,40,255)
        d.polygon([(16,1),(30,16),(16,30),(1,16)],outline=c,width=2)
        if name=='red_papercut':
            for x,y in [(16,9),(23,16),(16,23),(9,16)]:d.ellipse((x-4,y-4,x+4,y+4),outline=c,width=2)
            d.rectangle((13,13,19,19),outline=c,width=2)
        elif name=='dragon_papercut':
            d.line([(8,22),(8,17),(22,17),(22,11),(17,9),(13,11),(14,14)],fill=c,width=3)
            d.line([(11,20),(15,23),(19,21),(22,23)],fill=c,width=2)
            d.polygon([(20,9),(19,6),(23,8),(25,11),(22,12)],fill=c);d.point((22,10),fill=(0,0,0,0))
            d.line([(9,15),(7,11),(11,12)],fill=c,width=2)
        elif name=='phoenix_papercut':
            d.line([(10,24),(18,15),(19,10),(23,8)],fill=c,width=2)
            d.polygon([(18,15),(9,8),(11,16),(6,19),(16,18)],fill=c)
            for i in range(3):d.line([(16,18),(18+i*3,24-i),(12+i*2,26)],fill=c,width=2)
        else:
            d.polygon([(8,16),(15,10),(23,16),(15,22)],outline=c,width=2)
            d.polygon([(21,16),(26,12),(26,20)],fill=c);d.ellipse((10,14,13,17),fill=c)
            d.line((16,12,16,20),fill=c);d.line((18,14,18,18),fill=c)
        im.save(folder/(name+'.png'))

def red_parts(small=False, y=0):
    if small:
        return [box([5,y+1,5,11,y+4,11],'paper'),box([6,y,6,10,y+1,10],'gold'),box([6,y+4,6,10,y+5,10],'gold')]
    return [box([3,5,3,13,12,13],'paper'),box([2,6,4,14,11,12],'paper'),box([4,6,2,12,11,14],'paper'),
            box([4,4,4,12,5,12],'gold'),box([4,12,4,12,13,12],'gold'),box([6,3,6,10,4,10],'gold'),
            box([6,13,6,10,14,10],'gold'),box([7,14,7,9,16,9]),box([7,0,7,9,3,9],'tassel')]

def hex_parts():
    # Six true facets. Use the full artwork on each outer face instead of cropping it to block UVs.
    panels=[(8,4,0,4),(8,12,0,4),(4,6,45,sqrt(32)),(12,6,-45,sqrt(32)),(4,10,-45,sqrt(32)),(12,10,45,sqrt(32))]
    parts=[]
    for x,z,angle,length in panels:
        panel=box([x-length/2,3.5,z-.22,x+length/2,12.5,z+.22],'frame')
        for side in ('north','south'):
            panel['faces'][side]=dict(texture='#paper',uv=[0,0,16,16])
        if angle:panel['rotation']=dict(origin=[x,8,z],axis='y',angle=angle)
        parts.append(panel)
    # The two braces meet both flat faces, the top hanger and the lower tassel.
    parts.extend([box([6,12,4,10,13,12],'gold'),box([6,3,4,10,4,12],'gold'),
                  box([7,13,7,9,16,9]),box([7,0,7,9,3,9],'tassel')])
    return parts

def lantern_state(name, lit_model=None):
    layers=[dict(when={'OR':[{'powered':'true'},{'manual':'true'}]},apply=dict(model=B+(lit_model or name))),
            dict(when={'powered':'false','manual':'false'},apply=dict(model=B+name+'_off'))]
    for i,side in enumerate(('north','east','south','west')):
        mount=dict(model=B+'peach_lantern_mount')
        if i: mount['y']=i*90
        layers.append(dict(when=dict(support=side),apply=mount))
    layers.append(dict(when=dict(support='beam'),apply=dict(model=B+'garden_hook')))
    write(A/f'blockstates/{name}.json',dict(multipart=layers))

def models():
    lantern_state('peach_lantern')
    for name,_,_ in LAMPS:
        kind='red' if name in ('red_lantern','red_lantern_string') else 'white' if name=='white_paper_lantern' else 'palace' if name=='palace_lantern' else 'shadow'
        if name=='red_lantern':parts=red_parts()
        elif name=='red_lantern_string':parts=[box([7.5,0,7.5,8.5,16,8.5],'tassel')]+sum([red_parts(True,y) for y in [1,6,11]],[])
        elif name=='white_paper_lantern':
            parts=[box([5,4,5,11,13,11],'paper'),box([4,3,4,12,4,12]),box([4,13,4,12,14,12]),box([7,14,7,9,16,9]),box([7,0,7,9,3,9],'tassel')]
            parts.extend(box([x,4,z,x+.6,13,z+.6]) for x,z in [(4.7,4.7),(10.7,4.7),(4.7,10.7),(10.7,10.7)])
        else:parts=hex_parts()
        for on in [True,False]:
            model(name if on else name+'_off',parts,dict(frame=B+'lantern_frame',paper=B+f'lantern_{kind}_'+('on' if on else 'off'),gold=B+'lantern_gold',tassel=B+'lantern_tassel'))
        lantern_state(name)
        write(A/f'models/item/{name}.json',dict(parent=B+name))
    for name,_,_ in CUTS:
        model(name,[box([1,1,15.8,15,15,15.9],'paper',[0,0,16,16])],dict(frame=B+'lantern_frame',paper=B+name))
        write(A/f'blockstates/{name}.json',dict(variants={'facing='+d:dict(model=B+name,**({'y':i*90} if i else {})) for i,d in enumerate(['north','east','south','west'])}))
        write(A/f'models/item/{name}.json',dict(parent=V+'item/generated',textures=dict(layer0=B+name)))
    model('river_lantern',[box([2,0,2,14,.8,14]),box([2,.8,2,3,2,14],'gold'),box([13,.8,2,14,2,14],'gold'),
            box([3,.8,2,13,2,3],'gold'),box([3,.8,13,13,2,14],'gold'),box([5,.8,5,11,2.3,11],'paper'),
            box([6.5,2.3,6.5,9.5,5.5,9.5],'wax'),box([7.25,5.5,7.25,8.75,7,8.75],'paper')],
            dict(frame=B+'lantern_tassel',gold=B+'lantern_gold',paper=B+'paper_lit',wax=B+'river_wax'))
    write(A/'blockstates/river_lantern.json',dict(variants={'':dict(model=B+'river_lantern')}))
    write(A/'models/item/river_lantern.json',dict(parent=B+'river_lantern'))

def resources():
    all_blocks=LAMPS+CUTS+[('river_lantern','普通河灯','River Lantern')]
    localize({'block.'+name:(zh,en) for name,zh,en in all_blocks})
    for name,_,_ in all_blocks:
        write(D/f'loot_table/blocks/{name}.json',dict(type=V+'block',pools=[dict(rolls=1,entries=[dict(type=V+'item',name=M+name)])],functions=[dict(function=V+'explosion_decay')]))
    tag('block','mineable/axe',[n for n,_,_ in LAMPS])
    for name,color in [('red_lantern','red'),('white_paper_lantern','white')]:
        shapeless(name,2,[V+'paper']*4+[V+'stick']*2+[V+'torch',V+color+'_dye'])
    shapeless('palace_lantern',1,[V+'paper']*2+['#minecraft:planks']*4+[V+'gold_nugget']*2+[V+'lantern'])
    shapeless('shadow_lantern',1,[M+'palace_lantern']+['#chinese_folklore:papercuts']*2)
    shapeless('red_lantern_string',1,[M+'red_lantern']*3+[M+'red_cord'])
    shapeless('red_papercut',4,[V+'paper',V+'red_dye'])
    shapeless('river_lantern',3,[V+'paper']*4+['#minecraft:planks',V+'torch'])
    write(D/'tags/item/papercuts.json',dict(replace=False,values=[M+n for n,_,_ in CUTS]))
    for source,_,_ in CUTS:
        for target,_,_ in CUTS:
            if source!=target:recipe(target+'_from_'+source,dict(type=V+'stonecutting',ingredient=dict(item=M+source),result=dict(id=M+target,count=1)),M+source)

def guide():
    for locale,zh in [('zh_cn',True),('en_us',False)]:
        pages=[dict(type='patchouli:text',text=('七款灯笼都能挂在墙上、天花板下或横梁底面。普通梁和雕花梁会自动加挂钩。$(br2)放下就亮，空手右键开关。红石通电时强制点亮，断电后恢复原来的开关状态。无需燃料。' if zh else 'Hang any of the seven lanterns on a wall, ceiling or beam. Plain and carved beams add a hook.$(br2)They start lit. Use an empty hand to toggle. Redstone forces them on until power ends, then restores your setting.'))]
        pages += [dict(type='patchouli:crafting',recipe=M+a,recipe2=M+b) for a,b in [('peach_lantern','red_lantern'),('white_paper_lantern','palace_lantern'),('shadow_lantern','red_lantern_string'),('red_papercut','river_lantern')]]
        pages += [dict(type='patchouli:text',text=('窗花可贴在坚固墙面、玻璃、玻璃板与木窗格上。切石机可在四种剪纸之间无损转换，两片任意剪纸配一盏六角宫灯制作走马灯。图案为静态剪影。$(br2)手持普通河灯，对静水水面右键放出。河灯静浮发光，不会漂走；撤去承托水面只掉落自身一次。普通河灯亮度为 12。' if zh else 'Attach cut paper to solid walls, glass, panes or wooden lattice. Stonecutters swap all four designs one for one. Combine any two cuts with a palace lantern for a static shadow lantern.$(br2)Use a river lantern on still water. It stays in place and shines at light level 12. Removing its supporting water drops it once.'))]
        write(A/'patchouli_books/minsu_zhiguai'/locale/'entries/household_lights.json',dict(name='灯火与剪纸' if zh else 'Lanterns and Cut Paper',category=M+'basics',icon=M+'red_lantern',sortnum=20,pages=pages))

def generate():
    textures();models();resources();guide()

if __name__=='__main__':generate()
