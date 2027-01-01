"""A vermilion temple, four resident priests and the art for the travel charm."""
from PIL import Image, ImageDraw
from mortuary import A, D, M, V, Court, read, write, box
from parts import connect_structure


def temple():
    c = Court(0, False)
    c.width, c.depth = 31, 35
    put = c.put
    for x in range(31):
        for z in range(35):
            for y in range(2, 15):
                put(x,y,z,V+'air')
            put(x,0,z,'blue_bricks')
            road = abs(x-15) < 3 or 20 <= z <= 22
            put(x,1,z,'polished_bluestone' if road else 'blue_bricks' if z < 13 else V+'grass_block')
            if x == 15 or z == 21:
                put(x,1,z,'cloud_stone_bricks' if (x+z)%4 == 0 else 'meander_stone_bricks')
            if z==34:
                put(x,1,z,'bluestone_stairs',facing='north')
            if (x in (1,29) and 1<=z<=31) or (z in (1,31) and 1<=x<=29 and (z==1 or abs(x-15)>2)):
                for y in (2,3,4):
                    put(x,y,z,'blue_bricks' if y==2 or (x+z)%5==0 else 'lime_wall')
                put(x,5,z,'wall_cap',facing='east' if x in (1,29) else 'south')

    def hall(cx,cz,rx,rz,eave,gate=False):
        for dx in range(-rx-1,rx+2):
            x=cx+dx
            for dz in range(-rz-1,rz+2):
                z=cz+dz
                rise=rz+1-abs(dz)
                side='south' if dz>0 else 'north'
                if abs(dx)<=rx and abs(dz)<=rz:
                    put(x,1,z,'polished_bluestone' if gate else V+'dark_oak_planks')
                    if not gate and (abs(dx)==rx or abs(dz)==rz):
                        for y in range(2,eave+rise):
                            if dz==rz and abs(dx)<2 and y<eave-1:
                                continue
                            if abs(dx) in (2,rx) and abs(dz)==rz:
                                put(x,y,z,'vermilion_pillar' if y<eave else V+'dark_oak_planks')
                            elif y in (3,4) and ((dz==rz and 2<abs(dx)<rx) or (abs(dx)==rx and abs(dz)<rz)):
                                put(x,y,z,'dark_oak_dragon_lattice',along_x=abs(dx)!=rx)
                            else:
                                put(x,y,z,'lime_wall' if 2<y<eave-1 else 'blue_bricks' if y==2 else V+'dark_oak_planks')
                if dz==0:
                    put(x,eave+rise,z,'roof_tiles')
                    end=abs(dx)>rx
                    put(x,eave+rise+1,z,'chiwen' if end else 'ridge',facing=('east' if dx<0 else 'west') if end else 'north')
                elif abs(dx)>rx:
                    put(x,eave+rise,z,'sloping_ridge',facing=side)
                else:
                    put(x,eave+rise,z,'roof_tile_stairs',facing='north' if dz>0 else 'south')
                if rise==0:
                    put(x,eave,z+(1 if dz>0 else -1),'upturned_eave' if abs(dx)>rx else 'eave_tile',facing=side)
                    pillar=abs(dx) in (2,rx) or (rx>6 and abs(dx)==5)
                    put(x,eave-1,z,'vermilion_dougong' if pillar else 'vermilion_carved_beam',facing=side)
                    if pillar:
                        # The courtyard floor is y=1. Bases stand on it, rather
                        # than replacing it and leaving the column in a pit.
                        put(x,1,z,'polished_bluestone')
                        put(x,2,z,'round_base')
                        for y in range(3,eave-1):
                            put(x,y,z,'vermilion_pillar',facing=side)
                    elif abs(dx) in (1,rx-1) and (dz>0 or gate):
                        put(x,eave-2,z,'peach_lantern',support='up',manual=True)
                elif not gate and abs(dx)<rx and abs(dz)<rz:
                    put(x,eave,z,V+'dark_oak_planks')
        if not gate:
            for dx in (-rx+1,rx-1):
                put(cx+dx,eave-1,cz,'peach_lantern',support='up',manual=True)
    hall(15,7,8,4,8)
    hall(5,17,3,2,6)
    hall(25,17,3,2,6)
    hall(15,30,4,1,7,True)
    c.entrance_plaque(15,6,33,'道观')
    # Altar, a tiled sun and moon panel, and two wings for visitors.
    for dx in (-1,0,1):
        put(15+dx,2,6,'peach_altar',part=1-dx,facing='south')
    for x in range(13,18):
        for y in range(2,8):
            if 14<=x<=16 and 4<=y<=6:
                put(x,y,4,'temple_panel',tile=(6-y)*3+x-14,facing='south')
            elif y in (3,7):
                put(x,y,4,'vermilion_carved_beam',facing='south')
            else:
                put(x,y,4,V+'dark_oak_planks')
    for dx in (-2,2):
        put(15+dx,6,5,'peach_lantern',support='north',manual=True)
    for dx in (-3,3):
        for y in range(2,8): put(15+dx,y,4,'vermilion_pillar')
        put(15+dx,2,5,'cloud_stone_bricks')
        put(15+dx,3,5,V+'lantern')
    for dx in (-2,2):
        put(15+dx,2,6,'ritual_candle',lit=True,candles=3)
        put(15+dx,2,9,'rush_cushion')
    put(15,2,8,'square_bronze_ding',dict(id=M+'incense',Version=1,Ash=1,Count=0),ash_layer=True,facing='south')
    for dx in (-6,6):
        put(15+dx,2,7,'talisman_table')
        for x in (-1,0,1):
            for y in (2,3,4): put(15+dx+x,y,4,V+'bookshelf')
    put(20,2,5,V+'chest',dict(id=V+'chest',LootTable=M+'chests/taoist_temple'),facing='south')
    for sx in (5,25):
        for x in (sx-2,sx+2):
            for z in (16,17): put(x,2,z,V+'cyan_bed',part='head' if z==16 else 'foot',facing='north')
        put(sx,2,16,V+'crafting_table')
        put(sx,3,16,V+'lantern')
        c.tree(sx,25)
        for x in range(sx-2,sx+3):
            for z in (27,28,29):
                if abs(x-sx)==2 or z==29:
                    put(x,2,z,'blue_brick_slab')
                else:
                    put(x,1,z,V+'soul_sand')
                    put(x,2,z,V+'nether_wart',age=3)
    for x in (11,19):
        for z in (15,19,23,27):
            put(x,2,z,'meander_stone_bricks')
            put(x,3,z,V+'lantern')
        for z in (16,17,18,24,25,26):
            put(x,2,z,V+'azalea' if z%2 else V+'flowering_azalea')
    def priest(x,z,role):
        return dict(blockPos=[x,2,z],pos=[x+.5,2.,z+.5],nbt=dict(id=M+role+'_taoist',TempleResident=1,PersistenceRequired=1))
    connect_structure(c.blocks)
    c.save('courtyard','taoist_temple',entities=[priest(18,8,'elder'),priest(14,19,'young'),
                                                priest(6,21,'young'),priest(24,21,'young')])
    name='taoist_temple'
    entry=dict(element_type=V+'single_pool_element',location=M+name+'/courtyard',projection='rigid',processors=V+'empty')
    write(D/f'worldgen/template_pool/{name}.json',dict(name=M+name,fallback=V+'empty',elements=[dict(weight=1,element=entry)]))
    settings=read(D/'worldgen/structure/mortuary.json')
    settings.update(biomes='#'+M+'has_structure/'+name,start_pool=M+name,max_distance_from_center=40)
    write(D/f'worldgen/structure/{name}.json',settings)
    write(D/f'tags/worldgen/biome/has_structure/{name}.json',read(D/'tags/worldgen/biome/has_structure/earth_shrine.json'))
    placement=dict(type=V+'random_spread',spacing=49,separation=21,salt=271228603,
                   exclusion_zone=dict(other_set=M+'earth_shrine',chunk_count=3))
    write(D/f'worldgen/structure_set/{name}.json',dict(structures=[dict(structure=M+name,weight=1)],placement=placement))
    loot=read(D/'loot_table/chests/mortuary.json')
    loot['pools'][1]['entries'][0]['name']=M+'swift_tome'
    loot['pools'][2]['entries'][0]['name']=V+'feather'
    write(D/f'loot_table/chests/{name}.json',loot)

