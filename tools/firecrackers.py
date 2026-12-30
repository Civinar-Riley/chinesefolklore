"""Firecracker models, recipes, an original gong strike and bilingual handbook."""
import math, random, struct
from PIL import Image, ImageDraw
from mortuary import A,D,M,V,read,write
from wildlife import T,localize,shapeless,recipe,tag
from household_lights import box,model
from king import save_sound
B=M+'block/'
NAMES=['ground_firecracker','small_firecrackers','firecracker_string']


def artwork():
    for name,color in [('cracker_red',(184,35,43)),('cracker_gold',(226,170,65)),('cracker_cap',(223,203,150)),('cracker_fuse',(66,54,46))]:
        im=Image.new('RGB',(16,16),color);d=ImageDraw.Draw(im)
        for y in range(16):
            for x in range(16):
                k=(x*11+y*7)%11-5;d.point((x,y),tuple(max(0,min(255,c+k)) for c in color))
        if name=='cracker_red':
            d.line((0,3,15,3),fill='#f2cc76');d.line((0,12,15,12),fill='#f2cc76')
            d.rectangle((6,6,10,10),outline='#e4ab52');d.line((8,5,8,11),fill='#e4ab52')
        im.save(T/f'block/{name}.png')
    im=Image.new('RGBA',(64,64));d=ImageDraw.Draw(im)
    for radius,c in [(31,'#62442a'),(29,'#b08242'),(26,'#e0b363'),(23,'#b68d4c'),(21,'#c6a15b'),(10,'#725a37'),(8,'#e0bb72'),(5,'#b18d4c')]:
        d.ellipse((32-radius,32-radius,32+radius,32+radius),fill=c)
    for angle in range(0,360,30):
        x=32+27*math.cos(math.radians(angle));y=32+27*math.sin(math.radians(angle));d.ellipse((x-1,y-1,x+1,y+1),fill='#f1d898')
    d.arc((11,11,53,53),200,325,fill='#edcc88',width=2);im.save(T/'block/bronze_gong_face.png')
    for kind in range(3):
        im=Image.new('RGBA',(32,32));d=ImageDraw.Draw(im)
        if kind==0:
            d.line((17,8,20,4,24,4),fill='#746c51',width=2)
            d.polygon([(9,11),(19,7),(25,22),(15,27)],fill='#771b2c',outline='#e0ad54')
            d.polygon([(10,12),(18,9),(23,21),(15,25)],fill='#ce3642')
            d.line((10,15,20,11),fill='#efc973',width=2);d.line((14,23,23,20),fill='#efc973',width=2)
        else:
            d.line((16,2,16,29),fill='#d9af58',width=2)
            for i in range(4 if kind==1 else 7):
                y=4+i*(6 if kind==1 else 3);x=6 if i%2==0 else 18
                d.rectangle((x,y,x+8,y+6),fill='#b52736',outline='#751a26');d.line((x,y+1,x+7,y+1),fill='#edc16d');d.line((x,y+5,x+7,y+5),fill='#e6b460')
                d.line((x+4,y+2,16,y),fill='#d6aa51')
        im.save(T/f'item/{["firecracker","small_firecrackers","firecracker_string"][kind]}.png')


def shell(x,y,z,width=2,length=5):
    return [box([x,y,z,x+width,y+width,z+length],'red'),box([x,y,z,x+width,y+width,z+.5],'gold'),box([x,y,z+length-.5,x+width,y+width,z+length],'gold')]


def models():
    textures=dict(frame=B+'cracker_fuse',red=B+'cracker_red',gold=B+'cracker_gold',paper=B+'cracker_cap',fuse=B+'cracker_fuse')
    for kind,name in enumerate(NAMES):
        if kind==0:parts=shell(6,0,5,3,6)+[box([7,.8,2,7.7,1.5,5],'fuse')]
        else:
            parts=[box([7.6,0,1,8.4,.7,15],'gold')]
            for i in range(4 if kind==1 else 8):
                z=2+i*(3 if kind==1 else 1.5)
                for x in [3,9]:parts+=shell(x,0 if kind==1 else (i%2)*1.2,z,2.6,2)
            parts+=[box([7.7,.5,0,8.3,1.1,2],'fuse')]
        model(name,parts,textures)
        # Lit state adds an ember without a full-screen flash or a new entity.
        model(name+'_lit',parts+[box([7.4,.5,0,8.6,1.7,1.2],'gold')],textures)
        write(A/f'blockstates/{name}.json',dict(variants={f'facing={f},lit={str(lit).lower()}':dict(model=B+name+('_lit' if lit else ''),**({'y':i*90} if i else {})) for i,f in enumerate(['north','east','south','west']) for lit in [False,True]}))
        item='firecracker' if kind==0 else name
        write(A/f'models/item/{item}.json',dict(parent=V+'item/generated',textures=dict(layer0=M+'item/'+item)))
    parts=[box([1,0,4,4,1.5,12]),box([12,0,4,15,1.5,12]),box([2,1,7,3.5,16,9]),box([12.5,1,7,14,16,9]),box([1,14.5,6.5,15,16,9.5]),box([4,12,7.5,4.6,14.5,8.1],'cord'),box([11.4,12,7.5,12,14.5,8.1],'cord')]
    disc=box([3,3,7,13,13,9],'gold')
    for side in ['north','south']:disc['faces'][side]=dict(texture='#disc',uv=[0,0,16,16])
    parts.append(disc)
    # A small wooden beater rests on the foot of the frame.
    parts+=[box([5,1.4,5,11,2,5.8]),box([10,1.2,4.7,12,2.5,6.2],'cord')]
    model('bronze_gong',parts,dict(frame=B+'lantern_frame',paper=B+'cracker_gold',gold=B+'cracker_gold',cord=B+'cracker_red',disc=B+'bronze_gong_face'))
    write(A/'blockstates/bronze_gong.json',dict(variants={f'facing={f},ringing={str(r).lower()}':dict(model=B+'bronze_gong',**({'y':i*90} if i else {})) for i,f in enumerate(['north','east','south','west']) for r in [False,True]}))
    write(A/'models/item/bronze_gong.json',dict(parent=B+'bronze_gong'))


