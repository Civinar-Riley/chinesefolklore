"""Cemetery encounters: crypts, hand-built relic models, clues and bilingual field notes."""
import json, random
from pathlib import Path
from PIL import Image, ImageDraw
from mortuary import A, D, M, V, Court, read, write, box


def crypt():
    c=Court(0,False);c.width,c.depth=9,17
    for x in range(9):
        for z in range(9):
            for y in range(6):
                wall=x in (0,8) or z in (0,8) or y in (0,5)
                c.put(x,y,z,'mossy_blue_bricks' if wall and (x+y+z)%5==0 else 'blue_bricks' if wall else V+'air')
    for z in range(7,16):
        step=z-6
        for x in range(2,7):
            for y in range(step,10):
                roof=step<=5 and y==step+4
                c.put(x,y,z,'blue_bricks' if x in (2,6) or roof else V+'air')
            if 3<=x<=5:c.put(x,step,z,'bluestone_stairs',facing='south')
    c.put(4,9,15,V+'jigsaw',dict(id=V+'jigsaw',name=M+'crypt_entry',target=M+'surface_entry',pool=V+'empty',final_state=M+'bluestone',joint='aligned'),orientation='up_south')
    c.put(4,1,1,'crypt_threshold')
    for x in (2,6):
        c.put(x,1,3,'stone_offering_stand',result=0);c.put(x,2,3,'ritual_candle',candles=3,lit=True)
    for head in (True,False):
        c.put(4,1,3 if head else 4,'wooden_coffin',None if head else dict(id=M+'coffin'),upright=False,head=head,open=False,facing='north',seal=1)
    for x in (1,7):
        c.put(x,3,2,V+'soul_lantern',hanging=True,waterlogged=False)
    c.save('single_chamber','grave_crypt',height=10)
    write(D/'worldgen/template_pool/grave_crypt.json',dict(name=M+'grave_crypt',fallback=V+'empty',elements=[dict(weight=1,element=dict(element_type=V+'single_pool_element',location=M+'grave_crypt/single_chamber',projection='rigid',processors=V+'empty'))]))
    from graves import layout,LAYOUTS
    pool=read(D/'worldgen/template_pool/small_cemetery.json')
    pool['elements']=[e for e in pool['elements'] if not e['element']['location'].endswith('_crypt')]
    # Surface:crypt weight 2:1, independent of the old coffin and barrel rolls.
    for e in list(pool['elements']):
        suffix=e['element']['location'].split('/')[-1];original=(1 if 'coffin' in suffix else 3)*(1 if 'barrel' in suffix else 3);e['weight']=original*2
        n=int(suffix[0]);c=layout(n,'coffin' in suffix,'barrel' in suffix)
        c.paper_display([(x,1,c.depth-5) for x in (4,6,8,10)],None)
        # Deliberate activation is the only source of encounter monsters in new cemeteries.
        mid=c.width//2;entry=c.depth-2
        c.put(mid,0,entry,V+'jigsaw',dict(id=V+'jigsaw',name=M+'surface_entry',target=M+'crypt_entry',pool=M+'grave_crypt',final_state=V+'air',joint='aligned'),orientation='down_south')
        for x in (mid-1,mid,mid+1):
            for z in (entry-1,entry):
                if x!=mid or z!=entry:c.put(x,0,z,V+'air')
        for x in (mid-2,mid+2):
            c.put(x,1,entry,'crypt_threshold');c.put(x,2,entry,V+'soul_lantern',hanging=False,waterlogged=False)
        c.save(suffix+'_crypt','small_cemetery',height=6)
        element=dict(e['element']);element['location']=M+'small_cemetery/'+suffix+'_crypt';pool['elements'].append(dict(weight=original,element=element))
    write(D/'worldgen/template_pool/small_cemetery.json',pool)
    settings=read(D/'worldgen/structure/small_cemetery.json');settings['size']=1;settings['max_distance_from_center']=32
    write(D/'worldgen/structure/small_cemetery.json',settings)


