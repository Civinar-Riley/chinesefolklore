"""Animal spawns, harvests, food and the two new commission entries."""
from mortuary import A, D, M, V, read, write, box
from PIL import Image, ImageDraw
from relics import grain, tile, INK, RUST, RED, GOLD, HIGH

T = A / 'textures'
FOODS = {
    'venison': ('生鹿肉', 'Raw Venison'), 'cooked_venison': ('烤鹿肉', 'Roast Venison'),
    'raw_crocodile': ('生鳄鱼肉', 'Raw Crocodile'), 'cooked_crocodile': ('烤鳄鱼肉', 'Grilled Crocodile'),
    'baozi': ('包子', 'Stuffed Bun'), 'tangyuan': ('汤圆', 'Tangyuan'),
    'nian_gao': ('年糕', 'New Year Rice Cakes'), 'tanghulu': ('糖葫芦', 'Candied Berries'),
    'tonic_soup': ('十全大补汤', 'Restorative Soup')}
MATERIALS = {'deer_velvet': ('鹿茸', 'Velvet Antler'), 'deer_blood': ('鹿血', 'Deer Blood'),
             'deer_hide': ('鹿皮', 'Deer Hide'), 'crocodile_hide': ('鳄鱼皮', 'Crocodile Hide')}


def recipe(name, obj, material):
    write(D / f'recipe/{name}.json', obj)
    write(D / f'advancement/recipes/{name}.json', dict(parent=V+'recipes/root', criteria=dict(
        material=dict(trigger=V+'inventory_changed', conditions=dict(items=[dict(items=material)]))),
        rewards=dict(recipes=[M+name])))


def shapeless(name, n, parts, output=None):
    ingredients = [dict(tag=s[1:]) if s.startswith('#') else dict(item=s) for s in parts]
    recipe(name, dict(type=V+'crafting_shapeless', category='misc', ingredients=ingredients,
                      result=dict(id=output or M+name, count=n)), parts[0])


def tag(group, name, adds):
    path = D.parent / f'minecraft/tags/{group}/{name}.json'
    data = read(path) if path.exists() else dict(replace=False, values=[])
    for item in adds:
        if M+item not in data['values']:
            data['values'].append(M+item)
    write(path, data)


def item_model(name):
    write(A / f'models/item/{name}.json', dict(parent=V+'item/generated', textures=dict(layer0=M+'item/'+name)))


def localize(labels):
    for index, lang in enumerate(['zh_cn','en_us']):
        path = A / f'lang/{lang}.json'
        data = read(path)
        for key, values in labels.items():
            k = key if key.startswith('death.') else key.replace('.', '.chinese_folklore.', 1)
            data[k] = values[index]
        write(path, data)