def resources():
    shapeless('firecracker',4,[V+'gunpowder']*2+[V+'paper']*3)
    for name,ingredient in [('small_firecrackers','firecracker'),('firecracker_string','small_firecrackers')]:
        recipe(name,dict(type=V+'crafting_shaped',category='misc',pattern=['###','# #','###'],key={'#':dict(item=M+ingredient)},result=dict(id=M+name,count=1)),M+ingredient)
    shapeless('bronze_gong',1,[V+'copper_ingot']*6+[V+'stick',M+'red_cord'])
    for i,name in enumerate(NAMES+['bronze_gong']):
        item='firecracker' if i==0 else name
        conditions=[dict(condition=V+'survives_explosion')]
        if i<3:conditions.append(dict(condition=V+'block_state_property',block=M+name,properties=dict(lit='false')))
        write(D/f'loot_table/blocks/{name}.json',dict(type=V+'block',pools=[dict(rolls=1,conditions=conditions,entries=[dict(type=V+'item',name=M+item)])]))
    tag('block','mineable/pickaxe',['bronze_gong'])
    write(D/'damage_type/firecracker.json',dict(message_id='chinese_folklore.firecracker',scaling='when_caused_by_living_non_player',exhaustion=.1))
    for tagname in ['bypasses_cooldown','is_explosion']:
        path=D.parent/f'minecraft/tags/damage_type/{tagname}.json';data=read(path) if path.exists() else dict(replace=False,values=[])
        if M+'firecracker' not in data['values']:data['values'].append(M+'firecracker')
        write(path,data)
    localize({'item.firecracker':('鞭炮','Firecracker'),'block.ground_firecracker':('地面鞭炮','Ground Firecracker'),
        'block.small_firecrackers':('小挂鞭炮','Small Firecracker Bunch'),'block.firecracker_string':('鞭炮串','Full Firecracker String'),
        'block.bronze_gong':('铜锣','Bronze Gong'),'entity.lit_firecracker':('点燃的鞭炮','Lit Firecracker'),
        'subtitles.bronze_gong':('铜锣鸣响','Bronze gong rings'),
        'firecracker.single_hint':('地面放置后点燃；副手持打火石或燃香可投掷','Place on the ground, then ignite. Hold flint and steel or lit incense offhand to throw.'),
        'firecracker.small_hint':('地面放置后点燃，四响，不可投掷','Place and ignite for four bursts. Cannot be thrown.'),
        'firecracker.string_hint':('地面放置后点燃，十六响，不可投掷','Place and ignite for sixteen bursts. Cannot be thrown.'),
        'firecracker.protection':('默认保护玩家、宠物、村民、道士与受控目标；不毁方块','Protects players, pets, villagers, Taoists and controlled targets by default. Never breaks blocks.'),
        'death.attack.chinese_folklore.firecracker':('%1$s 被鞭炮炸伤了','%1$s was caught in firecrackers'),
        'death.attack.chinese_folklore.firecracker.player':('%1$s 被 %2$s 的鞭炮炸伤了',"%1$s was caught in %2$s's firecrackers")})
    for locale,idx in [('zh_cn',0),('en_us',1)]:
        path=A/f'lang/{locale}.json';data=read(path)
        data['chinese_folklore.configuration.firecrackerFriendlyFire']=['鞭炮友方伤害','Firecracker Friendly Fire'][idx]
        data['chinese_folklore.configuration.firecrackerFriendlyFire.tooltip']=['默认关闭。开启后鞭炮可伤害玩家、驯服动物、村民、道士与受保护目标；仍遵守玩家对战规则。','Off by default. Enables firecracker damage to players, tamed animals, villagers, Taoists and protected targets; PvP rules still apply.'][idx]
        write(path,data)
    sounds=read(A/'sounds.json');sounds['bronze_gong']=dict(subtitle='subtitles.chinese_folklore.bronze_gong',sounds=[M+'bronze_gong']);write(A/'sounds.json',sounds)