def robes(elder):
    role='elder' if elder else 'young'
    im=Image.new('RGBA',(80,64),'#251e2b'); p=ImageDraw.Draw(im)
    dark,mid,light=('#29243e','#59436b','#89628e') if elder else ('#113740','#206065','#488885')
    cream,gold,shadow,skin='#fff1c8','#e4ae51','#975532','#d99361' if elder else '#ecb37f'
    hair='#e7dabc' if elder else '#271c21'
    p.rectangle((0,0,31,15),hair); p.rectangle((8,10,15,15),skin)
    for x in (6,16): p.rectangle((x,11,x+1,14),skin)
    p.point((8,10),hair); p.point((15,10),hair); p.point((10,9),skin)
    for x in (9,13):
        p.line((x,11,x+1,11),hair); p.line((x,12,x+1,12),cream); p.point((x+1 if x==9 else x,12),'#2c1d25')
        if elder: p.line((x,14,x+1,14),hair)
    p.line((11,14,12,14),'#95452d')
    p.rectangle((32,0,47,6),dark if elder else hair); p.rectangle((32,8,49,9),gold)
    p.line((32,5,47,5),gold); p.rectangle((37,3,38,4),'#e34a28')
    p.rectangle((0,32,31,41),dark); p.line((0,40,31,40),gold); p.rectangle((11,39,12,41),gold)
    p.rectangle((32,32,51,37),hair); p.line((34,34,34,37),'#bdaf97')
    p.rectangle((0,16,55,31),mid); p.rectangle((0,16,15,31),dark)
    p.rectangle((0,29,15,31),'#292130'); p.line((0,31,15,31),cream)
    p.rectangle((40,28,55,31),skin); p.rectangle((20,20,27,31),mid)
    p.polygon([(20,20),(27,20),(24,24)],cream)
    for j in range(6):
        p.line((20+j,20+j,20+j,21+j),dark)
        p.line((27-j,20+j,27-j,21+j),light)
        p.point((27-j,21+j),gold)
    p.rectangle((32,10,47,20),mid)
    for y,col in [(15,light),(17,gold),(18,dark),(19,dark),(20,gold)]: p.line((32,y,47,y),col)
    p.rectangle((0,44,23,49),dark); p.rectangle((7,48,10,49),gold); p.rectangle((26,44,31,52),'#a12d27')
    p.line((26,51,31,51),gold); p.rectangle((0,51,15,63),mid)
    for x in (5,10,14): p.line((x,55,x,60),light)
    for y,col in [(60,gold),(61,dark),(62,light)]: p.line((0,y,15,y),col)
    p.rectangle((32,39,62,53),'#b76935'); p.line((32,52,61,52),'#edaa5c')
    p.rectangle((34,54,41,62),gold); p.rectangle((48,39,65,47),shadow)
    im.save(A/f'textures/entity/{role}_taoist.png')
    write(A/f'models/item/{role}_taoist_spawn_egg.json',dict(parent=V+'item/template_spawn_egg'))