def resources():
    labels = {'entity.deer': ('鹿','Sika Deer'), 'entity.crocodile': ('鳄鱼','Crocodile'),
              'item.deer_spawn_egg': ('鹿刷怪蛋','Sika Deer Spawn Egg'),
              'item.crocodile_spawn_egg': ('鳄鱼刷怪蛋','Crocodile Spawn Egg'),
              'block.crocodile_head': ('鳄鱼头壁挂','Mounted Crocodile Head'),
              'fuzhou.dog_follow': ('黑狗会跟着你','Your dog will follow you.'),
              'fuzhou.dog_sit': ('黑狗会在原地等你','Your dog will sit and wait.'),
              'fuzhou.dog_guard': ('黑狗开始看家 · 范围 16 格','Your dog is guarding this spot within 16 blocks.'),
              'taoist.medicineJob': ('搜集药材','Gather Remedies'),
              'taoist.patrolJob': ('夜间巡查','Night Watch'),
              'taoist.task4': ('交糯米 4 份和鹿茸 1 份。','Bring 4 sticky rice and 1 velvet antler.'),
              'taoist.task5': ('夜间击杀 5 名野外或遗迹志怪。','Slay 5 wild spirits or undead at night.'),
              'taoist.medicine_reward': ('驱邪符×2 · 10 经验','2 Cleansing Talismans · 10 XP'),
              'taoist.patrol_reward': ('%s 铜钱 · 灵墨×2 · 10 经验','%s coins · 2 ink · 10 XP'),
              'taoist.moreJobs': ('下页  1 / 2','Next  1 / 2'), 'taoist.firstJobs': ('上页  2 / 2','Back  2 / 2'),
              'taoist.discount': ('官服整单省 %s 枚','Official discount · %s coins'),
              'death.attack.chinese_folklore.crocodile_bite': ('%s 被 %s 咬住拖走了','%s was dragged away by %s'),
              'death.attack.chinese_folklore.crocodile_bite.player': ('%s 被 %s 逼进了鳄鱼口中','%s was driven into a crocodile’s jaws by %s')}
    for name, pair in (MATERIALS | FOODS).items():
        item_model(name)
        labels['item.'+name] = pair
    localize(labels)
    for species, biomes, weight, low, high in [
            ('black_dog', 'plains forest birch_forest taiga meadow cherry_grove',8,1,2),
            ('deer', 'forest birch_forest taiga dark_forest meadow cherry_grove',10,2,4),
            ('crocodile', 'swamp mangrove_swamp river',6,1,2)]:
        write(D / f'neoforge/biome_modifier/{species}.json', dict(type=M+'wildlife', biomes=[V+b for b in biomes.split()],
              group=dict(type=M+species, weight=weight, minCount=low, maxCount=high)))
        write(A / f'models/item/{species}_spawn_egg.json', dict(parent=V+'item/template_spawn_egg'))
    tag('entity_type', 'can_breathe_under_water', ['crocodile'])
    tag('item', 'wolf_food', ['venison','cooked_venison','raw_crocodile','cooked_crocodile'])
    tag('item', 'meat', ['venison','cooked_venison','raw_crocodile','cooked_crocodile'])
    tag('block', 'mineable/axe', ['crocodile_head'])
    write(D/'damage_type/crocodile_bite.json', dict(message_id='chinese_folklore.crocodile_bite', scaling='never', exhaustion=.1))

    def pool(name, maximum=1, conditions=None):
        entry = dict(type=V+'item', name=M+name)
        if maximum>1:
            entry['functions']=[dict(function=V+'set_count', count=dict(type=V+'uniform', min=1, max=maximum))]
        return dict(rolls=1, entries=[entry], conditions=conditions or [])
    velvet = [dict(condition=V+'entity_properties', entity='this', predicate=dict(nbt='{HasVelvet:1b}')),
              dict(condition=V+'random_chance_with_enchanted_bonus', unenchanted_chance=.3, enchantment=V+'looting',
                   enchanted_chance=dict(type=V+'linear', base=.4, per_level_above_first=.1))]
    write(D/'loot_table/entities/deer.json', dict(type=V+'entity', pools=[pool('venison',3), pool('deer_hide',2),
          pool('deer_velvet', conditions=velvet)]))
    write(D/'loot_table/entities/crocodile.json', dict(type=V+'entity', pools=[pool('raw_crocodile',3),pool('crocodile_hide',2),
          pool('crocodile_head', conditions=[dict(condition=V+'random_chance',chance=.8)])]))
    write(D/'loot_table/blocks/crocodile_head.json', dict(type=V+'block',pools=[pool('crocodile_head',
          conditions=[dict(condition=V+'survives_explosion')])]))
    for animal in ['deer','crocodile']:
        shapeless('leather_from_'+animal, 2, [M+animal+'_hide'], V+'leather')
    for raw, roast in [('venison','cooked_venison'),('raw_crocodile','cooked_crocodile')]:
        for kind,ticks in [('smelting',200),('smoking',100),('campfire_cooking',600)]:
            recipe(roast+'_from_'+kind, dict(type=V+kind, category='food', ingredient=dict(item=M+raw),
                   result=dict(id=M+roast), experience=.35, cookingtime=ticks), M+raw)
    rice, sugar, bowl = M+'glutinous_rice', V+'sugar', V+'bowl'
    shapeless('tonic_soup', 1, [M+'deer_velvet',M+'deer_blood',rice,bowl])
    shapeless('baozi', 3, [V+'wheat',V+'wheat','#'+M+'dumpling_meat'])
    shapeless('tangyuan', 1, [rice,rice,sugar,bowl])
    shapeless('nian_gao', 2, [rice,rice,rice,sugar])
    shapeless('tanghulu', 2, [V+'sweet_berries']*3+[sugar,V+'stick'])
    ink = read(D/'recipe/spirit_ink.json')
    ink['ingredients'][-1] = [dict(item=M+source+'_blood') for source in ['chicken','deer']]
    write(D/'recipe/spirit_ink.json', ink)