def textures():
    colors={'grave_jade':('#345d55','#628879','#233f3a'),'grave_bronze':('#96703e','#c49c59','#51472f'),
            'grave_paper':('#e9d9af','#fff0c8','#c3b48e'),'grave_charred':('#5c5146','#a49678','#302f2b'),
            'grave_red':('#8d342b','#bf5d40','#522b2b'),'grave_gold':('#d4b96c','#f8dda0','#9f8246'),
            'grave_wood':('#493426','#70513a','#2d2823'),'grave_soul':('#82c8bb','#c6eee2','#4d998f')}
    for name,palette in colors.items():
        im=Image.new('RGB',(32,32),palette[0]);p=ImageDraw.Draw(im);rng=random.Random(name)
        for i in range(180):
            x,y=rng.randrange(32),rng.randrange(32);p.point((x,y),rng.choice(palette))
        if name in ('grave_paper','grave_charred'):
            p.rectangle((2,2,29,29),outline=palette[2]);p.line((7,8,24,8),fill=palette[2]);p.line((8,12,23,12),fill=palette[2])
            for x in (10,16,22):
                for y in (16,21,25):p.line((x-2,y,x+1,y,x+1,y+2,x-1,y+2),fill='#514b3f')
        if name=='grave_jade':
            p.arc((2,2,29,29),0,300,fill='#94ab88',width=1)
        im.save(A/f'textures/block/{name}.png')