def items():
    for name in ('swift_tome','swift_talisman','swift_steps'):
        effect=name=='swift_steps'
        im=Image.new('RGBA',(16,16)); p=ImageDraw.Draw(im)
        if name=='swift_tome':
            p.rectangle((1,1,14,15),'#241c25'); p.rectangle((2,11,13,14),'#dac595')
            p.rectangle((2,1,13,12),'#177774'); p.rectangle((2,1,4,13),'#123b45')
            p.rectangle((8,2,12,10),'#ffefbb'); p.line((10,3,10,8),'#a54026')
            for y in (3,6,9): p.line((1,y,4,y),'#ffda79')
        elif not effect:
            from talisman_art import icon
            im=icon('swift')
        for x,y in ([(2,6),(4,10),(1,13)] if effect else [(0,7),(10,11)] if name=='swift_tome' else []):
            n=x+(8 if effect else 3)
            p.line((x,y,n,y,n+2,y-2,n+1,y-3,n,y-2),'#8befe2'); p.line((x+1,y+1,n,y+1),'#258b89')
        im.save(A/('textures/mob_effect' if effect else 'textures/item')/f'{name}.png')
        if not effect: write(A/f'models/item/{name}.json',dict(parent=V+'item/generated',textures=dict(layer0=M+'item/'+name)))
    write(D/'recipe/swift_talisman.json',dict(type=M+'fuzhou_crafting',catalyst=dict(item=V+'feather'),result=dict(id=M+'swift_talisman')))
    name='rush_cushion'
    pic=Image.new('RGB',(16,16),'#b36b2f'); p=ImageDraw.Draw(pic)
    for i in range(8): p.rectangle((i,i,15-i,15-i),outline=['#9b592d','#d5963a','#ffda77','#c57b30'][i%4])
    for x in range(1,15):
        for y in range(1,15):
            if (x+2*y)%5==0: p.point((x,y),'#e5af52')
    pic.save(A/f'textures/block/{name}.png')
    tex=M+'block/'+name
    elems=[box([3,0,1],[13,4,15],'straw'),box([1,0,3],[3,4,13],'straw'),box([13,0,3],[15,4,13],'straw')]
    write(A/f'models/block/{name}.json',dict(textures=dict(straw=tex,particle=tex),elements=elems))
    write(A/f'blockstates/{name}.json',dict(variants={'':dict(model=tex)}))
    write(A/f'models/item/{name}.json',dict(parent=tex))
    drop=read(D/'loot_table/blocks/talisman_table.json'); drop['pools'][0]['entries'][0]['name']=M+name
    write(D/f'loot_table/blocks/{name}.json',drop)
    write(D/f'recipe/{name}.json',dict(type=V+'crafting_shapeless',ingredients=[dict(item=V+'wheat')]*4+[dict(item=V+'yellow_dye')],result=dict(id=M+name,count=2)))
    when=dict(trigger=V+'inventory_changed',conditions=dict(items=[dict(items=V+'wheat')]))
    write(D/f'advancement/recipes/{name}.json',dict(parent=V+'recipes/root',criteria=dict(material=when),rewards=dict(recipes=[M+name])))