def gong_sound():
    path=A/'sounds/bronze_gong.ogg'
    if path.exists():return
    path.parent.mkdir(parents=True,exist_ok=True)
    # One original, inharmonic struck-metal effect; no melody or music sample.
    rng=random.Random(61129);samples=bytearray()
    partials=[(197.3,.46,1.3),(314.7,.28,1.0),(463.1,.22,.85),(683.9,.15,.68),(933.2,.1,.48),(1324.3,.07,.3)]
    for i in range(96000):
        t=i/32000;value=sum(amp*math.sin(math.tau*freq*t+.003*math.sin(13*t))*math.exp(-t/decay) for freq,amp,decay in partials)
        value+=.22*rng.uniform(-1,1)*math.exp(-t*38)
        value*=min(1,t*220)*min(1,(3-t)*5)
        samples+=struct.pack('<h',round(24000*math.tanh(value)))
    save_sound(path,samples)


def guide():
    for locale,zh in [('zh_cn',True),('en_us',False)]:
        pages=[dict(type='patchouli:text',text=('右键坚固地面放下鞭炮，再用打火石或点燃的香右键点火。引信为 2.5 秒，落地不会提前爆炸。$(br2)只要主手持单个鞭炮、副手持打火石或有效燃香，右键空气或方块即可点燃并投出。打火石每次成功点火耗 1 耐久，燃香不额外扣时。' if zh else 'Place on solid ground, then use flint and steel or active lit incense to ignite. The fuse lasts 2.5 seconds; landing never detonates it early.$(br2)With a single firecracker in the main hand and an igniter offhand, use air or a block to throw it. Flint and steel loses one durability per successful ignition. Incense keeps its existing burn time.')),
            dict(type='patchouli:crafting',recipe=M+'firecracker',recipe2=M+'small_firecrackers'),
            dict(type='patchouli:crafting',recipe=M+'firecracker_string',recipe2=M+'bronze_gong'),
            dict(type='patchouli:text',text=('小挂用 8 个鞭炮围成空心一圈制作，共 4 响；整串再用 8 小挂同样合成，共 16 响。两者都只能放置燃放。$(br2)引信结束后每隔 0.25 秒一响，在所在的 3×3 范围交替爆点。邻接的已点燃鞭炮或正在燃烧的香也能引燃。未点燃时可正常回收；点燃后拆除不返还鞭炮。' if zh else 'Surround an empty center with eight singles to make a four-burst bunch. Eight bunches make a sixteen-burst string. Both must be placed.$(br2)After the fuse, bursts alternate across a 3×3 area every 0.25 seconds. Adjacent burning incense or a lit firecracker can ignite them. Unlit pieces can be recovered; breaking lit ones gives no firecrackers.')),
            dict(type='patchouli:text',text=('每响伤害半径 3 格，一般生物受 3 点基础伤害，僵尸类受 6 点并惊惧 2 秒。伤害仍受护甲等减免。默认不会误伤任何玩家、驯服动物、村民、友方道士或受保护目标。不会毁坏方块或起火。$(br2)服主可用 firecrackerFriendlyFire 调整友方伤害。燃放时保存引信和已放响数，重新载入不会重发已完成的爆点。' if zh else 'Each burst has a 3-block damage radius: 3 base damage, or 6 and two seconds of Fear to zombie-like mobs. Armor still applies. Players, tamed animals, villagers, friendly Taoists and protected targets are safe by default. Blocks and fire are unaffected.$(br2)The server can change firecrackerFriendlyFire. Fuses and completed bursts are saved; completed shots never repeat on reload.')),
            dict(type='patchouli:text',text=('铜锣用 6 个铜锭、1 根木棍和 1 根红绳制作。放在坚固地面，空手或持木棍右键敲响，不消耗木棍或耐久。$(br2)本轮接通日常燃放与敲锣。春节场地确认、年兽惊吓与奖励仍待活动接入，燃放整串现在不会消耗年夜饭或召唤年兽。' if zh else 'Craft a gong from six copper ingots, a stick and a red cord. Place on solid ground and use an empty hand or stick to strike it, without consuming the stick or durability.$(br2)These are everyday firecrackers and a working gong. Festival confirmation, Nian fright and rewards are not yet available. A string does not consume a banquet or summon Nian.'))]
        write(A/f'patchouli_books/minsu_zhiguai/{locale}/entries/firecrackers.json',dict(name='爆竹与铜锣' if zh else 'Firecrackers and Gongs',category=M+'basics',icon=M+'firecracker_string',sortnum=23,pages=pages))


def generate():
    artwork();models();resources();gong_sound();guide()


if __name__=='__main__':generate()
