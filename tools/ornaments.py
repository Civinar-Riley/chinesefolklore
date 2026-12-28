"""Curios ornaments. Existing bottles encode a full bottle by the absence of blood_portions."""
from PIL import Image, ImageDraw
from mortuary import A,D,M,V,read,write
from relics import grain,INK,RED,HOT,GOLD,HIGH,RUST

NAMES=['peace_jade','fortune_jade','warding_jade','heart_mirror']
SLOT='folklore_ornament'


def art():
    for index,name in enumerate(NAMES):
        im=Image.new('RGBA',(32,32));d=ImageDraw.Draw(im)
        def ring(x,y,r,fill,edge=None):d.ellipse((x-r,y-r,x+r,y+r),fill,edge)
        if index<3:
            d.line([(16,8),(12,3),(15,0),(19,2),(16,8)],INK,3)
            d.line([(16,8),(12,3),(15,0),(19,2),(16,8)],RED,2)
            d.line((15,17,15,28),INK,3);d.line((15,18,15,28),RED)
            d.polygon([(14,24),(17,24),(19,31),(12,31)],RED,INK);d.line((15,25,14,30),HOT)
            d.rectangle((13,23,17,25),GOLD,RUST)
            colors=[['#123432','#1c785f','#57bc8c','#aae6b0'],['#544224','#278471','#daa73e','#ffee9d'],['#42292a','#23615b','#6bbab0','#bce9d9']][index]
            for radius,colour in enumerate([INK]+colors):ring(15,14,10-radius,colour)
            d.arc((7,6,23,22),185,293,'#e0ffdf',2);d.arc((7,6,23,22),12,130,colors[1],2)
            d.rectangle((13,4,17,7),GOLD,INK);d.line((14,4,16,4),HIGH)
            if index==0:
                ring(15,14,4,colors[1]);ring(15,14,3,colors[0]);ring(15,14,2,(0,0,0,0))
                d.arc((10,9,20,19),10,140,'#eaffdf');d.line((9,12,11,10),'#eaffdf')
            elif index==1:
                ring(15,14,6,GOLD,RUST);d.rectangle((12,11,18,17),RUST);d.rectangle((13,12,17,16),colors[1]);d.line((10,14,11,11),HIGH,2)
                d.line((14,9,17,9),HIGH);d.line((20,13,20,16),RUST)
            else:
                for x in [0,1]:
                    d.line([(12+x,10),(18+x,10),(14+x,14),(17+x,14),(14+x,19)],RED)
                    d.line((12,16+x,18,16+x),RED)
                d.point((16,12),HOT)
        else:
            for r,c in [(15,INK),(14,'#a85f27'),(13,HIGH),(12,'#5b3429'),(11,'#263d38'),(9,INK),(8,GOLD),(7,'#ad6b35'),(6,'#ecb652'),(5,'#ffdc8c')]:ring(15,15,r,c)
            for x,y in [(15,4),(15,26),(4,15),(26,15),(7,7),(7,23),(23,7),(23,23)]:
                ring(x,y,2,RUST);ring(x,y,1,GOLD);d.point((x,y-1),HIGH)
            d.line((12,16,17,11),'#fff7d0',3);d.line((14,18,19,13),HIGH)
            d.polygon([(15,12),(18,15),(15,19),(12,15)],RED,RUST);d.point((14,14),HOT)
        grain(im,80+index,5).save(A/f'textures/item/{name}.png')
        write(A/f'models/item/{name}.json',dict(parent=V+'item/generated',textures=dict(layer0=M+'item/'+name)))
    icon=Image.new('RGBA',(16,16));d=ImageDraw.Draw(icon)
    for shade,dy in [('#f8f8f8',1),('#767676',0)]:
        d.ellipse((3,3+dy,12,12+dy),outline=shade,width=2);d.ellipse((6,dy,9,4+dy),outline=shade);d.line((7,12+dy,7,14+dy),shade,2)
    target=A/'textures/slot/ornament.png';target.parent.mkdir(exist_ok=True);icon.save(target)