# Box UV islands match the Java model. Keep highlights on top and darker fur under the body.
def deer():
    im=Image.new('RGBA',(128,64),'#8d4b26'); d=ImageDraw.Draw(im)
    brown='#ab5729'; warm='#c37033'; red='#884324'; cream='#ffe3ac'; white='#fff2cb'; toe='#362022'
    d.rectangle((0,0,49,25),brown);d.rectangle((16,0,24,15),red);d.rectangle((25,0,33,15),cream)
    for a,b in [(0,15),(25,40)]:
        d.rectangle((a,18,b,23),warm);d.rectangle((a,24,b,25),cream)
        for x,y in [(1,17),(4,17),(8,17),(13,17),(2,19),(6,19),(11,19),(9,21),(3,21),(14,21)]:
            d.line((a+x,y,a+x+(x%2),y),white if y!=21 else cream)
    d.rectangle((16,22,24,25),cream);d.rectangle((41,16,49,25),red)
    d.rounded_rectangle((42,17,48,24),2,white);d.rectangle((44,16,46,19),red)
    d.rectangle((52,0,71,14),warm);d.rectangle((57,5,61,14),cream)
    d.rectangle((74,0,87,10),brown);d.rectangle((74,8,87,10),'#c98243')
    d.rectangle((90,0,97,8),'#d69656');d.rectangle((90,5,97,6),cream);d.rectangle((90,7,97,8),toe)
    d.rectangle((100,0,115,7),cream);d.rectangle((105,0,107,4),brown)
    d.rectangle((0,28,23,39),warm);d.rectangle((6,28,11,33),red)
    for x in [4,18]:
        d.rectangle((x-2,35,x,37),toe);d.point((x-1,35),white);d.line((x-2,38,x,38),cream)
    for x in [6,11]:d.line((x,35,x,36),toe);d.point((x,34),cream)
    d.rectangle((26,28,41,34),cream);d.rectangle((30,32,33,33),toe);d.line((31,32,32,32),'#6b5042')
    d.rectangle((44,28,49,32),red);d.rectangle((45,30,46,32),'#f5ae82')
    d.rectangle((52,28,81,37),'#704023');d.rectangle((52,28,81,30),'#edc38d')
    d.rectangle((52,31,55,34),'#976131');d.rectangle((58,28,65,31),'#a77143')
    grain(im,93,8).save(T/'entity/deer.png')