def mural():
    import math
    img=Image.new('RGB',(48,48),'#442a26')
    p=ImageDraw.Draw(img)
    gold,cream,ink='#e3ad52','#ffebc2','#122e34'
    for inset,col in enumerate(['#632d20',gold,'#78301f']):
        p.rectangle((inset,inset,47-inset,47-inset),outline=col)
    for x in (3,39):
        for y in (3,39):
            p.rectangle((x,y,x+5,y+5),outline=gold)
            p.rectangle((x+2,y+2,x+3,y+3),fill='#cf5932')
    p.ellipse((3,3,44,44),fill=ink,outline=gold)
    p.ellipse((10,10,37,37),fill=gold,outline='#ae5b2c')
    p.ellipse((12,12,35,35),fill=cream)
    p.pieslice((12,12,35,35),-90,90,fill=ink)
    p.ellipse((18,12,29,23),fill=cream)
    p.ellipse((18,24,29,35),fill=ink)
    p.ellipse((22,16,25,19),fill=ink)
    p.ellipse((22,28,25,31),fill=cream)
    for i,pattern in enumerate((7,3,5,1,0,4,2,6)):
        a=i*math.pi/4
        for k in range(3):
            radius=15+2*k
            for t in range(-4,5):
                if abs(t)<=1 and not (pattern & 1<<k): continue
                p.point((round(23.5+radius*math.sin(a)+t*math.cos(a)),round(23.5-radius*math.cos(a)+t*math.sin(a))),gold)
    variants={}
    for i in range(9):
        x,y=i%3*16,i//3*16
        name=f'temple_panel_{i}'
        img.crop((x,y,x+16,y+16)).save(A/f'textures/block/{name}.png')
        tex=M+'block/'+name
        write(A/f'models/block/{name}.json',dict(parent=V+'block/orientable',textures=dict(front=tex,side=M+'block/altar_wood',top=M+'block/altar_wood')))
        for angle,face in enumerate(('north','east','south','west')):
            variants[f'facing={face},tile={i}']=dict(model=tex,y=angle*90)
    write(A/'blockstates/temple_panel.json',dict(variants=variants))