def models():
    def model(name,elements,tex):
        display={'gui':dict(rotation=[27,135,0],translation=[0,0,0],scale=[.85,.85,.85]),
                 'ground':dict(translation=[0,2,0],scale=[.5,.5,.5]),'fixed':dict(rotation=[0,180,0],scale=[.7,.7,.7]),
                 'firstperson_righthand':dict(rotation=[0,-35,0],translation=[1.5,2,1],scale=[.6,.6,.6]),
                 'firstperson_lefthand':dict(rotation=[0,35,0],translation=[1.5,2,1],scale=[.6,.6,.6]),
                 'thirdperson_righthand':dict(rotation=[0,0,0],translation=[0,1,0],scale=[.5,.5,.5]),
                 'thirdperson_lefthand':dict(rotation=[0,0,0],translation=[0,1,0],scale=[.5,.5,.5])}
        write(A/f'models/block/{name}.json',dict(textures={**{k:M+'block/'+v for k,v in tex.items()},'particle':M+'block/'+next(iter(tex.values()))},elements=elements,display=display))
        write(A/f'models/item/{name}.json',dict(parent=M+'block/'+name))
    for i,kind in enumerate(('epitaph_rubbing','grave_paper_effigy','tomb_beast')):
        for rested,route in ((True,'reposed'),(False,'plundered')):
            name=kind+'_'+route;tex=dict(base='grave_wood',paper='grave_paper' if rested else 'grave_charred',trim='grave_gold' if rested else 'grave_bronze',body='grave_jade' if rested else 'grave_bronze',red='grave_red')
            if i==0:
                els=[box([2,0,2],[14,1,14],'base'),box([3,1,3],[13,1.4,13],'paper')]
                for z in (2.5,12.5):els.append(box([2.5,1,z],[13.5,2,z+1],'trim'))
            elif i==1:
                els=[box([4,0,4],[12,1,12],'base'),box([5,1,6],[7.5,4,10],'paper'),box([8.5,1,6],[11,4,10],'paper'),
                     box([4.5,4,5.5],[11.5,10,10.5],'paper'),box([6,10,6],[10,13.5,10],'paper'),box([5.5,13.5,5.5],[10.5,14.2,10.5],'red'),
                     box([2,7,6],[4.5,9,10],'paper'),box([11.5,7,6],[14,9,10],'paper'),box([4.4,4,5.3],[11.6,5,5.5],'red'),
                     box([7.5,5,5.2],[8.5,10,5.5],'red')]
                for x in (6.5,8.8):els.append(box([x,11.5,5.8],[x+.7,12.2,6],'base'))
            else:
                els=[box([2,0,2],[14,2,14],'base'),box([3,2,3],[13,3,13],'trim'),box([4,3,5],[12,7,12],'body'),
                     box([4,7,4],[12,11,10],'body'),box([5,7,2.5],[11,9,5],'body'),box([4,10,4],[5.5,13,6],'body'),
                     box([10.5,10,4],[12,13,6],'body'),box([6,6,2.2],[10,7,3],'trim')]
                for x in (4,9):
                    for z in (4,10):els.append(box([x,3,z],[x+3,5,z+3],'body'))
                for x in (5,10):els.append(box([x,9,3.7],[x+1,10,4],'trim'))
            model(name,els,tex)
            write(A/f'blockstates/{name}.json',dict(variants={'facing='+f:dict(model=M+'block/'+name,y=j*90) for j,f in enumerate(('north','east','south','west'))}))
    lamp=[box([4,0,4],[12,1.5,12],'trim'),box([4.5,1.5,4.5],[11.5,2.5,11.5],'wood'),box([5,2.5,5],[11,10.5,11],'glow'),
          box([4,10.5,4],[12,12,12],'trim'),box([5.5,12,5.5],[10.5,13,10.5],'wood'),box([6,13,7.5],[7,16,8.5],'trim'),
          box([9,13,7.5],[10,16,8.5],'trim'),box([6,15,7.5],[10,16,8.5],'trim')]
    for x in (4.5,10.5):
        for z in (4.5,10.5):lamp.append(box([x,2.5,z],[x+1,10.5,z+1],'trim'))
    model('soul_guiding_lamp',lamp,dict(wood='grave_wood',trim='grave_bronze',glow='grave_soul'))
    write(A/'blockstates/soul_guiding_lamp.json',dict(variants={'hanging=false':dict(model=M+'block/soul_guiding_lamp'),'hanging=true':dict(model=M+'block/soul_guiding_lamp')}))
    tube=[box([4,0,4],[12,1,12],'trim'),box([4.5,1,4.5],[11.5,10,11.5],'wood'),box([4,9,4],[12,10,12],'trim'),box([6,3,4.3],[10,7,4.5],'red')]
    for x,z,h in ((5.5,5.5,15),(8,6,14),(6,8.5,13),(9,9,15.5)):
        tube.append(box([x,8,z],[x+1, h,z+1],'paper'));tube.append(box([x,11,z-.1],[x+1,11.7,z],'red'))
    model('spirit_lot_tube',tube,dict(wood='grave_wood',trim='grave_gold',red='grave_red',paper='grave_paper'))
    write(A/'models/item/spirit_lot_tube.json',dict(parent=M+'block/spirit_lot_tube'))
    write(A/'models/block/crypt_threshold.json',dict(parent=V+'block/cube_all',textures=dict(all=M+'block/meander_stone_bricks')))
    write(A/'models/item/crypt_threshold.json',dict(parent=M+'block/crypt_threshold'))
    write(A/'blockstates/crypt_threshold.json',dict(variants={'':dict(model=M+'block/crypt_threshold')}))
    original=read(A/'models/block/stone_offering_stand.json')
    for result,texture in ((1,'grave_jade'),(2,'grave_bronze')):
        resolved=json.loads(json.dumps(original));resolved['textures']['trim']=M+'block/'+texture
        resolved['elements'] += [box([2,16,3],[14,16.25,13],'trim')]
        write(A/f'models/block/stone_offering_stand_{result}.json',resolved)
    write(A/'blockstates/stone_offering_stand.json',dict(variants={'result='+str(i):dict(model=M+'block/stone_offering_stand'+('' if i==0 else '_'+str(i))) for i in range(3)}))


