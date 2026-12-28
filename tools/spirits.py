"""Wandering ghosts, lacquer offering plates and the altar's fifth rite."""
import random
from PIL import Image, ImageDraw, ImageColor
from mortuary import A, D, M, V, ROOT, box, read, write


def portrait(revealed):
    # UV layout follows GhostRenderer.Robe. Keep the face readable at night.
    img = Image.new('RGBA', (64, 64))
    pen = ImageDraw.Draw(img)
    rng = random.Random(9017)
    pale, cloth, jade, ink, hair = '#e1e5db', '#a6bfbe', '#4d8087', '#212e40', '#35465a'
    gold = '#ffc869' if revealed else '#96e3d9'
    skin = '#d9ddce' if revealed else '#b1cdd2'
    def rect(x,y,w,h,color):
        pen.rectangle((x,y,x+w-1,y+h-1),fill=color)
    rect(0,0,32,16,hair)
    rect(32,0,20,11,ink)
    for x in [0,2,7,12,19,23,26,33,36,40,45,49]:
        rect(x,2,1,9,'#4c6071')
    rect(52,0,12,5,hair)
    rect(32,12,18,2,gold)
    rect(8,10,8,6,skin)
    rect(8,9,2,4,ink)
    rect(10,10,1,2,hair)
    rect(15,9,1,6,ink)
    rect(9,12,2,1,ink)
    rect(13,12,2,1,ink)
    for x in (10,13):
        rect(x,12,1,1,gold)
        rect(x,13,1,1,'#7f9da6')
    rect(11,14,2,1,'#718791')
    rect(0,16,24,15,cloth)
    rect(32,16,20,16,cloth)
    rect(52,16,12,5,skin)
    rect(0,32,32,15,cloth)
    for x,y,w,h in [(0,20,24,11),(32,21,20,11),(0,38,32,9)]:
        for i in range(w):
            rect(x+i,y,1,h,rng.choice([pale,cloth,'#becfc9','#c4d2cc']))
        rect(x,y+h-3,w,2,jade)
        rect(x,y+h-2,w,1,ink)
        rect(x,y+h-1,w,1,pale)
        for i in range(0,w,4):
            rect(x+i,y+h-3,1,1,gold)
    # Folded collar, knotted sash and frayed hem.
    for i in range(4):
        rect(5+i,20+i,2,1,ink)
    for i in range(6):
        rect(10-i,20+i,2,1,jade)
        rect(10-i,20+i,1,1,pale)
    rect(0,49,28,7,ink)
    rect(5,54,9,1,jade)
    rect(10,54,2,2,gold)
    rect(12,38,1,4,jade)
    rect(12,41,1,1,gold)
    rect(32,37,14,6,hair)
    rect(32,42,14,1,jade)
    for x in (1,5,7,10,14,18,22,25,29):
        rect(x,45,1,2,(0,0,0,0))
    for y in range(64):
        for x in range(64):
            r,g,b,a=img.getpixel((x,y))
            if a:
                alpha=246 if revealed else (190 if y<32 else 148)
                img.putpixel((x,y),(r,g,b,alpha))
    img.save(A/'textures/entity'/('ghost_revealed.png' if revealed else 'wandering_ghost.png'))