def resources():
    write(D/f'curios/slots/{SLOT}.json',dict(size=1,order=182,icon=M+'slot/ornament',validators=['curios:tag']))
    write(D/'curios/entities/ornaments.json',dict(entities=[V+'player'],slots=[SLOT]))
    write(D.parent/f'curios/tags/item/{SLOT}.json',dict(replace=False,values=[M+n for n in NAMES]))
    full=dict(type='neoforge:difference',base=dict(item=M+'black_dog_blood'),subtracted=[
        dict(type='neoforge:components',items=M+'black_dog_blood',components={M+'blood_portions':i}) for i in range(1,4)])
    recipes=[[V+'emerald']*3+[V+'string']*2+[M+'copper_coin'],
             [M+'peace_jade']+[M+'copper_coin']*4+[V+'gold_ingot'],
             [M+'peace_jade',M+'cinnabar',M+'cinnabar',full],
             [M+'broken_heart_mirror']+[M+'king_armor_fragment']*4+[V+'gold_ingot']*2+[M+'red_cord',M+'cinnabar']]
    for name,items in zip(NAMES,recipes):
        write(D/f'recipe/{name}.json',dict(type=V+'crafting_shapeless',category='equipment',result=dict(id=M+name,count=1),
            ingredients=[dict(item=v) if isinstance(v,str) else v for v in items]))
        write(D/f'advancement/recipes/{name}.json',dict(parent=V+'recipes/root',criteria=dict(material=dict(trigger=V+'inventory_changed',
            conditions=dict(items=[dict(items=items[0])]))),rewards=dict(recipes=[M+name])))
    labels={'curios.identifier.'+SLOT:('民俗饰品','Folklore Ornament'),'curios.modifiers.'+SLOT:('佩戴于民俗饰品槽时','When worn as a folklore ornament'),
            'item.peace_jade':('平安玉佩','Jade of Peace'),'item.fortune_jade':('招财玉佩','Jade of Fortune'),
            'item.warding_jade':('辟邪玉佩','Jade of Warding'),'item.heart_mirror':('镇邪护心镜','Guardian Heart Mirror'),
            'fuzhou.peace_jade_hint':('佩戴后增加一颗心的生命上限','Adds one heart while worn.'),
            'fuzhou.fortune_jade_hint':('击杀敌对生物有 15%% 几率多得一枚铜钱','15%% chance of an extra coin from a hostile mob.'),
            'fuzhou.warding_jade_hint':('佩戴后受到的僵尸类伤害降低 10%%','Reduces damage from ordinary zombies by 10%%.'),
            'fuzhou.heart_mirror_hint':('佩戴后受到的志怪伤害降低 15%%','Reduces supernatural damage by 15%%.'),
            'fuzhou.heart_mirror_life':('抵挡一次致命伤害，保留一点生命','Survive a lethal blow with one health point.'),
            'fuzhou.heart_ready':('护心可用 · 冷却二十分钟','Ready · 20 minute cooldown'),
            'fuzhou.heart_wait':('护心冷却 · 还需 %s 分 %s 秒','Guard recharges in %s min %s s'),
            'fuzhou.heart_rescue':('护心镜挡下致命一击 · 抗性提升Ⅲ，三秒','The mirror saved you! Resistance III for 3 seconds.')}
    intro=('$(bold)模组原创 · 佩饰$()$(br2)钱袋系在腰带上，玉佩或护心镜放入「民俗饰品」槽。四件佩饰一次只能选一件。平安玉佩增加一颗心。招财玉佩在击杀敌对生物时有一成半概率多得一枚铜钱，尸王的随从除外。',
           '$(bold)Ornaments$()$(br2)Equip one jade or heart mirror beside your belt pouch. Peace adds one heart. Fortune gives a 15% chance of one more coin from a hostile mob, excluding the king’s guards.')
    usage=('辟邪玉佩需要满瓶黑狗血，制成后返还空瓶。它能减免一成僵尸类伤害。护心镜可减免一成半志怪伤害。遇到致命一击保留一点生命，获得三秒抗性提升Ⅲ。二十分钟内无法再次护身，换镜也一样。',
           'Warding needs a full bottle of dog blood and returns the bottle. It cuts zombie damage by 10%. The mirror reduces supernatural damage by 15% and saves you once every 20 minutes with 1 HP and 3s of Resistance III. Swapping mirrors keeps the timer.')
    for i,lang in enumerate(['zh_cn','en_us']):
        path=A/f'lang/{lang}.json'; data=read(path)
        for key,pair in labels.items():data[key if key.startswith('curios.') else key.replace('.','.chinese_folklore.',1)]=pair[i]
        write(path,data)
        pages=[dict(type='patchouli:text',text=parts[i]) for parts in [intro,usage]]
        for a,b in [(0,1),(2,3)]:pages.append(dict(type='patchouli:crafting',recipe=M+NAMES[a],recipe2=M+NAMES[b]))
        write(A/f'patchouli_books/minsu_zhiguai/{lang}/entries/ornaments.json',dict(name=('玉佩与护心镜','Jades and the Heart Mirror')[i],
            category=M+'basics',icon=M+'peace_jade',sortnum=20,pages=pages))


def generate():
    art();resources()


if __name__=='__main__':
    generate()
