"""Original four-legged Nian, lion-face rewards and the voluntary Spring Festival."""
import math,random
from PIL import Image,ImageDraw,ImageEnhance
from mortuary import A,D,M,V,read,write
from wildlife import localize,recipe,shapeless,tag
from household_lights import box,model

INK='#172d32';SCALE='#294b50';RED='#a52d35';GOLD='#d5a64c';LIGHT='#f3d891';CREAM='#f2e4b8'

def textures():
    colors=[SCALE,RED,GOLD,CREAM,'#8c332c','#365c5b','#121f2a','#7d5736','#254249','#742932','#e4c06e','#e8c98e','#596e60','#c34b37','#4c6d68','#332c32']
    atlas=Image.new('RGB',(256,64),INK);rng=random.Random(6123006)
    for i,c in enumerate(colors):
        im=Image.new('RGB',(32,32),c);d=ImageDraw.Draw(im)
        if i in (0,5,8,12,14):
            for y in range(0,32,6):
                for x in range(-3 if y%12 else 0,32,6):
                    d.arc((x,y-2,x+8,y+5),0,180,INK,2);d.line((x+2,y+2,x+5,y+2),'#668279')
        if i in (1,9,13):
            for x in range(-8,32,6):d.line([(x+6,0),(x,14),(x+4,31)],'#5e2330',2);d.line([(x+7,0),(x+2,13),(x+5,30)],'#cf5740')
        if i in (2,7,10,11):
            d.rectangle((0,0,31,31),outline=INK,width=2)
            for y in (3,27):d.line((2,y,29,y),LIGHT)
            for x in (6,15,24):d.rectangle((x,13,x+2,16),LIGHT)
        if i==4:
            d.rectangle((0,0,31,31),INK);d.rectangle((2,3,29,26),RED)
            for x in (3,18):
                d.rectangle((x,6,x+10,15),GOLD);d.rectangle((x+1,7,x+9,14),CREAM);d.rectangle((x+4,9,x+7,15),INK);d.point((x+5,9),'#ffffff')
                d.line([(x-1,5),(x+3,2),(x+11,4)],LIGHT,3);d.line([(x+1,17),(x+6,20),(x+10,18)],GOLD,2)
            d.rectangle((12,14,19,20),'#b98544');d.line((13,15,18,15),LIGHT,2);d.rectangle((5,23,26,29),INK)
            for x in (7,21):d.polygon([(x,23),(x+3,23),(x+2,28)],CREAM)
        for x in range(32):
            for y in range(32):
                v=rng.randint(-4,4);im.putpixel((x,y),tuple(max(0,min(255,c+v)) for c in im.getpixel((x,y))))
        atlas.paste(im,(i%8*32,i//8*32))
    (A/'textures/entity').mkdir(parents=True,exist_ok=True);atlas.save(A/'textures/entity/nian.png')
    for name,index in [('nian_scale',0),('nian_mane',1),('nian_gold',2),('nian_face',4),('nian_cream',3)]:atlas.crop((index*32,0,index*32+32,32)).save(A/f'textures/block/{name}.png')
    face=atlas.crop((128,0,160,32));face.save(A/'textures/block/nian_lantern_on.png');ImageEnhance.Brightness(face).enhance(.43).save(A/'textures/block/nian_lantern_off.png')
    im=Image.new('RGBA',(16,16));d=ImageDraw.Draw(im);d.polygon([(2,14),(4,8),(6,6),(7,2),(10,0),(10,6),(13,10),(12,14)],INK)
    d.polygon([(4,13),(5,9),(8,7),(8,3),(9,2),(9,7),(11,11),(10,13)],GOLD);d.line((6,11,9,9),LIGHT,2)
    im.save(A/'textures/item/nian_horn.png')

def cube(x,y,z,w,h,l,t,front=None):
    def uv(i):return dict(uv=[i%8*32,i//8*32],uv_size=[32,32])
    return dict(origin=[x,y,z],size=[w,h,l],uv={s:uv(front if s=='north' and front is not None else t) for s in ('east','west','up','down','north','south')})

def creature():
    def bone(name,pivot,cubes,parent='body'):return dict(name=name,pivot=pivot,cubes=cubes,**(dict(parent=parent) if parent else {}))
    body=[cube(-7,10,-6,14,11,23,0),cube(-6,9,0,12,3,15,5),cube(-7.8,16,-6.4,15.6,6,7,1),cube(-5,21,-5,10,2,13,8)]
    head=[cube(-7.5,15,-16,15,12,12,1,4),cube(-6,12.5,-17,12,4,11,9),cube(-4.5,15,-19,9,5,4,7,4),cube(-3.5,17,-20,7,2.4,1.5,6),
          cube(-8.5,18,-13,2.5,9,8,13),cube(6,18,-13,2.5,9,8,13),cube(-6,26,-13,12,2,8,2),
          cube(-1.7,27,-10,3.4,5.5,3.4,10),cube(-1.2,32,-9.5,2.4,4,2.4,11),cube(-.6,35.5,-9,1.2,2,1.2,3)]
    for s in (-1,1):
        head.extend([cube(s*6.5-1.5,24,-5,3,4,5,1),cube(s*6-1.2,12.5,-16,2.4,4,2,3),cube(s*7-1,15,-18,2,2,6,2)])
    bones=[bone('root',[0,0,0],[],None),bone('body',[0,13,3],body,'root'),bone('head',[0,19,-6],head)]
    for name,x,z in [('front_left',-5,-5),('front_right',5,-5),('back_left',-5,13),('back_right',5,13)]:
        bones.append(bone(name,[x,13,z],[cube(x-2.5,3,z-2.5,5,10,5,0),cube(x-3,0,z-4,6,4,7,7),cube(x-3,1,z-4.3,6,1.5,1,3)],'root'))
    bones.append(bone('tail',[0,17,16],[cube(-1.8,15,16,3.6,4,10,5),cube(-2.5,13,24,5,5,6,1)]))
    desc=dict(identifier='geometry.nian',texture_width=256,texture_height=64,visible_bounds_width=5,visible_bounds_height=4,visible_bounds_offset=[0,1.4,0])
    write(A/'geo/nian.geo.json',{'format_version':'1.12.0','minecraft:geometry':[dict(description=desc,bones=bones)]},True)
    def anim(length,**channels):
        def frames(v):return {str(round(i*length/(len(v)-1),3)):a if isinstance(a,list) else [a,0,0] for i,a in enumerate(v)}
        return dict(loop=True,animation_length=length,bones={b:dict(rotation=frames(v)) for b,v in channels.items()})
    actions=dict(idle=anim(2.8,head=[-2,2,-2],tail=[[0,-8,0],[0,8,0],[0,-8,0]]),
        walk=anim(.8,front_left=[-24,24,-24],back_right=[-24,24,-24],front_right=[24,-24,24],back_left=[24,-24,24],head=[1,-2,1]),
        run=anim(.45,front_left=[-38,38,-38],back_right=[-38,38,-38],front_right=[38,-38,38],back_left=[38,-38,38],body=[-3,6,-3]),
        warn=anim(1.25,head=[12,23,20],front_left=[0,18,0],body=[1,5,1]),
        leap=anim(.8,front_left=[-38,-55,-38],front_right=[-38,-55,-38],back_left=[35,50,35],back_right=[35,50,35],body=[-8,-15,-8]),
        roar=anim(1.4,head=[-8,-23,-8],body=[-2,-7,-2]),flee=anim(.48,head=[-12,-6,-12],front_left=[-32,32,-32],front_right=[32,-32,32],back_left=[32,-32,32],back_right=[-32,32,-32]),
        bite=anim(.5,head=[-13,22,-13],body=[0,7,0]))
    write(A/'animations/nian.animation.json',dict(format_version='1.8.0',animations={'animation.nian.'+k:v for k,v in actions.items()}))
    return sum(len(b['cubes']) for b in bones)

def objects():
    textures=dict(frame=M+'block/nian_gold',paper=M+'block/nian_face',mane=M+'block/nian_mane',scale=M+'block/nian_scale',cream=M+'block/nian_cream')
    face=[box([2,3,3,14,13,13],'mane'),box([2.5,5,2,13.5,12,3],'paper'),box([4,2,1,12,5,8],'frame'),box([6.5,13,7,9.5,16,10],'frame')]
    for name,parts in [('nian_head',face+[box([0,5,6,2,12,12],'scale'),box([14,5,6,16,12,12],'scale')]),('nian_lion_mask',face),
            ('nian_horn_stand',[box([1,0,2,15,2,14],'scale'),box([3,2,4,13,4,12],'frame'),box([6,4,6,10,10,10],'frame'),box([7,10,7,10,14,10],'frame'),box([8,14,8,10,17,10],'cream')])]:
        model(name,parts,textures)
        write(A/f'blockstates/{name}.json',dict(variants={f'facing={f},wall={str(wall).lower()}':dict(model=M+'block/'+name,y=rot) for f,rot in [('north',0),('east',90),('south',180),('west',270)] for wall in (False,True)}))
        write(A/f'models/item/{name}.json',dict(parent=M+'block/'+name,display=dict(head=dict(rotation=[0,180,0],translation=[0,13,0],scale=[1,1,1]),gui=dict(rotation=[20,140,0],scale=[.8,.8,.8]))))
    for lit in (False,True):
        t=dict(textures,paper=M+'block/nian_lantern_'+('on' if lit else 'off'))
        parts=[box([3,3,3,13,13,13],'mane'),box([3,5,2.8,13,12,3],'paper'),box([3,5,13,13,12,13.2],'paper'),box([2.8,5,3,3,12,13],'paper'),box([13,5,3,13.2,12,13],'paper'),
               box([2,12,2,14,14,14],'frame'),box([4,2,2,12,4,14],'frame'),box([7,14,7,9,19,9],'frame'),box([7,0,7,9,3,9],'mane')]
        model('nian_lantern_'+('on' if lit else 'off'),parts,t)
    write(A/'blockstates/nian_lantern.json',dict(variants={f'support={f},manual={str(manual).lower()},powered={str(powered).lower()}':dict(model=M+'block/nian_lantern_'+('on' if manual or powered else 'off'),y=rot)
          for f,rot in [('up',0),('north',0),('east',90),('south',180),('west',270)] for manual in (False,True) for powered in (False,True)}))
    write(A/'models/item/nian_lantern.json',dict(parent=M+'block/nian_lantern_on'))
    write(A/'models/item/nian_horn.json',dict(parent=V+'item/generated',textures=dict(layer0=M+'item/nian_horn')))
    for name in ['nian_head','nian_lion_mask','nian_horn_stand','nian_lantern']:
        loot=read(D/'loot_table/blocks/corpse_king_head.json');loot['pools'][0]['entries'][0]['name']=M+name;write(D/f'loot_table/blocks/{name}.json',loot)
    shapeless('nian_lantern',2,[M+'nian_horn',M+'red_lantern']+[V+'gold_nugget']*4)
    shapeless('nian_horn_stand',1,[M+'nian_horn','#minecraft:planks','#minecraft:planks']+[V+'gold_nugget']*2)
    tag('block','mineable/axe',['nian_lantern','nian_lion_mask']);tag('block','mineable/pickaxe',['nian_head','nian_horn_stand'])

def guide():
    for locale,zh in [('zh_cn',True),('en_us',False)]:
        pages=[dict(type='patchouli:text',title='围炉守岁' if zh else 'A Voluntary Challenge',text='夜间在供桌放饺子4个及其他年夜饭2份，附近8格、上下4格内贴齐上联、下联、横批，点亮至少4盏大红灯笼。成串红灯笼算3盏。燃放整串鞭炮后确认，准备15秒，32格内玩家可自愿加入。' if zh else 'At night, display 4 dumplings and 2 dinner foods on an altar. Within 8 blocks horizontally and 4 vertically, place all 3 couplet pieces and light 4 red lanterns. A lantern string counts as 3. Burn a full firecracker string, confirm, then allow 15 seconds for voluntary registration within 32 blocks.'),
            dict(type='patchouli:text',text='开启所需：上述场地、6份食物与1整串鞭炮。首次可用馒头2个配饺子4个。开始前复查，成功才一次扣食物，糯米饭和汤圆逐份返碗。取消或场地失效保留食物；开场鞭炮已经燃尽，不计战斗惊吓值。' if zh else 'Required: the prepared site, 6 food portions and 1 full string. Two mantou are valid dinner food. The arena and food are checked again before combat. Only a successful start consumes food; rice bowls and tangyuan return bowls. Cancellation keeps food. The opening string is already spent and adds no combat fright.'),
            dict(type='patchouli:text',title='击败或驱赶' if zh else 'Defeat or Drive Away',text='单人200生命、100惊吓值。每多1人加50生命、20惊吓。挑战10分钟，年兽只攻击参战玩家，不破坏方块。警惕低头预备后的冲撞和跃起踩踏。全员死亡、离场60秒或超时失败。生命耗尽或惊吓满均胜利，同时达成优先驱赶。' if zh else 'Solo: 200 health and 100 fright. Each extra participant adds 50 health and 20 fright. You have 10 minutes. Nian attacks participants only and never breaks blocks. Watch its lowered-head charge warning and leap. All dead, everyone away for 60 seconds, or timeout ends the challenge. Either bar wins; fright takes priority if both win together.'),
            dict(type='patchouli:text',text='整场建议另备鞭炮或铜锣。8格内每响：单个+1、小挂+2、整串+4，等价64个鞭炮最高均+64。爆炸伤害只有3格。铜锣10格内+8，同只年兽共用8秒冷却。红灯笼4格内、春联或福字3格内各每秒+1，装饰合计最多30。' if zh else 'Suggested extras: more firecrackers or a gong. Within 8 blocks, each burst adds 1 / 2 / 4 fright for single / small / full strings. Equal material costs give 64 fright. Blast damage reaches only 3 blocks. A gong within 10 blocks gives 8 fright with one shared 8-second cooldown per Nian. Nearby red lanterns and couplets or Fu paper add up to 30 fright in total.'),
            dict(type='patchouli:text',text='有效伤害、鞭炮、敲锣或治疗参战玩家计贡献，挂机无经验。有效参与者各60经验，实物全场一份：铜钱24–48、红包3–6个（各2–8枚）、金粒4–12、年兽角1。驱赶另得可佩戴的舞狮头；击败有25%几率得头颅摆件。供桌每累计游戏日只成功开启一次。报名与战斗随存档保存。' if zh else 'Effective damage, fireworks, gong strikes or healing a participant count as contribution. Contributors earn 60 XP each. One shared prize: 24–48 coins, 3–6 packets of 2–8 coins, 4–12 gold nuggets and a horn. Driving Nian away also gives a wearable lion mask. Defeating it has a 25% head trophy chance. Each altar can start once per elapsed game day. Registration and combat persist with the world.'),
            dict(type='patchouli:crafting',recipe=M+'nian_lantern',recipe2=M+'nian_horn_stand')]
        write(A/'patchouli_books/minsu_zhiguai'/locale/'entries/nian.json',dict(name='春节·年兽守岁' if zh else 'Spring Festival: Nian',category=M+'basics',icon=M+'nian_lion_mask',sortnum=26,pages=pages))

def language():
    names={'entity.chinese_folklore.nian':('年兽','Nian'),'item.chinese_folklore.nian_horn':('年兽角','Nian Horn'),
        'block.chinese_folklore.nian_head':('年兽头颅摆件','Nian Head Trophy'),'block.chinese_folklore.nian_lion_mask':('年兽舞狮头','Nian Lion Mask'),
        'block.chinese_folklore.nian_horn_stand':('年兽角摆件','Nian Horn Display'),'block.chinese_folklore.nian_lantern':('年兽灯笼','Nian Lantern')}
    pairs=dict(nian=('年兽','Nian'),title=('春节 · 年兽守岁','Spring Festival · Nian'),fear=('惊吓值 %s / %s','Fright %s / %s'),health=('年兽 %s / %s · 剩余 %s 秒','Nian %s / %s · %s s remaining'),
        invite=('年兽挑战准备中。32格内输入 /folklore festival 自愿报名，也可潜行空手点击供桌。','Nian registration is open. Within 32 blocks, use /folklore festival or sneak-use the altar to join.'),
        preparing=('已报名 %s 人 · 开战剩 %s 秒','%s registered · starts in %s s'),fighting=('参战 %s 人 · 剩余 %s 秒','%s participants · %s s left'),
        cancelled=('场地或报名失效，准备已取消，食物保留。','Registration cancelled. Food kept.'),driven=('年兽已驱赶！有效参与者各获60经验，实物奖励留在供桌。','Nian driven away! Contributors earn 60 XP. Shared prizes are at the altar.'),
        defeated=('年兽已击败！有效参与者各获60经验，实物奖励留在供桌。','Nian defeated! Contributors earn 60 XP. Shared prizes are at the altar.'),
        fallen=('全员倒下，本场年兽挑战结束。','All participants fell. The challenge has ended.'),failed=('挑战超时或场地失效，本场结束。','Time expired or the arena became invalid. The challenge has ended.'),away=('全员离场已满60秒，本场结束。','Everyone has been away for 60 seconds. Challenge ended.'),
        outside=('已离开48格战斗范围，请返回供桌附近。','Outside the 48-block arena. Return to the altar.'),no_event=('附近没有可报名的年兽挑战；先布置场地并燃放整串鞭炮。','No nearby Nian registration. Prepare the site and burn a full string first.'),
        confirm=('确认并开始报名','Confirm registration'),join=('自愿加入','Join voluntarily'),close=('关闭','Close'),cancel=('取消本场准备','Cancel registration'),required=('开启所需 · 供桌附近8格，上下4格','Required · 8 blocks across, 4 vertically'),
        dumplings=('饺子','Dumplings'),dinner=('其他年夜饭','Other dinner food'),upper=('上联','First couplet'),lower=('下联','Second couplet'),header=('横批','Header'),lamps=('点亮红灯笼（串算3）','Lit red lanterns (string = 3)'),night=('夜间','Night'),
        opening_spent=('开场整串已燃放，不计惊吓值。建议另备鞭炮或铜锣。','Opening string spent; it adds no fright. Bring more firecrackers or a gong.'),
        status1=('本供桌今天已成功开场，待下一累计游戏日。','This altar already started today. Wait until the next elapsed game day.'),status2=('本世界已关闭春节活动。','Spring Festival is disabled in this world.'),status3=('请先在合格场地燃放整串鞭炮。','Burn a full string at a prepared site first.'),status4=('确认后报名15秒，开战前复核并扣除食物。','Confirm for 15-second registration. Food is rechecked and consumed at combat start.'),status5=('和平难度无法开启年兽挑战。','Nian challenges require a difficulty above Peaceful.'),
        registered=('你已报名。准备结束复核位置与场地，开战后不能新加入。','You are registered. Stay nearby for the final check. No late joins after combat starts.'),voluntary=('自愿加入。开战前须留在供桌32格内。','Join voluntarily. Stay within 32 blocks of the altar until combat starts.'),
        victory=('击败生命条或填满惊吓条均可获胜。挑战限时10分钟。','Empty the health bar or fill the fright bar to win. Time limit: 10 minutes.'),
        recommend=('整场建议：另备鞭炮或铜锣。装饰最多提供30点惊吓值。','Suggested extras: firecrackers or a gong. Decorations provide up to 30 fright.'),
        safe=('年兽只攻击参与者；有效贡献才有经验，实物全场一份。','Nian attacks participants only. Contribution earns XP; item prizes are shared.'))
    for k,v in pairs.items():names['festival.chinese_folklore.'+k]=v
    names['chinese_folklore.configuration.springFestival']=('开启春节活动','Enable Spring Festival')
    names['chinese_folklore.configuration.nianHealthMultiplier']=('年兽生命倍率','Nian health multiplier')
    for locale,index in [('zh_cn',0),('en_us',1)]:
        path=A/f'lang/{locale}.json';data=read(path);data.update({k:v[index] for k,v in names.items()})
        data['firecracker.chinese_folklore.string_hint']='潜行放置整串：16响；合格年夜饭场地会提示开启年兽挑战。' if index==0 else 'Place a full string: 16 bursts. A prepared Spring Festival altar offers a Nian challenge.'
        write(path,data)

def generate():
    textures();count=creature();objects();guide();language();print(f'Nian: {count} cubes, 8 animations, Spring Festival resources')

if __name__=='__main__':generate()
