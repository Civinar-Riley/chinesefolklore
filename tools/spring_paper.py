"""Spring couplet kits, editable wall strips, preset glyphs and reversible wall Fu."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
from mortuary import A,D,M,V,write
from wildlife import T,localize,shapeless,recipe
from household_lights import model,box

PAPERS=[('spring_couplet_upper','春联·上联','Spring Couplet: First Line'),
        ('spring_couplet_lower','春联·下联','Spring Couplet: Second Line'),
        ('spring_couplet_header','春联·横批','Spring Couplet: Header')]
PRESETS=[['春风送暖千家乐','瑞气盈门万事兴','阖家平安'],['岁岁平安添百福','年年如意纳千祥','福满人间'],['桃符护宅迎新岁','灯火盈庭报好春','迎春纳福']]
FUS=[('fu_paper','福字','Fu Paper'),('inverted_fu_paper','倒福','Inverted Fu Paper')]
B=M+'block/'

def font(size):
    path=Path('/usr/share/fonts/opentype/noto/NotoSerifCJK-Bold.ttc')
    if not path.exists():raise FileNotFoundError('Noto Serif CJK Bold is required to regenerate spring paper artwork')
    return ImageFont.truetype(str(path),size,index=2)

def paper(size):
    im=Image.new('RGBA',size,(164,29,39,255));d=ImageDraw.Draw(im)
    w,h=size
    for y in range(h):
        for x in range(w):
            n=(x*13+y*7)%9-4;d.point((x,y),fill=(164+n,29+n//2,39+n//2,255))
    d.rectangle((1,1,w-2,h-2),outline=(215,161,72,255),width=1)
    return im

def lettering(im,text,vertical):
    d=ImageDraw.Draw(im);w,h=im.size
    size=min(w-6,(h-8)//len(text)) if vertical else min(h-5,(w-8)//len(text))
    f=font(max(6,size))
    if vertical:
        step=(h-8)/len(text)
        for i,c in enumerate(text):d.text((w/2,4+step*(i+.5)),c,font=f,anchor='mm',fill='#f3cb78')
    else:d.text((w/2,h/2),text,font=f,anchor='mm',fill='#f3cb78')
    return im

def artwork():
    (T/'block').mkdir(parents=True,exist_ok=True);(T/'item').mkdir(parents=True,exist_ok=True)
    for horizontal in [False,True]:
        for second in [False,True]:
            im=paper((64,24) if horizontal else (32,64))
            # The joint is unbordered so the two blocks read as one sheet.
            d=ImageDraw.Draw(im);w,h=im.size
            if horizontal:
                for x in [1,w-2]:d.line((x,2,x,h-3),fill=(164,29,39,255))
            else:
                edge=h-2 if second else 1
                d.line((2,edge,w-3,edge),fill=(164,29,39,255))
            im.save(T/'block'/(('couplet_header' if horizontal else 'couplet_strip'+str(int(second)))+'.png'))
    for kind,(name,_,_) in enumerate(PAPERS):
        lettering(paper((128,32) if kind==2 else (48,128)),PRESETS[0][kind],kind!=2).save(T/f'item/{name}.png')
    im=Image.new('RGBA',(64,64));d=ImageDraw.Draw(im)
    for x,y in [(10,8),(24,8),(38,8)]:d.rectangle((x,y,x+12,y+46),fill='#aa2630',outline='#e6b567')
    d.line((8,31,54,31),fill='#f3cb78',width=4);d.polygon([(31,24),(37,30),(31,37),(25,30)],fill='#f3cb78')
    im.save(T/'item/spring_couplet_set.png')
    im=Image.new('RGBA',(64,64));red=lettering(paper((43,43)),'福',False).rotate(45,resample=Image.Resampling.BICUBIC,expand=True)
    im.alpha_composite(red,((64-red.width)//2,(64-red.height)//2));im.save(T/'block/fu_paper.png');im.rotate(180).save(T/'block/inverted_fu_paper.png')
    chars=''.join(dict.fromkeys(''.join(''.join(p) for p in PRESETS)))
    rows=[chars[i:i+16].ljust(16,'\0') for i in range(0,len(chars),16)]
    im=Image.new('RGBA',(16*32,len(rows)*32));d=ImageDraw.Draw(im);f=font(29)
    for y,row in enumerate(rows):
        for x,c in enumerate(row):
            if c!='\0':d.text((x*32+16,y*32+16),c,font=f,anchor='mm',fill='white')
    (T/'font').mkdir(exist_ok=True);im.save(T/'font/couplet_script.png')
    write(A/'font/couplet_script.json',dict(providers=[dict(type='bitmap',file=M+'font/couplet_script.png',ascent=8,height=9,chars=rows)]))

def resources():
    localize({'block.'+n:(zh,en) for n,zh,en in PAPERS+FUS}|{'item.spring_couplet_set':('春联套件','Spring Couplet Set')})
    localize({'spring.'+key:(zh,en) for key,zh,en in [
        ('kit_full','背包空间不足，春联套件保持完整','Not enough inventory space; the set stays intact'),
        ('kit_contents','内含上联、下联、横批各一件','Contains a first line, second line and header'),
        ('kit_use','右键拆出整套，需能收下三件','Use to unpack all three pieces at once'),
        ('editable','空手右键改字；蜜脾封存后不可修改','Use empty-handed to edit; honeycomb seals the writing'),
        ('waxed','春联已封存，文字不可修改','This couplet is sealed; its writing cannot be changed'),
        ('changed','春联已变化或无法编辑，请重新查看','The couplet changed or is no longer editable; open it again'),
        ('title','春联题字','Write a Spring Couplet'),('input','春联文字','Couplet text'),
        ('preset','样式 %s','Style %s'),('gold','字色：金字','Ink: gold'),('black','字色：黑字','Ink: black'),
        ('save','保存题字','Save Writing'),('cancel','取消','Cancel'),
        ('header_limit','横批最多 6 字，文字水平排列','Header: up to 6 characters, arranged horizontally'),
        ('strip_limit','上、下联最多 11 字，文字竖排','Line: up to 11 characters, arranged vertically'),
        ('count','已写 %s / %s 字','%s / %s characters'),
        ('edit_tip','选内置样式或自填文字。改字与换色均不耗材料。','Choose a preset or write your own. Editing and changing ink are free.'),
        ('wax_tip','保存后可用蜜脾封存。拆下会保留文字、字色与封存状态。','Use honeycomb after saving to seal it. Breaking preserves the writing, ink and seal.')
    ]})
    for name,_,_ in PAPERS:
        horizontal=name.endswith('header')
        for second in [False,True]:
            texture=B+('couplet_header' if horizontal else 'couplet_strip'+str(int(second)))
            part=name+('_second' if second else '')
            bounds=[0,5,15.5,16,11,16] if horizontal else [4,0,15.5,12,16,16]
            model(part,[box(bounds,'paper',[0,0,16,16])],dict(frame=texture,paper=texture))
        write(A/f'blockstates/{name}.json',dict(variants={f'facing={direction},second={str(second).lower()}':dict(model=B+name+('_second' if second else ''),**({'y':i*90} if i else {})) for i,direction in enumerate(['north','east','south','west']) for second in [False,True]}))
        write(A/f'models/item/{name}.json',dict(parent=V+'item/generated',textures=dict(layer0=M+'item/'+name)))
        # The block releases its component-bearing item exactly once from its first half.
        write(D/f'loot_table/blocks/{name}.json',dict(type=V+'block',pools=[]))
    write(A/'models/item/spring_couplet_set.json',dict(parent=V+'item/generated',textures=dict(layer0=M+'item/spring_couplet_set')))
    for name,_,_ in FUS:
        texture=B+name;model(name,[box([1,1,15.8,15,15,15.9],'paper',[0,0,16,16])],dict(frame=texture,paper=texture))
        write(A/f'blockstates/{name}.json',dict(variants={'facing='+d:dict(model=B+name,**({'y':i*90} if i else {})) for i,d in enumerate(['north','east','south','west'])}))
        write(A/f'models/item/{name}.json',dict(parent=V+'item/generated',textures=dict(layer0=texture)))
        write(D/f'loot_table/blocks/{name}.json',dict(type=V+'block',pools=[dict(rolls=1,entries=[dict(type=V+'item',name=M+name)])],functions=[dict(function=V+'explosion_decay')]))
    shapeless('spring_couplet_set',1,[V+'paper']*3+[V+'red_dye',V+'ink_sac'])
    shapeless('fu_paper',2,[V+'paper',V+'red_dye',V+'ink_sac'])
    shapeless('inverted_fu_paper',1,[M+'fu_paper'])
    recipe('fu_paper_from_inverted',dict(type=V+'crafting_shapeless',ingredients=[dict(item=M+'inverted_fu_paper')],result=dict(id=M+'fu_paper',count=1)),M+'inverted_fu_paper')
    for kind in ['block','item']:write(D/f'tags/{kind}/spring_couplets.json',dict(replace=False,values=[M+n for n,_,_ in PAPERS]))

def guide():
    for locale,zh in [('zh_cn',True),('en_us',False)]:
        pages=[dict(type='patchouli:text',text=('三张纸、一份红色染料和一只墨囊做成一套春联。手持套件右键，一次拆出上联、下联和横批各一件。背包必须能收下全部三件，空间不足保留原套件。$(br2)上、下联各占竖直两格；横批占横向两格。两格都要有坚固墙面支撑，拆任一半只返一件。' if zh else 'Combine three paper, red dye and an ink sac into a set. Use it to unpack both lines and the header together. If all three do not fit in your inventory, the set stays intact.$(br2)Lines span two blocks vertically; the header spans two horizontally. Both halves need solid backing. Breaking either half returns one piece.')),
            dict(type='patchouli:crafting',recipe=M+'spring_couplet_set',recipe2=M+'fu_paper'),
            dict(type='patchouli:text',text=('空手右键春联可选三款内置题字，或写自己的内容。上、下联最多十一字、竖排；横批最多六字、横排。可选金字或黑字，保存前显示预览。取消不改动原字。$(br2)手持蜜脾右键封存，消耗一份蜜脾。封存后不可再次改字；拆下会保留文字、字色和封存状态，重新贴上继续有效。' if zh else 'Use empty-handed to pick one of three presets or write your own. Each vertical line accepts 11 characters; the horizontal header accepts 6. Choose gold or black ink and preview before saving. Cancel leaves the original unchanged.$(br2)Use honeycomb to seal the paper. This costs one honeycomb and prevents further edits. Removing and replacing the paper keeps its writing, ink and seal.')),
            dict(type='patchouli:crafting',recipe=M+'inverted_fu_paper',recipe2=M+'fu_paper_from_inverted'),
            dict(type='patchouli:text',text=('一张纸、一份红色染料和一只墨囊可做两张福字。可贴在坚固墙面、玻璃、玻璃板和木窗格，空手右键正倒翻转。也可在工作台一比一转换。$(br2)福字也可潜行右键贴在门扇上，随门开合；潜行空手右键可揭回。门神与镇宅防护详见「门神护宅」，春节活动将在后续接入。' if zh else 'One paper, red dye and an ink sac make two Fu papers. Attach them to solid walls, glass, panes or wooden lattice. Use empty-handed to turn them upside down, or convert one for one in a crafting grid.$(br2)Fu papers can also be attached to doors while sneaking. They follow the panel when it opens; sneak-use empty-handed to retrieve them. See Guarding the Gate for door gods and wards. The Spring Festival challenge follows later.'))]
        write(A/'patchouli_books/minsu_zhiguai'/locale/'entries/spring_paper.json',dict(name='春联与福字' if zh else 'Couplets and Fu',category=M+'basics',icon=M+'spring_couplet_set',sortnum=21,pages=pages))

def generate():artwork();resources();guide()
if __name__=='__main__':generate()