def guide():
    names={
        'entity.young_taoist':('青年道士','Young Taoist'),'entity.elder_taoist':('老道士','Elder Taoist'),
        'block.temple_panel':('太极壁画','Taiji Mural'),
        'entity.cushion_seat':('蒲团座位','Cushion Seat'),'block.rush_cushion':('蒲团','Rush Cushion'),
        'item.young_taoist_spawn_egg':('青年道士刷怪蛋','Young Taoist Spawn Egg'),
        'item.elder_taoist_spawn_egg':('老道士刷怪蛋','Elder Taoist Spawn Egg'),
        'item.swift_tome':('道观古籍·神行篇','Temple Tome of Swift Steps'),
        'item.swift_talisman':('神行符','Swift Talisman'),'effect.swift_steps':('神行','Swift Steps'),
        'fuzhou.swift_locked':('先学神行篇','Study Swift Steps'),
        'fuzhou.swift_read':('已学会神行符图样，可用羽毛描绘','Pattern learned. Trace it with a feather.'),
        'structure.taoist_temple':('道观','Taoist Temple')}
    ui={
        'cash':('铜钱 %s','Coins %s'),'shop':('道观 · 交易','Temple shop'),'temple':('道观 · 香客簿','Temple register'),
        'bundle':('%s ×%s','%s ×%s'),'left':('今日余 %s 份','Left today  %s'),'funds':('可用 %s 枚','Funds  %s coins'),
        'gems':('绿宝石 %s 颗','Emeralds  %s'),'units':('购买 %s 份','Bundles  %s'),
        'receive':('得 %s ×%s','%s ×%s'),'pay':('实付 %s 枚铜钱','Pay %s coins'),'gemPay':('实付 %s 颗绿宝石','Pay %s emeralds'),
        'exchange':('确认兑换','Exchange'),'buy':('确认购买','Buy'),
        'ok':('已办妥。','Done.'),'failed':('未办成，请检查背包空位、余额和当前条件。','Check inventory space, funds and requirements.'),
        'refill':('每人每日补货一次。各处道观共用你的当日余量。','Stock renews daily, shared across all temples for you.'),
        'guide':('可追踪一项委托。取消追踪会保留进度。','Track one task. Unpinning keeps progress.'),
        'page0':('委托','Commissions'),'page1':('传授','Lessons'),'page2':('归观超度','Last rites'),
        'oreJob':('采集朱砂','Cinnabar'),'escortJob':('赶尸归观','Procession'),
        'progress':('%s  %s / %s','%s  %s / %s'),'state0':('可接取','Available'),'state1':('进行中','Active'),'state2':('已完成','Complete'),
        'task0':('交十六份朱砂，可请教神行符与驱邪符。','Hand in 16 cinnabar for Swift Steps and Cleansing.'),
        'task1':('归观三具，另领镇宅残卷，可学显形符与护身符。','Return 3 for a Ward scroll, Revelation and Protection.'),
        'reward':('%s 铜钱 · 10 经验','%s coins · 10 XP'),'accept':('接取','Accept'),'claim':('交付领奖','Claim'),
        'pin':('追踪','Track'),'unpin':('取消追踪','Unpin'),'study':('请教图样','Study'),'known':('已学图样','Learned'),
        'requires':('完成「%s」后免费传授','Free after %s'),
        'trace0':('辅料为羽毛。初次仍须在制符台描绘。','Trace with a feather at a talisman table.'),
        'trace1':('辅料为萤石粉。初次仍须在制符台描绘。','Trace with glowstone dust at a talisman table.'),
        'targets':('符合条件的队员　%s 具','Eligible zombies  %s'),'payout':('预计报酬　%s 枚铜钱 · %s 经验','Reward  %s coins · %s XP'),
        'resident':('请到道观找常驻老道士主持超度。','Find a resident elder at a temple.'),
        'eligibility':('由首次编队人带队，靠近老道士八格以内。仅限自然生成或义庄来客。超度后队员消散，无需另备祭品。','Bring your original followers within 8 blocks. Wild or mortuary zombies only. The dead depart for good. No offerings needed.'),
        'deliver':('确认超度','Release spirits')}
    for i,locale in enumerate(('zh_cn','en_us')):
        path=A/f'lang/{locale}.json'
        lang=read(path)
        for k,v in names.items(): lang[k.replace('.','.chinese_folklore.',1)]=v[i]
        for k,v in ui.items(): lang['taoist.chinese_folklore.'+k]=v[i]
        for k,v in {
            'chinese_folklore.configuration.playersCanAttackTaoists':('允许玩家攻击道士','Players can attack Taoists'),
            'chinese_folklore.configuration.playersCanAttackTaoists.tooltip':('允许玩家、玩家发射的弹射物和驯养动物伤害青年道士与老道士。道士受击后会反击。','Allow players, their projectiles and owned animals to damage young and elder Taoists. Taoists retaliate when attacked.'),
            'advancement.chinese_folklore.taoist_friend':('道门结缘','A Friend of the Temple'),
            'advancement.chinese_folklore.taoist_friend_desc':('首次向青年道士成功购买货物','Buy goods from a young Taoist for the first time'),
        }.items(): lang[k]=v[i]
        write(path,lang)
        pages=[dict(type='patchouli:text',text=[
            '认准朱漆立柱和院里的桃树。新道观常驻一位老道士和三位青年道士。青年道士收一颗绿宝石，给四枚铜钱。默认每人每天能换四次，换道观也共用当天的余量。买香、符纸和灵墨时先扣腰间钱袋，再扣背包。$(br2)首次买货解锁「道门结缘」。空手右键蒲团可坐下，潜行起身。',
            'New temples house one elder and three young Taoists. Exchange one emerald for four coins, up to four times per day across all temples. Purchases spend belt coins first. Your first purchase unlocks A Friend of the Temple. Use a cushion empty-handed to sit; sneak to rise.'][i]),
            dict(type='patchouli:text',text=[
            '道士不会主动攻击香客；受到攻击后会追击反击，但不会离开驻守范围。贴符或赶尸队伍中的目标仍受保护。$(br2)青年道士死亡掉落一至三枚铜钱、一至两张符纸。老道士掉落三至六枚铜钱、二至四张符纸和一至两份朱砂。遵守生物掉落规则。$(br2)服主可在服务端配置中关闭 playersCanAttackTaoists，阻止玩家及其弹射物、驯养动物伤害道士。',
            'Taoists defend themselves when attacked and stay near home. Sealed and procession targets remain protected. Young Taoists drop 1–3 coins and 1–2 talisman paper; elders drop 3–6 coins, 2–4 paper and 1–2 cinnabar, subject to mob loot rules. Server owners can disable playersCanAttackTaoists to block player, projectile and pet damage.'][i]),
            dict(type='patchouli:spotlight',item=M+'swift_tome',text=[
            '正殿书架旁的箱中有神行篇。也可向老道士接取采集朱砂，交十六份，再到传授页学习。用羽毛描神行符，右键为自己或其他玩家提速三成，持续一分钟，冷却三十秒。',
            'Find a tome by the bookshelves, or complete the elder’s cinnabar job and study the lesson. Trace with a feather. Use on yourself or another player for 30% more speed for 60s. Cooldown 30s.'][i]),
            dict(type='patchouli:spotlight',item=M+'escort_bell',text=[
            '先接赶尸归观，再带队到观内老道士身旁八格内。只收由你首次编队的自然或义庄僵尸。每具给六至十枚铜钱和五点经验。累计三具另交委托，可领二十四枚和十点经验，并请教显形符。超度后无法找回队员。',
            'Accept the procession job. Bring your own wild or mortuary zombies within 8 blocks of the resident elder. Each departs for good for 6–10 coins and 5 XP. After three, claim 24 coins, 10 XP and access to Revelation.'][i]),
            dict(type='patchouli:crafting',recipe=M+'rush_cushion')]
        write(A/f'patchouli_books/minsu_zhiguai/{locale}/entries/taoist_temple.json',dict(name=['道观与归观超度','Taoist Temples'][i],category=M+'basics',icon=M+'swift_tome',sortnum=8,pages=pages))


def resident_data():
    for role,goods in {'young':[('copper_coin',1,3),('talisman_paper',1,2)],
                       'elder':[('copper_coin',3,6),('talisman_paper',2,4),('cinnabar',1,2)]}.items():
        write(D/f'loot_table/entities/{role}_taoist.json',dict(type=V+'entity',
            random_sequence=M+f'entities/{role}_taoist',pools=[dict(rolls=1,entries=[dict(type=V+'item',name=M+name,
                functions=[dict(function=V+'set_count',count=dict(type=V+'uniform',min=lo,max=hi))])])
                for name,lo,hi in goods]))
    write(D/'advancement/taoist_friend.json',dict(parent=M+'first_material',display=dict(
        icon=dict(id=M+'copper_coin'),title=dict(translate='advancement.chinese_folklore.taoist_friend'),
        description=dict(translate='advancement.chinese_folklore.taoist_friend_desc'),
        frame='task',show_toast=True,announce_to_chat=False,hidden=False),
        criteria=dict(trade=dict(trigger=V+'impossible'))))


def generate():
    temple()
    resident_data()
    robes(False)
    robes(True)
    items()
    mural()
    guide()


if __name__=='__main__':
    generate()