TEXT={
 'title':('墓中旧事','Stories Beneath the Stones'),'encounter_0':('孤魂未安','A Soul at Unrest'),'encounter_1':('纸人守墓','The Paper Guardian'),'encounter_2':('旧封将破','The Failing Seal'),
 'crypt':('地下墓室','Burial Chamber'),'read':('读碑','Read epitaph'),'inspect':('查看现场','Examine site'),'ask':('问灵','Ask the spirits'),
 'offer0':('供糯米饭','Offer rice'),'offer1':('供苹果','Offer apple'),'offer2':('添纸钱','Offer paper'),'repair':('补符加钉','Seal and nail'),
 'breach':('破禁取物…','Disturb the grave…'),'confirm_breach':('确认破禁：将惊动墓主','Confirm: awaken the guardian'),
 'unread':('碑上还有未读的旧事。先到墓碑前读一读。','The inscription is unread. Examine the gravestone first.'),
 'unseen':('还没有调查供台、棺木或墓室内的遗痕。','The altar, coffin or chamber still needs examining.'),
 'day':('白天可调查备料，入夜后方可启动事件。','Investigate by day; begin the encounter at night.'),
 'cost':('依碑文判断所需供品，前往供台完成仪式。','Choose the offering from the clues, then use the altar.'),
 'offering_cost':('成功才扣：香×1、纸钱×2、所选供品×1','On success: 1 incense, 2 paper + 1 offering'),
 'seal_cost':('成功才扣：香×1、镇尸符×1、桃木钉×1','On success: incense, sealing charm, coffin nail'),
 'once':('同一处墓地，全世界共结算一次核心奖励。','One shared core reward per natural site.'),
 'once_done':('此地已有处理记录，继续寻找下一处墓地。','This site is resolved. Seek another cemetery.'),
 'rested':('安魂已毕。供台归整，此地不再新生游魂。','The dead rest. The altar is restored; no new ghosts will spawn here.'),
 'breached':('禁制已破，墓主已伏。此地留下了开启的旧痕。','The guardian is overcome. The disturbed grave records your passage.'),
 'break_warning':('主墓不可轻动。调查界面可选择安魂，或确认破禁迎战。','Disturbing this grave awakens its guardian. Choose a route in the inquiry.'),
 'warning_0':('掘开主墓会惊动墓主游魂。准备法器后再确认。','Opening the grave will awaken its ghost. Ready your ritual weapon.'),
 'warning_1':('守墓纸人即将现出真身。确认后将展开战斗。','The paper guardian will reveal itself. Confirm to begin combat.'),
 'warning_2':('揭符开棺将唤醒清朝僵尸。可击败它，或定身后加钉重新封存。','The coffin holds a Qing zombie. Defeat it, or seal it and reinforce the coffin with a nail.'),
 'wrong_offering':('供品与碑文不合，仪式尚未开始，物品没有消耗。','The offering does not match the epitaph. Nothing was consumed.'),
 'need_clues':('先读碑并查看现场，备齐所需供品后再试。','Read the epitaph, examine the site and gather the offerings.'),
 'peaceful':('和平难度请采用安魂路线。','Use the repose route in Peaceful difficulty.'),
 'blocked':('供台周围没有足够空地，请清出两格高的通道。','Clear a two-block-high space around the altar.'),
 'ritual_progress':('安魂仪式进行中：%s 秒；离场中断不扣供品。','Repose: %s s remaining. Leaving keeps your offerings.'),
 'need_incense':('需要一支香。','A stick of incense is required.'),'guiding':('魂灯已引住游魂；收灯或目标受伤会中断。','The ghost follows your lamp. Stow it or hurt the ghost to stop.'),
 'guide_invalid':('先显形；只能引导一只未被仪式占用的普通游魂。','Reveal an ordinary, unclaimed ghost first. One soul at a time.'),
 'lamp_tip':('右键已显形游魂引导；双手均可。每支香供持灯人引魂60秒，闲置保留余时；也可摆放照明。','Use on a revealed ghost in either hand. Each incense grants its bearer 60 active seconds; idle time is saved. Can be placed as a light.'),
 'slips_tip':('对天然墓碑或供台问灵：每阶段提示用香一支，同条重看免费。','Use on a natural grave or altar. One incense per stage hint; rereading is free.'),
 'hint_read':('先细读墓碑。所念之物或旧封的损伤写在碑上。','Read the epitaph first. It names what is missed or what weakened the seal.'),
 'hint_scene':('查看供台与棺木；若有向下石阶，应进入墓室查明遗痕。','Examine the altar or coffin. Follow descending stairs into any burial chamber.'),
 'hint_ritual':('守在供台附近等候仪式完成，供品将在成功时扣除。','Remain near the altar until the rite ends. Offerings are taken only on success.'),
 'hint_fight':('墓主尚在。击败刚被唤醒的守卫，便可处理此地。','Overcome the awakened guardian to resolve this site.'),
 'hint_reseal':('可击败僵尸；也可先用镇尸符，再携桃木钉守在供台附近重新封存。','Defeat the zombie, or bind it and bring a coffin nail near the altar to reseal it.'),
 'exchange_title':('墓地遗物','Cemetery Relics'),'exchange_cost':('任选两件墓地纪念物，换指定遗物。','Exchange any two mementos for a chosen relic.'),
 'exchange_count':('持有纪念物：%s 件','Mementos carried: %s'),'exchange_lamp':('换引魂灯','Guiding lamp'),'exchange_slips':('换问灵签筒','Spirit lot tube'),
 'seek':('打听未完成墓地','Ask about an unresolved grave'),'searching':('老道士正在辨认墓地方位…','The elder is divining an unresolved cemetery…'),
 'clue':('未完成墓地在%s方，已记入罗盘寻迹。','An unresolved cemetery lies %s. Your luopan remembers the trail.'),
 'no_clue':('近处未找到合适的墓地线索，换个地方再问问。','No suitable cemetery was found nearby. Try asking elsewhere.'),
}