def crocodile():
    im=Image.new('RGBA',(128,64),'#566338');d=ImageDraw.Draw(im)
    dark='#303b26';moss='#657640';light='#8a9850';belly='#d6bc79';fang='#fff1bb';throat='#562c25'
    for y in range(0,64,3):
        for x in range(-2,128,4):
            a=x+(y%2)*2
            d.rectangle((a,y,a+2,y+1),moss);d.line((a,y,a+1,y),light);d.point((a+1,y+2),dark)
    for u,v,width,h in [(30,0,12,18),(78,15,8,10),(0,23,60,2),(62,12,36,1),(62,40,36,2),
                        (0,60,36,1),(70,59,30,1),(102,34,18,2)]:
        d.rectangle((u,v,u+width-1,v+h-1),belly)
        for x in range(u+1,u+width,3):d.line((x,v,x,v+h-1),'#b69861')
    for x,y,n in [(0,27,36),(43,45,24)]:
        for j in range(0,16 if y==27 else 10,2):
            d.line((x,y+j,x+n-1,y+j),dark);d.line((x,y+j+1,x+n-1,y+j+1),'#8f9a54')
    for x in [101,104,107]:
        d.rectangle((x,3,x+2,4),'#f1af25');d.line((x+1,3,x+1,4),'#180f09');d.point((x,3),fang)
    d.rectangle((117,2,118,2),dark);d.rectangle((62,27,97,27),throat)
    d.rectangle((62,40,97,40),throat);d.rectangle((72,30,79,39),'#863b33')
    for x in range(63,98,3):d.point((x,27),fang);d.point((x-1,40),fang)
    for x in range(107,113,2):d.line((x,34,x,35),dark)
    grain(im,821,9).save(T/'entity/crocodile.png')
    # A separate, smaller wall trophy with a polished board and paired eyes.
    textures={'board':V+'block/dark_oak_planks','particle':M+'block/crocodile_scales'}
    for name,color,shade in [('scales',moss,light),('jaw',belly,'#b69861'),('tooth',fang,'#eddf99'),('eye','#f5a927','#1e150c'),('nostril',dark,'#1d2416')]:
        t=Image.new('RGBA',(16,16),color);p=ImageDraw.Draw(t)
        if name=='eye':p.rectangle((6,0,9,15),shade);p.rectangle((3,3,5,6),fang)
        else:
            for y in range(0,16,4):
                for x in range((y//4%2)*2,16,4):p.line((x,y,x+2,y),shade)
        grain(t,710,7).save(T/f'block/crocodile_{name}.png')
        textures[name]=M+'block/crocodile_'+name
    parts=[]
    def part(a,b,name):
        element=box(a,b,name)
        for face in element['faces'].values():face['uv']=[0,0,16,16]
        parts.append(element)
    part([1,2,14.3],[15,14,16],'board');part([2,4,8],[14,11,14.3],'scales')
    part([3.5,7,1],[12.5,10,8],'scales');part([3.5,4,1],[12.5,6,8],'jaw')
    for x in [3,10]:
        part([x,10,9],[x+3,12.4,12],'scales');part([x+.5,10.4,8.8],[x+2.5,12.1,9],'eye')
        part([x+1,10,1.6],[x+2.4,10.5,3],'nostril')
        for z in [1.3,4,6.5]:part([x+.9,5.8,z],[x+1.8,7.1,z+.85],'tooth')
    write(A/'models/block/crocodile_head.json',dict(parent=V+'block/block',textures=textures,elements=parts),True)
    write(A/'blockstates/crocodile_head.json',dict(variants={f'facing={s}':dict(model=M+'block/crocodile_head',y=i*90)
        for i,s in enumerate(['north','east','south','west'])}))
    write(A/'models/item/crocodile_head.json',dict(parent=M+'block/crocodile_head'))


def supplies():
    ivory='#fff3ce'; warm='#f4c683'; clay='#ba5732'; wine='#6b1c27'; green='#52683c'
    for n in MATERIALS | FOODS:
        im=Image.new('RGBA',(32,32));d=ImageDraw.Draw(im)
        if n=='deer_velvet':
            for width,col in [(7,INK),(5,'#ae5a34'),(3,'#db8c4c')]:
                for pts in [[(7,27),(15,17),(18,10),(18,4)],[(12,21),(22,17),(27,10)],[(17,13),(10,10),(8,5)]]:
                    d.line(pts,col,width,joint='curve')
                    for x,y in pts:
                        r=width//2;d.ellipse((x-r,y-r,x+r,y+r),col)
            d.line((6,23,11,28),INK,4);d.line((6,23,11,28),warm,2);d.ellipse((3,26,8,30),ivory,clay)
            for x,y in [(8,5),(18,4),(27,10)]:d.line((x-1,y-1,x,y),ivory,2)
        elif n=='deer_blood':
            im=Image.open(T/'item/chicken_blood.png').convert('RGBA').resize((32,32),Image.Resampling.NEAREST);d=ImageDraw.Draw(im)
            d.rectangle((9,7,22,11),RUST);d.line((10,7,21,7),GOLD)
            d.line([(10,17),(15,22),(21,17)],HIGH,2);d.line((15,22,15,26),HIGH,2)
            for x in [11,19]:d.line((x,16,x,20),HIGH,2)
        elif n.endswith('hide'):
            deer=n=='deer_hide';base=clay if deer else green
            d.polygon([(3,5),(8,2),(12,5),(19,5),(23,2),(29,6),(25,13),(25,18),(30,25),(24,29),(19,26),(12,26),(7,30),(1,26),(6,18),(6,13)],base,INK,2)
            for y in [7,12,17,22]:
                for x in range(8+y%2*2,24,5):
                    if deer:d.ellipse((x,y,x+2,y+2),warm)
                    else:
                        d.rounded_rectangle((x-1,y,x+3,y+4),1,'#819046','#384831');d.line((x,y+1,x+2,y+1),'#cabb6a')
            if not deer:d.rectangle((14,6,17,25),'#d5b971');d.line((15,7,15,24),'#f9dca1')
        elif 'venison' in n or 'crocodile' in n:
            cooked=n.startswith('cooked'); fillet='crocodile' in n
            meat=('#bd642c' if fillet else '#984024') if cooked else ('#f3a99c' if fillet else '#bb3941')
            rim=('#ec9b54' if cooked else '#f9cfad')
            points=[(2,19),(9,9),(21,4),(29,9),(29,14),(19,23),(11,28),(4,26)] if fillet else [(2,14),(7,6),(17,3),(25,6),(30,13),(27,22),(22,27),(9,27),(3,22)]
            d.polygon(points,rim,INK,2);d.polygon([(int((x-16)*.77+16),int((y-16)*.79+15)) for x,y in points],meat,RUST)
            if cooked:
                for j in range(3):d.line((8+5*j,13-2*j,13+5*j,22-2*j),RUST,2)
            else:
                d.line([(7,19),(12,17),(15,12),(23,10)],rim,2)
                if not fillet:d.ellipse((16,14,23,21),ivory,clay,2)
                else:d.line((14,22,24,14),rim,2)
            d.line((6,23,10,24),ivory)
        elif n in ['tangyuan','tonic_soup']:
            d.polygon([(1,13),(30,13),(27,22),(22,27),(10,27),(4,22)],'#eddfbf',INK,2)
            d.rectangle((10,26,21,28),'#6e87a6',INK);d.line([(4,18),(12,22),(21,22),(28,18)],'#275779',2)
            d.ellipse((1,7,30,19),ivory,INK,2);d.ellipse((4,9,27,17),clay if n=='tonic_soup' else '#d1b08f')
            if n=='tangyuan':
                for x,y in [(8,10),(21,10),(15,13)]:d.ellipse((x-4,y-4,x+4,y+4),ivory,'#ae7954');d.point((x-2,y-2),'#fffefd')
            else:
                for x,y in [(8,13),(14,11),(20,15),(24,12),(13,16)]:d.ellipse((x-2,y-2,x+1,y+1),GOLD if x%3 else RED,RUST)
                d.line([(14,14),(18,12),(17,9),(21,5)],'#749941',2);d.line((18,11,24,9),green,2)
                d.line([(9,8),(7,6),(9,3),(9,1)],ivory,2)
        elif n=='baozi':
            d.polygon([(1,18),(5,11),(13,5),(19,5),(27,11),(30,18),(28,24),(22,27),(9,27),(3,24)],warm,INK,2)
            d.ellipse((4,8,27,23),ivory);d.ellipse((11,4,21,10),'#e9b471',RUST);d.ellipse((13,5,19,8),clay)
            for x in [4,10,18,26]:d.line((x,17,13+x//5,9),'#dfae6d',2)
        elif n=='nian_gao':
            for x,y in [(2,14),(13,16),(8,6)]:
                d.polygon([(x,y+4),(x+10,y),(x+16,y+3),(x+16,y+10),(x+6,y+13),(x,y+10)],warm,INK,2)
                d.polygon([(x+1,y+4),(x+10,y+1),(x+15,y+3),(x+6,y+7)],ivory);d.line((x+6,y+7,x+6,y+12),clay)
            d.line((15,7,18,10),RED,2)
        else:
            d.line((3,29,28,3),INK,3);d.line((3,29,28,3),warm)
            for x,y in [(11,20),(18,13),(25,6)]:
                d.ellipse((x-5,y-5,x+5,y+5),wine,INK);d.ellipse((x-4,y-4,x+3,y+3),'#e7371c');d.line((x-3,y,x-1,y-3),ivory,2)
                d.point((x+2,y+2),GOLD)
        tile(n,grain(im,32,5))


def book():
    for z,lang in [(True,'zh_cn'),(False,'en_us')]:
        def page(cn,en):return dict(type='patchouli:text',text=cn if z else en)
        def pair(a,b):return dict(type='patchouli:crafting',recipe=M+a,recipe2=M+b)
        pages=[page('$(bold)看家$()$(br2)骨头驯狗，肉能喂养和繁育。主人空手右键切换坐下与跟随，潜行空手右键在当前位置看家，再按一次恢复跟随。黑狗在家周围十六格内巡守，主动攻击十二格内的僵尸。留意附近的低吼声。',
                    'Tame with bones. Feed meat to heal or breed. Interact empty-handed to sit or follow. Sneak to guard this spot within 16 blocks. Repeat to follow. Dogs hunt zombies within 12 blocks and growl near hidden spirits.'),
               page('$(bold)林中采茸$()$(br2)用小麦或胡萝卜繁育鹿。成年雄鹿长茸后可用剪刀采一次，三个游戏日后再生。用玻璃瓶向生命高于六点的成年鹿采血，扣两点，间隔三十秒。鹿血可代鸡血制墨。',
                    'Breed deer with wheat or carrots. Shear adult stags for velvet every three game days. Draw blood with a glass bottle from an adult above six health. Each draw costs two health, with a 30 second cooldown. Deer blood works in ink.'),
               page('$(bold)沿河而行$()$(br2)鳄鱼出没于河流和沼泽，水中能发现十格内的猎物。被咬中会被拖近一格。两件鳄鱼皮防具护身，穿齐还可保护八格内自己的宠物。先动手仍会遭到反击。鳄鱼肉应烤熟再吃。',
                    'Watch rivers and swamps. Crocodiles spot prey within ten blocks in water and pull victims one block closer. Wear two hide pieces to avoid bites. A full set also protects your pets within eight blocks. They still retaliate. Cook the meat.'),
               page('$(bold)十全大补汤$()$(br2)在工作台放鹿茸、鹿血、糯米和碗各一份。制作返瓶，食用返碗。喝下后尸毒降低一级，剩余时间不变。轻微尸毒消退。还可获得十秒生命恢复Ⅱ与一分钟伤害吸收。',
                    'Combine velvet, deer blood, sticky rice and a bowl. Recover the bottle on crafting and the bowl on eating. Lower corpse poison one stage without restarting its timer. Mild cases clear. Gain Regeneration II for 10s and Absorption for 60s.'),
               pair('tonic_soup','spirit_ink'),pair('leather_from_deer','leather_from_crocodile')]
        folder=A/'patchouli_books/minsu_zhiguai'/lang/'entries'
        write(folder/'wildlife.json',dict(name='看家与采茸' if z else 'Guard Dogs and Wildlife',category=M+'basics',icon=M+'deer_velvet',sortnum=21,pages=pages))
        pages=[page('$(bold)灶边小食$()$(br2)饺子和包子可用生猪排、生牛肉、生鸡肉或生鹿肉。汤圆和糯米饭吃完返碗。鹿肉与鳄鱼肉都能用熔炉、烟熏炉或营火烤熟。',
                    'Dumplings and baozi take raw pork, beef, chicken or venison. Tangyuan and sticky rice return a bowl. Roast venison or crocodile over a campfire or in a smoker or furnace.'),
               pair('dumpling','baozi'),pair('mantou','sticky_rice_bowl'),pair('tangyuan','nian_gao'),dict(type='patchouli:crafting',recipe=M+'tanghulu')]
        write(folder/'kitchen.json',dict(name='灶边小食' if z else 'At the Hearth',category=M+'basics',icon=M+'tanghulu',sortnum=22,pages=pages))


def generate():
    resources();deer();crocodile();supplies();book()


if __name__=='__main__':generate()