def plate():
    name='offering_plate'
    path=M+'block/'+name
    img=Image.new('RGB',(16,16),'#602127')
    pen=ImageDraw.Draw(img)
    for i,color in enumerate(['#361e22','#ad4936','#da9b51','#6d2223','#933125','#bd4b30','#8e2b22']):
        pen.rectangle((i,i,15-i,15-i),outline=color)
    pen.rectangle((7,7,8,8),fill='#de9f53')
    img.save(A/'textures/block/offering_plate.png')
    parts=[box([4,0,4],[12,1,12], 'plate'),box([2,1,2],[14,2,14], 'plate')]
    for a,b in [([2,2,2],[14,3,3]),([2,2,13],[14,3,14]),([2,2,3],[3,3,13]),([13,2,3],[14,3,13])]:
        parts.append(box(a,b,'plate'))
    write(A/'models/block/offering_plate.json',dict(parent=V+'block/block',textures=dict(plate=path,particle=path),elements=parts))
    write(A/'models/item/offering_plate.json',dict(parent=path))
    # The lunch bowl has its own porcelain foot, blue band, rim and domed rice.
    ceramic=Image.new('RGB',(16,16),'#edece3')
    blue=ImageDraw.Draw(ceramic)
    blue.rectangle((0,4,15,6),fill='#385787')
    blue.rectangle((0,11,15,11),fill='#6884aa')
    for x in range(1,16,4):
        blue.rectangle((x,7,x+1,9),fill='#6a98b6')
    ceramic.save(A/'textures/block/bowl_ceramic.png')
    grain=Image.new('RGB',(16,16),'#fff6db')
    rng=random.Random(376)
    for _ in range(54):
        grain.putpixel((rng.randrange(16),rng.randrange(16)),ImageColor.getrgb(rng.choice(('#e7dece','#fcffff','#f1ebdf'))))
    grain.save(A/'textures/block/cooked_rice.png')
    bowl=[]
    for y,size,h in [(2,4,1),(3,6,1),(4,8,2),(6,9,1)]:
        low,high=8-size/2,8+size/2
        tier=box([low,y,low],[high,y+h,high],'bowl')
        uv={2:[0,2,16,4],3:[0,7,16,10],4:[0,4,16,12],6:[0,0,16,3]}[y]
        for side in ('north','south','east','west'):
            tier['faces'][side]=dict(texture='#bowl',uv=uv)
        bowl.append(tier)
    bowl.extend([box([4,7,4],[12,8,12],'rice'),box([5,8,5],[11,9,11],'rice')])
    write(A/'models/block/rice_offering.json',dict(textures=dict(plate=path,particle=path,bowl=M+'block/bowl_ceramic',rice=M+'block/cooked_rice'),elements=parts+bowl))
    write(A/'blockstates/offering_plate.json',dict(variants={'rice=false':dict(model=path),'rice=true':dict(model=M+'block/rice_offering')}))
    loot=read(D/'loot_table/blocks/gravestone.json')
    loot['pools'][0]['entries'][0]['name']=M+name
    write(D/'loot_table/blocks/offering_plate.json',loot)
    axes=ROOT/'data/minecraft/tags/block/mineable/axe.json'
    tag=read(axes)
    if M+name not in tag['values']:
        tag['values'].append(M+name)
        write(axes,tag)
    write(D/'recipe/offering_plate.json',dict(type=V+'crafting_shapeless',ingredients=[dict(tag=V+'planks')]*2+[dict(item=V+'bowl')],
                                              result=dict(id=M+name,count=2)))
    adv=read(D/'advancement/recipes/peach_nail.json')
    adv['criteria']['material']['conditions']['items'][0]['items']=V+'bowl'
    adv['rewards']['recipes']=[M+name]
    write(D/'advancement/recipes/offering_plate.json',adv)


def ghost():
    for revealed in (True,False):
        portrait(revealed)
    name=M+'wandering_ghost'
    write(A/'models/item/wandering_ghost_spawn_egg.json',dict(parent=V+'item/template_spawn_egg'))
    write(D/'tags/worldgen/structure/haunts.json',dict(replace=False,values=[M+n for n in ('lonely_grave','small_cemetery','mortuary')]))
    write(D/'tags/entity_type/supernatural.json',dict(replace=False,values=read(D/'tags/entity_type/zombie_like.json')['values']+[name,M+'hostile_paper_doll']))
    write(D/'tags/damage_type/physical.json',dict(replace=False,values=[V+n for n in
          ('player_attack','mob_attack','mob_attack_no_aggro','sting','arrow','trident','thrown')]))
    write(D/'neoforge/biome_modifier/wandering_ghost.json',dict(type='neoforge:add_spawns',biomes='#'+M+'has_structure/graves',
          spawners=[dict(type=name,weight=8,minCount=1,maxCount=1)]))
    coins=dict(type=V+'item',name=M+'copper_coin',functions=[dict(function=V+'set_count',count=dict(type=V+'uniform',min=1,max=2))])
    write(D/'loot_table/entities/wandering_ghost.json',dict(type=V+'entity',pools=[dict(rolls=1,entries=[coins])]))