def language():
    wishes=[('半碗糯米饭','a bowl of rice'),('秋日的红苹果','a red autumn apple'),('寄往家乡的纸钱','paper money for home')]
    for v,(zh,en) in enumerate(wishes):
        TEXT[f'epitaph_0_{v}']=(f'碑文：生前所念，不过{zh}。莫扰眠者，愿有归期。',f'Epitaph: In life, only {en} was missed. Let the sleeper rest.')
        TEXT[f'scene_0_{v}']=(f'供台留着旧供痕，应补上{zh}；点香后可显现此地魂影。',f'The worn offering marks suggest {en}. Incense will reveal this grave’s soul.')
        TEXT[f'epitaph_1_{v}']=(f'碑文：纸人守旧约，以{zh}为信，待故人归。',f'Epitaph: The paper guardian waits for {en}, the keepsake of an old promise.')
        TEXT[f'scene_1_{v}']=(f'纸人袖中夹着旧约，与{zh}相合。将信物供回，再点香安置纸人。',f'A note in the guardian’s sleeve names {en}. Return it as an offering and light incense.')
        TEXT[f'epitaph_2_{v}']=(('碑文：封符色褪，棺钉已松。须以新符与棺钉固封。','碑文：夜闻棺响，旧钉生锈。补符加钉，勿轻揭棺。','碑文：旧封将破，朱印渐残。新符镇身，棺钉固木。')[v],('Epitaph: Faded paper, loosened nails. Renew the charm and the coffin nails.','Epitaph: The coffin knocks at night. Renew its charm and nails.','Epitaph: The seal is failing. A fresh charm binds the body; nails secure the wood.')[v])
        TEXT[f'scene_2_{v}']=(('残符裂开一道，棺边留着松动的钉孔。','棺缝透出阴气，锈钉旁有残碎朱符。','棺盖微震，符纸已朽。补符与加钉缺一不可。')[v],('A torn charm and loose nail holes mark the coffin.','Cold air seeps beside rusty nails and faded vermilion paper.','The lid trembles. Both the charm and the nails need replacing.')[v])
        for event in (0,1):TEXT[f'hint_ready_{event}_{v}']=(f'应供{zh}，另备纸钱两张与香一支。到供台选择相应供品。',f'Offer {en}, plus two joss papers and one incense, at the altar.')
        TEXT[f'hint_ready_2_{v}']=('备好镇尸符一张、桃木钉一枚与香一支，在供台补符加钉。','Bring a sealing charm, a coffin nail and one incense. Repair the seal at the altar.')
    names={'soul_guiding_lamp':('引魂灯','Soul Guiding Lamp'),'spirit_lot_tube':('问灵签筒','Spirit Lot Tube'),'crypt_threshold':('墓室回纹门石','Crypt Threshold')}
    for kind,zh,en in [('epitaph_rubbing','墓志拓片','Epitaph Rubbing'),('grave_paper_effigy','守墓纸偶','Grave Paper Effigy'),('tomb_beast','镇墓兽摆件','Tomb Guardian Figurine')]:
        for route,z,r in [('reposed','安魂','Repose'),('plundered','破禁','Disturbance')]:names[kind+'_'+route]=(zh+'·'+z,en+' — '+r)
    for i,locale in enumerate(('zh_cn','en_us')):
        p=A/f'lang/{locale}.json';lang=read(p)
        for key,values in TEXT.items():lang['grave.chinese_folklore.'+key]=values[i]
        for key,values in names.items():lang[('item.' if key=='spirit_lot_tube' else 'block.')+'chinese_folklore.'+key]=values[i]
        lang['taoist.chinese_folklore.page4']=('墓地遗物','Grave relics')[i];lang['field_tools.chinese_folklore.grave']=('墓地','Cemetery')[i]
        for key,zh,en in [('grave_investigator','碑上旧事','Stories on Stone'),('grave_resolver','墓中有归','Rest or Reckoning'),('grave_collector','六物成藏','Six Memories')]:
            lang['advancements.chinese_folklore.'+key+'.title']=(zh,en)[i]
        for key,zh,en in [('grave_investigator','调查一处天然墓地的碑文或现场。','Investigate an epitaph or clue at a natural grave.'),('grave_resolver','以安魂或破禁完成一处天然墓地。','Resolve a natural grave by repose or disturbance.'),('grave_collector','曾获得三类事件、两条路线的全部六种纪念物。','Discover all six mementos from three encounters and two routes.')]:
            lang['advancements.chinese_folklore.'+key+'.description']=(zh,en)[i]
        write(p,lang)


def loot_and_progress():
    for name in ['soul_guiding_lamp','crypt_threshold']+[k+'_'+r for k in ('epitaph_rubbing','grave_paper_effigy','tomb_beast') for r in ('reposed','plundered')]:
        write(D/f'loot_table/blocks/{name}.json',dict(type=V+'block',pools=[dict(rolls=1,entries=[dict(type=V+'item',name=M+name)],conditions=[dict(condition=V+'survives_explosion')])]))
    for tool,names in [('pickaxe',['crypt_threshold','tomb_beast_reposed','tomb_beast_plundered']),('axe',['grave_paper_effigy_reposed','grave_paper_effigy_plundered'])]:
        p=D.parent/f'minecraft/tags/block/mineable/{tool}.json';tag=read(p)
        tag['values']=list(dict.fromkeys(tag['values']+[M+n for n in names]));write(p,tag)
    for key,icon,parent in [('grave_investigator','gravestone','chinese_folklore:incense_lit'),('grave_resolver','soul_guiding_lamp',M+'grave_investigator'),('grave_collector','tomb_beast_reposed',M+'grave_resolver')]:
        if key=='grave_investigator':parent=None
        a=dict(display=dict(icon=dict(id=M+icon),title=dict(translate='advancements.chinese_folklore.'+key+'.title'),description=dict(translate='advancements.chinese_folklore.'+key+'.description'),frame='challenge' if key=='grave_collector' else 'task',show_toast=True,announce_to_chat=True,hidden=False),criteria=dict(complete=dict(trigger=V+'impossible')))
        if parent:a['parent']=parent
        else:a['display']['background']='minecraft:textures/gui/advancements/backgrounds/stone.png'
        write(D/f'advancement/{key}.json',a)