def texts(locale,zh):
    path=A/f'lang/{locale}.json'
    lang=read(path)
    for key,cn,en in [
        ('block.chinese_folklore.offering_plate','供盘','Offering Plate'),
        ('entity.chinese_folklore.wandering_ghost','游魂','Wandering Ghost'),
        ('item.chinese_folklore.wandering_ghost_spawn_egg','游魂刷怪蛋','Wandering Ghost Spawn Egg'),
        ('rite0','法铃开光','Bless'), ('rite1','驱除尸毒','Cure'),('rite4','超度游魂','Repose'),
        ('taoist.chinese_folklore.ghostJob','平息亡魂','Restless Souls'),
        ('taoist.chinese_folklore.task2','在法坛超度三名自然游魂。','Lay 3 wild ghosts to rest.'),
        ('taoist.chinese_folklore.repose_reward','雷击卷 · 10 经验','Thunder · 10 XP'),
        ('ghost_missing','未发现已显形游魂','No revealed ghost nearby'),
        ('plate_count','%s　%s / 16','%s  %s / 16'),
        ('plate_limit','每盘只能放同一种食物，最多十六份','Use one kind of food, up to 16 servings.'),
        ('lack_count','缺 %s','Need %s'),
        ('repose_layout','供盘盛糯米饭，桌上放三张纸钱。点燃双烛与鼎中两支香，让六格内的游魂保持显形。',
         'Put sticky rice in the plate and 3 joss papers on the altar. Light 2 candles and 2 sticks in the ding. Reveal a ghost within 6 blocks.')]:
        lang[key if '.' in key else 'fuzhou.chinese_folklore.'+key]=cn if zh else en
    write(path,lang)
    pages=[dict(type='patchouli:text',text=(
        '夜行义庄、荒坟和小型墓地时，留意离地的衣角。游魂会隐身四秒，此时仍可命中，普通物理伤害减半。$(br2)用显形符探查身边十二格。游魂现身二十秒，期间失去减伤。后来走进范围的游魂不会显形。' if zh else
        'Look for floating robes near graves and mortuaries at night. Ghosts vanish for four seconds. They can still be hit, but take half physical damage.$(br2)Use Revelation within 12 blocks to restore full damage for 20 seconds. Late arrivals stay hidden.')),
        dict(type='patchouli:crafting',recipe=M+'offering_plate',recipe2=M+'sticky_rice_bowl'),
        dict(type='patchouli:text',text=(
        '在供桌周围摆好供盘、两支红烛和有灰的鼎。右键把一碗糯米饭放进盘中，空手可取回。把三张纸钱分开放在桌上，点燃双烛和鼎中两支香。$(br2)引游魂到桌心六格内，显形后潜行空手右键供桌，选「超度游魂」。十秒后返还空碗，得五点经验。中途关窗不扣供品。' if zh else
        'Put a rice bowl in a plate, 3 joss papers on the altar. Light 2 red candles and 2 sticks in an ash-filled ding.$(br2)Reveal a ghost within 6 blocks. Sneak-use the altar empty-handed and choose Repose. Keep it revealed for 10 s to get a bowl and 5 XP. Close to cancel.'))]
    pages.append(dict(type='patchouli:text',text=(
        '老道士有一项「平息亡魂」委托。先接下，再亲自超度三名自然生成的游魂。每名只记一次。击杀、刷怪蛋和指令生成的目标都不算。$(br2)回道观可领雷击残卷一卷和十点经验。读卷之后，用铜锭在制符台描绘图样。' if zh else
        'Accept Restless Souls from the elder before laying three wild ghosts to rest. Only your own successful rites count. Kills, spawn eggs and commands do not count.$(br2)Claim a Thunder scroll and 10 XP. Read it and trace the pattern with a copper ingot.')))
    write(A/f'patchouli_books/minsu_zhiguai/{locale}/entries/ghost.json',dict(name='游魂与超度' if zh else 'Laying Ghosts to Rest',
          category=M+'basics',icon=M+'offering_plate',sortnum=11,pages=pages))


def generate():
    ghost()
    plate()
    for locale in ('zh_cn','en_us'):
        texts(locale,locale=='zh_cn')


if __name__=='__main__':
    generate()