def guide():
    paragraphs=[
      ('白日读碑、查看供台，入夜再主动选择安魂或破禁。每处天然墓地共有一个主事件：孤魂未安、纸人守墓或旧封将破。普通墓地在石制供台完成简化仪式，现场香火会显现对应魂影。',
       'Read epitaphs and examine offerings by day; choose repose or disturbance at night. Each natural cemetery holds one encounter: an unrestful soul, a paper guardian or a failing seal. The on-site altar supports a simple rite and reveals its soul with incense.'),
      ('碑文与现场共同说明供品。选错不扣物品；正确仪式需守候十秒，成功才扣香、纸钱和供品。旧封则需镇尸符、桃木钉和香。离场、战败均可重试并更换路线。破禁前须再次确认，和平难度只可安魂。',
       'The epitaph and physical traces identify the offering. Wrong choices cost nothing. Remain through the ten-second rite; costs are paid on success. Failing seals need a sealing charm, coffin nail and incense. Interrupted attempts can be retried using either route. Disturbance requires confirmation; Peaceful supports repose.'),
      ('约三分之一的小型墓地下接一间墓室。回纹门石与魂灯夹着向下的石阶，进入后调查供台与棺木。墓室保底一件实用遗物。每处完成必得铜钱、灵墨、成品符和对应路线的纪念物，全队共一份实物，参与者各得经验与记录。',
       'About one third of cemeteries connect to a burial chamber. Soul lights and carved thresholds mark the descending stairs. Investigate the altar inside. Chambers guarantee a practical relic. Every resolution gives coins, ink, charms and a route memento: one shared bundle, with individual experience and records for contributors.'),
      ('引魂灯：先显形，再用主手或副手右键普通游魂。一次引导一只，收灯、远离或目标受伤即中断；一支香供持灯人60秒有效引魂时间，闲置保留余时。灯也可摆放照明。问灵签筒：对墓碑或供台使用，每阶段一条提示用香一支，同条重看免费。',
       'Soul Guiding Lamp: reveal an ordinary ghost, then use the lamp in either hand. One soul follows at a time. Stowing the lamp, moving away or hurting the ghost ends guidance. One incense grants its bearer 60 active seconds, with unused time saved. The lamp can also be placed. Spirit Lot Tube: use on the grave or altar for a stage hint; one incense per new hint, free rereading.'),
      ('墓志拓片、守墓纸偶、镇墓兽各分安魂与破禁两种，共六种可摆放收藏。任选两件交给老道士，可换指定引魂灯或问灵签筒。老道士也能指点未完成墓地方位；罗盘切换寻迹后追踪当前墓地线索。',
       'Epitaph rubbings, paper effigies and tomb guardians each have repose and disturbance appearances: six placeable mementos. The elder exchanges any two for a chosen practical relic and can point toward an unresolved cemetery. Set your luopan to trail mode to follow the current grave clue.'),
      ('同一地点按整个世界只结算一次，拆放墓碑、移动棺木或换人都不会重置。完成后供台与记录留下处理结果，停止新增游魂。旧天然墓地首次主动调查时可获得一次新增地表事件；地下墓室只在新区域生成。自建墓地保留装饰与普通仪式用途。',
       'A natural site resolves once per world. Replacing stones, moving coffins or changing players cannot reset it. The altar and inquiry preserve the outcome, and new ghost spawns cease. Existing natural graves gain one surface encounter on first investigation; chambers generate only in new terrain. Player-built graves remain usable for decoration and ordinary rites.')]
    for i,locale in enumerate(('zh_cn','en_us')):
        pages=[dict(type='patchouli:text',text=p[i]) for p in paragraphs]
        pages += [dict(type='patchouli:spotlight',item=M+'soul_guiding_lamp',text=TEXT['lamp_tip'][i]),dict(type='patchouli:spotlight',item=M+'spirit_lot_tube',text=TEXT['slips_tip'][i]),dict(type='patchouli:crafting',recipe=M+'gravestone',recipe2=M+'grave_soil'),dict(type='patchouli:crafting',recipe=M+'stone_offering_stand',recipe2=M+'joss_paper')]
        write(A/f'patchouli_books/minsu_zhiguai/{locale}/entries/graves.json',dict(name=('荒坟与墓地','Graves and Cemeteries')[i],category=M+'basics',icon=M+'gravestone',sortnum=9,pages=pages))


def generate():
    textures();models();crypt();language();loot_and_progress();guide()


if __name__=='__main__':generate()
